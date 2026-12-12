package ru.tis.auth

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.server.ResponseStatusException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@DisplayName("CurrentUserProvider")
class CurrentUserProviderTest {

    @AfterEach
    fun clearContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    @DisplayName("должен вернуть пользователя и его роль из principal")
    fun shouldReturnCurrentUserFromPrincipal() {
        SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
            "employee",
            null,
            listOf(SimpleGrantedAuthority("ROLE_EMPLOYEE")),
        )

        val user = CurrentUserProvider().currentUser()

        assertEquals("employee", user.username)
        assertEquals(AppUserRole.EMPLOYEE, user.role)
    }

    @Test
    @DisplayName("должен вернуть 401, если аутентификации нет")
    fun shouldThrowUnauthorizedWhenNoAuthentication() {
        SecurityContextHolder.clearContext()

        val exception = assertFailsWith<ResponseStatusException> { CurrentUserProvider().currentUser() }

        assertEquals(401, exception.statusCode.value())
    }
}