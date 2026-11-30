package com.example.ui.screens.home.components

import com.example.domain.lists.TagList
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Правила экрана тега: какие задачи и проекты на нём и в каком порядке. */
class TagScreenTest {

    private fun task(
        id: String, tags: String = "work", status: Int = Item.STATUS_OPEN, trashed: Boolean = false, stop: Long? = null,
        projectId: String? = null, areaId: String? = null
    ) = ItemWithChecklist(
        Item(id = id, title = id, cachedTags = tags, status = status, trashed = trashed, stopDate = stop, projectId = projectId, areaId = areaId)
    )

    private fun project(id: String, tags: String = "work", status: Int = Item.STATUS_OPEN, areaId: String? = null) =
        Item(id = id, type = Item.TYPE_PROJECT, title = id, cachedTags = tags, status = status, areaId = areaId)

    private fun ids(rows: List<Any>) = rows.map {
        when (it) {
            is ItemWithChecklist -> it.item.id
            is Item -> "project:${it.id}"
            is SearchSectionHeaderItem -> "header:${it.title}"
            is ListToggleItem -> "toggle:${it.key}"
            else -> it.toString()
        }
    }

    @Test
    fun isActiveTask() {
        assertTrue(TagList.isActiveTask(task("a").item, "work"))
        assertFalse(TagList.isActiveTask(task("b", tags = "home").item, "work"))
        assertFalse(TagList.isActiveTask(task("c", status = Item.STATUS_COMPLETED).item, "work"))
        assertFalse(TagList.isActiveTask(task("d", status = Item.STATUS_CANCELLED).item, "work"))
        assertFalse(TagList.isActiveTask(task("e", trashed = true).item, "work"))
        assertFalse(TagList.isActiveTask(project("p").copy(), "work"))
    }

    @Test
    fun rows_openTasks_spacer_openProjects_noCompleted() {
        val open = task("open")
        val oldDone = task("old", status = Item.STATUS_COMPLETED, stop = 100)
        val newCancelled = task("new", status = Item.STATUS_CANCELLED, stop = 200)
        val otherTagDone = task("other", tags = "home", status = Item.STATUS_COMPLETED, stop = 300)
        val trashedDone = task("trash", status = Item.STATUS_COMPLETED, trashed = true, stop = 400)
        val content = TagList.content(
            "work",
            tasks = listOf(open),
            allTasks = listOf(open, oldDone, newCancelled, otherTagDone, trashedDone),
            projects = listOf(project("p"), project("done", status = Item.STATUS_COMPLETED), project("home", tags = "home"))
        )
        // Выполненных и отменённых на экране тега нет, плашки тоже
        assertEquals(listOf("open", TaskListKeys.AREA_PROJECTS_SPACER, "project:p"), ids(TagScreen.rows(content)))
        // Только выполненные с тегом — экран пуст
        assertTrue(TagList.content("work", emptyList(), listOf(oldDone, newCancelled), emptyList()).isEmpty)
    }

    @Test
    fun later_shownRightAway_afterCurrent_noToggles() {
        val bounds = com.example.data.model.DayBounds.now()
        val tomorrow = bounds.endOfToday + 3_600_000L
        val now = task("now")
        val planned = ItemWithChecklist(Item(id = "planned", title = "planned", cachedTags = "work", startDate = tomorrow))
        val someday = ItemWithChecklist(Item(id = "someday", title = "someday", cachedTags = "work", start = Item.START_SOMEDAY))
        val done = task("done", status = Item.STATUS_COMPLETED, stop = 5)
        val laterProject = project("lp").copy(start = Item.START_SOMEDAY)
        val content = TagList.content(
            "work", tasks = listOf(now, planned, someday), allTasks = listOf(now, planned, someday, done),
            projects = listOf(laterProject), bounds = bounds
        )
        // Поздние — сразу, в тех же группах после текущих (без второго заголовка); выполненной нет
        assertEquals(
            listOf("now", "planned", "someday", TaskListKeys.AREA_PROJECTS_SPACER, "project:lp"),
            ids(TagScreen.rows(content))
        )
        // Задача в открытом редакторе — на месте, даже с поздней датой
        val pinned = TagList.content(
            "work", tasks = listOf(planned), allTasks = listOf(planned), projects = emptyList(),
            pinned = mapOf("planned" to com.example.domain.lists.PlaceGroups.Place(null, null)), bounds = bounds
        )
        assertEquals(listOf("planned"), ids(TagScreen.rows(pinned)))
    }

    @Test
    fun noSpacerWithoutOpenTasks_andEmpty() {
        val onlyProject = TagList.content("work", emptyList(), emptyList(), listOf(project("p")))
        assertEquals(listOf("project:p"), ids(TagScreen.rows(onlyProject)))
        assertTrue(TagList.content("work", emptyList(), listOf(task("x", tags = "home")), emptyList()).isEmpty)
    }

    @Test
    fun rows_groupedByPlace_likeHome() {
        val area = com.example.data.model.Area(id = "a", title = "Area")
        val inArea = project("pa", tags = "home", areaId = "a")
        val taggedInArea = project("tagged", areaId = "a")
        val looseProject = project("loose", tags = "home")
        val content = TagList.content(
            "work",
            tasks = listOf(task("t1"), task("t2", projectId = "pa"), task("t3", areaId = "a"), task("t4", projectId = "loose")),
            allTasks = emptyList(),
            projects = listOf(looseProject, inArea, taggedInArea),
            areas = listOf(area)
        )
        assertEquals(
            listOf(
                "t1",
                "header:loose", "t4",
                "header:Area", "t3", "project:tagged",
                "header:pa", "t2"
            ),
            ids(TagScreen.rows(content))
        )
    }

    @Test
    fun pinnedLaterTask_staysAmongLater_notMovedUpToCurrent() {
        val bounds = com.example.data.model.DayBounds.now()
        val now = task("now")
        // Запланирована на послезавтра — поздняя
        val friday = ItemWithChecklist(Item(id = "friday", title = "friday", cachedTags = "work", startDate = bounds.endOfToday + 2 * 86_400_000L))
        val after = task("after")
        val open = listOf(now, friday, after)
        fun rows(pinned: Map<String, com.example.domain.lists.PlaceGroups.Place>) = ids(
            TagScreen.rows(TagList.content("work", tasks = open, allTasks = open, projects = emptyList(), pinned = pinned, bounds = bounds))
        )
        assertEquals(listOf("now", "after", "friday"), rows(emptyMap()))
        // Раскрыли позднюю — она там же, среди поздних, а не выше, среди текущих
        assertEquals(listOf("now", "after", "friday"), rows(mapOf("friday" to com.example.domain.lists.PlaceGroups.Place(null, null, later = true))))
    }

    @Test
    fun pinnedLaterCopy_withSmallSortOrder_staysInPlaceInItsArea() {
        val bounds = com.example.data.model.DayBounds.now()
        val area = com.example.data.model.Area(id = "a", title = "Area")
        val current = task("current", areaId = "a").let { it.copy(item = it.item.copy(sortOrder = 5)) }
        // Поздняя копия с малым sortOrder: по порядку базы она встала бы первой в группе
        val later = ItemWithChecklist(
            Item(id = "later", title = "later", cachedTags = "work", areaId = "a", sortOrder = -10,
                startDate = bounds.endOfToday + 86_400_000L)
        )
        fun rows(pinned: Map<String, com.example.domain.lists.PlaceGroups.Place>) = ids(
            TagScreen.rows(
                TagList.content("work", tasks = listOf(current, later), allTasks = emptyList(), projects = emptyList(),
                    areas = listOf(area), pinned = pinned, bounds = bounds)
            )
        )
        assertEquals(listOf("header:Area", "current", "later"), rows(emptyMap()))
        assertEquals(
            listOf("header:Area", "current", "later"),
            rows(mapOf("later" to com.example.domain.lists.PlaceGroups.Place(null, "a", later = true)))
        )
    }

    @Test
    fun pinnedTask_staysInItsGroup() {
        val moved = task("m", projectId = "p")
        val content = TagList.content(
            "work", tasks = listOf(moved), allTasks = emptyList(), projects = listOf(project("p", tags = "home")),
            pinned = mapOf("m" to com.example.domain.lists.PlaceGroups.Place(null, null))
        )
        assertEquals(listOf("m"), ids(TagScreen.rows(content)))
    }

    @Test
    fun repeatingTemplatesAndCopies_onTagScreen() {
        val template = Item(id = "tpl", type = Item.TYPE_TEMPLATE, title = "tpl", cachedTags = "work")
        val part = Item(id = "part", type = Item.TYPE_TEMPLATE, title = "part", cachedTags = "work", repeatTemplateId = "ptpl")
        val copy = Item(id = "copy", title = "copy", cachedTags = "work", repeatTemplateId = "tpl")
        assertTrue(TagList.isActiveTask(template, "work"))
        assertTrue(TagList.isActiveTask(copy, "work"))
        assertFalse(TagList.isActiveTask(part, "work"))

        val projectTemplate = Item(id = "ptpl", type = Item.TYPE_PROJECT_TEMPLATE, title = "ptpl", cachedTags = "work")
        val content = TagList.content(
            "work",
            tasks = listOf(ItemWithChecklist(template), ItemWithChecklist(copy)),
            allTasks = listOf(ItemWithChecklist(projectTemplate), ItemWithChecklist(template)),
            projects = emptyList()
        )
        // Шаблон без правила (ждёт) — в конце группы, после копии
        assertEquals(listOf("copy", "tpl", TaskListKeys.AREA_PROJECTS_SPACER, "project:ptpl"), ids(TagScreen.rows(content)))
    }

    @Test
    fun later_sameProjectOneHeader() {
        val p = Item(id = "p", type = Item.TYPE_PROJECT, title = "P")
        val tomorrow = com.example.data.model.DayBounds.now().endOfToday + 1
        val now = task("now", projectId = "p")
        val later = ItemWithChecklist(Item(id = "later", title = "later", cachedTags = "work", projectId = "p", start = Item.START_ANYTIME, startDate = tomorrow))
        val done = task("done", status = Item.STATUS_COMPLETED, stop = 1L, projectId = "p")
        val content = TagList.content("work", listOf(now, later), listOf(now, later, done), listOf(p))
        assertEquals(listOf("header:P", "now", "later"), ids(TagScreen.rows(content)))
    }

    @Test
    fun repeatTemplate_laterByNextDay_likeItsCopies_laterSortedByDay() {
        val bounds = com.example.data.model.DayBounds.now()
        val day = 86_400_000L
        val template = ItemWithChecklist(Item(id = "tpl", title = "tpl", type = Item.TYPE_TEMPLATE, cachedTags = "work", start = Item.START_ANYTIME))
        val todayTemplate = ItemWithChecklist(Item(id = "tplNow", title = "tplNow", type = Item.TYPE_TEMPLATE, cachedTags = "work", start = Item.START_ANYTIME))
        val copy = ItemWithChecklist(Item(id = "copy", title = "copy", cachedTags = "work", repeatTemplateId = "tpl", start = Item.START_ANYTIME, startDate = bounds.endOfToday + 1 + day))
        val rules = mapOf(
            "tpl" to com.example.data.model.RecurrenceRule(templateId = "tpl", rrule = "", nextGenerationDate = bounds.endOfToday + 1 + 3 * day),
            "tplNow" to com.example.data.model.RecurrenceRule(templateId = "tplNow", rrule = "", nextGenerationDate = bounds.endOfToday - 1000)
        )
        val tasks = listOf(template, todayTemplate, copy)
        val content = TagList.content("work", tasks, tasks, emptyList(), bounds = bounds, rules = rules)
        // Шаблон на послезавтра+ — поздний, как и его копия: после текущих, копия раньше — выше
        assertEquals(listOf("tplNow", "copy", "tpl"), ids(TagScreen.rows(content)))
    }

    @Test
    fun waitingAndPausedTemplates_endOfGroup_beforeSomeday() {
        val bounds = com.example.data.model.DayBounds.now()
        val tomorrow = bounds.endOfToday + 1
        val now = task("now")
        val planned = ItemWithChecklist(Item(id = "planned", title = "planned", cachedTags = "work", startDate = tomorrow))
        val someday = ItemWithChecklist(Item(id = "someday", title = "someday", cachedTags = "work", start = Item.START_SOMEDAY))
        val waiting = ItemWithChecklist(Item(id = "waiting", title = "waiting", type = Item.TYPE_TEMPLATE, cachedTags = "work", start = Item.START_ANYTIME))
        val paused = ItemWithChecklist(Item(id = "paused", title = "paused", type = Item.TYPE_TEMPLATE, cachedTags = "work", start = Item.START_ANYTIME))
        val rules = mapOf(
            // «После выполнения» ждёт отметки копии — следующего повтора нет
            "waiting" to com.example.data.model.RecurrenceRule(templateId = "waiting", rrule = "", nextGenerationDate = 0L),
            // На паузе — дата есть, но правило не действует
            "paused" to com.example.data.model.RecurrenceRule(templateId = "paused", rrule = "", nextGenerationDate = tomorrow, isActive = false)
        )
        val tasks = listOf(waiting, someday, now, paused, planned)
        val content = TagList.content("work", tasks, tasks, emptyList(), bounds = bounds, rules = rules)
        assertEquals(listOf("now", "planned", "waiting", "paused", "someday"), ids(TagScreen.rows(content)))
    }

    @Test
    fun repeatingProjectCopies_oneHeader() {
        val tomorrow = com.example.data.model.DayBounds.now().endOfToday + 1
        val now = project("cur").copy(title = "Weekly", repeatTemplateId = "pt", cachedTags = "")
        val next = project("next").copy(title = "Weekly", repeatTemplateId = "pt", cachedTags = "", startDate = tomorrow)
        val open = task("a", projectId = "cur")
        val later = ItemWithChecklist(Item(id = "c", title = "c", cachedTags = "work", projectId = "next", start = Item.START_ANYTIME, startDate = tomorrow))
        val content = TagList.content("work", listOf(open, later), listOf(open, later), listOf(now, next))
        // Текущая и поздняя следующая копии — под одним заголовком
        assertEquals(listOf("header:Weekly", "a", "c"), ids(TagScreen.rows(content)))
    }
}
