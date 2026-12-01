package sk.vladko.pill.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun note(
    title: String? = null,
    text: String? = null,
    chronometer: Boolean = false,
    criticalText: String? = null,
    ongoing: Boolean = true,
) = Note(
    key = "k",
    pkg = "com.ride",
    category = null,
    style = "",
    title = title,
    text = text,
    bigText = null,
    whenMs = 1_000_000,
    chronometer = chronometer,
    ongoing = ongoing,
    groupSummary = false,
    foregroundService = false,
    insistent = false,
    fullScreen = false,
    importance = 3,
    passesDnd = true,
    callType = 0,
    callerName = null,
    callIntents = emptySet(),
    actions = emptyList(),
    replay = false,
    chronometerCountDown = true,
    criticalText = criticalText,
)

class CountdownTest {
    @Test
    fun `parses minutes, hours with minutes and clock forms, the first one wins`() {
        assertEquals("3 min", parseTime("Driver arrives in 3 min")?.raw)
        assertEquals("1 h 20 min", parseTime("Ends in 1 h 20 min (5 m away)")?.raw)
        assertEquals(1, parseTime("01:25:10 left")?.hours)
        assertEquals("12 min", parseTime("12 min, then 01:25")?.raw)
        assertNull(parseTime("Your driver is on the way"))
    }

    @Test
    fun `chronometer wins over critical text, which wins over the text, and only ongoing notifications count`() {
        val n = note(text = "in 3 min", chronometer = true, criticalText = "5 min")
        assertEquals(CountdownValue.Running(Chrono(1_000_000, true)), n.countdownValue())
        assertEquals(CountdownValue.Text("5 min"), n.copy(chronometer = false).countdownValue())
        assertEquals(CountdownValue.Text("3 min"), n.copy(chronometer = false, criticalText = null).countdownValue())
        assertEquals("1:30", Chrono(1_090_000, true).text(1_000_000))
        assertEquals(false, n.copy(ongoing = false).mayCount())
    }
}
