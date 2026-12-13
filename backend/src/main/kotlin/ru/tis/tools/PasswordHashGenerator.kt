package ru.tis.tools

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

/**
 * Вспомогательный скрипт для генерации BCrypt-хэша пароля.
 *
 * Запускается отдельно от приложения, например:
 *   ./gradlew generatePasswordHash --args="my-password"
 * (без --args запросит пароль из консоли).
 *
 * Применение: сгенерировать хэш и вставить нового пользователя вручную:
 *   INSERT INTO app_user (username, password_hash, role) VALUES ('ivanov', '<hash>', 'EMPLOYEE');
 */
fun main(args: Array<String>) {
    val password = args.firstOrNull()
        ?: System.console()?.readPassword("Введите пароль: ")?.concatToString()
        ?: readLine()?.trim()

    require(!password.isNullOrBlank()) { "Пароль не задан" }

    println(BCryptPasswordEncoder().encode(password))
}