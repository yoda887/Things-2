package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListBulleted

// Группируем все кастомные иконки в один объект для удобного автокомплита
object AppIcons {

    // Кастомная иконка для Inbox (Ящик) из ic_inbox_black_24dp.xml
    val Inbox: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Inbox",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color(0xFF23A9EB)),
                stroke = SolidColor(Color(0xFF21A1DF)),
                strokeLineWidth = 1f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 2f)
                horizontalLineToRelative(-16f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(15f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(16f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                verticalLineToRelative(-15f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                close()
                moveTo(20f, 12.5f)
                horizontalLineToRelative(-3f)
                arcToRelative(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = false, -1f, 1f)
                verticalLineToRelative(5f)
                horizontalLineToRelative(-8f)
                verticalLineToRelative(-5f)
                arcToRelative(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = false, -1f, -1f)
                horizontalLineToRelative(-3f)
                verticalLineToRelative(-7f)
                horizontalLineToRelative(16f)
                close()
            }
        }.build()
    }

    // Кастомная иконка для Today (Звезда)
    val Today: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Today",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color(0xFFFECB2F)),
                stroke = SolidColor(Color(0xFFFECB2F)),
                strokeLineWidth = 0.5f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(15.09f, 8.26f)
                lineTo(22f, 9.27f)
                lineTo(17f, 14.14f)
                lineTo(18.18f, 21.02f)
                lineTo(12f, 17.77f)
                lineTo(5.82f, 21.02f)
                lineTo(7f, 14.14f)
                lineTo(2f, 9.27f)
                lineTo(8.91f, 8.26f)
                close()
            }
        }.build()
    }

    // Кастомная иконка для Upcoming (Календарь-сетка) из ic_upcoming_black_24dp.xml
    val Upcoming: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Upcoming",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color(0xFFD30062)),
                stroke = SolidColor(Color(0xFFC5015C)),
                strokeLineWidth = 1f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 4.3f)
                horizontalLineToRelative(2f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0.3f, 0.3f)
                verticalLineToRelative(1.5f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, -0.3f, 0.3f)
                horizontalLineToRelative(-2f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, -0.3f, -0.3f)
                verticalLineToRelative(-1.5f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0.3f, -0.3f)
                close()
                moveToRelative(-11f, 0f)
                horizontalLineToRelative(2f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0.3f, 0.3f)
                verticalLineToRelative(1.5f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, -0.3f, 0.3f)
                horizontalLineToRelative(-2f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, -0.3f, -0.3f)
                verticalLineToRelative(-1.5f)
                arcToRelative(0.3f, 0.3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0.3f, -0.3f)
                close()
                moveTo(18f, 3f)
                horizontalLineToRelative(-12f)
                arcToRelative(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, -4f, 4f)
                lineToRelative(0f, 10f)
                arcToRelative(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, 4f, 4f)
                horizontalLineToRelative(12f)
                arcToRelative(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, 4f, -4f)
                lineToRelative(0f, -10f)
                arcToRelative(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, -4f, -4f)
                close()
                moveToRelative(3.5f, 14f)
                arcToRelative(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, -3.5f, 3.5f)
                horizontalLineToRelative(-12f)
                arcToRelative(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, -3.5f, -3.5f)
                lineToRelative(0f, -9.5f)
                horizontalLineToRelative(19f)
                close()
            }
            path(
                stroke = SolidColor(Color(0xFFD25961)),
                strokeLineWidth = 1.2f
            ) {
                moveTo(5.5f, 10.5f)
                horizontalLineToRelative(3f)
                moveToRelative(2f, 0f)
                horizontalLineToRelative(3f)
                moveToRelative(2f, 0f)
                horizontalLineToRelative(3f)
                moveTo(5.5f, 13.5f)
                horizontalLineToRelative(3f)
                moveToRelative(2f, 0f)
                horizontalLineToRelative(3f)
                moveToRelative(2f, 0f)
                horizontalLineToRelative(3f)
                moveTo(5.5f, 16.5f)
                horizontalLineToRelative(3f)
                moveToRelative(2f, 0f)
                horizontalLineToRelative(3f)
                moveToRelative(2f, 0f)
                horizontalLineToRelative(3f)
            }
        }.build()
    }

    // Кастомная иконка для Anytime из ic_anytime_black_24dp.xml
    val Anytime: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Anytime",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color(0xFF3BA39A))
            ) {
                moveToRelative(2f, 8.5f)
                lineToRelative(10f, 6.5f)
                lineToRelative(10f, -6.5f)
                lineToRelative(-10f, -6.5f)
                close()
                moveToRelative(0.5f, 3.5f)
                lineToRelative(9.5f, 6.5f)
                lineToRelative(9.5f, -6.5f)
                arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0f, -2f)
                lineToRelative(-9.5f, 6.5f)
                lineToRelative(-9.5f, -6.5f)
                arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0f, 2f)
                close()
                moveToRelative(0f, 3.5f)
                lineToRelative(9.5f, 6.5f)
                lineToRelative(9.5f, -6.5f)
                arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0f, -2f)
                lineToRelative(-9.5f, 6.5f)
                lineToRelative(-9.5f, -6.5f)
                arcToRelative(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0f, 2f)
                close()
            }
        }.build()
    }

    /**
     * Повтор — круговая стрелка по часовой стрелке с наконечником вверху, как у повторяющихся задач в Things.
     * В строке шаблона она стоит на бледном круге ([com.example.ui.components.RepeatTemplateIcon]). Цвет задаёт tint.
     */
    val Repeat: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Repeat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 28f,
            viewportHeight = 28f
        ).apply {
            val stroke = SolidColor(Color.Black)
            // Поле 2 вокруг рисунка 24×24: длинный наконечник выходит за верх дуги. Окружность — по центру
            group(translationX = 2f, translationY = 2f) {
                // Дуга: от верха против часовой стрелки — через левый край и низ — почти до правого края: между концом
                // и наконечником заметный зазор
                path(stroke = stroke, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
                    moveTo(12f, 2.8f)
                    arcTo(9.2f, 9.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 20.12f, 7.68f)
                }
                // Наконечник в начале дуги — галочка из двух линий, смотрит вправо
                path(stroke = stroke, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                    moveTo(11.3f, -0.9f)
                    lineTo(15f, 2.8f)
                    lineTo(11.3f, 6.5f)
                }
            }
        }.build()
    }

    /**
     * Повтор у копии повторяющейся задачи или проекта — та же круговая стрелка с наконечником-галочкой, но
     * без круга под ней и на сетке 24 × 24: стоит мелко, в ряду служебных иконок строки справа от названия.
     * Цвет задаёт tint (серый, как у соседних иконок).
     */
    val RepeatCopy: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "RepeatCopy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.Black)
            // Дуга: от верха против часовой стрелки почти до правого края (зазор до наконечника), окружность по центру
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 4.4f)
                arcTo(7.6f, 7.6f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18.71f, 8.43f)
            }
            // Наконечник — галочка из двух линий, смотрит вправо
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11.6f, 1.6f)
                lineTo(14.4f, 4.4f)
                lineTo(11.6f, 7.2f)
            }
        }.build()
    }

    /**
     * Колокольчик напоминания — залитый, как в Things: на всю высоту квадрата, соразмерно звезде
     * «Сегодня», луне и ящику «Когда-нибудь». Цвет задаёт tint.
     */
    val Bell: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Bell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // Купол с расширением книзу
                moveTo(12f, 3.6f)
                curveTo(8.1f, 3.6f, 5.8f, 6.4f, 5.8f, 10.2f)
                lineTo(5.8f, 14.4f)
                curveTo(5.8f, 15.2f, 5.3f, 15.8f, 4.5f, 16.5f)
                lineTo(3.6f, 17.3f)
                curveTo(3.3f, 17.6f, 3.5f, 18.2f, 4f, 18.2f)
                lineTo(20f, 18.2f)
                curveTo(20.5f, 18.2f, 20.7f, 17.6f, 20.4f, 17.3f)
                lineTo(19.5f, 16.5f)
                curveTo(18.7f, 15.8f, 18.2f, 15.2f, 18.2f, 14.4f)
                lineTo(18.2f, 10.2f)
                curveTo(18.2f, 6.4f, 15.9f, 3.6f, 12f, 3.6f)
                close()
                // Ушко сверху
                moveTo(13.2f, 2.8f)
                arcTo(1.2f, 1.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10.8f, 2.8f)
                arcTo(1.2f, 1.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 13.2f, 2.8f)
                close()
                // Язычок снизу
                moveTo(9.4f, 19.4f)
                lineTo(14.6f, 19.4f)
                curveTo(14.4f, 20.9f, 13.3f, 22f, 12f, 22f)
                curveTo(10.7f, 22f, 9.6f, 20.9f, 9.4f, 19.4f)
                close()
            }
        }.build()
    }

    // Кастомная иконка для Someday из ic_someday_black_24dp.xml
    val Someday: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Someday",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color(0xFFCEC493)),
                stroke = SolidColor(Color(0xFFC6BD8F)),
                strokeLineWidth = 1f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveToRelative(2f, 2f)
                lineToRelative(0f, 4.5f)
                arcToRelative(0.5f, 0.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.5f, 0.5f)
                lineToRelative(19f, 0f)
                arcToRelative(0.5f, 0.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.5f, -0.5f)
                lineToRelative(0f, -4.5f)
                close()
                moveToRelative(0.75f, 7f)
                lineToRelative(0f, 11f)
                arcToRelative(0.8f, 0.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.8f, 0.8f)
                lineToRelative(17f, 0f)
                arcToRelative(0.8f, 0.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 0.8f, -0.8f)
                lineToRelative(0f, -11f)
                close()
                moveToRelative(6.25f, 1.85f)
                lineToRelative(6.2f, 0f)
                arcToRelative(0.25f, 0.25f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0.25f, 0.25f)
                lineToRelative(0f, 1.6f)
                arcToRelative(0.25f, 0.25f, 0f, isMoreThanHalf = false, isPositiveArc = true, -0.25f, 0.25f)
                lineToRelative(-6.2f, 0f)
                arcToRelative(0.25f, 0.25f, 0f, isMoreThanHalf = false, isPositiveArc = true, -0.25f, -0.25f)
                lineToRelative(0f, -1.6f)
                arcToRelative(0.25f, 0.25f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0.25f, -0.25f)
                close()
            }
        }.build()
    }

    // Кастомная иконка для Logbook из ic_logbook_black_24dp.xml
    val Logbook: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Logbook",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color(0xFF51BD63)),
                stroke = SolidColor(Color(0xFF50B661)),
                strokeLineWidth = 1f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.7f, 17f)
                lineToRelative(-4f, -4f)
                lineToRelative(1.41f, -1.41f)
                lineToRelative(2.59f, 2.58f)
                lineToRelative(5.59f, -5.59f)
                lineToRelative(1.41f, 1.42f)
                lineToRelative(-7f, 7f)
                close()
                moveToRelative(-6f, -13f)
                verticalLineToRelative(15f)
                curveToRelative(0f, 1f, 1f, 2f, 2f, 2f)
                lineToRelative(11f, 1f)
                curveToRelative(1f, 0f, 2f, -1f, 2f, -2f)
                verticalLineToRelative(-13f)
                curveToRelative(0f, -1f, -1f, -2f, -2f, -2f)
                close()
            }
            path(
                stroke = SolidColor(Color(0xFF50B661)),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.5f, 19f)
                verticalLineToRelative(-15f)
                curveToRelative(0f, -1f, -1f, -2f, -2f, -2f)
                horizontalLineToRelative(-13.5f)
                curveToRelative(-1f, 0f, -2f, 1f, -2f, 2f)
            }
        }.build()
    }

    // Используем by lazy для чистой ленивой инициализации
    val Evening: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "EveningIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                // Цвета оставлены оригинальными. 
                // Замените на Color.Black, если хотите, чтобы иконка красилась под тему приложения.
                fill = SolidColor(Color(0xFF91ADD9)),
                stroke = SolidColor(Color(0xFF89A5D1)),
                strokeLineWidth = 1f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.4f, 1.5f)
                curveToRelative(-4.96f, 0.8515f, -8.5857f, 5.1589f, -8.5857f, 10.1995f)
                curveToRelative(0f, 5.7153f, 4.6255f, 10.3484f, 10.3312f, 10.3483f)
                curveToRelative(4.6317f, -0.0002f, 8.6972f, -3.0882f, 9.9473f, -7.5554f)
                curveToRelative(-1.5454f, 1.2192f, -3.4565f, 1.8822f, -5.4248f, 1.8821f)
                curveToRelative(-4.8369f, -0.0001f, -8.7579f, -3.9211f, -8.758f, -8.758f)
                curveToRelative(0f, -2.2856f, 0.8937f, -4.4808f, 2.4899f, -6.1166f)
                close()
            }
        }.build()
    }

    val Area: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "CustomArea",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 15.5f)
                quadToRelative(0f, 2f, 1.8f, 2.9f)
                lineToRelative(6.4f, 3.2f)
                quadToRelative(1.8f, 0.9f, 3.6f, 0f)
                lineToRelative(6.4f, -3.2f)
                quadToRelative(1.8f, -0.9f, 1.8f, -2.9f)
                lineToRelative(0f, -7f)
                quadToRelative(0f, -2f, -1.8f, -2.9f)
                lineToRelative(-6.4f, -3.2f)
                quadToRelative(-1.8f, -0.9f, -3.6f, 0f)
                lineToRelative(-6.4f, 3.2f)
                quadToRelative(-1.8f, 0.9f, -1.8f, 2.9f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6.5f)
                curveToRelative(-1f, 1.2f, -0.2f, 1.9f, 0.8f, 2.4f)
                lineTo(10.2f, 12.1f)
                quadTo(12f, 13f, 13.8f, 12.1f)
                lineTo(20.2f, 8.9f)
                curveToRelative(1f, -0.5f, 1.8f, -1.2f, 0.8f, -2.4f)
            }
        }.build()
    }

    // Кастомная иконка буллет-списка (чеклист / мультивыбор задач) из ic_format_list_bulleted_black_24dp.xml
    val BulletList: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "BulletList",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Точка 1 (середина: y=12)
                moveTo(5f, 10.5f)
                curveToRelative(-0.8f, 0f, -1.5f, 0.7f, -1.5f, 1.5f)
                reflectiveCurveToRelative(0.7f, 1.5f, 1.5f, 1.5f)
                reflectiveCurveToRelative(1.5f, -0.7f, 1.5f, -1.5f)
                reflectiveCurveToRelative(-0.7f, -1.5f, -1.5f, -1.5f)
                close()

                // Точка 2 (верх: y=6)
                moveTo(5f, 4.5f)
                curveToRelative(-0.8f, 0f, -1.5f, 0.7f, -1.5f, 1.5f)
                reflectiveCurveToRelative(0.7f, 1.5f, 1.5f, 1.5f)
                reflectiveCurveToRelative(1.5f, -0.7f, 1.5f, -1.5f)
                reflectiveCurveToRelative(-0.7f, -1.5f, -1.5f, -1.5f)
                close()

                // Точка 3 (низ: y=18)
                moveTo(5f, 16.5f)
                curveToRelative(-0.8f, 0f, -1.5f, 0.7f, -1.5f, 1.5f)
                reflectiveCurveToRelative(0.7f, 1.5f, 1.5f, 1.5f)
                reflectiveCurveToRelative(1.5f, -0.7f, 1.5f, -1.5f)
                reflectiveCurveToRelative(-0.7f, -1.5f, -1.5f, -1.5f)
                close()

                // Линия 3 (низ: y=18)
                moveTo(10f, 18f)
                horizontalLineToRelative(11f)

                // Линия 2 (середина: y=12)
                moveTo(10f, 12f)
                horizontalLineToRelative(11f)

                // Линия 1 (верх: y=6)
                moveTo(10f, 6f)
                horizontalLineToRelative(11f)
            }
        }.build()
    }

    // Кастомная иконка дедлайна (флаг) из ic_deadline_24dp.xml
    val Deadline: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Deadline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Древко флага
                moveTo(6.5f, 4f)
                horizontalLineToRelative(-0.3f)
                verticalLineToRelative(17f)
                horizontalLineToRelative(0.3f)
                close()

                // Полотно флага с вырезом
                moveTo(8.5f, 4.5f)
                horizontalLineToRelative(11f)
                lineToRelative(-1f, 3.5f)
                lineToRelative(1f, 3.5f)
                horizontalLineToRelative(-11f)
                close()
            }
        }.build()
    }

    /*
     * Иконки меню «⋯» режима выбора — тонкий контур, как в меню Things (Mark as Completed, Duplicate, Share).
     * Цвет задаёт tint.
     */
    private const val MENU_ICON_STROKE = 1.6f

    /** «Завершить» — квадрат со скруглёнными углами и галочкой внутри */
    val MarkCompleted: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "MarkCompleted", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.Black)
            path(stroke = stroke, strokeLineWidth = MENU_ICON_STROKE, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 3.5f)
                horizontalLineTo(17f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20.5f, 7f)
                verticalLineTo(17f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 20.5f)
                horizontalLineTo(7f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3.5f, 17f)
                verticalLineTo(7f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 3.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = MENU_ICON_STROKE, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 12.2f)
                lineTo(10.8f, 15f)
                lineTo(16.2f, 9.2f)
            }
        }.build()
    }

    /** «Дублировать» — два квадрата: задний слева снизу, передний справа сверху с плюсом */
    val Duplicate: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Duplicate", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.Black)
            // Задний квадрат — видна только его часть, не закрытая передним
            path(stroke = stroke, strokeLineWidth = MENU_ICON_STROKE, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 8f)
                horizontalLineTo(6.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.5f, 11f)
                verticalLineTo(17.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6.5f, 20.5f)
                horizontalLineTo(13f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16f, 17.5f)
                verticalLineTo(16.5f)
            }
            // Передний квадрат
            path(stroke = stroke, strokeLineWidth = MENU_ICON_STROKE, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10.5f, 3.5f)
                horizontalLineTo(17.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20.5f, 6.5f)
                verticalLineTo(13.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 16.5f)
                horizontalLineTo(10.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7.5f, 13.5f)
                verticalLineTo(6.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.5f, 3.5f)
                close()
            }
            // Плюс в переднем квадрате
            path(stroke = stroke, strokeLineWidth = MENU_ICON_STROKE, strokeLineCap = StrokeCap.Round) {
                moveTo(14f, 7f)
                verticalLineTo(13f)
                moveTo(11f, 10f)
                horizontalLineTo(17f)
            }
        }.build()
    }

    /** «Поделиться» — открытая сверху коробка и стрелка вверх из неё */
    val Share: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "Share", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f
        ).apply {
            val stroke = SolidColor(Color.Black)
            path(stroke = stroke, strokeLineWidth = MENU_ICON_STROKE, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 9.5f)
                horizontalLineTo(6.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 4.5f, 11.5f)
                verticalLineTo(19.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 6.5f, 21.5f)
                horizontalLineTo(17.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 19.5f, 19.5f)
                verticalLineTo(11.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 17.5f, 9.5f)
                horizontalLineTo(15.5f)
            }
            path(stroke = stroke, strokeLineWidth = MENU_ICON_STROKE, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15f)
                verticalLineTo(2.5f)
                moveTo(8.5f, 6f)
                lineTo(12f, 2.5f)
                lineTo(15.5f, 6f)
            }
        }.build()
    }

    // Масштаб бирки в сетке 24 × 24 (общий для Tag и TagFilled)
    private const val TAG_SCALE = 1.1f

    // Кастомная контурная иконка тега в каноничном стиле Things 3 (бирка с отверстием)
    val Tag: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "ThingsTag",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Бирка увеличена на 10 % от центра сетки: на 24 dp она занимала только 18 dp
            group(name = "scaled", scaleX = TAG_SCALE, scaleY = TAG_SCALE, pivotX = 12f, pivotY = 12f) {
                // Контур бирки: канонический срез под 45° и параллельные грани со 100% симметрией
                path(
                    stroke = SolidColor(Color.White),
                    strokeLineWidth = 1.8f / TAG_SCALE,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                ) {
                    moveTo(12.0f, 3.0f)
                    horizontalLineTo(5.5f)
                    curveTo(4.1f, 3.0f, 3.0f, 4.1f, 3.0f, 5.5f)
                    verticalLineTo(12.0f)
                    lineTo(11.5f, 20.5f)
                    curveTo(12.3f, 21.3f, 13.3f, 21.3f, 14.3f, 20.5f)
                    lineTo(20.5f, 14.3f)
                    curveTo(21.3f, 13.3f, 21.3f, 12.3f, 20.5f, 11.5f)
                    lineTo(12.0f, 3.0f)
                    close()
                }
                // Отверстие (люверс) - сплошная залитая точка по канону Things 3
                path(
                    fill = SolidColor(Color.White)
                ) {
                    moveTo(7.5f, 6.0f)
                    arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 7.5f, 9.0f)
                    arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 7.5f, 6.0f)
                    close()
                }
            }
        }.build()
    }

    // Кастомная залитая иконка тега в каноничном стиле Things 3 (для активного выбора в диалогах)
    val TagFilled: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder(
            name = "ThingsTagFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Бирка увеличена на 10 % от центра сетки: на 24 dp она занимала только 18 dp
            group(name = "scaled", scaleX = TAG_SCALE, scaleY = TAG_SCALE, pivotX = 12f, pivotY = 12f) {
                // Тело бирки со 100% симметрией и вырезанным отверстием (EvenOdd)
                path(
                    fill = SolidColor(Color.White),
                    pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                ) {
                    moveTo(12.0f, 3.0f)
                    horizontalLineTo(5.5f)
                    curveTo(4.1f, 3.0f, 3.0f, 4.1f, 3.0f, 5.5f)
                    verticalLineTo(12.0f)
                    lineTo(11.5f, 20.5f)
                    curveTo(12.3f, 21.3f, 13.3f, 21.3f, 14.3f, 20.5f)
                    lineTo(20.5f, 14.3f)
                    curveTo(21.3f, 13.3f, 21.3f, 12.3f, 20.5f, 11.5f)
                    lineTo(12.0f, 3.0f)
                    close()

                    // Вырезанное отверстие
                    moveTo(7.5f, 5.9f)
                    arcTo(1.6f, 1.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 7.5f, 9.1f)
                    arcTo(1.6f, 1.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 7.5f, 5.9f)
                    close()
                }
            }
        }.build()
    }
}
