package com.example.domain.edits

import com.example.data.model.Item
import org.junit.Assert.assertEquals
import org.junit.Test

/** Копии нескольких проектов — каждая сразу после своего исходного, места всех по порядку и без совпадений */
class ProjectDuplicatesTest {

    private fun project(id: String, sortOrder: Int) = Item(id = id, title = id, sortOrder = sortOrder)

    /** Порядок проектов после дублирования: существующие с новыми местами и копии ("id'") */
    private fun orderAfter(all: List<Item>, originals: List<Item>): List<String> {
        val plan = ProjectDuplicates.plan(all, originals)
        val renumbered = plan.renumbered.associateBy { it.id }
        val existing = all.map { (renumbered[it.id] ?: it).let { p -> p.id to p.sortOrder } }
        val copies = plan.copyOrder.map { (id, order) -> "$id'" to order }
        val orders = (existing + copies).map { it.second }
        assertEquals("места не совпадают", orders.size, orders.toSet().size)
        return (existing + copies).sortedBy { it.second }.map { it.first }
    }

    @Test
    fun severalProjects_eachCopyRightAfterItsOriginal() {
        val all = listOf(project("a", 0), project("b", 1), project("c", 2), project("d", 3))
        assertEquals(listOf("a", "a'", "b", "c", "c'", "d"), orderAfter(all, listOf(all[0], all[2])))
    }

    @Test
    fun equalPlaces_renumberedInListOrder() {
        // Места совпадают (порядок списков решает более новый) — нумерация по порядку, копия не делит место
        val all = listOf(project("a", 5), project("b", 5), project("c", 5))
        assertEquals(listOf("a", "b", "b'", "c"), orderAfter(all, listOf(all[1])))
    }

    @Test
    fun unchangedPlaces_notRewritten() {
        val all = listOf(project("a", 0), project("b", 1), project("c", 3))
        val plan = ProjectDuplicates.plan(all, listOf(all[2]))
        // a и b уже на своих местах — перезаписывается только c
        assertEquals(listOf("c"), plan.renumbered.map { it.id })
        assertEquals(3, plan.copyOrder["c"])
    }

    @Test
    fun originalNotInList_copyRightAfterItsPlace() {
        val loose = project("x", 7)
        val plan = ProjectDuplicates.plan(listOf(project("a", 0)), listOf(loose))
        assertEquals(8, plan.copyOrder["x"])
        assertEquals(emptyList<Item>(), plan.renumbered)
    }
}
