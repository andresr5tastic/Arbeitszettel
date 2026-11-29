package com.example.arbeitszettel.model

data class TimeRow(
    val timeSlots: List<String> = List(10) { "" }, // 5 pairs: [von, bis, von, bis, von, bis, von, bis, von, bis]
    val remark: String = ""
)

data class WeekData(
    val rows: List<TimeRow> = List(12) { TimeRow() }
)

data class TimeCardState(
    val name: String = "",
    val percentStr: String = "60",
    val baseHoursStr: String = "39",
    val startDateStr: String = "",
    val initialCarryStr: String = "0,00",
    val remarks: List<String> = emptyList(),
    val weeks: List<WeekData> = List(4) { WeekData() },
    val selectedWeekIndex: Int = 0,
    val selectedDayIndex: Int = 0,
    val exportDir: String = "",
    val lastStartDate: String? = null
)

val DAYS = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
val DAYS_SHORT = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
val ROWS_PER_DAY = listOf(2, 2, 2, 2, 2, 1, 1)
val ROW_COUNT = ROWS_PER_DAY.sum() // 12

val PAIR_TITLES = listOf(
    "Arbeit am Kind 1",
    "Arbeit am Kind 2",
    "Verfügungszeit 1",
    "Verfügungszeit 2",
    "Elternarbeit"
)

val ROW_DAY_INDICES: List<Int> = buildList {
    ROWS_PER_DAY.forEachIndexed { dayIdx, count ->
        repeat(count) { add(dayIdx) }
    }
}

val ROW_IS_FIRST_OF_DAY: List<Boolean> = buildList {
    ROWS_PER_DAY.forEach { count ->
        repeat(count) { subIdx -> add(subIdx == 0) }
    }
}

fun getRowIndicesForDay(dayIndex: Int): List<Int> {
    return when (dayIndex) {
        in 0..4 -> listOf(2 * dayIndex, 2 * dayIndex + 1)
        5 -> listOf(10)
        6 -> listOf(11)
        else -> emptyList()
    }
}
