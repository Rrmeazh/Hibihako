package io.hibihako.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.hibihako.app.data.reminder.ReminderDaysConverter
import kotlinx.coroutines.sync.Mutex

// Keep reminder delivery and file cleanup serialized with edits, backup and restore.
internal val dataMutex = Mutex()

@TypeConverters(ReminderDaysConverter::class)
@Database(entities = [AnniversaryEntity::class, TagEntity::class], version = 4, exportSchema = false)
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

        private val addReminders = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN reminderYearly INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN reminderMilestones INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN reminderCustom INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN reminderDays TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN reminderMinute INTEGER NOT NULL DEFAULT 540")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN lastReminderDay INTEGER")
            }
        }

        fun open(context: Context): AnniversaryDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AnniversaryDatabase::class.java, "anniversaries.db",
            )
                .addMigrations(addAnniversaryNote, addAnniversaryStyle, addReminders)
                .build()
                .also { instance = it }
        }
    }
}
