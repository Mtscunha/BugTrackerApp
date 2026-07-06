package com.example.bugtracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bugtracker.database.AppDatabase
import com.example.bugtracker.database.IssueEntity
import com.example.bugtracker.network.RetrofitClient
import com.example.bugtracker.repository.IssueRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class IssueViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)

    private val repository = IssueRepository(
        issueDao = database.issueDao(),
        apiService = RetrofitClient.issueApiService,
        context = application
    )

    val issues: Flow<List<IssueEntity>> = repository.allIssues

    var draftTitle: String = ""
    var draftDescription: String = ""
    var draftPriority: String = "Medium"
    var draftStatus: String = "Open"

    fun createIssue() {
        val title = draftTitle.trim()
        val description = draftDescription.trim()

        if (title.isEmpty() || description.isEmpty()) {
            return
        }

        viewModelScope.launch {
            repository.createIssue(
                title = title,
                description = description,
                priority = draftPriority,
                status = draftStatus
            )

            clearDraft()
        }
    }

    fun updateIssue(issue: IssueEntity) {
        viewModelScope.launch {
            repository.updateIssue(issue)
        }
    }

    fun deleteIssue(issue: IssueEntity) {
        viewModelScope.launch {
            repository.deleteIssue(issue)
        }
    }

    private fun clearDraft() {
        draftTitle = ""
        draftDescription = ""
        draftPriority = "Medium"
        draftStatus = "Open"
    }
}
