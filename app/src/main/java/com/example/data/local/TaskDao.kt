package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.example.data.model.Area
import com.example.data.model.Item
import com.example.data.model.Tag
import com.example.data.model.ItemTag
import com.example.data.model.ChecklistItem
import com.example.data.model.RecurrenceRule
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    // ПОВТОРЫ: правило повтора шаблона и копии шаблона
    @Query("SELECT * FROM recurrence_rules")
    suspend fun getAllRecurrenceRules(): List<RecurrenceRule>

    @Query("SELECT * FROM recurrence_rules")
    fun getAllRecurrenceRulesFlow(): Flow<List<RecurrenceRule>>

    @Upsert
    suspend fun upsertRecurrenceRule(rule: RecurrenceRule)

    @Query("SELECT * FROM recurrence_rules WHERE templateId = :templateId LIMIT 1")
    suspend fun getRecurrenceRuleOf(templateId: String): RecurrenceRule?

    @Query("DELETE FROM recurrence_rules WHERE templateId = :templateId")
    suspend fun deleteRecurrenceRulesOf(templateId: String)

    /** Копии шаблона (задачи или проекты); задачи внутри шаблона проекта ссылаются на него же, но копиями не являются */
    @Query("SELECT * FROM items WHERE repeatTemplateId = :templateId AND type != ${Item.TYPE_TEMPLATE}")
    suspend fun getRepeatCopiesOf(templateId: String): List<Item>

    /** Всё внутри проекта: задачи и заголовки */
    @Query("SELECT * FROM items WHERE projectId = :projectId")
    suspend fun getItemsOfProject(projectId: String): List<Item>

    // ITEMS (Single Table Inheritance: type 0=task, 1=project, 2=heading, 3=template, 4=project template)
    @Query("SELECT * FROM items ORDER BY sortOrder ASC, creationDate DESC")
    fun getAllItems(): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItemById(id: String): Item?

    //@Insert(onConflict = OnConflictStrategy.REPLACE)
    @Upsert
    suspend fun insertItem(item: Item)

    //@Insert(onConflict = OnConflictStrategy.REPLACE)
    @Upsert
    suspend fun insertItems(items: List<Item>)

    @Delete
    suspend fun deleteItem(item: Item)

    @Delete
    suspend fun deleteItems(items: List<Item>)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteItemById(id: String)

    @Query("SELECT * FROM items WHERE id IN (:ids)")
    suspend fun getItemsByIds(ids: List<String>): List<Item>

    @Query("DELETE FROM items WHERE id IN (:ids)")
    suspend fun deleteItemsByIds(ids: List<String>)

    @Query("SELECT * FROM items WHERE googleTaskId = :googleTaskId")
    suspend fun getItemByGoogleTaskId(googleTaskId: String): Item?

    @Query("SELECT * FROM items WHERE googleTaskId IS NULL AND type = ${Item.TYPE_TASK}")
    suspend fun getUnsyncedTasks(): List<Item>

    @Query("SELECT * FROM items WHERE googleTaskListId IS NULL AND type = ${Item.TYPE_PROJECT}")
    suspend fun getUnsyncedProjects(): List<Item>

    // AREAS
    @Query("SELECT * FROM areas ORDER BY sortOrder ASC")
    fun getAllAreasFlow(): Flow<List<Area>>

    @Query("SELECT * FROM areas ORDER BY sortOrder ASC")
    suspend fun getAllAreas(): List<Area>

    @Query("SELECT * FROM areas WHERE id = :id")
    suspend fun getAreaById(id: String): Area?

    @Upsert
    suspend fun insertArea(area: Area)

    @Delete
    suspend fun deleteArea(area: Area)

    // CHECKLIST ITEMS
    @Query("SELECT * FROM checklist_items ORDER BY sortOrder ASC")
    fun getAllChecklistItemsFlow(): Flow<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items ORDER BY sortOrder ASC")
    suspend fun getAllChecklistItems(): List<ChecklistItem>

    @Query("SELECT * FROM checklist_items WHERE itemId = :itemId ORDER BY sortOrder ASC")
    suspend fun getChecklistItemsByItemId(itemId: String): List<ChecklistItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(checklistItem: ChecklistItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(checklistItems: List<ChecklistItem>)

    @Query("DELETE FROM checklist_items WHERE itemId = :itemId")
    suspend fun deleteChecklistItemsByItemId(itemId: String)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun deleteChecklistItemById(id: String)

    @Query("DELETE FROM checklist_items WHERE itemId = :itemId AND id NOT IN (:keptIds)")
    suspend fun deleteRemovedChecklistItems(itemId: String, keptIds: List<String>)

    @Query("UPDATE items SET checklistItemsCount = :total, openChecklistItemsCount = :open WHERE id = :itemId")
    suspend fun updateChecklistCounters(itemId: String, total: Int, open: Int)

    /**
     * Счётчики пунктов чек-листа — по самим пунктам, только где они разошлись (ChecklistCounterRepair). Возвращает,
     * у скольких задач исправлено.
     */
    @Query(
        "UPDATE items SET " +
            "checklistItemsCount = (SELECT COUNT(*) FROM checklist_items c WHERE c.itemId = items.id), " +
            "openChecklistItemsCount = (SELECT COUNT(*) FROM checklist_items c WHERE c.itemId = items.id AND c.isCompleted = 0) " +
            "WHERE checklistItemsCount != (SELECT COUNT(*) FROM checklist_items c WHERE c.itemId = items.id) " +
            "OR openChecklistItemsCount != (SELECT COUNT(*) FROM checklist_items c WHERE c.itemId = items.id AND c.isCompleted = 0)"
    )
    suspend fun repairChecklistCounters(): Int

    /** Отметка «видели в «Сегодня»» — только это поле, остальное в задачах не трогается ([at] — не раньше прежней) */
    @Query("UPDATE items SET todaySeenAt = :at WHERE id IN (:ids) AND todaySeenAt < :at")
    suspend fun markTodaySeen(ids: List<String>, at: Long)

    @Query("SELECT COUNT(*) FROM checklist_items WHERE itemId = :itemId")
    suspend fun getTotalChecklistCount(itemId: String): Int

    @Query("SELECT COUNT(*) FROM checklist_items WHERE itemId = :itemId AND isCompleted = 0")
    suspend fun getOpenChecklistCount(itemId: String): Int

    // TAGS & ITEM TAGS
    @Query("SELECT * FROM tags ORDER BY sortOrder ASC")
    fun getAllTagsFlow(): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE parentId IS NULL ORDER BY sortOrder ASC")
    fun observeGroups(): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE parentId = :parentId ORDER BY sortOrder ASC")
    fun observeByParent(parentId: String): Flow<List<Tag>>

    @Query("SELECT * FROM tags ORDER BY sortOrder ASC")
    suspend fun getAllTags(): List<Tag>

    // Upsert, а не REPLACE: REPLACE удаляет строку тега и вставляет заново, и внешний ключ
    // item_tags каскадно удалял бы все связи задач с этим тегом при каждом переименовании,
    // переносе в группу или перестановке
    @Upsert
    suspend fun insertTag(tag: Tag)

    @Delete
    suspend fun deleteTag(tag: Tag)

    // [ИЗМЕНЕНИЕ]: Добавлена поддержка пакетной вставки тегов
    @Upsert
    suspend fun insertTags(tags: List<Tag>)

    @Query("UPDATE tags SET parentId = :newParentId WHERE parentId = :oldParentId")
    suspend fun reparentTags(oldParentId: String, newParentId: String?)

    @Query("SELECT * FROM item_tags")
    suspend fun getAllItemTags(): List<ItemTag>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getTagById(id: String): Tag?

    // [ИЗМЕНЕНИЕ]: Добавлены методы для каскадной рекурсивной логики тегов
    @Query("SELECT * FROM items ORDER BY sortOrder ASC, creationDate DESC")
    suspend fun getAllItemsSync(): List<Item>

    @Query("SELECT itemId FROM item_tags WHERE tagId = :tagId")
    suspend fun getItemIdsByTagId(tagId: String): List<String>

    @Query("SELECT t.* FROM tags t INNER JOIN item_tags it ON t.id = it.tagId WHERE it.itemId = :itemId ORDER BY t.sortOrder ASC")
    suspend fun getTagsByItemId(itemId: String): List<Tag>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItemTag(itemTag: ItemTag)

    @Query("DELETE FROM item_tags WHERE itemId = :itemId")
    suspend fun deleteItemTagsByItemId(itemId: String)
}
