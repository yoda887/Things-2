package com.example.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Резервная копия в Google Drive: разбор ответов Drive и правила восстановления. */
class DriveBackupTest {

    @Test
    fun parseList_newestFirst_ignoresBrokenEntries() {
        val body = """
            {"files": [
              {"id": "old", "modifiedTime": "2026-10-16T08:00:00.000Z", "size": "1000"},
              {"name": "no id"},
              {"id": "new", "modifiedTime": "2026-10-18T09:15:02.123Z", "size": "2048"}
            ]}
        """.trimIndent()
        val files = DriveFiles.parseList(body)
        assertEquals(listOf("new", "old"), files.map { it.id })
        assertEquals(2048L, files.first().size)
    }

    @Test
    fun parseList_emptyOrUnexpected() {
        assertEquals(emptyList<DriveFile>(), DriveFiles.parseList("""{"files": []}"""))
        assertEquals(emptyList<DriveFile>(), DriveFiles.parseList("""{"kind": "drive#fileList"}"""))
    }

    @Test
    fun parseIdAndTime() {
        assertEquals("abc", DriveFiles.parseId("""{"id": "abc"}"""))
        assertNull(DriveFiles.parseId("""{"name": "x"}"""))
        assertEquals(1792314902123L, DriveFiles.parseTime("2026-10-18T09:15:02.123Z"))
        assertNull(DriveFiles.parseTime("not a date"))
        assertNull(DriveFiles.parseTime(null))
    }

    @Test
    fun restorable_onlyAppDatabaseNotNewerThanCurrent() {
        val tables = setOf("items", "areas", "tags", "checklist_items")
        assertTrue(BackupRules.isRestorable(9, 9, tables))
        // Старую копию доведут миграции Room
        assertTrue(BackupRules.isRestorable(7, 9, tables))
        // Копия из более новой версии приложения — не восстанавливать
        assertFalse(BackupRules.isRestorable(10, 9, tables))
        // Не база приложения
        assertFalse(BackupRules.isRestorable(9, 9, setOf("android_metadata")))
        assertFalse(BackupRules.isRestorable(0, 9, tables))
    }

    @Test
    fun archives_onePerDay_keepTwoNewest() {
        val utc = java.time.ZoneOffset.UTC
        val at = java.time.Instant.parse("2026-12-15T22:30:00Z").toEpochMilli()
        assertEquals("things_backup_2026-12-15.db", DriveFiles.archiveName(at, utc))
        // Тот же день — перезаписать без архива; другой день — сначала архив
        assertFalse(DriveFiles.needsArchive(at, at + 3_600_000, utc))
        assertTrue(DriveFiles.needsArchive(at, at + 2 * 3_600_000, utc))
        // Основная копия в архивы не считается; остаются два самых новых дня
        val files = listOf("2026-12-13", "2026-12-15", "2026-12-14").map { DriveFile(it, null, null, name = "things_backup_$it.db") } +
            DriveFile("main", null, null, name = DriveFiles.BACKUP_NAME)
        assertEquals(listOf("2026-12-13"), DriveFiles.excessArchives(files).map { it.id })
        val parsed = DriveFiles.parseList("""{"files": [{"id": "a", "name": "things_backup_2026-12-15.db"}]}""")
        assertEquals("things_backup_2026-12-15.db", parsed.single().name)
    }
}
