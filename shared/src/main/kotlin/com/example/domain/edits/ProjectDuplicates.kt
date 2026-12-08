package com.example.domain.edits

import com.example.data.model.Item

/**
 * Места проектов после дублирования нескольких проектов сразу: каждая копия встаёт сразу после своего исходного,
 * места всех перенумеровываются по порядку — иначе копия могла делить место со следующим проектом и вставать
 * после него. Закреплено тестами ProjectDuplicatesTest.
 */
object ProjectDuplicates {

    /** [copyOrder] — место копии по id исходного; [renumbered] — существующие проекты, у которых место изменилось */
    data class Plan(val copyOrder: Map<String, Int>, val renumbered: List<Item>)

    /**
     * [orderedProjects] — все проекты в порядке списков; [originals] — дублируемые. Исходный, которого нет в
     * [orderedProjects], даёт копии место сразу после своего.
     */
    fun plan(orderedProjects: List<Item>, originals: List<Item>): Plan {
        val copyOf = originals.map { it.id }.toSet()
        val copyOrder = HashMap<String, Int>()
        val renumbered = ArrayList<Item>()
        var index = 0
        for (project in orderedProjects) {
            if (project.sortOrder != index) renumbered += project.copy(sortOrder = index)
            index++
            if (project.id in copyOf) copyOrder[project.id] = index++
        }
        originals.forEach { copyOrder.putIfAbsent(it.id, it.sortOrder + 1) }
        return Plan(copyOrder, renumbered)
    }
}
