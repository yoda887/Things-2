package com.example.data.sync

/**
 * Подготовка базы и общего файла синхронизации после восстановления из резервной копии (`things_backup.db`).
 *
 * Откат к копии должен вернуть точное состояние на момент копии и перебить более поздние правки, удаления и новые
 * записи, накопившиеся в `sync_state.json.gz` и на других устройствах:
 * - всем живым записям копии выставляется единая метка `updatedAt` — момент отката, больше любой известной метки
 *   времени (пользовательские `creationDate` и `modificationDate` не трогаются);
 * - записи, созданные уже после резервной копии, помечаются удалёнными в `sync_deletions`, чтобы они не вернулись
 *   при синхронизации с других устройств;
 * - устаревшие отметки удаления из самой копии (для живых ключей или старше 90 дней) очищаются.
 *
 * Момент отката определяется один раз — когда пользователь восстанавливает копию ([restoreMoment]). Если выгрузить
 * общий файл сразу не удалось, повторная публикация берёт тот же момент: правки, сделанные уже после отката (здесь
 * или на других устройствах), новее его и не стираются.
 */
object SyncRestore {

    private const val UPDATED_AT = "updatedAt"
    private const val CLOCK_MARGIN_MS = 10_000L

    data class Prepared(
        val state: SyncMerge.State,
        val restoreAt: Long,
        val tombstonedKeys: Set<SyncMerge.Key>
    )

    /** Наибольшая метка времени (`updatedAt` или `deletedAt`) среди переданных состояний; `0L`, если их нет. */
    fun maxTimestamp(vararg states: SyncMerge.State?): Long {
        var maxTs = 0L
        for (state in states) {
            if (state == null) continue
            for (row in state.rows.values) {
                if (row.updatedAt > maxTs) maxTs = row.updatedAt
            }
            for (deletion in state.deletions.values) {
                if (deletion.deletedAt > maxTs) maxTs = deletion.deletedAt
            }
        }
        return maxTs
    }

    /**
     * Момент отката: не раньше [nowMillis] и с запасом позже всех известных событий [states] — запас покрывает
     * расхождение часов устройств, чтобы правки до отката гарантированно уступили копии.
     */
    fun restoreMoment(vararg states: SyncMerge.State?, nowMillis: Long = System.currentTimeMillis()): Long =
        maxOf(nowMillis, maxTimestamp(*states) + CLOCK_MARGIN_MS)

    /**
     * Подготавливает состояние [restored] к авторитативной публикации: перебивает [previousLocal] и [previousRemote]
     * по метке времени и добавляет удаления для записей, которых в копии нет.
     *
     * [restoreAt] — уже выбранный момент отката (повторная публикация); null — выбрать сейчас ([restoreMoment]).
     * Записи и события новее момента отката — правки, сделанные уже после него, — остаются как есть.
     */
    fun prepare(
        restored: SyncMerge.State,
        previousLocal: SyncMerge.State? = null,
        previousRemote: SyncMerge.State? = null,
        nowMillis: Long = System.currentTimeMillis(),
        restoreAt: Long? = null
    ): Prepared {
        val moment = restoreAt ?: restoreMoment(restored, previousLocal, previousRemote, nowMillis = nowMillis)

        val bumpedRows = HashMap<SyncMerge.Key, SyncMerge.SyncRow>(restored.rows.size)
        for ((key, row) in restored.rows) {
            bumpedRows[key] = if (row.updatedAt == SyncMerge.SEED_TIME || row.updatedAt > moment) {
                row
            } else {
                SyncMerge.SyncRow(
                    key = key,
                    updatedAt = moment,
                    values = row.values + (UPDATED_AT to moment)
                )
            }
        }

        val deletions = HashMap<SyncMerge.Key, SyncMerge.SyncDeletionMark>(restored.deletions.size)
        for ((key, mark) in restored.deletions) {
            if (key !in bumpedRows) {
                deletions[key] = mark
            }
        }

        val tombstonedKeys = HashSet<SyncMerge.Key>()
        for (prev in listOfNotNull(previousLocal, previousRemote)) {
            for ((key, row) in prev.rows) {
                // Запись новее отката создана уже после него — её не удаляем
                if (key !in bumpedRows && row.updatedAt <= moment) {
                    deletions[key] = SyncMerge.SyncDeletionMark(key, moment)
                    tombstonedKeys += key
                }
            }
        }

        val state = SyncMerge.pruneDeletions(
            SyncMerge.State(bumpedRows, deletions, restoredAt = moment),
            moment
        )
        return Prepared(state = state, restoreAt = moment, tombstonedKeys = tombstonedKeys)
    }
}
