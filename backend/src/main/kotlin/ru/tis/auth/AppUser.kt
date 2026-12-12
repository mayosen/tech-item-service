package ru.tis.auth

import org.springframework.data.annotation.Id

data class AppUser(
    @Id val id: Long? = null,
    val username: String,
    val passwordHash: String,
    val role: AppUserRole,
)