package com.example.bugtracker.repository

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.bugtracker.database.IssueDao
import com.example.bugtracker.database.IssueEntity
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

    val allIssues: Flow<List<IssueEntity>> = issueDao.getAllIssues()

    suspend fun createIssue(
        title: String,
        description: String,
        priority: String,
        status: String
    ) {
        val issue = IssueEntity(
            title = title,
            description = description,
            priority = priority,
            status = status,
            creationDate = System.currentTimeMillis(),
            syncState = SyncState.PENDING,
            pendingAction = PendingAction.CREATE
        )

        issueDao.insertIssue(issue)
        enqueueSync()
    }

    suspend fun updateIssue(issue: IssueEntity) {
        val action = if (issue.serverId == null) {
            PendingAction.CREATE
        } else {
            PendingAction.UPDATE
        }

        val updatedIssue = issue.copy(
            syncState = SyncState.PENDING,
            pendingAction = action,
            updatedAt = System.currentTimeMillis()
        )

        issueDao.updateIssue(updatedIssue)
        enqueueSync()
    }

    suspend fun deleteIssue(issue: IssueEntity) {
        if (issue.serverId == null) {
            issueDao.hardDeleteIssue(issue.localId)
        } else {
            issueDao.markForDelete(
                localId = issue.localId,
                now = System.currentTimeMillis()
            )
            enqueueSync()
        }
    }

    suspend fun syncPendingIssues(): Boolean {
        val maxRetries = 5
        val pendingIssues = issueDao.getIssuesPendingSync(maxRetries)

        for (issue in pendingIssues) {
            try {
                when (issue.pendingAction) {
                    PendingAction.CREATE -> syncCreate(issue)
                    PendingAction.UPDATE -> syncUpdate(issue)
                    PendingAction.DELETE -> syncDelete(issue)
                    else -> Unit
                }
            } catch (exception: Exception) {
                issueDao.markSyncFailed(
                    localId = issue.localId,
                    now = System.currentTimeMillis()
                )
                return false
            }
        }

        return true
    }

    private suspend fun syncCreate(issue: IssueEntity) {
        val response = apiService.createIssue(issue.toDto())

        if (response.isSuccessful) {
            val createdIssue = response.body()

            issueDao.markAsSynced(
                localId = issue.localId,
                serverId = createdIssue?.id,
                now = System.currentTimeMillis()
            )
        } else {
            throw Exception("Create sync failed: ${response.code()}")
        }
    }

    private suspend fun syncUpdate(issue: IssueEntity) {
        val serverId = issue.serverId
            ?: throw Exception("Cannot update issue without serverId")

        val response = apiService.updateIssue(
            id = serverId,
            issue = issue.toDto()
        )

        if (response.isSuccessful) {
            issueDao.markAsSynced(
                localId = issue.localId,
                serverId = serverId,
                now = System.currentTimeMillis()
            )
        } else {
            throw Exception("Update sync failed: ${response.code()}")
        }
    }

    private suspend fun syncDelete(issue: IssueEntity) {
        val serverId = issue.serverId
            ?: throw Exception("Cannot delete issue without serverId")

        val response = apiService.deleteIssue(serverId)

        if (response.isSuccessful) {
            issueDao.hardDeleteIssue(issue.localId)
        } else {
            throw Exception("Delete sync failed: ${response.code()}")
        }
    }

    private fun enqueueSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                30,
                TimeUnit.SECONDS
            )
            .build()

        //WorkManager.getInstance(context).enqueueUniqueWork(
        //    "bug_tracker_issue_sync",
       //     ExistingWorkPolicy.KEEP,
       //     syncRequest
      //  )
    }
}
