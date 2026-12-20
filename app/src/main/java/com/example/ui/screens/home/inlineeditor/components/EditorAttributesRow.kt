package com.example.ui.screens.home.inlineeditor.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * Свойства раскрытой задачи (теги, повтор, дата, дедлайн — строками [content], в своём порядке) и иконки нижнего
 * тулбара ([icons]) справа. Нижнее свойство стоит на уровне иконок, если целиком помещается в одну строку в месте
 * до них (с промежутком [gap]); иначе оно — строкой выше, во всю ширину, а иконки — на своей строке под ним.
 * Ничего не обтекает иконки: поднявшееся свойство на их уровень сбоку не заходит; между ним и строкой иконок —
 * [stackGap], тот же промежуток, что между свойствами одно над другим. Остальные свойства — строками
 * выше, во всю ширину. Промежутки между строками задают сами строки [content] (Spacer) — последним ребёнком
 * [content] должна быть строка свойства, не промежуток.
 * Появилось или ушло свойство — высота блока меняется плавно, строка выезжает, а не выскакивает.
 */
@Composable
fun EditorAttributesRow(
    gap: Dp,
    icons: @Composable () -> Unit,
    stackGap: Dp = com.example.ui.theme.ThingsSpacing.NONE,
    // На сколько блок ещё станет шире к концу раскрытия редактора (при сворачивании — насколько был шире).
    // Нижнее свойство встаёт рядом с иконками по ширине раскрытого редактора, а не этого кадра: иначе по ходу
    // раскрытия оно перескакивало бы со строки над иконками к ним, и высота карточки менялась скачком
    widthToCome: () -> Dp = { com.example.ui.theme.ThingsSpacing.NONE },
    // Плавная смена высоты при правке свойств. Выключена, пока редактор раскрывается: ширина блока тогда
    // меняется на каждом кадре, и анимация отставала бы от неё
    animateSize: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        contents = listOf(content, icons),
        modifier = if (animateSize) {
            modifier.animateContentSize(tween(com.example.ui.theme.ThingsMotion.BASE, easing = FastOutSlowInEasing))
        } else modifier
    ) { (rows, iconParts), constraints ->
        val width = constraints.maxWidth
        val loose = Constraints(maxWidth = width)
        val iconPlaceables = iconParts.map { it.measure(loose) }
        val iconsWidth = iconPlaceables.maxOfOrNull { it.width } ?: 0
        val iconsHeight = iconPlaceables.maxOfOrNull { it.height } ?: 0

        val upper = rows.dropLast(1).map { it.measure(loose) }
        val last = rows.lastOrNull()
        val besideWidth = (width - iconsWidth - gap.roundToPx()).coerceAtLeast(0)
        val besideAtEnd = besideWidth + widthToCome().roundToPx()
        // Нижнее свойство целиком в одну строку до иконок (в раскрытом редакторе) — на их уровне
        val fitsBeside = last != null && last.maxIntrinsicWidth(Constraints.Infinity) <= besideAtEnd
        // Пока редактор не раскрыт, места рядом с иконками может не хватать — свойство не переносится, а заходит
        // под них: эта нижняя часть карточки ещё скрыта
        val lastPlaceable = last?.measure(
            if (fitsBeside) Constraints(maxWidth = besideAtEnd.coerceIn(besideWidth, width)) else loose
        )

        val upperHeight = upper.sumOf { it.height }
        val bottomLine = if (fitsBeside) maxOf(lastPlaceable!!.height, iconsHeight) else iconsHeight
        // Свойство поднялось над иконками — между ним и их строкой промежуток, как между свойствами
        val lastAbove = if (!fitsBeside) (lastPlaceable?.height?.plus(stackGap.roundToPx()) ?: 0) else 0
        val height = (upperHeight + lastAbove + bottomLine).coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(width, height) {
            var y = 0
            upper.forEach { it.place(0, y); y += it.height }
            if (lastPlaceable != null && !fitsBeside) {
                lastPlaceable.place(0, y)
                y += lastPlaceable.height + stackGap.roundToPx()
            }
            if (lastPlaceable != null && fitsBeside) lastPlaceable.place(0, y + (bottomLine - lastPlaceable.height) / 2)
            iconPlaceables.forEach { it.place(width - it.width, y + (bottomLine - it.height) / 2) }
        }
    }
}
