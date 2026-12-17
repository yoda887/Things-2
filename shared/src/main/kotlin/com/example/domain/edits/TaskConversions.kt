package com.example.domain.edits

import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import java.util.UUID

/** «Перетворити» задачу в проект, как в Things. Закреплено тестом TaskConversionsTest. */
object TaskConversions {

    data class ToProject(val project: Item, val tasks: List<Item>)

    /** Повторяющуюся задачу (шаблон или копию) в проект не превращаем: повтор проекта устроен иначе */
    fun canConvert(task: Item): Boolean = task.type == Item.TYPE_TASK && task.repeatTemplateId == null

    /**
     * Задача становится проектом с тем же id (название, заметки, теги, даты остаются), пункты чек-листа — его
     * задачами в том же порядке, отмеченные — выполненными. Проект не бывает внутри проекта: задача из проекта
     * встаёт в его область [projectAreaId].
     */
    fun toProject(
        wrapper: ItemWithChecklist,
        projectAreaId: String?,
        now: Long = System.currentTimeMillis(),
        newId: () -> String = { UUID.randomUUID().toString() },
    ): ToProject {
        val task = wrapper.item
        val project = task.copy(
            type = Item.TYPE_PROJECT,
            projectId = null,
            headingId = null,
            areaId = if (task.projectId != null) projectAreaId else task.areaId,
            start = if (task.start == Item.START_INBOX) Item.START_ANYTIME else task.start,
            // Проект с Google Tasks не синхронизируется
            googleTaskId = null,
            googleTaskListId = null,
            modificationDate = now,
        )
        val tasks = wrapper.checklist.sortedBy { it.sortOrder }.mapIndexed { index, point ->
            Item(
                id = newId(),
                title = point.title,
                projectId = project.id,
                start = Item.START_ANYTIME,
                status = if (point.isCompleted) Item.STATUS_COMPLETED else Item.STATUS_OPEN,
                stopDate = if (point.isCompleted) now else null,
                sortOrder = index,
                creationDate = now,
                modificationDate = now,
            )
        }
        return ToProject(project, tasks)
    }
}
