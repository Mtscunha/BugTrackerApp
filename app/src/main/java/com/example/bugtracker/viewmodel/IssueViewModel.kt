package com.example.bugtracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bugtracker.database.AppDatabase
import com.example.bugtracker.database.IssueEntity
import com.example.bugtracker.database.IssuePriority
import com.example.bugtracker.database.IssueStatus
import com.example.bugtracker.network.RetrofitClient
import com.example.bugtracker.repository.IssueRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

    private val _draftState = MutableStateFlow(IssueDraftState())
    val draftState: StateFlow<IssueDraftState> = _draftState.asStateFlow()

    fun updateTitle(title: String) {
        _draftState.update { currentState ->
            currentState.copy(title = title)
        }
    }

    fun updateDescription(description: String) {
        _draftState.update { currentState ->
            currentState.copy(description = description)
        }
    }

    fun updatePriority(priority: IssuePriority) {
        _draftState.update { currentState ->
            currentState.copy(priority = priority)
        }
    }

    fun updateStatus(status: IssueStatus) {
        _draftState.update { currentState ->
            currentState.copy(status = status)
        }
    }

    fun createIssue() {
        val currentDraft = _draftState.value
        val title = currentDraft.title.trim()
        val description = currentDraft.description.trim()

        if (title.isEmpty() || description.isEmpty()) {
            _draftState.update { currentState ->
                currentState.copy(errorMessage = "Title and description are required.")
            }
            return
        }

        viewModelScope.launch {
            _draftState.update { currentState ->
                currentState.copy(
                    isSaving = true,
                    errorMessage = null
                )
            }

            repository.createIssue(
                title = title,
                description = description,
                priority = currentDraft.priority,
                status = currentDraft.status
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

    fun clearDraft() {
        _draftState.value = IssueDraftState()
    }
}

data class IssueDraftState(
    val title: String = "",
    val description: String = "",
    val priority: IssuePriority = IssuePriority.MEDIUM,
    val status: IssueStatus = IssueStatus.OPEN,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)