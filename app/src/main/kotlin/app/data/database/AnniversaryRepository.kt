package io.hibihako.app.data.database

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import io.hibihako.app.data.reminder.ReminderSettings
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

internal class DuplicateTagNameException : IllegalArgumentException("A tag with this name already exists")

internal class AnniversaryRepository(private val database: AnniversaryDatabase) {
    private val dao = database.anniversaries()

    val records: Flow<List<StoredAnniversary>> = dao.observeAll()
    val tags: Flow<List<TagEntity>> = dao.observeTags()

    suspend fun snapshot(): AnniversarySnapshot = database.withTransaction {
        AnniversarySnapshot(dao.getTags(), dao.getAnniversaries())
    }

    suspend fun replaceAll(snapshot: AnniversarySnapshot): List<ByteArray> = database.withTransaction {
        val previousPhotos = dao.getBackgroundPhotos()
        dao.clearAnniversaries()
        dao.clearTags()
        dao.insertTags(snapshot.tags)
        dao.insertAnniversaries(snapshot.anniversaries)
        previousPhotos
    }

    suspend fun saveTag(id: Long?, name: String) {
        if (id == null) {
            if (dao.insertTag(TagEntity(name)) == -1L) throw DuplicateTagNameException()
        } else {
            val updated = try {
                dao.renameTag(id, name)
            } catch (_: SQLiteConstraintException) {
                throw DuplicateTagNameException()
            }
            check(updated == 1) { "Tag $id no longer exists" }
        }
    }

    suspend fun deleteTag(id: Long) {
        dao.deleteTag(id)
    }

    suspend fun backgroundPhotos(): List<ByteArray> = dao.getBackgroundPhotos()

    fun backgroundPhoto(id: Long): Flow<ByteArray?> = dao.observeBackgroundPhoto(id)

    suspend fun saveStyle(
        id: Long,
        style: AnniversaryStyle,
        replaceBackground: Boolean,
        color: Int?,
        photo: ByteArray?,
    ): ByteArray? = database.withTransaction {
        check(dao.setStyle(id, style.roundedCountdown, style.showTag, style.showBrand) == 1) {
            "Anniversary $id no longer exists"
        }
        if (!replaceBackground) return@withTransaction null
        val previousPhoto = dao.getBackgroundPhoto(id)
        check(dao.setBackground(id, color, photo) == 1) { "Anniversary $id no longer exists" }
        previousPhoto
    }

    suspend fun setNote(id: Long, note: String) {
        check(dao.setNote(id, note) == 1) { "Anniversary $id no longer exists" }
    }

    suspend fun save(
        id: Long?,
        name: String,
        date: LocalDate,
        tag: String?,
        defaultStyle: AnniversaryStyle,
        reminder: ReminderSettings,
    ) {
        require(reminder.valid())
        database.withTransaction {
            val tagId = tag?.let {
                val inserted = dao.insertTag(TagEntity(name = it))
                if (inserted == -1L) dao.findTagId(it) else inserted
            }
            val epochDay = date.toEpochDay()
            if (id == null) {
                dao.insertAnniversary(
                    AnniversaryEntity(name = name, epochDay = epochDay, tagId = tagId, style = defaultStyle, reminder = reminder),
                )
            } else {
                check(dao.updateAnniversary(AnniversaryEdit(id, name, epochDay, tagId, reminder)) == 1) {
                    "Anniversary ${id} no longer exists"
                }
            }
        }
    }

    suspend fun delete(id: Long): ByteArray? = database.withTransaction {
        val previousPhoto = dao.getBackgroundPhoto(id)
        dao.deleteAnniversary(id)
        previousPhoto
    }
}

internal data class AnniversarySnapshot(
    val tags: List<TagEntity>,
    val anniversaries: List<AnniversaryEntity>,
)
