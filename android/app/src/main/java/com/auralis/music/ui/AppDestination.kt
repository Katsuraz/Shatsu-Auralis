package com.auralis.music.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Stable identity for a top-level app destination.
 *
 * The route IDs are product-facing identifiers and must not be derived from enum names:
 * legacy Auralis preference values remain accepted by [fromStoredValue].
 */
enum class AppDestination(
    val routeId: String,
    @androidx.annotation.StringRes private val labelRes: Int,
    val icon: ImageVector
) {
    HOME("listen", com.auralis.music.R.string.home, Icons.Outlined.Explore),
    EXPLORE("search", com.auralis.music.R.string.search, Icons.Default.Search),
    LIBRARY("library", com.auralis.music.R.string.library, Icons.Default.GridView);

    /** Read at display time so it follows the app language. */
    val label: String get() = com.auralis.music.ui.i18n.str(labelRes)

    companion object {
        /**
         * Resolves both Shatsu route IDs and values persisted by older Auralis builds.
         * Unknown values intentionally fall back to Listen rather than opening an invalid page.
         */
        fun fromStoredValue(value: String?): AppDestination {
            return when (value?.trim()?.lowercase()) {
                "search", "explore" -> EXPLORE
                "library" -> LIBRARY
                "listen", "home", null, "" -> HOME
                else -> HOME
            }
        }
    }
}

val AppDestinations = AppDestination.values()
