package com.example.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.backup.DriveBackupApi
import com.example.data.backup.DriveFiles
import com.example.data.backup.DriveHttpException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Синхронизация устройств через скрытую папку приложения на Google Drive: общий файл [DriveFiles.SYNC_NAME] со всеми
 * записями и журналом удалений. Один проход: найти файл, скачать (если он изменился с прошлого раза), слить со своим
 * состоянием ([SyncMerge]), применить у себя новое с других устройств и записать файл, если в нём не хватает своего.
 */
@Singleton
class SyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: DriveBackupApi,
    private val database: SyncDatabase
) {

    data class State(
        val enabled: Boolean = false,
        val busy: Boolean = false,
        /** Когда синхронизация последний раз прошла успешно (мс); null — ещё не было */
        val lastSyncAt: Long? = null,
        val error: Error? = null
    )

    /** NETWORK — нет интернета; SERVER — Google временно недоступен; ACCESS — доступ отозван; BAD_FILE — файл из новой версии */
    enum class Error { NETWORK, SERVER, ACCESS, BAD_FILE }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        State(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            lastSyncAt = prefs.getLong(KEY_LAST_SYNC, 0L).takeIf { it > 0 }
        )
    )
    val state: StateFlow<State> = _state.asStateFlow()

    /**
     * Первая синхронизация после запуска закончилась (удачно или нет) или синхронизация выключена. До неё автоматические
     * записи (копии повторов, [com.example.repeat.RepeatSync]) не начинаются: по базе, не знающей правок с других
     * устройств, они создавали лишние копии, и как более поздние правки перебивали чужие удаления и переносы
     */
    private val _firstPassDone = MutableStateFlow(!prefs.getBoolean(KEY_ENABLED, false))
    val firstPassDone: StateFlow<Boolean> = _firstPassDone.asStateFlow()

    /** Синхронизация не состоится (нет доступа к аккаунту) — ждать её не нужно */
    fun markFirstPassDone() {
        _firstPassDone.value = true
    }

    private val lock = Mutex()

    /** Последнее известное общее состояние — чтобы не скачивать файл, если он не менялся */
    private val cacheFile get() = File(context.filesDir, CACHE_NAME)

    /** Когда синхронизация сама изменила базу: эти изменения не повод синхронизироваться снова */
    @Volatile var lastAppliedAt: Long = 0L
        private set

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (!enabled) _firstPassDone.value = true
        _state.update { it.copy(enabled = enabled, error = null) }
        schedule(enabled)
    }

    fun reportError(error: Error) = _state.update { it.copy(error = error) }
    fun clearError() = _state.update { it.copy(error = null) }

    /**
     * База заменена резервной копией, приложение вот-вот перезапустится. До перезапуска не синхронизироваться:
     * открытая база закрыта, а публикация отката должна читать уже восстановленную базу.
     */
    @Volatile private var databaseReplaced = false

    /**
     * Вызывается перед заменой базы резервной копией. Копия должна вернуться в точности такой, какой её сохранили,
     * и на других устройствах тоже, — поэтому первая синхронизация после перезапуска не сливает её с общим файлом,
     * а публикует как откат ([publishRestore]). Момент отката выбирается сейчас: правки, сделанные после него (здесь
     * или на других устройствах, пока откат ждёт сети), новее и сохраняются; всё более раннее уступает копии.
     */
    suspend fun beforeRestore(token: String) = lock.withLock {
        databaseReplaced = true
        val remoteFile = runCatching { api.find(token, DriveFiles.SYNC_NAME) }.getOrNull()
        // Устройство не синхронизируется и общего файла нет — откатывать на других устройствах нечего
        if (!_state.value.enabled && remoteFile == null) return@withLock
        val local = runCatching { database.read() }.getOrNull()
        val remote = remoteFile?.let { runCatching { download(token, it.id) }.getOrNull() }
        cacheFile.delete()
        prefs.edit()
            .putLong(KEY_PENDING_RESTORE_AT, SyncRestore.restoreMoment(local, remote))
            .remove(KEY_REMOTE_MD5)
            .commit()
    }

    /** База заменена резервной копией, а откат ещё не опубликован ([beforeRestore]) */
    val hasPendingRestore: Boolean get() = prefs.getLong(KEY_PENDING_RESTORE_AT, 0L) > 0L

    /**
     * Один проход синхронизации; true — прошёл успешно. Если откат к резервной копии ещё не опубликован, проход только
     * публикует его — и при выключенной синхронизации ([SyncAutoRun] запускает его ради этого)
     */
    suspend fun sync(token: String): Boolean = lock.withLock {
        if (databaseReplaced) return@withLock false
        _state.update { it.copy(busy = true, error = null) }
        try {
            val restoreAt = prefs.getLong(KEY_PENDING_RESTORE_AT, 0L)
            if (restoreAt > 0L) return@withLock publishRestore(token, restoreAt)
            // Общее состояние прошлого обмена — по нему запись, правленная на обоих устройствах, сливается по полям
            val base = if (cacheFile.exists()) SyncCodec.decode(cacheFile.readBytes()) else null
            var attempt = 0
            var synced = false
            while (!synced) {
                attempt++
                val remoteFile = api.find(token, DriveFiles.SYNC_NAME)
                val cachedMd5 = prefs.getString(KEY_REMOTE_MD5, null)
                val remote: SyncMerge.State = when {
                    remoteFile == null -> SyncMerge.State.EMPTY
                    remoteFile.md5 != null && remoteFile.md5 == cachedMd5 && cacheFile.exists() ->
                        SyncCodec.decode(cacheFile.readBytes()) ?: download(token, remoteFile.id)
                    else -> download(token, remoteFile.id)
                } ?: run {
                    _state.update { it.copy(error = Error.BAD_FILE) }
                    return@withLock false
                }

                val now = System.currentTimeMillis()
                // Чтение, слияние и применение — без автоматических записей между ними ([SyncWriteLock])
                val (result, merged) = SyncWriteLock.mutex.withLock {
                    val result = SyncMerge.merge(database.read(), remote, base)
                    val merged = SyncMerge.pruneDeletions(result.merged, now)
                    if (result.applyLocally.isNotEmpty() || result.deleteLocally.isNotEmpty()) {
                        lastAppliedAt = now
                        database.apply(
                            result.applyLocally, result.deleteLocally,
                            pruneBefore = now - SyncMerge.DELETION_KEEP_MS, deletedAt = result.deletionTimes
                        )
                        // Экраны узнают о записи, когда она закончилась: окно «свои изменения» (SyncAutoRun) — от этого
                        // момента. От начала долгой записи оно успевало истечь, и синхронизация отменяла сама себя
                        lastAppliedAt = System.currentTimeMillis()
                    }
                    result to merged
                }

                val bytes = SyncCodec.encode(merged)
                if (result.remoteChanged || remoteFile == null) {
                    // Пока сливали, другое устройство могло записать общий файл — тогда слить заново с его версией:
                    // иначе эта выгрузка затёрла бы его правки (Drive не умеет «записать, только если не менялся»)
                    if (attempt < SYNC_ATTEMPTS && api.find(token, DriveFiles.SYNC_NAME)?.md5 != remoteFile?.md5) continue
                    uploadSyncBytes(token, bytes, remoteFile?.id)
                }
                // Запоминаем общее состояние и его отпечаток — в следующий раз без скачивания, если его никто не менял
                saveSyncCache(token, bytes, now)
                synced = true
            }
            true
        } catch (e: DriveHttpException) {
            _state.update { it.copy(error = if (e.isAccess) Error.ACCESS else Error.SERVER) }
            false
        } catch (e: java.io.IOException) {
            _state.update { it.copy(error = Error.NETWORK) }
            false
        } finally {
            _state.update { it.copy(busy = false) }
            _firstPassDone.value = true
        }
    }

    /**
     * Публикация отката к резервной копии с моментом [restoreAt] ([beforeRestore]). Записям копии — метка момента
     * отката, всему, чего в копии нет, — отметка удаления, и общий файл перезаписывается без слияния. Правки других
     * устройств, сделанные уже после отката, они выгрузят снова при своей синхронизации ([SyncMerge.merge] сохраняет
     * всё новее [SyncMerge.State.restoredAt]).
     */
    private suspend fun publishRestore(token: String, restoreAt: Long): Boolean {
        val remoteFile = api.find(token, DriveFiles.SYNC_NAME)
        val remote = remoteFile?.let { download(token, it.id) }
        // Общий файл из более новой версии приложения — как и при обычной синхронизации, не перезаписываем его
        if (remoteFile != null && remote == null) {
            _state.update { it.copy(error = Error.BAD_FILE) }
            return false
        }
        val prepared = SyncWriteLock.mutex.withLock {
            val prepared = SyncRestore.prepare(database.read(), previousRemote = remote, restoreAt = restoreAt)
            database.stampRestored(prepared)
            lastAppliedAt = System.currentTimeMillis()
            prepared
        }
        val bytes = SyncCodec.encode(prepared.state)
        uploadSyncBytes(token, bytes, remoteFile?.id)
        saveSyncCache(token, bytes, System.currentTimeMillis())
        prefs.edit().remove(KEY_PENDING_RESTORE_AT).apply()
        return true
    }

    private suspend fun uploadSyncBytes(token: String, bytes: ByteArray, existingId: String?) {
        val upload = File(context.cacheDir, DriveFiles.SYNC_NAME)
        try {
            upload.writeBytes(bytes)
            api.upload(token, upload, existingId, DriveFiles.SYNC_NAME)
        } finally {
            upload.delete()
        }
    }

    private suspend fun saveSyncCache(token: String, bytes: ByteArray, syncedAt: Long) {
        cacheFile.writeBytes(bytes)
        prefs.edit()
            .putString(KEY_REMOTE_MD5, api.find(token, DriveFiles.SYNC_NAME)?.md5)
            .putLong(KEY_LAST_SYNC, syncedAt)
            .apply()
        _state.update { it.copy(lastSyncAt = syncedAt) }
    }

    private suspend fun download(token: String, id: String): SyncMerge.State? {
        val target = File(context.cacheDir, "download_${DriveFiles.SYNC_NAME}")
        return try {
            api.download(token, id, target)
            SyncCodec.decode(target.readBytes())
        } finally {
            target.delete()
        }
    }

    /** Фоновая синхронизация каждые 15 минут (меньше WorkManager не позволяет), только с сетью */
    private fun schedule(enabled: Boolean) {
        val work = WorkManager.getInstance(context)
        if (!enabled) {
            work.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val PREFS = "drive_sync"
        const val KEY_ENABLED = "enabled"
        const val KEY_LAST_SYNC = "last_sync_at"
        const val KEY_REMOTE_MD5 = "remote_md5"
        /** Момент отката к резервной копии, который ещё не опубликован ([beforeRestore]) */
        const val KEY_PENDING_RESTORE_AT = "pending_restore_at"
        const val CACHE_NAME = "sync_state_cache.json.gz"
        const val WORK_NAME = "drive_sync"
        /** Сколько раз слить заново, если общий файл меняли, пока сливали */
        const val SYNC_ATTEMPTS = 3
    }
}
