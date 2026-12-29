package com.example.ui.theme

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
     * Обычный сдвиг строк: задача переезжает внутри списка (другой раздел, «Вечер», другой день в «Планах») или едет
     * на новое место из сворачиваемого редактора, соседи расступаются и смыкаются, появляется новая строка. Пружина
     * без отскока, как в Things 3: по эталону половина пути — за ~80 мс, 85 % — за ~170 мс
     */
    val placement: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    /**
     * Строка ушла из списка (выполнение, удаление, смена даты, перенос в другой список) — соседи поднимаются
     * с медленным стартом, чтобы угасание и подъём читались одним движением
     */
    val leaveEasing: Easing = FastOutSlowInEasing

    /**
     * Пауза между действием и уходом строки (выполнение, удаление): галочка и серый цвет успевают дорисоваться,
     * карточка редактора — сжаться
     */
    const val LEAVE_PAUSE_MS = ThingsMotion.SLOW

    /** То же при смене даты: дорисовывать нечего, успевает закрыться окно «Когда» */
    const val LEAVE_DATE_PAUSE_MS = ThingsMotion.BASE

    /**
     * Соседи трогаются, когда ушедшая строка почти погасла ([fadeOut]): фон строк прозрачный, и раньше они наезжали
     * на ещё видимую
     */
    const val LEAVE_DELAY_MS = 160

    /** Строка гаснет ([fadeOut]) */
    const val LEAVE_FADE_MS = ThingsMotion.BASE

    /** Соседи поднимаются ([leavePlacement]). Не из шкалы: с её шагом они успевали бы наехать на гаснущую строку */
    const val LEAVE_RISE_MS = 240

    /** Весь уход строки: угасание и подъём соседей */
    const val LEAVE_MS = LEAVE_DELAY_MS + LEAVE_RISE_MS

    /** Сдвиг соседей ушедшей строки — см. [LEAVE_DELAY_MS] и [leaveEasing] */
    val leavePlacement: FiniteAnimationSpec<IntOffset> =
        tween(LEAVE_RISE_MS, delayMillis = LEAVE_DELAY_MS, easing = leaveEasing)

    /** Область свернулась или раскрылась: сосед едет за то же время, на которое рассчитана очередь [cascadeFade] */
    val areaPlacement: FiniteAnimationSpec<IntOffset> = tween(ThingsMotion.STANDARD, easing = leaveEasing)

    /** Сдвиг строк по тому, что изменилось в списке; [other] — если строки не ушли */
    fun shift(change: ListChange, other: FiniteAnimationSpec<IntOffset> = placement): FiniteAnimationSpec<IntOffset> =
        when (change) {
            ListChange.LEFT -> leavePlacement
            ListChange.AREA_TOGGLED -> areaPlacement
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

    /** Строка уходит из списка — гаснет равномерно, потом соседи занимают её место ([leavePlacement]) */
    val fadeOut: FiniteAnimationSpec<Float> = tween(LEAVE_FADE_MS, easing = LinearEasing)

    /**
     * То, что встаёт на место ушедших строк (надпись «пусто»), проявляется, когда они уже погасли, —
     * не поверх них
     */
    val fadeInAfterExit: FiniteAnimationSpec<Float> = tween(ThingsMotion.STANDARD, delayMillis = LEAVE_FADE_MS)

    /**
     * Строка [step] из [steps] одинаковых строк, которые закрывает поднимающийся сосед (сворачивание области: нижняя —
     * [step] 0) или открывает опускающийся (раскрытие: верхняя — 0), гаснет или проявляется ровно за то время, пока
     * сосед проходит её высоту: строки исчезают и появляются по очереди, вслед за ним, а не все разом
     */
    fun cascadeFade(step: Int, steps: Int): FiniteAnimationSpec<Float> {
        val start = shiftTimeAt(step.toFloat() / steps)
        val end = shiftTimeAt((step + 1f) / steps)
        return tween(durationMillis = (end - start).coerceAtLeast(ThingsMotion.FAST), delayMillis = start, easing = LinearEasing)
    }

    /** Через сколько мс после начала сдвига [areaPlacement] строки проходят долю [fraction] пути */
    internal fun shiftTimeAt(fraction: Float): Int {
        if (fraction <= 0f) return 0
        if (fraction >= 1f) return ThingsMotion.STANDARD
        var low = 0f
        var high = 1f
        repeat(SHIFT_TIME_SEARCH_STEPS) {
            val mid = (low + high) / 2f
            if (leaveEasing.transform(mid) < fraction) low = mid else high = mid
        }
        return (high * ThingsMotion.STANDARD).roundToInt()
    }
}

// Деление пополам: 20 шагов — точность заведомо меньше миллисекунды на 300 мс
private const val SHIFT_TIME_SEARCH_STEPS = 20

/** [LazyItemScope.animateItem] с движением [ThingsListMotion]; null — без этой части анимации */
fun LazyItemScope.listItemMotion(
    placement: FiniteAnimationSpec<IntOffset>? = ThingsListMotion.placement,
    fadeIn: FiniteAnimationSpec<Float>? = ThingsListMotion.fadeIn,
    fadeOut: FiniteAnimationSpec<Float>? = ThingsListMotion.fadeOut
): Modifier = Modifier.animateItem(fadeInSpec = fadeIn, placementSpec = placement, fadeOutSpec = fadeOut)

/** Что изменилось в списке строк — по этому выбирается сдвиг [ThingsListMotion.shift] */
enum class ListChange {
    /** Строки только ушли (выполнены, удалены, перенесены в другой список) */
    LEFT,
    /** Область главного экрана свернули или раскрыли; [listChange] этого не различает — решает экран */
    AREA_TOGGLED,
    /** Остальное: строка переехала внутри списка, строки добавились или ничего не сдвинулось */
    OTHER
}

/** Изменение списка от ключей [previous] к [current] */
internal fun listChange(previous: List<Any>, current: List<Any>): ListChange {
    val previousSet = previous.toHashSet()
    val currentSet = current.toHashSet()
    // Переезд строки может заодно добавить или убрать заголовок раздела — сравнивается порядок общих строк
    return when {
        previous.filter { it in currentSet } != current.filter { it in previousSet } -> ListChange.OTHER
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
