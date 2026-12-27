package com.example.ui.screens.home.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import com.example.ui.theme.ThingsListMotion
import com.example.ui.theme.ThingsMotion
import kotlin.math.roundToInt

/**
 * Задача ушла из списка в своём редакторе: пока её карточка досжимается, строка гаснет, а погаснув, отдаёт место соседям,
 * так что сжатие и подъём соседей — одно движение без остановки. Время — как у строк, ушедших без редактора
 * ([ThingsListMotion.LEAVE_MS]). [progress] — 0..1, линейно. Из списка строка уходит уже
 * невидимой и нулевой высоты. Так же уходит и то, что без задачи в списке не нужно, — заголовок опустевшего раздела
 *
 * [leaving] — ключи всего уходящего по порядку списка, [heights] — их высоты: каждая строка гаснет на своём месте, хотя
 * уходящий над ней заголовок тоже сжимается, — иначе она наезжала бы на него
 */
internal fun Modifier.leavingRow(
    key: Any,
    leaving: Set<Any>,
    heights: MutableMap<Any, Int>,
    progress: () -> Float
): Modifier = this
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        heights[key] = placeable.height
        val gone = leaveGone(progress())
        val goneAbove = leaving.takeWhile { it != key }.sumOf { heights[it] ?: 0 } * gone
        layout(placeable.width, (placeable.height * (1f - gone)).roundToInt()) { placeable.place(0, goneAbove.roundToInt()) }
    }
    .graphicsLayer {
        alpha = leaveAlpha(progress())
        // Тень и края карточки выходят за границы строки — отдельный слой их обрезал бы
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

/** Непрозрачность уходящей строки: гаснет за время [ThingsListMotion.fadeOut] */
internal fun leaveAlpha(progress: Float): Float =
    (1f - progress * ThingsListMotion.LEAVE_MS / ThingsMotion.MEDIUM).coerceAtLeast(0f)

/** Какую долю высоты строка уже отдала соседям: они трогаются через [ThingsListMotion.LEAVE_DELAY_MS] */
internal fun leaveGone(progress: Float): Float {
    val start = ThingsListMotion.LEAVE_DELAY_MS.toFloat() / ThingsListMotion.LEAVE_MS
    return ThingsListMotion.leaveEasing.transform(((progress - start) / (1f - start)).coerceIn(0f, 1f))
}
