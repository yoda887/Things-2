package com.example.ui.screens.home.inlineeditor.dialogs

import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.flow.drop
import com.example.ui.theme.ThingsMotion
import com.example.ui.theme.ThingsAlpha
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateContentSize
import com.example.ui.theme.ThingsElevation
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.filled.Cancel
import com.example.ui.theme.dimens
import com.example.ui.theme.ThingsStroke
import com.example.ui.theme.ThingsSpacing
import com.example.ui.theme.ThingsIconSize
import com.example.R
import androidx.compose.ui.res.stringResource
import com.example.ui.theme.ThingsTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.animation.togetherWith
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.TaskSection
import com.example.ui.theme.AppIcons
import com.example.ui.components.Wheel
import com.example.ui.components.WHEEL_HEIGHT
import com.example.ui.components.WHEEL_ROW_HEIGHT
import com.example.ui.components.rememberWheelState
import com.example.ui.screens.home.inlineeditor.utils.isPastDate
import com.example.ui.screens.home.inlineeditor.utils.isTodayDate
import com.example.ui.screens.home.inlineeditor.utils.isTodayDateOrPast
import com.example.ui.screens.home.inlineeditor.utils.isSameDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView

private val WHEN_DIALOG_WIDTH = 336.dp
private val WHEN_DIALOG_VERTICAL_PADDING = 18.dp

sealed class CalendarCell {
    object Empty : CalendarCell()
    object PrevMonth : CalendarCell()
    object NextMonth : CalendarCell()
    data class Day(
        val day: Int,
        val isToday: Boolean,
        val monthLabel: String?,
        val timestamp: Long
    ) : CalendarCell()
}

/**
 * Вертикальные промежутки между блоками диалога. Цель — одинаковые зазоры на глаз, поэтому к
 * общему шагу добавлены поправки на собственные поля блоков: у ячеек календаря число сидит в
 * квадратной ячейке с большим запасом снизу, у строк с текстом запас меньше.
 */
/**
 * Рябь при нажатии внутри диалога: стандартная на тёмной карточке почти не видна —
 * поднимаем её заметность.
 */
@OptIn(ExperimentalMaterial3Api::class)
private val DialogRippleConfiguration: RippleConfiguration
    @Composable get() = RippleConfiguration(
        color = ThingsTheme.colors.overlayContent,
        rippleAlpha = RippleAlpha(pressedAlpha = 0.20f, focusedAlpha = 0.16f, draggedAlpha = 0.14f, hoveredAlpha = 0.08f)
    )

/** Фон кружка с крестиком: в эталоне он темнее карточки, а не светлее */

/** Отступ внутри строк: попадает в область нажатия, поэтому по пальцу строки стали крупнее */
private val ROW_VERTICAL_PADDING = 6.dp

private val GAP_AFTER_WEEKDAYS = 3.dp
/** Недель в календаре окна: текущая и три следующие */
private const val CALENDAR_WEEKS = 4
private val GAP_AFTER_TODAY = 0.dp
private val GAP_AFTER_EVENING = 18.dp
private val GAP_AFTER_CALENDAR = 7.dp
private val GAP_AFTER_SOMEDAY = 0.dp
private val GAP_BEFORE_CLEAR = 37.dp

/** Поля разделителя над строкой поставленного напоминания */
private val REMINDER_DIVIDER_PADDING = 4.dp

/** Кнопка Clear: высота как в эталоне, по бокам — те же поля, что у остального содержимого */
private val CLEAR_BUTTON_HEIGHT = 40.dp

/** Колонка иконок в строках: левое поле 28 dp и зазор до текста 8 dp — как в эталоне */
private val ROW_ICON_COLUMN_WIDTH = 35.dp

/** Отступ иконки от края содержимого: иконка у нас мельче эталонной, поэтому не центрируем её
 *  в колонке, а ставим на то же место, что в эталоне, — иначе не сходится зазор до текста */
private val ROW_ICON_START_INSET = 11.dp

/** Иконки «Сегодня» и «Сегодня вечером» — как в эталоне */
private val ROW_LEADING_ICON_SIZE = 18.dp

/** Масштаб, с которого диалог вырастает из строки */
private const val GROW_START_SCALE = 0.45f

/** Длительность роста диалога из строки */
private const val GROW_DURATION_MS = 180

/** Проявление карточки: заметно быстрее роста, чтобы рост было видно с самого начала */
private const val GROW_FADE_MS = 60

/** Гашение диалога при закрытии — размер при этом не меняется */
private const val CLOSE_DURATION_MS = 130

/** Выбор в окне «Когда?»: через столько мс после нажатия окно закрывается — видно, что выбрано */
private const val CHOICE_CLOSE_DELAY_MS = 30L

/** Затемнение фона под диалогом: как в эталоне — фон гаснет примерно до 0,8 исходной яркости */
private const val DIM_ALPHA = 0.20f

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ThingsWhenDialog(
    startDate: Long?,
    onStartDateChange: (Long?) -> Unit,
    section: TaskSection,
    onSectionChange: (TaskSection) -> Unit,
    isTonight: Boolean,
    onIsTonightChange: (Boolean) -> Unit,
    onShowCalendarHelperChange: (Boolean) -> Unit,
    onDismissRequest: () -> Unit,
    /** Напоминание задачи — время дня в минутах (null — нет) */
    reminderTime: Int? = null,
    /**
     * Смена напоминания. Не передана — строки напоминания в окне нет (у проектов и пакетного выбора
     * напоминаний нет)
     */
    onReminderTimeChange: ((Int?) -> Unit)? = null,
    /**
     * Смещение строки, по которой сделали свайп, от центра экрана. Из этой точки диалог вырастает.
     * Не передано — диалог просто проявляется по центру, как раньше.
     */
    growFromOffset: Offset? = null
) {
    // Календарь — всегда текущая неделя и три следующие; дата позже — строкой под ним (см. «Дальняя дата»)
    val calendarWeekOffset = 0

    val isTodayActive = (startDate == null || isTodayDateOrPast(startDate)) && section == TaskSection.TODAY && !isTonight
    val isThisEveningActive = (startDate == null || isTodayDateOrPast(startDate)) && section == TaskSection.TODAY && isTonight
    val isSomedayActive = startDate == null && section == TaskSection.SOMEDAY

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }
    // Как в Things: пока ничего не изменилось, в углу ✕; изменили то, что не закрывает окно само (напоминание), — ✓
    val opened = remember { listOf<Any?>(startDate, section, isTonight, reminderTime) }
    val changed = opened != listOf<Any?>(startDate, section, isTonight, reminderTime)
    // Страница выбора времени напоминания вместо календаря
    var pickingReminder by remember { mutableStateOf(false) }
    // Календарь на всё окно — открывается стрелками у краёв дат, как строка «Следующая» в окне «Повторять»
    var pickingDate by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    // Без разрешения на уведомления (Android 13+) напоминание не покажется — спрашиваем, когда его ставят
    val notificationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    fun ensureNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    /**
     * Ставит напоминание. Оно срабатывает в день задачи: без даты задача встаёт на сегодня, как в Things.
     * Дата нужна и задаче «Сегодня» без даты: иначе её напоминание повторялось бы каждый день
     */
    fun setReminder(minutes: Int) {
        onReminderTimeChange?.invoke(minutes)
        if (startDate == null) {
            onStartDateChange(System.currentTimeMillis())
            if (section != TaskSection.TODAY) {
                onSectionChange(TaskSection.TODAY)
                onIsTonightChange(false)
            }
            onShowCalendarHelperChange(true)
        }
        ensureNotificationPermission()
    }
    // Закрытие диалога: вызов onDismissRequest() сразу отдаёт закрытие системному
    // WindowManager (нативное уменьшение к центру, растворение и плавное снятие затемнения).
    val requestClose: () -> Unit = {
        onDismissRequest()
    }
    // Выбор (дата, «Сегодня», «Когда-нибудь»…) закрывает окно не сразу, а через CHOICE_CLOSE_DELAY_MS: видно,
    // на что нажали. Повторное нажатие за это время окно не закрывает дважды
    val choiceScope = rememberCoroutineScope()
    var choiceClosing by remember { mutableStateOf(false) }
    val closeAfterChoice: () -> Unit = {
        if (!choiceClosing) {
            choiceClosing = true
            choiceScope.launch {
                delay(CHOICE_CLOSE_DELAY_MS)
                requestClose()
            }
        }
    }
    // Выбор закрывает окно через CHOICE_CLOSE_DELAY_MS — до тех пор строки окна прежние: иначе появившаяся или
    // ушедшая «Очистить» и строка напоминания дёргают высоту уже закрывающегося окна. Меняется только отметка дня
    val shown = remember { ChoiceSnapshot() }
    if (!choiceClosing) {
        shown.reminderTime = reminderTime
        shown.hasTimeAssignment = startDate != null || (section != TaskSection.ANYTIME && section != TaskSection.INBOX)
    }

    // Открытие из строки: диалог начинается уменьшенной копией на месте строки и вырастает, доезжая
    // до центра экрана. Без точки старта — прежнее появление по центру.
    val grows = growFromOffset != null
    val startScale = if (grows) GROW_START_SCALE else 0.85f
    val scale by animateFloatAsState(
        targetValue = if (isVisible) 1f else startScale,
        animationSpec = if (grows) {
            tween(durationMillis = GROW_DURATION_MS, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        },
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = if (grows) {
            tween(
                durationMillis = GROW_FADE_MS,
                easing = LinearEasing
            )
        } else {
            spring(stiffness = Spring.StiffnessLow)
        },
        label = "alpha"
    )
    val view = LocalView.current

    Dialog(
        onDismissRequest = requestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        if (grows) {
            // Входная анимация окна отключена в стиле (рост делает Compose).
            // При закрытии системный WindowManager плавно уменьшает окно к центру и гасит затемнение.
            dialogWindow?.setWindowAnimations(com.example.R.style.DialogWindowAnimationGrowOpen)
            dialogWindow?.setDimAmount(DIM_ALPHA)
        }
        // Окно диалога подгоняется под содержимое, поэтому карточка сидит в развёрнутом на весь
        // экран боксе: иначе её сдвиг к строке выходил за окно и обрезался
        // Содержимое окна диалога сдвинуто вниз на высоту полосы состояния, из-за чего карточка
        // оказывалась ниже середины экрана. Компенсируем сдвиг, чтобы центр совпал с центром
        // экрана, как в эталоне.
        val hostView = LocalView.current
        val centerFixPx = remember(hostView) {
            // Внутри окна диалога отступ уже «съеден», поэтому высоту полосы берём у окна экрана
            val activityView = generateSequence(hostView.context) {
                (it as? android.content.ContextWrapper)?.baseContext
            }.filterIsInstance<android.app.Activity>().firstOrNull()?.window?.decorView
            androidx.core.view.ViewCompat.getRootWindowInsets(activityView ?: hostView)
                ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())?.top ?: 0
        }
        CompositionLocalProvider(LocalRippleConfiguration provides DialogRippleConfiguration) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(
            shape = ThingsTheme.shapes.dialogShape,
            colors = CardDefaults.cardColors(
                containerColor = ThingsTheme.colors.overlaySurface
            ),
            modifier = Modifier
                .offset { IntOffset(0, -centerFixPx) }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                    // Диалог не переезжает, а разворачивается вокруг точки строки: она остаётся на
                    // месте, поэтому уменьшенная копия стоит у строки и растёт от неё. Строку
                    // переводим в доли размера карточки; если она за её пределами — берём край.
                    growFromOffset?.let { from ->
                        // По горизонтали диалог раскрывается от левого края — оттуда же, где под
                        // строкой выезжает плашка с календарём. По вертикали — от самой строки.
                        transformOrigin = TransformOrigin(
                            pivotFractionX = 0f,
                            pivotFractionY = (0.5f + from.y / size.height).coerceIn(0f, 1f)
                        )
                    }
                }
                .width(WHEN_DIALOG_WIDTH)
                .wrapContentHeight()
        ) {
            // «Назад» при открытом барабане закрывает только его
            androidx.activity.compose.BackHandler(enabled = pickingReminder) { pickingReminder = false }
            androidx.activity.compose.BackHandler(enabled = pickingDate) { pickingDate = false }
            // Высота главной страницы — календарь выбора даты открывается в окне той же высоты, как в Things: окно не меняет размер
            var mainPagePx by remember { mutableIntStateOf(0) }
            val datePageHeight = with(LocalDensity.current) {
                mainPagePx.takeIf { it > 0 }?.toDp()
            }
            Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Появилась или ушла строка напоминания, кнопка «Очистить» — окно меняет высоту плавно
                    .animateContentSize(tween(ThingsMotion.QUICK, easing = FastOutSlowInEasing))
                    .padding(horizontal = ThingsSpacing.L, vertical = WHEN_DIALOG_VERTICAL_PADDING)
                    .onSizeChanged { if (!pickingDate) mainPagePx = it.height },
                // Промежутки между блоками задаются поштучно: у ячеек календаря и у текстов свои
                // внутренние поля, поэтому при одинаковом spacedBy расстояния выглядели разными
                verticalArrangement = Arrangement.spacedBy(ThingsSpacing.NONE)
            ) {
                androidx.compose.animation.AnimatedContent(
                    targetState = pickingDate,
                    transitionSpec = {
                        val spec = tween<androidx.compose.ui.unit.IntOffset>(ThingsMotion.MEDIUM, easing = FastOutSlowInEasing)
                        val dir = if (targetState) 1 else -1
                        (androidx.compose.animation.slideInHorizontally(spec) { it * dir } togetherWith
                            androidx.compose.animation.slideOutHorizontally(spec) { -it * dir })
                            .using(androidx.compose.animation.SizeTransform(clip = true) { _, _ -> tween(ThingsMotion.MEDIUM, easing = FastOutSlowInEasing) })
                    },
                    label = "whenPages"
                ) { picking ->
                Column(modifier = Modifier.fillMaxWidth()) {
                if (picking) {
                    val zone = java.time.ZoneId.systemDefault()
                    val selected = startDate?.takeIf { section == TaskSection.UPCOMING }
                        ?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
                    Column(modifier = if (datePageHeight != null) Modifier.height(datePageHeight) else Modifier) {
                    SubPage(
                        stringResource(R.string.ui_when),
                        onBack = { pickingDate = false },
                        trailing = { WhenHeaderButton(changed = changed, onClick = requestClose) }
                    ) {
                        RepeatCalendar(
                            selected = selected,
                            from = java.time.LocalDate.now(zone),
                            todayStar = true,
                            // Календарь занимает всё под заголовком: окно той же высоты, что главная страница «Когда?»
                            modifier = if (datePageHeight != null) Modifier.weight(1f) else Modifier.height(WHEN_FULL_CALENDAR_HEIGHT)
                        ) { date ->
                            val millis = date.atStartOfDay(zone).toInstant().toEpochMilli()
                            onStartDateChange(millis)
                            onSectionChange(if (isTodayDate(millis)) TaskSection.TODAY else TaskSection.UPCOMING)
                            onIsTonightChange(false)
                            onShowCalendarHelperChange(true)
                            closeAfterChoice()
                        }
                    }
                    }
                } else {
                // Top bar: "When?" and Close "✕" Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier.weight(5f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.ui_when),
                            style = ThingsTheme.type.dialogTitle.copy(color = ThingsTheme.colors.overlayContent)
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        WhenHeaderButton(changed = changed, onClick = requestClose)
                    }
                }

                Spacer(modifier = Modifier.height(MaterialTheme.dimens.dialogTitleGap))

                // 1. Today Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ThingsTheme.shapes.capsuleShape)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onStartDateChange(System.currentTimeMillis())
                            onSectionChange(TaskSection.TODAY)
                            onIsTonightChange(false)
                            onShowCalendarHelperChange(true)
                            closeAfterChoice()
                        }
                        .height(MaterialTheme.dimens.rowHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(ROW_ICON_COLUMN_WIDTH)
                            .padding(start = ROW_ICON_START_INSET),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = AppIcons.Today,
                            contentDescription = stringResource(R.string.category_today),
                            tint = Color.Unspecified,
                            modifier = Modifier.size(ROW_LEADING_ICON_SIZE)
                        )
                    }
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.category_today),
                        style = ThingsTheme.type.dialogRow.copy(color = ThingsTheme.colors.overlayContent),
                        modifier = Modifier.weight(5f)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (isTodayActive) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.cd_active_today),
                                tint = ThingsTheme.colors.accent,
                                modifier = Modifier.size(ThingsIconSize.S)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(GAP_AFTER_TODAY))

                // 2. This Evening Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ThingsTheme.shapes.capsuleShape)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onStartDateChange(System.currentTimeMillis())
                            onSectionChange(TaskSection.TODAY)
                            onIsTonightChange(true)
                            onShowCalendarHelperChange(true)
                            closeAfterChoice()
                        }
                        .height(MaterialTheme.dimens.rowHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(ROW_ICON_COLUMN_WIDTH)
                            .padding(start = ROW_ICON_START_INSET),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = AppIcons.Evening,
                            contentDescription = stringResource(R.string.category_this_evening),
                            tint = Color.Unspecified,
                            modifier = Modifier.size(ROW_LEADING_ICON_SIZE)
                        )
                    }
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.category_this_evening),
                        style = ThingsTheme.type.dialogRow.copy(color = ThingsTheme.colors.overlayContent),
                        modifier = Modifier.weight(5f)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (isThisEveningActive) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.cd_active_this_evening),
                                tint = ThingsTheme.colors.accent,
                                modifier = Modifier.size(ThingsIconSize.S)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(GAP_AFTER_EVENING))

                // Calendar section (Weekdays + 4 rows of dates) with tight vertical spacing
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(ThingsSpacing.XXS)
                ) {
                    // Weekday headers: Mon Tue Wed Thu Fri Sat Sun
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Короткие названия дней недели по языку системы, с понедельника
                    val weekdays = remember {
                        val names = java.text.DateFormatSymbols.getInstance().shortWeekdays
                        listOf(
                            java.util.Calendar.MONDAY, java.util.Calendar.TUESDAY, java.util.Calendar.WEDNESDAY,
                            java.util.Calendar.THURSDAY, java.util.Calendar.FRIDAY, java.util.Calendar.SATURDAY,
                            java.util.Calendar.SUNDAY
                        ).map { day -> names[day].replaceFirstChar { it.titlecase() } }
                    }
                    weekdays.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = ThingsTheme.type.subhead.copy(
                                color = ThingsTheme.colors.overlayContentSecondary
                            ),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(GAP_AFTER_WEEKDAYS))

                // Calendar cells
                val todayCal = Calendar.getInstance()
                val todayStartMonday = Calendar.getInstance().apply {
                    firstDayOfWeek = Calendar.MONDAY
                    set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val cells = remember(calendarWeekOffset) {
                    val list = mutableListOf<CalendarCell>()
                    val tempCal = (todayStartMonday.clone() as Calendar).apply {
                        add(Calendar.WEEK_OF_YEAR, calendarWeekOffset)
                    }
                    
                    for (i in 0 until 28) {
                        val dNum = tempCal.get(Calendar.DAY_OF_MONTH)
                        val cMonth = tempCal.get(Calendar.MONTH)
                        val cYear = tempCal.get(Calendar.YEAR)
                        
                        val isTod = (cYear == todayCal.get(Calendar.YEAR) &&
                                     cMonth == todayCal.get(Calendar.MONTH) &&
                                     dNum == todayCal.get(Calendar.DAY_OF_MONTH))
                                     
                        val mLabel = if (dNum == 1 || (i == 0 && calendarWeekOffset == 0) || (i == 1 && calendarWeekOffset > 0)) {
                            // Подпись месяца — на языке телефона, в именительном падеже («квіт.»), как в календаре «Повторять»
                            SimpleDateFormat("LLL", Locale.getDefault()).format(tempCal.time)
                        } else null
                        
                        val cTime = tempCal.timeInMillis
                        val isPast = isPastDate(cYear, cMonth, dNum, todayCal)
                        
                        if (i == 0 && calendarWeekOffset > 0) {
                            list.add(CalendarCell.PrevMonth)
                        } else if (i == 27) {
                            list.add(CalendarCell.NextMonth)
                        } else if (isPast) {
                            list.add(CalendarCell.Empty)
                        } else {
                            list.add(
                                CalendarCell.Day(
                                    day = dNum,
                                    isToday = isTod,
                                    monthLabel = mLabel,
                                    timestamp = cTime
                                )
                            )
                        }
                        tempCal.add(Calendar.DATE, 1)
                    }
                    list
                }

                // Display standard 4 rows of 7 items
                for (rowIdx in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (colIdx in 0 until 7) {
                            val cellIdx = rowIdx * 7 + colIdx
                            val cell = cells.getOrNull(cellIdx) ?: CalendarCell.Empty
                            
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(MaterialTheme.dimens.calendarCellHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                when (cell) {
                                    is CalendarCell.Empty -> {
                                        // Empty past day
                                    }
                                    is CalendarCell.PrevMonth -> {
                                        Icon(
                                            imageVector = Icons.Default.ChevronLeft,
                                            contentDescription = stringResource(R.string.cd_previous_month),
                                            tint = ThingsTheme.colors.overlayContentSecondary,
                                            modifier = Modifier
                                                .size(ThingsIconSize.M)
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    pickingDate = true
                                                }
                                        )
                                    }
                                    is CalendarCell.NextMonth -> {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = stringResource(R.string.cd_next_month),
                                            tint = ThingsTheme.colors.overlayContentSecondary,
                                            modifier = Modifier
                                                .size(ThingsIconSize.M)
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    pickingDate = true
                                                }
                                        )
                                    }
                                    is CalendarCell.Day -> {
                                        val isSelected = isSameDay(startDate, cell.timestamp) && section == TaskSection.UPCOMING
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onStartDateChange(cell.timestamp)
                                                    onSectionChange(if (isTodayDate(cell.timestamp)) TaskSection.TODAY else TaskSection.UPCOMING)
                                                    onIsTonightChange(false)
                                                    onShowCalendarHelperChange(true)
                                                    closeAfterChoice()
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            // Выбранный день — в кольце, как в окнах повтора
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(MaterialTheme.dimens.calendarCellHeight - ThingsSpacing.XXS)
                                                        .border(ThingsStroke.FOCUS, ThingsTheme.colors.accent, CircleShape)
                                                )
                                            }
                                            if (isSelected) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    val monthLabel = SimpleDateFormat("LLL", Locale.getDefault()).format(Date(cell.timestamp))
                                                    Text(
                                                        text = monthLabel,
                                                        style = ThingsTheme.type.bodySmall.copy(color = ThingsTheme.colors.overlayContent)
                                                    )
                                                    Text(
                                                        text = cell.day.toString(),
                                                        style = ThingsTheme.type.bodySmall.copy(color = ThingsTheme.colors.overlayContent)
                                                    )
                                                }
                                            } else if (cell.isToday) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = stringResource(R.string.category_today),
                                                    tint = ThingsTheme.colors.badgeText,
                                                    modifier = Modifier.size(ThingsIconSize.XS)
                                                )
                                            } else {
                                                if (cell.monthLabel != null) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Text(
                                                            text = cell.monthLabel,
                                                            style = ThingsTheme.type.bodySmall.copy(color = ThingsTheme.colors.overlayContent)
                                                        )
                                                        Text(
                                                            text = cell.day.toString(),
                                                            style = ThingsTheme.type.bodySmall.copy(color = ThingsTheme.colors.overlayContent)
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = cell.day.toString(),
                                                        style = ThingsTheme.type.dialogRow.copy(color = ThingsTheme.colors.overlayContent)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

                Spacer(modifier = Modifier.height(GAP_AFTER_CALENDAR))

            // Дальняя дата: старт позже четырёх недель календаря — строкой под ним, с галочкой, над «Когда-нибудь»;
            // нажатие открывает календарь на всё окно
            val calendarEndMillis = remember {
                Calendar.getInstance().apply {
                    firstDayOfWeek = Calendar.MONDAY
                    set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.WEEK_OF_YEAR, CALENDAR_WEEKS)
                }.timeInMillis
            }
            val farDate = startDate?.takeIf { section == TaskSection.UPCOMING && it >= calendarEndMillis }
            if (farDate != null) {
                val farLabel = remember(farDate) {
                    val sameYear = Calendar.getInstance().get(Calendar.YEAR) ==
                        Calendar.getInstance().apply { timeInMillis = farDate }.get(Calendar.YEAR)
                    SimpleDateFormat(if (sameYear) "EEE, d MMMM" else "EEE, d MMMM yyyy", Locale.getDefault()).format(Date(farDate))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ThingsTheme.shapes.capsuleShape)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            pickingDate = true
                        }
                        .height(MaterialTheme.dimens.rowHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(ROW_ICON_COLUMN_WIDTH)
                            .padding(start = ROW_ICON_START_INSET),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = AppIcons.Upcoming,
                            contentDescription = stringResource(R.string.cd_change_date),
                            tint = Color.Unspecified,
                            modifier = Modifier.size(ThingsIconSize.S)
                        )
                    }
                    Text(
                        text = farLabel,
                        style = ThingsTheme.type.dialogRow.copy(color = ThingsTheme.colors.overlayContent),
                        modifier = Modifier.weight(5f)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = ThingsTheme.colors.accent,
                            modifier = Modifier.size(ThingsIconSize.S)
                        )
                    }
                }
            }

            // 3. Someday Option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ThingsTheme.shapes.capsuleShape)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onStartDateChange(null)
                            onSectionChange(TaskSection.SOMEDAY)
                            onIsTonightChange(false)
                            onReminderTimeChange?.invoke(null)
                            onShowCalendarHelperChange(true)
                            closeAfterChoice()
                        }
                        .height(MaterialTheme.dimens.rowHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(ROW_ICON_COLUMN_WIDTH)
                            .padding(start = ROW_ICON_START_INSET),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = AppIcons.Someday,
                            contentDescription = stringResource(R.string.area_someday_heading),
                            tint = Color.Unspecified,
                            modifier = Modifier.size(ThingsIconSize.S)
                        )
                    }
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.category_someday),
                        style = ThingsTheme.type.dialogRow.copy(color = ThingsTheme.colors.overlayContent),
                        modifier = Modifier.weight(5f)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (isSomedayActive) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.cd_active_someday),
                                tint = ThingsTheme.colors.accent,
                                modifier = Modifier.size(ThingsIconSize.S)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(GAP_AFTER_SOMEDAY))

                // 4. Напоминание, как в Things: «+ Добавить напоминание» сразу ставит его на время по умолчанию;
                // поставленное — строка «Напоминание» со временем и крестиком, нажатие открывает барабан
                if (onReminderTimeChange != null) {
                    val reminderSet = shown.reminderTime != null
                    // Разделитель занимает место сразу (промежуток перед «Очистить» уменьшается на столько же —
                    // кнопка не сдвигается), а проявляется плавно
                    val dividerAlpha by animateFloatAsState(
                        targetValue = if (reminderSet) 1f else 0f,
                        animationSpec = tween(ThingsMotion.QUICK),
                        label = "reminderDivider"
                    )
                    if (reminderSet) {
                        HorizontalDivider(
                            modifier = Modifier
                                .padding(vertical = REMINDER_DIVIDER_PADDING)
                                .graphicsLayer { this.alpha = dividerAlpha },
                            color = ThingsTheme.colors.overlayDivider,
                            thickness = ThingsStroke.THIN
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ThingsTheme.shapes.capsuleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                if (reminderSet) {
                                    pickingReminder = true
                                } else {
                                    setReminder(com.example.domain.reminders.Reminders.defaultTime())
                                }
                            }
                            .height(MaterialTheme.dimens.rowHeight),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // «+ Добавить напоминание» плавно сменяется строкой «Напоминание» со временем, как в Things
                        androidx.compose.animation.AnimatedContent(
                            targetState = shown.reminderTime,
                            transitionSpec = { fadeIn(tween(ThingsMotion.QUICK)) togetherWith fadeOut(tween(ThingsMotion.QUICK)) },
                            contentKey = { it != null },
                            label = "reminderRow"
                        ) { time ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(ROW_ICON_COLUMN_WIDTH)
                                .padding(start = ROW_ICON_START_INSET),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Icon(
                                imageVector = if (time != null) AppIcons.Bell else Icons.Default.Add,
                                contentDescription = null,
                                tint = ThingsTheme.colors.overlayContentSecondary,
                                modifier = Modifier.size(ThingsIconSize.S)
                            )
                        }
                        Text(
                            text = stringResource(if (time != null) R.string.reminder_title else R.string.ui_add_reminder),
                            style = ThingsTheme.type.dialogRow.copy(
                                color = if (time != null) ThingsTheme.colors.overlayContent else ThingsTheme.colors.overlayContentSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (time != null) {
                            Text(
                                text = com.example.ui.screens.home.inlineeditor.utils.formatReminderTime(context, time),
                                style = ThingsTheme.type.dialogRow.copy(color = ThingsTheme.colors.accent)
                            )
                            // Шеврон цвета времени, как в Things: строка открывает барабан, убрать — «Убрать» на нём
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = ThingsTheme.colors.accent,
                                modifier = Modifier.size(ThingsIconSize.S)
                            )
                            Spacer(modifier = Modifier.width(ThingsSpacing.XS))
                        }
                        }
                        }
                    }
                }

                // Кнопка "Clear" для сброса даты в "Anytime" (форма полной пилюли, малиново-красный цвет)
                // Есть что очищать: дата или раздел, который задаёт это окно (Сегодня, вечер, Планы, Когда-нибудь).
                // «Входящие» и «В любое время» — без «Очистить»: у новой задачи во «Входящих» срока нет, как в Things
                val hasTimeAssignment = shown.hasTimeAssignment
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasTimeAssignment,
                    enter = fadeIn(tween(ThingsMotion.QUICK)),
                    exit = fadeOut(tween(ThingsMotion.QUICK))
                ) {
                Column {
                    // С поставленным напоминанием над его строкой стоит разделитель — на его высоту промежуток
                    // меньше, чтобы «Очистить» осталась на месте, когда «+ Добавить напоминание» сменяется строкой
                    Spacer(
                        modifier = Modifier.height(
                            if (shown.reminderTime != null && onReminderTimeChange != null) {
                                GAP_BEFORE_CLEAR - REMINDER_DIVIDER_PADDING * 2 - ThingsStroke.THIN
                            } else {
                                GAP_BEFORE_CLEAR
                            }
                        )
                    )
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onStartDateChange(null)
                            onSectionChange(TaskSection.ANYTIME)
                            onIsTonightChange(false)
                            onReminderTimeChange?.invoke(null)
                            onShowCalendarHelperChange(false)
                            closeAfterChoice()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThingsTheme.colors.clearAction,
                            contentColor = ThingsTheme.colors.overlayContent
                        ),
                        shape = ThingsTheme.shapes.capsuleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CLEAR_BUTTON_HEIGHT)
                    ) {
                        Text(
                            text = stringResource(R.string.cd_clear),
                            style = ThingsTheme.type.dialogButton
                        )
                    }
                }
                }
                }
                }
                }
            }
            // Барабан времени — карточка поверх нижней части окна, как в Things. Нажатие мимо неё закрывает её
            if (pickingReminder) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { pickingReminder = false }
                )
            }
            // Карточка проявляется и вырастает от строки напоминания внизу окна, как в Things
            androidx.compose.animation.AnimatedVisibility(
                visible = pickingReminder,
                enter = fadeIn(tween(WHEEL_CARD_ENTER_MS)) +
                    androidx.compose.animation.scaleIn(tween(WHEEL_CARD_ENTER_MS, easing = FastOutSlowInEasing), initialScale = WHEEL_CARD_START_SCALE, transformOrigin = TransformOrigin(0.5f, 1f)),
                exit = fadeOut(tween(ThingsMotion.FAST)) +
                    androidx.compose.animation.scaleOut(tween(ThingsMotion.FAST), targetScale = WHEEL_CARD_START_SCALE, transformOrigin = TransformOrigin(0.5f, 1f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = WHEEL_CARD_EDGE_INSET, bottom = WHEEL_CARD_EDGE_INSET)
            ) {
                ReminderWheelCard(
                    initialMinutes = reminderTime ?: com.example.domain.reminders.Reminders.defaultTime(),
                    onRemove = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onReminderTimeChange?.invoke(null)
                        pickingReminder = false
                    },
                    onSet = { minutes ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        setReminder(minutes)
                        pickingReminder = false
                    }
                )
            }
            }
        }
        }
        }
    }
}

/**
 * Кнопка в правом углу шапки «Когда?» — как в Things: ✕ в сером круге, пока ничего не изменилось,
 * ✓ в синем, когда изменили то, что не закрывает окно само (напоминание). Нажатие закрывает окно:
 * изменения уже применены
 */
@Composable
private fun WhenHeaderButton(changed: Boolean, onClick: () -> Unit) {
    val background by androidx.compose.animation.animateColorAsState(
        if (changed) ThingsTheme.colors.accent else ThingsTheme.colors.overlayControl,
        tween(ThingsMotion.QUICK), label = "whenHeaderButton"
    )
    Box(
        modifier = Modifier
            .size(MaterialTheme.dimens.dialogHeaderButtonSize)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (changed) Icons.Default.Check else Icons.Default.Close,
            contentDescription = stringResource(if (changed) R.string.cd_save else R.string.cd_close),
            tint = if (changed) ThingsTheme.colors.onAccent else ThingsTheme.colors.overlayContent,
            modifier = Modifier.size(ThingsIconSize.S)
        )
    }
}

/** Календарь на всё окно: шесть недель видно сразу, остальные — прокруткой */
private val WHEN_FULL_CALENDAR_HEIGHT = 264.dp

/** Карточка барабана: ширина — доля окна, как в эталоне; почти вплотную к правому нижнему углу окна */
private const val WHEEL_CARD_WIDTH_FRACTION = 0.88f
private val WHEEL_CARD_EDGE_INSET = 4.dp

/** Появление карточки: проявляется и вырастает из этого масштаба */
private const val WHEEL_CARD_ENTER_MS = 150
private const val WHEEL_CARD_START_SCALE = 0.9f

/** Колонки барабана — доли ширины карточки, как в эталоне */
private const val WHEEL_COLUMN_FRACTION = 0.22f

/** Шаг минут на барабане, как в Things */
private const val WHEEL_MINUTE_STEP = 5

/**
 * Карточка с барабаном времени напоминания, как в Things: светлее окна, часы, минуты с шагом 5 и, при
 * 12-часовом формате телефона, AM/PM; полоса выбора во всю ширину; внизу «Убрать» и «Установить».
 */
@Composable
private fun ReminderWheelCard(
    initialMinutes: Int,
    onRemove: () -> Unit,
    onSet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = LocalView.current
    val is24 = remember { android.text.format.DateFormat.is24HourFormat(context) }
    val rounded = (initialMinutes / WHEEL_MINUTE_STEP) * WHEEL_MINUTE_STEP
    val hour24 = rounded / 60
    val hours = if (is24) (0..23).map { "%02d".format(it) } else (1..12).map { it.toString() }
    val minutes = (0 until 60 step WHEEL_MINUTE_STEP).map { "%02d".format(it) }
    val periods = listOf("AM", "PM")
    val hourState = rememberWheelState(if (is24) hour24 else (hour24 + 11) % 12, hours.size, cyclic = true)
    val minuteState = rememberWheelState((rounded % 60) / WHEEL_MINUTE_STEP, minutes.size, cyclic = true)
    val periodState = rememberWheelState(if (hour24 >= 12) 1 else 0, periods.size, cyclic = false)
    // Карточка — голубоватая, светлее окна, как в Things; кнопки — ещё на ступень светлее её
    val cardColor = ThingsTheme.colors.overlayPopover
    val buttonColor = ThingsTheme.colors.overlayContent.copy(alpha = ThingsAlpha.SUBTLE).compositeOver(cardColor)
    BoxWithConstraints(modifier = modifier) {
    val cardWidth = maxWidth * WHEEL_CARD_WIDTH_FRACTION
    Column(
        modifier = Modifier
            .width(cardWidth)
            .shadow(ThingsElevation.CARD, ThingsTheme.shapes.dialogShape)
            .clip(ThingsTheme.shapes.dialogShape)
            .background(cardColor)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) { }
            .padding(ThingsSpacing.M)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(WHEEL_HEIGHT),
            contentAlignment = Alignment.Center
        ) {
            // Полоса выбранной строки — во всю ширину карточки
            com.example.ui.components.WheelSelectionBand(cardColor)
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                Wheel(hours, hourState, cardWidth * WHEEL_COLUMN_FRACTION)
                Wheel(minutes, minuteState, cardWidth * WHEEL_COLUMN_FRACTION)
                if (!is24) Wheel(periods, periodState, cardWidth * WHEEL_COLUMN_FRACTION)
            }
        }
        Spacer(modifier = Modifier.height(ThingsSpacing.M))
        Row(horizontalArrangement = Arrangement.spacedBy(ThingsSpacing.M)) {
            listOf(R.string.reminder_remove to onRemove, R.string.reminder_set to {
                val h = hourState.selected
                val m = minuteState.selected * WHEEL_MINUTE_STEP
                val h24 = if (is24) h else (h + 1) % 12 + if (periodState.selected == 1) 12 else 0
                onSet(h24 * 60 + m)
            }).forEach { (label, action) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(CLEAR_BUTTON_HEIGHT)
                        .clip(ThingsTheme.shapes.capsuleShape)
                        .background(buttonColor)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            action()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(label),
                        style = ThingsTheme.type.dialogButton.copy(color = ThingsTheme.colors.overlayContent)
                    )
                }
            }
        }
    }
    }
}

/** Календарь окна «Термін»: восемь недель видно сразу, остальные — прокруткой, как в Things */
private val DEADLINE_CALENDAR_HEIGHT = 352.dp

/** Промежуток над «Очистити» в окне «Термін» */
private val DEADLINE_GAP_BEFORE_CLEAR = 12.dp

/**
 * Окно «Термін», как Deadline в Things: тёмная карточка с заголовком и ✕, под ними — календарь недель подряд с
 * текущей ([RepeatCalendar]: подписи месяцев, при прокрутке — названия месяцев поверх недель), выбранный день обведён.
 * Нажатие на день ставит срок и закрывает окно; «Очистити» — только если срок уже стоит.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ThingsDeadlineDialog(
    dueDate: Long?,
    onDueDateChange: (Long?) -> Unit,
    onDismissRequest: () -> Unit,
    /**
     * Смещение нажатой строки дедлайна или флажка от центра экрана ([dialogGrowOrigin]): окно вырастает из неё,
     * как в Things. Не передано — проявляется по центру.
     */
    growFromOffset: Offset? = null
) {
    val view = LocalView.current
    val zone = java.time.ZoneId.systemDefault()
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }
    // Рост из точки — как у «Когда?» из строки при свайпе
    val grows = growFromOffset != null
    val scale by animateFloatAsState(
        targetValue = if (isVisible) 1f else if (grows) GROW_START_SCALE else 0.85f,
        animationSpec = if (grows) tween(durationMillis = GROW_DURATION_MS, easing = FastOutSlowInEasing)
        else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "deadlineScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = if (grows) tween(durationMillis = GROW_FADE_MS, easing = LinearEasing) else spring(stiffness = Spring.StiffnessLow),
        label = "deadlineAlpha"
    )
    // Выбор закрывает окно не сразу, а через CHOICE_CLOSE_DELAY_MS — видно, что выбрано
    val choiceScope = rememberCoroutineScope()
    var choiceClosing by remember { mutableStateOf(false) }
    val closeAfterChoice: () -> Unit = {
        if (!choiceClosing) {
            choiceClosing = true
            choiceScope.launch {
                delay(CHOICE_CLOSE_DELAY_MS)
                onDismissRequest()
            }
        }
    }
    // Как у «Когда?»: после выбора «Очистити» не появляется и не пропадает в закрывающемся окне
    val shown = remember { ChoiceSnapshot() }
    if (!choiceClosing) shown.hasDeadline = dueDate != null
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        if (grows) {
            // Входную анимацию окна делает Compose (рост), закрытие — системная, как у «Когда?»
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            dialogWindow?.setWindowAnimations(com.example.R.style.DialogWindowAnimationGrowOpen)
            dialogWindow?.setDimAmount(DIM_ALPHA)
        }
        // Как у «Когда?»: содержимое окна сдвинуто вниз на полосу состояния — возвращаем карточку в центр экрана
        val hostView = LocalView.current
        val centerFixPx = remember(hostView) {
            val activityView = generateSequence(hostView.context) {
                (it as? android.content.ContextWrapper)?.baseContext
            }.filterIsInstance<android.app.Activity>().firstOrNull()?.window?.decorView
            androidx.core.view.ViewCompat.getRootWindowInsets(activityView ?: hostView)
                ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())?.top ?: 0
        }
        CompositionLocalProvider(LocalRippleConfiguration provides DialogRippleConfiguration) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Card(
                    shape = ThingsTheme.shapes.dialogShape,
                    colors = CardDefaults.cardColors(containerColor = ThingsTheme.colors.overlaySurface),
                    modifier = Modifier
                        .offset { IntOffset(0, -centerFixPx) }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            // Окно разворачивается вокруг нажатой точки: она остаётся на месте (за краем карточки — край)
                            growFromOffset?.let { from ->
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = (0.5f + from.x / size.width).coerceIn(0f, 1f),
                                    pivotFractionY = (0.5f + from.y / size.height).coerceIn(0f, 1f)
                                )
                            }
                        }
                        .width(WHEN_DIALOG_WIDTH)
                        .wrapContentHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ThingsSpacing.L, vertical = WHEN_DIALOG_VERTICAL_PADDING)
                    ) {
                        // Заголовок «Термін» по центру и ✕ справа, как у «Когда?»
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f))
                            Box(modifier = Modifier.weight(5f), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.repeat_deadline),
                                    style = ThingsTheme.type.dialogTitle.copy(color = ThingsTheme.colors.overlayContent)
                                )
                            }
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(MaterialTheme.dimens.dialogHeaderButtonSize)
                                        .clip(CircleShape)
                                        .background(ThingsTheme.colors.overlayControl)
                                        .clickable { onDismissRequest() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_close),
                                        tint = ThingsTheme.colors.overlayContent,
                                        modifier = Modifier.size(ThingsIconSize.S)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(MaterialTheme.dimens.dialogTitleGap))
                        val selected = dueDate?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
                        RepeatCalendar(
                            selected = selected,
                            from = java.time.LocalDate.now(zone),
                            fromWithMonth = false,
                            showPastDays = true,
                            modifier = Modifier.height(DEADLINE_CALENDAR_HEIGHT)
                        ) { date ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onDueDateChange(date.atStartOfDay(zone).toInstant().toEpochMilli())
                            closeAfterChoice()
                        }
                        // «Очистити» — только когда срок уже стоит
                        if (shown.hasDeadline) {
                            Spacer(modifier = Modifier.height(DEADLINE_GAP_BEFORE_CLEAR))
                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onDueDateChange(null)
                                    closeAfterChoice()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ThingsTheme.colors.clearAction,
                                    contentColor = ThingsTheme.colors.overlayContent
                                ),
                                shape = ThingsTheme.shapes.capsuleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(CLEAR_BUTTON_HEIGHT)
                            ) {
                                Text(text = stringResource(R.string.cd_clear), style = ThingsTheme.type.dialogButton)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Запоминает смещение центра элемента от центра экрана — точку, из которой вырастает окно ([ThingsDeadlineDialog]).
 */
fun Modifier.dialogGrowOrigin(onOrigin: (Offset) -> Unit): Modifier = onGloballyPositioned { coordinates ->
    val root = coordinates.findRootCoordinates()
    onOrigin(coordinates.boundsInRoot().center - Offset(root.size.width / 2f, root.size.height / 2f))
}

/** Вид окна выбора на момент нажатия: обычные поля, не состояние — чтение не вызывает перекомпоновку. */
private class ChoiceSnapshot {
    var reminderTime: Int? = null
    var hasTimeAssignment = false
    var hasDeadline = false
}
