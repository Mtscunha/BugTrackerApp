package com.example.bugtracker.network

data class IssueDto(
    val id: Long? = null,
    val title: String,
    val description: String,
    val priority: String,
    val status: String,
    val creationDate: Long
)
