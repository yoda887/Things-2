package com.example.domain.lists

import com.example.data.model.Area
import com.example.data.model.DayBounds
import com.example.data.model.Item
import com.example.data.model.ItemWithChecklist
import com.example.data.model.RecurrenceRule
import com.example.domain.tag.TagInheritance

/**
 * Тег: открытые задачи и проекты с тегом — по месту, как на главном экране ([PlaceGroups]): сначала без
 * проекта и области, потом под своим проектом или областью. Более поздние (старт после сегодня или
 * «Когда-нибудь») — в тех же группах, после текущих, по дню; шаблоны, что ждут или на паузе, — после них, перед
 * отложенными; без плашки. Выполненных на экране тега нет. Тег может быть и унаследованным — от проекта или
 * области ([com.example.domain.tag.TagInheritance]).
 * Закреплено тестами TagScreenTest.
 */
object TagList {

    /** Тег у задачи или проекта — свой или унаследованный от проекта и области ([inheritance]). */
    fun hasTag(item: Item, tag: String, inheritance: TagInheritance.Index = TagInheritance.NONE): Boolean =
        inheritance.has(item, tag)

    /** Задача списка экрана: открытая, не удалённая задача с тегом — и шаблон повторяющейся задачи (копии — задачи). */
    fun isActiveTask(item: Item, tag: String, inheritance: TagInheritance.Index = TagInheritance.NONE): Boolean =
        (item.type == Item.TYPE_TASK || RepeatingList.includes(item)) && !item.trashed && !ListRules.isClosed(item) &&
            hasTag(item, tag, inheritance)

    data class Content(
        val projects: List<Item>,
        val active: List<ItemWithChecklist>,
        /** Для [groups]: текущие и поздние задачи и проекты, все проекты и области, закреплённые места */
        private val currentTasks: List<ItemWithChecklist> = emptyList(),
        private val laterTasks: List<ItemWithChecklist> = emptyList(),
        private val currentProjects: List<Item> = emptyList(),
        private val laterProjects: List<Item> = emptyList(),
        private val allProjects: List<Item> = emptyList(),
        private val areas: List<Area> = emptyList(),
        private val pinned: Map<String, PlaceGroups.Place> = emptyMap()
    ) {
        val isEmpty: Boolean get() = projects.isEmpty() && active.isEmpty()

        /**
         * Группы экрана: текущие, а поздние — в тех же группах своего проекта или области, после текущих (один
         * заголовок на проект или область, не второй такой же).
         */
        fun groups(): List<PlaceGroups.Group> {
            val tasks = currentTasks + laterTasks
            val rows = currentProjects + laterProjects
            // Порядок списка — свой (текущие, затем поздние по дню), не порядок базы: задача в редакторе остаётся на
            // своём месте в нём. По порядку базы копия повтора с малым sortOrder прыгала в начало группы
            return mergeRepeatCopies(
                PlaceGroups.group(
                    tasks, allProjects, areas, projectRows = rows, areaHeaderOnlyWithOwnItems = true, pinned = pinned,
                    pinnedInBaseOrder = false
                )
            )
        }
    }

    /**
     * Копии одного повторяющегося проекта (текущая и поздняя следующая) — под одним заголовком,
     * первым: для человека это один проект, а не два подзаголовка с одним и тем же названием.
     */
    private fun mergeRepeatCopies(groups: List<PlaceGroups.Group>): List<PlaceGroups.Group> {
        fun familyOf(group: PlaceGroups.Group) = group.project?.let { "project:" + (it.repeatTemplateId ?: it.id) }
        val merged = LinkedHashMap<Any, PlaceGroups.Group>()
        groups.forEachIndexed { index, group ->
            val key: Any = familyOf(group) ?: index
            val first = merged[key]
            merged[key] = if (first == null) group
            else first.copy(tasks = first.tasks + group.tasks, projectRows = first.projectRows + group.projectRows)
        }
        return merged.values.toList()
    }

    /**
     * Поздняя задача или проект: старт после сегодня или «Когда-нибудь». Шаблон повтора — по дню следующего
     * повтора ([RepeatingList.dayOf]), как его копии: шаблон на 2 ноября и копия на 2 ноября — оба поздние
     */
    fun isLater(item: Item, bounds: DayBounds, rules: Map<String, RecurrenceRule> = emptyMap()): Boolean =
        if (RepeatingList.includes(item) || RepeatingList.includesProject(item)) {
            RepeatingList.dayOf(item, rules)?.let { it > bounds.endOfToday } ?: false
        } else item.start == Item.START_SOMEDAY || bounds.isUpcoming(item)

    /** День поздней задачи для порядка: шаблон — по следующему повтору, «Когда-нибудь» — в конце */
    private fun laterDay(item: Item, rules: Map<String, RecurrenceRule>): Long =
        if (item.start == Item.START_SOMEDAY) Long.MAX_VALUE else RepeatingList.dayOf(item, rules) ?: Long.MAX_VALUE

    /**
     * @param tasks задачи списка экрана (из ViewModel). Тег у них не перепроверяется: раскрытая
     * в редакторе задача остаётся на месте, даже если тег с неё только что сняли
     * @param allTasks все задачи — из них берутся шаблоны повторяющихся проектов с тегом
     * @param pinned место задачи в открытом редакторе — она стоит там до закрытия ([PlaceGroups.group])
     */
    fun content(
        tag: String?,
        tasks: List<ItemWithChecklist>,
        allTasks: List<ItemWithChecklist>,
        projects: List<Item>,
        areas: List<Area> = emptyList(),
        pinned: Map<String, PlaceGroups.Place> = emptyMap(),
        bounds: DayBounds = DayBounds.now(),
        // Правила повтора: по ним день шаблона — текущий он или поздний
        rules: Map<String, RecurrenceRule> = emptyMap()
    ): Content {
        val title = tag.orEmpty()
        // Проект с тегом — и проект области с этим тегом
        val inheritance = TagInheritance.Index(projects, areas)
        // Проекты с тегом — и шаблоны повторяющихся проектов (их нет среди проектов, они среди всех задач)
        val projectTemplates = allTasks.map { it.item }.filter { RepeatingList.includesProject(it) && hasTag(it, title, inheritance) }
        val taggedProjects = projects.filter { ListRules.isOpenProject(it) && hasTag(it, title, inheritance) } +
            projectTemplates.filter { template -> projects.none { it.id == template.id } }
        val active = tasks.filter { !it.item.trashed && !ListRules.isClosed(it.item) }
        // Задача в открытом редакторе — на месте: в той части (текущие или поздние), где была, когда раскрылась, —
        // даже если ей только что поставили позднюю дату или убрали её. Поздняя при раскрытии остаётся среди
        // поздних: иначе она переезжала к текущим, выше по списку, и редактор уходил за край экрана
        fun waiting(item: Item) = RepeatingList.isWaitingTemplate(item, rules)
        fun isCurrent(item: Item): Boolean {
            val pin = pinned[item.id] ?: return !isLater(item, bounds, rules)
            return pin.later != true
        }
        val (currentAll, laterUnsorted) = active.partition { isCurrent(it.item) }
        val (waitingTasks, current) = currentAll.partition { it.item.id !in pinned && waiting(it.item) }
        // Поздние — по дню, как в «Планах»: копия на 2 ноября перед шаблоном на 9-е (порядок внутри дня — прежний);
        // шаблоны, что ждут или на паузе, — после них, перед отложенными
        val (laterSomeday, laterDated) = laterUnsorted.sortedBy { laterDay(it.item, rules) }.partition { it.item.start == Item.START_SOMEDAY }
        val later = laterDated + waitingTasks + laterSomeday
        val (currentProjectsAll, laterProjectsUnsorted) = taggedProjects.partition { !isLater(it, bounds, rules) }
        val (waitingProjects, currentProjects) = currentProjectsAll.partition { waiting(it) }
        val (somedayProjects, datedProjects) = laterProjectsUnsorted.sortedBy { laterDay(it, rules) }.partition { it.start == Item.START_SOMEDAY }
        val laterProjects = datedProjects + waitingProjects + somedayProjects
        return Content(
            projects = taggedProjects,
            active = active,
            currentTasks = current,
            laterTasks = later,
            currentProjects = currentProjects,
            laterProjects = laterProjects,
            allProjects = projects,
            areas = areas,
            pinned = pinned
        )
    }
}
