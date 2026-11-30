package com.example.data.local

import com.example.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Число пунктов чек-листа хранится в задаче (по нему строка рисует значок чек-листа), а сами пункты — отдельно.
 * У задач старого импорта (27.10) число записано без пунктов: значок есть, а в редакторе чек-листа нет. При запуске
 * числа пересчитываются по самим пунктам — только у задач, где они разошлись; правка уходит на другие устройства
 * обычной синхронизацией.
 */
@Singleton
class ChecklistCounterRepair @Inject constructor(
    private val taskDao: TaskDao,
    @ApplicationScope private val scope: CoroutineScope
) {
    fun start() {
        scope.launch { runCatching { taskDao.repairChecklistCounters() } }
    }
}
