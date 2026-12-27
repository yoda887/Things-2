package com.example.ui.screens.home.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.ui.theme.ThingsListMotion
import kotlin.math.roundToInt

/**
 * Задача ушла из списка в своём редакторе: пока её карточка досжимается, строка гаснет и отдаёт место соседям, так что
 * сжатие и подъём соседей — одно движение без остановки. [progress] — 0..1, линейно. Из списка строка уходит уже
 * невидимой и нулевой высоты
 */
internal fun Modifier.leavingRow(progress: () -> Float): Modifier = this
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val left = 1f - ThingsListMotion.leaveEasing.transform(progress())
        layout(placeable.width, (placeable.height * left).roundToInt()) { placeable.place(0, 0) }
    }
    .graphicsLayer {
        alpha = 1f - progress()
        // Тень и края карточки выходят за границы строки — отдельный слой их обрезал бы
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

/**
 * Уйдёт ли вместе с задачей [taskId] заголовок её раздела (или опустеет весь список): тогда строки уходят обычной
 * анимацией списка, все разом, а не [leavingRow]. Заголовок проекта остаётся и пустым
 */
internal fun leavesSectionEmpty(rows: List<Any>, taskId: String): Boolean {
    val index = rows.indexOfFirst { it is ItemWithChecklist && it.item.id == taskId }
    fun isRow(row: Any?) = row is ItemWithChecklist || row is Item
    val above = rows.getOrNull(index - 1)
    val below = rows.getOrNull(index + 1)
    return when {
        index < 0 || isRow(above) || isRow(below) || above is ProjectHeadingItem -> false
        // Над задачей нет заголовка — уходить с ней нечему, разве что опустеет весь список
        above == null -> below == null
        else -> true
    }
}
