package com.example.domain.usecase.project

import com.example.data.model.Item
import org.junit.Assert.assertEquals
import org.junit.Test

/** Завершение проекта: его открытые задачи закрываются выполненными или — «Позначити скасованими» — отменёнными. */
class CompleteProjectTest {

    private val project = Item(id = "p", title = "p", type = Item.TYPE_PROJECT)
    private val tasks = listOf(
        Item(id = "open", title = "open", projectId = "p"),
        Item(id = "done", title = "done", projectId = "p", status = Item.STATUS_COMPLETED),
        Item(id = "other", title = "other", projectId = "x"),
        Item(id = "h", title = "h", projectId = "p", type = Item.TYPE_HEADING)
    )

    @Test
    fun openTasks_completed() {
        val closed = closedOpenTasks(project, tasks, cancel = false, now = 5)
        assertEquals(listOf("open"), closed.map { it.id })
        assertEquals(Item.STATUS_COMPLETED, closed.single().status)
        assertEquals(5L, closed.single().stopDate)
    }

    @Test
    fun openTasks_canceled() {
        assertEquals(Item.STATUS_CANCELLED, closedOpenTasks(project, tasks, cancel = true, now = 5).single().status)
    }
}
