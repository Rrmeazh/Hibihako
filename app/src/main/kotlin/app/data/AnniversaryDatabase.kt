package io.hibihako.app.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
internal data class TagEntity(
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

internal class DuplicateTagNameException : IllegalArgumentException("A tag with this name already exists")

internal data class AnniversaryStyle(
    @ColumnInfo(defaultValue = "0") val roundedCountdown: Boolean = false,
    @ColumnInfo(defaultValue = "1") val showTag: Boolean = true,
    @ColumnInfo(defaultValue = "1") val showBrand: Boolean = true,
) : java.io.Serializable

@Entity(
    tableName = "anniversaries",
    foreignKeys = [
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("tagId")],
)
internal data class AnniversaryEntity(
    val name: String,
    val epochDay: Long,
    val tagId: Long?,
    val backgroundColor: Int? = null,
    val backgroundPhoto: ByteArray? = null,
    @ColumnInfo(defaultValue = "''") val note: String = "",
    @Embedded val style: AnniversaryStyle = AnniversaryStyle(),
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

internal data class StoredAnniversary(
    val id: Long,
    val name: String,
    val epochDay: Long,
    val tag: String?,
    val tagId: Long?,
    val backgroundColor: Int?,
    val hasBackgroundPhoto: Boolean,
    val note: String,
    @Embedded val style: AnniversaryStyle,
)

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
            anniversaries.note, anniversaries.roundedCountdown, anniversaries.showTag, anniversaries.showBrand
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

    @Query("UPDATE anniversaries SET name = :name, epochDay = :epochDay, tagId = :tagId WHERE id = :id")
    suspend fun updateAnniversary(id: Long, name: String, epochDay: Long, tagId: Long?): Int

    @Query("DELETE FROM anniversaries WHERE id = :id")
    suspend fun deleteAnniversary(id: Long)
}

@Database(entities = [AnniversaryEntity::class, TagEntity::class], version = 3, exportSchema = false)
internal abstract class AnniversaryDatabase : RoomDatabase() {
    abstract fun anniversaries(): AnniversaryDao

    companion object {
        @Volatile private var instance: AnniversaryDatabase? = null
        private val addAnniversaryNote = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }

        private val addAnniversaryStyle = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN roundedCountdown INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN showTag INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN showBrand INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun open(context: Context): AnniversaryDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AnniversaryDatabase::class.java, "anniversaries.db",
            )
                .addMigrations(addAnniversaryNote, addAnniversaryStyle)
                .build()
                .also { instance = it }
        }
    }
}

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

    suspend fun save(id: Long?, name: String, date: LocalDate, tag: String?, defaultStyle: AnniversaryStyle) {
        database.withTransaction {
            val tagId = tag?.let {
                val inserted = dao.insertTag(TagEntity(name = it))
                if (inserted == -1L) dao.findTagId(it) else inserted
            }
            val epochDay = date.toEpochDay()
            if (id == null) {
                dao.insertAnniversary(
                    AnniversaryEntity(name = name, epochDay = epochDay, tagId = tagId, style = defaultStyle),
                )
            } else {
                check(dao.updateAnniversary(id, name, epochDay, tagId) == 1) {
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
