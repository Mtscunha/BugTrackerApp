package com.example.bugtracker.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "issues")
data class IssueEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0,

    val serverId: Long? = null,

    val title: String,
    val description: String,
    val priority: String,
    val status: String,
    val creationDate: Long,

    val updatedAt: Long = System.currentTimeMillis(),

    val syncState: String = SyncState.PENDING,
    val pendingAction: String = PendingAction.CREATE,

    val retryCount: Int = 0,
    val lastSyncAttempt: Long? = null,

    val isDeleted: Boolean = false
)

object SyncState {
    const val SYNCED = "SYNCED"
    const val PENDING = "PENDING"
    const val FAILED = "FAILED"
}

object PendingAction {
    const val NONE = "NONE"
    const val CREATE = "CREATE"
    const val UPDATE = "UPDATE"
    const val DELETE = "DELETE"
}
