package com.example.ui.screens.home.subcomponents

import com.example.ui.theme.ThingsSpacing
import com.example.ui.theme.ThingsIconSize
import com.example.ui.components.ThingsDropdownMenu
import com.example.ui.components.ThingsMenuItem
import com.example.ui.theme.ThingsTheme
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ripple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AppIcons
import com.example.ui.theme.dimens

/** Радиус круглого отклика на нажатие кнопки панели */

private val ICON_RIPPLE_RADIUS = 24.dp

private const val DISABLED_ICON_ALPHA = 0.35f

/**
 * Плавающая нижняя панель действий (BatchActionToolbar) в стиле Things 3.
 * По стилю, анимации и тактильному отклику полностью унифицирована с FloatingBottomCapsuleToolbar.
 *
 * @param isVisible Флаг видимости панели.
 * @param selectedCount Количество выбранных элементов.
 * @param onWhenClick Обработчик нажатия на действие «When» (планирование даты).
 * @param onMoveClick Обработчик нажатия на действие «Move» (перемещение в проект/область).
 * @param onDeleteClick Обработчик нажатия на действие «Delete» (удаление выбранных задач).
 * @param onCompleteClick Обработчик нажатия на действие «Mark as Completed».
 * @param onSetTagsClick Обработчик нажатия на действие «Set Tags».
 * @param onSetDeadlineClick Обработчик нажатия на действие «Set Deadline».
 * @param onDuplicateClick Обработчик нажатия на действие «Duplicate».
 * @param onShareClick Обработчик нажатия на действие «Share».
 * @param modifier Модификатор для позиционирования тулбара.
 */
@Composable
fun BatchActionToolbar(
    isVisible: Boolean,
    selectedCount: Int,
    onWhenClick: () -> Unit,
    onMoveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCompleteClick: () -> Unit,
    // null — пункта «Теги» нет (у проектов на главном экране)
    onSetTagsClick: (() -> Unit)?,
    onSetDeadlineClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    // Среди выбранных есть повторяющиеся задачи: пауза, возобновить и остановить повтор у всех сразу
    onRepeatAction: ((com.example.ui.screens.home.components.RepeatAction) -> Unit)? = null,
    // «Когда», «Срок», «Теги», «Завершить» — только к задачам: выбраны одни подзаголовки — эти действия неактивны
    taskActionsEnabled: Boolean = true,
    // «Повтор…» в меню «⋯» (проекты главного экрана, выбран ровно один); null — пункта нет
    onRepeatClick: (() -> Unit)? = null,
    // Открыто подтверждение удаления: кнопка «Удалить» подсвечена, как в Things
    deleteHighlighted: Boolean = false,
    // Карточка подтверждения удаления — ставится внутрь кнопки «Удалить», чтобы её хвостик смотрел на кнопку
    deletePopover: @Composable () -> Unit = {}
) {
    var isMoreMenuExpanded by remember { mutableStateOf(false) }
    val isEnabled = selectedCount > 0
    val taskActions = isEnabled && taskActionsEnabled
    val view = LocalView.current

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
            .padding(bottom = MaterialTheme.dimens.floatingToolbarBottomPadding)
    ) {
        Box(
            modifier = Modifier
                .height(MaterialTheme.dimens.floatingToolbarHeight)
                .clip(ThingsTheme.shapes.toolbarShape)
                .background(ThingsTheme.colors.overlaySurface)
                .padding(horizontal = ThingsSpacing.L),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ThingsSpacing.L)
            ) {
                // «Когда», «Переместить», «Удалить», «⋯» — значками
                CapsuleToolbarButton(
                    icon = AppIcons.Upcoming,
                    label = stringResource(R.string.batch_action_when),
                    enabled = taskActions,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onWhenClick()
                    }
                )
                CapsuleToolbarButton(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    label = stringResource(R.string.batch_action_move),
                    enabled = isEnabled,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onMoveClick()
                    }
                )
                Box {
                    CapsuleToolbarButton(
                        icon = Icons.Default.Delete,
                        label = stringResource(R.string.batch_action_delete),
                        enabled = isEnabled,
                        highlighted = deleteHighlighted,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onDeleteClick()
                        }
                    )
                    deletePopover()
                }

                Box {
                    CapsuleToolbarButton(
                        icon = Icons.Default.MoreHoriz,
                        label = null,
                        contentDescription = stringResource(R.string.batch_action_more),
                        enabled = isEnabled,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            isMoreMenuExpanded = !isMoreMenuExpanded
                        }
                    )

                    // Как в Things: «Завершить», «Теги», «Срок», «Повтор…» | «Дублировать» | «Поделиться»
                    ThingsDropdownMenu(
                        expanded = isMoreMenuExpanded,
                        onDismissRequest = { isMoreMenuExpanded = false }
                    ) {
                        val pick: (() -> Unit) -> Unit = { action ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            isMoreMenuExpanded = false
                            action()
                        }
                        ThingsMenuItem(stringResource(R.string.batch_action_complete), AppIcons.MarkCompleted, enabled = taskActions, onClick = { pick(onCompleteClick) })
                        if (onSetTagsClick != null) {
                            ThingsMenuItem(stringResource(R.string.batch_action_set_tags), AppIcons.Tag, enabled = taskActions, onClick = { pick(onSetTagsClick) })
                        }
                        ThingsMenuItem(stringResource(R.string.batch_action_set_deadline), AppIcons.Deadline, enabled = taskActions, onClick = { pick(onSetDeadlineClick) })
                        if (onRepeatClick != null) {
                            ThingsMenuItem(stringResource(R.string.batch_action_repeat), AppIcons.Repeat, onClick = { pick(onRepeatClick) })
                        }
                        com.example.ui.components.ThingsMenuDivider()
                        ThingsMenuItem(stringResource(R.string.batch_action_duplicate), AppIcons.Duplicate, onClick = { pick(onDuplicateClick) })
                        com.example.ui.components.ThingsMenuDivider()
                        ThingsMenuItem(stringResource(R.string.batch_action_share), AppIcons.Share, onClick = { pick(onShareClick) })
                        if (onRepeatAction != null) {
                            com.example.ui.components.ThingsMenuDivider()
                            listOf(
                                Triple(R.string.repeat_action_pause, Icons.Default.Pause, com.example.ui.screens.home.components.RepeatAction.PAUSE),
                                Triple(R.string.repeat_action_resume, Icons.Default.PlayArrow, com.example.ui.screens.home.components.RepeatAction.RESUME),
                                Triple(R.string.repeat_action_stop, Icons.Default.Stop, com.example.ui.screens.home.components.RepeatAction.STOP)
                            ).forEach { (label, icon, action) ->
                                ThingsMenuItem(
                                    stringResource(label), icon,
                                    destructive = action == com.example.ui.screens.home.components.RepeatAction.STOP,
                                    onClick = { pick { onRepeatAction(action) } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Круглая кнопка действия на капсульной панели: только значок, подпись — для озвучки ([label] или
 * [contentDescription]). [highlighted] — круглая подложка под кнопкой: открыто её подтверждение, как в Things.
 */
@Composable
private fun CapsuleToolbarButton(
    icon: ImageVector,
    label: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    contentDescription: String? = null,
    highlighted: Boolean = false
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = MaterialTheme.dimens.minTouchTarget, minHeight = MaterialTheme.dimens.minTouchTarget)
            .clip(CircleShape)
            .background(if (highlighted) ThingsTheme.colors.overlayControl else Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = ICON_RIPPLE_RADIUS)
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label ?: contentDescription,
            tint = if (enabled) ThingsTheme.colors.overlayContent else ThingsTheme.colors.overlayContent.copy(alpha = DISABLED_ICON_ALPHA),
            modifier = Modifier.size(ThingsIconSize.XL)
        )
    }
}
