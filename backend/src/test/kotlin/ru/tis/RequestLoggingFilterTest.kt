package ru.tis

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.test.web.servlet.setup.StandaloneMockMvcBuilder
import ru.tis.equipment.Equipment
import ru.tis.equipment.EquipmentController
import ru.tis.equipment.EquipmentService
import ru.tis.equipment.EquipmentType

@DisplayName("RequestLoggingFilter")
class RequestLoggingFilterTest {

    private val service = mockk<EquipmentService>()
    private val loggingFilter: jakarta.servlet.Filter = RequestLoggingFilter()

    private val mockMvc: MockMvc = MockMvcBuilders
        .standaloneSetup(EquipmentController(service))
        .addFilters<StandaloneMockMvcBuilder>(loggingFilter)
        .build()

    private val equipment = Equipment(1L, "16К20", EquipmentType.LATHE, "001")

    @Test
    @DisplayName("не ломает тело ответа при прохождении через фильтр логирования")
    fun shouldKeepResponseBodyThroughLoggingFilter() {
        every { service.create(any()) } returns equipment

        mockMvc.post("/api/equipment") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"16К20","type":"LATHE","inventoryNumber":"001"}"""
        }.andExpect { status { isCreated() } }
            .andExpect { jsonPath("$.name") { value("16К20") } }
    }

    @Test
    @DisplayName("не ломает тело списка при прохождении через фильтр логирования")
    fun shouldKeepListBodyThroughLoggingFilter() {
        every { service.search(null, null, null, null, null) } returns listOf(equipment)

        mockMvc.get("/api/equipment")
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].name") { value("16К20") } }
    }
}