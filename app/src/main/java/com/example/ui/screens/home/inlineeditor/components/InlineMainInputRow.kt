package com.example.ui.screens.home.inlineeditor.components

import com.example.ui.theme.ThingsSpacing
import com.example.ui.theme.ThingsAlpha
import com.example.R
import androidx.compose.ui.res.stringResource
import com.example.ui.theme.ThingsMotion
import com.example.ui.theme.ThingsTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.example.ui.components.ThingsCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.dimens
import com.example.ui.components.HideTextSelectionHandles
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.focusRequester

/** Минимальная высота заметок, пока под ними нет чек-листа */
private val NOTES_MIN_HEIGHT = 44.dp

// Свёрнутая строка: отступ сверху до названия (как taskCollapsedTopPadding)
private val COLLAPSED_TOP_PADDING = 13.dp

/**
 * @param showCursor при `false` курсор и его маркер не рисуются, но поле остаётся в фокусе.
 * Нужен на время сворачивания редактора: снять там фокус или выключить поле (`enabled = false`)
 * нельзя — Compose сразу вызовет restartInput, и ещё видимая клавиатура перерисуется
 * (см. hideSoftKeyboardNow).
 */
@Composable
fun InlineMainInputRow(
    title: String,
    onTitleChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    isCompleted: Boolean,
    isBeingDeleted: Boolean = false,
    onCheckboxClick: () -> Unit,
    // Читается только при размещении и в graphicsLayer — анимация раскрытия не пересобирает поля.
    expansionProgress: () -> Float = { 1f },
    subtitleText: String? = null,
    showCursor: Boolean = true,
    // Под заметкой показана панель чек-листа — поле заметки в одну строку с зазором до неё, как в Things 3
    checklistBelow: Boolean = false,
    // Новая задача: курсор встаёт в название, клавиатура выезжает вместе с раскрытием редактора
    autoFocusTitle: Boolean = false,
    // Не null — у названия кнопка «Done» на клавиатуре, по ней ввод заканчивается (новая задача сворачивается)
    onTitleDone: (() -> Unit)? = null
) {
    HideTextSelectionHandles(hidden = !showCursor) {
        InlineMainInputRowContent(
            title = title,
            onTitleChange = onTitleChange,
            notes = notes,
            onNotesChange = onNotesChange,
            isCompleted = isCompleted,
            isBeingDeleted = isBeingDeleted,
            onCheckboxClick = onCheckboxClick,
            expansionProgress = expansionProgress,
            subtitleText = subtitleText,
            cursorBrush = SolidColor(if (showCursor) ThingsTheme.colors.accent else Color.Unspecified),
            checklistBelow = checklistBelow,
            autoFocusTitle = autoFocusTitle,
            onTitleDone = onTitleDone
        )
    }
}

/** Ширина панели списка, в которой раскрывается редактор; null — не в списке (берётся ширина окна). */
val LocalEditorListWidth = androidx.compose.runtime.compositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

@Composable
private fun InlineMainInputRowContent(
    title: String,
    onTitleChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    isCompleted: Boolean,
    isBeingDeleted: Boolean,
    onCheckboxClick: () -> Unit,
    expansionProgress: () -> Float,
    subtitleText: String?,
    cursorBrush: Brush,
    checklistBelow: Boolean,
    autoFocusTitle: Boolean,
    onTitleDone: (() -> Unit)?
) {
    val titleFocusRequester = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (autoFocusTitle) titleFocusRequester.requestFocus()
    }
    val textPrimaryColor = ThingsTheme.colors.editorText // blackish font
    val textSecondaryColor = ThingsTheme.colors.textNotes
    // Как у удаляемой строки списка (TaskItemRow)
    val titleColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (isBeingDeleted) ThingsTheme.colors.textSecondary else textPrimaryColor,
        animationSpec = androidx.compose.animation.core.tween(ThingsMotion.STANDARD),
        label = "editorTitleColor"
    )

    // Размер шрифта в заголовке статически равен ThingsTheme.type.taskTitle.fontSize
    val titleFontSize = ThingsTheme.type.taskTitle.fontSize
    val notesFontSize = ThingsTheme.type.editorNotes.fontSize
    val subFontSize = ThingsTheme.type.taskSubtitle.fontSize

    val titleSpacing = ThingsSpacing.S
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val density = LocalDensity.current
    val expandedStartPadding = MaterialTheme.dimens.taskEditorExpandedStartPadding
    val expandedEndPadding = MaterialTheme.dimens.taskEditorExpandedEndPadding
    val checkboxSize = MaterialTheme.dimens.mainCheckboxSize

    // Целевая ширина текстовой области в полностью раскрытом редакторе (предотвращает перестроение строк текста при анимации).
    // Считается от ширины панели списка; вне списка — от ширины окна (на телефоне они совпадают)
    val listWidth = LocalEditorListWidth.current
    val targetWidthPx = androidx.compose.runtime.remember(configuration.screenWidthDp, listWidth, density, expandedStartPadding, expandedEndPadding, checkboxSize, titleSpacing) {
        with(density) {
            val windowWidth = listWidth ?: configuration.screenWidthDp.dp
            (windowWidth - expandedStartPadding - expandedEndPadding - checkboxSize - titleSpacing).roundToPx()
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Custom ThingsCheckbox
        ThingsCheckbox(
            checked = isCompleted,
            onCheckedChange = { onCheckboxClick() },
            size = MaterialTheme.dimens.mainCheckboxSize,
            uncheckedColor = ThingsTheme.colors.checkboxBorder,
            modifier = Modifier.padding(end = titleSpacing, top = ThingsSpacing.XXS)
        )

        // Title and Notes Fields (Always black text on white background)
        Column(
            modifier = Modifier.weight(1f)
        ) {
            TitleSubtitleLayout(
                hasSubtitle = !subtitleText.isNullOrBlank(),
                expansionProgress = expansionProgress,
                targetWidthPx = targetWidthPx,
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    textStyle = ThingsTheme.type.taskTitle.copy(
                        color = titleColor
                    ),
                    cursorBrush = cursorBrush,
                    keyboardOptions = if (onTitleDone != null) androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences, imeAction = androidx.compose.ui.text.input.ImeAction.Done)
                    else androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onTitleDone?.invoke() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        .testTag("task_title_input"),
                    decorationBox = { innerTextField ->
                        if (title.isEmpty()) {
                            Text(
                                stringResource(R.string.ui_new_to_do),
                                style = ThingsTheme.type.taskTitle.copy(
                                    color = textSecondaryColor.copy(alpha = ThingsAlpha.HALF)
                                )
                            )
                        }
                        innerTextField()
                    }
                )

                if (!subtitleText.isNullOrBlank()) {
                    Text(
                        text = subtitleText,
                        style = ThingsTheme.type.taskSubtitle.copy(
                            color = ThingsTheme.colors.textSecondary
                        ),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Dummy text to measure exactly one line height for the title
                Text(
                    text = "A",
                    style = ThingsTheme.type.taskTitle.copy(
                        color = textPrimaryColor
                    ),
                    maxLines = 1
                )
            }

            // Smoothly fade out the notes section during closing animation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = expansionProgress()
                    }
            ) {
                Spacer(modifier = Modifier.height(MaterialTheme.dimens.taskExpandedTitleNotesGap))

                // С чек-листом под заметкой поле, как в Things 3, в одну строку, а до первого разделителя
                // чек-листа — постоянный зазор: от базовой линии заметки ≈ 2 высоты её заглавной (нижний
                // вылет строки + этот зазор + верхний отступ панели 8 dp). Без чек-листа — прежние две
                // строки не ниже 44 dp, нижняя строка редактора остаётся на месте. Переход — той же пружиной,
                // что раскрытие панели чек-листа (expandVertically), чтобы строка под ними не дёргалась.
                val notesFontDp = with(LocalDensity.current) { notesFontSize.toDp() }
                val notesMinHeight by animateDpAsState(
                    targetValue = if (checklistBelow) ThingsSpacing.NONE else NOTES_MIN_HEIGHT,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "notes_min_height"
                )
                val notesGapBelow by animateDpAsState(
                    targetValue = if (checklistBelow) notesFontDp * 0.725f else ThingsSpacing.NONE,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "notes_gap_below"
                )

                BasicTextField(
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
                    value = notes,
                    onValueChange = onNotesChange,
                    // Две строки заметки без чек-листа задаёт анимированный notesMinHeight, а не minLines:
                    // minLines менял высоту мгновенно, и при удалении последнего пункта карточка сначала
                    // подрастала на строку и лишь потом сжималась вместе с уходящей панелью чек-листа
                    minLines = 1,
                    textStyle = ThingsTheme.type.editorNotes.copy(
                        color = textSecondaryColor
                    ),
                    cursorBrush = cursorBrush,
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val textWidth = maxOf(targetWidthPx, constraints.maxWidth)
                            val p = measurable.measure(constraints.copy(minWidth = textWidth, maxWidth = textWidth))
                            layout(constraints.maxWidth, p.height) {
                                p.place(0, 0)
                            }
                        }
                        .heightIn(min = notesMinHeight)
                        .testTag("task_notes_input"),
                    decorationBox = { innerTextField ->
                        if (notes.isEmpty()) {
                            Text(
                                stringResource(R.string.ui_notes),
                                style = ThingsTheme.type.editorNotes.copy(
                                    color = textSecondaryColor.copy(alpha = ThingsAlpha.HALF)
                                )
                            )
                        }
                        innerTextField()
                    }
                )
                Spacer(modifier = Modifier.height(notesGapBelow))
            }
        }
    }
}

@Composable
fun TitleSubtitleLayout(
    hasSubtitle: Boolean,
    expansionProgress: () -> Float,
    targetWidthPx: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        // Измеряем текст сразу по целевой ширине развёрнутого редактора, чтобы слова не перескакивали между строками при анимации
        val textWidth = maxOf(targetWidthPx, constraints.maxWidth)
        val textConstraints = constraints.copy(minWidth = textWidth, maxWidth = textWidth)

        val titlePlaceable = measurables[0].measure(textConstraints)
        val subtitlePlaceable = if (hasSubtitle && measurables.size > 1) {
            measurables[1].measure(textConstraints)
        } else null
        
        val dummyIndex = if (hasSubtitle) 2 else 1
        val dummyPlaceable = if (measurables.size > dummyIndex) {
            measurables[dummyIndex].measure(textConstraints)
        } else null

        val titleHeight = titlePlaceable.height
        val subtitleHeight = subtitlePlaceable?.height ?: 0
        
        val titleSingleHeight = dummyPlaceable?.height ?: titleHeight

        val simulatedFullHeight = titleSingleHeight + subtitleHeight
        
        // --- Calculate Y offsets ---
        // At progress = 0, we want the content (simulatedFullHeight) to be vertically centered in 46.dp.
        // The Layout itself is placed at topPadding (13.dp) inside the Card.
        val cardHeightPx = com.example.ui.screens.home.inlineeditor.EDITOR_COLLAPSED_HEIGHT.toPx()
        val topPaddingPx = COLLAPSED_TOP_PADDING.toPx()
        
        // Absolute Y position in the Card where the content should start:
        val targetAbsoluteY = (cardHeightPx - simulatedFullHeight.toFloat()) / 2f
        
        // Since Layout is at topPaddingPx, the offset relative to Layout is:
        val startOffset = targetAbsoluteY - topPaddingPx
        
        val width = constraints.maxWidth

        // Subtitle starts below title's first line, and as progress goes to 1, it moves UP (overlaps title)
        val subtitleStartY = startOffset + titleSingleHeight.toFloat()

        // Reported height is simply titleHeight, since the card container smoothly animates its overall height.
        // Прогресс читается только внутри блоков слоёв: анимация обновляет их свойства без
        // перекомпозиции и без повторного измерения. Offsets interpolate to 0 at progress = 1.
        layout(width, titleHeight) {
            titlePlaceable.placeWithLayer(0, 0) {
                translationY = startOffset * (1f - expansionProgress())
            }

            subtitlePlaceable?.placeWithLayer(0, 0) {
                val progress = expansionProgress()
                translationY = subtitleStartY * (1f - progress)
                alpha = (1f - progress).coerceIn(0f, 1f)
            }
        }
    }
}
