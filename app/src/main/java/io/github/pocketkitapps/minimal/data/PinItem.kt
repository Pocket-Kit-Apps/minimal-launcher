package io.github.pocketkitapps.minimal.data

enum class PinKind {
    ANDROID,
    WEB,
}

data class PinItem(
    val kind: PinKind,
    val key: String,
    val label: String,
)
