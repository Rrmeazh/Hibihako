package io.hibihako.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
