package io.github.pocketkitapps.minimal.ui

import android.graphics.Bitmap

data class AppRow(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val icon: Bitmap? = null,
    val badgeCount: Int = 0,
)
