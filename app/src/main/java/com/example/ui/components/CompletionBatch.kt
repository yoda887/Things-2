package com.example.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.ui.theme.ThingsMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Отмеченные чекбоксом задачи уходят из списка группой, как в Things: после отметки задача ещё
 * [ThingsMotion.LONG] видна выполненной, и каждая новая отметка за это время продлевает паузу для всех. Когда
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
        if (pending.remove(id) != null && pending.isEmpty()) timer?.cancel()
    }

    private fun restart() {
        timer?.cancel()
        timer = scope.launch {
            delay(ThingsMotion.LONG.toLong())
            val batch = pending.values.toList()
            pending.clear()
            batch.forEach { it() }
        }
    }
}

/** Общая пауза ухода отмеченных задач экрана; null — каждая строка ждёт сама (превью, тесты) */
val LocalCompletionBatch = staticCompositionLocalOf<CompletionBatch?> { null }
