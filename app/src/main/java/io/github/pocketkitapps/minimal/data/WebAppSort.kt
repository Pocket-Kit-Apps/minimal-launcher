package io.github.pocketkitapps.minimal.data

/**
 * Alphabetical Web Apps ordering used by the visible Web Apps tab.
 * Case-insensitive by display name, with URL as a deterministic tie-breaker.
 */
object WebAppSort {
    fun alphabetical(apps: List<WebApp>): List<WebApp> {
        return apps.sortedWith(
            compareBy<WebApp, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
                .thenBy { it.url },
        )
    }
}
