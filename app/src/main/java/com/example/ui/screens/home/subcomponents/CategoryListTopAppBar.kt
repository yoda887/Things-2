package com.example.ui.screens.home.subcomponents

import androidx.compose.animation.togetherWith
import com.example.ui.viewmodel.ActiveScreen
import com.example.ui.theme.ThingsStroke
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Share
import com.example.ui.components.ThingsDropdownMenu
import com.example.ui.components.ThingsMenuItem
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.data.model.Area
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.data.model.Tag
import androidx.compose.material.icons.outlined.LocalOffer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ThingsTheme
import com.example.ui.theme.ThingsSpacing
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import com.example.ui.theme.topAppBarTitle

private val TOP_APP_BAR_ACTION_ICON_SIZE = 24.dp

// [ИЗМЕНЕНИЕ]: Константы анимации, размеров и отступов для исключения хардкода во всем компоненте
private val SCROLLED_ELEVATION = 4.dp
private val UNSCROLLED_ELEVATION = 0.dp
private val TOP_APP_BAR_ICON_SIZE = 22.dp
private val PROJECT_PROGRESS_ARC_SIZE = 20.dp
private val AREA_ICON_SIZE = 20.dp
private val TOP_APP_BAR_SPACING = 8.dp
/** Шеврон вниз справа от компактного заголовка (открывает Quick Find) и промежуток до него */
private val TOP_APP_BAR_CHEVRON_SIZE = 18.dp
private val TOP_APP_BAR_CHEVRON_GAP = 2.dp

/**
 * Состояние и действия режима множественного выбора для верхнего тулбара.
 *
 * @param isSelectionMode Флаг активного режима множественного выбора.
 * @param selectedCount Количество выбранных задач.
 * @param isAllSelected Флаг того, что выбраны все задачи в текущем списке.
 * @param onCancelSelection Обработчик отмены режима выбора.
 * @param onSelectAllClick Обработчик выбора всех задач.
 * @param onDeselectAllClick Обработчик снятия выделения со всех задач.
 * @param onEnterSelectionMode Обработчик перехода в режим множественного выбора.
 */
data class TopAppBarSelectionState(
    val isSelectionMode: Boolean = false,
    val selectedCount: Int = 0,
    val isAllSelected: Boolean = false,
    val onCancelSelection: () -> Unit = {},
    val onSelectAllClick: () -> Unit = {},
    val onDeselectAllClick: () -> Unit = {},
    val onEnterSelectionMode: () -> Unit = {}
)

/**
 * Верхняя панель навигации (TopAppBar) для экрана категории.
 * Предоставляет кнопку возврата и иконку суб-опций.
 *
 * @param screen Текущий активный экран для вывода заголовка/иконки.
 * @param onBackClick Обработчик нажатия на кнопку "Назад".
 * @param modifier Модификатор для внешнего контейнера.
 * @param textPrimaryColor Основной цвет текста названия экрана.
 * @param textSecondaryColor Цвет текста и границ элементов управления.
 * @param project Объект проекта (для экрана PROJECT_DETAIL).
 * @param area Объект области ответственности (для экрана AREA_DETAIL).
 * @param tasks Список задач проекта (для вычисления прогресса проекта).
 * @param backgroundProgress Проявленность фона и разделителя тулбара, 0..1.
 * @param titleProgress Проявленность компактного заголовка тулбара, 0..1. Он проступает, когда
 *   заголовок экрана уже почти растворился, чтобы они не накладывались друг на друга.
 * @param selectionState Состояние и действия режима множественного выбора.
 * @param hasTags Флаг наличия тегов в текущем списке.
 * @param onFilterByTag Пункт «Фільтр за тегом» — открыть окно «Теги» фильтра списка.
 * @param onTitleClick Нажатие на компактный заголовок (список прокручен) — открыть Quick Find;
 *   передаются границы заголовка на экране, из них вырастает окно поиска.
 * @param onNewProject Экран области: пункт «Новий проєкт» — проект в этой области.
 * @param onPaste Экран области: пункт «Вставити» — задачи из текста в буфере обмена.
 * @param onShare Экран области: пункт «Поділитися».
 * @param isEditingTitle Идёт правка названия проекта или области: вместо «назад» и меню — синяя капсула «Готово»,
 *   как в Things.
 * @param onDoneEditing Нажатие «Готово» — закончить правку названия.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListTopAppBar(
    screen: ActiveScreen,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    textPrimaryColor: Color = Color.Unspecified,
    textSecondaryColor: Color = Color.Unspecified,
    project: Item? = null,
    area: Area? = null,
    tag: Tag? = null,
    tasks: List<ItemWithChecklist> = emptyList(),
    backgroundProgress: Float = 0f,
    titleProgress: Float = 0f,
    selectionState: TopAppBarSelectionState = TopAppBarSelectionState(),
    hasTags: Boolean = false,
    onFilterByTag: () -> Unit = {},
    // Экран проекта: пункт «Add Heading»
    onAddHeading: (() -> Unit)? = null,
    onTitleClick: ((androidx.compose.ui.geometry.Rect?) -> Unit)? = null,
    onNewProject: (() -> Unit)? = null,
    onPaste: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    isEditingTitle: Boolean = false,
    onDoneEditing: () -> Unit = {}
) {
    // Фон и разделитель проявляются вместе с прокруткой, синхронно с растворением заголовка экрана,
    // а не включаются скачком по порогу
    val dividerAlpha = backgroundProgress * 0.2f
    val baseColor = ThingsTheme.colors.background
    val containerColor = baseColor.copy(alpha = backgroundProgress)
    var isOptionsMenuExpanded by remember { mutableStateOf(false) }

    CenterAlignedTopAppBar(
        title = {
            // Компактный заголовок проступает и выезжает снизу вместе с прокруткой, подхватывая заголовок
            // экрана в тот момент, когда тот уже почти растворился
            var titleBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = titleProgress
                        translationY = (1f - titleProgress) * size.height
                    }
                    .onGloballyPositioned { titleBounds = it.boundsInRoot() }
                    // Нажимается, только когда заголовок уже проступил: пока он прозрачный, его не видно
                    .clickable(
                        enabled = onTitleClick != null && titleProgress > 0.5f,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onTitleClick?.invoke(titleBounds) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryTopAppBarTitleContent(
                        screen = screen,
                        project = project,
                        area = area,
                        tag = tag,
                        tasks = tasks,
                        textPrimaryColor = textPrimaryColor
                    )
                    // Шеврон вниз справа — нажатие на заголовок открывает Quick Find, как в Things
                    if (onTitleClick != null) {
                        Spacer(modifier = Modifier.width(TOP_APP_BAR_CHEVRON_GAP))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = textSecondaryColor,
                            modifier = Modifier.size(TOP_APP_BAR_CHEVRON_SIZE)
                        )
                    }
                }
            }
        },
        navigationIcon = {
            if (isEditingTitle) {
                // В правке названия «назад» нет — только «Готово» справа
            } else if (selectionState.isSelectionMode) {
                IconButton(onClick = selectionState.onCancelSelection) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = textPrimaryColor,
                        modifier = Modifier.size(TOP_APP_BAR_ACTION_ICON_SIZE)
                    )
                }
            } else {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = textPrimaryColor,
                        modifier = Modifier.size(TOP_APP_BAR_ACTION_ICON_SIZE)
                    )
                }
            }
        },
        actions = {
            // Правка названия: «Готово» въезжает сверху, «⋮» сжимается и гаснет; конец правки — наоборот.
            // Оба у правого края, уходящая кнопка не срезается краем сжимающейся области
            androidx.compose.animation.AnimatedContent(
                targetState = isEditingTitle,
                transitionSpec = {
                    val motion = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(com.example.ui.theme.ThingsMotion.MEDIUM, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    val fade = androidx.compose.animation.core.tween<Float>(com.example.ui.theme.ThingsMotion.BASE)
                    val done = androidx.compose.animation.slideInVertically(motion) { -it } + androidx.compose.animation.fadeIn(fade)
                    val doneOut = androidx.compose.animation.slideOutVertically(motion) { -it } + androidx.compose.animation.fadeOut(fade)
                    val dots = androidx.compose.animation.scaleIn(fade) + androidx.compose.animation.fadeIn(fade)
                    val dotsOut = androidx.compose.animation.scaleOut(fade) + androidx.compose.animation.fadeOut(fade)
                    (if (targetState) done togetherWith dotsOut else dots togetherWith doneOut) using
                        androidx.compose.animation.SizeTransform(clip = false)
                },
                contentAlignment = Alignment.CenterEnd,
                label = "topBarActions"
            ) { editing ->
            if (editing) {
                TitleDoneButton(onClick = onDoneEditing)
            } else {
            Box {
                IconButton(
                    onClick = { isOptionsMenuExpanded = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_options),
                        tint = textPrimaryColor,
                        modifier = Modifier.size(TOP_APP_BAR_ACTION_ICON_SIZE)
                    )
                }

                ThingsDropdownMenu(
                    expanded = isOptionsMenuExpanded,
                    onDismissRequest = { isOptionsMenuExpanded = false }
                ) {
                    if (selectionState.isSelectionMode) {
                        if (selectionState.isAllSelected) {
                            ThingsMenuItem(stringResource(R.string.deselect_all), Icons.Default.RemoveDone, onClick = {
                                isOptionsMenuExpanded = false
                                selectionState.onDeselectAllClick()
                            })
                        } else {
                            ThingsMenuItem(stringResource(R.string.select_all), Icons.Default.DoneAll, onClick = {
                                isOptionsMenuExpanded = false
                                selectionState.onSelectAllClick()
                            })
                        }
                    } else {
                        // «Фільтр за тегом» — первым, как в Things; пункт есть всегда, без тегов в списке — серый
                        ThingsMenuItem(
                            stringResource(R.string.filter_by_tag),
                            AppIcons.Tag,
                            onClick = {
                                isOptionsMenuExpanded = false
                                onFilterByTag()
                            },
                            enabled = hasTags
                        )
                        if (onNewProject != null) {
                            ThingsMenuItem(stringResource(R.string.ui_new_project), Icons.Default.AddCircleOutline, onClick = {
                                isOptionsMenuExpanded = false
                                onNewProject()
                            })
                        }
                        if (onAddHeading != null) {
                            ThingsMenuItem(stringResource(R.string.ui_add_heading), Icons.Default.Add, onClick = {
                                isOptionsMenuExpanded = false
                                onAddHeading()
                            })
                        }
                        ThingsMenuItem(stringResource(R.string.select_items), Icons.Default.Checklist, onClick = {
                            isOptionsMenuExpanded = false
                            selectionState.onEnterSelectionMode()
                        })
                        if (onPaste != null) {
                            ThingsMenuItem(stringResource(R.string.ui_paste), Icons.Default.ContentPaste, onClick = {
                                isOptionsMenuExpanded = false
                                onPaste()
                            })
                        }
                        if (onShare != null) {
                            ThingsMenuItem(stringResource(R.string.batch_action_share), Icons.Default.Share, onClick = {
                                isOptionsMenuExpanded = false
                                onShare()
                            })
                        }
                    }
                }
            }
            }
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor
        ),
        modifier = modifier
            .clipToBounds()
            .drawWithContent {
                drawContent()
                if (dividerAlpha > 0f) {
                    val strokeWidth = ThingsStroke.THIN.toPx()
                    val y = size.height - strokeWidth / 2
                    drawLine(
                        color = textSecondaryColor.copy(alpha = dividerAlpha),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = strokeWidth
                    )
                }
            }
    )
}

/** «Готово» правки названия — синяя капсула справа вверху, как в Things. */
@Composable
private fun TitleDoneButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(end = ThingsSpacing.L)
            .clip(ThingsTheme.shapes.capsuleShape)
            .background(ThingsTheme.colors.accent)
            .clickable(onClick = onClick)
            .padding(horizontal = ThingsSpacing.M_PLUS, vertical = ThingsSpacing.XS_PLUS)
    ) {
        Text(
            text = stringResource(R.string.ui_done),
            color = ThingsTheme.colors.onAccent,
            style = ThingsTheme.type.button
        )
    }
}

/**
 * Отображение содержимого компактного заголовка (иконка + название/прогресс) для текущего экрана.
 *
 * @param screen Текущий активный экран.
 * @param project Объект проекта (если открыт экран проекта).
 * @param area Объект области ответственности (если открыт экран области).
 * @param tasks Список задач проекта (для вычисления прогресса проекта).
 * @param textPrimaryColor Цвет текста заголовка.
 */
@Composable
private fun CategoryTopAppBarTitleContent(
    screen: ActiveScreen,
    project: Item?,
    area: Area?,
    tag: Tag?,
    tasks: List<ItemWithChecklist>,
    textPrimaryColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (screen) {
            ActiveScreen.TODAY -> {
                Icon(
                    imageVector = AppIcons.Today,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.category_today),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.INBOX -> {
                Icon(
                    imageVector = AppIcons.Inbox,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.category_inbox),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.UPCOMING -> {
                Icon(
                    imageVector = AppIcons.Upcoming,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.category_upcoming),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.ANYTIME -> {
                Icon(
                    imageVector = AppIcons.Anytime,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.category_anytime),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.SOMEDAY -> {
                Icon(
                    imageVector = AppIcons.Someday,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.category_someday),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.LOGBOOK -> {
                Icon(
                    imageVector = AppIcons.Logbook,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.category_logbook),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.ALL_PROJECTS, ActiveScreen.LOGGED_PROJECTS, ActiveScreen.LATER_PROJECTS -> {
                com.example.ui.components.ProjectStackIcon(
                    logged = screen == ActiveScreen.LOGGED_PROJECTS,
                    color = if (screen == ActiveScreen.LATER_PROJECTS) ThingsTheme.colors.textSecondary else ThingsTheme.colors.project,
                    modifier = Modifier.height(TOP_APP_BAR_ICON_SIZE * 0.8f)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(
                        when (screen) {
                            ActiveScreen.ALL_PROJECTS -> R.string.special_all_projects
                            ActiveScreen.LATER_PROJECTS -> R.string.special_later_projects
                            else -> R.string.special_logged_projects
                        }
                    ),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.REPEATING -> {
                com.example.ui.components.RepeatTemplateIcon(
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE * 0.8f)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.special_repeating),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            ActiveScreen.PROJECT_DETAIL -> {
                val completedCount = tasks.count { it.item.projectId == project?.id && it.item.isClosed }
                val totalCount = tasks.count { it.item.projectId == project?.id }
                // Выполненный проект — синий круг с белой галочкой
                com.example.ui.components.ProjectStatusIcon(
                    project = project,
                    completed = completedCount,
                    total = totalCount,
                    modifier = Modifier.size(PROJECT_PROGRESS_ARC_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = project?.name ?: stringResource(R.string.fallback_project),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ActiveScreen.AREA_DETAIL -> {
                Icon(
                    imageVector = AppIcons.Area,
                    contentDescription = null,
                    tint = ThingsTheme.colors.area,
                    modifier = Modifier.size(AREA_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = area?.title ?: stringResource(R.string.fallback_area),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ActiveScreen.TAG_DETAIL -> {
                Icon(
                    imageVector = AppIcons.Tag,
                    contentDescription = null,
                    tint = ThingsTheme.colors.area,
                    modifier = Modifier.size(AREA_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = tag?.title ?: stringResource(R.string.fallback_tag),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ActiveScreen.SEARCH -> {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = textPrimaryColor,
                    modifier = Modifier.size(TOP_APP_BAR_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(TOP_APP_BAR_SPACING))
                Text(
                    text = stringResource(R.string.cd_search),
                    style = ThingsTheme.type.topAppBarTitle,
                    color = textPrimaryColor
                )
            }
            else -> {}
        }
    }
}
