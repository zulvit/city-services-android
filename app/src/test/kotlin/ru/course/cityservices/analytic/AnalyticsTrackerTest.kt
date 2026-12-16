package ru.course.cityservices.analytic

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsTrackerTest {
    @Test
    fun recordsAnEventWithoutAndroidLog() {
        val tracker = AnalyticsTracker { 42L }
        tracker.track("request_sent")
        assertEquals(listOf("request_sent" to 42L), tracker.recentEvents())
    }

    @Test
    fun historyIsBoundedAndSnapshotsAreIndependent() {
        val tracker = AnalyticsTracker { 1L }
        repeat(50) { tracker.track("event-$it") }
        val snapshot = tracker.recentEvents()
        tracker.track("next")
        assertEquals(50, tracker.recentEvents().size)
        assertEquals("event-1", tracker.recentEvents().first().first)
        assertEquals("event-0", snapshot.first().first)
    }
}
