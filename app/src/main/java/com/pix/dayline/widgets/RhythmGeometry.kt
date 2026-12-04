package com.pix.dayline.widgets

/** Pure layout shared by the real renderer and compact-size regression tests. */
internal data class RhythmGeometry(
    val left: Float, val right: Float, val corner: Float,
    val dateY: Float, val dateSize: Float, val barTop: Float, val barBottom: Float,
    val barRadius: Float, val markerWidth: Float, val markerOverhang: Float,
    val endpointsY: Float, val endpointSize: Float,
    val titleY: Float, val titleSize: Float, val footerY: Float, val footerSize: Float
) {
    val contentWidth: Float get() = right - left
    fun xAt(minute: Int): Float = left + contentWidth * minute.coerceIn(0, 1440) / 1440f
}

internal fun rhythmGeometry(width: Float, height: Float): RhythmGeometry {
    // Relative positions are preserved even at 180x40, the provider minimum.
    val pad = (width * .038f).coerceIn(2f, minOf(18f, width * .15f).coerceAtLeast(2f))
    return RhythmGeometry(
        left = pad, right = (width - pad).coerceAtLeast(pad),
        corner = minOf(20f, height * .18f),
        dateY = height * .155f, dateSize = minOf(13f, height * .113f),
        barTop = height * .24f, barBottom = height * .37f,
        barRadius = minOf(4f, height * .047f),
        markerWidth = (height * .017f).coerceIn(.75f, 2.2f),
        markerOverhang = minOf(4f, height * .042f),
        endpointsY = height * .485f, endpointSize = minOf(10f, height * .103f),
        titleY = height * .735f, titleSize = minOf(30f, height * .245f),
        footerY = height * .91f, footerSize = minOf(12f, height * .126f)
    )
}

internal fun rhythmStatus(state: DesignSnapshot): String =
    listOf(state.status, state.timing).filter { it.isNotBlank() }.joinToString(" · ")

internal fun rhythmUpcoming(state: DesignSnapshot): String = when {
    state.status == "NEXT" -> state.range
    state.status == "NOW" -> state.rhythmNext
    else -> ""
}
