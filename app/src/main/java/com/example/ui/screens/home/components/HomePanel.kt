package com.example.ui.screens.home.components

import com.example.ui.theme.ThingsListMotion
import com.example.ui.theme.listItemMotion
import com.example.ui.components.listShrinkFillerItem
import com.example.ui.components.fabdrag.actionAt
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.boundsInRoot
import com.example.ui.screens.home.subcomponents.SelectionCircle
import com.example.ui.components.swipe.SwipeableTaskContainer
import com.example.ui.viewmodel.ActiveScreen
import com.example.domain.lists.InboxList
import com.example.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.ui.components.ThingsConfirmDialog
import com.example.ui.theme.ThingsTheme
import kotlinx.coroutines.launch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.selectionTint
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.relocation.bringIntoViewResponder
import kotlinx.coroutines.flow.first
import androidx.compose.ui.layout.LayoutCoordinates
import com.example.ui.components.fabdrag.FabDropTarget
import com.example.ui.components.fabdrag.LocalFabDragController
import com.example.ui.components.dragdrop.GenericDragDropState
import com.example.ui.components.dragdrop.rememberGenericDragDropState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import com.example.ui.components.hideSoftKeyboardThen
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.data.model.Area
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.data.model.TaskSection
import com.example.ui.components.ProjectProgressArc
import com.example.ui.theme.ThingsAlpha
import com.example.ui.components.AreaIconAnimated
import com.example.ui.screens.home.subcomponents.SmartListRow
import com.example.ui.theme.*

// Жест оттяжки главного экрана к Quick Find
// Строка «Налаштування» внизу главного экрана стоит на одной высоте с кнопкой «+» (56 dp, 16 dp от края)
private val HOME_FAB_SIZE = 56.dp
private val HOME_FAB_EDGE_MARGIN = 16.dp
/** Сколько держать каскад области: дольше сдвига строк, чтобы последний проект успел погаснуть (проявиться) */
private const val CASCADE_AREA_HOLD_MS = 600L
// Сдвиг проектов и областей на главном экране, кроме ухода строк
private val HOME_ROW_PLACEMENT = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = ThingsMotion.BASE, easing = FastOutSlowInEasing)
private const val HOME_SETTINGS_FILLER_KEY = "settings_filler"
private const val HOME_SETTINGS_ROW_KEY = "settings_row"
private val PULL_SEARCH_THRESHOLD = 100.dp
private val PULL_SEARCH_MAX_OFFSET = 150.dp
private val PULL_SEARCH_RESISTANCE_MAX = 32.dp
// Стрелка под полем при оттяжке: значок 32 × 14, концы в (3, 3), острие в (16, 11.75)
private val PULL_ARROW_WIDTH = 32.dp
private val PULL_ARROW_HEIGHT = 14.dp
private val PULL_ARROW_STROKE = 3.dp
private val PULL_ARROW_EDGE_X = 3.dp
private val PULL_ARROW_EDGE_Y = 3.dp
private val PULL_ARROW_TIP_X = 16.dp
private val PULL_ARROW_TIP_Y = 11.75.dp
private val PULL_ARROW_BASE_GAP = 10.dp
private val PULL_ARROW_OVERPULL_GAP = 30.dp
private val PULL_ARROW_CAPSULE_BOTTOM = 52.dp

private const val PULL_ACTIVE_TEXT_ALPHA = 0.9f

/**
 * Элементы плоского дерева проектов и областей на главном экране.
 * Объединение в один плоский список гарантирует непрерывность корутины
 * Drag-and-Drop (pointerInput) при перемещении проекта между областями.
 */
private sealed interface HomeTreeItem {
    val key: String
    val contentType: String

    data class ProjectItem(
        val project: Item,
        val areaId: String?
    ) : HomeTreeItem {
        override val key: String get() = HomeListKeys.project(project.id)
        override val contentType: String get() = "project"
    }

    /**
     * «N пізніших проєктів» под проектами без области, как в Things: сколько запланированных, отложенных и
     * повторяющихся проектов без области нет на главном экране ([areaId] — всегда null)
     */
    data class LaterProjects(val areaId: String?, val count: Int) : HomeTreeItem {
        override val key: String get() = "later_" + (areaId ?: "none")
        override val contentType: String get() = "later_projects"
    }

    /** Промежуток на месте пальца, пока тянут кнопку «+» (новый проект) */
    data object FabGap : HomeTreeItem {
        override val key: String get() = FabGapItem.KEY
        override val contentType: String get() = "fab_gap"
    }

    data class AreaHeaderItem(
        val area: Area,
        val index: Int,
        val hasProjects: Boolean,
        val isExpanded: Boolean,
        val showTopDivider: Boolean
    ) : HomeTreeItem {
        override val key: String get() = HomeListKeys.area(area.id)
        override val contentType: String get() = "area_header"
    }
}

/**
 * Ключи элементов LazyColumn на главном экране.
 *
 * Единый источник правды: по этим же ключам модификаторы перетаскивания проектов и сфер
 * решают, куда что можно класть. Раньше строки дублировались в трёх файлах.
 *
 * Движок перетаскивания про эти ключи ничего не знает: для него ключ — просто `Any`.
 */
/**
 * Индекс первой строки проектов и областей в списке главного экрана: перед ними — место под поиском, умные
 * списки и разделитель [HomeListKeys.ROOT_DIVIDER]. Добавили строку над ними — поправить и здесь.
 */
private const val HOME_TREE_FIRST_INDEX = 3

/**
 * Столько ждать, пока клавиатура начнёт выезжать после появления поля названия (на тестовом телефоне — ~1,3 с),
 * и столько же — пока доедет
 */
private const val HOME_EDIT_IME_WAIT_MS = 2_500L

/** Доля высоты экрана под клавиатурой — пока её настоящая высота ещё ни разу не была известна */
private const val HOME_EDIT_IME_GUESS_FRACTION = 0.4f

/** Запас между новой строкой и клавиатурой — в строках, как в Things */
private const val HOME_EDIT_MARGIN_ROWS = 2

/** Запас над новой строкой, пришедшей сверху: в Things она встаёт примерно на четверть высоты экрана */
private const val HOME_EDIT_TOP_MARGIN_ROWS = 3

private const val HOME_EDIT_NANOS_PER_MS = 1_000_000f

/**
 * Поле названия новой строки само список не двигает. Получив фокус (и при каждом сдвиге курсора), поле просит
 * показать себя — список прижимал строку к самому верху экрана и обрывал прокрутку главного экрана к ней, отчего
 * список дёргался. Место строки задаёт главный экран (LaunchedEffect(editingKey) в ThingsHomePanel)
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.homeEditKeepsListPlace(): Modifier =
    bringIntoViewResponder(HomeEditIgnoresBringIntoView)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private object HomeEditIgnoresBringIntoView : androidx.compose.foundation.relocation.BringIntoViewResponder {
    // Родителю — пустой прямоугольник в углу строки: он уже на экране, и списку прокручивать нечего
    override fun calculateRectForParent(localRect: androidx.compose.ui.geometry.Rect) = androidx.compose.ui.geometry.Rect.Zero
    override suspend fun bringChildIntoView(localRect: () -> androidx.compose.ui.geometry.Rect?) = Unit
}

internal object HomeListKeys {
    /** Префикс строки проекта */
    const val PROJECT_PREFIX = "proj_"

    /** Префикс заголовка сферы */
    const val AREA_PREFIX = "area_"

    /** Разделитель над списком проектов «без области» */
    const val ROOT_DIVIDER = "root_divider"

    fun project(projectId: String): String = "$PROJECT_PREFIX$projectId"

    fun area(areaId: String): String = "$AREA_PREFIX$areaId"

    /** Идентификатор проекта из ключа строки, либо null — если ключ не проектный */
    fun projectIdOrNull(key: String): String? =
        if (key.startsWith(PROJECT_PREFIX)) key.removePrefix(PROJECT_PREFIX) else null

    /** Идентификатор сферы из ключа строки, либо null — если ключ не сферный */
    fun areaIdOrNull(key: String): String? =
        if (key.startsWith(AREA_PREFIX)) key.removePrefix(AREA_PREFIX) else null
}

@Composable
fun ThingsHomePanel(
    allTasks: List<ItemWithChecklist>,
    projects: List<Item>,
    searchQuery: String,
    textPrimaryColor: Color,
    textSecondaryColor: Color,
    cardSurfaceColor: Color,
    dividerColor: Color,
    onSearchChange: (String) -> Unit,
    onSmartListClick: (ActiveScreen) -> Unit,
    onProjectClick: (Item) -> Unit,
    onAddProjectClick: () -> Unit,
    onSettingsClick: () -> Unit,
    // Two-level Areas management additions
    areas: List<Area> = emptyList(),
    // Более поздние проекты без области: строка «N пізніших проєктів» под проектами без области
    laterProjectCount: Int = 0,
    onLaterProjectsClick: () -> Unit = {},
    onAddAreaClick: () -> Unit = {},
    onDeleteArea: (Area) -> Unit = {},
    onDeleteProject: (Item) -> Unit = {},
    onAreaClick: (Area) -> Unit = {},
    // sourceBounds — прямоугольник поля поиска в координатах корня, из него разворачивается Quick Find
    onSearchClick: (sourceBounds: Rect?, wasPulled: Boolean) -> Unit = { _, _ -> },
    // [ИЗМЕНЕНИЕ]: Добавлено состояние активности поискового оверлея
    isSearchOverlayActive: Boolean = false,
    // [ИЗМЕНЕНИЕ]: Плавная прозрачность капсулы поиска для бесшовного cross-fade при закрытии оверлея
    searchCapsuleAlpha: Float = 1f,
    editingProjectId: String? = null,
    onEditingProjectIdChange: (String?) -> Unit = {},
    editingAreaId: String? = null,
    onEditingAreaIdChange: (String?) -> Unit = {},
    onCreateProjectAt: (id: String, areaId: String?, index: Int, projects: List<Item>) -> Unit = { _, _, _, _ -> },
    onRenameProject: (Item, String) -> Unit = { _, _ -> },
    onUpdateArea: (Area) -> Unit = {},
    onProjectsReordered: (List<Item>) -> Unit = {},
    onAreasReordered: (List<Area>) -> Unit = {},
    // Свайпы по проекту, как у задач: вправо — «Когда», влево — множественный выбор
    isProjectSelectionMode: Boolean = false,
    selectedProjectIds: Set<String> = emptySet(),
    onProjectSwipeRight: (Item, Offset?) -> Unit = { _, _ -> },
    onProjectSwipeLeft: (Item) -> Unit = {},
    onToggleProjectSelection: (Item) -> Unit = {},
    // Свёрнутые области — запоминаются между запусками; меняет их только пользователь (не перетаскивание)
    collapsedAreaIds: Set<String> = emptySet(),
    onAreaExpandedChange: (areaId: String, expanded: Boolean) -> Unit = { _, _ -> }
) {
    val view = LocalView.current

    val inboxCount = allTasks.count { InboxList.includes(it.item) }
    val todayCount = allTasks.count { it.item.isToday }

    val tasksByProject = remember(allTasks) {
        allTasks.groupBy { it.item.projectId }
    }

    // Свёрнутые с прошлого раза области — сразу, с первого кадра, без мигания раскрытыми
    val expandedStates = remember {
        mutableStateMapOf<String, Boolean>().apply { collapsedAreaIds.forEach { put(it, false) } }
    }
    // Область, у которой проекты гаснут (проявляются) по очереди вслед за строкой ниже — пока она сворачивается
    // (раскрывается). Сворачивание — на композицию позже: спецификацию ухода строка берёт из последней композиции,
    // в которой ещё была в списке, поэтому проекты должны узнать о каскаде до того, как уйдут
    var cascadeAreaId by remember { mutableStateOf<String?>(null) }
    var pendingCollapseAreaId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingCollapseAreaId) {
        val id = pendingCollapseAreaId ?: return@LaunchedEffect
        expandedStates[id] = false
        onAreaExpandedChange(id, false)
        pendingCollapseAreaId = null
    }
    LaunchedEffect(cascadeAreaId) {
        if (cascadeAreaId == null) return@LaunchedEffect
        kotlinx.coroutines.delay(CASCADE_AREA_HOLD_MS)
        cascadeAreaId = null
    }
    
    LaunchedEffect(areas) {
        areas.forEach { area ->
            if (expandedStates[area.id] == null) {
                expandedStates[area.id] = true // expanded by default
            }
        }
        if (expandedStates["no_area"] == null) {
            expandedStates["no_area"] = true
        }
    }

    // Confirmation dialog for project deletion (CASCADE warning)
    var projectToDelete by remember { mutableStateOf<Item?>(null) }

    if (projectToDelete != null) {
        val proj = projectToDelete!!
        val taskCountInProj = allTasks.count { it.item.projectId == proj.id }
        ThingsConfirmDialog(
            title = stringResource(R.string.delete_project_title),
            message = if (taskCountInProj > 0) {
                pluralStringResource(R.plurals.delete_project_message_tasks, taskCountInProj, proj.title, taskCountInProj)
            } else {
                stringResource(R.string.delete_project_message, proj.title)
            },
            confirmText = stringResource(R.string.delete),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                onDeleteProject(proj)
                projectToDelete = null
            },
            onDismiss = { projectToDelete = null }
        )
    }

    // [ИЗМЕНЕНИЕ]: Начальный индекс изменен с 1 на 0 для немедленного отображения поиска
    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = 0)
    val dragDropState = rememberGenericDragDropState(lazyListState)

    var localProjects by remember { mutableStateOf(projects) }
    var localAreas by remember { mutableStateOf(areas) }
    LaunchedEffect(projects, dragDropState.isInteracting, dragDropState.draggedItemKey) {
        if (!dragDropState.isInteracting && dragDropState.draggedItemKey == null) {
            localProjects = projects
        }
    }
    LaunchedEffect(areas, dragDropState.isInteracting, dragDropState.draggedItemKey) {
        if (!dragDropState.isInteracting && dragDropState.draggedItemKey == null) {
            localAreas = areas
        }
    }

    // [ИЗМЕНЕНИЕ]: Блок автоматического "прилипания" (snapping) и авто-скролла при поиске удалены для поддержки свободного скролла поиска без авто-доводки.

    // [ИЗМЕНЕНИЕ]: Реализация жеста pull-down с порогом 100.dp, лимитом свайпа 150.dp
    // и вызовом поиска только после завершения возвращающей анимации
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Промежуток над строкой «Налаштування»: пока весь список помещается на экране, он дотягивает строку
    // до нижнего края; список длиннее экрана — промежутка нет, строка идёт сразу под ним
    val homeSettingsFillerPx by remember {
        derivedStateOf {
            val info = lazyListState.layoutInfo
            val visible = info.visibleItemsInfo
            val filler = visible.firstOrNull { it.key == HOME_SETTINGS_FILLER_KEY }
            val last = visible.lastOrNull()
            if (filler == null || last == null || visible.first().index != 0 || last.key != HOME_SETTINGS_ROW_KEY) 0
            else (filler.size + info.viewportEndOffset - (last.offset + last.size)).coerceAtLeast(0)
        }
    }
    // Блок над списком под поле Quick Find — нужен и в обработчиках жеста
    val homeSearchBlockHeightDp = MaterialTheme.dimens.homeSearchBlockHeight
    val coroutineScope = rememberCoroutineScope()
    val pullOffset = remember { Animatable(0f) }
    // Поле поиска в покое (без сдвига оттяжки/прокрутки), координаты корня
    var searchFieldRestBounds by remember { mutableStateOf<Rect?>(null) }
    fun searchFieldBoundsAt(translationY: Float): Rect? = searchFieldRestBounds?.translate(0f, translationY)
    val thresholdPx = with(density) { PULL_SEARCH_THRESHOLD.toPx() }
    val maxOffsetPx = with(density) { PULL_SEARCH_MAX_OFFSET.toPx() }

    // Тактильный отклик при пересечении порога активации поиска (100.dp)
    val isPastThreshold = pullOffset.value >= thresholdPx
    var hasTriggeredThresholdHaptic by remember { mutableStateOf(false) }
    LaunchedEffect(isPastThreshold) {
        if (isPastThreshold && !hasTriggeredThresholdHaptic) {
            hasTriggeredThresholdHaptic = true
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        } else if (!isPastThreshold) {
            hasTriggeredThresholdHaptic = false
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val currentOffset = pullOffset.value
                return if (delta < 0 && currentOffset > 0f) {
                    val newOffset = (currentOffset + delta).coerceAtLeast(0f)
                    val consumed = newOffset - currentOffset
                    coroutineScope.launch { pullOffset.snapTo(newOffset) }
                    Offset(0f, consumed)
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                val isAtTop = lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0
                // [ИЗМЕНЕНИЕ]: Реагировать только на непосредственный жест пользователя, игнорируя инерционный скролл
                return if (source == NestedScrollSource.UserInput && delta > 0 && isAtTop) {
                    val newOffset = (pullOffset.value + delta * 0.5f).coerceAtMost(maxOffsetPx)
                    coroutineScope.launch { pullOffset.snapTo(newOffset) }
                    Offset(0f, delta)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val currentOffset = pullOffset.value
                if (currentOffset > 0f) {
                    // [ИЗМЕНЕНИЕ]: Вызываем поиск немедленно при отпускании, если порог превышен, 
                    // наряду с запуском возвращающей анимации
                    val triggered = currentOffset >= thresholdPx
                    if (triggered) {
                        val searchResistance = (currentOffset * 0.32f).coerceAtMost(with(density) { PULL_SEARCH_RESISTANCE_MAX.toPx() })
                        val sOffset = if (lazyListState.firstVisibleItemIndex > 0) {
                            with(density) { homeSearchBlockHeightDp.toPx() }
                        } else {
                            lazyListState.firstVisibleItemScrollOffset.toFloat().coerceAtMost(with(density) { homeSearchBlockHeightDp.toPx() })
                        }
                        onSearchClick(searchFieldBoundsAt(searchResistance - sOffset), true)
                    }
                    pullOffset.animateTo(0f, spring())
                    return available
                }
                return super.onPreFling(available)
            }
        }
    }

    val bkgColor = ThingsTheme.colors.background

    Box(modifier = Modifier.fillMaxSize().background(bkgColor).clipToBounds()) {

        // Two-level Areas & Projects tree (flattened to maintain gesture detector lifecycle across areas)
        val liveTree = remember(localProjects, localAreas, expandedStates.toMap(), dragDropState.draggedItemKey, laterProjectCount) {
            val result = mutableListOf<HomeTreeItem>()
            val noAreaProjects = localProjects.filter { it.areaId == null }
            noAreaProjects.forEach { project ->
                result.add(HomeTreeItem.ProjectItem(project, null))
            }
            if (laterProjectCount > 0) result.add(HomeTreeItem.LaterProjects(null, laterProjectCount))
            localAreas.forEachIndexed { index, area ->
                val areaProjects = localProjects.filter { it.areaId == area.id }
                val hasProjects = areaProjects.isNotEmpty()
                val isExpanded = expandedStates[area.id] ?: true
                val showTopDivider = index > 0 || noAreaProjects.isNotEmpty()
                result.add(
                    HomeTreeItem.AreaHeaderItem(
                        area = area,
                        index = index,
                        hasProjects = hasProjects,
                        isExpanded = isExpanded,
                        showTopDivider = showTopDivider
                    )
                )
                if (isExpanded) {
                    areaProjects.forEach { project ->
                        result.add(HomeTreeItem.ProjectItem(project, area.id))
                    }
                } else if (hasProjects) {
                    // Если область свёрнута, но один из её проектов сейчас удерживается/перетаскивается пользователем — сохраняем его в дереве списка
                    val draggedKey = dragDropState.draggedItemKey
                    areaProjects.filter { HomeListKeys.project(it.id) == draggedKey }.forEach { project ->
                        result.add(HomeTreeItem.ProjectItem(project, area.id))
                    }
                }
            }
            result
        }
        // Проект ушёл, пока соседи прошлого ещё поднимаются, — его уход ждёт их (LeaveQueue)
        val flattenedTree = com.example.ui.components.rememberRowsAfterLeave(
            scope = Unit,
            rows = liveTree,
            immediate = cascadeAreaId != null || editingProjectId != null || editingAreaId != null ||
                dragDropState.draggedItemKey != null,
            key = { it.key }
        )

        // ── Добавление перетаскиванием кнопки «+»: новый проект на месте пальца (см. FabDragController) ──
        val fabDrag = LocalFabDragController.current
        var listCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
        // Промежуток — перед элементом дерева с этим индексом (размер дерева — в конце)
        var fabGapIndex by remember { mutableStateOf<Int?>(null) }
        var lastFabGapIndex by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(fabGapIndex) {
            val previous = lastFabGapIndex
            lastFabGapIndex = fabGapIndex
            if (previous != null && fabGapIndex != null && previous != fabGapIndex && fabDrag?.isDragging == true) {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            }
        }
        val currentTree by rememberUpdatedState(flattenedTree)
        // Высота промежутка до его появления — по ней первый раз выбирается место
        val fabDefaultGapPx = with(androidx.compose.ui.platform.LocalDensity.current) { MaterialTheme.dimens.homeRowHeight.toPx() }
        val currentLocalProjects by rememberUpdatedState(localProjects)

        fun dropFab(): Boolean {
            val gapIndex = fabGapIndex ?: return false
            // Центр промежутка — туда приземлится кнопка; считаем, пока он ещё на месте
            fabDrag?.dropAnchor = listCoordinates?.let { coords ->
                lazyListState.layoutInfo.let { info ->
                    info.visibleItemsInfo.firstOrNull { it.key == FabGapItem.KEY }?.let { gap ->
                        val origin = coords.positionInRoot()
                        Offset(
                            origin.x + coords.size.width / 2f,
                            origin.y + (gap.offset - info.viewportStartOffset) + gap.size / 2f
                        )
                    }
                }
            }
            fabGapIndex = null
            val tree = currentTree
            val above = tree.subList(0, gapIndex.coerceIn(0, tree.size))
            val areaId = (above.lastOrNull { it is HomeTreeItem.AreaHeaderItem } as? HomeTreeItem.AreaHeaderItem)?.area?.id
            // Встаёт перед первым проектом ниже промежутка, иначе — после последнего выше
            val nextProject = tree.drop(gapIndex).firstOrNull { it is HomeTreeItem.ProjectItem } as? HomeTreeItem.ProjectItem
            val prevProject = above.lastOrNull { it is HomeTreeItem.ProjectItem } as? HomeTreeItem.ProjectItem
            val projectsNow = currentLocalProjects
            val insertAt = when {
                nextProject != null && (nextProject.areaId == areaId) ->
                    projectsNow.indexOfFirst { it.id == nextProject.project.id }
                prevProject != null -> projectsNow.indexOfFirst { it.id == prevProject.project.id } + 1
                else -> projectsNow.size
            }.let { if (it < 0) projectsNow.size else it }
            val newProjectId = java.util.UUID.randomUUID().toString()
            onCreateProjectAt(newProjectId, areaId, insertAt, projectsNow)
            if (areaId != null && expandedStates[areaId] == false) {
                expandedStates[areaId] = true
                onAreaExpandedChange(areaId, true)
            }
            onEditingProjectIdChange(newProjectId)
            return true
        }

        if (fabDrag != null) {
            DisposableEffect(fabDrag) {
                val target = FabDropTarget { dropFab() }
                fabDrag.dropTarget = target
                onDispose { if (fabDrag.dropTarget === target) fabDrag.dropTarget = null }
            }
        }

        LaunchedEffect(fabDrag?.isDragging) {
            val controller = fabDrag ?: return@LaunchedEffect
            if (!controller.isDragging) {
                fabGapIndex = null
                return@LaunchedEffect
            }
            var autoScrollArmed = false
            while (controller.isDragging) {
                withFrameNanos { }
                val coords = listCoordinates ?: continue
                val pointer = controller.pointer
                // Над кнопкой отмены или вне списка промежуток остаётся на месте
                if (pointer == Offset.Unspecified || !coords.isAttached) continue
                if (controller.isOverAction && fabGapIndex != null) continue
                // Место считается по центру кнопки, а не по пальцу: кнопка держится за точку захвата
                val y = pointer.y - controller.grabOffset.y - coords.positionInRoot().y
                val height = coords.size.height.toFloat()
                val layoutInfo = lazyListState.layoutInfo
                val tree = currentTree
                val indexByKey = HashMap<Any, Int>(tree.size)
                tree.forEachIndexed { index, item -> indexByKey[item.key] = index }
                val gapInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == FabGapItem.KEY }
                val gapSize = gapInfo?.size ?: 0
                val rows = layoutInfo.visibleItemsInfo.mapNotNull { info ->
                    val index = indexByKey[info.key] ?: return@mapNotNull null
                    if (tree[index] is HomeTreeItem.FabGap) return@mapNotNull null
                    var top = (info.offset - layoutInfo.viewportStartOffset).toFloat()
                    if (gapInfo != null && info.offset > gapInfo.offset) top -= gapSize
                    FabRow(index, top, info.size.toFloat())
                }
                // Промежуток только среди проектов и областей — не выше разделителя под умными списками
                fabGapIndex = FabInsertion.slotAt(y, rows, asHeading = false, gapHeight = if (gapSize > 0) gapSize.toFloat() else fabDefaultGapPx)?.index
                    ?: if (tree.isEmpty() && y > 0f) 0 else fabGapIndex
                val zone = height * 0.12f
                // Нижний край — над полосой кнопок «Входящие» и отмены: пока палец ведут к ним по низу экрана,
                // список стоит на месте
                val originY = coords.positionInRoot().y
                val bottom = controller.actionsBandTop?.let { (it - originY).coerceIn(zone * 2f, height) } ?: height
                val bottomZone = with(density) { FAB_SCROLL_BOTTOM_ZONE.toPx() }
                val fingerY = pointer.y - originY
                // Прокрутка вниз — когда палец на уровне нижней половины кружков (ниже середины кружка «Входящих»)
                val scrollLine = controller.scrollDownLine?.let { it - originY } ?: (bottom - bottomZone)
                // Ниже линии прокрутки скорость нарастает на этом отрезке; над кружком «Входящих» прокрутка останавливается
                // Кнопка стартует у нижнего края — прокрутка включается, только когда палец хотя бы раз
                // вышел из зон у краёв, иначе список уезжал бы сразу после долгого нажатия
                if (y > zone && fingerY < scrollLine) autoScrollArmed = true
                val delta = if (!autoScrollArmed) 0f else when {
                    y < zone -> -28f * ((zone - y) / zone).coerceIn(0f, 1f)
                    controller.actionAt(pointer) == com.example.ui.components.fabdrag.FabAction.INBOX -> 0f
                    fingerY > scrollLine -> 28f * ((fingerY - scrollLine) / bottomZone).coerceIn(0f, 1f)
                    else -> 0f
                }
                if (delta != 0f) lazyListState.scrollBy(delta)
            }
            fabGapIndex = null
        }

        val displayedTree = remember(flattenedTree, fabGapIndex) {
            val gap = fabGapIndex ?: return@remember flattenedTree
            flattenedTree.toMutableList().apply { add(gap.coerceIn(0, size), HomeTreeItem.FabGap) }
        }

        // Новый проект или область из меню «+»: строка с полем названия может оказаться ниже видимой части списка
        // (или под клавиатурой) — список прокручивается к ней. Строка в середине экрана — список стоит на месте
        val editingKey = editingProjectId?.let { HomeListKeys.project(it) } ?: editingAreaId?.let { HomeListKeys.area(it) }
        val currentDisplayedTree by rememberUpdatedState(displayedTree)
        val imeInsets = androidx.compose.foundation.layout.WindowInsets.ime
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        val imeTargetInsets = androidx.compose.foundation.layout.WindowInsets.imeAnimationTarget
        val rowHeightPx = with(density) { MaterialTheme.dimens.homeRowHeight.roundToPx() }
        val statusBarInsets = androidx.compose.foundation.layout.WindowInsets.statusBars
        // Высота клавиатуры с прошлого раза — куда ставить строку, которой ещё нет на экране (см. ниже)
        var lastImeBottomPx by remember { mutableIntStateOf(0) }
        LaunchedEffect(imeTargetInsets) {
            snapshotFlow { imeTargetInsets.getBottom(density) }.collect { if (it > 0) lastImeBottomPx = it }
        }
        LaunchedEffect(editingKey) {
            val key = editingKey ?: return@LaunchedEffect
            // Строка появляется, когда новая запись пришла из базы
            val treeIndex = snapshotFlow { currentDisplayedTree.indexOfFirst { it.key == key } }.first { it >= 0 }
            val coords = listCoordinates?.takeIf { it.isAttached } ?: return@LaunchedEffect
            // Всё — в координатах списка (offset строки). Клавиатура и строка состояния — края экрана: переводим их
            // в координаты списка через его место на экране (низ списка с низом экрана не совпадает)
            val listTop = coords.positionInRoot().y - lazyListState.layoutInfo.viewportStartOffset
            val rootHeight = coords.findRootCoordinates().size.height
            val visibleStart = statusBarInsets.getTop(density) - listTop
            fun visibleEnd(imeBottom: Int) = rootHeight - imeBottom - listTop
            val margin = rowHeightPx * HOME_EDIT_MARGIN_ROWS

            // Как в Things: список сдвигается ровно настолько, чтобы строку было видно, и с запасом в пару строк
            // до края — сверху до верха экрана, снизу до клавиатуры. Шла сверху — встаёт у верха, снизу — над
            // клавиатурой; вплотную к краю не прижимается. Строка в середине экрана, вне этих запасов, — на месте;
            // видимая, но прижатая к краю (у самого верха или над клавиатурой) — отодвигается от него
            suspend fun bringIntoView(imeBottom: Int) {
                val top = visibleStart + rowHeightPx * HOME_EDIT_TOP_MARGIN_ROWS
                val bottom = visibleEnd(imeBottom) - margin
                val index = HOME_TREE_FIRST_INDEX + treeIndex
                // Где строка сейчас (offset её верха). Пока её нет на экране — оценка по средней высоте видимых
                // строк; как только появилась — точно, и движение на ходу доворачивает к настоящей цели
                fun rowTop(): Pair<Float, Int>? {
                    val visible = lazyListState.layoutInfo.visibleItemsInfo
                    visible.firstOrNull { it.key == key }?.let { return it.offset.toFloat() to it.size }
                    val first = visible.firstOrNull() ?: return null
                    val last = visible.last()
                    val average = visible.sumOf { it.size }.toFloat() / visible.size
                    return if (index < first.index) first.offset - (first.index - index) * average to rowHeightPx
                    else last.offset + last.size + (index - last.index - 1) * average to rowHeightPx
                }
                val (startTop, startSize) = rowTop() ?: return
                val toTop = when {
                    startTop < top -> true
                    startTop + startSize > bottom -> false
                    else -> return
                }
                fun remaining(): Float {
                    val (rowOffset, size) = rowTop() ?: return 0f
                    return if (toTop) rowOffset - top else rowOffset + size - bottom
                }
                // Одно плавное движение (раньше — прокрутка к строке, а потом доводка обратно: список дёргался
                // туда-обратно). Каждый кадр проходит ту долю оставшегося пути, что задаёт кривая замедления
                lazyListState.scroll {
                    val startNanos = withFrameNanos { it }
                    var previous = 0f
                    while (true) {
                        val now = withFrameNanos { it }
                        val t = ((now - startNanos) / HOME_EDIT_NANOS_PER_MS / ThingsMotion.STANDARD).coerceIn(0f, 1f)
                        val eased = FastOutSlowInEasing.transform(t)
                        val share = if (previous >= 1f) 1f else (eased - previous) / (1f - previous)
                        previous = eased
                        val left = remaining()
                        val consumed = scrollBy(left * share)
                        if (t >= 1f || kotlin.math.abs(consumed) < kotlin.math.abs(left * share) - 1f) break
                    }
                }
            }

            // Список едет сразу, вместе с выезжающей клавиатурой, а не после неё: её высота — с прошлого раза
            // (впервые — доля экрана)
            val guess = lastImeBottomPx.takeIf { it > 0 } ?: (rootHeight * HOME_EDIT_IME_GUESS_FRACTION).toInt()
            bringIntoView(guess)

            // Когда клавиатура встала — доводка по её настоящей высоте. Ждём начала выезда (конечная высота —
            // imeAnimationTarget), потом — пока доедет; не открылась за HOME_EDIT_IME_WAIT_MS — решаем без неё.
            // Окно системой не сдвигается (adjustResize в манифесте): иначе при закрытом поле оно уезжало целиком,
            // вместе с верхом экрана, и спорило с прокруткой
            val imeBottom = kotlinx.coroutines.withTimeoutOrNull(HOME_EDIT_IME_WAIT_MS) {
                snapshotFlow { imeTargetInsets.getBottom(density) }.first { it > 0 }
            } ?: 0
            if (imeBottom > 0) {
                kotlinx.coroutines.withTimeoutOrNull(HOME_EDIT_IME_WAIT_MS) {
                    snapshotFlow { imeInsets.getBottom(density) }.first { it >= imeBottom }
                }
            }
            bringIntoView(imeBottom)
        }

        // Свернули область в прокрученном до конца списке — он доезжает назад плавно, а не подскакивает (ListShrinkFiller)
        val shrinkFiller = com.example.ui.components.rememberListShrinkFiller(
            lazyListState,
            displayedTree.map { it.key },
            if (cascadeAreaId != null) 0 else ThingsListMotion.LEAVE_DELAY_MS
        )
        // Ушли строки (проект выполнен, удалён) — соседи поднимаются, пока те гаснут; свёрнутая и раскрытая область — в темпе очереди
        val homeChange = com.example.ui.theme.rememberListChange(displayedTree.map { it.key })
            .let {
                if (cascadeAreaId != null) com.example.ui.theme.ListChange.AREA_TOGGLED else it
            }
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
                .graphicsLayer { translationY = pullOffset.value }
                // [ИЗМЕНЕНИЕ]: Уменьшено расстояние от левой и правой стороны экрана до списков с 20.dp до 14.dp
                .padding(horizontal = MaterialTheme.dimens.homeListGutter)
                .onGloballyPositioned { listCoordinates = it },
            verticalArrangement = Arrangement.Top
        ) {
        // Search Filter placeholder spacer to reserve space for the top search capsule
        item {
            Spacer(modifier = Modifier.fillMaxWidth().height(MaterialTheme.dimens.homeSearchBlockHeight))
        }

        // Smart Lists Grid
        // TODO: Сделать названия адаптивными под системный язык (локализация)
        item {
            // «Входящие» отделены от остальных умных списков промежутком homeInboxGap
            Column {
                SmartListRow(
                    title = stringResource(R.string.category_inbox),
                    // Используем кастомную иконку AppIcons.Inbox
                    icon = AppIcons.Inbox,
                    // Задаём Unspecified цвет, чтобы отображался оригинальный красивый градиент/цвет иконки
                    iconColor = Color.Unspecified,
                    iconSize = MaterialTheme.dimens.homeInboxIconSize,
                    count = inboxCount,
                    textPrimaryColor = textPrimaryColor,
                    textSecondaryColor = textSecondaryColor,
                    isGrayCountAndNoBg = true, // [ИЗМЕНЕНИЕ]: Количество задач серого цвета и без фона
                    onClick = { onSmartListClick(ActiveScreen.INBOX) }
                )
                Spacer(modifier = Modifier.height(MaterialTheme.dimens.homeInboxGap))
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.dimens.homeSmartListSpacing)) {
                SmartListRow(
                    title = stringResource(R.string.category_today),
                    // Используем кастомную иконку AppIcons.Today
                    icon = AppIcons.Today,
                    iconColor = Color.Unspecified,
                    count = todayCount,
                    textPrimaryColor = textPrimaryColor,
                    textSecondaryColor = textSecondaryColor,
                    isGrayCountAndNoBg = true, // [ИЗМЕНЕНИЕ]: Количество задач серого цвета и без фона
                    onClick = { onSmartListClick(ActiveScreen.TODAY) }
                )
                SmartListRow(
                    title = stringResource(R.string.category_upcoming),
                    // Используем кастомную иконку AppIcons.Upcoming
                    icon = AppIcons.Upcoming,
                    iconColor = Color.Unspecified,
                    count = 0,
                    textPrimaryColor = textPrimaryColor,
                    textSecondaryColor = textSecondaryColor,
                    onClick = { onSmartListClick(ActiveScreen.UPCOMING) }
                )
                SmartListRow(
                    title = stringResource(R.string.category_anytime),
                    // Используем кастомную иконку AppIcons.Anytime
                    icon = AppIcons.Anytime,
                    iconColor = Color.Unspecified,
                    count = 0,
                    textPrimaryColor = textPrimaryColor,
                    textSecondaryColor = textSecondaryColor,
                    onClick = { onSmartListClick(ActiveScreen.ANYTIME) }
                )
                SmartListRow(
                    title = stringResource(R.string.category_someday),
                    // Используем кастомную иконку AppIcons.Someday
                    icon = AppIcons.Someday,
                    iconColor = Color.Unspecified,
                    count = 0,
                    textPrimaryColor = textPrimaryColor,
                    textSecondaryColor = textSecondaryColor,
                    onClick = { onSmartListClick(ActiveScreen.SOMEDAY) }
                )
                SmartListRow(
                    title = stringResource(R.string.category_logbook),
                    // Используем кастомную иконку AppIcons.Logbook
                    icon = AppIcons.Logbook,
                    iconColor = Color.Unspecified,
                    count = 0,
                    textPrimaryColor = textPrimaryColor,
                    textSecondaryColor = textSecondaryColor,
                    onClick = { onSmartListClick(ActiveScreen.LOGBOOK) }
                )
            }
            }
            Spacer(modifier = Modifier.height(ThingsSpacing.L))
        }

        // [ИЗМЕНЕНИЕ]: Горизонтальный разделитель между списком умных категорий и началом списка проектов/областей
        item(key = HomeListKeys.ROOT_DIVIDER) {
            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(horizontal = MaterialTheme.dimens.homeRowInset)
            )
            Spacer(modifier = Modifier.height(ThingsSpacing.M))
        }


        items(
            items = displayedTree,
            key = { it.key },
            contentType = { it.contentType }
        ) { treeItem ->
            when (treeItem) {
                is HomeTreeItem.FabGap -> {
                    Box(
                        modifier = Modifier
                            .then(listItemMotion(if (dragDropState.draggedItemKey != null) ThingsListMotion.dragPlacement else ThingsListMotion.shift(homeChange)))
                            .fillMaxWidth()
                            .height(MaterialTheme.dimens.homeRowHeight)
                            .padding(vertical = ThingsSpacing.XS)
                            .background(ThingsTheme.colors.homeDropPlaceholder, ThingsTheme.shapes.chipShape)
                    )
                }
                is HomeTreeItem.LaterProjects -> {
                    // «N пізніших проєктів» — значок «Усі проєкти» (стопка проектов) серым; нажатие — «Пізніші проєкти»
                    Row(
                        modifier = Modifier
                            .then(listItemMotion(if (dragDropState.draggedItemKey != null) ThingsListMotion.dragPlacement else ThingsListMotion.shift(homeChange, HOME_ROW_PLACEMENT)))
                            .fillMaxWidth()
                            .height(MaterialTheme.dimens.homeRowHeight)
                            .clip(ThingsTheme.shapes.chipShape)
                            .clickable { onLaterProjectsClick() }
                            .padding(horizontal = MaterialTheme.dimens.homeRowInset),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Значок стопки проектов — во всё место значка, текст на месте
                        Box(
                            modifier = Modifier.size(MaterialTheme.dimens.homeRowIconSize),
                            contentAlignment = Alignment.Center
                        ) {
                            com.example.ui.components.ProjectStackIcon(
                                logged = false,
                                color = textSecondaryColor,
                                modifier = Modifier.width(MaterialTheme.dimens.homeRowIconSize)
                            )
                        }
                        Spacer(modifier = Modifier.width(MaterialTheme.dimens.homeRowIconTextGap))
                        Text(
                            text = pluralStringResource(R.plurals.home_later_projects, treeItem.count, treeItem.count),
                            style = ThingsTheme.type.listItem.copy(color = textSecondaryColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                is HomeTreeItem.ProjectItem -> {
                    // Проект сворачиваемой (раскрываемой) области — гаснет (проявляется) в свою очередь
                    val cascade = cascadeAreaId?.takeIf { it == treeItem.areaId }?.let { areaId ->
                        val siblings = localProjects.filter { it.areaId == areaId }
                        val step = siblings.indexOfFirst { it.id == treeItem.project.id }
                        if (step < 0) null
                        else ThingsListMotion.cascadeFade(step, siblings.size) to
                            ThingsListMotion.cascadeFade(siblings.size - 1 - step, siblings.size)
                    }
                    ProjectItemRow(
                        project = treeItem.project,
                        fadeIn = cascade?.first ?: ThingsListMotion.fadeIn,
                        placement = ThingsListMotion.shift(homeChange, HOME_ROW_PLACEMENT),
                        fadeOut = cascade?.second ?: ThingsListMotion.fadeOut,
                        allTasks = allTasks,
                        isEditing = treeItem.project.id == editingProjectId,
                        dragDropState = dragDropState,
                        originalProjects = projects,
                        localProjectsList = localProjects,
                        areas = localAreas,
                        expandedStates = expandedStates,
                        cardSurfaceColor = cardSurfaceColor,
                        textPrimaryColor = textPrimaryColor,
                        textSecondaryColor = textSecondaryColor,
                        onProjectClick = onProjectClick,
                        onDeleteProject = onDeleteProject,
                        onRenameProject = onRenameProject,
                        onEditingProjectIdChange = onEditingProjectIdChange,
                        onLocalProjectsListChange = { localProjects = it },
                        onProjectsReordered = onProjectsReordered,
                        onExpandArea = { areaId ->
                            if (expandedStates[areaId] == false) onAreaExpandedChange(areaId, true)
                            expandedStates[areaId] = true
                        },
                        isSelectionMode = isProjectSelectionMode,
                        isSelected = treeItem.project.id in selectedProjectIds,
                        onSwipeRight = onProjectSwipeRight,
                        onSwipeLeft = onProjectSwipeLeft,
                        onToggleSelect = onToggleProjectSelection
                    )
                }
                is HomeTreeItem.AreaHeaderItem -> {
                    val area = treeItem.area
                    val isExpanded = treeItem.isExpanded
                    val hasProjects = treeItem.hasProjects
                    val isAreaEditing = area.id == editingAreaId
                    val rotationAngle by animateFloatAsState(
                        targetValue = if (isExpanded) 90f else 0f,
                        animationSpec = tween(durationMillis = ThingsMotion.BASE, easing = FastOutSlowInEasing),
                        label = "rotationAngle_${area.id}"
                    )

                    val isAreaDragging = dragDropState.draggedItemKey == HomeListKeys.area(area.id)
                    val areaDragScale by animateFloatAsState(
                        targetValue = if (isAreaDragging) 1.04f else 1f,
                        animationSpec = spring(),
                        label = "areaDragScale_${area.id}"
                    )
                    val areaDragElev by animateDpAsState(
                        targetValue = if (isAreaDragging) ThingsElevation.CARD else ThingsElevation.NONE,
                        animationSpec = tween(
                            durationMillis = ThingsMotion.MEDIUM,
                            easing = FastOutSlowInEasing
                        ),
                        label = "areaDragElev_${area.id}"
                    )
                    val areaZIndex = if (isAreaDragging || areaDragElev > ThingsElevation.NONE) 100f else 0f

                    Column(
                        modifier = (if (!isAreaDragging && areaDragElev == ThingsElevation.NONE) {
                            listItemMotion(if (dragDropState.draggedItemKey != null) ThingsListMotion.dragPlacement else ThingsListMotion.shift(homeChange, HOME_ROW_PLACEMENT))
                        } else {
                            Modifier
                        })
                            .fillMaxWidth()
                            .zIndex(areaZIndex)
                    ) {
                        if (treeItem.showTopDivider) {
                            Spacer(modifier = Modifier.height(MaterialTheme.dimens.homeAreaDividerGap))
                            HorizontalDivider(
                                color = dividerColor,
                                modifier = Modifier.padding(horizontal = MaterialTheme.dimens.homeRowInset)
                            )
                            Spacer(modifier = Modifier.height(MaterialTheme.dimens.homeAreaDividerGap))
                        }

                        // Title block for Area
                        val areaChipShape = ThingsTheme.shapes.chipShape
                        // Подсветка поля названия проявляется и гаснет, как у проекта
                        val areaEditAccent = ThingsTheme.colors.accent
                        val areaEditTint by animateColorAsState(
                            targetValue = areaEditAccent.copy(alpha = if (isAreaEditing) ThingsAlpha.SUBTLE else 0f),
                            animationSpec = tween(ThingsMotion.MEDIUM, easing = FastOutSlowInEasing),
                            label = "areaEditTint"
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Подложка на физическом месте области при перетаскивании (placeholder slot)
                            if (isAreaDragging) {
                                val placeholderBgColor = ThingsTheme.colors.dropPlaceholder
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .alpha(0.5f)
                                        .background(placeholderBgColor, areaChipShape)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .graphicsLayer {
                                        translationX = if (isAreaDragging) dragDropState.dragAccumulatedX else 0f
                                        translationY = if (isAreaDragging) dragDropState.dragAccumulatedY else 0f
                                        scaleX = areaDragScale
                                        scaleY = areaDragScale
                                        shadowElevation = areaDragElev.toPx()
                                        shape = areaChipShape
                                        this.clip = false
                                    }
                                    .fillMaxWidth()
                                    .height(MaterialTheme.dimens.homeRowHeight)
                                    .clip(areaChipShape)
                                    .background(
                                        if (isAreaDragging || areaDragElev > ThingsElevation.NONE) cardSurfaceColor else areaEditTint
                                    )
                                    .areaDragAndDrop(
                                        state = dragDropState,
                                        area = area,
                                        hasProjects = hasProjects,
                                        originalAreas = areas,
                                        localAreasList = localAreas,
                                        expandedStates = expandedStates,
                                        onLocalAreasListChange = { localAreas = it },
                                        onAreasReordered = onAreasReordered
                                    )
                                    .clickable(enabled = !isAreaEditing && !isAreaDragging) { onAreaClick(area) }
                                    .padding(horizontal = MaterialTheme.dimens.homeRowInset),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                            AreaIconAnimated(
                                isClosed = hasProjects && !isExpanded,
                                onToggle = {},
                                modifier = Modifier.size(width = MaterialTheme.dimens.homeRowIconSize, height = MaterialTheme.dimens.homeAreaIconHeight)
                            )
                            Spacer(modifier = Modifier.width(MaterialTheme.dimens.homeRowIconTextGap))

                            // Введённое название — пока база не вернёт его: поле уже ушло, а в записи ещё прежнее (у новой
                            // области — пустое), и название на миг пропадало
                            var areaPendingTitle by remember(area.id) { mutableStateOf<String?>(null) }
                            LaunchedEffect(area.title) { if (area.title == areaPendingTitle) areaPendingTitle = null }
                            if (isAreaEditing) {
                                var textState by remember { mutableStateOf(area.title) }
                                var hasFocused by remember { mutableStateOf(false) }
                                var isFinishing by remember { mutableStateOf(false) }
                                val focusRequester = remember { FocusRequester() }

                                BasicTextField(
                                    value = textState,
                                    onValueChange = { textState = it },
                                    textStyle = ThingsTheme.type.listTitle.copy(
                                        color = textPrimaryColor
                                    ),
                                    cursorBrush = SolidColor(if (isFinishing) Color.Unspecified else ThingsTheme.colors.accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .homeEditKeepsListPlace()
                                        .focusRequester(focusRequester)
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                hasFocused = true
                                            } else if (hasFocused) {
                                                hasFocused = false
                                                val trimmed = textState.trim()
                                                if (trimmed.isEmpty() && area.title.isEmpty()) {
                                                    onDeleteArea(area)
                                                } else if (trimmed.isNotEmpty() && trimmed != area.title) {
                                                    areaPendingTitle = trimmed
                                                    onUpdateArea(area.copy(title = trimmed))
                                                }
                                                onEditingAreaIdChange(null)
                                            }
                                        },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        imeAction = ImeAction.Done,
                                        capitalization = KeyboardCapitalization.Sentences
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (hasFocused) {
                                                hasFocused = false
                                                isFinishing = true
                                                // Поле пропадает сразу, без анимации, — убираем его только после полного
                                                // скрытия клавиатуры, иначе Compose переподключит ещё видимую клавиатуру
                                                // (см. hideSoftKeyboardThen)
                                                view.hideSoftKeyboardThen {
                                                    val trimmed = textState.trim()
                                                    if (trimmed.isEmpty()) {
                                                        onDeleteArea(area)
                                                    } else {
                                                        if (trimmed != area.title) areaPendingTitle = trimmed
                                                        onUpdateArea(area.copy(title = trimmed))
                                                    }
                                                    onEditingAreaIdChange(null)
                                                }
                                            }
                                        }
                                    ),
                                    decorationBox = { innerTextField ->
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            if (textState.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.ui_new_area),
                                                    style = ThingsTheme.type.listTitle.copy(
                                                        color = textSecondaryColor.copy(alpha = ThingsAlpha.HINT)
                                                    )
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )

                                LaunchedEffect(Unit) {
                                    focusRequester.requestFocus()
                                }
                            } else {
                                Text(
                                    text = areaPendingTitle ?: area.title,
                                    style = ThingsTheme.type.listTitle.copy(
                                        color = textPrimaryColor
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (hasProjects) {
                                IconButton(
                                    onClick = {
                                        cascadeAreaId = area.id
                                        if (isExpanded) {
                                            pendingCollapseAreaId = area.id
                                        } else {
                                            expandedStates[area.id] = true
                                            onAreaExpandedChange(area.id, true)
                                        }
                                    },
                                    modifier = Modifier.size(MaterialTheme.dimens.homeAreaToggleSize)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.cd_toggle_area),
                                        tint = textSecondaryColor,
                                        modifier = Modifier
                                            .size(ThingsIconSize.L)
                                            .graphicsLayer(rotationZ = rotationAngle)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(MaterialTheme.dimens.homeAreaToggleSize))
                            }
                        }
                    }
                }
            }
            }
        }

        // Строка «Налаштування»: сразу под списком, а если список короче экрана — у нижнего края,
        // напротив кнопки «+». Высоту промежутка над ней задаёт homeSettingsFillerPx
        listShrinkFillerItem(shrinkFiller)
        item(key = HOME_SETTINGS_FILLER_KEY) {
            Spacer(modifier = Modifier.height(with(density) { homeSettingsFillerPx.toDp() }))
        }
        item(key = HOME_SETTINGS_ROW_KEY) {
            Column {
                HomeSettingsRow(
                    textSecondaryColor = textSecondaryColor,
                    onClick = onSettingsClick
                )
                // Под открытой клавиатурой список продлевается на её высоту: строку у самого конца списка (новая
                // область, проект) можно поднять над клавиатурой. Закрылась — список оседает к концу сам, как в Things
                Spacer(modifier = Modifier.windowInsetsBottomHeight(androidx.compose.foundation.layout.WindowInsets.ime))
            }
        }
    }

    // Поле поиска ("Quick Find"), вынесенное на уровень корневого Box для исключения
    // обрезания (clipping) контейнером LazyColumn при оттяжке списка вниз
    if (!isSearchOverlayActive || searchCapsuleAlpha > 0f) {
        val inputNormalBackground = ThingsTheme.colors.searchField

        // Прогресс оттяжки до порога активации (100dp)
        val pullProgress = if (thresholdPx > 0f) (pullOffset.value / thresholdPx).coerceIn(0f, 1f) else 0f
        val overPullProgress = if (maxOffsetPx > thresholdPx && pullOffset.value > thresholdPx) {
            ((pullOffset.value - thresholdPx) / (maxOffsetPx - thresholdPx)).coerceIn(0f, 1f)
        } else {
            0f
        }
        // Микро-анимация лупы: увеличение от 1.0f до 1.18f и упругий доворот ручки на -12°..-15°
        val iconScale = 1.0f + 0.18f * pullProgress + 0.04f * overPullProgress
        val iconRotation = -12f * pullProgress - 3f * overPullProgress

        // Движение поля поиска с сопротивлением (до ~32dp при максимальной оттяжке)
        val searchResistanceOffset = if (pullOffset.value <= 0f) 0f else {
            (pullOffset.value * 0.32f).coerceAtMost(with(density) { PULL_SEARCH_RESISTANCE_MAX.toPx() })
        }

        // Дискретное переключение темы цвета (_selected) строго на пороге с коротким кроссфейдом 100 мс
        val inputBackground by animateColorAsState(
            targetValue = if (isPastThreshold) ThingsTheme.colors.accent else inputNormalBackground,
            animationSpec = tween(durationMillis = ThingsMotion.FAST, easing = LinearEasing),
            label = "homeSearchInputBg"
        )
        val iconTint by animateColorAsState(
            targetValue = if (isPastThreshold) ThingsTheme.colors.onAccent else textSecondaryColor,
            animationSpec = tween(durationMillis = ThingsMotion.FAST, easing = LinearEasing),
            label = "homeSearchIconTint"
        )
        val textTint by animateColorAsState(
            targetValue = if (isPastThreshold) ThingsTheme.colors.onAccent.copy(alpha = PULL_ACTIVE_TEXT_ALPHA) else textSecondaryColor.copy(alpha = ThingsAlpha.HINT),
            animationSpec = tween(durationMillis = ThingsMotion.FAST, easing = LinearEasing),
            label = "homeSearchTextTint"
        )
        // Цвета темы quickFind.sourceListSearchBar.arrow из ThingsTheme
        val arrowNormalColor = ThingsTheme.colors.pullArrow
        val arrowSelectedColor = ThingsTheme.colors.pullArrowSelected
        val arrowColor by animateColorAsState(
            targetValue = if (isPastThreshold) arrowSelectedColor else arrowNormalColor,
            animationSpec = tween(durationMillis = ThingsMotion.FAST, easing = LinearEasing),
            label = "homeSearchArrowColor"
        )

        val searchHeightPx = with(density) { homeSearchBlockHeightDp.toPx() }
        // Через derivedStateOf: блок перерисовывается, только пока поле поиска уезжает, а не на каждый пиксель прокрутки
        val scrollOffset by remember(lazyListState, searchHeightPx) {
            derivedStateOf {
                if (lazyListState.firstVisibleItemIndex > 0) {
                    searchHeightPx
                } else {
                    lazyListState.firstVisibleItemScrollOffset.toFloat().coerceAtMost(searchHeightPx)
                }
            }
        }

        val searchRowInset = MaterialTheme.dimens.homeRowInset
        Box(
            modifier = Modifier
                .padding(horizontal = MaterialTheme.dimens.homeListGutter)
                // До слоя: положение поля без сдвига; сама капсула — за вычетом внутренних отступов 6/4 dp
                .onGloballyPositioned { coords ->
                    val outer = Rect(coords.positionInRoot(), coords.size.toSize())
                    val insetX = with(density) { searchRowInset.toPx() }
                    val insetY = with(density) { ThingsSpacing.XS.toPx() }
                    searchFieldRestBounds = Rect(
                        outer.left + insetX, outer.top + insetY, outer.right - insetX, outer.bottom - insetY
                    )
                }
                .graphicsLayer {
                    translationY = searchResistanceOffset - scrollOffset
                    alpha = if (isSearchOverlayActive) searchCapsuleAlpha else 1f
                }
                .fillMaxWidth()
                .padding(horizontal = MaterialTheme.dimens.homeRowInset, vertical = ThingsSpacing.XS)
                .height(MaterialTheme.dimens.homeSearchFieldHeight)
                .clip(ThingsTheme.shapes.capsuleShape)
                .background(inputBackground)
                .draggable(
                    enabled = !isSearchOverlayActive,
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        if (pullOffset.value > 0f || (delta > 0f && lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0)) {
                            val newOffset = (pullOffset.value + delta * 0.5f).coerceIn(0f, maxOffsetPx)
                            coroutineScope.launch { pullOffset.snapTo(newOffset) }
                        } else {
                            coroutineScope.launch { lazyListState.scrollBy(-delta) }
                        }
                    },
                    onDragStopped = {
                        val currentOffset = pullOffset.value
                        if (currentOffset > 0f) {
                            val triggered = currentOffset >= thresholdPx
                            if (triggered) {
                                onSearchClick(searchFieldBoundsAt(searchResistanceOffset - scrollOffset), true)
                            }
                            coroutineScope.launch { pullOffset.animateTo(0f, spring()) }
                        }
                    }
                )
                .clickable(enabled = !isSearchOverlayActive) { onSearchClick(searchFieldBoundsAt(searchResistanceOffset - scrollOffset), false) }
                .padding(horizontal = MaterialTheme.dimens.homeListGutter)
                .testTag("home_search_input"),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = iconTint,
                    modifier = Modifier
                        .size(ThingsIconSize.M)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                            rotationZ = iconRotation
                        }
                )
                Spacer(modifier = Modifier.width(ThingsSpacing.S))
                Text(
                    text = stringResource(R.string.ui_quick_find),
                    color = textTint,
                    style = ThingsTheme.type.bodyLarge
                )
            }
        }

        // [ИЗМЕНЕНИЕ]: Стрелка-шеврон вниз при оттягивании списка для вызова быстрого поиска (PullArrow)
        // Стрелка плавно выплывает из-под капсулы (зазор растет от 0 до 10 dp к порогу),
        // а прозрачность мягко нарастает от 0 до 1 по всему свайпу. При перетяжке за порог
        // добавляется дополнительный ход до +30 dp (суммарный максимальный зазор 40 dp).
        if (pullOffset.value > 0f && !isSearchOverlayActive) {
            val fontScale = density.fontScale
            val arrowAlpha = pullProgress
            val currentBaseGap = with(density) { (PULL_ARROW_BASE_GAP * fontScale).toPx() } * pullProgress
            val dynamicGap = currentBaseGap + with(density) { (PULL_ARROW_OVERPULL_GAP * fontScale).toPx() } * overPullProgress
            val capsuleBottomY = searchResistanceOffset - scrollOffset + with(density) { PULL_ARROW_CAPSULE_BOTTOM.toPx() }
            // Округление смещения до целого пикселя
            val pixelArrowTranslationY = kotlin.math.round(capsuleBottomY + dynamicGap)

            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(bottom = ThingsSpacing.XXS)
                    .size(width = PULL_ARROW_WIDTH * fontScale, height = PULL_ARROW_HEIGHT * fontScale)
                    .graphicsLayer {
                        translationY = pixelArrowTranslationY
                        alpha = arrowAlpha
                    }
            ) {
                val strokeWidth = (PULL_ARROW_STROKE * fontScale).toPx()
                // Нативная геометрия 32×14 pt: точки (3, 3) -> (16, 11.75) -> (29, 3)
                val arrowPath = Path().apply {
                    moveTo((PULL_ARROW_EDGE_X * fontScale).toPx(), (PULL_ARROW_EDGE_Y * fontScale).toPx())
                    lineTo((PULL_ARROW_TIP_X * fontScale).toPx(), (PULL_ARROW_TIP_Y * fontScale).toPx())
                    lineTo(((PULL_ARROW_WIDTH - PULL_ARROW_EDGE_X) * fontScale).toPx(), (PULL_ARROW_EDGE_Y * fontScale).toPx())
                }

                drawPath(
                    path = arrowPath,
                    color = arrowColor,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}
}

/**
 * Отдельный компонент строки проекта с поддержкой жестов Drag-and-Drop,
 * анимации подъема карточки, отображения прогресса и встроенного редактирования.
 */
@Composable
private fun LazyItemScope.ProjectItemRow(
    project: Item,
    allTasks: List<ItemWithChecklist>,
    isEditing: Boolean,
    dragDropState: GenericDragDropState,
    originalProjects: List<Item>,
    localProjectsList: List<Item>,
    areas: List<Area>,
    expandedStates: Map<String, Boolean>,
    cardSurfaceColor: Color,
    textPrimaryColor: Color,
    textSecondaryColor: Color,
    onProjectClick: (Item) -> Unit,
    onDeleteProject: (Item) -> Unit,
    onRenameProject: (Item, String) -> Unit,
    onEditingProjectIdChange: (String?) -> Unit,
    onLocalProjectsListChange: (List<Item>) -> Unit,
    onProjectsReordered: (List<Item>) -> Unit,
    onExpandArea: (String) -> Unit,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onSwipeRight: (Item, Offset?) -> Unit,
    onSwipeLeft: (Item) -> Unit,
    onToggleSelect: (Item) -> Unit,
    placement: androidx.compose.animation.core.FiniteAnimationSpec<androidx.compose.ui.unit.IntOffset> = HOME_ROW_PLACEMENT,
    fadeIn: androidx.compose.animation.core.FiniteAnimationSpec<Float> = ThingsListMotion.fadeIn,
    fadeOut: androidx.compose.animation.core.FiniteAnimationSpec<Float> = ThingsListMotion.fadeOut
) {
    // Смещение центра строки от центра экрана: из него диалог «Когда» вырастает, как у задач
    var rowCenter by remember { mutableStateOf<Offset?>(null) }
    val projectTasks = remember(allTasks, project.id) {
        allTasks.filter { it.item.projectId == project.id }
    }
    val completedCount = projectTasks.count { it.item.isClosed }
    val totalCount = projectTasks.size

    val isDragging = dragDropState.draggedItemKey == HomeListKeys.project(project.id)
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.04f else 1f,
        animationSpec = spring(),
        label = "projDragScale_${project.id}"
    )
    val dragElev by animateDpAsState(
        targetValue = if (isDragging) ThingsElevation.CARD else ThingsElevation.NONE,
        animationSpec = tween(
            durationMillis = ThingsMotion.MEDIUM,
            easing = FastOutSlowInEasing
        ),
        label = "projDragElev_${project.id}"
    )
    val zIndexVal = if (isDragging || dragElev > ThingsElevation.NONE) 100f else 0f

    Box(
        modifier = Modifier
            .zIndex(zIndexVal)
            .then(
                if (!isDragging && dragElev == ThingsElevation.NONE) {
                    listItemMotion(
                        if (dragDropState.draggedItemKey != null) ThingsListMotion.dragPlacement else placement,
                        fadeIn = fadeIn,
                        fadeOut = fadeOut
                    )
                } else {
                    Modifier
                }
            )
            .height(MaterialTheme.dimens.homeRowHeight)
            .fillMaxWidth()
    ) {
        // Подложка на физическом месте проекта при перетаскивании (placeholder slot)
        val projectChipShape = ThingsTheme.shapes.chipShape
        if (isDragging) {
            val placeholderBgColor = ThingsTheme.colors.dropPlaceholder
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.5f)
                    .clip(projectChipShape)
                    .background(placeholderBgColor)
            )
        }

        // Перетаскивание — на внешнем контейнере свайпа, как у задач: внутри него долгое нажатие
        // перехватывал жест свайпа, и проект не поднимался
        SwipeableTaskContainer(
            modifier = Modifier
                .onGloballyPositioned { coordinates ->
                    val root = coordinates.findRootCoordinates()
                    rowCenter = coordinates.boundsInRoot().center - Offset(root.size.width / 2f, root.size.height / 2f)
                }
                // В режиме выбора проекты не перетаскиваются: нажатие только отмечает
                .then(
                    if (isSelectionMode) Modifier
                    else Modifier.projectDragAndDrop(
                        state = dragDropState,
                        project = project,
                        originalProjects = originalProjects,
                        localProjectsList = localProjectsList,
                        areas = areas,
                        expandedStates = expandedStates,
                        onLocalProjectsListChange = onLocalProjectsListChange,
                        onProjectsReordered = onProjectsReordered,
                        onExpandArea = onExpandArea
                    )
                ),
            onSwipeLeft = { onSwipeLeft(project) },
            onSwipeRight = { onSwipeRight(project, rowCenter) },
            enabled = !isEditing && dragDropState.draggedItemKey == null,
            // В режиме выбора свайп вправо — на синем фоне без календаря и закрывает режим выбора, как у задач
            // (что сделать, решает onSwipeRight: ProjectSelectionState.swipeRight)
            swipeRightPlain = isSelectionMode
        ) {
        // Подсветка поля названия проявляется и гаснет, а не включается разом (новый проект, «Готово»)
        val editAccent = ThingsTheme.colors.accent
        val editTint by animateColorAsState(
            targetValue = editAccent.copy(alpha = if (isEditing) ThingsAlpha.SUBTLE else 0f),
            animationSpec = tween(ThingsMotion.MEDIUM, easing = FastOutSlowInEasing),
            label = "projectEditTint"
        )
        Row(
            modifier = Modifier
                .graphicsLayer {
                    this.translationX = if (isDragging) dragDropState.dragAccumulatedX else 0f
                    this.translationY = if (isDragging) dragDropState.dragAccumulatedY else 0f
                    this.scaleX = dragScale
                    this.scaleY = dragScale
                    this.shadowElevation = dragElev.toPx()
                    this.shape = projectChipShape
                    this.clip = false
                }
                .fillMaxWidth()
                .height(MaterialTheme.dimens.homeRowHeight)
                .clip(projectChipShape)
                .background(
                    if (isDragging || dragElev > ThingsElevation.NONE) cardSurfaceColor else editTint
                )
                // Выделение — поверх строки, на всех её элементах
                .selectionTint(
                    if (isSelected && !isDragging && dragElev <= ThingsElevation.NONE) ThingsTheme.colors.accentSelection
                    else Color.Transparent
                )
                .clickable(enabled = !isEditing && !isDragging) {
                    if (isSelectionMode) onToggleSelect(project) else onProjectClick(project)
                }
                .padding(horizontal = MaterialTheme.dimens.homeRowInset),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(MaterialTheme.dimens.homeRowIconSize),
                contentAlignment = Alignment.Center
            ) {
                ProjectProgressArc(
                    completed = completedCount,
                    total = totalCount,
                    dashed = project.start == com.example.data.model.Item.START_SOMEDAY,
                    modifier = Modifier.size(MaterialTheme.dimens.homeRowIconSize)
                )
            }
            Spacer(modifier = Modifier.width(MaterialTheme.dimens.homeRowIconTextGap))
            // Введённое название — пока база не вернёт его (см. areaPendingTitle выше)
            var pendingTitle by remember(project.id) { mutableStateOf<String?>(null) }
            LaunchedEffect(project.title) { if (project.title == pendingTitle) pendingTitle = null }
            if (isEditing) {
                var textState by remember { mutableStateOf(project.title) }
                var hasFocused by remember { mutableStateOf(false) }
                var isFinishing by remember { mutableStateOf(false) }
                val focusRequester = remember { FocusRequester() }
                val view = LocalView.current

                BasicTextField(
                    value = textState,
                    onValueChange = { textState = it },
                    textStyle = ThingsTheme.type.listItem.copy(color = textPrimaryColor),
                    cursorBrush = SolidColor(if (isFinishing) Color.Unspecified else ThingsTheme.colors.accent),
                    modifier = Modifier
                        .weight(1f)
                        .homeEditKeepsListPlace()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                hasFocused = true
                            } else if (hasFocused) {
                                hasFocused = false
                                val trimmed = textState.trim()
                                if (trimmed.isEmpty() && project.title.isEmpty()) {
                                    onDeleteProject(project)
                                } else if (trimmed.isNotEmpty() && trimmed != project.title) {
                                    pendingTitle = trimmed
                                    onRenameProject(project, trimmed)
                                }
                                onEditingProjectIdChange(null)
                            }
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (hasFocused) {
                                hasFocused = false
                                isFinishing = true
                                // Поле пропадает сразу, без анимации, — убираем его только после полного
                                // скрытия клавиатуры, иначе Compose переподключит ещё видимую клавиатуру
                                // (см. hideSoftKeyboardThen)
                                view.hideSoftKeyboardThen {
                                    val trimmed = textState.trim()
                                    if (trimmed.isEmpty()) {
                                        onDeleteProject(project)
                                    } else {
                                        if (trimmed != project.title) pendingTitle = trimmed
                                        onRenameProject(project, trimmed)
                                    }
                                    onEditingProjectIdChange(null)
                                }
                            }
                        }
                    ),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (textState.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.ui_new_project),
                                    style = ThingsTheme.type.listItem.copy(color = textSecondaryColor.copy(alpha = ThingsAlpha.HINT))
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
            } else {
                Text(
                    text = pendingTitle ?: project.title,
                    style = ThingsTheme.type.listItem.copy(color = textPrimaryColor),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = isSelectionMode,
                enter = androidx.compose.animation.scaleIn() + androidx.compose.animation.fadeIn() +
                    androidx.compose.animation.expandHorizontally(),
                exit = androidx.compose.animation.scaleOut() + androidx.compose.animation.fadeOut() +
                    androidx.compose.animation.shrinkHorizontally()
            ) {
                SelectionCircle(isSelected = isSelected, isDragSelecting = false, onToggle = { onToggleSelect(project) })
            }
        }
        }
    }
}

/**
 * «Налаштування» внизу главного экрана: шестерёнка 18 dp и подпись обычным шрифтом 17 sp, оба серые (text-secondary), по центру экрана,
 * на одной высоте с кнопкой «+». Открывает экран настроек.
 */
@Composable
private fun HomeSettingsRow(
    textSecondaryColor: Color,
    onClick: () -> Unit
) {
    val rowHeight = MaterialTheme.dimens.homeRowHeight
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // Сверху — 64 dp: под длинным списком строка не прилипает к последней области
            .padding(top = ThingsSpacing.XXL + ThingsSpacing.XXL, bottom = HOME_FAB_EDGE_MARGIN + (HOME_FAB_SIZE - rowHeight) / 2),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(rowHeight)
                .clip(ThingsTheme.shapes.chipShape)
                .clickable(onClick = onClick)
                .padding(horizontal = ThingsSpacing.M)
                .testTag("home_settings_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = null,
                tint = textSecondaryColor,
                modifier = Modifier.size(ThingsIconSize.S)
            )
            Spacer(modifier = Modifier.width(ThingsSpacing.XS_PLUS))
            Text(
                text = stringResource(R.string.settings_title),
                style = ThingsTheme.type.homeSettings.copy(color = textSecondaryColor)
            )
        }
    }
}
