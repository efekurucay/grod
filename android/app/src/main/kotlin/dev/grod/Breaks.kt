package dev.grod

import android.content.Context
import java.time.LocalDate

/** Planned breaks (docs/rules.md, "Scroll pause", item 7): few a day, each short, so a break stays a choice. */
object PlannedBreaks {
    const val PER_DAY = 3
    const val MAX_MINUTES = 15
}

/** Planned breaks taken on [day] (local date). Pure, so it is unit tested. */
data class BreakUse(val day: String, val taken: Int) {
    fun left(today: String): Int = (PlannedBreaks.PER_DAY - takenOn(today)).coerceAtLeast(0)

    fun take(today: String): BreakUse = BreakUse(today, takenOn(today) + 1)

    /** Local midnight starts the count over. */
    private fun takenOn(today: String): Int = if (day == today) taken else 0
}

/** Keeps [BreakUse] on the phone, so breaks taken survive a restart. */
class BreakStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("grod.breaks", Context.MODE_PRIVATE)

    var use: BreakUse
        get() = BreakUse(prefs.getString(K_DAY, "").orEmpty(), prefs.getInt(K_TAKEN, 0))
        set(value) = prefs.edit().putString(K_DAY, value.day).putInt(K_TAKEN, value.taken).apply()

    fun left(): Int = use.left(today())

    fun take() {
        use = use.take(today())
    }

    private fun today(): String = LocalDate.now().toString()

    private companion object {
        const val K_DAY = "day"
        const val K_TAKEN = "taken"
    }
}
