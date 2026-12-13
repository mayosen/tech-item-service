package ru.tis.auth

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(private val currentUserProvider: CurrentUserProvider) {

    @GetMapping("/me")
    fun me(): CurrentUser = currentUserProvider.currentUser()
}