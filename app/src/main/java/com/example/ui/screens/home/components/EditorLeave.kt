package com.example.ui.screens.home.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import com.example.ui.theme.ThingsListMotion
import kotlin.math.roundToInt

/**
 * Задача ушла из списка в своём редакторе: пока её карточка досжимается, строка гаснет и отдаёт место соседям, так что
 * сжатие и подъём соседей — одно движение без остановки. [progress] — 0..1, линейно. Из списка строка уходит уже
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
        val gone = ThingsListMotion.leaveEasing.transform(progress())
        val goneAbove = leaving.takeWhile { it != key }.sumOf { heights[it] ?: 0 } * gone
        layout(placeable.width, (placeable.height * (1f - gone)).roundToInt()) { placeable.place(0, goneAbove.roundToInt()) }
    }
    .graphicsLayer {
        alpha = 1f - progress()
        // Тень и края карточки выходят за границы строки — отдельный слой их обрезал бы
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
