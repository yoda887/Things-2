package com.example.data.sync

import com.example.data.sync.SyncMerge.Key
import com.example.data.sync.SyncMerge.State
import com.example.data.sync.SyncMerge.SyncDeletionMark
import com.example.data.sync.SyncMerge.SyncRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Слияние состояний двух устройств: побеждает самое позднее событие — правка или удаление; правки на обоих — по полям. */
class SyncMergeTest {

    private fun key(id: String) = Key("items", id)
    private fun row(id: String, at: Long, title: String = id) = SyncRow(key(id), at, mapOf("id" to id, "title" to title, "updatedAt" to at))
    private fun deletion(id: String, at: Long) = SyncDeletionMark(key(id), at)
    private fun state(rows: List<SyncRow> = emptyList(), deletions: List<SyncDeletionMark> = emptyList()) =
        State(rows.associateBy { it.key }, deletions.associateBy { it.key })

    @Test
    fun newerRemoteEdit_appliedLocally() {
        val result = SyncMerge.merge(state(listOf(row("a", 10, "old"))), state(listOf(row("a", 20, "new"))))
        assertEquals(listOf("new"), result.applyLocally.map { it.values["title"] })
        assertFalse(result.remoteChanged)
    }

    @Test
    fun newerLocalEdit_uploaded() {
        val result = SyncMerge.merge(state(listOf(row("a", 30, "mine"))), state(listOf(row("a", 20, "theirs"))))
        assertTrue(result.applyLocally.isEmpty())
        assertTrue(result.remoteChanged)
        assertEquals("mine", result.merged.rows[key("a")]?.values?.get("title"))
    }

    @Test
    fun newRecordsBothWays() {
        val result = SyncMerge.merge(state(listOf(row("mine", 5))), state(listOf(row("theirs", 5))))
        assertEquals(setOf("mine", "theirs"), result.merged.rows.keys.map { it.id }.toSet())
        assertEquals(listOf("theirs"), result.applyLocally.map { it.key.id })
        assertTrue(result.remoteChanged)
    }

    @Test
    fun deletionAfterEdit_wins_editAfterDeletion_wins() {
        // Там удалили после моей правки — удаляю у себя
        val deleted = SyncMerge.merge(state(listOf(row("a", 10))), state(deletions = listOf(deletion("a", 20))))
        assertEquals(listOf(key("a")), deleted.deleteLocally)
        assertTrue(deleted.merged.rows.isEmpty())
        assertFalse(deleted.remoteChanged)

        // Я правил позже, чем там удалили — запись остаётся и уходит в общий файл
        val revived = SyncMerge.merge(state(listOf(row("a", 30))), state(deletions = listOf(deletion("a", 20))))
        assertTrue(revived.deleteLocally.isEmpty())
        assertEquals(30L, revived.merged.rows[key("a")]?.updatedAt)
        assertTrue(revived.remoteChanged)
    }

    @Test
    fun localDeletion_propagates() {
        val result = SyncMerge.merge(state(deletions = listOf(deletion("a", 20))), state(listOf(row("a", 10))))
        assertTrue(result.merged.rows.isEmpty())
        assertTrue(result.remoteChanged)
        assertTrue(result.applyLocally.isEmpty())
    }

    @Test
    fun nothingNew_noUpload_noApply() {
        val same = state(listOf(row("a", 10)), listOf(deletion("b", 5)))
        val result = SyncMerge.merge(same, same)
        assertFalse(result.remoteChanged)
        assertTrue(result.applyLocally.isEmpty())
        assertTrue(result.deleteLocally.isEmpty())
    }

    @Test
    fun pruneOldDeletions() {
        val now = SyncMerge.DELETION_KEEP_MS + 1000
        val pruned = SyncMerge.pruneDeletions(state(deletions = listOf(deletion("old", 0), deletion("new", now - 10))), now)
        assertEquals(setOf("new"), pruned.deletions.keys.map { it.id }.toSet())
    }

    @Test
    fun newDevice_dropsSeedsMissingFromShared_keepsSharedOnes() {
        val seedKept = row("seed_kept", SyncMerge.SEED_TIME)
        val seedDeletedThere = row("seed_deleted", SyncMerge.SEED_TIME)
        val seedNeverShared = row("seed_never", SyncMerge.SEED_TIME)
        val local = state(listOf(seedKept, seedDeletedThere, seedNeverShared))
        val remote = state(listOf(row("seed_kept", 500, "edited"), row("mine_elsewhere", 600)), listOf(deletion("seed_deleted", 400)))

        val result = SyncMerge.merge(local, remote)
        // Образец, которого в общем файле нет, не уходит туда, а убирается здесь; удалённый там — тоже
        assertEquals(setOf("seed_never", "seed_deleted"), result.deleteLocally.map { it.id }.toSet())
        assertFalse(result.merged.rows.containsKey(key("seed_never")))
        assertEquals("edited", result.merged.rows[key("seed_kept")]?.values?.get("title"))
        assertFalse(result.remoteChanged)
    }

    @Test
    fun firstDevice_uploadsItsSeeds() {
        // Общего файла ещё нет — образцы первого устройства становятся общими
        val result = SyncMerge.merge(state(listOf(row("seed", SyncMerge.SEED_TIME))), State.EMPTY)
        assertTrue(result.merged.rows.containsKey(key("seed")))
        assertTrue(result.remoteChanged)
    }

    // ---------------------------------------------------------------- слияние по полям

    private fun item(at: Long, vararg fields: Pair<String, Any?>) =
        SyncRow(key("a"), at, mapOf("id" to "a", "updatedAt" to at) + fields)
    private fun other(table: String, id: String, at: Long, vararg fields: Pair<String, Any?>) =
        SyncRow(Key(table, id), at, mapOf<String, Any?>("updatedAt" to at) + fields)

    @Test
    fun differentFieldsOnTwoDevices_bothKept() {
        val base = state(listOf(item(10, "title" to "old", "startDate" to null)))
        // Здесь поменяли название, там — дату
        val local = state(listOf(item(20, "title" to "mine", "startDate" to null)))
        val remote = state(listOf(item(30, "title" to "old", "startDate" to 500L)))
        val result = SyncMerge.merge(local, remote, base)
        val merged = result.merged.rows.getValue(key("a"))
        assertEquals("mine", merged.values["title"])
        assertEquals(500L, merged.values["startDate"])
        // Новая запись — позже обеих: применяется здесь и уходит в общий файл
        assertEquals(31L, merged.updatedAt)
        assertEquals(31L, merged.values["updatedAt"])
        assertEquals(listOf(merged), result.applyLocally)
        assertTrue(result.remoteChanged)
    }

    @Test
    fun whenFields_takenTogetherFromOneSide() {
        // Задача была в «Сегодня» по дате (раздел «В любое время», дата — сегодня). Там её сохранили редактором —
        // раздел стал «Сегодня», дата та же; здесь перенесли на будущую дату (раздел остался «В любое время»).
        // Раньше раздел брался оттуда, дата — отсюда: «Сегодня» с будущей датой, задача возвращалась в «Сегодня»
        val base = state(listOf(item(10, "title" to "t", "start" to 2L, "startDate" to 100L, "isTonight" to 0L)))
        val local = state(listOf(item(30, "title" to "t", "start" to 2L, "startDate" to 900L, "isTonight" to 0L)))
        val remote = state(listOf(item(20, "title" to "t2", "start" to 1L, "startDate" to 100L, "isTonight" to 0L)))
        val merged = SyncMerge.merge(local, remote, base).merged.rows.getValue(key("a")).values
        // «Когда» — целиком с более поздней правки (здесь), остальные поля сливаются как раньше
        assertEquals(2L, merged["start"])
        assertEquals(900L, merged["startDate"])
        assertEquals("t2", merged["title"])
    }

    @Test
    fun whenFields_changedOnOneSideOnly_takenFromIt() {
        // «Когда» правили только там — берётся оттуда целиком, даже если здесь запись правили позже (название)
        val base = state(listOf(item(10, "title" to "t", "start" to 1L, "startDate" to 100L, "isTonight" to 0L)))
        val local = state(listOf(item(30, "title" to "mine", "start" to 1L, "startDate" to 100L, "isTonight" to 0L)))
        val remote = state(listOf(item(20, "title" to "t", "start" to 2L, "startDate" to 900L, "isTonight" to 0L)))
        val merged = SyncMerge.merge(local, remote, base).merged.rows.getValue(key("a")).values
        assertEquals(2L, merged["start"])
        assertEquals(900L, merged["startDate"])
        assertEquals("mine", merged["title"])
    }

    @Test
    fun sameFieldOnTwoDevices_laterWins() {
        val base = state(listOf(item(10, "title" to "old", "notes" to "")))
        val theirsLater = SyncMerge.merge(
            state(listOf(item(20, "title" to "mine", "notes" to ""))),
            state(listOf(item(30, "title" to "theirs", "notes" to ""))),
            base
        )
        assertEquals("theirs", theirsLater.merged.rows.getValue(key("a")).values["title"])
        assertEquals(30L, theirsLater.merged.rows.getValue(key("a")).updatedAt)
        assertFalse(theirsLater.remoteChanged)

        val mineLater = SyncMerge.merge(
            state(listOf(item(40, "title" to "mine", "notes" to ""))),
            state(listOf(item(30, "title" to "theirs", "notes" to ""))),
            base
        )
        assertEquals("mine", mineLater.merged.rows.getValue(key("a")).values["title"])
        assertTrue(mineLater.applyLocally.isEmpty())
        assertTrue(mineLater.remoteChanged)
    }

    @Test
    fun sameFieldConflict_otherFieldsStillMerged() {
        val base = state(listOf(item(10, "title" to "old", "notes" to "", "priority" to 0L)))
        val result = SyncMerge.merge(
            state(listOf(item(20, "title" to "mine", "notes" to "note", "priority" to 0L))),
            state(listOf(item(30, "title" to "theirs", "notes" to "", "priority" to 2L))),
            base
        )
        val merged = result.merged.rows.getValue(key("a")).values
        assertEquals("theirs", merged["title"])
        assertEquals("note", merged["notes"])
        assertEquals(2L, merged["priority"])
    }

    @Test
    fun withoutBase_wholeRecordLaterWins() {
        val result = SyncMerge.merge(
            state(listOf(item(20, "title" to "mine", "startDate" to null))),
            state(listOf(item(30, "title" to "old", "startDate" to 500L)))
        )
        assertEquals("old", result.merged.rows.getValue(key("a")).values["title"])
        assertFalse(result.remoteChanged)
    }

    @Test
    fun editedOnOneSideOnly_noFieldMerge() {
        val was = item(10, "title" to "old")
        // Там не правили с прошлого обмена — моя правка целиком
        val result = SyncMerge.merge(state(listOf(item(20, "title" to "mine"))), state(listOf(was)), state(listOf(was)))
        assertEquals(20L, result.merged.rows.getValue(key("a")).updatedAt)
        assertTrue(result.applyLocally.isEmpty())
        assertTrue(result.remoteChanged)
    }

    @Test
    fun mergedRecord_takenWholeByOtherDevice() {
        // Другое устройство: своё не правило с прошлого обмена, в общем файле — слитая запись
        val was = item(20, "title" to "mine", "startDate" to null)
        val merged = item(31, "title" to "mine", "startDate" to 500L)
        val result = SyncMerge.merge(state(listOf(was)), state(listOf(merged)), state(listOf(was)))
        assertEquals(listOf(merged), result.applyLocally)
        assertFalse(result.remoteChanged)
    }

    @Test
    fun editAfterDeletion_withBase_editWins() {
        val was = item(10, "title" to "old")
        val result = SyncMerge.merge(
            state(listOf(item(30, "title" to "mine"))),
            state(deletions = listOf(deletion("a", 20))),
            state(listOf(was))
        )
        assertEquals("mine", result.merged.rows.getValue(key("a")).values["title"])
        assertTrue(result.deleteLocally.isEmpty())
        assertTrue(result.remoteChanged)
    }

    @Test
    fun tagsAndChecklistOnTwoDevices_recountedFromLinks() {
        val tagA = other("tags", "A", 5, "id" to "A", "title" to "Дом", "sortOrder" to 0L)
        val tagB = other("tags", "B", 5, "id" to "B", "title" to "Работа", "sortOrder" to 1L)
        fun task(at: Long, tags: String, total: Long, open: Long) =
            item(at, "title" to "t", "cachedTags" to tags, "checklistItemsCount" to total, "openChecklistItemsCount" to open)
        val base = state(listOf(tagA, tagB, task(10, "", 0, 0)))
        // Здесь — тег «Дом» и открытый пункт, там — тег «Работа» и выполненный пункт
        val local = state(listOf(
            tagA, tagB, task(20, "Дом", 1, 1),
            other("item_tags", "a|A", 20, "itemId" to "a", "tagId" to "A"),
            other("checklist_items", "c1", 20, "id" to "c1", "itemId" to "a", "isCompleted" to 0L)
        ))
        val remote = state(listOf(
            tagA, tagB, task(30, "Работа", 1, 0),
            other("item_tags", "a|B", 30, "itemId" to "a", "tagId" to "B"),
            other("checklist_items", "c2", 30, "id" to "c2", "itemId" to "a", "isCompleted" to 1L)
        ))
        val result = SyncMerge.merge(local, remote, base)
        val merged = result.merged.rows.getValue(key("a")).values
        assertEquals("Дом, Работа", merged["cachedTags"])
        assertEquals(2L, merged["checklistItemsCount"])
        assertEquals(1L, merged["openChecklistItemsCount"])
        assertTrue(result.applyLocally.any { it.key == key("a") })
        assertTrue(result.remoteChanged)
    }

    // ---------------------------------------------------------------- копия повтора, созданная заново

    @Test
    fun recreatedOpenCopy_doesNotReopenCompletedOne() {
        // Здесь копию дня выполнили утром; другое устройство вечером создало её же (тот же id) заново, открытой
        val done = item(100, "status" to 3L, "creationDate" to 50L)
        val recreated = item(900, "status" to 0L, "creationDate" to 800L)
        val result = SyncMerge.merge(state(listOf(done)), state(listOf(recreated)))
        assertEquals(3L, result.merged.rows.getValue(key("a")).values["status"])
        assertTrue(result.applyLocally.isEmpty())
        // Выполненная уходит в общий файл — открытая копия там больше не останется
        assertTrue(result.remoteChanged)
        // И с другой стороны так же
        val other = SyncMerge.merge(state(listOf(recreated)), state(listOf(done)))
        assertEquals(listOf(done), other.applyLocally)
    }

    @Test
    fun reopenedTask_sameCreationDate_stillWins() {
        // Задачу просто открыли снова: время создания прежнее — побеждает более поздняя правка, как всегда
        val done = item(100, "status" to 3L, "creationDate" to 50L)
        val reopened = item(900, "status" to 0L, "creationDate" to 50L)
        val result = SyncMerge.merge(state(listOf(done)), state(listOf(reopened)))
        assertEquals(0L, result.merged.rows.getValue(key("a")).values["status"])
    }

    @Test
    fun recreatedUntouchedCopy_doesNotOverrideEditedEarlierOne() {
        // Телефон создал копию в полночь (50), в 100 её перенесли на другой день и подняли в списке. Десктоп, запущенный
        // позже, до первого обмена сам создал ту же копию (тот же id) в 800 — со днём и местом по правилу
        val edited = item(100, "repeatTemplateId" to "T", "status" to 0L, "creationDate" to 50L, "modificationDate" to 100L,
            "startDate" to 6L, "sortOrder" to -503L)
        val recreated = item(900, "repeatTemplateId" to "T", "status" to 0L, "creationDate" to 800L, "modificationDate" to 800L,
            "startDate" to 3L, "sortOrder" to 28L)
        val onDesktop = SyncMerge.merge(state(listOf(recreated)), state(listOf(edited)))
        assertEquals(listOf(edited), onDesktop.applyLocally)
        assertFalse(onDesktop.remoteChanged)
        val onPhone = SyncMerge.merge(state(listOf(edited)), state(listOf(recreated)))
        assertEquals(6L, onPhone.merged.rows.getValue(key("a")).values["startDate"])
        assertTrue(onPhone.applyLocally.isEmpty())
        assertTrue(onPhone.remoteChanged)
    }

    @Test
    fun recreatedCopy_itsChecklistFollowsTheEarlierCopy() {
        // В прежней копии отметили пункт; новая копия создала тот же пункт (тот же id) неотмеченным, но позже
        val edited = item(100, "repeatTemplateId" to "T", "creationDate" to 50L, "modificationDate" to 50L)
        val recreated = item(900, "repeatTemplateId" to "T", "creationDate" to 800L, "modificationDate" to 800L)
        val checked = other("checklist_items", "c", 120, "id" to "c", "itemId" to "a", "isCompleted" to 1L)
        val unchecked = other("checklist_items", "c", 900, "id" to "c", "itemId" to "a", "isCompleted" to 0L)
        val result = SyncMerge.merge(state(listOf(recreated, unchecked)), state(listOf(edited, checked)))
        assertEquals(1L, result.merged.rows.getValue(Key("checklist_items", "c")).values["isCompleted"])
    }

    @Test
    fun recreatedProjectCopy_itsTasksFollowTheEarlierCopy() {
        // Копию проекта создали здесь в 50, задачу в ней переименовали в 100. Там копию проекта создали заново в 800 —
        // у её задачи своей отметки повтора нет, а правка (800) позже создания (799, порядок задач шаблона)
        fun project(at: Long, created: Long) = other("items", "P", at, "id" to "P", "repeatTemplateId" to "T",
            "creationDate" to created, "modificationDate" to created)
        fun task(at: Long, created: Long, title: String) = other("items", "t", at, "id" to "t", "projectId" to "P",
            "creationDate" to created, "modificationDate" to at, "title" to title)
        val here = state(listOf(project(60, 50), task(100, 49, "переименована")))
        val there = state(listOf(project(800, 800), task(800, 799, "как в шаблоне")))
        val onPhone = SyncMerge.merge(here, there)
        assertEquals("переименована", onPhone.merged.rows.getValue(Key("items", "t")).values["title"])
        val onDesktop = SyncMerge.merge(there, here)
        assertEquals("переименована", onDesktop.merged.rows.getValue(Key("items", "t")).values["title"])
        assertEquals(setOf("P", "t"), onDesktop.applyLocally.map { it.key.id }.toSet())
    }

    @Test
    fun recreatedCopyEditedLater_lastEditWins() {
        // Новую копию уже правили (время правки позже создания) — это правка человека: решает время, как всегда
        val earlier = item(100, "repeatTemplateId" to "T", "status" to 0L, "creationDate" to 50L, "modificationDate" to 100L, "title" to "старое")
        val editedRecreated = item(900, "repeatTemplateId" to "T", "status" to 0L, "creationDate" to 800L, "modificationDate" to 900L, "title" to "новое")
        val result = SyncMerge.merge(state(listOf(earlier)), state(listOf(editedRecreated)))
        assertEquals("новое", result.merged.rows.getValue(key("a")).values["title"])
    }

    // ---------------------------------------------------------------- удалённая копия повтора, созданная заново

    @Test
    fun deletedRepeatCopy_recreatedOnOtherDevice_staysDeleted() {
        // Здесь копию удалили в 100; там, ещё не узнав, создали её заново в 300 (тот же вычисленный id)
        val recreated = item(300, "status" to 0L, "creationDate" to 300L)
        val result = SyncMerge.merge(state(deletions = listOf(deletion("a", 100))), state(listOf(recreated)))
        assertFalse(result.merged.rows.containsKey(key("a")))
        assertEquals(100L, result.merged.deletions.getValue(key("a")).deletedAt)
        assertTrue(result.applyLocally.isEmpty())
        assertTrue(result.remoteChanged)
    }

    @Test
    fun recreatedRepeatCopyHere_deletedThere_removedLocally() {
        val recreated = item(300, "status" to 0L, "creationDate" to 300L)
        val result = SyncMerge.merge(state(listOf(recreated)), state(deletions = listOf(deletion("a", 100))))
        assertEquals(listOf(key("a")), result.deleteLocally)
        assertFalse(result.merged.rows.containsKey(key("a")))
    }

    @Test
    fun taskEditedAfterDeletionElsewhere_stillComesBack() {
        // Задача была до удаления (создана раньше), её правили там позже — правка по-прежнему побеждает
        val edited = item(300, "status" to 0L, "creationDate" to 50L)
        val result = SyncMerge.merge(state(deletions = listOf(deletion("a", 100))), state(listOf(edited)))
        assertTrue(result.merged.rows.containsKey(key("a")))
    }

    @Test
    fun checklistAndTagsOfDeletedRepeatCopy_goWithIt() {
        val recreated = item(300, "status" to 0L, "creationDate" to 300L)
        val point = other("checklist_items", "p", 300, "id" to "p", "itemId" to "a")
        val link = other("item_tags", "a|t", 300, "itemId" to "a", "tagId" to "t")
        val result = SyncMerge.merge(state(deletions = listOf(deletion("a", 100))), state(listOf(recreated, point, link)))
        assertTrue(result.merged.rows.isEmpty())
        assertTrue(result.merged.deletions.containsKey(Key("checklist_items", "p")))
        assertTrue(result.merged.deletions.containsKey(Key("item_tags", "a|t")))
        assertTrue(result.applyLocally.isEmpty())
    }

    @Test
    fun todaySeenMark_survivesNewerCopyWithoutIt() {
        // Здесь нажали «OK» (отметка 200); там копию повтора создали позже, без отметки
        val seenHere = item(200, "todaySeenAt" to 200L, "creationDate" to 100L)
        val copyThere = item(300, "todaySeenAt" to 0L, "creationDate" to 300L)
        val result = SyncMerge.merge(state(listOf(seenHere)), state(listOf(copyThere)))
        val merged = result.merged.rows.getValue(key("a"))
        assertEquals(200L, merged.values["todaySeenAt"])
        assertEquals(301L, merged.updatedAt)
        assertTrue(result.remoteChanged)
        // Обменялись — второй раз ничего не меняется
        val again = SyncMerge.merge(state(listOf(merged)), state(listOf(merged)))
        assertTrue(again.applyLocally.isEmpty())
        assertFalse(again.remoteChanged)
    }

    @Test
    fun repeatCopyRecreatedAfterKnownDeletion_stays() {
        // Удаление уже было общим (в прошлом обмене); здесь копию того же дня создали снова — повтор включили
        // заново. Это не «воскрешение» с устройства, не знавшего об удалении: копия остаётся
        val base = state(deletions = listOf(deletion("a", 100)))
        val recreated = item(300, "status" to 0L, "creationDate" to 300L)
        val result = SyncMerge.merge(state(listOf(recreated)), state(deletions = listOf(deletion("a", 100))), base)
        assertTrue(result.merged.rows.containsKey(key("a")))
        assertTrue(result.deleteLocally.isEmpty())
    }

    @Test
    fun deletionTimes_keepOriginalTime_seedsWithoutMarkAreNotJournaled() {
        // Там удалили в 20 — у себя удаление пишется в журнал тем же временем, а не временем применения
        val deleted = SyncMerge.merge(state(listOf(row("a", 10))), state(deletions = listOf(deletion("a", 20))))
        assertEquals(mapOf(key("a") to 20L), deleted.deletionTimes)

        // Образец новой базы, которого в общем файле нет, убирается без записи в журнал; удалённый там — с его временем
        val local = state(listOf(row("seed_never", SyncMerge.SEED_TIME), row("seed_deleted", SyncMerge.SEED_TIME)))
        val remote = state(listOf(row("other", 600)), listOf(deletion("seed_deleted", 400)))
        val seeds = SyncMerge.merge(local, remote)
        assertEquals(setOf("seed_never", "seed_deleted"), seeds.deleteLocally.map { it.id }.toSet())
        assertEquals(mapOf(key("seed_deleted") to 400L), seeds.deletionTimes)
    }

    @Test
    fun tagRenamedThere_oldNameSetHere_followsTheTag() {
        // Прошлый обмен: тег «Дом» (id T), область и задача без тегов
        val tagWas = other("tags", "T", 5, "id" to "T", "title" to "Дом", "sortOrder" to 0L)
        val areaWas = other("areas", "ar", 5, "id" to "ar", "title" to "Быт", "cachedTags" to "")
        val itemWas = other("items", "it", 5, "id" to "it", "title" to "Задача", "cachedTags" to "")
        val base = state(listOf(tagWas, areaWas, itemWas))
        // Там тег переименовали; здесь, ещё не зная об этом, поставили прежнее название области и задаче
        val remote = state(listOf(tagWas.copy(updatedAt = 20, values = tagWas.values + ("title" to "Квартира") + ("updatedAt" to 20L)), areaWas, itemWas))
        val local = state(listOf(
            tagWas,
            areaWas.copy(updatedAt = 30, values = areaWas.values + ("cachedTags" to "Дом, Работа") + ("updatedAt" to 30L)),
            itemWas.copy(updatedAt = 30, values = itemWas.values + ("cachedTags" to "дом") + ("updatedAt" to 30L))
        ))

        val result = SyncMerge.merge(local, remote, base)
        assertEquals("Квартира, Работа", result.merged.rows[Key("areas", "ar")]?.values?.get("cachedTags"))
        assertEquals("Квартира", result.merged.rows[Key("items", "it")]?.values?.get("cachedTags"))
        // Исправленные записи — новые: применяются здесь и уходят в общий файл
        assertTrue(result.applyLocally.any { it.key == Key("areas", "ar") })
        assertTrue(result.remoteChanged)
    }

    @Test
    fun tagDeletedThere_nameAndLinkSetHere_goWithTheTag() {
        val tagWas = other("tags", "T", 5, "id" to "T", "title" to "Дом", "sortOrder" to 0L)
        val areaWas = other("areas", "ar", 5, "id" to "ar", "title" to "Быт", "cachedTags" to "")
        val base = state(listOf(tagWas, areaWas))
        val remote = State(mapOf(areaWas.key to areaWas), mapOf(tagWas.key to SyncDeletionMark(tagWas.key, 20)))
        val link = other("item_tags", "it|T", 30, "itemId" to "it", "tagId" to "T")
        val local = state(listOf(
            tagWas, link,
            areaWas.copy(updatedAt = 30, values = areaWas.values + ("cachedTags" to "Дом, Работа") + ("updatedAt" to 30L))
        ))

        val result = SyncMerge.merge(local, remote, base)
        assertEquals("Работа", result.merged.rows[Key("areas", "ar")]?.values?.get("cachedTags"))
        // Связь с удалённым тегом уходит вместе с ним
        assertFalse(result.merged.rows.containsKey(link.key))
        assertTrue(link.key in result.deleteLocally)
    }

    @Test
    fun oldTagNameTakenByAnotherTag_staysAsIs() {
        // Тег T переименовали, а название «Дом» завёл новый тег N — у области оно законно
        val tagWas = other("tags", "T", 5, "id" to "T", "title" to "Дом", "sortOrder" to 0L)
        val area = other("areas", "ar", 30, "id" to "ar", "title" to "Быт", "cachedTags" to "Дом")
        val base = state(listOf(tagWas))
        val remote = state(listOf(
            tagWas.copy(updatedAt = 20, values = tagWas.values + ("title" to "Квартира") + ("updatedAt" to 20L)),
            other("tags", "N", 25, "id" to "N", "title" to "Дом", "sortOrder" to 1L)
        ))

        val result = SyncMerge.merge(state(listOf(tagWas, area)), remote, base)
        assertEquals("Дом", result.merged.rows[Key("areas", "ar")]?.values?.get("cachedTags"))
    }
}
