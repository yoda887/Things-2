package com.example.ui.screens.home

import androidx.compose.ui.geometry.Rect
import com.example.data.model.Area
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.data.model.Tag
import com.example.domain.edits.MoveTarget
import com.example.ui.screens.home.components.RepeatAction
import com.example.ui.screens.home.components.TaskSelectionState
import com.example.ui.screens.home.components.ThingsCategoryListEvent
import com.example.ui.viewmodel.ThingsCategoryListState
import com.example.ui.viewmodel.ThingsViewModel

/**
 * То, что по событиям экрана списка делает сам экран, а не модель: переходы между экранами и окно поиска.
 * Реализует экран ([ThingsHomeScreen]) — у него навигация и своё состояние окон.
 */
interface CategoryListScreenActions {
    fun openProject(project: Item)
    fun openArea(area: Area)
    fun openTag(tag: Tag)
    /** Открыть проект найденного подзаголовка и показать подзаголовок. */
    fun openHeading(heading: Item)
    fun openLoggedProjects()
    /** Открыть окно поиска; [sourceBounds] — откуда оно вырастает. */
    fun openSearch(sourceBounds: Rect?)
    fun back()
    /** Перейти к задаче: открыть её список и показать её. */
    fun showTask(task: ItemWithChecklist)
    /** Экран проекта закрывается (проект удалён или продублирован). */
    fun closeProjectScreen()
    /** Экран области закрывается (область удалена). */
    fun closeAreaScreen()
}

/**
 * Обработка событий экрана списка ([ThingsCategoryListEvent]): правки уходят в модель, выбор — в [taskSelection],
 * переходы и окна — экрану ([screen]). Все события перечислены явно (без else): новое событие компилятор заставит
 * обработать и здесь.
 *
 * @param state состояние экрана на момент события (выбранные и показанные задачи)
 * @param allTasks все задачи — по ним ищутся копии и шаблоны повторов
 * @param untitledTaskTitle название задачи, сохранённой без названия
 * @param completionBatch пауза перед завершением, удалением и сменой даты выбранных
 */
fun handleCategoryListEvent(
    event: ThingsCategoryListEvent,
    viewModel: ThingsViewModel,
    taskSelection: TaskSelectionState,
    state: ThingsCategoryListState,
    allTasks: List<ItemWithChecklist>,
    untitledTaskTitle: String,
    completionBatch: com.example.ui.components.CompletionBatch,
    screen: CategoryListScreenActions
) {
    // Пакетное действие над выбранными задачами; после него режим выбора закрывается
    fun batch(action: (List<ItemWithChecklist>) -> Unit) {
        action(taskSelection.selected(state.allTasks))
        taskSelection.exit()
    }
    // Подзаголовки в выборе: «Переместить», «Удалить», «Дублировать» действуют на них вместе с их задачами
    // ([HeadingBatch]); задачи — только выбранные сами по себе, не те, что идут с подзаголовком
    fun batchWithHeadings(
        exitSelection: Boolean = true,
        action: (com.example.domain.edits.HeadingBatch.Selection, List<ItemWithChecklist>) -> Unit
    ) {
        val selection = com.example.domain.edits.HeadingBatch.split(
            taskSelection.selectedIds, state.allTasks.map { it.item }, state.allHeadings
        )
        val own = selection.tasks.mapTo(HashSet()) { it.id }
        action(selection, state.allTasks.filter { it.item.id in own })
        if (exitSelection) taskSelection.exit()
    }
    when (event) {
        // ── Переходы и окна ──
        is ThingsCategoryListEvent.ClickProject -> screen.openProject(event.project)
        is ThingsCategoryListEvent.ClickArea -> screen.openArea(event.area)
        is ThingsCategoryListEvent.ClickTag -> screen.openTag(event.tag)
        is ThingsCategoryListEvent.OpenHeading -> screen.openHeading(event.heading)
        is ThingsCategoryListEvent.OpenLoggedProjects -> screen.openLoggedProjects()
        is ThingsCategoryListEvent.ClickSearch -> screen.openSearch(event.sourceBounds)
        ThingsCategoryListEvent.ClickBack -> screen.back()
        is ThingsCategoryListEvent.ChangeSearchQuery -> viewModel.setSearchQuery(event.query)
        is ThingsCategoryListEvent.SetTagFilter -> viewModel.setTagFilter(event.filter)
        // Перенос из редактора панель уже превратила в MoveRepeat (после выбора)
        is ThingsCategoryListEvent.RequestRepeatMove -> Unit
        // Окно «Перемістити» открывает сама панель списка
        is ThingsCategoryListEvent.RequestMoveDialog -> Unit
        is ThingsCategoryListEvent.DismissInboxMoved -> viewModel.dismissInboxMoved()

        // ── Задача ──
        is ThingsCategoryListEvent.ClickTask -> viewModel.setInlineExpandedTaskId(event.task.item.id)
        is ThingsCategoryListEvent.ChangeInlineExpandedTaskId -> viewModel.setInlineExpandedTaskId(event.taskId)
        is ThingsCategoryListEvent.ToggleTask -> viewModel.toggleTaskCompletion(event.task)
        is ThingsCategoryListEvent.ToggleEditedTask ->
            viewModel.toggleEditedTask(event.task, event.fields, event.checklist, untitledTaskTitle)
        is ThingsCategoryListEvent.ToggleTaskCancel -> viewModel.toggleTaskCancel(event.taskId)
        is ThingsCategoryListEvent.SaveTask -> viewModel.updateTask(
            task = event.taskWrapper.item,
            checklist = event.checklist,
            section = event.section,
            title = event.title,
            notes = event.notes,
            isTonight = event.isTonight,
            startDate = event.startDate,
            dueDate = event.dueDate,
            tags = event.tags,
            projectId = event.projectId,
            priority = event.priority,
            reminderTime = event.reminderTime,
            untitledTitle = untitledTaskTitle
        )
        is ThingsCategoryListEvent.DeleteTask -> viewModel.deleteTask(event.taskWrapper)
        is ThingsCategoryListEvent.DuplicateTask -> viewModel.duplicateTask(event.taskWrapper)
        is ThingsCategoryListEvent.ConvertTaskToProject -> viewModel.convertTaskToProject(event.taskWrapper) { screen.openProject(it) }
        is ThingsCategoryListEvent.MoveTaskToNewProject ->
            viewModel.moveTasksToNewProject(listOf(event.taskWrapper), event.title)
        is ThingsCategoryListEvent.MoveTask -> viewModel.moveTask(
            event.taskWrapper,
            if (event.moveToInbox) MoveTarget.Inbox else MoveTarget.Place(event.projectId, event.areaId, event.headingId)
        )
        is ThingsCategoryListEvent.ReorderTasks -> viewModel.updateTasks(event.items)
        is ThingsCategoryListEvent.CreateTaskAt ->
            viewModel.createTaskAt(event.taskId, event.place, event.spot, event.insertIndex, event.listTasks)
        is ThingsCategoryListEvent.SwipeTaskRight -> {
            // Заглушка для When / Календаря
        }

        // ── Повторы ──
        is ThingsCategoryListEvent.MakeRepeating -> viewModel.makeRepeating(event.taskId, event.rule, event.reminderTime)
        is ThingsCategoryListEvent.UpdateRepeatRule -> viewModel.updateRepeatRule(event.templateId, event.rule, event.reminderTime)
        is ThingsCategoryListEvent.MoveRepeat -> viewModel.moveRepeat(event.templateId, event.appearOn, event.updateRule)
        is ThingsCategoryListEvent.BatchRepeatAction -> event.templateIds.forEach { id ->
            when (event.action) {
                RepeatAction.PAUSE -> viewModel.pauseRepeat(id)
                RepeatAction.RESUME -> viewModel.resumeRepeat(id)
                RepeatAction.STOP -> viewModel.stopRepeat(id)
                else -> Unit
            }
        }
        is ThingsCategoryListEvent.OpenRepeatTemplate -> {
            viewModel.setInlineExpandedTaskId(null)
            allTasks.firstOrNull { it.item.id == event.templateId }?.let { screen.showTask(it) }
        }
        is ThingsCategoryListEvent.RepeatTemplateAction -> when (event.action) {
            RepeatAction.NEXT_COPY -> viewModel.repeatNextCopy(event.templateId)
            RepeatAction.COMPLETE_EARLY -> viewModel.completeRepeatEarly(event.templateId)
            RepeatAction.PAUSE -> viewModel.pauseRepeat(event.templateId)
            RepeatAction.RESUME -> viewModel.resumeRepeat(event.templateId)
            RepeatAction.STOP -> viewModel.stopRepeat(event.templateId)
            // Предыдущая копия — самая поздняя из созданных
            RepeatAction.PREVIOUS_COPY -> {
                val previous = allTasks
                    .filter { it.item.repeatTemplateId == event.templateId && !it.item.isTemplatePart && !it.item.trashed }
                    .maxByOrNull { it.item.startDate ?: it.item.creationDate }
                if (previous != null) {
                    viewModel.setInlineExpandedTaskId(null)
                    screen.showTask(previous)
                }
            }
            RepeatAction.EDIT -> Unit
        }

        // ── Теги ──
        is ThingsCategoryListEvent.CreateTag -> viewModel.createTagInGroup(event.title, event.parentId)
        is ThingsCategoryListEvent.DeleteTag -> viewModel.deleteTag(event.tag)
        is ThingsCategoryListEvent.UpdateTag -> viewModel.updateTag(event.tag)
        is ThingsCategoryListEvent.UpdateTagsOrder -> viewModel.updateTagsOrder(event.tags)

        // ── Проекты и области ──
        is ThingsCategoryListEvent.EditProject -> viewModel.editProject(event.project, event.edit)
        is ThingsCategoryListEvent.CompleteProject -> viewModel.completeProject(event.project, event.cancelOpenTasks)
        is ThingsCategoryListEvent.DeleteProjects -> event.projects.forEach { viewModel.deleteProject(it) }
        is ThingsCategoryListEvent.DuplicateProjects -> viewModel.duplicateProjects(event.projects)
        is ThingsCategoryListEvent.DeleteProject -> {
            viewModel.deleteProject(event.project)
            screen.closeProjectScreen()
        }
        is ThingsCategoryListEvent.DuplicateProject -> {
            // Как в Things: копия встаёт сразу после проекта, экран проекта закрывается —
            // видно список, где появилась копия
            viewModel.duplicateProject(event.project)
            screen.closeProjectScreen()
        }
        is ThingsCategoryListEvent.RenameArea -> viewModel.updateArea(event.area.copy(title = event.title))
        // Назад — когда область уже удалена: главный экран появляется сразу без неё
        is ThingsCategoryListEvent.DeleteArea -> viewModel.deleteArea(event.area) { screen.closeAreaScreen() }
        is ThingsCategoryListEvent.SetAreaTags -> viewModel.setAreaTags(event.area, event.titles)
        is ThingsCategoryListEvent.NewProjectInArea -> viewModel.createProjectInArea(event.area.id) { screen.openProject(it) }
        is ThingsCategoryListEvent.PasteTasksToArea -> viewModel.addTasksToArea(event.titles, event.area.id)

        // ── Подзаголовки проекта ──
        is ThingsCategoryListEvent.SaveHeading -> viewModel.saveHeading(event.heading)
        is ThingsCategoryListEvent.DeleteHeading -> viewModel.deleteHeading(event.heading)
        is ThingsCategoryListEvent.DiscardHeading -> viewModel.discardHeading(event.heading, event.tasks, event.groupAboveId)
        is ThingsCategoryListEvent.ArchiveHeading -> viewModel.archiveHeading(event.heading)
        is ThingsCategoryListEvent.ReorderHeadings -> viewModel.reorderHeadings(event.headings)
        is ThingsCategoryListEvent.InsertHeadingAt ->
            viewModel.insertHeadingAt(event.headingId, event.projectId, event.headings, event.index, event.movedTasks)
        is ThingsCategoryListEvent.AddHeading -> viewModel.addHeading(event.headingId, event.projectId, event.headings)
        is ThingsCategoryListEvent.RenameHeading -> viewModel.renameHeading(event.heading, event.title)

        // ── Выбор задач ──
        is ThingsCategoryListEvent.SwipeTaskLeft -> {
            viewModel.setInlineExpandedTaskId(null)
            taskSelection.swipe(event.task.item.id)
        }
        is ThingsCategoryListEvent.EnterSelectionMode -> {
            viewModel.setInlineExpandedTaskId(null)
            taskSelection.enter(event.initialTaskId)
        }
        is ThingsCategoryListEvent.ToggleTaskSelection -> taskSelection.toggle(event.taskId)
        is ThingsCategoryListEvent.SetTaskSelected -> taskSelection.set(event.taskId, event.selected)
        // На экране проекта «Вибрати все» отмечает и его подзаголовки
        ThingsCategoryListEvent.SelectAllTasks -> taskSelection.selectAll(
            state.displayTasks.map { it.item.id } +
                if (state.screen == com.example.ui.viewmodel.ActiveScreen.PROJECT_DETAIL) state.headings.map { it.id } else emptyList()
        )
        ThingsCategoryListEvent.DeselectAllTasks -> taskSelection.deselectAll()
        ThingsCategoryListEvent.ExitSelectionMode -> taskSelection.exit()

        // ── Пакетные действия над выбранными задачами ──
        // Среди выбранного могут быть проекты (строки смешанных списков) — к ним свои правила ([MixedSelection])
        is ThingsCategoryListEvent.BatchCompleteTasks -> batch { selected ->
            val parts = com.example.domain.edits.MixedSelection.split(selected)
            if (!event.completed) viewModel.batchSetCompleted(parts.tasks, false)
            else completionBatch.complete(parts.tasks.map { it.item.id }) { left ->
                viewModel.batchSetCompleted(parts.tasks.filter { it.item.id in left }, true)
                parts.projects.forEach { viewModel.completeProject(it, event.cancelOpenTasks) }
            }
        }
        ThingsCategoryListEvent.BatchDeleteTasks -> batchWithHeadings { headings, selected ->
            val parts = com.example.domain.edits.MixedSelection.split(selected)
            completionBatch.delete(parts.tasks.map { it.item.id }) {
                viewModel.deleteHeadings(headings.headings)
                parts.projects.forEach { viewModel.deleteProject(it) }
                viewModel.deleteTasks(parts.tasks.map { it.item })
            }
        }
        // Как в Things: выбор остаётся (выбраны те же оригиналы), копии задач — группой над верхней выбранной
        ThingsCategoryListEvent.BatchDuplicateTasks -> batchWithHeadings(exitSelection = false) { headings, selected ->
            val parts = com.example.domain.edits.MixedSelection.split(selected)
            viewModel.duplicateHeadings(headings.headings)
            viewModel.duplicateProjects(parts.projects)
            // Верхняя выбранная — по порядку экрана; чего на нём нет — после
            val screenOrder = state.displayTasks.withIndex().associate { (index, task) -> task.item.id to index }
            viewModel.batchDuplicateTasks(parts.tasks.sortedBy { screenOrder[it.item.id] ?: Int.MAX_VALUE })
        }
        is ThingsCategoryListEvent.BatchScheduleTasks -> batch { selected ->
            val parts = com.example.domain.edits.MixedSelection.split(selected)
            completionBatch.afterPause {
                viewModel.batchScheduleTasks(parts.tasks, event.startDate, event.isTonight, event.section)
                parts.projects.forEach {
                    viewModel.editProject(it, com.example.domain.edits.ProjectEdit.Start(event.section, event.startDate, event.isTonight))
                }
            }
        }
        is ThingsCategoryListEvent.BatchMoveTasksToNewProject -> batchWithHeadings { headings, tasks ->
            if (headings.headings.isEmpty()) viewModel.moveTasksToNewProject(tasks, event.title)
            else viewModel.moveSelectionToNewProject(headings, tasks, event.title)
        }
        is ThingsCategoryListEvent.BatchMoveTasks -> batchWithHeadings { headings, selected ->
            // С подзаголовками окно предлагает только проекты: подзаголовок живёт в проекте
            val projectId = event.projectId
            if (projectId != null) viewModel.moveHeadings(headings, projectId, event.areaId)
            val parts = com.example.domain.edits.MixedSelection.split(selected)
            if (parts.hasProjects) {
                // С проектами окно предлагает только области: проекты и задачи — туда, без проекта
                parts.projects.forEach { viewModel.editProject(it, com.example.domain.edits.ProjectEdit.MoveToArea(event.areaId)) }
                if (parts.hasTasks) viewModel.batchMoveTasks(parts.tasks, null, event.areaId, false)
            } else if (parts.hasTasks) {
                viewModel.batchMoveTasks(parts.tasks, event.projectId, event.areaId, event.moveToInbox, event.headingId)
            }
        }
        // Теги — и задачам, и проектам: добавляются к уже стоящим
        is ThingsCategoryListEvent.BatchSetTags -> batch { selected ->
            val parts = com.example.domain.edits.MixedSelection.split(selected)
            viewModel.batchAddTags(parts.tasks, event.tags)
            parts.projects.forEach {
                viewModel.editProject(it, com.example.domain.edits.ProjectEdit.Tags(com.example.domain.tag.TagTitles.clean(it.tags + event.tags)))
            }
        }
        is ThingsCategoryListEvent.BatchSetDeadline -> batch { selected ->
            val parts = com.example.domain.edits.MixedSelection.split(selected)
            viewModel.batchSetDeadline(parts.tasks, event.deadline)
            parts.projects.forEach { viewModel.editProject(it, com.example.domain.edits.ProjectEdit.Deadline(event.deadline)) }
        }
    }
}
