package com.example.ui.screens.home.subcomponents

import com.example.domain.edits.TaskEditorFields
import com.example.ui.viewmodel.ProjectProgress
import com.example.ui.viewmodel.ActiveScreen
import com.example.ui.theme.ThingsStroke
import com.example.ui.theme.ThingsElevation
import com.example.ui.theme.ThingsSpacing
import com.example.ui.theme.ThingsIconSize
import com.example.ui.theme.ThingsMotion
import com.example.ui.theme.ThingsTheme
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.appendInlineContent
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.components.progressPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.data.model.Tag
import com.example.data.model.TaskSection
import com.example.data.model.toStartVal
import com.example.data.model.ChecklistItem
import com.example.ui.screens.home.components.ThingsCategoryListEvent
import com.example.ui.components.dragdrop.GenericDragDropState
import com.example.ui.screens.home.components.taskDragAndDrop
import com.example.ui.screens.home.components.UpcomingDay
import com.example.ui.screens.home.inlineeditor.ThingsTaskInlineEditor
import com.example.ui.screens.home.inlineeditor.utils.EditorOutsideTouch
import com.example.ui.screens.home.inlineeditor.utils.markInsideEditorArea
import com.example.ui.theme.dimens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.AppIcons
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.sp
import com.example.ui.components.ProjectProgressArc
import com.example.ui.components.hideSoftKeyboardNow
import androidx.compose.ui.platform.LocalView
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListBulleted
import com.example.ui.components.swipe.SwipeableTaskContainer

// Стопка при групповом перетаскивании: сдвиг второго и третьего слоя; промежуток вокруг редактора
private val STACK_LAYER_2_OFFSET = 8.dp
private val STACK_LAYER_3_OFFSET = 4.dp
private val EDITOR_EXTRA_PADDING = 10.dp

// Раскрытие новой задачи из кнопки «+»
private const val FAB_REVEAL_MS = 160

// Новая задача по нажатию на «+», как в Things: карточка вырастает из точки посадки кнопки — с этой доли размера,
// проявляясь, пока кнопка гаснет поверх неё
private const val FAB_TAP_REVEAL_MS = 140
private const val FAB_TAP_REVEAL_START_SCALE = 0.65f

private const val DELETE_ANIMATION_DELAY_MS = 300L

/**
 * Анимированный и интерактивный контейнер задачи.
 * Объединяет логику анимаций перетаскивания (Drag-and-Drop), затемнения (Dimming),
 * отображения встроенного редактора задачи (ThingsTaskInlineEditor) и стандартной строки.
 */
@Composable
fun AnimatedTaskItem(
    taskWrapper: ItemWithChecklist,
    dragDropState: GenericDragDropState,
    // Раскрыта ли эта задача. Остальное о редакторе — лямбдами: они читаются при отрисовке и жестах, и раскрытие
    // одной задачи не пересобирает все строки списка (первый кадр раскрытия тянулся до 40+ мс)
    isExpanded: Boolean,
    editorOpen: () -> Boolean,
    // Затенение строки (1 — без затенения), общее для списка
    dimAlpha: (taskId: String) -> Float,
    textPrimaryColor: Color,
    textSecondaryColor: Color,
    dividerColor: Color,
    highlightedTaskId: String?,
    projects: List<Item>,
    areas: List<com.example.data.model.Area> = emptyList(),
    allSavedTags: List<String>,
    allSavedTagObjects: List<Tag>,
    deletedTaskIds: List<String>,
    onDeletedTaskIdAdd: (String) -> Unit,
    onEvent: (ThingsCategoryListEvent) -> Unit,
    coroutineScope: CoroutineScope,
    screen: ActiveScreen,
    upcomingDays: List<UpcomingDay>,
    // Заголовки экрана проекта по порядку: перенос задачи меняет и её заголовок
    projectHeadingIds: List<String> = emptyList(),
    localTasksList: List<ItemWithChecklist>,
    displayTasks: List<ItemWithChecklist>,
    allTasks: List<ItemWithChecklist> = emptyList(),
    projectProgressMap: Map<String, ProjectProgress> = emptyMap(),
    onLocalTasksListChange: (List<ItemWithChecklist>) -> Unit,
    lazyListState: LazyListState,
    onWhenDialogVisibilityChange: (Boolean) -> Unit = {},
    onTagDialogVisibilityChange: (Boolean) -> Unit = {},
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isDragSelecting: Boolean = false,
    onToggleSelect: () -> Unit = {},
    selectedTaskIds: Set<String> = emptySet(),
    onExitSelectionMode: () -> Unit = {},
    dateBadge: String? = null,
    // Ушла из списка в своём редакторе и сжимается перед уходом
    leavingFromEditor: Boolean = false,
    editorOutsideTouch: EditorOutsideTouch? = null,
    editorLiveFields: com.example.ui.screens.home.inlineeditor.utils.EditorLiveFields? = null,
    // Перетаскивание в днях «Планов» — общий порядок задач и проектов дня
    upcomingDrag: com.example.ui.screens.home.components.UpcomingDragController? = null,
    modifier: Modifier = Modifier
) {
    val task = taskWrapper.item
    val view = LocalView.current
    val currentProject = remember(task.projectId, projects) {
        projects.firstOrNull { it.id == task.projectId }
    }
    val currentArea = remember(task.areaId, areas) {
        areas.firstOrNull { it.id == task.areaId }
    }
    val isDragTask = dragDropState.draggedItemKey == task.id
    // На время перетаскивания вид строки замораживается: задача и метка даты — такие, какими были,
    // когда её подняли. Во время жеста бизнес-логика меняет задаче дату и раздел (в Upcoming у задач
    // за 14-дневным горизонтом есть метка даты, у задач в днях — нет), и карточка под пальцем мигала
    // меткой на каждом заголовке. Куда встанет задача, показывает слот; новый вид строка получит
    // после отпускания. Сам жест работает с живыми данными (taskWrapper).
    val dragAppearance = remember(isDragTask) {
        if (isDragTask) taskWrapper.item to dateBadge else null
    }
    val rowTask = dragAppearance?.first ?: taskWrapper.item
    val rowDateBadge = if (dragAppearance != null) dragAppearance.second else dateBadge

    // Новая задача после сброса кнопки «+»: место под неё уже раздвинуто, и она раскрывается
    // из центра этого места. Строка сразу полной высоты — соседи второй раз не двигаются.
    val fabController = com.example.ui.components.fabdrag.LocalFabDragController.current
    val isFreshFromFab = fabController?.freshTaskId == task.id
    // Решается один раз, когда строка появилась: freshTaskId сбросится после раскрытия. Только на первое
    // раскрытие — строка остаётся в композиции, и повторное открытие тапом должно идти как обычно
    var focusTitleOnOpen by remember(task.id) { mutableStateOf(isFreshFromFab) }
    // Новая задача по тапу на «+»: раскрывается как обычно, но курсор сразу в названии
    var focusTitleFromTap by remember(task.id) { mutableStateOf(fabController?.focusTaskId == task.id) }
    // Раскрывается из нажатия на «+» (а не из сброса перетаскиванием) — решается один раз, при появлении строки
    val revealFromTap = remember(task.id) { fabController?.focusTaskId == task.id }
    LaunchedEffect(Unit) {
        if (focusTitleFromTap) fabController?.focusTaskId = null
    }
    // Сбрасывается, только когда редактор ушёл совсем: пока он открыт или сворачивается, настройки поля
    // (кнопка «Done» у клавиатуры) не должны меняться — иначе Compose перезапускает ввод и снова
    // показывает клавиатуру прямо во время её скрытия
    var wasExpandedOnce by remember(task.id) { mutableStateOf(false) }
    LaunchedEffect(isExpanded) {
        if (isExpanded) wasExpandedOnce = true
    }
    // Пустую задачу удаляют с анимацией (сворачивание, затем серая карточка) — в корутине. Если строка
    // уходит раньше (Back с открытым редактором, переход на другой экран), корутина отменяется вместе со
    // scope экрана, и пустая задача оставалась бы в базе — тогда удаляем сразу, без анимации
    var pendingDelete by remember(task.id) { mutableStateOf(false) }
    val currentTaskWrapper by rememberUpdatedState(taskWrapper)
    val currentOnEvent by rememberUpdatedState(onEvent)
    DisposableEffect(task.id) {
        onDispose {
            if (pendingDelete) {
                pendingDelete = false
                currentOnEvent(ThingsCategoryListEvent.DeleteTask(currentTaskWrapper))
            }
        }
    }
    val reveal = remember(task.id) {
        androidx.compose.animation.core.Animatable(if (isFreshFromFab) 0f else 1f)
    }
    LaunchedEffect(task.id, isFreshFromFab) {
        if (isFreshFromFab && reveal.value < 1f) {
            reveal.animateTo(
                1f,
                androidx.compose.animation.core.tween(
                    durationMillis = if (revealFromTap) FAB_TAP_REVEAL_MS else FAB_REVEAL_MS,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            )
            if (fabController?.freshTaskId == task.id) fabController.freshTaskId = null
        }
    }

    // Прогресс раскрытия читается только в лямбдах раскладки и отрисовки (layout, graphicsLayer,
    // drawBehind) и в snapshotFlow: иначе строка и весь встроенный редактор пересобирались бы
    // на каждом кадре анимации.
    val expansionProgressState = animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = com.example.ui.theme.AnimationConstants.TASK_EXPANSION_DURATION_MS.toInt(),
            easing = FastOutSlowInEasing
        ),
        label = "expansionProgress_${task.id}"
    )
    val expansionProgress: () -> Float = remember(expansionProgressState) { { expansionProgressState.value } }
    // Меняется только в начале раскрытия и в конце сворачивания — композиция узнаёт лишь об этих переходах.
    val isExpansionVisible by remember(expansionProgressState) {
        derivedStateOf { expansionProgressState.value > 0f }
    }
    val showEditor = isExpanded || isExpansionVisible
    LaunchedEffect(showEditor) {
        if (!showEditor && wasExpandedOnce) {
            focusTitleOnOpen = false
            focusTitleFromTap = false
        }
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val verticalGapLimit = MaterialTheme.dimens.taskExpandedVerticalGap
    val verticalGapLimitPx = with(density) { verticalGapLimit.toPx() }
    val extraTopPaddingPx = with(density) {
        (MaterialTheme.dimens.taskExpandedTopPadding - MaterialTheme.dimens.taskCollapsedTopPadding).toPx()
    }
    val extraBottomPaddingPx = with(density) {
        (MaterialTheme.dimens.taskExpandedBottomPadding - MaterialTheme.dimens.taskCollapsedBottomPadding).toPx()
    }
    val totalCompensationPx = verticalGapLimitPx + extraTopPaddingPx
    var prevPaddingPx by remember(task.id) { mutableFloatStateOf(0f) }

    // Раскрытая задача должна помещаться между тулбаром и плашкой действий внизу экрана.
    // Геометрию пишет раскладка карточки, читает только цикл ниже — без рекомпозиций.
    val cardGeometry = remember(task.id) { ExpandedCardGeometry() }
    // На сколько список уже подтянут ради этой задачи (его пишут раскрытие и выезд клавиатуры)
    val liftHolder = remember(task.id) { LiftHolder() }
    // Центр строки на экране — точка, из которой вырастает диалог When при свайпе вправо.
    // Держатель, а не состояние: его пишет раскладка и читает обработчик жеста, рекомпозиция не нужна.
    val rowCenter = remember(task.id) { RowCenter() }
    val currentIsExpanded by rememberUpdatedState(isExpanded)
    val isDimmed = remember(editorOpen) { { editorOpen() && !currentIsExpanded } }
    val topLimitPx = WindowInsets.statusBars.getTop(density) + with(density) { EXPANDED_TOP_LIMIT.toPx() }
    val bottomReservePx = WindowInsets.navigationBars.getBottom(density) + with(density) {
        (MaterialTheme.dimens.floatingToolbarBottomPadding + MaterialTheme.dimens.floatingToolbarHeight +
            EXPANDED_BOTTOM_GAP).toPx()
    }

    val imeInsets = WindowInsets.ime
    LaunchedEffect(focusTitleOnOpen) {
        if (!focusTitleOnOpen) return@LaunchedEffect
        // Новая задача появилась уже раскрытой, подтягивать по прогрессу нечего. Зато выезжает клавиатура:
        // список едет вместе с ней, чтобы карточка осталась над клавиатурой, а не ушла под неё.
        val gapPx = with(density) { ThingsSpacing.M.toPx() }
        val startNanos = withFrameNanos { it }
        // Тот же ход, что у обычного раскрытия задачи по тапу: ту же длительность и кривую
        // имеет подтяжка списка. Время идёт от первого кадра с замеренной карточкой.
        // Чуть быстрее обычного раскрытия: здесь всё остальное (раздвигание, раскрытие карточки) тоже ускорено
        val durationNs = 220_000_000L
        var timelineStart = -1L
        var prevProgress = 0f
        while (currentIsExpanded) {
            val now = withFrameNanos { it }
            if (now - startNanos > 1_800_000_000L) break
            val g = cardGeometry
            if (!g.measured || g.editorFullHeight <= 0 || g.rootHeight <= 0) continue
            if (timelineStart < 0L) timelineStart = now
            val progress = FastOutSlowInEasing.transform(((now - timelineStart).toFloat() / durationNs).coerceIn(0f, 1f))
            val imeTop = g.rootHeight - imeInsets.getBottom(density)
            val limit = minOf(imeTop.toFloat(), g.rootHeight - bottomReservePx)
            val overflow = g.top + g.editorFullHeight + g.pillsHeight - (limit - gapPx)
            val room = g.top - topLimitPx
            val pending = liftHolder.pendingComp
            // Подтяжка списка складывается из отложенной компенсации отступов и подъёма над клавиатурой;
            // компенсация сама сдвинет карточку вверх, поэтому подъём считается уже за её вычетом
            val remaining = pending + minOf(overflow - pending, room - pending).coerceAtLeast(0f)
            val span = 1f - prevProgress
            // Остаток раскладывается на остаток хода — одно движение, как при обычном раскрытии;
            // клавиатура растёт позже начала хода, поэтому остаток может прибавляться по пути
            val step = if (span <= 0f) remaining.coerceAtMost(48f)
            else remaining * ((progress - prevProgress) / span).coerceIn(0f, 1f)
            prevProgress = progress
            if (step > 0f) {
                lazyListState.dispatchRawDelta(step)
                val compPart = minOf(step, pending)
                liftHolder.pendingComp = pending - compPart
                liftHolder.liftPx += step - compPart
                liftHolder.liftAtCollapseStart = liftHolder.liftPx
            }
        }
    }

    LaunchedEffect(lazyListState, verticalGapLimitPx) {
        // Сколько список уже подтянут ради этой задачи, и сколько было к началу сворачивания
        var liftPx by liftHolder::liftPx
        var liftAtCollapseStart by liftHolder::liftAtCollapseStart
        // Прогресс предыдущего кадра: по нему считается, какую часть остатка проехать сейчас
        var prevProgress = 0f
        snapshotFlow { expansionProgressState.value }.collect { progress ->
            val currentPaddingPx = verticalGapLimitPx * progress
            val delta = currentPaddingPx - prevPaddingPx
            if (delta != 0f) {
                if (focusTitleOnOpen && !liftHolder.compDeferred && prevPaddingPx == 0f && delta > 0f) {
                    // Новая задача сразу полной высоты: компенсация отступов не должна выполняться рывком
                    // в первом кадре — её плавно отрабатывает пружина вместе с подъёмом над клавиатурой
                    liftHolder.compDeferred = true
                    liftHolder.pendingComp = delta
                } else {
                    lazyListState.dispatchRawDelta(delta)
                }
            }
            prevPaddingPx = currentPaddingPx

            if (currentIsExpanded) {
                // Раскрытие: список едет вместе с ростом карточки, а не после того, как она упрётся
                // в плашку действий. На каждом кадре считается, сколько ещё надо подтянуть, и этот
                // остаток раскладывается на остаток анимации — получается одно движение, которое
                // заканчивается вместе с раскрытием. Задача, которая помещается целиком, не сдвигается
                // вовсе; верх карточки не поднимается выше тулбара, даже если ради этого низ не влезет.
                val g = cardGeometry
                // У новой задачи, созданной перетаскиванием «+», подъём ведёт пружина выше (вместе с клавиатурой)
                if (!focusTitleOnOpen && g.measured && g.editorFullHeight > 0 && g.rootHeight > 0) {
                    // Замеренная высота редактора — с отступами этого кадра: они тоже едут по прогрессу
                    // (progressPadding), поэтому к концу раскрытия карточка станет выше на их остаток
                    val finalHeight = g.editorFullHeight +
                        (extraTopPaddingPx + extraBottomPaddingPx) * (1f - progress)
                    // Где окажется верх карточки к концу раскрытия, если больше не подтягивать список:
                    // компенсация верхнего отступа сдвинет его вниз на остаток своего хода
                    val finalTop = g.top - extraTopPaddingPx * (1f - progress)
                    // С плашками под карточкой — они тоже должны встать над панелью действий
                    val overflow = finalTop + finalHeight + g.pillsHeight - (g.rootHeight - bottomReservePx)
                    val room = finalTop - topLimitPx
                    val remaining = minOf(overflow, room).coerceAtLeast(0f)
                    val span = 1f - prevProgress
                    val step = if (span <= 0f) remaining
                    else remaining * ((progress - prevProgress) / span).coerceIn(0f, 1f)
                    if (step > 0f) {
                        lazyListState.dispatchRawDelta(step)
                        liftPx += step
                    }
                }
                liftAtCollapseStart = liftPx
            } else if (liftPx > 0f) {
                // Сворачивание: подтяжка возвращается вместе с прогрессом, задача встаёт на прежнее место
                val target = liftAtCollapseStart * progress
                val back = liftPx - target
                if (back > 0f) {
                    lazyListState.dispatchRawDelta(-back)
                    liftPx = target
                }
            }
            if (progress == 0f) {
                liftPx = 0f
                liftAtCollapseStart = 0f
            }
            prevProgress = progress
        }
    }

    val isBeingDeleted by remember(task.id) {
        derivedStateOf { deletedTaskIds.contains(task.id) }
    }

    val dragScale by animateFloatAsState(
        targetValue = if (isDragTask) 1.04f else 1.0f,
        label = "dragScale_${task.id}"
    )
    // Высота тени тоже читается только при отрисовке слоя (см. graphicsLayer карточки ниже).
    val dragElevationState = animateDpAsState(
        // У уходящей из списка тень спадает до того, как строка начнёт гаснуть: сквозь неё она видна серой рамкой
        targetValue = if (isDragTask || (showEditor && !leavingFromEditor)) ThingsElevation.CARD else ThingsElevation.NONE,
        animationSpec = tween(
            durationMillis = if (leavingFromEditor) ThingsMotion.BASE
            else com.example.ui.theme.AnimationConstants.TASK_EXPANSION_DURATION_MS.toInt(),
            easing = FastOutSlowInEasing
        ),
        label = "dragElev_${task.id}"
    )
    val hasElevation by remember(dragElevationState) {
        derivedStateOf { dragElevationState.value > ThingsElevation.NONE }
    }
    val zIndexValToUse = if (isDragTask) 100f else (if (showEditor) 1f else 0f)

    val containerBgColor = if (showEditor || isDragTask || hasElevation) ThingsTheme.colors.background else Color.Transparent

    val collapsedRadius = ThingsTheme.shapes.row
    val expandedRadius = ThingsTheme.shapes.row
    // Текущий радиус скругления карточки — только для чтения в лямбдах раскладки и отрисовки.
    val cornerRadius: () -> Dp = { lerp(collapsedRadius, expandedRadius, expansionProgress()) }
    // Форма для слоёв перетаскивания: вне перетаскивания прогресс в композиции не читается,
    // а во время перетаскивания он не меняется.
    val dragCornerShape = if (isDragTask) RoundedCornerShape(cornerRadius()) else RectangleShape

    val isSecondaryBatchItem = dragDropState.stackedDragKeys.isNotEmpty()
        && dragDropState.stackedDragKeys.contains(task.id)
        && task.id != dragDropState.draggedItemKey

    Box(
        modifier = modifier
            .zIndex(zIndexValToUse)
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = !isSecondaryBatchItem,
            enter = androidx.compose.animation.expandVertically(
                animationSpec = tween(
                    durationMillis = ThingsMotion.MEDIUM,
                    easing = FastOutSlowInEasing
                )
            ) + androidx.compose.animation.fadeIn(animationSpec = tween(ThingsMotion.BASE)),
            exit = androidx.compose.animation.shrinkVertically(
                animationSpec = tween(
                    durationMillis = ThingsMotion.MEDIUM,
                    easing = FastOutSlowInEasing
                )
            ) + androidx.compose.animation.fadeOut(animationSpec = tween(ThingsMotion.BASE))
        ) {
            Box {
                // Каскадный эффект стопки карточек под ведущей задачей при групповом перетаскивании
                if (isDragTask && dragDropState.hasStackedItems) {
                val stackCardBg = ThingsTheme.colors.stackCard
                val stackBorderColor = ThingsTheme.colors.hairline

                // 3-й слой стопки (если в пачке 3 или более задач)
                if (dragDropState.stackedDragKeys.size >= 3) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                val currentTranslationY = if (isDragTask) dragDropState.visualDragOffsetY(task.id) else 0f
                                val currentTranslationX = if (isDragTask) dragDropState.dragAccumulatedX else 0f
                                translationX = currentTranslationX + STACK_LAYER_2_OFFSET.toPx()
                                translationY = currentTranslationY + STACK_LAYER_2_OFFSET.toPx()
                                scaleX = dragScale
                                scaleY = dragScale
                                rotationZ = 3.2f
                                shadowElevation = ThingsElevation.STACK_3.toPx()
                                shape = dragCornerShape
                                clip = true
                            }
                            .background(stackCardBg, dragCornerShape)
                            .border(ThingsStroke.HAIRLINE, stackBorderColor, dragCornerShape)
                    )
                }

                // 2-й слой стопки
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val currentTranslationY = if (isDragTask) dragDropState.visualDragOffsetY(task.id) else 0f
                            val currentTranslationX = if (isDragTask) dragDropState.dragAccumulatedX else 0f
                            translationX = currentTranslationX + STACK_LAYER_3_OFFSET.toPx()
                            translationY = currentTranslationY + STACK_LAYER_3_OFFSET.toPx()
                            scaleX = dragScale
                            scaleY = dragScale
                            rotationZ = 1.6f
                            shadowElevation = ThingsElevation.FAB.toPx()
                            shape = dragCornerShape
                            clip = true
                        }
                        .background(stackCardBg, dragCornerShape)
                        .border(ThingsStroke.HAIRLINE, stackBorderColor, dragCornerShape)
                )
            }

            if (isDragTask) {
                val placeholderBgColor = ThingsTheme.colors.dropPlaceholder
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.5f) // Полупрозрачный
                        .zIndex(-1f) // Уровнем ниже всех задач в списке (в рамках контекста элемента)
                        .background(placeholderBgColor, dragCornerShape)
                )
            }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = if (isDragTask) dragDropState.dragAccumulatedX else 0f
                    translationY = if (isDragTask) dragDropState.visualDragOffsetY(task.id) else 0f
                    val r = reveal.value
                    if (revealFromTap) {
                        // Целиком, из центра — как из кнопки
                        val revealScale = FAB_TAP_REVEAL_START_SCALE + (1f - FAB_TAP_REVEAL_START_SCALE) * r
                        scaleX = dragScale * revealScale
                        scaleY = dragScale * revealScale
                        alpha = dimAlpha(task.id) * (r * 2f).coerceAtMost(1f)
                    } else {
                        scaleX = dragScale * (0.3f + 0.7f * r)
                        scaleY = dragScale * r
                        alpha = dimAlpha(task.id) * (r * 3f).coerceAtMost(1f)
                    }
                }
                .progressPadding(
                    progress = expansionProgress,
                    collapsed = PaddingValues(ThingsSpacing.NONE),
                    expanded = PaddingValues(vertical = verticalGapLimit)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        // Мгновенная компенсация ВСЕГО вертикального смещения при раскрытии:
                        // totalCompensationPx * progress = полное смещение (внешний зазор + внутренний top-padding)
                        // prevPaddingPx = сколько уже скомпенсировано скроллом (dispatchRawDelta)
                        // Разница компенсируется graphicsLayer мгновенно, в том же кадре отрисовки.
                        // По мере того как dispatchRawDelta догоняет, graphicsLayer плавно уменьшает компенсацию.
                        translationY = -(totalCompensationPx * expansionProgress() - prevPaddingPx)
                    }
                    .onGloballyPositioned { coordinates ->
                        // Видимый верх карточки (с учётом сдвига слоя выше) и высота окна — для подтяжки списка
                        if (showEditor) {
                            cardGeometry.top = coordinates.positionInRoot().y
                            cardGeometry.rootHeight = coordinates.findRootCoordinates().size.height
                            cardGeometry.measured = true
                        } else {
                            cardGeometry.measured = false
                        }
                    }
                    .layout { measurable, constraints ->
                        val extraPaddingPx = (EDITOR_EXTRA_PADDING * expansionProgress()).roundToPx()
                        val extendedConstraints = constraints.copy(
                            minWidth = (constraints.minWidth + extraPaddingPx * 2).coerceAtMost(constraints.maxWidth + extraPaddingPx * 2),
                            maxWidth = (constraints.maxWidth + extraPaddingPx * 2)
                        )
                        val placeable = measurable.measure(extendedConstraints)
                        layout(placeable.width - extraPaddingPx * 2, placeable.height) {
                            placeable.place(-extraPaddingPx, 0)
                        }
                    }
                    .graphicsLayer {
                        // То же, что shadow(dragElevation, shape): тень и обрезка по скруглению,
                        // но высота и радиус читаются при отрисовке слоя, а не в композиции.
                        val elevation = dragElevationState.value
                        shadowElevation = elevation.toPx()
                        shape = RoundedCornerShape(cornerRadius())
                        clip = elevation > ThingsElevation.NONE
                    }
                    .drawBehind {
                        // То же, что background(containerBgColor, shape) со скруглением текущего радиуса.
                        if (containerBgColor != Color.Transparent) {
                            val radius = cornerRadius().toPx()
                            drawRoundRect(containerBgColor, cornerRadius = CornerRadius(radius, radius))
                        }
                    }
            ) {
                if (showEditor) {
                    ThingsTaskInlineEditor(
                        task = taskWrapper,
                        projects = projects,
                        allSavedTags = allSavedTags,
                        allSavedTagObjects = allSavedTagObjects,
                        onNewTagCreated = { title, parentId -> onEvent(ThingsCategoryListEvent.CreateTag(title, parentId)) },
                        onDeleteTag = { tag -> onEvent(ThingsCategoryListEvent.DeleteTag(tag)) },
                        onUpdateTag = { tag -> onEvent(ThingsCategoryListEvent.UpdateTag(tag)) },
                        onUpdateTagsOrder = { tags -> onEvent(ThingsCategoryListEvent.UpdateTagsOrder(tags)) },
                        isDeletedExternally = { deletedTaskIds.contains(task.id) },
                        isExpanded = isExpanded,
                        autoFocusTitle = focusTitleOnOpen || focusTitleFromTap,
                        outsideTouch = editorOutsideTouch,
                        liveFields = editorLiveFields,
                        expansionProgress = expansionProgress,
                        pendingWidth = { EDITOR_EXTRA_PADDING * 2 * (1f - expansionProgress()) },
                        onFullHeightMeasured = { cardGeometry.editorFullHeight = it },
                        screen = screen,
                        onToggle = { currentTitle, currentNotes, currentSection, currentIsTonight, currentStartDate, currentDueDate, currentTags, currentProjectId, currentChecklist, currentPriority, currentReminderTime ->
                            val fields = TaskEditorFields(
                                currentTitle, currentNotes, currentSection, currentIsTonight, currentStartDate,
                                currentDueDate, currentTags, currentProjectId, currentPriority, currentReminderTime
                            )
                            onEvent(ThingsCategoryListEvent.ToggleEditedTask(taskWrapper, fields, currentChecklist))
                        },
                        onSave = { title, notes, section, isTonight, startDate, dueDate, tags, projectId, checklist, priority, reminderTime ->
                            val hasPositionChange = (projectId != task.projectId) ||
                                    (isTonight != task.isTonight) ||
                                    (startDate != task.startDate) ||
                                    (dueDate != task.dueDate) ||
                                    (section != task.section)

                            if (hasPositionChange) {
                                // 1. Начинаем плавное сворачивание редактора (300 мс).
                                // Редактор в процессе сворачивания продолжает отображать НОВЫЙ заголовок и НОВУЮ дату.
                                onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                                // 2. Применяем новые свойства во ViewModel ровно через 300 мс (после полного сворачивания редактора)
                                coroutineScope.launch {
                                    delay(com.example.ui.theme.AnimationConstants.TASK_EXPANSION_DURATION_MS)
                                    onEvent(
                                        ThingsCategoryListEvent.SaveTask(
                                            taskWrapper = taskWrapper,
                                            title = title,
                                            notes = notes,
                                            section = section,
                                            isTonight = isTonight,
                                            startDate = startDate,
                                            dueDate = dueDate,
                                            tags = tags,
                                            projectId = projectId,
                                            priority = priority,
                                            checklist = checklist,
                                            reminderTime = reminderTime
                                        )
                                    )
                                }
                            } else {
                                // Если свойства позиции не менялись — обновляем всё мгновенно
                                onEvent(
                                    ThingsCategoryListEvent.SaveTask(
                                        taskWrapper = taskWrapper,
                                        title = title,
                                        notes = notes,
                                        section = section,
                                        isTonight = isTonight,
                                        startDate = startDate,
                                        dueDate = dueDate,
                                        tags = tags,
                                        projectId = projectId,
                                        priority = priority,
                                        checklist = checklist,
                                        reminderTime = reminderTime
                                    )
                                )
                                onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                            }
                        },
                        onDelete = {
                            onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                            pendingDelete = true
                            coroutineScope.launch {
                                // 1. Сначала сворачиваем открытый редактор в обычную белую строку (300 мс)
                                delay(com.example.ui.theme.AnimationConstants.TASK_EXPANSION_DURATION_MS)
                                // 2. Включаем серое закрашивание серым кругом от чекбокса и серость текста (как при чекбоксе)
                                onDeletedTaskIdAdd(task.id)
                                // 3. Ждём 500 мс (стандартный таймер выполнения чекбокса)
                                delay(ThingsMotion.LONG.toLong())
                                // 4. Удаляем задачу из ViewModel -> animateItem растворяет серую карточку и подтягивает задачи
                                if (pendingDelete) {
                                    pendingDelete = false
                                    onEvent(ThingsCategoryListEvent.DeleteTask(taskWrapper))
                                }
                            }
                        },
                        onDone = {
                            onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                        },
                        // Черновик при уходе в фон: только запись задачи, раскрытую задачу не сбрасываем
                        onSaveDraft = { fields, checklist ->
                            onEvent(
                                ThingsCategoryListEvent.SaveTask(
                                    taskWrapper = taskWrapper,
                                    title = fields.title,
                                    notes = fields.notes,
                                    section = fields.section,
                                    isTonight = fields.isTonight,
                                    startDate = fields.startDate,
                                    dueDate = fields.dueDate,
                                    tags = fields.tags,
                                    projectId = fields.projectId,
                                    priority = fields.priority,
                                    checklist = checklist,
                                    reminderTime = fields.reminderTime
                                )
                            )
                        },
                        onWhenDialogVisibilityChange = onWhenDialogVisibilityChange,
                        onTagDialogVisibilityChange = onTagDialogVisibilityChange,
                        areas = areas,
                        onRepeatAction = { action -> onEvent(ThingsCategoryListEvent.RepeatTemplateAction(task.id, action)) },
                        onOpenRepeatTemplate = { task.repeatTemplateId?.let { onEvent(ThingsCategoryListEvent.OpenRepeatTemplate(it)) } },
                        onRepeatMove = { day -> onEvent(ThingsCategoryListEvent.RequestRepeatMove(task.id, day)) },
                        onNavigateToProject = { project ->
                            onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                            onEvent(ThingsCategoryListEvent.ClickProject(project))
                        },
                        onNavigateToArea = { area ->
                            onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                            onEvent(ThingsCategoryListEvent.ClickArea(area))
                        }
                    )
                } else {
                    SwipeableTaskContainer(
                        modifier = Modifier
                            .onGloballyPositioned { coordinates ->
                                // Смещение центра строки от центра экрана: из него диалог When вырастает
                                val root = coordinates.findRootCoordinates()
                                rowCenter.value = coordinates.boundsInRoot().center -
                                    Offset(root.size.width / 2f, root.size.height / 2f)
                            }
                            // В результатах поиска порядок задаёт выдача, перетаскивание отключено
                            .then(
                                if (screen == ActiveScreen.SEARCH) Modifier
                                else Modifier.taskDragAndDrop(
                                    state = dragDropState,
                                    taskWrapper = taskWrapper,
                                    screen = screen,
                                    upcomingDays = upcomingDays,
                                    projectHeadingIds = projectHeadingIds,
                                    localTasksList = localTasksList,
                                    filteredTasks = displayTasks,
                                    onLocalTasksListChange = onLocalTasksListChange,
                                    onTasksReordered = { items ->
                                        onEvent(ThingsCategoryListEvent.ReorderTasks(items))
                                    },
                                    selectedTaskIds = selectedTaskIds,
                                    onExitSelectionMode = onExitSelectionMode,
                                    todayGroupedDay = com.example.ui.components.LocalTodayGrouped.current,
                                    upcomingDrag = upcomingDrag
                                )
                            ),
                        onSwipeLeft = { onEvent(ThingsCategoryListEvent.SwipeTaskLeft(taskWrapper)) },
                        // В режиме мультивыбора свайп вправо закрывает режим выбора, как в Things (не окно «Когда»)
                        onSwipeRight = {
                            if (isSelectionMode) onEvent(ThingsCategoryListEvent.ExitSelectionMode)
                            else onEvent(ThingsCategoryListEvent.SwipeTaskRight(taskWrapper, rowCenter.value))
                        },
                        enabled = dragDropState.draggedItemKey == null
                                && !task.id.startsWith("cal_"),
                        allowSwipe = { !editorOpen() },
                        swipeRightPlain = isSelectionMode
                    ) {
                        TaskItemRow(
                            modifier = Modifier,
                            task = rowTask,
                            textPrimaryColor = textPrimaryColor,
                            textSecondaryColor = textSecondaryColor,
                            dividerColor = dividerColor,
                            // Отменённую задачу чекбокс возвращает в работу, а не отмечает выполненной
                            onToggle = {
                                if (task.status == Item.STATUS_CANCELLED) onEvent(ThingsCategoryListEvent.ToggleTaskCancel(task.id))
                                else onEvent(ThingsCategoryListEvent.ToggleTask(taskWrapper))
                            },
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleSelect()
                                } else if (editorOpen()) {
                                    editorOutsideTouch?.onCollapseRequested()
                                    view.hideSoftKeyboardNow()
                                    onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                                } else {
                                    // Карточка раскрывается в редактор — тот же отклик, что у свайпа карточки за порогом
                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                    onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(task.id))
                                }
                            },
                            projects = projects,
                            areas = areas,
                            showTodayIndicator = screen == ActiveScreen.TODAY && !task.isTonight,
                            isDragging = false,
                            dragOffsetY = 0f,
                            dragModifier = Modifier,
                            isFound = task.id == highlightedTaskId,
                            isDimmed = isDimmed,
                            isBeingDeleted = isBeingDeleted,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            isDragSelecting = isDragSelecting,
                            onToggleSelect = onToggleSelect,
                            screen = screen,
                            showCompletionFill = !leavingFromEditor,
                            dateBadge = rowDateBadge
                        )
                    }
                }
            }

        // Плашка проекта или области под карточкой — у задачи с проектом или областью (нажатие — к ним); у задачи
        // без них плашки нет, как в Things
        if (showEditor) {
            run {
                // Блок создаётся вместе с раскрытием (showEditor): с visible = true новый AnimatedVisibility пропустил бы
                // появление, и плашки вставали целиком в первом кадре — начальное состояние «скрыто», цель — isExpanded
                val pillsVisible = remember { androidx.compose.animation.core.MutableTransitionState(false) }
                pillsVisible.targetState = isExpanded
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = pillsVisible,
                    // Место под плашки растёт по тому же прогрессу, что и карточка, — соседи сдвигаются одним движением.
                    // Сами плашки не растут и не обрезаются: проявляются со второй трети раскрытия и заканчивают вместе с ним
                    modifier = Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, (placeable.height * expansionProgress()).roundToInt()) { placeable.place(0, 0) }
                    },
                    enter = androidx.compose.animation.fadeIn(tween(durationMillis = PILL_ENTER_MS, delayMillis = PILL_ENTER_DELAY_MS)),
                    exit = androidx.compose.animation.fadeOut(tween(ThingsMotion.BASE))
                ) {
                    val progress = if (currentProject != null) projectProgressMap[currentProject.id] else null
                    val completedCount = progress?.completed ?: 0
                    val totalCount = progress?.total ?: 0

                    val pillContentColor = ThingsTheme.colors.textSecondary
                    // Плашки шире строки на отступы раскрытой карточки — справа вровень с её краем
                    val pillRowModifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val extraPaddingPx = (EDITOR_EXTRA_PADDING * expansionProgress()).roundToPx()
                            val extendedConstraints = constraints.copy(
                                minWidth = (constraints.minWidth + extraPaddingPx * 2).coerceAtMost(constraints.maxWidth + extraPaddingPx * 2),
                                maxWidth = (constraints.maxWidth + extraPaddingPx * 2)
                            )
                            val placeable = measurable.measure(extendedConstraints)
                            layout(placeable.width - extraPaddingPx * 2, placeable.height) {
                                placeable.place(-extraPaddingPx, 0)
                            }
                        }
                    // Высота плашек — в подтяжку списка при раскрытии: иначе они уходили под панель действий
                    Column(modifier = Modifier.onSizeChanged { cardGeometry.pillsHeight = it.height }.padding(bottom = ThingsSpacing.XS)) {
                    // Плашка места — только у задачи с проектом или областью, как в Things; без них переносят кнопкой
                    // «Перемістити» внизу
                    if (currentProject != null || currentArea != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .layout { measurable, constraints ->
                                val extraPaddingPx = (EDITOR_EXTRA_PADDING * expansionProgress()).roundToPx()
                                val extendedConstraints = constraints.copy(
                                    minWidth = (constraints.minWidth + extraPaddingPx * 2).coerceAtMost(constraints.maxWidth + extraPaddingPx * 2),
                                    maxWidth = (constraints.maxWidth + extraPaddingPx * 2)
                                )
                                val placeable = measurable.measure(extendedConstraints)
                                layout(placeable.width - extraPaddingPx * 2, placeable.height) {
                                    placeable.place(-extraPaddingPx, 0)
                                }
                            }
                            // Отступ первой плашки от карточки — PILL_TOP_GAP
                            .padding(top = PILL_TOP_GAP, end = ThingsSpacing.L),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Нажатие на плашку — меню, как в Things: перейти в проект или область, или «Перемістити…»
                        var placeMenuOpen by remember(task.id) { mutableStateOf(false) }
                        Box {
                        Row(
                            modifier = Modifier
                                // Плашка — часть раскрытой задачи: нажатие на неё работает, а не сворачивает карточку
                                .then(editorOutsideTouch?.let { Modifier.markInsideEditorArea(it, "place") } ?: Modifier)
                                .clip(ThingsTheme.shapes.smallShape)
                                .clickable {
                                    if (currentProject == null && currentArea == null) {
                                        onEvent(ThingsCategoryListEvent.RequestMoveDialog)
                                    } else {
                                        placeMenuOpen = true
                                    }
                                }
                                .padding(start = ThingsSpacing.S, top = ThingsSpacing.XS, end = ThingsSpacing.NONE, bottom = ThingsSpacing.XS),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentProject != null) {
                                ProjectProgressArc(
                                    completed = completedCount,
                                    total = totalCount,
                                    color = pillContentColor,
                                    dashed = currentProject.start == com.example.data.model.Item.START_SOMEDAY,
                                    modifier = Modifier.size(ThingsIconSize.XS)
                                )
                            } else if (currentArea != null) {
                                Icon(
                                    imageVector = AppIcons.Area,
                                    contentDescription = null,
                                    tint = pillContentColor,
                                    modifier = Modifier.size(ThingsIconSize.XS)
                                )
                            } else {
                                // Без проекта и области — крестик в начале, как у строки «Без проєкту» в окне «Перемістити»
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Close,
                                    contentDescription = null,
                                    tint = pillContentColor,
                                    modifier = Modifier.size(ThingsIconSize.XS)
                                )
                            }
                            Spacer(modifier = Modifier.width(ThingsSpacing.XS_PLUS))
                            Text(
                                text = currentProject?.title ?: currentArea?.title ?: androidx.compose.ui.res.stringResource(com.example.R.string.move_no_project),
                                // Плашки под раскрытой задачей — полужирным (editorChecklistStrong), как в Things
                                style = ThingsTheme.type.editorChecklistStrong.copy(
                                    color = pillContentColor
                                ),
                                // Длинное название — в одну строку с многоточием, «›» остаётся видна
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(ThingsSpacing.XXS))
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = pillContentColor,
                                modifier = Modifier.size(ThingsIconSize.M)
                            )
                        }
                        com.example.ui.components.ThingsDropdownMenu(
                            expanded = placeMenuOpen,
                            onDismissRequest = { placeMenuOpen = false }
                        ) {
                            com.example.ui.components.ThingsMenuItem(
                                text = androidx.compose.ui.res.stringResource(
                                    if (currentProject != null) com.example.R.string.place_pill_open_project
                                    else com.example.R.string.place_pill_open_area
                                ),
                                icon = AppIcons.Area.takeIf { currentProject == null }
                                    // Проект — кружок, как значок проекта в списках
                                    ?: androidx.compose.material.icons.Icons.Outlined.RadioButtonUnchecked,
                                onClick = {
                                    placeMenuOpen = false
                                    // Задача сохраняется при сворачивании, затем переход
                                    editorOutsideTouch?.onCollapseRequested()
                                    onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                                    if (currentProject != null) {
                                        onEvent(ThingsCategoryListEvent.ClickProject(currentProject))
                                    } else if (currentArea != null) {
                                        onEvent(ThingsCategoryListEvent.ClickArea(currentArea))
                                    }
                                }
                            )
                            com.example.ui.components.ThingsMenuItem(
                                text = androidx.compose.ui.res.stringResource(com.example.R.string.place_pill_move),
                                icon = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowForward,
                                onClick = {
                                    placeMenuOpen = false
                                    onEvent(ThingsCategoryListEvent.RequestMoveDialog)
                                }
                            )
                        }
                        }
                    }
                    }
                    // Копия повторяющейся задачи — под плашкой места плашка с датой следующего повтора; нажатие —
                    // переход к шаблону. У шаблона плашки нет: правило и даты — в его карточке (RepeatEditorRow)
                    val templateId = if (task.isRepeatTemplate) null else task.repeatTemplateId
                    val storedRule = templateId?.let { com.example.ui.components.LocalRepeatRules.current[it] }
                    val repeatRule = storedRule?.let { com.example.domain.repeat.RepeatRule.decode(it.rrule) }
                    if (templateId != null && repeatRule != null) {
                        val nextDate = storedRule.takeIf { it.isActive }?.let { stored ->
                            val zone = java.time.ZoneId.systemDefault()
                            val state = com.example.domain.repeat.RepeatState(
                                rule = repeatRule,
                                nextOccurrence = stored.nextGenerationDate.takeIf { it > 0 }
                                    ?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() },
                                generated = stored.generatedCount,
                                active = stored.isActive
                            )
                            // «После выполнения»: пока ни одну копию не отметили, следующего дня нет — плашка с правилом;
                            // отметили — у шаблона появился день следующего повтора, и у всех его копий плашка — с ним
                            com.example.domain.repeat.RepeatPlan.upcoming(state, 1).first.firstOrNull()
                        }
                        // Как в Things: «Повторюється завтра», «Повторюється 25 жовт.» (год — если не текущий)
                        val today = java.time.LocalDate.now()
                        val nextPillText = when {
                            // Шаблон на паузе — как в Things: «Повторы приостановлены»
                            !storedRule.isActive -> androidx.compose.ui.res.stringResource(com.example.R.string.repeat_pill_paused)
                            nextDate == null -> null
                            nextDate == today -> androidx.compose.ui.res.stringResource(com.example.R.string.repeat_pill_today)
                            nextDate == today.plusDays(1) -> androidx.compose.ui.res.stringResource(com.example.R.string.repeat_pill_tomorrow)
                            else -> androidx.compose.ui.res.stringResource(
                                com.example.R.string.repeat_pill_on,
                                java.time.format.DateTimeFormatter.ofPattern(
                                    if (nextDate.year == today.year) "d MMM" else "d MMM yyyy", java.util.Locale.getDefault()
                                ).format(nextDate)
                            )
                        }
                        val summary = com.example.ui.screens.home.inlineeditor.dialogs.repeatRuleSummary(repeatRule)
                            .replaceFirstChar { it.lowercase() }
                        Row(
                            // Под плашкой места — меньший отступ: на глаз промежуток между плашками равен отступу первой
                            // плашки от карточки (тот кажется меньше из-за тени карточки)
                            modifier = pillRowModifier.padding(
                                top = if (currentProject != null || currentArea != null) PILL_BETWEEN_GAP else PILL_TOP_GAP,
                                end = ThingsSpacing.L
                            ),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    // Плашка повтора — часть раскрытой задачи, её нажатие работает
                                    .then(editorOutsideTouch?.let { Modifier.markInsideEditorArea(it, "repeat") } ?: Modifier)
                                    .clip(ThingsTheme.shapes.smallShape)
                                    .clickable {
                                        if (task.isRepeatTemplate) {
                                            onEvent(ThingsCategoryListEvent.RepeatTemplateAction(templateId, com.example.ui.screens.home.components.RepeatAction.EDIT))
                                        } else {
                                            editorOutsideTouch?.onCollapseRequested()
                                            onEvent(ThingsCategoryListEvent.ChangeInlineExpandedTaskId(null))
                                            onEvent(ThingsCategoryListEvent.OpenRepeatTemplate(templateId))
                                        }
                                    }
                                    .padding(start = ThingsSpacing.S, top = ThingsSpacing.XS, end = ThingsSpacing.NONE, bottom = ThingsSpacing.XS),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Значок — напротив середины первой строки: при переносе текста он остаётся вверху
                                var firstLineCenterPx by remember { mutableStateOf<Float?>(null) }
                                // Перенесённый текст занимает ширину самой длинной строки, а не всю доступную —
                                // плашка не оставляет пустоты перед «›» и стоит вплотную к правому краю
                                val textLayoutRef = remember { arrayOfNulls<androidx.compose.ui.text.TextLayoutResult>(1) }
                                Icon(
                                    imageVector = AppIcons.RepeatCopy,
                                    contentDescription = null,
                                    tint = pillContentColor,
                                    modifier = Modifier
                                        .align(Alignment.Top)
                                        .offset {
                                            val center = firstLineCenterPx ?: return@offset IntOffset.Zero
                                            IntOffset(0, (center - ThingsIconSize.XS.toPx() / 2f).roundToInt())
                                        }
                                        .size(ThingsIconSize.XS)
                                )
                                Spacer(modifier = Modifier.width(ThingsSpacing.XS_PLUS))
                                // «›» — в конце текста, сразу за последним словом (неразрывный пробел не даёт ей уйти
                                // на строку одной): плашка читается одной ссылкой и при переносе
                                val chevronSize = with(androidx.compose.ui.platform.LocalDensity.current) { ThingsIconSize.M.toSp() }
                                val pillText = nextPillText ?: androidx.compose.ui.res.stringResource(com.example.R.string.repeat_pill, summary)
                                Text(
                                    text = androidx.compose.ui.text.buildAnnotatedString {
                                        append(pillText)
                                        append(' ')
                                        appendInlineContent(REPEAT_PILL_CHEVRON, "›")
                                    },
                                    inlineContent = mapOf(
                                        REPEAT_PILL_CHEVRON to androidx.compose.foundation.text.InlineTextContent(
                                            androidx.compose.ui.text.Placeholder(
                                                width = chevronSize,
                                                height = chevronSize,
                                                placeholderVerticalAlign = androidx.compose.ui.text.PlaceholderVerticalAlign.TextCenter
                                            )
                                        ) {
                                            Icon(
                                                imageVector = androidx.compose.material.icons.Icons.Outlined.ChevronRight,
                                                contentDescription = null,
                                                tint = pillContentColor,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    ),
                                    style = ThingsTheme.type.editorChecklistStrong.copy(color = pillContentColor),
                                    onTextLayout = { layout ->
                                        textLayoutRef[0] = layout
                                        firstLineCenterPx = (layout.getLineTop(0) + layout.getLineBottom(0)) / 2f
                                    },
                                    modifier = Modifier
                                        .align(Alignment.Top)
                                        .weight(1f, fill = false)
                                        .layout { measurable, constraints ->
                                            val placeable = measurable.measure(constraints)
                                            val layout = textLayoutRef[0]
                                            val width = if (layout != null && layout.lineCount > 1) {
                                                (0 until layout.lineCount).maxOf { layout.getLineRight(it) }
                                                    .let { kotlin.math.ceil(it).toInt() }
                                                    .coerceIn(constraints.minWidth, placeable.width)
                                            } else placeable.width
                                            layout(width, placeable.height) { placeable.place(0, 0) }
                                        }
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
}
}

/**
 * Раскрытая задача не поднимается выше этой границы: высота тулбара и небольшой зазор под ним.
 * Той же зоной ограничена прокрутка списка с раскрытой задачей (CategoryListPanel).
 */
internal val EXPANDED_TOP_LIMIT = 64.dp

/** Зазор между низом раскрытой задачи и плашкой действий внизу экрана */
internal val EXPANDED_BOTTOM_GAP = 12.dp

/**
 * Геометрия карточки раскрываемой задачи. Её пишут раскладка карточки и редактора,
 * а читает только цикл подтяжки списка, поэтому это не snapshot-состояние: запись не вызывает рекомпозиций.
 */
/** Смещение центра строки от центра экрана — точка, из которой вырастает диалог When */
private class RowCenter {
    var value: Offset? = null
}

private class LiftHolder {
    var liftPx = 0f
    var liftAtCollapseStart = 0f
    // Компенсация отступов новой задачи, которую ещё предстоит плавно отработать
    var pendingComp = 0f
    var compDeferred = false
}

private class ExpandedCardGeometry {
    var top = 0f
    var rootHeight = 0
    var editorFullHeight = 0
    // Плашки под карточкой (место, повтор): они тоже должны встать над панелью действий
    var pillsHeight = 0
    var measured = false
}

/** Плашки под раскрытой задачей начинают проявляться с этой задержкой и заканчивают вместе с раскрытием (300 мс) */
private const val PILL_ENTER_DELAY_MS = ThingsMotion.FAST
private const val PILL_ENTER_MS = com.example.ui.theme.AnimationConstants.TASK_EXPANSION_DURATION_MS.toInt() - PILL_ENTER_DELAY_MS

/** Отступ над каждой плашкой под раскрытой задачей (место, повтор) — одинаковый, одна плашка или две */
private val PILL_TOP_GAP = ThingsSpacing.M
/** Отступ второй плашки от первой: тень карточки визуально съедает часть отступа первой плашки (~9 dp),
 *  поэтому между плашками отступ меньше — на глаз промежутки равны */
private val PILL_BETWEEN_GAP = 4.dp

/** Место «›» в конце текста плашки повтора под раскрытой задачей */
private const val REPEAT_PILL_CHEVRON = "repeat_pill_chevron"
