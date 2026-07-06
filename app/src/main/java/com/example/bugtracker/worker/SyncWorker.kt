package com.example.bugtracker.worker

import android.content.Context
import android.util.Log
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
            val syncSuccessful = repository.syncAllIssues()

            if (syncSuccessful) {
                Log.d(TAG, "Issue sync completed successfully.")
                Result.success()
            } else {
                handleRetry("Issue sync failed.")
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Unexpected error during issue sync.", exception)
            handleRetry("Issue sync failed because of an exception.")
        }
    }

    private fun handleRetry(message: String): Result {
        return if (runAttemptCount >= MAX_RETRIES) {
            Log.e(TAG, "$message Maximum retry attempts reached.")
            Result.failure()
        } else {
            Log.w(TAG, "$message Retrying. Attempt: $runAttemptCount")
            Result.retry()
        }
    }

    private companion object {
        const val TAG = "SyncWorker"
        const val MAX_RETRIES = 5
    }
}