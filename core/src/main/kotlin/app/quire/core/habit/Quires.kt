package app.quire.core.habit

/**
 * Days read, counted in quires.
 *
 * A quire is a gathering of folded sheets, and here one day of reading folds one
 * sheet. Seven sheets make a quire. It is the same number as [HabitStats.daysRead] in
 * a different shape, and it is worth having for what it does not do: a streak falls
 * back to nothing after a bad week, and this never goes down.
 */
data class Quires(
    /** Gatherings already complete. */
    val bound: Int,
    /** Sheets in the one being folded, `1..7`, or `0` before the first day. */
    val sheets: Int,
) {
    /** Days of reading left before the open one is complete. */
    val left: Int get() = SHEETS - sheets

    /** Whether the day just read was the one that completed a gathering. */
    val justBound: Boolean get() = sheets == SHEETS

    companion object {
        /** The most a quire has ever needed to be, for a week to fit in it. */
        const val SHEETS = 7

        /**
         * The seventh day shows a full quire rather than an empty new one. Rolling
         * over at once would mean the reader never sees the thing they finished.
         */
        fun of(daysRead: Int): Quires {
            if (daysRead <= 0) return Quires(bound = 0, sheets = 0)
            val sheets = (daysRead - 1) % SHEETS + 1
            return Quires(
                bound = if (sheets == SHEETS) daysRead / SHEETS else (daysRead - sheets) / SHEETS,
                sheets = sheets,
            )
        }
    }
}
