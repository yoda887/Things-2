package com.example.domain.usecase.task

import com.example.data.model.Item
import org.junit.Assert.assertEquals
import org.junit.Test

/** Копия задачи встаёт сразу под оригиналом и тогда, когда под ним уже стоят прежние копии */
class LoweredForCopyTest {

    private fun task(id: String, created: Long, sortOrder: Int = 0, status: Int = 0) =
        Item(id = id, title = id, sortOrder = sortOrder, creationDate = created, status = status)

    /** Список после дублирования [id]: порядок базы — sortOrder, при равном — новые сверху */
    private fun duplicated(items: List<Item>, id: String, copyId: String): List<Item> {
        val original = items.first { it.id == id }
        val lowered = loweredForCopy(original, items).associateBy { it.id }
        val copy = original.copy(id = copyId, creationDate = duplicateCreationDate(original.creationDate))
        // Копия — последней: при равном времени она осталась бы внизу
        return (items.map { lowered[it.id] ?: it } + copy)
            .sortedWith(compareBy<Item> { it.sortOrder }.thenByDescending { it.creationDate })
    }

    @Test
    fun everyCopyRightUnderItsOriginal() {
        var list = listOf(task("a", 500), task("b", 400))
        list = duplicated(list, "a", "a1")
        list = duplicated(list, "a", "a2")
        list = duplicated(list, "a1", "a11")
        assertEquals(listOf("a", "a2", "a1", "a11", "b"), list.map { it.id })
    }

    /** Копии, сделанные до этого правила: у всех одно время создания */
    @Test
    fun copiesWithEqualTime() {
        val list = listOf(task("a", 500), task("a1", 499), task("a2", 499), task("b", 499))
        assertEquals(listOf("a", "a1", "n", "a2", "b"), duplicated(list, "a1", "n").map { it.id })
    }

    @Test
    fun othersStayUntouched() {
        val items = listOf(task("a", 500), task("done", 499, status = Item.STATUS_COMPLETED), task("b", 400), task("c", 499, sortOrder = 1))
        assertEquals(emptyList<Item>(), loweredForCopy(items[0], items))
    }
}
