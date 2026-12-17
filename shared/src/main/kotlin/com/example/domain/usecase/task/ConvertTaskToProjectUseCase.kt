package com.example.domain.usecase.task

import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.domain.edits.TaskConversions
import com.example.domain.repository.ITaskRepository
import javax.inject.Inject

/** Превращает задачу в проект ([TaskConversions]); возвращает проект (id тот же, что у задачи) или null. */
class ConvertTaskToProjectUseCase @Inject constructor(private val repository: ITaskRepository) {

    suspend operator fun invoke(wrapper: ItemWithChecklist): Item? {
        if (!TaskConversions.canConvert(wrapper.item)) return null
        val projectAreaId = wrapper.item.projectId?.let { repository.getTask(it)?.areaId }
        val result = TaskConversions.toProject(wrapper, projectAreaId)
        repository.inTransaction {
            // Пустой чек-лист: его пункты стали задачами проекта
            repository.insertTask(result.project, emptyList())
            repository.insertTasks(result.tasks)
            repository.setItemTagsByTitles(result.project.id, result.project.tags)
        }
        return result.project
    }
}
