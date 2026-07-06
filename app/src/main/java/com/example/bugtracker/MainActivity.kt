package com.example.bugtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.example.bugtracker.database.IssueEntity
import com.example.bugtracker.ui.theme.BugTrackerTheme
import com.example.bugtracker.viewmodel.IssueViewModel

class MainActivity : ComponentActivity() {

    private lateinit var issueViewModel: IssueViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        issueViewModel = ViewModelProvider(this)[IssueViewModel::class.java]

        setContent {
            BugTrackerTheme {
                BugTrackerScreen(issueViewModel)
            }
        }
    }
}

@Composable
fun BugTrackerScreen(viewModel: IssueViewModel) {
    val issues by viewModel.issues.collectAsState(initial = emptyList())

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("Medium") }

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

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Issue title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Text(
                text = "Priority",
                style = MaterialTheme.typography.titleSmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { priority = "Low" },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Low")
                }

                OutlinedButton(
                    onClick = { priority = "Medium" },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Medium")
                }

                OutlinedButton(
                    onClick = { priority = "High" },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("High")
                }
            }

            Text(
                text = "Selected priority: $priority",
                style = MaterialTheme.typography.bodySmall
            )

            Button(
                onClick = {
                    viewModel.draftTitle = title
                    viewModel.draftDescription = description
                    viewModel.draftPriority = priority
                    viewModel.draftStatus = "Open"

                    viewModel.createIssue()

                    title = ""
                    description = ""
                    priority = "Medium"
                },
                enabled = title.isNotBlank() && description.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create issue")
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = issues,
                        key = { issue -> issue.localId }
                    ) { issue ->
                        IssueCard(
                            issue = issue,
                            onDelete = {
                                viewModel.deleteIssue(issue)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IssueCard(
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
                text = "Priority: ${issue.priority}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Status: ${issue.status}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Sync state: ${issue.syncState}",
                style = MaterialTheme.typography.bodySmall
            )

            TextButton(
                onClick = onDelete
            ) {
                Text("Delete")
            }
        }
    }
}