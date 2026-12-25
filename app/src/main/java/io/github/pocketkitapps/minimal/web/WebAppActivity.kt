package io.github.pocketkitapps.minimal.web

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.provider.Browser
import android.view.ViewGroup
import android.webkit.DownloadListener
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.pocketkitapps.minimal.R
import io.github.pocketkitapps.minimal.data.HiddenWebApps
import io.github.pocketkitapps.minimal.data.WebAppExport
import io.github.pocketkitapps.minimal.data.WebAppUrlRouter
import org.json.JSONObject

class WebAppActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var appUrl: String
    private lateinit var appName: String

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingSave: PendingSave? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        filePathCallback?.onReceiveValue(uris)
        filePathCallback = null
    }

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        val pending = pendingSave
        pendingSave = null
        if (uri == null || pending == null) return@registerForActivityResult
        try {
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(pending.bytes)
                stream.flush()
            } ?: error("missing output stream")
            Toast.makeText(this, R.string.web_export_saved, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, R.string.web_export_failed, Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        requestedOrientation = if (io.github.pocketkitapps.minimal.data.LauncherStore(this).loadSettings().allowLandscape) {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        appUrl = resolveAppUrl(intent)
        appName = intent.getStringExtra(EXTRA_NAME)?.ifBlank { null } ?: appUrl
        applyTaskIdentity()

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        webView = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        root.addView(webView)
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime(),
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        configureWebView()
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        finish()
                    }
                }
            },
        )

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl(appUrl)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val nextUrl = resolveAppUrl(intent)
        val nextName = intent.getStringExtra(EXTRA_NAME)?.ifBlank { null } ?: nextUrl
        if (nextUrl != appUrl) {
            appUrl = nextUrl
            appName = nextName
            applyTaskIdentity()
            webView.loadUrl(appUrl)
        } else {
            appName = nextName
            applyTaskIdentity()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = true
            cacheMode = WebSettings.LOAD_DEFAULT
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            mediaPlaybackRequiresUserGesture = true
        }
        webView.addJavascriptInterface(ExportBridge(), JS_BRIDGE)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) return false
                return handleNavigation(request.url.toString())
            }

            override fun onPageFinished(view: WebView, url: String?) {
                view.evaluateJavascript(EXPORT_HOOK_JS, null)
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                this@WebAppActivity.filePathCallback?.onReceiveValue(null)
                this@WebAppActivity.filePathCallback = filePathCallback
                val intent = try {
                    fileChooserParams?.createIntent()
                } catch (_: Exception) {
                    null
                } ?: Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE)
                }
                return try {
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: Exception) {
                    this@WebAppActivity.filePathCallback?.onReceiveValue(null)
                    this@WebAppActivity.filePathCallback = null
                    false
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val popup = WebView(this@WebAppActivity)
                popup.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        handleNavigation(request.url.toString(), loadInWebView = true)
                        popup.destroy()
                        return true
                    }
                }
                transport.webView = popup
                resultMsg.sendToTarget()
                return true
            }
        }
        webView.setDownloadListener(
            DownloadListener { url, _, contentDisposition, mimeType, _ ->
                handleDownload(url, contentDisposition, mimeType)
            },
        )
    }

    private fun handleNavigation(url: String, loadInWebView: Boolean = false): Boolean {
        return if (WebAppUrlRouter.shouldOpenExternally(appUrl, url)) {
            openExternal(url)
            true
        } else {
            if (loadInWebView) webView.loadUrl(url)
            loadInWebView
        }
    }

    private fun handleDownload(url: String, contentDisposition: String?, mimeType: String?) {
        val filename = WebAppExport.filenameFromDisposition(
            contentDisposition,
            URLUtil.guessFileName(url, contentDisposition, mimeType),
        )
        when {
            url.startsWith("data:", ignoreCase = true) -> {
                val payload = runCatching { WebAppExport.decodeDataUrl(url) }.getOrNull()
                if (payload == null) {
                    Toast.makeText(this, R.string.web_export_failed, Toast.LENGTH_SHORT).show()
                } else {
                    promptSave(filename, payload.mimeType.ifBlank { mimeType.orEmpty() }, payload.bytes)
                }
            }
            url.startsWith("blob:", ignoreCase = true) -> readBlobViaJavascript(url, filename, mimeType)
            WebAppUrlRouter.shouldOpenExternally(appUrl, url) || url.startsWith("http", ignoreCase = true) -> {
                openExternal(url)
            }
            else -> Toast.makeText(this, R.string.web_export_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun readBlobViaJavascript(url: String, filename: String, mimeType: String?) {
        val script = """
            (function() {
              fetch(${JSONObject.quote(url)}).then(function(response) {
                return response.blob();
              }).then(function(blob) {
                var reader = new FileReader();
                reader.onloadend = function() {
                  var result = String(reader.result || '');
                  var comma = result.indexOf(',');
                  var base64 = comma >= 0 ? result.substring(comma + 1) : result;
                  $JS_BRIDGE.saveBlob(${JSONObject.quote(filename)}, blob.type || ${JSONObject.quote(mimeType.orEmpty())}, base64);
                };
                reader.readAsDataURL(blob);
              }).catch(function() {
                $JS_BRIDGE.exportFailed();
              });
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    private fun promptSave(filename: String, mimeType: String, bytes: ByteArray) {
        pendingSave = PendingSave(filename = filename.ifBlank { "download" }, mimeType = mimeType, bytes = bytes)
        try {
            createDocumentLauncher.launch(pendingSave?.filename ?: "download")
        } catch (_: Exception) {
            pendingSave = null
            Toast.makeText(this, R.string.web_export_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExternal(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            putExtra(Browser.EXTRA_APPLICATION_ID, packageName)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyTaskIdentity() {
        title = appName
        @Suppress("DEPRECATION")
        setTaskDescription(ActivityManager.TaskDescription(appName))
    }

    private fun resolveAppUrl(intent: Intent): String {
        val extra = intent.getStringExtra(EXTRA_URL)
        val data = intent.dataString
        val raw = extra?.ifBlank { null } ?: data.orEmpty()
        return HiddenWebApps.normalizeUrl(raw) ?: raw
    }

    inner class ExportBridge {
        @JavascriptInterface
        fun saveBlob(filename: String, mimeType: String, base64: String) {
            runOnUiThread {
                try {
                    promptSave(filename, mimeType, WebAppExport.decodeBase64(base64))
                } catch (_: Exception) {
                    Toast.makeText(this@WebAppActivity, R.string.web_export_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }

        @JavascriptInterface
        fun saveDataUrl(filename: String, dataUrl: String) {
            runOnUiThread {
                val payload = runCatching { WebAppExport.decodeDataUrl(dataUrl) }.getOrNull()
                if (payload == null) {
                    Toast.makeText(this@WebAppActivity, R.string.web_export_failed, Toast.LENGTH_SHORT).show()
                } else {
                    promptSave(filename, payload.mimeType, payload.bytes)
                }
            }
        }

        @JavascriptInterface
        fun exportFailed() {
            runOnUiThread {
                Toast.makeText(this@WebAppActivity, R.string.web_export_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private data class PendingSave(
        val filename: String,
        val mimeType: String,
        val bytes: ByteArray,
    )

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_NAME = "name"
        private const val JS_BRIDGE = "MinimalExport"

        private const val EXPORT_HOOK_JS = """
            (function() {
              if (window.__minimalExportHooked) return;
              window.__minimalExportHooked = true;
              document.addEventListener('click', function(event) {
                var node = event.target;
                var anchor = node && node.closest ? node.closest('a') : null;
                if (!anchor) return;
                var href = anchor.getAttribute('href') || '';
                var download = anchor.getAttribute('download');
                if (download === null) return;
                if (href.indexOf('blob:') !== 0 && href.indexOf('data:') !== 0) return;
                event.preventDefault();
                event.stopPropagation();
                var name = download || 'download';
                if (href.indexOf('data:') === 0) {
                  MinimalExport.saveDataUrl(name, href);
                  return;
                }
                fetch(href).then(function(response) {
                  return response.blob();
                }).then(function(blob) {
                  var reader = new FileReader();
                  reader.onloadend = function() {
                    var result = String(reader.result || '');
                    var comma = result.indexOf(',');
                    var base64 = comma >= 0 ? result.substring(comma + 1) : result;
                    MinimalExport.saveBlob(name, blob.type || 'application/octet-stream', base64);
                  };
                  reader.readAsDataURL(blob);
                }).catch(function() {
                  MinimalExport.exportFailed();
                });
              }, true);
            })();
        """
    }
}
