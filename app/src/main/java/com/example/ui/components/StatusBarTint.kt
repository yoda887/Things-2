package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * Цвет полосы под строкой состояния. Приложение рисуется под прозрачной строкой состояния (edge-to-edge), но
 * экраны начинаются ниже неё, и полосу красит общий фон — она оставалась светлой, когда экран темнел (редактор
 * задачи, меню «+», поиск). Как в Things, она темнеет вместе с экраном: каждое затемнение сообщает свой цвет
 * ([StatusBarTintLayer]), полоса — их смесь поверх фона ([resolve]). Окна-диалоги затемняют её сами.
 */
class StatusBarTint {
    private val layers = mutableStateMapOf<Any, Pair<Int, () -> Color>>()

    fun set(key: Any, z: Int, color: () -> Color) {
        layers[key] = z to color
    }

    fun remove(key: Any) {
        layers.remove(key)
    }

    /** Цвет полосы: слои по порядку [z] поверх [base]. Читать при рисовании — цвета слоёв меняются каждый кадр */
    fun resolve(base: Color): Color =
        layers.values.sortedBy { it.first }.fold(base) { under, (_, color) -> color().compositeOver(under) }

    companion object {
        /** Фон экрана (затемнённый под редактором задачи) */
        const val BASE = 0
        /** Затемнение поверх экрана */
        const val OVERLAY = 1
    }
}

/** null — полосы нет (десктоп): слои никуда не сообщаются */
val LocalStatusBarTint = staticCompositionLocalOf<StatusBarTint?> { null }

/** Пока в композиции — полоса под строкой состояния окрашивается и цветом [color] (слой [z]) */
@Composable
fun StatusBarTintLayer(z: Int, color: () -> Color) {
    val tint = LocalStatusBarTint.current ?: return
    val key = remember { Any() }
    val current by rememberUpdatedState(color)
    DisposableEffect(tint, z) {
        tint.set(key, z) { current() }
        onDispose { tint.remove(key) }
    }
}
