package com.example

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.reminders.ReminderSync
import com.example.repeat.RepeatSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Пользовательский класс Application приложения.
 * Инициализируется Hilt для автоматического сопоставления зависимостей на уровне приложения.
 */
@HiltAndroidApp
class ThingsApplication : Application(), Configuration.Provider {

    /** Фоновые задачи (автоматическая копия в Google Drive) получают зависимости от Hilt */
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    /** Будильники напоминаний следуют за базой, пока жив процесс */
    @Inject lateinit var reminderSync: ReminderSync

    /** Копии повторяющихся задач создаются по их правилам: при запуске, при изменениях и каждую полночь */
    @Inject lateinit var repeatSync: RepeatSync

    /** Синхронизация устройств через Google Drive: при запуске и после правок, пока приложение открыто */
    @Inject lateinit var syncAutoRun: com.example.data.sync.SyncAutoRun

    /** Числа пунктов чек-листа в задачах — по самим пунктам (старый импорт записал их без пунктов) */
    @Inject lateinit var checklistCounterRepair: com.example.data.local.ChecklistCounterRepair

    override fun onCreate() {
        super.onCreate()
        checklistCounterRepair.start()
        addNewTaskShortcut()
        syncAutoRun.start()
        reminderSync.start()
        repeatSync.start()
    }

    /**
     * «Нове завдання» в меню значка приложения (долгое нажатие на рабочем столе), как в Things: открывает окно
     * быстрого добавления поверх рабочего стола ([QuickAddActivity]). Ярлык заводится при каждом запуске —
     * подпись идёт за языком системы
     */
    private fun addNewTaskShortcut() {
        val intent = android.content.Intent(this, QuickAddActivity::class.java)
            .setAction(android.content.Intent.ACTION_VIEW)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val shortcut = androidx.core.content.pm.ShortcutInfoCompat.Builder(this, QuickAddActivity.SHORTCUT_ID)
            .setShortLabel(getString(R.string.ui_new_to_do))
            .setIcon(androidx.core.graphics.drawable.IconCompat.createWithResource(this, R.drawable.ic_shortcut_new_task))
            .setIntent(intent)
            .build()
        runCatching { androidx.core.content.pm.ShortcutManagerCompat.pushDynamicShortcut(this, shortcut) }
    }
}
