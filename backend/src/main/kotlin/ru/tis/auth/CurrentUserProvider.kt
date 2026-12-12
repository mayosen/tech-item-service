package ru.tis.auth

import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException

/**
 * Единая точка получения текущего пользователя из аутентифицированного principal.
 * Заменяет прежний seam чтения роли из заголовка: роль теперь приходит из Spring Security.
 */
@Component
class CurrentUserProvider {

    fun currentUser(): CurrentUser {
        val authentication = SecurityContextHolder.getContext().authentication
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Не авторизован")
        val roleName = authentication.authorities
            .firstNotNullOfOrNull { authority ->
                authority.authority?.takeIf { it.startsWith("ROLE_") }?.removePrefix("ROLE_")
            }
        val role = roleName?.let { AppUserRole.valueOf(it) }
            ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "Роль не определена")
        return CurrentUser(username = authentication.name, role = role)
    }
}