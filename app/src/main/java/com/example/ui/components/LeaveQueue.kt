package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.example.ui.theme.ListChange
import com.example.ui.theme.ThingsListMotion
import com.example.ui.theme.listChange
import kotlinx.coroutines.delay

/**
 * Уходы строк — по очереди. Пока соседи ушедших строк поднимаются, следующее изменение списка ждёт: прерванный сдвиг
 * LazyColumn продолжает своей пружиной, без паузы, и нижняя часть списка догоняла бы верхнюю и наезжала на неё.
 */
internal class LeaveQueue<T> {
    var rows: List<T>? = null
        private set
    /** Идёт уход: до [finished] показанный список не меняется */
    var isLeaving = false
        private set
    /** Номер ухода — по нему отсчитывается время */
    var generation = 0
        private set
    private var keys: List<Any> = emptyList()

    /** Что показать для списка [next] с ключами строк [nextKeys]; [immediate] — изменение ждать не может */
    fun show(next: List<T>, nextKeys: List<Any>, immediate: Boolean): List<T> {
        val shown = rows
        // Пустому списку сдвигать нечего
        if (isLeaving && !immediate && nextKeys != keys && !shown.isNullOrEmpty()) return shown
        if (shown != null && !immediate && !isLeaving && listChange(keys, nextKeys) == ListChange.LEFT) {
            isLeaving = true
            generation++
        }
        rows = next
        keys = nextKeys
        return next
    }

    fun finished() {
        isLeaving = false
    }
}

/**
 * Строки [rows], изменения которых ждут конца начатого ухода ([LeaveQueue]). [scope] — чей это список: с его сменой
 * (другой экран, фильтр, запрос поиска) новые строки показываются сразу
 */
@Composable
fun <T> rememberRowsAfterLeave(scope: Any?, rows: List<T>, immediate: Boolean, key: (T) -> Any?): List<T> {
    val queue = remember(scope) { LeaveQueue<T>() }
    var finishedCount by remember { mutableIntStateOf(0) }
    // Подписка: конец ухода перезапускает композицию, и ждавший список показывается
    @Suppress("UNUSED_EXPRESSION") finishedCount
    val shown = queue.show(rows, rows.mapNotNull(key), immediate)
    val generation = queue.generation
    LaunchedEffect(queue, generation) {
        if (generation == 0) return@LaunchedEffect
        // Сдвиг начинается с кадра, следующего за раскладкой, и отпускает строки кадром позже своего конца
        withFrameNanos { }
        delay(ThingsListMotion.LEAVE_MS.toLong())
        repeat(2) { withFrameNanos { } }
        queue.finished()
        finishedCount++
    }
    return shown
}
