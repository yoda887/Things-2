package com.example.domain.edits

import com.example.data.model.ChecklistItem
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class TaskConversionsTest {

    @Test
    fun taskInProject_becomesProjectInItsArea_checklistBecomesTasks() {
        val task = Item(id = "t", title = "Ремонт", notes = "n", projectId = "p", headingId = "h", start = Item.START_TODAY, dueDate = 5L)
        val checklist = listOf(
            ChecklistItem(id = "c2", itemId = "t", title = "Второй", isCompleted = true, sortOrder = 1),
            ChecklistItem(id = "c1", itemId = "t", title = "Первый", sortOrder = 0),
        )
        var n = 0
        val result = TaskConversions.toProject(ItemWithChecklist(task, checklist), projectAreaId = "a", now = 9L) { "new${n++}" }

        with(result.project) {
            assertEquals(listOf("t", Item.TYPE_PROJECT, "Ремонт", "n", "a", Item.START_TODAY, 5L), listOf(id, type, title, notes, areaId, start, dueDate))
            assertNull(projectId)
            assertNull(headingId)
        }
        assertEquals(listOf("Первый", "Второй"), result.tasks.map { it.title })
        assertEquals(listOf("t", "t"), result.tasks.map { it.projectId })
        assertEquals(listOf(Item.STATUS_OPEN, Item.STATUS_COMPLETED), result.tasks.map { it.status })
        assertEquals(listOf(null, 9L), result.tasks.map { it.stopDate })
    }

    @Test
    fun inboxTask_becomesAnytimeProject_areaTaskStaysInArea_repeatNotConverted() {
        assertEquals(Item.START_ANYTIME, TaskConversions.toProject(ItemWithChecklist(Item(id = "i")), null).project.start)
        assertEquals("a", TaskConversions.toProject(ItemWithChecklist(Item(id = "i", areaId = "a", start = Item.START_ANYTIME)), null).project.areaId)
        assertFalse(TaskConversions.canConvert(Item(id = "r", repeatTemplateId = "tpl")))
        assertFalse(TaskConversions.canConvert(Item(id = "r", type = Item.TYPE_TEMPLATE)))
    }
}
