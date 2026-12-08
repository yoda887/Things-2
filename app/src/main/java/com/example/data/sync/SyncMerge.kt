package com.example.data.sync

import com.example.domain.tag.TagTitles

/**
 * Слияние состояний двух устройств — без базы и сети, закреплено тестами SyncMergeTest.
 *
 * Запись таблицы — набор полей ([SyncRow.values]) с временем последнего изменения ([SyncRow.updatedAt]); удаление
 * насовсем — запись журнала ([SyncDeletionMark]). По каждому ключу «таблица + id» побеждает самое позднее событие:
 * правка или удаление. При равном времени правка этого устройства остаётся (результат один и тот же с обеих сторон,
 * когда они обменяются).
 *
 * Запись, которую с прошлого обмена правили на обоих устройствах, сливается по полям относительно общего
 * состояния прошлого обмена ([merge] base): поле, изменённое только на одном устройстве, берётся оттуда; изменённое
 * на обоих по-разному — с той стороны, где запись правили позже. Так правки разных полей одной задачи (название на
 * телефоне, дата на компьютере) не перебивают друг друга. Строка тегов задачи и счётчики её чек-листа, изменённые на
 * обоих, не выбираются, а пересчитываются по слитым связям и пунктам — чтобы сходились с ними.
 * Без общего состояния прошлого обмена (первый обмен устройства) — целиком побеждает более поздняя запись.
 *
 * Строка тегов задачи и области хранит названия. Если тег с прошлого обмена переименовали или удалили на одном
 * устройстве, а на другом его прежнее название успели поставить задаче или области, название в строке идёт вслед
 * за тегом ([followTagRenames]) — иначе у области осталось бы название, которого нет в справочнике, а у задачи оно
 * при запуске завелось бы заново отдельным тегом.
 */
object SyncMerge {

    /** Ключ записи: таблица и id (у связей задача–тег — «itemId|tagId») */
    data class Key(val table: String, val id: String)

    data class SyncRow(val key: Key, val updatedAt: Long, val values: Map<String, Any?>)
    data class SyncDeletionMark(val key: Key, val deletedAt: Long)

    /** Состояние устройства или общего файла: живые записи, журнал удалений и метка отката к резервной копии */
    data class State(
        val rows: Map<Key, SyncRow>,
        val deletions: Map<Key, SyncDeletionMark>,
        /** Время последнего отката к резервной копии: события других устройств до этой отметки уступают копии */
        val restoredAt: Long? = null
    ) {
        companion object {
            val EMPTY = State(emptyMap(), emptyMap())
        }
    }

    /**
     * Итог слияния: [merged] — общее состояние после обмена; [applyLocally] — записи с другого устройства или
     * слитые по полям, отличающиеся от своих (вставить или заменить у себя); [deleteLocally] — свои записи, удалённые
     * там позже их правки; [remoteChanged] — в общем файле есть что-то новое от этого устройства, его нужно записать.
     */
    data class Result(
        val merged: State,
        val applyLocally: List<SyncRow>,
        val deleteLocally: List<Key>,
        val remoteChanged: Boolean
    ) {
        /**
         * Время удаления записей из [deleteLocally], как в общем состоянии: с ним удаление пишется в журнал этого
         * устройства. Иначе журнал получил бы время применения — позже исходного: устройство выгружало бы общий
         * файл лишний раз, а «помолодевшее» удаление могло перебить правку третьего устройства, сделанную после
         * настоящего удаления. Записей без отметки (образцы новой базы, которых в общем файле нет) здесь нет —
         * в журнал они не пишутся вовсе.
         */
        val deletionTimes: Map<Key, Long>
            get() = deleteLocally.mapNotNull { key -> merged.deletions[key]?.let { key to it.deletedAt } }.toMap()
    }

    /**
     * Время изменения образцов новой базы (DatabaseSeeder): самое раннее — любая правка или удаление их перебивает.
     * Новое устройство, подключаясь к уже общему файлу, своих образцов, которых в нём нет, не отправляет, а убирает
     * у себя: оно принимает общее состояние, а не возвращает давно удалённые образцы на все устройства.
     */
    const val SEED_TIME = 1L

    /** Поле времени изменения записи — не сливается, его ставит слияние */
    private const val UPDATED_AT = "updatedAt"

    /** Задачи: поля, по которым видно, что запись закрыта и когда её создали (re-created — см. [closedOverRecreated]) */
    private const val ITEMS = "items"
    private const val STATUS = "status"
    private const val CREATION_DATE = "creationDate"
    private const val MODIFICATION_DATE = "modificationDate"
    private const val REPEAT_TEMPLATE = "repeatTemplateId"
    private const val PROJECT_ID = "projectId"
    /** Item.STATUS_CANCELLED, Item.STATUS_COMPLETED */
    private val CLOSED_STATUSES = setOf(2L, 3L)

    /**
     * Задачи: «Когда» — раздел, дата старта и «Вечер». Это одно решение, а не независимые поля: сливать их по
     * отдельности нельзя. Раздел «Сегодня» с одного устройства и будущая дата с другого давали задачу, которая
     * стоит в «Сегодня», а в редакторе — на будущий день. Поэтому «Когда» берётся целиком с одной стороны ([whenSide])
     */
    private val WHEN_FIELDS = listOf("start", "startDate", "isTonight")

    /** Задачи: когда видели новой в «Сегодня» — из двух устройств берётся самое позднее ([keepLatestSeen]) */
    private const val TODAY_SEEN = "todaySeenAt"

    /** Таблицы, чьи записи принадлежат задаче (поле itemId): без задачи они не нужны */
    private val ITEM_CHILDREN = setOf("item_tags", "checklist_items")

    /** Справочник тегов, связи задача–тег и области: по ним строка тегов идёт вслед за переименованным тегом */
    private const val TAGS = "tags"
    private const val ITEM_TAGS = "item_tags"
    private const val AREAS = "areas"
    private const val TITLE = "title"

    /** Поля задачи, которые выводятся из других таблиц: при правке на обоих — пересчитываются */
    private const val CACHED_TAGS = "cachedTags"
    private const val CHECKLIST_TOTAL = "checklistItemsCount"
    private const val CHECKLIST_OPEN = "openChecklistItemsCount"
    private val DERIVED = setOf(CACHED_TAGS, CHECKLIST_TOTAL, CHECKLIST_OPEN)

    /** Откуда запись итога: своя, с другого устройства или новая — слитая по полям */
    private enum class Source { MINE, THEIRS, MERGED }

    /**
     * Слить своё состояние [local] с общим [remote]. [base] — общее состояние прошлого обмена этого устройства
     * (null — обмена ещё не было): по нему видно, какие поля записи с тех пор правили на каждой стороне.
     */
    fun merge(local: State, remote: State, base: State? = null): Result {
        val mergedRestoredAt = listOfNotNull(local.restoredAt, remote.restoredAt).maxOrNull()
        val adoptedRestoreAt = remote.restoredAt?.takeIf { it > (base?.restoredAt ?: 0L) && it > (local.restoredAt ?: 0L) }
        if (adoptedRestoreAt != null) {
            // Другое устройство откатило базу к резервной копии в момент adoptedRestoreAt:
            // все локальные записи и удаления до этой отметки уступают восстановленному состоянию целиком
            val preRestoreDropped = local.rows.filterValues { it.updatedAt <= adoptedRestoreAt }.keys - remote.rows.keys
            val postRestoreLocal = State(
                rows = local.rows.filterValues { it.updatedAt > adoptedRestoreAt },
                deletions = local.deletions.filterValues { it.deletedAt > adoptedRestoreAt },
                restoredAt = adoptedRestoreAt
            )
            val adopted = merge(postRestoreLocal, remote, base = null)
            return adopted.copy(deleteLocally = (adopted.deleteLocally + preRestoreDropped).distinct())
        }
        val sharedExists = remote.rows.isNotEmpty() || remote.deletions.isNotEmpty()
        val seedsToDrop = if (!sharedExists) emptySet() else local.rows.values
            .filter { it.updatedAt <= SEED_TIME && it.key !in remote.rows && it.key !in remote.deletions }
            .mapTo(HashSet()) { it.key }
        if (seedsToDrop.isNotEmpty()) {
            val adopted = merge(local.copy(rows = local.rows - seedsToDrop), remote, base)
            return adopted.copy(deleteLocally = adopted.deleteLocally + seedsToDrop)
        }
        val keys = local.rows.keys + local.deletions.keys + remote.rows.keys + remote.deletions.keys
        val rows = HashMap<Key, SyncRow>()
        val sources = HashMap<Key, Source>()
        // Поля, которые правили на обоих устройствах по-разному (выводимые — правили на обоих) — у слитых по полям записей
        val conflicts = HashMap<Key, Set<String>>()
        val deletions = HashMap<Key, SyncDeletionMark>()
        val delete = ArrayList<Key>()
        var remoteChanged = false
        // Копии повторов, созданные заново: какая сторона остаётся (true — своя), см. [earlierOverRecreated]. У копии
        // проекта — и её заголовки с задачами: своей отметки повтора у них нет, а время создания тоже новое
        val recreatedKeepMine = HashMap<String, Boolean>()
        for ((key, mine) in local.rows) {
            if (key.table != ITEMS) continue
            val theirs = remote.rows[key] ?: continue
            earlierOverRecreated(mine, theirs)?.let { recreatedKeepMine[key.id] = it === mine }
        }
        if (recreatedKeepMine.isNotEmpty()) {
            for ((key, mine) in local.rows) {
                if (key.table != ITEMS || key.id in recreatedKeepMine || key !in remote.rows) continue
                recreatedKeepMine[mine.values[PROJECT_ID] as? String]?.let { recreatedKeepMine[key.id] = it }
            }
        }

        for (key in keys) {
            val latestEvent = latest(
                local.rows[key]?.let { Event.Row(it, mine = true) },
                local.deletions[key]?.let { Event.Deletion(it, mine = true) },
                remote.rows[key]?.let { Event.Row(it, mine = false) },
                remote.deletions[key]?.let { Event.Deletion(it, mine = false) }
            ) ?: continue
            // Удаление, уже бывшее общим в прошлом обмене ([base]), здесь знали: запись после него создали сознательно
            val deletionKnown = base?.deletions?.containsKey(key) == true
            val winner = (if (deletionKnown) null else deletionOverRecreated(latestEvent, local.deletions[key], remote.deletions[key]))
                ?: latestEvent

            when (winner) {
                is Event.Row -> {
                    val mine = local.rows[key]
                    val theirs = remote.rows[key]
                    val was = base?.rows?.get(key)
                    val kept = if (mine != null && theirs != null) {
                        closedOverRecreated(mine, theirs) ?: earlierOverRecreated(mine, theirs)
                            ?: sideOfRecreated(mine, theirs, recreatedKeepMine)
                    } else null
                    val merged = if (kept == null && mine != null && theirs != null && was != null) mergeFields(mine, theirs, was) else null
                    if (kept != null) {
                        rows[key] = kept
                        sources[key] = if (kept === mine) Source.MINE else Source.THEIRS
                    } else if (merged != null) {
                        rows[key] = merged.row
                        sources[key] = merged.source
                        if (merged.conflicts.isNotEmpty()) conflicts[key] = merged.conflicts
                    } else {
                        rows[key] = winner.row
                        sources[key] = if (winner.mine) Source.MINE else Source.THEIRS
                    }
                    keepLatestSeen(key, mine, theirs, rows, sources)
                }
                is Event.Deletion -> {
                    deletions[key] = winner.mark
                    if (!winner.mine && key in local.rows) delete += key
                    if (winner.mine && (remote.deletions[key]?.deletedAt != winner.mark.deletedAt || key in remote.rows)) {
                        remoteChanged = true
                    }
                }
            }
        }

        // Пункты чек-листа и связи с тегами задачи, удалённой насовсем, уходят вместе с ней: копию повтора, созданную
        // заново на другом устройстве, удаление перебило, а её пункты и связи (с теми же вычисленными id) остались бы
        // без задачи
        val deletedItems = deletions.keys.filter { it.table == ITEMS && it !in rows }.associateBy { it.id }
        if (deletedItems.isNotEmpty()) {
            val orphans = rows.keys.filter { it.table in ITEM_CHILDREN && (rows.getValue(it).values["itemId"] as? String) in deletedItems }
            for (key in orphans) {
                val itemKey = deletedItems.getValue(rows.getValue(key).values["itemId"] as String)
                rows.remove(key)
                sources.remove(key)
                deletions[key] = SyncDeletionMark(key, deletions.getValue(itemKey).deletedAt)
                if (key in local.rows) delete += key
                if (key in remote.rows || key !in remote.deletions) remoteChanged = true
            }
        }

        // Связь задачи с тегом, удалённым насовсем, уходит вместе с ним: поставленная на другом устройстве, пока там
        // об удалении не знали, она осталась бы без тега
        val deletedTags = deletions.keys.filter { it.table == TAGS && it !in rows }.associateBy { it.id }
        if (deletedTags.isNotEmpty()) {
            val orphans = rows.keys.filter { it.table == ITEM_TAGS && (rows.getValue(it).values["tagId"] as? String) in deletedTags }
            for (key in orphans) {
                val tagKey = deletedTags.getValue(rows.getValue(key).values["tagId"] as String)
                rows.remove(key)
                sources.remove(key)
                deletions[key] = SyncDeletionMark(key, deletions.getValue(tagKey).deletedAt)
                if (key in local.rows) delete += key
                if (key in remote.rows || key !in remote.deletions) remoteChanged = true
            }
        }

        deriveItemFields(rows, sources, conflicts)
        followTagRenames(rows, sources, base)

        val apply = ArrayList<SyncRow>()
        for ((key, row) in rows) {
            when (sources.getValue(key)) {
                Source.THEIRS -> apply += row
                Source.MERGED -> { apply += row; remoteChanged = true }
                Source.MINE -> if (remote.rows[key]?.updatedAt != row.updatedAt || key in remote.deletions) remoteChanged = true
            }
        }
        return Result(State(rows, deletions, mergedRestoredAt), apply, delete, remoteChanged)
    }

    /**
     * Копию повтора создали ещё раз (тот же вычисленный id — устройство, где её ещё не было, сделало её сам): с одной
     * стороны задача закрыта, с другой — открыта, но создана позже. Новая открытая копия правлена позже и иначе
     * взяла бы верх — выполненная задача снова стала бы открытой. Остаётся закрытая. Снова открыть задачу можно
     * как обычно: у такой правки время создания прежнее. null — не тот случай.
     */
    private fun closedOverRecreated(mine: SyncRow, theirs: SyncRow): SyncRow? {
        if (mine.key.table != ITEMS) return null
        fun SyncRow.closed() = (values[STATUS] as? Number)?.toLong() in CLOSED_STATUSES
        fun SyncRow.created() = (values[CREATION_DATE] as? Number)?.toLong()
        val (closed, open) = when {
            mine.closed() && !theirs.closed() -> mine to theirs
            theirs.closed() && !mine.closed() -> theirs to mine
            else -> return null
        }
        val closedAt = closed.created() ?: return null
        val openAt = open.created() ?: return null
        return if (openAt > closedAt) closed else null
    }

    /**
     * Копию повтора создали ещё раз (тот же вычисленный id): устройство, где её ещё не было, сделало её само — например,
     * десктоп, запущенный после полуночи, раньше первого обмена создаёт сегодняшние копии, которые телефон создал ещё
     * в полночь. Новая копия свежее и иначе перебивала прежнюю вместе со всеми её правками: перенос на другой день,
     * место в списке. Пока новую копию не правили (время правки — время создания), остаётся прежняя. null — не тот случай.
     */
    private fun earlierOverRecreated(mine: SyncRow, theirs: SyncRow): SyncRow? {
        if (mine.key.table != ITEMS || mine.values[REPEAT_TEMPLATE] == null || theirs.values[REPEAT_TEMPLATE] == null) return null
        fun SyncRow.time(field: String) = (values[field] as? Number)?.toLong()
        val mineAt = mine.time(CREATION_DATE) ?: return null
        val theirsAt = theirs.time(CREATION_DATE) ?: return null
        if (mineAt == theirsAt) return null
        val (earlier, recreated) = if (mineAt < theirsAt) mine to theirs else theirs to mine
        val touchedAt = recreated.time(MODIFICATION_DATE) ?: return null
        return if (touchedAt <= maxOf(mineAt, theirsAt)) earlier else null
    }

    /**
     * Части копии повтора, созданной заново, — с той же стороны, что и сама копия ([recreatedKeepMine], см.
     * [earlierOverRecreated]): заголовки и задачи копии проекта, пункты чек-листов и связи с тегами. У новой копии
     * они тоже свежее и перебили бы правки прежней — выполненные задачи проекта, отмеченные пункты. null — не тот случай.
     */
    private fun sideOfRecreated(mine: SyncRow, theirs: SyncRow, recreatedKeepMine: Map<String, Boolean>): SyncRow? {
        val owner = when (mine.key.table) {
            ITEMS -> mine.key.id
            in ITEM_CHILDREN -> mine.values["itemId"] as? String
            else -> return null
        }
        val keepMine = recreatedKeepMine[owner] ?: return null
        return if (keepMine) mine else theirs
    }

    /**
     * Копию повтора удалили насовсем на одном устройстве, а другое, ещё не узнав об этом, создало её заново (тот же
     * вычисленный id) — запись новее удаления и иначе вернула бы задачу на все устройства. Побеждает удаление: запись
     * создана ([CREATION_DATE]) не раньше удаления — значит, это не правка удалённой задачи, а её новая копия. У обычных
     * задач id случайные и с удалённой записью не совпадают; восстановленная задача сохраняет прежнее время создания.
     * Только пока удаление не было общим: если оно уже было в прошлом обмене, копию создали, зная о нём (повтор включили
     * заново в тот же день, — тот же вычисленный id), и она остаётся. null — не тот случай.
     */
    private fun deletionOverRecreated(winner: Event, mine: SyncDeletionMark?, theirs: SyncDeletionMark?): Event? {
        if (winner !is Event.Row || winner.row.key.table != ITEMS) return null
        val created = (winner.row.values[CREATION_DATE] as? Number)?.toLong() ?: return null
        val deletion = listOfNotNull(mine?.let { Event.Deletion(it, mine = true) }, theirs?.let { Event.Deletion(it, mine = false) })
            .maxByOrNull { it.mark.deletedAt } ?: return null
        return if (created >= deletion.mark.deletedAt) deletion else null
    }

    /**
     * Отметка «видели в «Сегодня»» ([TODAY_SEEN]) у задачи с двух устройств — самая поздняя, какая бы запись ни взяла
     * верх: копию повтора каждое устройство создаёт само, и более поздняя копия без отметки иначе стёрла бы «OK»,
     * нажатый на другом устройстве, — задача снова стала бы новой
     */
    private fun keepLatestSeen(key: Key, mine: SyncRow?, theirs: SyncRow?, rows: HashMap<Key, SyncRow>, sources: HashMap<Key, Source>) {
        if (key.table != ITEMS || mine == null || theirs == null) return
        val row = rows.getValue(key)
        val latest = maxOf((mine.values[TODAY_SEEN] as? Number)?.toLong() ?: 0L, (theirs.values[TODAY_SEEN] as? Number)?.toLong() ?: 0L)
        if (latest <= ((row.values[TODAY_SEEN] as? Number)?.toLong() ?: 0L)) return
        // Новая запись — позже обеих: на обоих устройствах она перебьёт прежнюю
        val at = if (sources[key] == Source.MERGED) row.updatedAt else maxOf(mine.updatedAt, theirs.updatedAt) + 1
        rows[key] = SyncRow(key, at, row.values + (TODAY_SEEN to latest) + (UPDATED_AT to at))
        sources[key] = Source.MERGED
    }

    private class FieldMerge(val row: SyncRow, val source: Source, val conflicts: Set<String>)

    /**
     * Слить по полям запись, которую правили на обоих устройствах после прошлого обмена ([was] — она тогда).
     * Если её правили только на одной стороне — null: решает время, как у остальных записей.
     */
    private fun mergeFields(mine: SyncRow, theirs: SyncRow, was: SyncRow): FieldMerge? {
        if (mine.updatedAt == was.updatedAt || theirs.updatedAt == was.updatedAt) return null
        if (mine.updatedAt == theirs.updatedAt && mine.values == theirs.values) return null
        val mineIsNewer = mine.updatedAt >= theirs.updatedAt
        val conflicts = HashSet<String>()
        val values = LinkedHashMap<String, Any?>()
        // «Когда» задачи — одно решение из нескольких полей: берётся целиком с одной стороны (см. [WHEN_FIELDS])
        val whenFrom = if (mine.key.table == ITEMS) whenSide(mine, theirs, was, mineIsNewer) else null
        for (field in mine.values.keys + theirs.values.keys) {
            if (field == UPDATED_AT) continue
            if (whenFrom != null && field in WHEN_FIELDS) {
                // Поля нет у выбранной стороны (файл старой версии) — с другой
                val from = if (field in whenFrom.values) whenFrom else if (whenFrom === mine) theirs else mine
                values[field] = from.values[field]
                continue
            }
            val m = mine.values[field]
            val t = theirs.values[field]
            // Выводимое поле, изменённое на обоих (пусть и одинаково: по одному пункту чек-листа с каждой стороны), —
            // пересчитать по слитым записям
            if (field in DERIVED && field in was.values && was.values[field] != m && was.values[field] != t) conflicts += field
            values[field] = when {
                field !in theirs.values -> m
                field !in mine.values -> t
                m == t -> m
                field in was.values && was.values[field] == m -> t
                field in was.values && was.values[field] == t -> m
                else -> {
                    conflicts += field
                    if (mineIsNewer) m else t
                }
            }
        }
        return when {
            // Итог совпал с более поздней записью — она и остаётся
            values == mine.values - UPDATED_AT && mine.updatedAt > theirs.updatedAt -> FieldMerge(mine, Source.MINE, conflicts)
            values == theirs.values - UPDATED_AT && theirs.updatedAt > mine.updatedAt -> FieldMerge(theirs, Source.THEIRS, conflicts)
            // Новая запись — позже обеих: на другом устройстве она перебьёт его прежнюю и без слияния
            else -> {
                val at = maxOf(mine.updatedAt, theirs.updatedAt) + 1
                FieldMerge(SyncRow(mine.key, at, values + (UPDATED_AT to at)), Source.MERGED, conflicts)
            }
        }
    }

    /**
     * С какой стороны взять «Когда» задачи ([WHEN_FIELDS]) целиком: правили только на одной — оттуда, на обеих
     * по-разному — с более поздней правки, нигде или одинаково — свою (значения те же).
     */
    private fun whenSide(mine: SyncRow, theirs: SyncRow, was: SyncRow, mineIsNewer: Boolean): SyncRow {
        fun SyncRow.whenValues() = WHEN_FIELDS.associateWith { values[it] }
        val wasWhen = was.whenValues()
        val mineWhen = mine.whenValues()
        val theirsWhen = theirs.whenValues()
        return when {
            mineWhen == theirsWhen -> mine
            theirsWhen == wasWhen -> mine
            mineWhen == wasWhen -> theirs
            mineIsNewer -> mine
            else -> theirs
        }
    }

    /**
     * Строка тегов и счётчики чек-листа задачи, которые правили на обоих устройствах, — заново по слитым связям
     * задача–тег (названия в порядке тегов, как в базе) и пунктам чек-листа.
     */
    private fun deriveItemFields(rows: HashMap<Key, SyncRow>, sources: HashMap<Key, Source>, conflicts: Map<Key, Set<String>>) {
        val items = conflicts.filter { (key, fields) ->
            key.table == "items" && fields.any { it in DERIVED }
        }
        if (items.isEmpty()) return
        val tags = rows.values.filter { it.key.table == "tags" }.associateBy { it.values["id"] as? String }
        val links = rows.values.filter { it.key.table == "item_tags" }.groupBy { it.values["itemId"] as? String }
        val checklist = rows.values.filter { it.key.table == "checklist_items" }.groupBy { it.values["itemId"] as? String }
        for ((key, fields) in items) {
            val row = rows.getValue(key)
            val values = LinkedHashMap(row.values)
            if (CACHED_TAGS in fields) {
                val titles = links[key.id].orEmpty()
                    .mapNotNull { link -> tags[link.values["tagId"] as? String] }
                    .sortedBy { (it.values["sortOrder"] as? Number)?.toLong() ?: 0L }
                    .mapNotNull { it.values["title"] as? String }
                values[CACHED_TAGS] = TagTitles.join(titles)
            }
            if (CHECKLIST_TOTAL in fields || CHECKLIST_OPEN in fields) {
                val points = checklist[key.id].orEmpty()
                values[CHECKLIST_TOTAL] = points.size.toLong()
                values[CHECKLIST_OPEN] = points.count { (it.values["isCompleted"] as? Number)?.toLong() == 0L }.toLong()
            }
            if (values != row.values) {
                // Пересчитанная запись — новая: позже обеих
                val at = if (sources[key] == Source.MERGED) row.updatedAt else row.updatedAt + 1
                rows[key] = SyncRow(key, at, values + (UPDATED_AT to at))
                sources[key] = Source.MERGED
            }
        }
    }

    /**
     * Названия в строках тегов задач и областей — вслед за тегами, которые с прошлого обмена ([base]) переименовали
     * или удалили: прежнее название заменяется нынешним, название удалённого тега убирается. Только если прежнее
     * название сейчас не носит другой тег (его могли завести заново — тогда оно законно). Изменённая запись — новая,
     * позже обеих. Без прошлого обмена сравнивать не с чем — ничего не меняется.
     */
    private fun followTagRenames(rows: HashMap<Key, SyncRow>, sources: HashMap<Key, Source>, base: State?) {
        if (base == null) return
        val currentTitles = rows.values.asSequence()
            .filter { it.key.table == TAGS }
            .mapNotNullTo(HashSet()) { (it.values[TITLE] as? String)?.let(TagTitles::key) }
        // Прежнее название (ключ) → нынешнее; null — тег удалён
        val renamed = HashMap<String, String?>()
        for (was in base.rows.values) {
            if (was.key.table != TAGS) continue
            val oldKey = (was.values[TITLE] as? String)?.let(TagTitles::key) ?: continue
            if (oldKey in currentTitles) continue
            renamed[oldKey] = rows[was.key]?.values?.get(TITLE) as? String
        }
        if (renamed.isEmpty()) return
        for (key in rows.keys.filter { it.table == ITEMS || it.table == AREAS }) {
            val row = rows.getValue(key)
            val cached = row.values[CACHED_TAGS] as? String ?: continue
            if (cached.isEmpty()) continue
            val titles = TagTitles.parse(cached)
            if (titles.none { TagTitles.key(it) in renamed }) continue
            val followed = TagTitles.join(TagTitles.clean(titles.mapNotNull { title ->
                val titleKey = TagTitles.key(title)
                if (titleKey in renamed) renamed[titleKey] else title
            }))
            if (followed == cached) continue
            val at = if (sources[key] == Source.MERGED) row.updatedAt else row.updatedAt + 1
            rows[key] = SyncRow(key, at, row.values + (CACHED_TAGS to followed) + (UPDATED_AT to at))
            sources[key] = Source.MERGED
        }
    }

    /** Удаления старше этого срока больше не нужны: все устройства давно о них узнали */
    fun pruneDeletions(state: State, now: Long, keepMillis: Long = DELETION_KEEP_MS): State =
        state.copy(deletions = state.deletions.filterValues { now - it.deletedAt <= keepMillis })

    private sealed interface Event {
        val at: Long
        val mine: Boolean

        data class Row(val row: SyncRow, override val mine: Boolean) : Event {
            override val at get() = row.updatedAt
        }

        data class Deletion(val mark: SyncDeletionMark, override val mine: Boolean) : Event {
            override val at get() = mark.deletedAt
        }
    }

    /** Самое позднее событие; при равном времени — своё раньше чужого, правка раньше удаления */
    private fun latest(vararg events: Event?): Event? = events.filterNotNull().maxWithOrNull(
        compareBy<Event> { it.at }
            .thenBy { if (it.mine) 1 else 0 }
            .thenBy { if (it is Event.Row) 1 else 0 }
    )

    /** Журнал удалений хранится 90 дней */
    const val DELETION_KEEP_MS = 90L * 24 * 60 * 60 * 1000
}
