package io.hibihako.app.data.database

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
internal data class TagEntity(
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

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
