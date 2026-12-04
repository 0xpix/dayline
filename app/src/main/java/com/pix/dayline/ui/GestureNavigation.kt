package com.pix.dayline.ui

/** Main navigation order. Rightward finger motion exposes the page to the left. */
internal val gesturePages = listOf(DaylineScreen.UPCOMING, DaylineScreen.TODAY, DaylineScreen.PLANS)

internal fun adjacentGesturePage(current: DaylineScreen, direction: Int): DaylineScreen? {
    val index = gesturePages.indexOf(current)
    if (index < 0 || direction !in listOf(-1, 1)) return null
    return gesturePages.getOrNull(index + direction)
}

internal fun gestureTransitionDirection(from: DaylineScreen, to: DaylineScreen): Int {
    val fromIndex = gesturePages.indexOf(from)
    val toIndex = gesturePages.indexOf(to)
    return if (toIndex > fromIndex) 1 else if (toIndex < fromIndex) -1 else 0
}
