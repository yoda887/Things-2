package com.example.data.sync

import com.example.data.sync.SyncMerge.Key
import com.example.data.sync.SyncMerge.State
import com.example.data.sync.SyncMerge.SyncDeletionMark
import com.example.data.sync.SyncMerge.SyncRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Проверка строгого отката состояния синхронизации к резервной копии ([SyncRestore]). */
class SyncRestoreTest {

    private fun itemKey(id: String) = Key("items", id)

    private fun itemRow(
        id: String,
        title: String,
        updatedAt: Long,
        createdAt: Long = 500L,
        modifiedAt: Long = 900L,
        status: Long = 0L
    ) = SyncRow(
        key = itemKey(id),
        updatedAt = updatedAt,
        values = mapOf(
            "id" to id,
            "title" to title,
            "status" to status,
            "creationDate" to createdAt,
            "modificationDate" to modifiedAt,
            "updatedAt" to updatedAt
        )
    )

    private fun state(rows: List<SyncRow> = emptyList(), deletions: List<SyncDeletionMark> = emptyList()) =
        State(rows.associateBy { it.key }, deletions.associateBy { it.key })

    @Test
    fun backupRowDeletedAfterBackup_restoredOnOtherDeviceWithoutResurrectingDeletion() {
        val backup = state(rows = listOf(itemRow("a", "From Backup", updatedAt = 1_000L, createdAt = 500L)))
        val otherBase = backup
        val otherDevice = state(deletions = listOf(SyncDeletionMark(itemKey("a"), deletedAt = 2_000L)))

        val prepared = SyncRestore.prepare(backup, previousRemote = otherDevice, nowMillis = 2_500L)
        assertTrue(itemKey("a") !in prepared.state.deletions)

        val mergedOnOther = SyncMerge.merge(otherDevice, prepared.state, otherBase)
        assertEquals(listOf("From Backup"), mergedOnOther.applyLocally.map { it.values["title"] })
        assertTrue(mergedOnOther.deleteLocally.isEmpty())
        assertFalse(mergedOnOther.remoteChanged)
    }

    @Test
    fun backupRowEditedAfterBackup_revertedToExactBackupValues() {
        val backupRow = itemRow("a", "Original Title", updatedAt = 1_000L, createdAt = 500L, modifiedAt = 950L)
        val backup = state(rows = listOf(backupRow))
        val otherBase = backup
        val editedRow = itemRow("a", "Edited Later", updatedAt = 3_000L, createdAt = 500L, modifiedAt = 3_000L)
        val otherDevice = state(rows = listOf(editedRow))

        val prepared = SyncRestore.prepare(backup, previousRemote = otherDevice, nowMillis = 2_000L)
        assertTrue(prepared.restoreAt >= 13_000L)

        val mergedOnOther = SyncMerge.merge(otherDevice, prepared.state, otherBase)
        assertEquals(listOf("Original Title"), mergedOnOther.applyLocally.map { it.values["title"] })
        assertEquals(950L, mergedOnOther.applyLocally.single().values["modificationDate"])
        assertEquals(500L, mergedOnOther.applyLocally.single().values["creationDate"])
        assertEquals(prepared.restoreAt, mergedOnOther.merged.restoredAt)
        assertFalse(mergedOnOther.remoteChanged)
    }

    @Test
    fun postBackupCreatedRows_tombstonedAndDeletedOnOtherDevice() {
        val backup = state(rows = listOf(itemRow("keep", "Keep", updatedAt = 1_000L)))
        val localBeforeRestore = state(
            rows = listOf(
                itemRow("keep", "Keep", updatedAt = 1_000L),
                itemRow("created_local", "Created Local", updatedAt = 4_000L, createdAt = 4_000L)
            )
        )
        val remoteBeforeRestore = state(
            rows = listOf(
                itemRow("keep", "Keep", updatedAt = 1_000L),
                itemRow("created_remote", "Created Remote", updatedAt = 5_000L, createdAt = 5_000L)
            )
        )

        val prepared = SyncRestore.prepare(
            restored = backup,
            previousLocal = localBeforeRestore,
            previousRemote = remoteBeforeRestore,
            nowMillis = 6_000L
        )
        assertEquals(setOf(itemKey("created_local"), itemKey("created_remote")), prepared.tombstonedKeys)

        val mergedOnOther = SyncMerge.merge(remoteBeforeRestore, prepared.state, remoteBeforeRestore)
        assertEquals(listOf(itemKey("created_remote")), mergedOnOther.deleteLocally)
        assertFalse(mergedOnOther.remoteChanged)
        assertEquals(setOf(itemKey("keep")), mergedOnOther.merged.rows.keys)
    }

    @Test
    fun repeatingTaskCompletedAfterBackup_revertedToOpen() {
        val backup = state(rows = listOf(itemRow("rep_1", "Daily", updatedAt = 1_000L, createdAt = 500L, status = 0L)))
        val completedLater = state(rows = listOf(itemRow("rep_1", "Daily", updatedAt = 2_000L, createdAt = 500L, status = 3L)))

        val prepared = SyncRestore.prepare(backup, previousRemote = completedLater, nowMillis = 2_100L)
        val mergedOnOther = SyncMerge.merge(completedLater, prepared.state, completedLater)

        assertEquals(1, mergedOnOther.applyLocally.size)
        assertEquals(0L, mergedOnOther.applyLocally.single().values["status"])
        assertFalse(mergedOnOther.remoteChanged)
    }

    @Test
    fun seedsPreservedAndOldHistoricalDeletionsPruned() {
        val now = SyncMerge.DELETION_KEEP_MS + 100_000L
        val seedRow = itemRow("seed_1", "Sample", updatedAt = SyncMerge.SEED_TIME, createdAt = 1L, modifiedAt = 1L)
        val oldDel = SyncDeletionMark(itemKey("old_del"), deletedAt = 100L)
        val recentDel = SyncDeletionMark(itemKey("recent_del"), deletedAt = now - 5_000L)
        val liveButMarkedDeleted = SyncDeletionMark(itemKey("seed_1"), deletedAt = now - 1_000L)

        val backup = state(rows = listOf(seedRow), deletions = listOf(oldDel, recentDel, liveButMarkedDeleted))
        val prepared = SyncRestore.prepare(backup, nowMillis = now)

        assertEquals(SyncMerge.SEED_TIME, prepared.state.rows[itemKey("seed_1")]?.updatedAt)
        assertEquals(setOf(itemKey("recent_del")), prepared.state.deletions.keys)
    }

    @Test
    fun offlinePreRestoreTask_deletedOnOtherDeviceWithoutReuploading() {
        val backup = state(rows = listOf(itemRow("keep", "Keep", updatedAt = 1_000L)))
        val prepared = SyncRestore.prepare(backup, previousRemote = backup, nowMillis = 10_000L)

        // Второе устройство создало задачу офлайн до отката — её нет ни в previousLocal, ни в previousRemote
        val otherDevice = state(
            rows = listOf(
                itemRow("keep", "Keep", updatedAt = 1_000L),
                itemRow("offline_new", "Created Offline", updatedAt = 5_000L, createdAt = 5_000L)
            )
        )
        val mergedOnOther = SyncMerge.merge(otherDevice, prepared.state, base = backup)
        assertEquals(listOf(itemKey("offline_new")), mergedOnOther.deleteLocally)
        assertEquals(setOf(itemKey("keep")), mergedOnOther.merged.rows.keys)
        assertFalse(mergedOnOther.remoteChanged)
    }

    @Test
    fun postRestoreEditAfterRestoreAt_preservedOnMerge() {
        val backup = state(rows = listOf(itemRow("keep", "Keep", updatedAt = 1_000L)))
        val prepared = SyncRestore.prepare(backup, previousRemote = backup, nowMillis = 10_000L)

        val preRestoreEdit = itemRow("pre", "Pre Edit", updatedAt = prepared.restoreAt - 100L)
        val postRestoreEdit = itemRow("keep", "Edited After Restore", updatedAt = prepared.restoreAt + 500L)
        val otherDevice = state(rows = listOf(preRestoreEdit, postRestoreEdit))

        val mergedOnOther = SyncMerge.merge(otherDevice, prepared.state, backup)
        assertEquals(listOf(itemKey("pre")), mergedOnOther.deleteLocally)
        assertEquals("Edited After Restore", mergedOnOther.merged.rows[itemKey("keep")]?.values?.get("title"))
        assertEquals(prepared.restoreAt, mergedOnOther.merged.restoredAt)
        assertTrue(mergedOnOther.remoteChanged)
    }

    @Test
    fun delayedPublish_keepsMomentOfRestore_postRestoreWorkSurvives() {
        // Откат выбрал момент 10_000, выгрузить сразу не удалось. До повторной публикации второе устройство
        // успело выгрузить правку и новую задачу — уже после отката
        val restoreAt = 10_000L
        val restoredLocal = state(
            rows = listOf(
                itemRow("keep", "Keep", updatedAt = restoreAt),
                itemRow("local_after", "Local After Restore", updatedAt = 12_000L)
            )
        )
        val remoteNow = state(
            rows = listOf(
                itemRow("keep", "Edited On Other After Restore", updatedAt = 11_000L),
                itemRow("other_after", "Created On Other After Restore", updatedAt = 11_500L),
                itemRow("other_before", "Created On Other Before Restore", updatedAt = 4_000L)
            )
        )

        val prepared = SyncRestore.prepare(restoredLocal, previousRemote = remoteNow, nowMillis = 50_000L, restoreAt = restoreAt)

        // Момент отката не сдвинулся на время публикации, правка этого устройства после отката не перештампована
        assertEquals(restoreAt, prepared.restoreAt)
        assertEquals(12_000L, prepared.state.rows[itemKey("local_after")]?.updatedAt)
        // Удаляется только то, что появилось до отката; созданное после — нет
        assertEquals(setOf(itemKey("other_before")), prepared.tombstonedKeys)

        // Второе устройство принимает откат: всё своё после отката сохраняет и выгружает заново
        val mergedOnOther = SyncMerge.merge(remoteNow, prepared.state, base = remoteNow)
        assertEquals(listOf(itemKey("other_before")), mergedOnOther.deleteLocally)
        assertEquals("Edited On Other After Restore", mergedOnOther.merged.rows[itemKey("keep")]?.values?.get("title"))
        assertTrue(itemKey("other_after") in mergedOnOther.merged.rows)
        assertTrue(itemKey("local_after") in mergedOnOther.merged.rows)
        assertTrue(mergedOnOther.remoteChanged)
    }

    @Test
    fun deletedInBackup_aliveElsewhere_staysDeleted() {
        // В копии запись удалена (старая отметка), а на другом устройстве до отката она жива с более новой меткой
        val backup = state(deletions = listOf(SyncDeletionMark(itemKey("gone"), deletedAt = 1_000L)))
        val remote = state(rows = listOf(itemRow("gone", "Alive Elsewhere", updatedAt = 3_000L)))

        val prepared = SyncRestore.prepare(backup, previousRemote = remote, nowMillis = 4_000L)
        assertEquals(prepared.restoreAt, prepared.state.deletions[itemKey("gone")]?.deletedAt)

        val mergedOnOther = SyncMerge.merge(remote, prepared.state, base = remote)
        assertEquals(listOf(itemKey("gone")), mergedOnOther.deleteLocally)
    }
}
