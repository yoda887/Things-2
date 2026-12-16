package com.example.data.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** Файл резервной копии в скрытой папке приложения на Google Drive */
data class DriveFile(val id: String, val modifiedTime: String?, val size: Long?, val md5: String? = null, val name: String? = null)

/** Разбор ответов Drive REST v3 — без сети, закреплено тестами DriveBackupTest. */
object DriveFiles {

    /** Имя копии базы в скрытой папке приложения (appDataFolder) */
    const val BACKUP_NAME = "things_backup.db"

    /** Имя общего состояния синхронизации устройств там же */
    const val SYNC_NAME = "sync_state.json.gz"

    /**
     * Копии прошлых дней: «things_backup_2026-12-15.db» — основная копия, сохранённая перед тем, как её перезаписали
     * в другой день. Имя основной копии с этого префикса не начинается
     */
    const val ARCHIVE_PREFIX = "things_backup_"

    /** Сколько копий прошлых дней держать — вместе с основной три копии за разные дни */
    const val ARCHIVES_KEPT = 2

    /** Имя копии прошлого дня для основной копии, сделанной в [at] */
    fun archiveName(at: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String =
        ARCHIVE_PREFIX + java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate() + ".db"

    /** Основная копия из [at], перезаписываемая в [now], — из другого дня: её нужно сохранить копией прошлого дня */
    fun needsArchive(at: Long, now: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Boolean =
        java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate() != java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    /** Лишние копии прошлых дней: все, кроме [ARCHIVES_KEPT] самых новых (день — в имени) */
    fun excessArchives(files: List<DriveFile>): List<DriveFile> =
        files.filter { it.name?.startsWith(ARCHIVE_PREFIX) == true }.sortedByDescending { it.name }.drop(ARCHIVES_KEPT)

    private val json = Json { ignoreUnknownKeys = true }

    /** Ответ `files.list`: файлы копии, свежие сверху */
    fun parseList(body: String): List<DriveFile> {
        val root = json.parseToJsonElement(body) as? JsonObject ?: return emptyList()
        val files = root["files"] as? JsonArray ?: return emptyList()
        return files.mapNotNull { element ->
            val file = element as? JsonObject ?: return@mapNotNull null
            val id = file["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            DriveFile(
                id = id,
                modifiedTime = file["modifiedTime"]?.jsonPrimitive?.content,
                size = file["size"]?.jsonPrimitive?.longOrNull,
                md5 = file["md5Checksum"]?.jsonPrimitive?.content,
                name = file["name"]?.jsonPrimitive?.content
            )
        }.sortedByDescending { it.modifiedTime }
    }

    /** Ответ `about.get?fields=user(emailAddress)`: адрес аккаунта Google */
    fun parseEmail(body: String): String? =
        ((json.parseToJsonElement(body) as? JsonObject)?.get("user") as? JsonObject)?.get("emailAddress")?.jsonPrimitive?.content

    /** Ответ `files.create` / `files.update`: id файла */
    fun parseId(body: String): String? =
        (json.parseToJsonElement(body) as? JsonObject)?.get("id")?.jsonPrimitive?.content

    /** Время Drive (RFC 3339, «2026-10-18T09:15:02.123Z») — в миллисекундах; не разобрать — null */
    fun parseTime(value: String?): Long? = value?.let {
        runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull()
    }
}
