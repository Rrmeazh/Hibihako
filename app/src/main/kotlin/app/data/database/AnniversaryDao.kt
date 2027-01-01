package io.hibihako.app.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.hibihako.app.data.storage.photoReferenceSize
import kotlinx.coroutines.flow.Flow

@Dao
internal interface AnniversaryDao {
    @Query("SELECT * FROM tags ORDER BY id")
    suspend fun getTags(): List<TagEntity>

    @Query("SELECT * FROM anniversaries ORDER BY id")
    suspend fun getAnniversaries(): List<AnniversaryEntity>

    // File references are "photo:" plus a UUID. Avoid loading legacy inline images during cleanup.
    @Query("SELECT backgroundPhoto FROM anniversaries WHERE length(backgroundPhoto) = $photoReferenceSize")
    suspend fun getBackgroundPhotos(): List<ByteArray>

    @Insert
    suspend fun insertTags(tags: List<TagEntity>)

    @Insert
    suspend fun insertAnniversaries(anniversaries: List<AnniversaryEntity>)

    @Query("DELETE FROM anniversaries")
    suspend fun clearAnniversaries()

    @Query("DELETE FROM tags")
    suspend fun clearTags()

    @Query(
        """
        SELECT anniversaries.id, anniversaries.name, anniversaries.epochDay, anniversaries.tagId, tags.name AS tag,
            anniversaries.backgroundColor, (anniversaries.backgroundPhoto IS NOT NULL) AS hasBackgroundPhoto,
            anniversaries.note, anniversaries.roundedCountdown, anniversaries.showTag, anniversaries.showBrand,
            reminderEnabled, reminderYearly, reminderMilestones, reminderCustom, reminderDays, reminderMinute, lastReminderDay
        FROM anniversaries LEFT JOIN tags ON tags.id = anniversaries.tagId
        ORDER BY anniversaries.id
        """,
    )
    fun observeAll(): Flow<List<StoredAnniversary>>

    @Query("SELECT * FROM tags ORDER BY name")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT backgroundPhoto FROM anniversaries WHERE id = :id")
    fun observeBackgroundPhoto(id: Long): Flow<ByteArray?>

    @Query("SELECT backgroundPhoto FROM anniversaries WHERE id = :id")
    suspend fun getBackgroundPhoto(id: Long): ByteArray?

    @Query("UPDATE anniversaries SET backgroundColor = :color, backgroundPhoto = :photo WHERE id = :id")
    suspend fun setBackground(id: Long, color: Int?, photo: ByteArray?): Int

    @Query("UPDATE anniversaries SET roundedCountdown = :rounded, showTag = :showTag, showBrand = :showBrand WHERE id = :id")
    suspend fun setStyle(id: Long, rounded: Boolean, showTag: Boolean, showBrand: Boolean): Int

    @Query("UPDATE anniversaries SET note = :note WHERE id = :id")
    suspend fun setNote(id: Long, note: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT id FROM tags WHERE name = :name")
    suspend fun findTagId(name: String): Long

    @Query("UPDATE tags SET name = :name WHERE id = :id")
    suspend fun renameTag(id: Long, name: String): Int

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTag(id: Long)

    @Insert
    suspend fun insertAnniversary(anniversary: AnniversaryEntity)

    @Update(entity = AnniversaryEntity::class)
    suspend fun updateAnniversary(edit: AnniversaryEdit): Int

    @Query(
        """
        SELECT id, name, epochDay, reminderEnabled, reminderYearly, reminderMilestones, reminderCustom,
            reminderDays, reminderMinute, lastReminderDay
        FROM anniversaries WHERE reminderEnabled = 1
        """,
    )
    suspend fun scheduledAnniversaries(): List<ScheduledAnniversary>

    @Query("UPDATE anniversaries SET lastReminderDay = :lastDay, reminderEnabled = :enabled WHERE id = :id")
    suspend fun recordReminder(id: Long, lastDay: Long?, enabled: Boolean)

    @Query("DELETE FROM anniversaries WHERE id = :id")
    suspend fun deleteAnniversary(id: Long)
}
