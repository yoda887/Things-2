package com.example.ui.screens.home.components

import com.example.data.model.Area
import com.example.domain.lists.AllProjectsList
import com.example.domain.lists.PlaceGroups
import com.example.data.model.ChecklistItem
import com.example.domain.edits.TaskEditorFields
import com.example.domain.edits.ProjectEdit
import com.example.domain.edits.NewTaskPlace
import com.example.domain.edits.DropSpot
import com.example.ui.viewmodel.ActiveScreen
import com.example.domain.lists.TagList
import com.example.domain.lists.AreaList
import com.example.domain.lists.LogbookList
import com.example.domain.lists.SomedayList
import com.example.domain.lists.AnytimeList
import com.example.data.model.Item
import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat

import androidx.compose.ui.graphics.Color

/**
 * Вспомогательный класс для представления задач и календарных событий, сгруппированных по дням.
 */
data class UpcomingDay(
    val dateMillis: Long,
    val dayOfMonth: String,
    val dayOfWeekLabel: String,
    val calendarEvents: List<ItemWithChecklist>,
    val tasks: List<ItemWithChecklist>,
    // Проекты, которые стартуют в этот день
    val projects: List<Item> = emptyList()
)

/**
 * Вспомогательный класс для отображения заголовка дня в списке Upcoming.
 */
/**
 * Вспомогательный класс для отображения заголовка дня в списке Upcoming.
 */
data class UpcomingHeaderItem(
    val dateMillis: Long,
    val dayOfMonth: String,
    val dayOfWeekLabel: String
)

/**
 * Вспомогательный класс для отображения заголовка месяца в списке Upcoming.
 */
data class UpcomingMonthHeaderItem(
    val monthMillis: Long,
    val monthLabel: String,
    // Остаток месяца («16 – 31 жовтня»): числа в заголовке — серые
    val isRemainder: Boolean = false
)

/**
 * Вспомогательный класс для представления месяца и входящих в него задач и событий.
 */
data class UpcomingMonth(
    val monthMillis: Long,
    val monthLabel: String,
    // Остаток месяца, а не целый месяц
    val isRemainder: Boolean = false,
    val calendarEvents: List<UpcomingEventItem>,
    val tasks: List<ItemWithChecklist>,
    // Проекты, которые стартуют в этом разделе
    val projects: List<Item> = emptyList()
)

/**
 * Полное расписание экрана «Предстоящие»: первые 14 дней и последующие месяцы.
 */
data class UpcomingSchedule(
    val days: List<UpcomingDay>,
    val months: List<UpcomingMonth>,
    val monthTaskBadges: Map<String, String> = emptyMap()
)

/**
 * Ключи элементов LazyColumn на экране списка задач.
 *
 * Единый источник правды: по этим же ключам модификаторы перетаскивания решают, куда задачу
 * класть можно, а куда нельзя. Раньше строки дублировались в двух файлах — переименование
 * ключа в панели молча ломало фильтр целей.
 *
 * Движок перетаскивания про эти ключи ничего не знает: для него ключ — просто `Any`.
 */
object TaskListKeys {
    /** Заголовок экрана */
    const val MAIN_HEADER = "main_header"

    /** Свойства проекта под заголовком: теги, «Когда», дедлайн, заметки */
    const val PROJECT_DETAILS = "project_details"
    const val AREA_TAGS = "area_tags"

    /** Заголовок вечерней секции экрана «Сегодня» */
    const val EVENING_HEADER = "evening_header"

    /** Заголовок секции проектов на экране сферы */
    const val PROJECTS_HEADING = "projects_heading"

    /** Заголовок секции задач на экране сферы */
    const val TASKS_HEADING = "tasks_heading"

    /** Заголовок секции «Планы» на экране сферы */
    const val AREA_UPCOMING_HEADING = "area_upcoming_heading"

    /** Заголовок секции «Когда-нибудь» на экране сферы */
    const val AREA_SOMEDAY_HEADING = "area_someday_heading"

    /** Кнопка скрытия/показа более поздних объектов на экране сферы */
    const val AREA_LATER_TOGGLE = "area_later_toggle"

    /** Отступ между списком проектов и списком задач на экране сферы */
    const val AREA_PROJECTS_SPACER = "area_projects_spacer"

    /** Плашка «N завдань переміщено з «Вхідних»» */
    const val INBOX_MOVED_BANNER = "inbox_moved_banner"

    /** Плашка «У вас N нових завдань» в «Сегодня» */
    const val TODAY_NEW_BANNER = "today_new_banner"

    /** Заголовок раздела «Повторювані завдання» в конце «Предстоящих» */
    const val UPCOMING_REPEATING_HEADER = "upcoming_repeating_header"

    /** Префикс заголовка дня на экране «Предстоящие» */
    const val DAY_HEADER_PREFIX = "hdr_"

    /** Префикс строки-переключателя списка (поздние и завершённые проекты в «Всех проектах») */
    const val LIST_TOGGLE_PREFIX = "list_toggle_"

    /** Префикс заголовка раздела «Журнала» (сегодня, вчера, месяц) */
    const val LOGBOOK_HEADER_PREFIX = "lbhdr_"

    /** Префикс заголовка месяца на экране «Предстоящие» */
    const val MONTH_HEADER_PREFIX = "mhdr_"

    /** Префикс события календаря */
    const val CALENDAR_EVENT_PREFIX = "ev_"

    /** Виджет событий календаря в шапке экрана «Сегодня» */
    const val CALENDAR_WIDGET = "calendar_events"

    /** Строка фильтра по тегам */
    const val TAG_FILTER = "tag_filter"

    /** Заглушка пустого списка */
    const val EMPTY_STATE = "empty_state"

    /** Префикс заголовка внутри проекта */
    const val HEADING_PREFIX = "hd_"

    /**
     * Строки, целями перетаскивания быть не могут: обработчик перемещения их всё равно
     * отклонит, а как ближайшая цель сверху они запирают задачу и не дают подняться выше.
     *
     * Заголовки, у которых есть осмысленная обработка сброса ([MAIN_HEADER], [EVENING_HEADER],
     * [DAY_HEADER_PREFIX], [MONTH_HEADER_PREFIX]), сюда не входят.
     */
    val nonDroppable = setOf(CALENDAR_WIDGET, TAG_FILTER, EMPTY_STATE, PROJECTS_HEADING, TASKS_HEADING, AREA_UPCOMING_HEADING, AREA_SOMEDAY_HEADING, AREA_LATER_TOGGLE, AREA_PROJECTS_SPACER, UPCOMING_REPEATING_HEADER)
}

/** Вид заголовка секции в результатах поиска. */
enum class SearchSectionKind {
    PROJECT, AREA, LOGBOOK,
    // Разделы «Пізніших проєктів» (AllProjectsScreen.laterRows) — значки списков «Плани» и «Колись»
    UPCOMING, SOMEDAY
}

/** «Входящие»: плашка «N завдань переміщено з «Вхідних»» с кнопкой «OK» над ушедшими задачами */
data class InboxMovedBannerItem(val count: Int)

/** «Сегодня»: плашка «У вас N нових завдань» с кнопкой «OK» вверху списка ([com.example.domain.lists.TodayNews]) */
data class TodayNewBannerItem(val count: Int)

/** «Предстоящие»: заголовок раздела «Повторювані завдання» (шаблоны без следующего повтора) — на него не переносят */
data class UpcomingRepeatingHeaderItem(val label: String)

/** «Входящие»: ушедшая оттуда задача — бледной строкой уже в новом виде, до «OK» на плашке */

/**
 * Заголовок секции списка: задачи конкретного проекта или области (поиск, «В любое время», «Когда-нибудь»), Logbook поиска.
 * Найденные проекты, области и теги идут строками без заголовка.
 */
data class SearchSectionHeaderItem(
    val key: String,
    val title: String,
    val kind: SearchSectionKind,
    val project: Item? = null,
    val area: Area? = null
)

/** Найденная по названию область. */
data class SearchAreaItem(val area: Area)

/** Найденный по названию тег. */
data class SearchTagItem(val tag: Tag)

/** Найденный по названию подзаголовок проекта ([projectTitle] — его проект, подписью). */
data class SearchHeadingItem(val heading: Item, val projectTitle: String?)

/**
 * Создает плоский список элементов для отображения в LazyColumn на основе текущего экрана и данных.
 */
@Composable
fun rememberFlattenedList(
    screen: ActiveScreen,
    standardToday: List<ItemWithChecklist>,
    eveningToday: List<ItemWithChecklist>,
    draggedItemKey: Any?,
    upcomingDays: List<UpcomingDay>,
    upcomingMonths: List<UpcomingMonth> = emptyList(),
    projects: List<Item>,
    area: Area?,
    displayTasks: List<ItemWithChecklist>,
    isLaterItemsHidden: Boolean = false,
    tag: Tag? = null,
    allTasks: List<ItemWithChecklist> = emptyList(),
    areas: List<Area> = emptyList(),
    savedTags: List<Tag> = emptyList(),
    searchQuery: String = "",
    headings: List<Item> = emptyList(),
    // Место задачи в открытом редакторе — «В любое время», «Когда-нибудь» и тег держат её там до закрытия
    pinnedPlaces: Map<String, PlaceGroups.Place> = emptyMap(),
    // «Все проекты»: раскрытые группы поздних проектов и показ завершённых
    expandedLaterProjects: Set<String> = emptySet(),
    showLoggedProjects: Boolean = false,
    // «Повторяющиеся»: правила шаблонов — для порядка по ближайшему повтору
    repeatRules: Map<String, com.example.data.model.RecurrenceRule> = emptyMap(),
    // «Входящие»: ушедшие задачи — под плашкой внизу списка, до «OK»
    inboxGhosts: List<ItemWithChecklist> = emptyList(),
    // «Сегодня»: сколько нового — плашка вверху списка, до «OK»
    todayNewCount: Int = 0,
    // «Сегодня»: дневная часть по проектам и областям (настройка)
    todayGroupedDay: Boolean = false,
    // Фильтр по тегам (область): проекты отбираются им так же, как задачи
    tagFilter: com.example.domain.tag.TagFilter = com.example.domain.tag.TagFilter.NONE
): List<Any> {
    val headerLogbook = stringResource(R.string.category_logbook)
    val todayLabel = stringResource(R.string.category_today)
    val yesterdayLabel = stringResource(R.string.yesterday)
    val resources = androidx.compose.ui.platform.LocalContext.current.resources
    val showLoggedLabel = stringResource(R.string.all_projects_show_logged)
    val upcomingRepeatingLabel = stringResource(R.string.upcoming_repeating_section)
    return remember(todayGroupedDay, todayNewCount, inboxGhosts, repeatRules, expandedLaterProjects, showLoggedProjects, resources, screen, standardToday, eveningToday, headerLogbook, todayLabel, yesterdayLabel, draggedItemKey, upcomingDays, upcomingMonths, projects, area, displayTasks, isLaterItemsHidden, tag, allTasks, areas, savedTags, searchQuery, headings, pinnedPlaces, tagFilter) {
        // Все экраны перечислены явно (без else): новый экран компилятор заставит указать и здесь
        when (screen) {
            ActiveScreen.TODAY -> {
                val rows = TodayScreen.rows(
                    standardToday, eveningToday, isDragging = draggedItemKey != null,
                    // Фильтр по тегам отбирает и проекты дня, как задачи
                    projects = com.example.domain.lists.TodayList.projects(
                        projects.filter { tagFilter.matches(it, com.example.domain.tag.TagInheritance.Index(projects, areas)) }
                    ),
                    groupedDay = todayGroupedDay, allProjects = projects, areas = areas
                )
                // Новое — плашка «У вас N нових завдань» над списком
                if (todayNewCount > 0) listOf(TodayNewBannerItem(todayNewCount)) + rows else rows
            }
            ActiveScreen.UPCOMING -> {
                // В самом конце — «Повторювані завдання»: шаблоны без следующего повтора (ждут, на паузе), с плашкой
                val waiting = com.example.domain.lists.RepeatingList.waitingTemplates(allTasks, repeatRules)
                val rows = UpcomingScreen.rows(upcomingDays, upcomingMonths)
                if (waiting.isEmpty()) rows else rows + UpcomingRepeatingHeaderItem(upcomingRepeatingLabel) +
                    waiting.map { if (it.item.type == com.example.data.model.Item.TYPE_PROJECT_TEMPLATE) it.item else it }
            }
            // Шаблоны повторяющихся проектов — среди всех задач, не среди проектов
            ActiveScreen.AREA_DETAIL -> AreaScreen.rows(AreaList.content(area?.id, displayTasks, projects, templates = allTasks.map { it.item }, tagFilter = tagFilter, rules = repeatRules, inheritance = com.example.domain.tag.TagInheritance.Index(projects, areas)), isLaterItemsHidden)
            // Длинный раздел — под плашкой «Показать ещё N», как разделы «В любое время»
            ActiveScreen.LOGBOOK -> LogbookScreen.rows(LogbookList.sections(displayTasks, projects), todayLabel, yesterdayLabel) { section ->
                LogbookScreen.folded(
                    section, expandedLaterProjects,
                    { hidden -> resources.getQuantityString(R.plurals.anytime_show_more, hidden, hidden) },
                    resources.getString(R.string.anytime_show_less)
                )
            }
            // Поздние — сразу, после текущих в своих группах; выполненных на экране тега нет
            ActiveScreen.TAG_DETAIL -> TagScreen.rows(
                TagList.content(tag?.title, displayTasks, allTasks, projects, areas, pinnedPlaces, rules = repeatRules)
            )
            // Более поздние — в конце своих частей; переключатель тот же, что у области
            ActiveScreen.PROJECT_DETAIL -> ProjectScreen.rows(displayTasks, headings, draggedItemKey, isLaterItemsHidden, filtered = tagFilter.isActive, rules = repeatRules)
            // Задачи без места — все, вверху без заголовка; в разделе проекта или области — первые три и «Показати ще N»
            ActiveScreen.ANYTIME -> PlaceGroupRows.rows(AnytimeList.groups(displayTasks, projects, areas, pinnedPlaces)) { group ->
                val key = TaskListKeys.LIST_TOGGLE_PREFIX + "more_" + (group.project?.id ?: group.area?.id ?: "none")
                val (shown, hidden) = AnytimeList.visible(
                    group.tasks, loose = group.project == null && group.area == null,
                    expanded = key in expandedLaterProjects, keep = pinnedPlaces.keys
                )
                // Раскрытый раздел сворачивается той же строкой — «Скрыть»
                val collapsible = AnytimeList.collapsible(group.tasks, loose = group.project == null && group.area == null)
                when {
                    hidden > 0 -> group.projectRows + shown + ListToggleItem(key, resources.getQuantityString(R.plurals.anytime_show_more, hidden, hidden))
                    collapsible && key in expandedLaterProjects -> group.projectRows + shown + ListToggleItem(key, resources.getString(R.string.anytime_show_less))
                    else -> group.projectRows + shown
                }
            }
            ActiveScreen.SOMEDAY -> PlaceGroupRows.rows(SomedayList.groups(displayTasks, projects, areas, pinnedPlaces))
            ActiveScreen.SEARCH -> SearchScreen.rows(displayTasks, projects, areas, savedTags, searchQuery, headerLogbook, headings, allTasks)
            // «Входящие» — задачи как есть, под ними внизу — плашка и ушедшие оттуда задачи; у главного экрана списка нет
            ActiveScreen.INBOX -> {
                // Ушедшая задача, что ещё стоит в списке (раскрыта в редакторе — снимком), под плашкой не дублируется:
                // у строки под плашкой тот же ключ, она съедет туда, когда редактор закроется
                val shownIds = displayTasks.mapTo(HashSet()) { it.item.id }
                val ghosts = inboxGhosts.filter { it.item.id !in shownIds }
                if (ghosts.isEmpty()) displayTasks else {
                    // Под задачами «Входящих» плашка стоит после промежутка, как блок проектов под задачами
                    val gap = if (displayTasks.isEmpty()) emptyList() else listOf(TaskListKeys.AREA_PROJECTS_SPACER)
                    // Ушедшие — обычными строками задач: с ними можно всё, что с задачей, пока не нажали «OK»
                    displayTasks + gap + InboxMovedBannerItem(ghosts.size) + ghosts
                }
            }
            ActiveScreen.HOME -> displayTasks
            ActiveScreen.ALL_PROJECTS -> AllProjectsScreen.rows(
                // Шаблоны повторяющихся проектов — среди всех задач, не среди проектов
                AllProjectsList.content(projects, areas, templates = allTasks.map { it.item }, rules = repeatRules), expandedLaterProjects,
                { count -> resources.getQuantityString(R.plurals.all_projects_show_later, count, count) },
                { count -> resources.getQuantityString(R.plurals.all_projects_hide_later, count, count) },
                showLoggedLabel
            )
            // Более поздние проекты без области — как в «Усіх проєктах»: запланированные по дате, повторяющиеся, отложенные
            // — разделами «Плани» (с повторяющимися) и «Колись», как в Things
            ActiveScreen.LATER_PROJECTS -> AllProjectsScreen.laterRows(
                AllProjectsList.content(projects, areas, templates = allTasks.map { it.item }, rules = repeatRules)
                    .groups.firstOrNull { it.area == null }?.later.orEmpty(),
                resources.getString(R.string.category_upcoming),
                resources.getString(R.string.category_someday)
            )
            // Завершённые проекты — разделами, как «Журнал»
            ActiveScreen.LOGGED_PROJECTS -> LogbookScreen.rows(LogbookList.sections(emptyList(), projects), todayLabel, yesterdayLabel)
            // Шаблоны повтора: без проекта — вверху, остальные — под проектом или областью
            ActiveScreen.REPEATING -> PlaceGroupRows.rows(
                com.example.domain.lists.RepeatingList.groups(displayTasks, repeatRules, projects, areas, allTasks.map { it.item })
            ) { group ->
                // Задачи и проекты группы — одним списком по дате (RepeatingList.rows)
                com.example.domain.lists.RepeatingList.rows(group, repeatRules)
            }
        }
    }
}



/**
 * Предоставляет реализацию `NestedScrollConnection` для жеста "тяни-для-поиска" (Pull-To-Search).
 */
@Composable
fun rememberPullToSearchConnection(
    coroutineScope: CoroutineScope,
    pullOffset: Animatable<Float, *>,
    lazyListState: LazyListState,
    thresholdPx: Float,
    maxOffsetPx: Float,
    onSearchClick: () -> Unit
): NestedScrollConnection {
    return remember(coroutineScope, pullOffset, lazyListState, thresholdPx, maxOffsetPx) {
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
                    val triggered = currentOffset >= thresholdPx
                    if (triggered) {
                        onSearchClick()
                    }
                    pullOffset.animateTo(0f, spring())
                    return available
                }
                return super.onPreFling(available)
            }
        }
    }
}


/**
 * События пользовательского интерфейса для CategoryListPanel.
 */
sealed interface ThingsCategoryListEvent {
    /** Фильтр списка по тегам — выбор в окне «Теги» или «✕» на полосе фильтра */
    data class SetTagFilter(val filter: com.example.domain.tag.TagFilter) : ThingsCategoryListEvent
    data class ToggleTask(val task: ItemWithChecklist) : ThingsCategoryListEvent
    /** Отметка из открытого редактора — вместе с ещё не сохранёнными правками полей */
    data class ToggleEditedTask(val task: ItemWithChecklist, val fields: TaskEditorFields, val checklist: List<ChecklistItem>) : ThingsCategoryListEvent
    data class ClickTask(val task: ItemWithChecklist) : ThingsCategoryListEvent
    data class ClickProject(val project: Item) : ThingsCategoryListEvent
    data class ClickArea(val area: Area) : ThingsCategoryListEvent
    /** Найденный поиском подзаголовок: в его проект, к нему — как к найденной задаче */
    data class OpenHeading(val heading: Item) : ThingsCategoryListEvent
    data class ChangeInlineExpandedTaskId(val taskId: String?) : ThingsCategoryListEvent
    /** Плашка «Без проєкту» под раскрытой задачей: открыть окно «Перемістити» */
    object RequestMoveDialog : ThingsCategoryListEvent
    /** «OK» на плашке «Входящих»: ушедшие задачи больше там не показываются */
    object DismissInboxMoved : ThingsCategoryListEvent
    /** «Все проекты»: плашка «Показати завершені проєкти» — на экран «Завершені проєкти» */
    object OpenLoggedProjects : ThingsCategoryListEvent
    // sourceBounds — круг индикатора оттяжки в координатах корня, из него вырастает Quick Find
    data class ClickSearch(val sourceBounds: Rect? = null) : ThingsCategoryListEvent
    object ClickBack : ThingsCategoryListEvent
    // Экран поиска: изменение запроса и переход к найденному тегу
    data class ChangeSearchQuery(val query: String) : ThingsCategoryListEvent
    data class ClickTag(val tag: Tag) : ThingsCategoryListEvent
    
    // События изменения/сохранения задачи из инлайн-редактора
    data class CreateTag(val title: String, val parentId: String?) : ThingsCategoryListEvent
    data class DeleteTag(val tag: Tag) : ThingsCategoryListEvent
    data class UpdateTag(val tag: Tag) : ThingsCategoryListEvent
    data class UpdateTagsOrder(val tags: List<Tag>) : ThingsCategoryListEvent
    
    // Сохранение задачи
    data class SaveTask(
        val taskWrapper: ItemWithChecklist,
        val title: String,
        val notes: String,
        val section: TaskSection,
        val isTonight: Boolean,
        val startDate: Long?,
        val dueDate: Long?,
        val tags: List<String>,
        val projectId: String?,
        val priority: Int,
        val checklist: List<ChecklistItem>,
        // Напоминание — время дня в минутах; передаётся всегда явно, иначе сохранение стирало бы его
        val reminderTime: Int?
    ) : ThingsCategoryListEvent
    
    // Удаление, дублирование
    data class DeleteTask(val taskWrapper: ItemWithChecklist) : ThingsCategoryListEvent
    data class DuplicateTask(val taskWrapper: ItemWithChecklist) : ThingsCategoryListEvent
    data class ConvertTaskToProject(val taskWrapper: ItemWithChecklist) : ThingsCategoryListEvent
    /** Отменить задачу или вернуть отменённую */
    data class ToggleTaskCancel(val taskId: String) : ThingsCategoryListEvent
    /** Действие с шаблоном повтора из его редактора */
    data class RepeatTemplateAction(val templateId: String, val action: RepeatAction) : ThingsCategoryListEvent
    /**
     * Перенести ближайший повтор шаблона на день появления [appearOn] (начало дня, мс): регулярный — исключением
     * или новым правилом ([updateRule]), «после выполнения» — просто перенос
     */
    data class MoveRepeat(val templateId: String, val appearOn: Long, val updateRule: Boolean) : ThingsCategoryListEvent
    /** Повторяющуюся задачу перенесли из её редактора на день [day] — панель спросит, как переносить */
    data class RequestRepeatMove(val templateId: String, val day: Long) : ThingsCategoryListEvent
    /** Шаблоны повтора, выбранные в режиме выбора: пауза, возобновить или остановить все сразу */
    data class BatchRepeatAction(val templateIds: List<String>, val action: RepeatAction) : ThingsCategoryListEvent
    /** Копия повторяющейся задачи: перейти к её шаблону */
    data class OpenRepeatTemplate(val templateId: String) : ThingsCategoryListEvent
    /** Новое правило шаблона и напоминание его копий */
    data class UpdateRepeatRule(
        val templateId: String,
        val rule: com.example.domain.repeat.RepeatRule,
        val reminderTime: Int?
    ) : ThingsCategoryListEvent
    /** Сделать задачу повторяющейся: она становится шаблоном с правилом [rule], напоминание копий — [reminderTime] */
    data class MakeRepeating(
        val taskId: String,
        val rule: com.example.domain.repeat.RepeatRule,
        val reminderTime: Int?
    ) : ThingsCategoryListEvent
    data class MoveTask(
        val taskWrapper: ItemWithChecklist,
        val projectId: String?,
        val areaId: String?,
        val moveToInbox: Boolean,
        // Подзаголовок проекта — если в поиске окна «Переместить» выбрали найденный подзаголовок
        val headingId: String? = null
    ) : ThingsCategoryListEvent
    /** «Новый проект „…“» в окне «Переместить»: проект с этим названием, задача — в него */
    data class MoveTaskToNewProject(val taskWrapper: ItemWithChecklist, val title: String) : ThingsCategoryListEvent
    data class ReorderTasks(val items: List<Item>) : ThingsCategoryListEvent
    // Удаление проекта и области
    data class DeleteProject(val project: Item) : ThingsCategoryListEvent
    /** Правка проекта: заметки, «Когда», дедлайн, теги, область. */
    data class EditProject(val project: Item, val edit: ProjectEdit) : ThingsCategoryListEvent
    /** Новое название области */
    data class RenameArea(val area: Area, val title: String) : ThingsCategoryListEvent
    /** [cancelOpenTasks] — открытые задачи проекта отменяются, а не выполняются («Позначити скасованими») */
    data class CompleteProject(val project: Item, val cancelOpenTasks: Boolean = false) : ThingsCategoryListEvent
    data class DuplicateProject(val project: Item) : ThingsCategoryListEvent
    /** Выбранные проекты («Пізніші проєкти»): удалить или дублировать, оставаясь на экране списка */
    data class DeleteProjects(val projects: List<Item>) : ThingsCategoryListEvent
    data class DuplicateProjects(val projects: List<Item>) : ThingsCategoryListEvent
    data class DeleteArea(val area: Area) : ThingsCategoryListEvent
    /** Теги области — названия в порядке выбора */
    data class SetAreaTags(val area: Area, val titles: List<String>) : ThingsCategoryListEvent
    /** «Новий проєкт» в меню области: проект в ней, сразу открыт с полем названия */
    data class NewProjectInArea(val area: Area) : ThingsCategoryListEvent
    /** «Вставити» в меню области: по задаче на каждую строку текста */
    data class PasteTasksToArea(val area: Area, val titles: List<String>) : ThingsCategoryListEvent

    // Заголовки проекта
    data class SaveHeading(val heading: Item) : ThingsCategoryListEvent
    /** Новый пустой подзаголовок в конце проекта */
    data class AddHeading(val headingId: String, val projectId: String, val headings: List<Item>) : ThingsCategoryListEvent
    data class RenameHeading(val heading: Item, val title: String) : ThingsCategoryListEvent
    data class DeleteHeading(val heading: Item) : ThingsCategoryListEvent
    /** Новый заголовок без названия: удалить его, вернув [tasksBack] в группу выше */
    /** Пустой новый подзаголовок: удалить, а его задачи [tasks] вернуть в группу [groupAboveId] */
    data class DiscardHeading(val heading: Item, val tasks: List<Item>, val groupAboveId: String?) : ThingsCategoryListEvent
    data class ArchiveHeading(val heading: Item) : ThingsCategoryListEvent
    data class ReorderHeadings(val headings: List<Item>) : ThingsCategoryListEvent

    // Добавление перетаскиванием кнопки «+»
    /** «+», брошенный в список: где ([place], [spot]) и перед какой задачей списка экрана ([insertIndex]) */
    data class CreateTaskAt(
        val taskId: String,
        val place: NewTaskPlace,
        val spot: DropSpot,
        val insertIndex: Int,
        val listTasks: List<Item>
    ) : ThingsCategoryListEvent
    /** «+», брошенный у левого края проекта: новый подзаголовок на месте [index], под ним — [movedTasks] */
    data class InsertHeadingAt(
        val headingId: String,
        val projectId: String,
        val headings: List<Item>,
        val index: Int,
        val movedTasks: List<Item>
    ) : ThingsCategoryListEvent

    // Свайп-события (для вызова мультиселекции и When/календаря)
    data class SwipeTaskLeft(val task: ItemWithChecklist) : ThingsCategoryListEvent
    /** growFromOffset — смещение строки от центра экрана: из него вырастает диалог When */
    data class SwipeTaskRight(
        val task: ItemWithChecklist,
        val growFromOffset: androidx.compose.ui.geometry.Offset? = null
    ) : ThingsCategoryListEvent

    // Мультивыбор и пакетные операции
    data class EnterSelectionMode(val initialTaskId: String?) : ThingsCategoryListEvent
    data class ToggleTaskSelection(val taskId: String) : ThingsCategoryListEvent
    data class SetTaskSelected(val taskId: String, val selected: Boolean) : ThingsCategoryListEvent
    object SelectAllTasks : ThingsCategoryListEvent
    object DeselectAllTasks : ThingsCategoryListEvent
    object ExitSelectionMode : ThingsCategoryListEvent
    /** [cancelOpenTasks] — открытые задачи выбранных проектов отменяются, а не выполняются («Позначити скасованими») */
    data class BatchCompleteTasks(val completed: Boolean, val cancelOpenTasks: Boolean = false) : ThingsCategoryListEvent
    object BatchDeleteTasks : ThingsCategoryListEvent
    object BatchDuplicateTasks : ThingsCategoryListEvent
    data class BatchScheduleTasks(val startDate: Long?, val isTonight: Boolean, val section: TaskSection) : ThingsCategoryListEvent
    data class BatchMoveTasks(val projectId: String?, val areaId: String?, val moveToInbox: Boolean, val headingId: String? = null) : ThingsCategoryListEvent
    /** То же для выбранных задач */
    data class BatchMoveTasksToNewProject(val title: String) : ThingsCategoryListEvent
    data class BatchSetTags(val tags: List<String>) : ThingsCategoryListEvent
    data class BatchSetDeadline(val deadline: Long?) : ThingsCategoryListEvent
}

/**
 * Место новой задачи на экране [screen] — для «+» и «+», брошенного в список. Какие поля получит задача
 * в этом месте, решает домен ([com.example.domain.edits.NewTasks]).
 */
fun newTaskPlace(screen: ActiveScreen, projectId: String?, areaId: String?, tagTitle: String?): NewTaskPlace = when (screen) {
    ActiveScreen.TODAY -> NewTaskPlace.Today
    ActiveScreen.UPCOMING -> NewTaskPlace.Upcoming(null)
    ActiveScreen.ANYTIME -> NewTaskPlace.Anytime
    ActiveScreen.SOMEDAY -> NewTaskPlace.Someday
    ActiveScreen.PROJECT_DETAIL -> projectId?.let { NewTaskPlace.Project(it) } ?: NewTaskPlace.Inbox
    ActiveScreen.AREA_DETAIL -> areaId?.let { NewTaskPlace.Area(it) } ?: NewTaskPlace.Anytime
    ActiveScreen.TAG_DETAIL -> NewTaskPlace.Tag(tagTitle.orEmpty())
    ActiveScreen.INBOX, ActiveScreen.LOGBOOK, ActiveScreen.SEARCH, ActiveScreen.HOME,
    ActiveScreen.ALL_PROJECTS, ActiveScreen.LOGGED_PROJECTS, ActiveScreen.LATER_PROJECTS, ActiveScreen.REPEATING -> NewTaskPlace.Inbox
}

/** Действия с шаблоном повтора, как в Things */
enum class RepeatAction { EDIT, NEXT_COPY, PREVIOUS_COPY, PAUSE, RESUME, STOP, COMPLETE_EARLY }
