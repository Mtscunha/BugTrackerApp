package com.example.bugtracker.repository

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.bugtracker.database.IssueDao
import com.example.bugtracker.database.IssueEntity
import com.example.bugtracker.database.IssuePriority
import com.example.bugtracker.database.IssueStatus
import com.example.bugtracker.database.PendingAction
import com.example.bugtracker.database.SyncState
import com.example.bugtracker.network.IssueApiService
import com.example.bugtracker.worker.SyncWorker
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class IssueRepository(
    private val issueDao: IssueDao,
    private val apiService: IssueApiService,
    private val context: Context
) {

    val allIssues: Flow<List<IssueEntity>> =
        issueDao.getAllIssues()

    suspend fun createIssue(
        title: String,
        description: String,
        priority: IssuePriority,
        status: IssueStatus
    ) {
        val now = currentTime()

        val issue = IssueEntity(
            title = title,
            description = description,
            priority = priority,
            status = status,
            creationDate = now,
            updatedAt = now,
            syncState = SyncState.PENDING,
            pendingAction = PendingAction.CREATE
        )

        issueDao.insertIssue(issue)

        enqueueSync()
    }

    suspend fun updateIssue(issue: IssueEntity) {
        val pendingAction =
            if (issue.serverId == null) {
                PendingAction.CREATE
            } else {
                PendingAction.UPDATE
            }

        val updatedIssue = issue.copy(
            syncState = SyncState.PENDING,
            pendingAction = pendingAction,
            retryCount = 0,
            updatedAt = currentTime()
        )

        issueDao.updateIssue(updatedIssue)

        enqueueSync()
    }

    suspend fun deleteIssue(issue: IssueEntity) {
        if (issue.serverId == null) {
            issueDao.hardDeleteIssue(issue.localId)
            return
        }

        issueDao.markForDelete(
            localId = issue.localId,
            now = currentTime()
        )

        enqueueSync()
    }

    suspend fun syncAllIssues(): Boolean {
        val pushSuccess = syncPendingIssues()
        val pullSuccess = pullRemoteIssues()

        return pushSuccess && pullSuccess
    }

    suspend fun syncPendingIssues(): Boolean {
        val pendingIssues =
            issueDao.getIssuesPendingSync(MAX_RETRIES)

        var allSuccessful = true

        for (issue in pendingIssues) {
            try {
                when (issue.pendingAction) {
                    PendingAction.CREATE -> syncCreate(issue)
                    PendingAction.UPDATE -> syncUpdate(issue)
                    PendingAction.DELETE -> syncDelete(issue)
                    PendingAction.NONE -> Unit
                }
            } catch (exception: Exception) {
                allSuccessful = false

                Log.e(
                    TAG,
                    "Failed to sync issue. " +
                            "localId=${issue.localId}, " +
                            "action=${issue.pendingAction}",
                    exception
                )

                issueDao.markSyncFailed(
                    localId = issue.localId,
                    now = currentTime()
                )
            }
        }

        return allSuccessful
    }

    private suspend fun pullRemoteIssues(): Boolean {
        return try {
            val response = apiService.getIssues()

            if (!response.isSuccessful) {
                Log.e(
                    TAG,
                    "Remote pull failed. HTTP ${response.code()}"
                )
                return false
            }

            val remoteIssues = response.body().orEmpty()
            val now = currentTime()

            for (remoteIssue in remoteIssues) {
                val serverId = remoteIssue.id ?: continue

                val existingIssue =
                    issueDao.getIssueByServerId(serverId)

                val remoteEntity =
                    remoteIssue.toEntity()

                if (existingIssue == null) {
                    issueDao.insertIssue(
                        remoteEntity.copy(
                            updatedAt = now,
                            lastSyncAttempt = now,
                            syncState = SyncState.SYNCED,
                            pendingAction = PendingAction.NONE,
                            retryCount = 0,
                            isDeleted = false
                        )
                    )
                } else if (
                    existingIssue.pendingAction ==
                    PendingAction.NONE
                ) {
                    issueDao.updateIssue(
                        existingIssue.copy(
                            title = remoteEntity.title,
                            description = remoteEntity.description,
                            priority = remoteEntity.priority,
                            status = remoteEntity.status,
                            creationDate = remoteEntity.creationDate,
                            syncState = SyncState.SYNCED,
                            pendingAction = PendingAction.NONE,
                            retryCount = 0,
                            lastSyncAttempt = now,
                            updatedAt = now,
                            isDeleted = false
                        )
                    )
                }
            }

            true
        } catch (exception: Exception) {
            Log.e(
                TAG,
                "Network error while pulling remote issues.",
                exception
            )
            false
        }
    }

    private suspend fun syncCreate(issue: IssueEntity) {
        val response =
            apiService.createIssue(issue.toDto())

        if (!response.isSuccessful) {
            throw IllegalStateException(
                "Create sync failed. HTTP ${response.code()}"
            )
        }

        val createdIssue = response.body()
            ?: throw IllegalStateException(
                "Create sync failed. Empty response body."
            )

        val serverId = createdIssue.id
            ?: throw IllegalStateException(
                "Create sync failed. Missing server ID."
            )

        issueDao.markAsSynced(
            localId = issue.localId,
            serverId = serverId,
            now = currentTime()
        )

        Log.d(
            TAG,
            "Issue created remotely. " +
                    "localId=${issue.localId}, serverId=$serverId"
        )
    }

    private suspend fun syncUpdate(issue: IssueEntity) {
        val serverId = issue.serverId
            ?: throw IllegalStateException(
                "Cannot update issue without serverId."
            )

        val response = apiService.updateIssue(
            id = serverId,
            issue = issue.toDto()
        )

        if (!response.isSuccessful) {
            throw IllegalStateException(
                "Update sync failed. HTTP ${response.code()}"
            )
        }

        issueDao.markAsSynced(
            localId = issue.localId,
            serverId = serverId,
            now = currentTime()
        )

        Log.d(
            TAG,
            "Issue updated remotely. serverId=$serverId"
        )
    }

    private suspend fun syncDelete(issue: IssueEntity) {
        val serverId = issue.serverId
            ?: throw IllegalStateException(
                "Cannot delete issue without serverId."
            )

        val response =
            apiService.deleteIssue(serverId)

        if (
            response.isSuccessful ||
            response.code() == HTTP_NOT_FOUND
        ) {
            issueDao.hardDeleteIssue(issue.localId)

            Log.d(
                TAG,
                "Issue deleted remotely. serverId=$serverId"
            )
            return
        }

        throw IllegalStateException(
            "Delete sync failed. HTTP ${response.code()}"
        )
    }

    private fun enqueueSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest =
            OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    INITIAL_BACKOFF_SECONDS,
                    TimeUnit.SECONDS
                )
                .build()

        WorkManager
            .getInstance(context.applicationContext)
            .enqueueUniqueWork(
                SYNC_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                syncRequest
            )
    }

    private fun currentTime(): Long =
        System.currentTimeMillis()

    private companion object {
        const val TAG = "IssueRepository"
        const val MAX_RETRIES = 5
        const val INITIAL_BACKOFF_SECONDS = 30L
        const val HTTP_NOT_FOUND = 404
        const val SYNC_WORK_NAME =
            "bug_tracker_issue_sync"
    }
}