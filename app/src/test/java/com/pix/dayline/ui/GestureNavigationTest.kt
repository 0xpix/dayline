package com.pix.dayline.ui

import org.junit.Assert.*
import org.junit.Test

class GestureNavigationTest {
    @Test fun swipesFollowApprovedOrder() {
        assertEquals(DaylineScreen.UPCOMING, adjacentGesturePage(DaylineScreen.TODAY, -1))
        assertEquals(DaylineScreen.PLANS, adjacentGesturePage(DaylineScreen.TODAY, 1))
        assertEquals(DaylineScreen.TODAY, adjacentGesturePage(DaylineScreen.UPCOMING, 1))
        assertEquals(DaylineScreen.TODAY, adjacentGesturePage(DaylineScreen.PLANS, -1))
    }

    @Test fun endsAndSecondaryScreensDoNotWrap() {
        assertNull(adjacentGesturePage(DaylineScreen.UPCOMING, -1))
        assertNull(adjacentGesturePage(DaylineScreen.PLANS, 1))
        assertNull(adjacentGesturePage(DaylineScreen.SETTINGS, 1))
        assertNull(adjacentGesturePage(DaylineScreen.TODAY, 0))
    }

    @Test fun slideDirectionAgreesWithPageOrder() {
        assertEquals(-1, gestureTransitionDirection(DaylineScreen.TODAY, DaylineScreen.UPCOMING))
        assertEquals(1, gestureTransitionDirection(DaylineScreen.UPCOMING, DaylineScreen.TODAY))
        assertEquals(1, gestureTransitionDirection(DaylineScreen.TODAY, DaylineScreen.PLANS))
        assertEquals(-1, gestureTransitionDirection(DaylineScreen.PLANS, DaylineScreen.TODAY))
    }
}
