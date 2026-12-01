package sk.vladko.pill.rules

// Pure Kotlin: finds the time an ongoing notification (ride, parking, delivery) counts toward and reads it out of the Note.

/** A running chronometer: it counts from [baseWallMs] (the notification's `when`), down to it when [down]. */
data class Chrono(
    val baseWallMs: Long,
    val down: Boolean,
) {
    /** "m:ss", or "h:mm:ss" from one hour on. A countdown stops at zero. */
    fun text(nowMs: Long): String {
        val s = (if (down) baseWallMs - nowMs else nowMs - baseWallMs).coerceAtLeast(0) / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }
}

/** What the pill shows right of the camera hole for a countdown notification. */
sealed interface CountdownValue {
    /** Ticks by itself. */
    data class Running(
        val chrono: Chrono,
    ) : CountdownValue

    /** Shown as the app wrote it; the app updates it. */
    data class Text(
        val text: String,
    ) : CountdownValue
}

/** A time found in a title or text, with the text exactly as written. */
data class ParsedTime(
    val raw: String,
    val hours: Int,
    val minutes: Int,
    val seconds: Int?,
)

private val CLOCK_TIME = Regex("""(?<![\d:])(\d{1,2}):(\d{2})(?::(\d{2}))?(?![\d:])""")
private val HOURS_MINUTES =
    Regex(
        """(?<![\p{L}\d])(\d{1,2})\s?(?:h|hr|hrs|hour|hours)(?![\p{L}\d])(?:\s?(\d{1,2})\s?(?:m|min|mins|minute|minutes)(?![\p{L}\d]))?""",
    )
private val MINUTES = Regex("""(?<![\p{L}\d])(\d{1,3})\s?(?:m|min|mins|minute|minutes)(?![\p{L}\d])""")

/** The first time in [text]: "01:25:10", "1 h 20 min", "3 min"; null when there is none. */
fun parseTime(text: String): ParsedTime? {
    val found =
        listOfNotNull(
            CLOCK_TIME
                .find(
                    text,
                )?.let { ParsedTime(it.value, it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toIntOrNull()) },
            HOURS_MINUTES.find(text)?.let { ParsedTime(it.value, it.groupValues[1].toInt(), it.groupValues[2].toIntOrNull() ?: 0, null) },
            MINUTES.find(text)?.let { ParsedTime(it.value, 0, it.groupValues[1].toInt(), null) },
        )
    return found.minByOrNull { text.indexOf(it.raw) }
}

/** An ongoing notification the other sources do not own: not music, call, alarm or navigation. */
fun Note.mayCount(): Boolean = ongoing && !style.contains("MediaStyle") && category !in setOf("call", "alarm", "navigation", "transport")

/** The time to show, by order: a chronometer, Android 16's short critical text, then the first time in the title or text. */
fun Note.countdownValue(): CountdownValue? =
    when {
        chronometer && whenMs > 0 -> CountdownValue.Running(Chrono(whenMs, chronometerCountDown))
        criticalText != null -> CountdownValue.Text(criticalText)
        else -> listOfNotNull(title, text).firstNotNullOfOrNull { parseTime(it) }?.let { CountdownValue.Text(it.raw) }
    }
