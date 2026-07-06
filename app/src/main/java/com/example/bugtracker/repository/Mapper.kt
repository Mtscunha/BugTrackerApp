package com.example.bugtracker.repository

import com.example.bugtracker.database.IssueEntity
import com.example.bugtracker.database.PendingAction
import com.example.bugtracker.database.SyncState
import com.example.bugtracker.network.IssueDto

fun IssueEntity.toDto(): IssueDto {
    return IssueDto(
        id = serverId,
        title = title,
        description = description,
        priority = priority,
        status = status,
        creationDate = creationDate
    )
}

fun IssueDto.toEntity(): IssueEntity {
    return IssueEntity(
        serverId = id,
        title = title,
        description = description,
        priority = priority,
        status = status,
        creationDate = creationDate,
        syncState = SyncState.SYNCED,
        pendingAction = PendingAction.NONE
    )
}
