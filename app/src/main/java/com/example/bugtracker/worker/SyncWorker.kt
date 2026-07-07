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
                Log.d(
                    TAG,
                    "Issue synchronization completed successfully."
                )

                Result.success()
            } else {
                handleRetry(
                    "Issue synchronization was not completed."
                )
            }
        } catch (exception: Exception) {
            Log.e(
                TAG,
                "Unexpected error during issue synchronization.",
                exception
            )

            handleRetry(
                "Issue synchronization failed because of an exception."
            )
        }
    }

    private fun handleRetry(message: String): Result {
        val currentAttempt = runAttemptCount + 1

        return if (currentAttempt >= MAX_ATTEMPTS) {
            Log.e(
                TAG,
                "$message Maximum attempts reached: $currentAttempt."
            )

            Result.failure()
        } else {
            Log.w(
                TAG,
                "$message Retrying. Attempt $currentAttempt of $MAX_ATTEMPTS."
            )

            Result.retry()
        }
    }

    private companion object {
        const val TAG = "SyncWorker"
        const val MAX_ATTEMPTS = 5
    }
}