package com.example.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.sync.SyncManager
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
 * Резервная копия базы в Google Drive: «Зберегти зараз», «Відновити з копії» и автоматическая копия раз в день
 * (WorkManager, только с сетью). На Drive — основная копия и до двух копий прошлых дней: запись в новый день сначала
 * сохраняет прежнюю основную копию копией её дня ([DriveBackupApi.archiveBeforeOverwrite]).
 */
@Singleton
class DriveBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: DriveBackupApi,
    private val database: DatabaseBackup,
    private val syncManager: SyncManager
) {

    /** Состояние для экрана настроек */
    data class State(
        val connected: Boolean = false,
        val autoBackup: Boolean = true,
        val busy: Boolean = false,
        /** Когда сделана копия на Drive (мс); null — копии нет или ещё не узнали */
        val remoteBackupAt: Long? = null,
        /** Аккаунт Google, к чьему Drive подключено приложение */
        val email: String? = null,
        /** На этом телефоне только образцы новой базы, а на Drive есть копия — предложить восстановить из неё */
        val offerRestore: Boolean = false,
        /** Копии на Drive, свежие сверху: основная и копии прошлых дней — из них выбирают, что восстановить */
        val backups: List<Backup> = emptyList(),
        val error: Error? = null
    )

    /** Копия на Drive: файл [id], сделана в [at] */
    data class Backup(val id: String, val at: Long)

    /** NETWORK — нет интернета; SERVER — Google временно недоступен; ACCESS — доступ отозван, подключить заново */
    enum class Error { NETWORK, SERVER, ACCESS, NO_BACKUP, BAD_BACKUP }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        State(
            connected = prefs.getBoolean(KEY_CONNECTED, false),
            autoBackup = prefs.getBoolean(KEY_AUTO, true),
            remoteBackupAt = prefs.getLong(KEY_REMOTE_AT, 0L).takeIf { it > 0 },
            email = prefs.getString(KEY_EMAIL, null)
        )
    )
    val state: StateFlow<State> = _state.asStateFlow()

    /** Одна операция с Drive за раз: ручная копия и фоновая не пишут одновременно */
    private val lock = Mutex()

    /** Доступ к Drive получен — копия становится автоматической, если она включена */
    suspend fun onConnected(token: String) {
        prefs.edit().putBoolean(KEY_CONNECTED, true).apply()
        _state.update { it.copy(connected = true, error = null) }
        schedule(_state.value.autoBackup)
        refresh(token)
    }

    /** Отключить: копия на Drive остаётся, автоматическая копия больше не идёт */
    fun disconnect() {
        prefs.edit().putBoolean(KEY_CONNECTED, false).remove(KEY_EMAIL).apply()
        _state.update { it.copy(connected = false, email = null, offerRestore = false, error = null) }
        schedule(false)
    }

    fun setAutoBackup(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO, enabled).apply()
        _state.update { it.copy(autoBackup = enabled) }
        schedule(enabled && _state.value.connected)
    }

    /** Узнать аккаунт, есть ли копия на Drive и когда она сделана, — и не новый ли это телефон */
    suspend fun refresh(token: String) = operation {
        val email = api.accountEmail(token)
        prefs.edit().putString(KEY_EMAIL, email).apply()
        val remoteAt = listBackups(token)
        _state.update { it.copy(email = email, offerRestore = remoteAt != null && database.hasOnlySeedData()) }
    }

    /** Записать копию базы на Drive (вместо прежней; прежняя из другого дня остаётся копией своего дня) */
    suspend fun backupNow(token: String): Boolean? = operation {
        val snapshot = database.snapshot()
        try {
            val existing = api.find(token)
            // Копия прошлого дня — по возможности: её сбой не должен помешать сохранить сегодняшнюю
            try {
                api.archiveBeforeOverwrite(token, existing)
            } catch (e: java.io.IOException) {
                android.util.Log.w("DriveBackup", "Archive of previous backup failed: ${e.message}")
            }
            api.upload(token, snapshot, existing?.id)
            if (listBackups(token) == null) remember(System.currentTimeMillis())
            _state.update { it.copy(offerRestore = false) }
            true
        } finally {
            snapshot.delete()
        }
    }

    /**
     * Заменить базу копией с Drive — [backupId] из [State.backups] или, без него, основной. Копия сначала скачивается и
     * проверяется; нынешняя база сохраняется на телефоне. true — база заменена, приложение нужно перезапустить ([restartApp]).
     */
    suspend fun restore(token: String, backupId: String? = null): Boolean? = operation {
        val remoteId = backupId ?: api.find(token)?.id
        if (remoteId == null) {
            _state.update { it.copy(error = Error.NO_BACKUP) }
            return@operation false
        }
        val downloaded = File(context.cacheDir, "restore_${DriveFiles.BACKUP_NAME}")
        try {
            api.download(token, remoteId, downloaded)
            if (!database.isRestorable(downloaded)) {
                _state.update { it.copy(error = Error.BAD_BACKUP) }
                return@operation false
            }
            // Синхронизация опубликует копию как откат, а не сольёт её с более поздними правками
            syncManager.beforeRestore(token)
            database.restore(downloaded)
            true
        } finally {
            downloaded.delete()
        }
    }

    /** Перезапуск приложения после восстановления: база закрыта, открыть заново можно только в новом процессе */
    fun restartApp() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(launch)
        Runtime.getRuntime().exit(0)
    }

    /** Google не дал доступ (отказ, приложение не зарегистрировано в Google Cloud, нет сети) */
    fun reportError(error: Error) = _state.update { it.copy(error = error) }

    /** Ошибка показана — убрать */
    fun clearError() = _state.update { it.copy(error = null) }

    /** Узнать копии на Drive — основную и прошлых дней; время основной (нет — null) */
    private suspend fun listBackups(token: String): Long? {
        val main = api.find(token)
        val remoteAt = DriveFiles.parseTime(main?.modifiedTime)
        remember(remoteAt)
        val backups = (listOfNotNull(main) + api.archives(token)).mapNotNull { file ->
            DriveFiles.parseTime(file.modifiedTime)?.let { Backup(file.id, it) }
        }
        _state.update { it.copy(backups = backups) }
        return remoteAt
    }

    private fun remember(remoteAt: Long?) {
        prefs.edit().putLong(KEY_REMOTE_AT, remoteAt ?: 0L).apply()
        _state.update { it.copy(remoteBackupAt = remoteAt, error = null) }
    }

    /** Операция с Drive: занятость для экрана, ошибки сети и доступа — в состояние, а не исключением */
    private suspend fun <T> operation(block: suspend () -> T): T? = lock.withLock {
        _state.update { it.copy(busy = true, error = null) }
        try {
            block()
        } catch (e: DriveHttpException) {
            _state.update { it.copy(error = if (e.isAccess) Error.ACCESS else Error.SERVER) }
            null
        } catch (e: java.io.IOException) {
            _state.update { it.copy(error = Error.NETWORK) }
            null
        } finally {
            _state.update { it.copy(busy = false) }
        }
    }

    private fun schedule(enabled: Boolean) {
        val work = WorkManager.getInstance(context)
        if (!enabled) {
            work.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build())
            .build()
        work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val PREFS = "drive_backup"
        const val KEY_CONNECTED = "connected"
        const val KEY_AUTO = "auto_backup"
        const val KEY_REMOTE_AT = "remote_backup_at"
        const val KEY_EMAIL = "account_email"
        const val WORK_NAME = "drive_backup_daily"
    }
}
