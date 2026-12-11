package io.hibihako.app.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
internal data class TagEntity(
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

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
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

internal data class StoredAnniversary(
    val id: Long,
    val name: String,
    val epochDay: Long,
    val tag: String?,
)

@Dao
internal interface AnniversaryDao {
    @Query(
        """
        SELECT anniversaries.id, anniversaries.name, anniversaries.epochDay, tags.name AS tag
        FROM anniversaries LEFT JOIN tags ON tags.id = anniversaries.tagId
        """,
    )
    fun observeAll(): Flow<List<StoredAnniversary>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT id FROM tags WHERE name = :name")
    suspend fun findTagId(name: String): Long

    @Insert
    suspend fun insertAnniversary(anniversary: AnniversaryEntity)
}

@Database(entities = [AnniversaryEntity::class, TagEntity::class], version = 1)
internal abstract class AnniversaryDatabase : RoomDatabase() {
    abstract fun anniversaries(): AnniversaryDao

    companion object {
        fun open(context: Context): AnniversaryDatabase =
            Room.databaseBuilder(context.applicationContext, AnniversaryDatabase::class.java, "hibihako.db")
                .build()
    }
}

internal class AnniversaryRepository(private val database: AnniversaryDatabase) {
    private val dao = database.anniversaries()

    val records: Flow<List<StoredAnniversary>> = dao.observeAll()

    suspend fun add(name: String, date: LocalDate, tag: String?) {
        database.withTransaction {
            val tagId = tag?.let {
                val inserted = dao.insertTag(TagEntity(name = it))
                if (inserted == -1L) dao.findTagId(it) else inserted
            }
            dao.insertAnniversary(AnniversaryEntity(name = name, epochDay = date.toEpochDay(), tagId = tagId))
        }
    }
}
