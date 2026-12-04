package com.pix.dayline.widgets

/** Compact layout: timeline, endpoints, then two independent activity columns. */
internal data class RhythmGeometry(
    val left: Float, val right: Float, val corner: Float,
    val barTop: Float, val barBottom: Float, val barRadius: Float,
    val markerWidth: Float, val markerOverhang: Float,
    val endpointsY: Float, val endpointSize: Float,
    val footerY: Float, val footerSize: Float,
    val titleY: Float, val titleSize: Float,
    val columnGap: Float
) {
    val contentWidth: Float get() = right - left
    val columnWidth: Float get() = (contentWidth - columnGap) / 2f
    fun xAt(minute: Int): Float = left + contentWidth * minute.coerceIn(0, 1440) / 1440f
}

internal fun rhythmGeometry(width: Float, height: Float): RhythmGeometry {
    val pad = (width * .045f).coerceIn(2f, minOf(18f, width * .15f).coerceAtLeast(2f))
    return RhythmGeometry(
        left = pad, right = (width - pad).coerceAtLeast(pad),
        corner = minOf(20f, height * .21f),
        barTop = height * .10f, barBottom = height * .27f,
        barRadius = minOf(4f, height * .06f),
        markerWidth = (height * .021f).coerceIn(.8f, 2.2f),
        markerOverhang = minOf(3.5f, height * .04f),
        endpointsY = height * .425f, endpointSize = minOf(10f, height * .14f),
        footerY = height * .64f, footerSize = minOf(13f, height * .175f),
        titleY = height * .91f, titleSize = minOf(27f, height * .29f),
        columnGap = minOf(14f, width * .055f)
    )
}

internal fun rhythmStatus(state: DesignSnapshot): String =
    if (state.rhythmNowTitle == null) "" else listOf("NOW", state.rhythmNowRemaining)
        .filter { it.isNotBlank() }.joinToString(" · ")

internal fun rhythmUpcoming(state: DesignSnapshot): String =
    if (state.rhythmNextTitle == null) "" else listOf("NEXT", state.rhythmNextTime)
        .filter { it.isNotBlank() }.joinToString(" · ")
