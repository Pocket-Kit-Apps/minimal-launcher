package io.github.pocketkitapps.minimal.data

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val userSerial: Long,
) {
    val pinKey: String get() = "$packageName/$activityName#$userSerial"
}
