package io.github.pocketkitapps.minimal.data

data class WebApp(
    val name: String,
    val url: String,
    val description: String = "",
    val custom: Boolean = false,
) {
    val pinKey: String get() = url
}
