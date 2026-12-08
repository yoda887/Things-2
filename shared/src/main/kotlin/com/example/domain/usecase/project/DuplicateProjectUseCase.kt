package com.example.domain.usecase.project

import com.example.data.model.ChecklistItem
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.domain.edits.ProjectDuplicates
import com.example.domain.repository.ITaskRepository
import com.example.domain.usecase.task.withoutRepeat
import java.util.UUID
import javax.inject.Inject

/**
 * Сценарий использования (Use Case) для дублирования проектов.
 */
class DuplicateProjectUseCase @Inject constructor(private val repository: ITaskRepository) {

    /** Копия одного проекта — см. [invoke] для нескольких */
    suspend operator fun invoke(
        project: Item,
        headings: List<Item>,
        projectTasks: List<ItemWithChecklist>,
        orderedProjects: List<Item> = emptyList()
    ) = invoke(listOf(project), headings, projectTasks, orderedProjects)

    /**
     * Создаёт копии [projects] с их заголовками и задачами (с чек-листами и тегами) под новыми UUID. Задачи копии
     * остаются под копиями своих заголовков; каждая копия встаёт сразу после своего исходного ([ProjectDuplicates]).
     *
     * Всё — одной транзакцией и пачками: раньше каждый проект записывался отдельно, а каждая его задача — отдельной
     * записью с проверкой заголовка (чтение всей базы) и своим чтением справочника тегов. Копии появлялись через
     * заметную паузу и по одной.
     *
     * [orderedProjects] — все проекты в порядке списков (место, при равном — более новый раньше).
     */
    suspend operator fun invoke(
        projects: List<Item>,
        headings: List<Item>,
        tasks: List<ItemWithChecklist>,
        orderedProjects: List<Item> = emptyList()
    ) {
        val originals = projects.distinctBy { it.id }
        if (originals.isEmpty()) return
        val now = System.currentTimeMillis()
        // Дубликат повторяющегося проекта (шаблона или копии) — обычный проект с обычными задачами, без повтора
        fun Item.fresh(id: String) = withoutRepeat().copy(
            id = id,
            googleTaskId = null,
            googleTaskListId = null,
            creationDate = now,
            modificationDate = now
        )
        val plan = ProjectDuplicates.plan(orderedProjects, originals)

        val newItems = ArrayList<Item>()
        val checklists = ArrayList<ChecklistItem>()
        val tagsByItem = HashMap<String, List<String>>()
        fun add(item: Item) {
            newItems += item
            if (item.tags.isNotEmpty()) tagsByItem[item.id] = item.tags
        }
        for (project in originals) {
            val newProjectId = UUID.randomUUID().toString()
            add(project.fresh(newProjectId).copy(sortOrder = plan.copyOrder.getValue(project.id)))
            val headingIds = headings.filter { it.projectId == project.id }.associate { it.id to UUID.randomUUID().toString() }
            headings.filter { it.id in headingIds }.forEach { heading ->
                add(heading.fresh(headingIds.getValue(heading.id)).copy(projectId = newProjectId))
            }
            tasks.filter { it.item.projectId == project.id }.forEach { wrapper ->
                val newId = UUID.randomUUID().toString()
                add(wrapper.item.fresh(newId).copy(
                    projectId = newProjectId,
                    headingId = wrapper.item.headingId?.let { headingIds[it] }
                ))
                wrapper.checklist.mapTo(checklists) { it.copy(id = UUID.randomUUID().toString(), itemId = newId) }
            }
        }

        repository.inTransaction {
            val renumbered = plan.renumbered.map { it.copy(modificationDate = now) }
            if (renumbered.isNotEmpty()) repository.insertTasks(renumbered)
            // Проекты, заголовки и задачи — одной пачкой и в этом порядке: заголовки копий сверяются с проектами
            // копий в той же пачке, задачи — с заголовками
            repository.insertTasks(newItems)
            repository.insertChecklistItems(checklists)
            repository.setItemsTagsByTitles(tagsByItem)
        }
    }
}
