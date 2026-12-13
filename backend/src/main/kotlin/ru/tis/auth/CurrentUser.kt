package ru.tis.auth

data class CurrentUser(
    val username: String,
    val role: AppUserRole,
)