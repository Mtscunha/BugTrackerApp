package com.example.bugtracker.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(
    entities = [IssueEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(AppDatabaseConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun issueDao(): IssueDao

    companion object {
        private const val DATABASE_NAME = "bug_tracker_database"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE
                    ?: buildDatabase(context.applicationContext).also {
                        INSTANCE = it
                    }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}

class AppDatabaseConverters {

    @TypeConverter
    fun fromIssuePriority(value: IssuePriority): String {
        return value.name
    }

    @TypeConverter
    fun toIssuePriority(value: String?): IssuePriority {
        return when (value.normalizeEnumValue()) {
            "LOW" -> IssuePriority.LOW
            "MEDIUM" -> IssuePriority.MEDIUM
            "HIGH" -> IssuePriority.HIGH
            else -> IssuePriority.MEDIUM
        }
    }

    @TypeConverter
    fun fromIssueStatus(value: IssueStatus): String {
        return value.name
    }

    @TypeConverter
    fun toIssueStatus(value: String?): IssueStatus {
        return when (value.normalizeEnumValue()) {
            "OPEN" -> IssueStatus.OPEN
            "IN_PROGRESS" -> IssueStatus.IN_PROGRESS
            "RESOLVED" -> IssueStatus.RESOLVED
            "CLOSED" -> IssueStatus.CLOSED
            else -> IssueStatus.OPEN
        }
    }

    @TypeConverter
    fun fromSyncState(value: SyncState): String {
        return value.name
    }

    @TypeConverter
    fun toSyncState(value: String?): SyncState {
        return when (value.normalizeEnumValue()) {
            "SYNCED" -> SyncState.SYNCED
            "PENDING" -> SyncState.PENDING
            "FAILED" -> SyncState.FAILED
            else -> SyncState.PENDING
        }
    }

    @TypeConverter
    fun fromPendingAction(value: PendingAction): String {
        return value.name
    }

    @TypeConverter
    fun toPendingAction(value: String?): PendingAction {
        return when (value.normalizeEnumValue()) {
            "NONE" -> PendingAction.NONE
            "CREATE" -> PendingAction.CREATE
            "UPDATE" -> PendingAction.UPDATE
            "DELETE" -> PendingAction.DELETE
            else -> PendingAction.NONE
        }
    }

    private fun String?.normalizeEnumValue(): String {
        return this
            ?.trim()
            ?.uppercase()
            ?.replace(" ", "_")
            ?.replace("-", "_")
            ?: ""
    }
}