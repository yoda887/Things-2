package com.example.ui.screens.home.inlineeditor.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/** Подпись дедлайна в списках: до двух недель — днями, дальше — датой, далёкие следующие годы — годом. */
class DueLabelsTest {

    private val today = LocalDate.of(2026, 10, 31)

    @Test
    fun showsDate_afterTwoWeeks() {
        // Things, 27 декабря: 10 января — «14d left», 11 января — «11/01»
        val dec27 = LocalDate.of(2026, 12, 27)
        assertFalse(DueLabels.showsDate(dec27, LocalDate.of(2027, 1, 10)))
        assertTrue(DueLabels.showsDate(dec27, LocalDate.of(2027, 1, 11)))
        // Просроченный — днями
        assertFalse(DueLabels.showsDate(today, LocalDate.of(2026, 9, 1)))
    }

    @Test
    fun dateText_monthName_orDigits_withoutYear() {
        assertEquals("5 Dec", DueLabels.dateText(LocalDate.of(2026, 12, 5), monthName = true, locale = Locale.ENGLISH))
        assertEquals("5.1.", DueLabels.dateText(LocalDate.of(2027, 1, 5), monthName = false, locale = Locale.ENGLISH))
    }

    @Test
    fun yearOnly_fromMonthAfterThreeMonths() {
        // Things, 27 декабря: 31 марта — «31/03», 1 апреля — «2027»
        val dec27 = LocalDate.of(2026, 12, 27)
        assertFalse(DueLabels.showsYearOnly(dec27, LocalDate.of(2027, 3, 31)))
        assertTrue(DueLabels.showsYearOnly(dec27, LocalDate.of(2027, 4, 1)))
        // Граница движется с месяцем: в октябре — уже с февраля
        assertFalse(DueLabels.showsYearOnly(today, LocalDate.of(2027, 1, 31)))
        assertTrue(DueLabels.showsYearOnly(today, LocalDate.of(2027, 2, 1)))
    }

    @Test
    fun yearOnly_neverForThisYear() {
        assertFalse(DueLabels.showsYearOnly(LocalDate.of(2027, 1, 10), LocalDate.of(2027, 11, 15)))
    }

    @Test
    fun editorDate_weekdayThisYear_yearOtherYear() {
        assertEquals("Thu 10 Dec", DueLabels.editorDateText(LocalDate.of(2026, 12, 10), today, Locale.ENGLISH))
        assertEquals("1 Jan 2027", DueLabels.editorDateText(LocalDate.of(2027, 1, 1), today, Locale.ENGLISH))
    }
}
