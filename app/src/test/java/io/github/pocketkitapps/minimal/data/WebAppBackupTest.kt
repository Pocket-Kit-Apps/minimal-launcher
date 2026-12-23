package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebAppBackupTest {

    @Test
    fun appendsBackupFragmentToConfiguredHubUrl() {
        assertEquals(
            "https://example.com/#backup",
            WebAppBackup.backupUrl("https://example.com/"),
        )
        assertEquals(
            "https://example.com/#backup",
            WebAppBackup.backupUrl(" https://example.com/#old "),
        )
    }

    @Test
    fun blankHubUrlHasNoBackupTarget() {
        assertNull(WebAppBackup.backupUrl("  "))
    }
}
