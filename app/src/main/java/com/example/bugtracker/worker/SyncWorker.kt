package com.example.bugtracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.bugtracker.database.AppDatabase
import com.example.bugtracker.network.RetrofitClient
import com.example.bugtracker.repository.IssueRepository

class SyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)

        val repository = IssueRepository(
            issueDao = database.issueDao(),
            apiService = RetrofitClient.issueApiService,
            context = applicationContext
        )

        return try {
            val success = repository.syncPendingIssues()

            if (success) {
                Result.success()
            } else {
                if (runAttemptCount >= 5) {
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
        } catch (exception: Exception) {
            if (runAttemptCount >= 5) {
                Result.failure()
            } else {
                Result.retry()
            }
        }
    }
}
