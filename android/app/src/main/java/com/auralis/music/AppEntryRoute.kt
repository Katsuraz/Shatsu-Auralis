package com.auralis.music

/**
 * Allowlisted destinations that can be opened from external Android entry points.
 *
 * Keep this deliberately narrower than in-app navigation. A notification payload or
 * arbitrary Intent extra must never be able to select an unreviewed internal route.
 */
internal enum class AppEntryRoute(val id: String) {
    UPDATER("updater");

    companion object {
        fun parse(raw: String?): AppEntryRoute? {
            val normalized = raw?.trim()?.lowercase() ?: return null
            return when (normalized) {
                "updater", "update", "app_update" -> UPDATER
                else -> null
            }
        }
    }
}
