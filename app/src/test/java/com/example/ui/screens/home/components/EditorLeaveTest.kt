package com.example.ui.screens.home.components

import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorLeaveTest {
    private fun task(id: String) = ItemWithChecklist(Item(id = id, title = id))

    @Test
    fun sectionHeaderLeavesOnlyWithItsLastRow() {
        // Последняя задача раздела: заголовок уйдёт вместе с ней
        assertTrue(leavesSectionEmpty(listOf(task("a"), "evening", task("b")), "b"))
        assertTrue(leavesSectionEmpty(listOf("evening", task("b"), "other", task("c")), "b"))
        // Последняя в списке — на её месте появится «пусто»
        assertTrue(leavesSectionEmpty(listOf(task("a")), "a"))
        // В разделе остаются задачи или проекты
        assertFalse(leavesSectionEmpty(listOf("evening", task("b"), task("c")), "b"))
        assertFalse(leavesSectionEmpty(listOf("evening", Item(id = "p", title = "p"), task("c")), "c"))
        // Над задачей нет заголовка, ниже — другой раздел
        assertFalse(leavesSectionEmpty(listOf(task("a"), "evening", task("b")), "a"))
        // Заголовок проекта остаётся и без задач
        assertFalse(leavesSectionEmpty(listOf(ProjectHeadingItem(Item(id = "h", title = "h")), task("a")), "a"))
        assertFalse(leavesSectionEmpty(listOf(task("a")), "нет такой"))
    }
}
