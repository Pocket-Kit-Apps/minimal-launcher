package io.github.pocketkitapps.minimal.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import io.github.pocketkitapps.minimal.data.InstalledApp
import java.text.Collator
import java.util.Locale

class InstalledAppsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)
    private val selfPackage = appContext.packageName
    private val collator = Collator.getInstance(Locale.getDefault()).apply {
        strength = Collator.PRIMARY
    }

    fun load(): List<InstalledApp> {
        val users = linkedSetOf<UserHandle>().apply {
            add(Process.myUserHandle())
            userManager.userProfiles.forEach { add(it) }
        }
        val apps = mutableListOf<InstalledApp>()
        for (user in users) {
            val serial = userManager.getSerialNumberForUser(user)
            val activities = try {
                launcherApps.getActivityList(null, user)
            } catch (_: Exception) {
                emptyList()
            }
            for (info in activities) {
                val packageName = info.applicationInfo.packageName
                if (packageName == selfPackage) continue
                val label = info.label?.toString()?.ifBlank { packageName } ?: packageName
                apps += InstalledApp(
                    packageName = packageName,
                    activityName = info.componentName.className,
                    label = label,
                    userSerial = serial,
                )
            }
        }
        return apps
            .distinctBy { it.pinKey }
            .sortedWith { a, b ->
                val byLabel = collator.compare(a.label, b.label)
                if (byLabel != 0) byLabel else a.packageName.compareTo(b.packageName)
            }
    }

    fun userForSerial(serial: Long): UserHandle? = userManager.getUserForSerialNumber(serial)

    fun launcherApps(): LauncherApps = launcherApps
}
