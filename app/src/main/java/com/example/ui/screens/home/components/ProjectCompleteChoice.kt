package com.example.ui.screens.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.components.ThingsChoicePopover
import com.example.ui.components.ThingsPopoverChoice

/**
 * Завершение проекта (или нескольких — [projectCount]) с незавершёнными задачами, как в Things: «Тут ще N завдань,
 * які ви не завершили. Що з ними зробити?» — «Позначити виконаними» или «Позначити скасованими» ([onChoose] получает
 * `true` для отмены). Нажатие мимо карточки — [onDismiss], проект не завершается.
 */
@Composable
fun ProjectCompleteChoice(
    projectCount: Int,
    openTaskCount: Int,
    onChoose: (cancelOpenTasks: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val message = if (projectCount > 1) {
        pluralStringResource(R.plurals.complete_projects_open_message, openTaskCount, openTaskCount)
    } else {
        pluralStringResource(R.plurals.complete_project_open_message, openTaskCount, openTaskCount)
    }
    ThingsChoicePopover(
        expanded = true,
        message = message,
        choices = listOf(
            ThingsPopoverChoice(stringResource(R.string.complete_open_mark_completed)) { onChoose(false) },
            ThingsPopoverChoice(stringResource(R.string.complete_open_mark_canceled)) { onChoose(true) }
        ),
        onDismiss = onDismiss
    )
}
