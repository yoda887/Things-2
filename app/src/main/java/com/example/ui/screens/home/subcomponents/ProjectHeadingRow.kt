package com.example.ui.screens.home.subcomponents

import com.example.ui.components.selectionTint
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.components.foundHighlight
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.dimens
import com.example.ui.theme.ThingsStroke
import com.example.ui.theme.ThingsSpacing
import com.example.ui.theme.ThingsAlpha
import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import com.example.ui.components.ThingsDropdownMenu
import com.example.ui.components.ThingsMenuItem
import com.example.ui.theme.ThingsTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.model.Item
import com.example.ui.components.HideTextSelectionHandles
import com.example.ui.components.hideSoftKeyboardThen

private val HEADING_OPTIONS_ICON_SIZE = 26.dp

// Тот же размер, что у остальных подзаголовков экранов («Вечер», «Планы», «Когда-нибудь»)
private val headingTitleStyle: TextStyle
    @Composable get() = ThingsTheme.type.listTitleStrong.copy(color = ThingsTheme.colors.project)

/**
 * Заголовок внутри проекта, как в Things: голубое название, «•••» с меню и линия под ним.
 *
 * Название правится прямо в строке. Клавиатура убирается по общим правилам (см. hideSoftKeyboardThen):
 * поле исчезает сразу, без анимации, поэтому сохранение — уже после полного скрытия клавиатуры.
 *
 * @param isEditing строка в режиме правки названия (в том числе только что созданный заголовок)
 * @param onTitleCommit правка закончена; пустое название у нового заголовка — его удаление
 */
@Composable
fun ProjectHeadingRow(
    heading: Item,
    isEditing: Boolean,
    dividerColor: Color,
    onStartEditing: () -> Unit,
    onTitleCommit: (String) -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    // Подзаголовок, к которому перешли из поиска: кратко подсвечивается, как найденная задача
    isFound: Boolean = false,
    // Список отфильтрован по тегам: как в Things, подзаголовок серый и без «…»
    muted: Boolean = false,
    // Множественный выбор, как у задач: нажатие отмечает подзаголовок, справа — кружок выбора вместо «…»,
    // выбранный залит цветом выбора
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isDragSelecting: Boolean = false,
    onToggleSelect: () -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }
    // Введённое название — пока база его не вернёт: запись асинхронная, и новый заголовок иначе на миг пустеет
    var pendingTitle by remember(heading.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(heading.title) { if (heading.title == pendingTitle) pendingTitle = null }
    val found = com.example.ui.components.rememberFoundHighlight(isFound)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = found.scale; scaleY = found.scale }
            .foundHighlight(found, ThingsTheme.shapes.rowShape)
    ) {
        val selectionTint by androidx.compose.animation.animateColorAsState(
            targetValue = if (isSelected) ThingsTheme.colors.accentSelection else Color.Transparent,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = com.example.ui.theme.ThingsMotion.BASE),
            label = "headingSelectionTint"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MaterialTheme.dimens.headingRowHeight)
                .selectionTint(selectionTint, ThingsTheme.shapes.rowShape)
                .clickable(
                    enabled = !isEditing,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = if (isSelectionMode) onToggleSelect else onStartEditing
                )
                .padding(horizontal = ThingsSpacing.S),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (isEditing) {
                    HeadingTitleField(heading = heading, onCommit = { title ->
                        if (title.isNotEmpty() && title != heading.title) pendingTitle = title
                        onTitleCommit(title)
                    })
                } else {
                    Text(
                        text = pendingTitle ?: heading.title,
                        style = if (muted) headingTitleStyle.copy(color = ThingsTheme.colors.textSecondary) else headingTitleStyle,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }

            // Кружок выбора вырастает на месте «…», а «…» сжимается и гаснет — оба у правого края, один поверх другого
            Box(contentAlignment = Alignment.CenterEnd) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isSelectionMode,
                // Пружина — как у кружка выбора строки задачи (TaskItemRow)
                enter = androidx.compose.animation.scaleIn(
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                    )
                ) + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.scaleOut() + androidx.compose.animation.fadeOut()
            ) {
                SelectionCircle(isSelected = isSelected, isDragSelecting = isDragSelecting, onToggle = onToggleSelect)
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = !isSelectionMode && !muted,
                enter = androidx.compose.animation.scaleIn() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.scaleOut() + androidx.compose.animation.fadeOut()
            ) { Box {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_heading_options),
                    tint = ThingsTheme.colors.project,
                    modifier = Modifier
                        .size(HEADING_OPTIONS_ICON_SIZE)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showMenu = true }
                )
                ThingsDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    ThingsMenuItem(stringResource(R.string.ui_rename), Icons.Default.Edit, onClick = { showMenu = false; onStartEditing() })
                    ThingsMenuItem(stringResource(R.string.ui_archive), Icons.Default.Archive, onClick = { showMenu = false; onArchive() })
                    ThingsMenuItem(stringResource(R.string.tag_dialog_delete), Icons.Default.Delete, destructive = true, onClick = { showMenu = false; onDelete() })
                }
            } }
            }
        }
        Box(
            modifier = Modifier
                .padding(horizontal = ThingsSpacing.S)
                .fillMaxWidth()
                .height(ThingsStroke.DIVIDER)
                .background(dividerColor)
        )
    }
}

/** Поле названия заголовка: фокус сразу, сохранение по «Готово» или при уходе фокуса. */
@Composable
private fun HeadingTitleField(heading: Item, onCommit: (String) -> Unit) {
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }
    var text by remember(heading.id) { mutableStateOf(heading.title) }
    var hasFocused by remember { mutableStateOf(false) }
    var isFinishing by remember { mutableStateOf(false) }

    HideTextSelectionHandles(hidden = isFinishing) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = headingTitleStyle,
            cursorBrush = SolidColor(if (isFinishing) Color.Unspecified else ThingsTheme.colors.accent),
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
                        view.hideSoftKeyboardThen { onCommit(text.trim()) }
                    }
                }
            ),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) {
                        Text(stringResource(R.string.ui_new_heading_2), style = headingTitleStyle.copy(color = ThingsTheme.colors.project.copy(alpha = ThingsAlpha.MUTED)))
                    }
                    inner()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    if (state.isFocused) {
                        hasFocused = true
                    } else if (hasFocused) {
                        hasFocused = false
                        onCommit(text.trim())
                    }
                }
        )
    }

    LaunchedEffect(heading.id) {
        focusRequester.requestFocus()
    }
}
