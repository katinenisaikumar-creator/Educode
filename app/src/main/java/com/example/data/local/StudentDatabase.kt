package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AppNotificationEntity
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.ClassMembershipEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.ClassroomMessageEntity
import com.example.data.model.EducationEntity
import com.example.data.model.HighlightEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PersonalDocumentEntity
import com.example.data.model.QrAccessRequestEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.UserEntity

@Database(
    entities = [
        UserEntity::class,
        EducationEntity::class,
        SubjectEntity::class,
        AttendanceRecordEntity::class,
        CertificateEntity::class,
        PersonalDocumentEntity::class,
        ClassRoomEntity::class,
        ClassMembershipEntity::class,
        PdfFileEntity::class,
        HighlightEntity::class,
        QrAccessRequestEntity::class,
        SyncQueueEntity::class,
        AppNotificationEntity::class,
        ClassroomMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class StudentDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao

    companion object {
        @Volatile
        private var INSTANCE: StudentDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE classrooms ADD COLUMN themeColorHex INTEGER NOT NULL DEFAULT 4279855058")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS classroom_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        classCode TEXT NOT NULL,
                        senderDisplayName TEXT NOT NULL,
                        isComplaint INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): StudentDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudentDatabase::class.java,
                    "student_app_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
