package com.example.bugtracker.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "issues",
    indices = [
        Index(value = ["serverId"]),
        Index(value = ["syncState"]),
        Index(value = ["pendingAction"]),
        Index(value = ["creationDate"])
    ]
)
data class IssueEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0L,

    val serverId: Long? = null,

    val title: String,
    val description: String,
    val priority: IssuePriority = IssuePriority.MEDIUM,
    val status: IssueStatus = IssueStatus.OPEN,
    val creationDate: Long = System.currentTimeMillis(),

    val updatedAt: Long = System.currentTimeMillis(),

    val syncState: SyncState = SyncState.PENDING,
    val pendingAction: PendingAction = PendingAction.CREATE,

    val retryCount: Int = 0,
    val lastSyncAttempt: Long? = null,

    val isDeleted: Boolean = false
)

enum class IssuePriority {
    LOW,
    MEDIUM,
    HIGH
}

enum class IssueStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
}

enum class SyncState {
    SYNCED,
    PENDING,
    FAILED
}

enum class PendingAction {
    NONE,
    CREATE,
    UPDATE,
    DELETE
}