package com.example.ui.screens.home.inlineeditor.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.R

/**
 * Дедлайн на карточке в списке, как в Things: просроченный — «5 дн. тому», сегодня, до двух недель — «залиш. 8 дн.»,
 * дальше — датой без года («11 січ.»), далёкий дедлайн следующих лет — только годом ([DueLabels]).
 */
@Composable
fun listDueText(dueDate: Long): String {
    val today = java.time.LocalDate.now()
    val due = dueDay(dueDate)
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, due).toInt()
    return when {
        days < 0 -> stringResource(R.string.due_list_days_ago, -days)
        days == 0 -> stringResource(R.string.due_today)
        DueLabels.showsYearOnly(today, due) -> due.year.toString()
        DueLabels.showsDate(today, due) ->
            DueLabels.dateText(due, com.example.ui.components.LocalDatesWithMonthName.current, java.util.Locale.getDefault())
        else -> stringResource(R.string.due_list_days_left, days)
    }
}

/**
 * Сколько осталось до дедлайна — в раскрытой задаче и свойствах проекта, как в Things («40 days left»):
 * «залишилося 40 днів», «сьогодні», просроченный — «5 днів тому».
 */
@Composable
fun editorDueRelativeText(dueDate: Long): String {
    val days = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), dueDay(dueDate)).toInt()
    return when {
        days < 0 -> pluralStringResource(R.plurals.due_days_ago, -days, -days)
        days == 0 -> stringResource(R.string.due_today)
        else -> pluralStringResource(R.plurals.due_days_left, days, days)
    }
}

private fun dueDay(dueDate: Long): java.time.LocalDate =
    java.time.Instant.ofEpochMilli(dueDate).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

/** Дата дедлайна в раскрытой задаче и свойствах проекта ([DueLabels.editorDateText]) */
fun editorDueDateText(dueDate: Long): String {
    return DueLabels.editorDateText(dueDay(dueDate), java.time.LocalDate.now(), java.util.Locale.getDefault())
}

/** Правило подписи дедлайна в списках. Закреплено тестами DueLabelsTest. */
object DueLabels {

    /** Датой — дедлайн дальше двух недель; до 14-го дня включительно — днями */
    fun showsDate(today: java.time.LocalDate, due: java.time.LocalDate): Boolean = due.isAfter(today.plusDays(DAYS_LEFT_LIMIT))

    /**
     * Только год, как в Things: от сегодня отсчитываются три месяца, до конца этого месяца — ещё датой, с 1-го числа
     * следующего — годом (27 декабря: 31 марта — «31.3.», 1 апреля — «2027»). Дедлайн этого года — всегда датой:
     * по одному текущему году не понять, когда срок.
     */
    fun showsYearOnly(today: java.time.LocalDate, due: java.time.LocalDate): Boolean =
        due.year > today.year && java.time.YearMonth.from(due) > java.time.YearMonth.from(today).plusMonths(DATE_MONTHS)

    /**
     * Дата в раскрытой задаче и свойствах проекта, как в Things: в этом году — с днём недели «Чт 10 груд.»,
     * в другом — с годом, без дня недели: «1 січ. 2027»
     */
    fun editorDateText(due: java.time.LocalDate, today: java.time.LocalDate, locale: java.util.Locale): String {
        val pattern = if (due.year == today.year) "EEE d MMM" else "d MMM yyyy"
        val date = java.util.Date.from(due.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant())
        return java.text.SimpleDateFormat(pattern, locale).format(date).replaceFirstChar { it.titlecase(locale) }
    }

    private const val DAYS_LEFT_LIMIT = 14L
    private const val DATE_MONTHS = 3L

    /** «5 груд.» или цифрами «5.12.», как даты в списках (настройка [monthName]). Без года — и для следующего, как в Things */
    fun dateText(due: java.time.LocalDate, monthName: Boolean, locale: java.util.Locale): String {
        val date = java.util.Date.from(due.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant())
        return java.text.SimpleDateFormat(if (monthName) "d MMM" else "d.M.", locale).format(date)
    }
}
