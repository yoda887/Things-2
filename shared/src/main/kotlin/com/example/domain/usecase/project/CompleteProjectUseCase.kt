package com.example.domain.usecase.project

import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.domain.repository.ITaskRepository
import javax.inject.Inject

/**
 * Сценарий использования (Use Case) для завершения проекта.
 */
class CompleteProjectUseCase @Inject constructor(private val repository: ITaskRepository) {

    /**
     * Отмечает проект выполненным, а вместе с ним — его ещё открытые задачи: проект в Logbook
     * не оставляет за собой «висящих» задач. Как в Things, их можно и отменить ([cancelOpenTasks] —
     * «Позначити скасованими»). Выполненные и отменённые задачи не трогаются.
     */
    suspend operator fun invoke(project: Item, projectTasks: List<ItemWithChecklist>, cancelOpenTasks: Boolean = false) {
        val now = System.currentTimeMillis()
        val openTasks = closedOpenTasks(project, projectTasks.map { it.item }, cancelOpenTasks, now)
        repository.inTransaction {
            if (openTasks.isNotEmpty()) repository.insertTasks(openTasks)
            repository.insertProject(
                project.copy(status = Item.STATUS_COMPLETED, stopDate = now, modificationDate = now)
            )
        }
    }
}

/** Открытые задачи проекта, закрытые вместе с ним: выполненными или ([cancel]) отменёнными. Остальные не трогаются. */
internal fun closedOpenTasks(project: Item, tasks: List<Item>, cancel: Boolean, now: Long): List<Item> {
    val status = if (cancel) Item.STATUS_CANCELLED else Item.STATUS_COMPLETED
    return tasks
        .filter { it.projectId == project.id && it.status == Item.STATUS_OPEN && !it.isHeading }
        .map { it.copy(status = status, stopDate = now, modificationDate = now) }
}
