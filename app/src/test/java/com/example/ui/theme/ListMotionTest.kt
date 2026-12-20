package com.example.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListMotionTest {
    @Test
    fun shiftTimeCoversWholeShiftInOrder() {
        assertEquals(0, ThingsListMotion.shiftTimeAt(0f))
        assertEquals(ThingsMotion.STANDARD, ThingsListMotion.shiftTimeAt(1f))
        val times = (0..10).map { ThingsListMotion.shiftTimeAt(it / 10f) }
        assertEquals(times.sorted(), times)
        // Резкий старт, как в эталоне Things 3: ~85 % пути — за первые 100 мс
        assertTrue(ThingsListMotion.shiftTimeAt(0.85f) <= 100)
        assertTrue(ThingsListMotion.shiftTimeAt(0.5f) < ThingsMotion.STANDARD / 2)
        // Соседи ушедшей строки — мягче: к 100 мс не закрывают её место
        assertTrue(ThingsListMotion.shiftTimeAt(0.85f, ThingsListMotion.leaveEasing) > 100)
    }

    @Test
    fun listChangeTellsMoveFromLeaveAndInsert() {
        // Задача переехала в «Вечер», заодно появился заголовок раздела — переезд
        assertEquals(ListChange.MOVED, listChange(listOf("a", "b", "c"), listOf("b", "c", "evening", "a")))
        // Задача ушла (выполнена, другой день) — уход
        assertEquals(ListChange.LEFT, listChange(listOf("a", "b", "c"), listOf("a", "c")))
        // Новая задача и ничего не изменилось — остальное
        assertEquals(ListChange.OTHER, listChange(listOf("a", "b"), listOf("a", "new", "b")))
        assertEquals(ListChange.OTHER, listChange(listOf("a", "b"), listOf("a", "b")))
        assertEquals(ListChange.OTHER, listChange(emptyList(), listOf("a")))
    }
}
