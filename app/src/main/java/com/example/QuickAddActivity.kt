package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.di.ApplicationScope
import com.example.domain.edits.NewTasks
import com.example.domain.usecase.TaskUseCases
import com.example.ui.screens.home.inlineeditor.dialogs.QuickAddDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ThingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * «Нове завдання» из меню значка приложения (долгое нажатие на рабочем столе): окно быстрого добавления прямо
 * поверх рабочего стола, как в Things, — без перехода в приложение. Задача встаёт во «Вхідні» (или куда её
 * отправили в окне) первой в списке; нажатие мимо окна закрывает его без задачи.
 */
@AndroidEntryPoint
class QuickAddActivity : ComponentActivity() {

    private val viewModel: ThingsViewModel by viewModels()

    @Inject lateinit var taskUseCases: TaskUseCases

    // Запись — в области приложения: окно закрывается сразу после «Зберегти», а запись не должна оборваться
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MyApplicationTheme {
                val projects by viewModel.projects.collectAsState()
                val areas by viewModel.areas.collectAsState()
                val allSavedTags by viewModel.allSavedTags.collectAsState()
                val allSavedTagObjects by viewModel.allSavedTagObjects.collectAsState()
                val allTasks by viewModel.tasks.collectAsState()
                QuickAddDialog(
                    projects = projects,
                    areas = areas,
                    allSavedTags = allSavedTags,
                    allSavedTagObjects = allSavedTagObjects,
                    allTasksRaw = allTasks,
                    onNewTagCreated = { name, parentId -> viewModel.createTagInGroup(name, parentId) },
                    onDeleteTag = viewModel::deleteTag,
                    onUpdateTag = viewModel::updateTag,
                    onUpdateTagsOrder = viewModel::updateTagsOrder,
                    onSave = { title, notes, section, isTonight, startDate, dueDate, tags, projectId, areaId, checklist, priority, reminderTime ->
                        val top = NewTasks.topSortOrder(allTasks.map { it.item })
                        appScope.launch {
                            taskUseCases.addTask(
                                title = title, notes = notes, section = section, isTonight = isTonight,
                                startDate = startDate, dueDate = dueDate, reminderTime = reminderTime, tags = tags,
                                projectId = projectId, areaId = areaId, checklist = checklist, priority = priority,
                                sortOrder = top
                            )
                        }
                        finish()
                    },
                    onDismissRequest = { finish() }
                )
            }
        }
    }

    companion object {
        /** Ярлык «Нове завдання» в меню значка приложения */
        const val SHORTCUT_ID = "new_task"
    }
}
