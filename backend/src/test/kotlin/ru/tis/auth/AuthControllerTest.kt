package ru.tis.auth

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders

@DisplayName("AuthController")
class AuthControllerTest {

    private val currentUserProvider = mockk<CurrentUserProvider>()
    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(AuthController(currentUserProvider)).build()
    }

    @Test
    @DisplayName("должен вернуть текущего пользователя и его роль")
    fun shouldReturnCurrentUser() {
        every { currentUserProvider.currentUser() } returns CurrentUser("manager", AppUserRole.MANAGER)

        mockMvc.get("/api/auth/me")
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$.username") { value("manager") } }
            .andExpect { jsonPath("$.role") { value("MANAGER") } }
    }
}