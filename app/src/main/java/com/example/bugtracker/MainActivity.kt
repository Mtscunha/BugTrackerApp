package com.example.bugtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bugtracker.database.IssueEntity
import com.example.bugtracker.database.IssuePriority
import com.example.bugtracker.database.SyncState
import com.example.bugtracker.ui.theme.BugTrackerTheme
import com.example.bugtracker.viewmodel.IssueViewModel

class MainActivity : ComponentActivity() {

    private val issueViewModel: IssueViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BugTrackerTheme {
                BugTrackerScreen(viewModel = issueViewModel)
            }
        }
    }
}

@Composable
fun BugTrackerScreen(viewModel: IssueViewModel) {
    val issues by viewModel.issues.collectAsState(initial = emptyList())
    val draftState by viewModel.draftState.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "BugTracker",
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                text = "Create, track, and manage application issues.",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Automatic synchronization enabled",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = draftState.title,
                onValueChange = viewModel::updateTitle,
                label = {
                    Text("Issue title")
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = draftState.description,
                onValueChange = viewModel::updateDescription,
                label = {
                    Text("Description")
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            PrioritySelector(
                selectedPriority = draftState.priority,
                onPrioritySelected = viewModel::updatePriority
            )

            draftState.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = viewModel::createIssue,
                enabled = draftState.title.isNotBlank() &&
                        draftState.description.isNotBlank() &&
                        !draftState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (draftState.isSaving) {
                        "Saving..."
                    } else {
                        "Create issue"
                    }
                )
            }

            Text(
                text = "Registered issues",
                style = MaterialTheme.typography.titleMedium
            )

            if (issues.isEmpty()) {
                Text(
                    text = "No issues have been created yet.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                IssueList(
                    issues = issues,
                    onDeleteIssue = viewModel::deleteIssue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PrioritySelector(
    selectedPriority: IssuePriority,
    onPrioritySelected: (IssuePriority) -> Unit
) {
    val priorities = listOf(
        IssuePriority.LOW,
        IssuePriority.MEDIUM,
        IssuePriority.HIGH
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Priority",
            style = MaterialTheme.typography.titleSmall
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            priorities.forEach { priority ->
                PriorityButton(
                    priority = priority,
                    isSelected = priority == selectedPriority,
                    onClick = {
                        onPrioritySelected(priority)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = "Selected priority: ${selectedPriority.displayName()}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun PriorityButton(
    priority: IssuePriority,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isSelected) {
        Button(
            onClick = onClick,
            modifier = modifier
        ) {
            Text(priority.displayName())
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier
        ) {
            Text(priority.displayName())
        }
    }
}

@Composable
private fun IssueList(
    issues: List<IssueEntity>,
    onDeleteIssue: (IssueEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = issues,
            key = { issue ->
                issue.localId
            }
        ) { issue ->
            IssueCard(
                issue = issue,
                onDelete = {
                    onDeleteIssue(issue)
                }
            )
        }
    }
}

@Composable
private fun IssueCard(
    issue: IssueEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = issue.title,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = issue.description,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Priority: ${issue.priority.displayName()}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Status: ${formatEnumName(issue.status.name)}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = syncStateDescription(issue),
                style = MaterialTheme.typography.bodySmall,
                color = when (issue.syncState) {
                    SyncState.SYNCED ->
                        MaterialTheme.colorScheme.primary

                    SyncState.PENDING ->
                        MaterialTheme.colorScheme.secondary

                    SyncState.FAILED ->
                        MaterialTheme.colorScheme.error
                }
            )

            issue.serverId?.let { serverId ->
                Text(
                    text = "Server ID: $serverId",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            TextButton(
                onClick = onDelete
            ) {
                Text("Delete")
            }
        }
    }
}

private fun syncStateDescription(issue: IssueEntity): String {
    return when (issue.syncState) {
        SyncState.SYNCED ->
            "Sync state: Synced"

        SyncState.PENDING ->
            "Sync state: Pending — waiting for automatic synchronization"

        SyncState.FAILED ->
            "Sync state: Failed — retry attempt ${issue.retryCount} of 5"
    }
}

private fun IssuePriority.displayName(): String {
    return when (this) {
        IssuePriority.LOW -> "Low"
        IssuePriority.MEDIUM -> "Medium"
        IssuePriority.HIGH -> "High"
    }
}

private fun formatEnumName(value: String): String {
    return value
        .lowercase()
        .split("_")
        .joinToString(" ") { word ->
            word.replaceFirstChar { character ->
                character.uppercase()
            }
        }
}