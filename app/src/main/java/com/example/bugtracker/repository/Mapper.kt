package com.example.bugtracker.repository

import com.example.bugtracker.database.IssueEntity
import com.example.bugtracker.database.IssuePriority
import com.example.bugtracker.database.IssueStatus
import com.example.bugtracker.database.PendingAction
import com.example.bugtracker.database.SyncState
import com.example.bugtracker.network.IssueDto

fun IssueEntity.toDto(): IssueDto {
    return IssueDto(
        id = serverId,
        title = title,
        description = description,
        priority = priority.name,
        status = status.name,
        creationDate = creationDate
    )
}

fun IssueDto.toEntity(): IssueEntity {
    val now = System.currentTimeMillis()

    return IssueEntity(
        serverId = id,
        title = title,
        description = description,
        priority = priority.toIssuePriority(),
        status = status.toIssueStatus(),
        creationDate = if (creationDate > 0L) creationDate else now,
        updatedAt = now,
        syncState = SyncState.SYNCED,
        pendingAction = PendingAction.NONE,
        retryCount = 0,
        lastSyncAttempt = now,
        isDeleted = false
    )
}

private fun String.toIssuePriority(): IssuePriority {
    return when (normalizeEnumValue()) {
        "LOW" -> IssuePriority.LOW
        "MEDIUM" -> IssuePriority.MEDIUM
        "HIGH" -> IssuePriority.HIGH
        else -> IssuePriority.MEDIUM
    }
}

private fun String.toIssueStatus(): IssueStatus {
    return when (normalizeEnumValue()) {
        "OPEN" -> IssueStatus.OPEN
        "IN_PROGRESS" -> IssueStatus.IN_PROGRESS
        "RESOLVED" -> IssueStatus.RESOLVED
        "CLOSED" -> IssueStatus.CLOSED
        else -> IssueStatus.OPEN
    }
}

private fun String.normalizeEnumValue(): String {
    return trim()
        .uppercase()
        .replace(" ", "_")
        .replace("-", "_")
}