package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LeaveQueueTest {
    private val queue = LeaveQueue<String>()
    private fun show(rows: String, immediate: Boolean = false) =
        rows.map { it.toString() }.let { queue.show(it, it, immediate) }.joinToString("")

    @Test
    fun nextLeaveWaitsForCurrentOne() {
        assertEquals("abcdef", show("abcdef"))
        assertEquals("acdef", show("acdef"))
        // Соседи ещё поднимаются — следующая задача уходит после них
        assertEquals("acdef", show("acef"))
        assertEquals("acdef", show("ace"))
        queue.finished()
        assertEquals("ace", show("ace"))
        assertTrue(queue.isLeaving)
        assertEquals(2, queue.generation)
    }

    @Test
    fun insertAndMoveDoNotStartQueue() {
        show("abc")
        assertEquals("abxc", show("abxc"))
        assertEquals("bxca", show("bxca"))
        assertFalse(queue.isLeaving)
    }

    @Test
    fun immediateChangeDoesNotWait() {
        show("abc")
        show("ac")
        // Редактор или перетаскивание
        assertEquals("anc", show("anc", immediate = true))
    }

    @Test
    fun emptyListDoesNotHoldNewRows() {
        show("a")
        assertEquals("", show(""))
        assertEquals("b", show("b"))
    }
}
