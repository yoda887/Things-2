package com.example.ui.components

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.ui.theme.ThingsListMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Отмеченные чекбоксом задачи уходят из списка группой, как в Things: после отметки задача ещё
 * [ThingsListMotion.LEAVE_PAUSE_MS] видна выполненной, и каждая новая отметка за это время продлевает паузу для всех. Когда
 * пауза истекла, все отмеченные завершаются разом и исчезают вместе, а не по одной.
 *
 * Живёт на уровне экрана ([LocalCompletionBatch]): строка может уйти из композиции раньше, чем пауза кончится, —
 * отметка от этого не теряется.
 */
class CompletionBatch(private val scope: CoroutineScope) {
    private val pending = LinkedHashMap<String, () -> Unit>()
    private var timer: Job? = null

    /** Отмечена задача [id]: [complete] выполнится вместе с остальными отмеченными, когда пауза кончится. */
    fun add(id: String, complete: () -> Unit) {
        pending[id] = complete
        restart()
    }

    /** Отметку сняли до конца паузы — задача остаётся в списке. */
    fun remove(id: String) {
        completing.remove(id)
        if (pending.remove(id) != null && pending.isEmpty()) timer?.cancel()
    }

    private val completing = mutableStateListOf<String>()

    /** Завершается вместе с другими выбранными — на строке уже стоит галочка ([complete]) */
    fun isCompleting(id: String): Boolean = id in completing

    /**
     * «Завершить» для выбранных [ids]: [action] — после той же паузы, что у чекбокса, одной записью на всех. Получает
     * задачи, с которых галочку за это время не сняли
     */
    fun complete(ids: Collection<String>, action: (Set<String>) -> Unit) {
        completing.addAll(ids)
        scope.launch {
            delay(ThingsListMotion.LEAVE_PAUSE_MS.toLong())
            val left = ids.filterTo(HashSet()) { it in completing }
            completing.removeAll(left)
            action(left)
        }
    }

    private val deleting = mutableStateListOf<String>()

    /** Удаляется — строка уже серая ([delete]) */
    fun isDeleting(id: String): Boolean = id in deleting

    /** Удаление [ids] (выбранных или задачи из редактора): [action] — после паузы, пока строки видны серыми */
    fun delete(ids: Collection<String>, action: () -> Unit) {
        deleting.addAll(ids)
        scope.launch {
            delay(ThingsListMotion.LEAVE_PAUSE_MS.toLong())
            action()
            // Задача может вернуться с резервной копией или синхронизацией — тогда она снова обычная
            deleting.removeAll(ids)
        }
    }

    /** Смена даты: [action] — после паузы [ThingsListMotion.LEAVE_DATE_PAUSE_MS]. Экран закрылся раньше — сразу, чтобы выбранная дата не потерялась */
    fun afterPause(action: () -> Unit) {
        scope.launch {
            try {
                delay(ThingsListMotion.LEAVE_DATE_PAUSE_MS.toLong())
            } finally {
                action()
            }
        }
    }

    private fun restart() {
        timer?.cancel()
        timer = scope.launch {
            delay(ThingsListMotion.LEAVE_PAUSE_MS.toLong())
            val batch = pending.values.toList()
            pending.clear()
            batch.forEach { it() }
        }
    }
}

/** Общая пауза ухода отмеченных задач экрана; null — каждая строка ждёт сама (превью, тесты) */
val LocalCompletionBatch = staticCompositionLocalOf<CompletionBatch?> { null }
