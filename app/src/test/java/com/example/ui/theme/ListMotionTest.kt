package com.example.ui.theme

import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.unit.IntOffset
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
        // Мягкий старт: проекты гаснут по очереди, а не почти все разом
        assertTrue(ThingsListMotion.shiftTimeAt(0.85f) > 100)
    }

    @Test
    fun leavingRowFadesWhileNeighboursRise() {
        val fade = ThingsListMotion.fadeOut as TweenSpec<Float>
        val rise = ThingsListMotion.shift(ListChange.LEFT) as TweenSpec<IntOffset>
        assertEquals(ThingsMotion.SLOW, fade.durationMillis)
        assertEquals(fade.durationMillis, rise.durationMillis)
        // Надпись «пусто» — только после того, как строка погасла
        assertEquals(fade.durationMillis, (ThingsListMotion.fadeInAfterExit as TweenSpec<Float>).delay)
        // Свёрнутая область — в темпе очереди проектов (cascadeFade)
        val collapse = ThingsListMotion.shift(ListChange.AREA_TOGGLED) as TweenSpec<IntOffset>
        assertEquals(ThingsListMotion.shiftTimeAt(1f), collapse.durationMillis)
    }

    @Test
    fun listChangeTellsLeaveFromMoveAndInsert() {
        // Задача переехала в «Вечер», заодно появился заголовок раздела — не уход
        assertEquals(ListChange.OTHER, listChange(listOf("a", "b", "c"), listOf("b", "c", "evening", "a")))
        // Переезд, при котором опустевший раздел потерял заголовок, — тоже не уход
        assertEquals(ListChange.OTHER, listChange(listOf("a", "evening", "b"), listOf("b", "a")))
        // Задача ушла (выполнена, другой день) — уход
        assertEquals(ListChange.LEFT, listChange(listOf("a", "b", "c"), listOf("a", "c")))
        // Новая задача и ничего не изменилось — остальное
        assertEquals(ListChange.OTHER, listChange(listOf("a", "b"), listOf("a", "new", "b")))
        assertEquals(ListChange.OTHER, listChange(listOf("a", "b"), listOf("a", "b")))
        assertEquals(ListChange.OTHER, listChange(emptyList(), listOf("a")))
    }
}
