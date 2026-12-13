package ru.tis.auth

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/api/login", "/error").permitAll()
                    // Реестр оборудования — только Сотрудник.
                    .requestMatchers(HttpMethod.POST, "/api/equipment").hasRole("EMPLOYEE")
                    .requestMatchers(HttpMethod.PUT, "/api/equipment/*").hasRole("EMPLOYEE")
                    .requestMatchers(HttpMethod.DELETE, "/api/equipment/*").hasRole("EMPLOYEE")
                    // Планирование и регистрация ТО — только Технический специалист.
                    .requestMatchers(HttpMethod.PUT, "/api/equipment/*/maintenance-date").hasRole("TECHNICIAN")
                    .requestMatchers(HttpMethod.POST, "/api/equipment/*/maintenance-records").hasRole("TECHNICIAN")
                    // Общая сводка — только Руководитель подразделения.
                    .requestMatchers(HttpMethod.GET, "/api/equipment/summary").hasRole("MANAGER")
                    .anyRequest().authenticated()
            }
            .formLogin { form ->
                form.loginProcessingUrl("/api/login")
                    .successHandler { _, response, _ ->
                        response.status = 200
                        response.contentType = "application/json;charset=UTF-8"
                    }
                    .failureHandler { _, response, _ ->
                        response.status = 401
                        response.contentType = "application/json;charset=UTF-8"
                        response.writer.write("""{"message":"Неверный логин или пароль"}""")
                    }
            }
            .logout { logout ->
                logout.logoutUrl("/api/logout")
                    .logoutSuccessHandler { _, response, _ ->
                        response.status = 200
                        response.contentType = "application/json;charset=UTF-8"
                    }
            }
            .exceptionHandling { ex ->
                ex.authenticationEntryPoint { _, response, _ ->
                    response.status = 401
                    response.contentType = "application/json;charset=UTF-8"
                    response.writer.write("""{"message":"Требуется авторизация"}""")
                }
                ex.accessDeniedHandler { _, response, _ ->
                    response.status = 403
                    response.contentType = "application/json;charset=UTF-8"
                    response.writer.write("""{"message":"Недостаточно прав"}""")
                }
            }
        return http.build()
    }

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
}