package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/**
 * Движение строк во всех списках (задачи, проекты, подзаголовки, области, заголовки, поиск) — одно на всё
 * приложение, чтобы строки разных видов уходили, появлялись и подтягивались одинаково.
 */
object ThingsListMotion {
    /**
     * Кривая сдвига строк — резкий старт, как в Things 3: по эталону ~85 % пути за первые 100 мс, остаток
     * дотягивается к 300 мс. С медленным стартом (FastOutSlowIn — 46 % к 100 мс) переехавшая строка заметно
     * ползла через весь список
     */
    val shiftEasing: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /**
     * Задача переезжает внутри списка (другой раздел, «Вечер», другой день в «Планах») или едет на новое место из
     * сворачиваемого редактора, соседи расступаются и смыкаются — быстро, как в Things
     */
    val placement: FiniteAnimationSpec<IntOffset> = tween(ThingsMotion.STANDARD, easing = shiftEasing)

    /**
     * Строка ушла из списка (выполнение, удаление, смена даты, перенос в другой список) — соседи поднимаются
     * мягче, чем при переезде: с резким стартом они за 100 мс закрывали гаснущую строку, и она будто пропадала
     */
    val leaveEasing: Easing = FastOutSlowInEasing

    /** Сдвиг соседей ушедшей строки — см. [leaveEasing] */
    val leavePlacement: FiniteAnimationSpec<IntOffset> = tween(ThingsMotion.STANDARD, easing = leaveEasing)

    /** Остальные сдвиги (новая строка, заголовок, баннер) — прежняя мягкая пружина списков */
    val otherPlacement: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    /** Сдвиг строк по тому, что изменилось в списке: переезд — [placement], уход — [leavePlacement], иначе [other] */
    fun shift(change: ListChange, other: FiniteAnimationSpec<IntOffset> = otherPlacement): FiniteAnimationSpec<IntOffset> =
        when (change) {
            ListChange.MOVED -> placement
            ListChange.LEFT -> leavePlacement
            ListChange.OTHER -> other
        }

    /**
     * Соседи, пока строку тянут пальцем: жёсткая пружина без отскока. Строку могут повести обратно, и сосед
     * развернётся посреди пути — пружина сохраняет скорость, а tween начал бы заново с нуля (виден рывок)
     */
    val dragPlacement: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    /** Строка проявляется — за то же время, что соседи раздвигаются */
    val fadeIn: FiniteAnimationSpec<Float> = tween(ThingsMotion.STANDARD)

    /** Строка уходит из списка — гаснет заметно, не пропадает: 150 мс на телефоне читались как исчезновение */
    val fadeOut: FiniteAnimationSpec<Float> = tween(ThingsMotion.MEDIUM)

    /**
     * То, что встаёт на место ушедших строк (надпись «пусто»), проявляется, когда они уже погасли, —
     * не поверх них
     */
    val fadeInAfterExit: FiniteAnimationSpec<Float> = tween(ThingsMotion.STANDARD, delayMillis = ThingsMotion.MEDIUM)

    /**
     * Строка [step] из [steps] одинаковых строк, которые закрывает поднимающийся сосед (сворачивание области: нижняя —
     * [step] 0) или открывает опускающийся (раскрытие: верхняя — 0), гаснет или проявляется ровно за то время, пока
     * сосед проходит её высоту: строки исчезают и появляются по очереди, вслед за ним, а не все разом
     */
    fun cascadeFade(step: Int, steps: Int, easing: Easing): FiniteAnimationSpec<Float> {
        val start = shiftTimeAt(step.toFloat() / steps, easing)
        val end = shiftTimeAt((step + 1f) / steps, easing)
        return tween(durationMillis = (end - start).coerceAtLeast(ThingsMotion.FAST), delayMillis = start, easing = LinearEasing)
    }

    /** Через сколько мс после начала сдвига с кривой [easing] строки проходят долю [fraction] пути */
    internal fun shiftTimeAt(fraction: Float, easing: Easing = shiftEasing): Int {
        if (fraction <= 0f) return 0
        if (fraction >= 1f) return ThingsMotion.STANDARD
        var low = 0f
        var high = 1f
        repeat(SHIFT_TIME_SEARCH_STEPS) {
            val mid = (low + high) / 2f
            if (easing.transform(mid) < fraction) low = mid else high = mid
        }
        return (high * ThingsMotion.STANDARD).roundToInt()
    }
}

// Деление пополам: 20 шагов — точность заведомо меньше миллисекунды на 300 мс
private const val SHIFT_TIME_SEARCH_STEPS = 20

/** [LazyItemScope.animateItem] с движением [ThingsListMotion]; null — без этой части анимации */
fun LazyItemScope.listItemMotion(
    placement: FiniteAnimationSpec<IntOffset>? = ThingsListMotion.otherPlacement,
    fadeIn: FiniteAnimationSpec<Float>? = ThingsListMotion.fadeIn,
    fadeOut: FiniteAnimationSpec<Float>? = ThingsListMotion.fadeOut
): Modifier = Modifier.animateItem(fadeInSpec = fadeIn, placementSpec = placement, fadeOutSpec = fadeOut)

/** Что изменилось в списке строк — по этому выбирается сдвиг [ThingsListMotion.shift] */
enum class ListChange {
    /** Оставшиеся строки встали в другом порядке: строка переехала внутри списка */
    MOVED,
    /** Строки только ушли (выполнены, удалены, перенесены в другой список) */
    LEFT,
    /** Остальное: строки добавились или ничего не сдвинулось */
    OTHER
}

/** Изменение списка от ключей [previous] к [current] */
internal fun listChange(previous: List<Any>, current: List<Any>): ListChange {
    val previousSet = previous.toHashSet()
    val currentSet = current.toHashSet()
    // Переезд строки может заодно добавить или убрать заголовок раздела — сравнивается порядок общих строк
    return when {
        previous.filter { it in currentSet } != current.filter { it in previousSet } -> ListChange.MOVED
        previous.any { it !in currentSet } -> ListChange.LEFT
        else -> ListChange.OTHER
    }
}

/**
 * Изменение списка с прошлой композиции по ключам [keys]. Анимация берёт сдвиг в кадре, где он начался, поэтому
 * значения на одно изменение хватает
 */
@androidx.compose.runtime.Composable
fun rememberListChange(keys: List<Any>): ListChange {
    val previous = androidx.compose.runtime.remember { arrayOf<List<Any>>(emptyList()) }
    // Каждый раз заново: следующая перекомпозиция без изменений ключей снова даёт OTHER
    val change = listChange(previous[0], keys)
    androidx.compose.runtime.SideEffect { previous[0] = keys }
    return change
}
