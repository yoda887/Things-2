package com.example.ui.screens.home.components

import com.example.domain.lists.LogbookList
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Заголовок раздела «Журнала»: «Сегодня», «Вчера» или месяц. */
data class LogbookHeaderItem(val start: Long, val label: String) {
    val key: String get() = TaskListKeys.LOGBOOK_HEADER_PREFIX + start
}

/** Строки экрана «Журнал»: заголовок раздела, затем закрытое в нём (правила — в [LogbookList]). */
object LogbookScreen {

    fun rows(
        sections: List<LogbookList.Section>,
        todayLabel: String,
        yesterdayLabel: String,
        now: Calendar = Calendar.getInstance(),
        // Строки раздела под заголовком — экран может спрятать часть под плашку
        entries: (LogbookList.Section) -> List<Any> = { it.entries }
    ): List<Any> = buildList {
        val locale = Locale.getDefault()
        val monthFormat = SimpleDateFormat("LLLL", locale)
        val monthYearFormat = SimpleDateFormat("LLLL yyyy", locale)
        val currentYear = now.get(Calendar.YEAR)
        sections.forEach { section ->
            val label = when (section.period) {
                LogbookList.Period.TODAY -> todayLabel
                LogbookList.Period.YESTERDAY -> yesterdayLabel
                LogbookList.Period.MONTH ->
                    (if (section.year == currentYear) monthFormat else monthYearFormat).format(Date(section.start))
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            }
            add(LogbookHeaderItem(section.start, label))
            addAll(entries(section))
        }
    }

    /**
     * Строки раздела: длинный — первые [LogbookList.SECTION_LIMIT] и плашка «Показать ещё N» ([more]); раскрытый
     * (ключ плашки в [expanded]) — всё и та же плашка «Скрыть» ([less]).
     */
    fun folded(section: LogbookList.Section, expanded: Set<String>, more: (Int) -> String, less: String): List<Any> {
        val key = TaskListKeys.LIST_TOGGLE_PREFIX + "logbook_" + section.start
        val hidden = section.entries.size - LogbookList.SECTION_LIMIT
        return when {
            hidden <= 0 -> section.entries
            key in expanded -> section.entries + ListToggleItem(key, less)
            else -> section.entries.take(LogbookList.SECTION_LIMIT) + ListToggleItem(key, more(hidden))
        }
    }
}
