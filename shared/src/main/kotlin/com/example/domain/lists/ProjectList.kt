package com.example.domain.lists

import com.example.data.model.DayBounds
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.data.model.RecurrenceRule

/** Проект: какие задачи, его открытые заголовки и порядок задач по заголовкам. Закреплено тестами ProjectScreenTest. */
object ProjectList {

    fun includes(item: Item, projectId: String?): Boolean =
        projectId != null && item.projectId == projectId && !item.isClosed

    /**
     * Сколько записей удалится вместе с проектом — для предупреждения: его задачи (и выполненные) и заголовки.
     * Удаляет их база каскадом по projectId; лежащие в корзине не считаются — пользователь их в проекте не видит.
     */
    fun contentCount(projectId: String, tasks: List<Item>, headings: List<Item>): Int =
        tasks.count { it.projectId == projectId && !it.trashed } + headings.count { it.projectId == projectId && !it.trashed }

    /**
     * Сколько открытых задач у проектов [projectIds] — для вопроса при завершении проекта («Тут ще N завдань, які
     * ви не завершили»). Задачи в корзине и подзаголовки не считаются. Нет открытых — проект завершается сразу.
     */
    fun openTaskCount(projectIds: Collection<String>, tasks: List<Item>): Int =
        tasks.count { it.projectId in projectIds && it.status == Item.STATUS_OPEN && !it.trashed && !it.isHeading }

    /** Открытые заголовки проекта по порядку. */
    fun headings(all: List<Item>, projectId: String?): List<Item> =
        all.filter { projectId != null && it.projectId == projectId && it.status == Item.STATUS_OPEN && !it.trashed }
            .sortedBy { it.sortOrder }

    /**
     * Задачи в порядке экрана: сначала без заголовка, затем под каждым заголовком. Внутри каждой части, как в
     * Things, более поздние ([isLater]) — в её конце: сначала запланированные, по дате старта, за ними «Когда-нибудь»;
     * остальные — в прежнем порядке.
     */
    fun order(
        tasks: List<ItemWithChecklist>,
        headings: List<Item>,
        bounds: DayBounds = DayBounds.now(),
        rules: Map<String, RecurrenceRule> = emptyMap()
    ): List<ItemWithChecklist> {
        val headingIds = headings.map { it.id }
        return tasks.sortedWith(
            compareBy<ItemWithChecklist>(
                { HeadingOrder.groupOf(it.item, headingIds) },
                { laterRank(it.item, bounds, rules) },
                { if (laterRank(it.item, bounds, rules) == LATER_SCHEDULED) RepeatingList.dayOf(it.item, rules) else null }
            )
        )
    }

    /**
     * Более поздняя задача проекта — её прячет переключатель «Скрыть более поздние»: запланирована на дату после
     * сегодня или отложена на «Когда-нибудь». Шаблон повтора — по дню его ближайшей копии ([rules]), как в тегах.
     */
    fun isLater(item: Item, bounds: DayBounds, rules: Map<String, RecurrenceRule> = emptyMap()): Boolean =
        laterRank(item, bounds, rules) != NOT_LATER

    private const val NOT_LATER = 0
    private const val LATER_SCHEDULED = 1
    private const val LATER_SOMEDAY = 2

    private fun laterRank(item: Item, bounds: DayBounds, rules: Map<String, RecurrenceRule>): Int = when {
        item.start == Item.START_SOMEDAY -> LATER_SOMEDAY
        RepeatingList.includes(item) ->
            if (RepeatingList.dayOf(item, rules)?.let { it > bounds.endOfToday } == true) LATER_SCHEDULED else NOT_LATER
        bounds.isUpcoming(item) -> LATER_SCHEDULED
        else -> NOT_LATER
    }
}
