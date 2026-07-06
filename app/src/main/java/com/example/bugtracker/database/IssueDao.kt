package com.example.bugtracker.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IssueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssue(issue: IssueEntity): Long

    @Update
    suspend fun updateIssue(issue: IssueEntity)

    @Query(
        """
        SELECT * FROM issues
        WHERE isDeleted = 0
        ORDER BY creationDate DESC
        """
    )
    fun getAllIssues(): Flow<List<IssueEntity>>

    @Query(
        """
        SELECT * FROM issues
        WHERE localId = :localId
        LIMIT 1
        """
    )
    suspend fun getIssueById(localId: Long): IssueEntity?

    @Query(
        """
        SELECT * FROM issues
        WHERE serverId = :serverId
        LIMIT 1
        """
    )
    suspend fun getIssueByServerId(serverId: Long): IssueEntity?

    @Query(
        """
        SELECT * FROM issues
        WHERE pendingAction != 'NONE'
        AND syncState IN ('PENDING', 'FAILED')
        AND retryCount < :maxRetries
        ORDER BY updatedAt ASC
        """
    )
    suspend fun getIssuesPendingSync(maxRetries: Int): List<IssueEntity>

    @Query(
        """
        UPDATE issues
        SET serverId = :serverId,
            syncState = 'SYNCED',
            pendingAction = 'NONE',
            retryCount = 0,
            lastSyncAttempt = :now,
            updatedAt = :now,
            isDeleted = 0
        WHERE localId = :localId
        """
    )
    suspend fun markAsSynced(
        localId: Long,
        serverId: Long?,
        now: Long
    )

    @Query(
        """
        UPDATE issues
        SET syncState = 'FAILED',
            retryCount = retryCount + 1,
            lastSyncAttempt = :now,
            updatedAt = :now
        WHERE localId = :localId
        """
    )
    suspend fun markSyncFailed(
        localId: Long,
        now: Long
    )

    @Query(
        """
        UPDATE issues
        SET isDeleted = 1,
            syncState = 'PENDING',
            pendingAction = 'DELETE',
            retryCount = 0,
            lastSyncAttempt = :now,
            updatedAt = :now
        WHERE localId = :localId
        """
    )
    suspend fun markForDelete(
        localId: Long,
        now: Long
    )

    @Query(
        """
        DELETE FROM issues
        WHERE localId = :localId
        """
    )
    suspend fun hardDeleteIssue(localId: Long)
}