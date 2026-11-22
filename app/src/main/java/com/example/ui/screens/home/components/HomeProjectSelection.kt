package com.example.ui.screens.home.components

import com.example.domain.edits.ReminderChange
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.Area
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.data.model.TaskSection
import com.example.domain.edits.ProjectEdit
import com.example.ui.components.ThingsConfirmDialog
import com.example.ui.screens.home.inlineeditor.DeadlineDatePickerDialog
import com.example.ui.screens.home.subcomponents.startSection
import com.example.ui.screens.home.inlineeditor.dialogs.ThingsMoveDialog
import com.example.ui.screens.home.inlineeditor.dialogs.ThingsWhenDialog
import com.example.ui.screens.home.subcomponents.BatchActionToolbar

/**
 * «Когда» для одного проекта — свайп вправо по проекту на главном экране, как у задач. Диалог
 * вырастает из строки ([growFromOffset]); выбор сохраняется при закрытии.
 */
@Composable
fun ProjectSwipeWhenDialog(
    project: Item,
    growFromOffset: Offset?,
    onEditProject: (Item, ProjectEdit) -> Unit,
    onDismiss: () -> Unit
) {
    var startDate by remember(project.id) { mutableStateOf(project.startDate) }
    var section by remember(project.id) { mutableStateOf(project.startSection) }
    var isTonight by remember(project.id) { mutableStateOf(project.isTonight) }
    var reminderTime by remember(project.id) { mutableStateOf(project.reminderTime) }
    ThingsWhenDialog(
        startDate = startDate,
        onStartDateChange = { startDate = it },
        section = section,
        onSectionChange = { section = it },
        isTonight = isTonight,
        onIsTonightChange = { isTonight = it },
        onShowCalendarHelperChange = { },
        reminderTime = reminderTime,
        onReminderTimeChange = { reminderTime = it },
        growFromOffset = growFromOffset,
        onDismissRequest = {
            onEditProject(project, ProjectEdit.Start(section, startDate, isTonight, ReminderChange(reminderTime)))
            onDismiss()
        }
    )
}

private enum class ProjectBatchDialog { WHEN, MOVE, DELETE, COMPLETE, DEADLINE, TAGS, REPEAT }

/**
 * Множественный выбор проектов на главном экране (свайп влево по проекту, как у задач): нижняя панель
 * действий и их диалоги — «Когда», «Переместить» (в область), «Удалить», «Завершить», «Теги», «Срок», «Повтор…»
 * (выбран один проект), «Дублировать», «Поделиться». После действия режим выбора закрывается ([onDone]).
 *
 * Как в Things: «Удалить» — карточка над кнопкой с числом удаляемого; «Завершить» проекты с незавершёнными
 * задачами — вопрос, выполнить их или отменить.
 */
@Composable
fun BoxScope.HomeProjectBatchLayer(
    isActive: Boolean,
    selected: List<Item>,
    allTasks: List<ItemWithChecklist>,
    projects: List<Item>,
    areas: List<Area>,
    onEditProjects: (List<Item>, ProjectEdit) -> Unit,
    onDeleteProjects: (List<Item>) -> Unit,
    // Завершить проекты; true — их незавершённые задачи отменяются
    onCompleteProjects: (List<Item>, Boolean) -> Unit,
    onDuplicateProjects: (List<Item>) -> Unit,
    onDone: () -> Unit,
    // Подзаголовки проектов — тоже удаляются с проектом, входят в число в карточке удаления
    allHeadings: List<Item> = emptyList(),
    tags: ProjectBatchTags? = null,
    // Повтор одного выбранного проекта: правило и время напоминания
    onMakeRepeating: (Item, com.example.domain.repeat.RepeatRule, Int?) -> Unit = { _, _, _ -> }
) {
    var dialog by remember { mutableStateOf<ProjectBatchDialog?>(null) }
    val context = LocalContext.current
    val close: () -> Unit = { dialog = null }
    val finish: () -> Unit = { dialog = null; onDone() }

    BatchActionToolbar(
        // Пока открыто окно «Переместить», панель скрыта — как у задач
        isVisible = isActive && dialog != ProjectBatchDialog.MOVE,
        selectedCount = selected.size,
        onWhenClick = { dialog = ProjectBatchDialog.WHEN },
        onMoveClick = { dialog = ProjectBatchDialog.MOVE },
        onDeleteClick = { dialog = if (dialog == ProjectBatchDialog.DELETE) null else ProjectBatchDialog.DELETE },
        onCompleteClick = {
            // Без незавершённых задач спрашивать нечего — проекты завершаются сразу
            if (com.example.domain.lists.ProjectList.openTaskCount(selected.map { it.id }, allTasks.map { it.item }) == 0) {
                onCompleteProjects(selected, false)
                onDone()
            } else {
                dialog = ProjectBatchDialog.COMPLETE
            }
        },
        onSetTagsClick = if (tags != null) { { dialog = ProjectBatchDialog.TAGS } } else null,
        onSetDeadlineClick = { dialog = ProjectBatchDialog.DEADLINE },
        // Как в Things: повтор — только когда выбран один проект
        onRepeatClick = if (selected.size == 1) { { dialog = ProjectBatchDialog.REPEAT } } else null,
        deleteHighlighted = dialog == ProjectBatchDialog.DELETE,
        deletePopover = {
            // Как в Things: карточка над кнопкой «Удалить», с числом удаляемого вместе с проектом
            val single = selected.singleOrNull()
            val message = if (single != null) {
                val count = com.example.domain.lists.ProjectList.contentCount(single.id, allTasks.map { it.item }, allHeadings)
                if (count > 0) pluralStringResource(R.plurals.delete_project_popover_message_items, count, count)
                else stringResource(R.string.delete_project_popover_message)
            } else {
                pluralStringResource(R.plurals.delete_projects_popover_message, selected.size, selected.size)
            }
            com.example.ui.components.ThingsConfirmPopover(
                expanded = dialog == ProjectBatchDialog.DELETE,
                message = message,
                confirmText = if (single != null) stringResource(R.string.ui_delete_project)
                else pluralStringResource(R.plurals.delete_projects_popover_confirm, selected.size, selected.size),
                onConfirm = { onDeleteProjects(selected); finish() },
                onDismiss = close,
                above = true
            )
        },
        onDuplicateClick = { onDuplicateProjects(selected); onDone() },
        onShareClick = {
            val text = selected.joinToString("\n") { "• " + it.title }
            if (text.isNotEmpty()) {
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                    type = "text/plain"
                }
                context.startActivity(android.content.Intent.createChooser(send, null))
            }
        },
        modifier = Modifier.align(Alignment.BottomCenter)
    )

    when (dialog) {
        ProjectBatchDialog.WHEN -> {
            // Начальное состояние — общее у выбранных проектов, иначе ничего не отмечено
            var startDate by remember { mutableStateOf(selected.map { it.startDate }.distinct().singleOrNull()) }
            var section by remember {
                mutableStateOf(selected.map { it.startSection }.distinct().singleOrNull() ?: TaskSection.ANYTIME)
            }
            var isTonight by remember { mutableStateOf(selected.isNotEmpty() && selected.all { it.isTonight }) }
            var picked by remember { mutableStateOf(false) }
            ThingsWhenDialog(
                startDate = startDate,
                onStartDateChange = { startDate = it; picked = true },
                section = section,
                onSectionChange = { section = it; picked = true },
                isTonight = isTonight,
                onIsTonightChange = { isTonight = it; picked = true },
                onShowCalendarHelperChange = { },
                onDismissRequest = {
                    if (picked) {
                        onEditProjects(selected, ProjectEdit.Start(section, startDate, isTonight))
                        finish()
                    } else {
                        close()
                    }
                }
            )
        }
        ProjectBatchDialog.MOVE -> ThingsMoveDialog(
            currentProjectId = null,
            currentAreaId = selected.map { it.areaId }.distinct().singleOrNull(),
            currentIsInbox = false,
            projects = projects,
            areas = areas.filter { !it.trashed },
            allTasks = allTasks,
            onMove = { _, areaId, _ ->
                onEditProjects(selected, ProjectEdit.MoveToArea(areaId))
                finish()
            },
            onDismissRequest = close,
            areasOnly = true
        )
        // Карточка удаления — в кнопке «Удалить» панели (deletePopover выше)
        ProjectBatchDialog.DELETE -> Unit
        ProjectBatchDialog.COMPLETE -> ProjectCompleteChoice(
            projectCount = selected.size,
            openTaskCount = com.example.domain.lists.ProjectList.openTaskCount(selected.map { it.id }, allTasks.map { it.item }),
            onChoose = { cancel -> onCompleteProjects(selected, cancel); finish() },
            onDismiss = close
        )
        ProjectBatchDialog.TAGS -> if (tags != null) {
            // Отмечены теги, общие у всех выбранных; снятые снимаются у всех, добавленные — добавляются всем,
            // остальные теги каждого проекта не трогаются
            val common = remember(selected) { selected.map { it.tags.toSet() }.reduceOrNull { a, b -> a intersect b }.orEmpty() }
            com.example.ui.screens.home.inlineeditor.dialogs.ThingsTagDialog(
                activeTags = common.toList(),
                allSavedTags = tags.allSavedTags,
                allSavedTagObjects = tags.allSavedTagObjects,
                onNewTagCreated = tags.onNewTagCreated,
                onDeleteTag = tags.onDeleteTag,
                onUpdateTag = tags.onUpdateTag,
                onUpdateTagsOrder = tags.onUpdateTagsOrder,
                onTagsSelected = { chosen ->
                    val removed = common - chosen.toSet()
                    val added = chosen.filter { it !in common }
                    selected.forEach { project ->
                        val next = project.tags.filter { it !in removed } + added.filter { it !in project.tags }
                        if (next != project.tags) onEditProjects(listOf(project), ProjectEdit.Tags(next))
                    }
                },
                onDismissRequest = finish
            )
        }
        ProjectBatchDialog.REPEAT -> selected.singleOrNull()?.let { project ->
            com.example.ui.screens.home.inlineeditor.dialogs.ThingsRepeatDialog(
                task = project,
                initialRule = null,
                onDismissRequest = close,
                onSave = { rule, reminderTime -> onMakeRepeating(project, rule, reminderTime); finish() }
            )
        }
        ProjectBatchDialog.DEADLINE -> DeadlineDatePickerDialog(
            initialSelectedDateMillis = selected.map { it.dueDate }.distinct().singleOrNull(),
            onDateSelected = { date -> onEditProjects(selected, ProjectEdit.Deadline(date)); finish() },
            onDismiss = close
        )
        null -> Unit
    }
}

/** Теги выбранных проектов: справочник тегов и правки в нём — как у тегов проекта на его экране */
class ProjectBatchTags(
    val allSavedTags: List<String>,
    val allSavedTagObjects: List<com.example.data.model.Tag>,
    val onNewTagCreated: (String, String?) -> Unit,
    val onDeleteTag: (com.example.data.model.Tag) -> Unit,
    val onUpdateTag: (com.example.data.model.Tag) -> Unit,
    val onUpdateTagsOrder: (List<com.example.data.model.Tag>) -> Unit
)
