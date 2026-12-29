package com.example.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import com.example.ui.theme.ThingsListMotion
import com.example.ui.theme.ThingsMotion
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.isActive

/** Ключ пустой строки [ListShrinkFiller] в LazyColumn */
const val LIST_SHRINK_FILLER_KEY = "list_shrink_filler"

/**
 * Список прокручен до конца, и из него убрали видимые строки: он стал бы короче своего окна, и LazyColumn в том же
 * кадре подскроллил бы назад. Такой сдвиг для animateItem — не прокрутка, а перемещение: строки догоняют своё место
 * анимацией, будто выпадают сверху и наезжают друг на друга. Пустая строка в конце списка добирает недостающую
 * высоту, а список сам прокручивается назад на неё за то же время, что подтягиваются соседи, — уже настоящей
 * прокруткой, которую animateItem не анимирует. Пустая строка сжимается вровень, конец списка стоит на месте.
 */
@Stable
class ListShrinkFiller internal constructor() {
    internal var keys: Set<Any> = emptySet()
    internal var generation = 0
    // Состояние, а не простое поле: раскладка пустой строки должна узнать о новой высоте в том же кадре
    internal var heightPx by mutableIntStateOf(0)
}

/**
 * [keys] — ключи строк списка, которые могут исчезнуть (без постоянных строк над и под ними). Сравнивается с
 * прошлой композицией: убранные видимые строки и есть то, на что список укоротится. [areaToggled] — строки убрала
 * свёрнутая область: соседи едут сразу и в темпе [ThingsListMotion.areaPlacement].
 */
@Composable
fun rememberListShrinkFiller(
    state: LazyListState,
    keys: List<Any>,
    areaToggled: Boolean = false
): ListShrinkFiller {
    val filler = remember { ListShrinkFiller() }
    val current = keys.toHashSet()
    if (current != filler.keys) {
        val removed = filler.keys - current
        filler.keys = current
        if (removed.isNotEmpty()) {
            // Раскладка прошлого кадра — без подписки: иначе композиция перезапускалась бы на каждом кадре прокрутки
            val (extra, height) = Snapshot.withoutReadObservation {
                missingHeightPx(state.layoutInfo, removed, scrolledPx(state)) to filler.heightPx
            }
            if (extra > 0) {
                filler.heightPx = height + extra
                filler.generation++
            }
        }
    }
    val generation = filler.generation
    LaunchedEffect(generation) {
        if (generation == 0) return@LaunchedEffect
        val total = filler.heightPx.toFloat()
        val motion = if (areaToggled) tween<Float>(ThingsMotion.STANDARD, easing = ThingsListMotion.leaveEasing)
        else tween(ThingsListMotion.LEAVE_RISE_MS, ThingsListMotion.LEAVE_DELAY_MS, ThingsListMotion.leaveEasing)
        try {
            state.scroll {
                var passed = 0f
                animate(0f, total, animationSpec = motion) { value, _ ->
                    scrollBy(passed - value)
                    passed = value
                    filler.heightPx = (total - value).roundToInt()
                }
            }
        } catch (e: CancellationException) {
            // Новая порция убранных строк — её эффект продолжит с текущей высоты. Прокрутку перебил палец — дожимаем
            if (!isActive) throw e
        }
        filler.heightPx = 0
    }
    return filler
}

/** Пустая строка [filler] — последней в списке, без animateItem */
fun LazyListScope.listShrinkFillerItem(filler: ListShrinkFiller) {
    item(key = LIST_SHRINK_FILLER_KEY) {
        Spacer(
            Modifier.fillMaxWidth().layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, filler.heightPx) { placeable.place(0, 0) }
            }
        )
    }
}

/** Насколько прокручен список; дальше начала он назад не уедет. Не в начале — заведомо больше любой нехватки */
private fun scrolledPx(state: LazyListState): Int =
    if (state.firstVisibleItemIndex == 0) state.firstVisibleItemScrollOffset else Int.MAX_VALUE

/**
 * Сколько высоты не хватит списку после ухода строк [removed], чтобы не подскроллиться назад: убранное минус то,
 * что и так скрыто за нижним краем. Конец списка не виден — ниже есть строки, укорачивание до края не дойдёт.
 */
internal fun missingHeightPx(info: LazyListLayoutInfo, removed: Set<Any>, scrolledPx: Int): Int {
    val visible = info.visibleItemsInfo
    val last = visible.lastOrNull() ?: return 0
    if (last.index != info.totalItemsCount - 1) return 0
    val removedPx = visible.filter { it.key in removed }.sumOf { it.size + info.mainAxisItemSpacing }
    if (removedPx == 0) return 0
    val hiddenBelow = (last.offset + last.size + info.afterContentPadding - info.viewportEndOffset).coerceAtLeast(0)
    return (removedPx - hiddenBelow).coerceIn(0, scrolledPx)
}
