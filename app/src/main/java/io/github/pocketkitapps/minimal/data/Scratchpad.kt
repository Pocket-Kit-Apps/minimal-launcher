package io.github.pocketkitapps.minimal.data

object Scratchpad {
    const val MAX_LENGTH = 2000

    fun normalize(text: String?): String = text.orEmpty().take(MAX_LENGTH)

    fun clear(): String = ""
}
