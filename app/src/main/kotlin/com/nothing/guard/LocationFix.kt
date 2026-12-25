package com.nothing.guard

/** A measured fix; the map's initial camera position is never a shareable location. */
internal data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val measuredAtElapsedMs: Long,
    val accuracyMeters: Float?,
    val approximate: Boolean
) {
    fun ageSeconds(nowElapsedMs: Long): Long = ((nowElapsedMs - measuredAtElapsedMs) / 1000).coerceAtLeast(0)

    fun canShare(nowElapsedMs: Long): Boolean =
        latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0 &&
            measuredAtElapsedMs > 0 && nowElapsedMs >= measuredAtElapsedMs &&
            nowElapsedMs - measuredAtElapsedMs <= MAX_SHARE_AGE_MS

    fun mapsUrl(nowElapsedMs: Long): String? =
        if (canShare(nowElapsedMs)) "https://maps.google.com/?q=$latitude,$longitude" else null

    companion object { const val MAX_SHARE_AGE_MS = 120_000L }
}
