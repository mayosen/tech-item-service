package ru.tis.equipment

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDate
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.server.ResponseStatusException

@DisplayName("EquipmentController")
class EquipmentControllerTest {

    private val service = mockk<EquipmentService>()
    private lateinit var mockMvc: MockMvc

    private val equipment = Equipment(1L, "16К20", EquipmentType.LATHE, "001")

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(EquipmentController(service)).build()
    }

    @Test
    @DisplayName("должен вернуть список оборудования")
    fun shouldReturnEquipmentList() {
        every { service.search(null, null, null, null, null) } returns listOf(equipment)

        mockMvc.get("/api/equipment")
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].name") { value("16К20") } }
            .andExpect { jsonPath("$[0].type") { value("LATHE") } }
    }

    @Test
    @DisplayName("должен вернуть флаг наличия записей истории в списке")
    fun shouldReturnHasMaintenanceRecordsInList() {
        every { service.search(null, null, null, null, null) } returns listOf(equipment.copy(hasMaintenanceRecords = true))

        mockMvc.get("/api/equipment")
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].hasMaintenanceRecords") { value(true) } }
    }

    @Test
    @DisplayName("должен вернуть отфильтрованный по типу список")
    fun shouldReturnFilteredListWhenTypeIsProvided() {
        every { service.search(null, EquipmentType.MILLING, null, null, null) } returns listOf(equipment)

        mockMvc.get("/api/equipment") { param("type", "MILLING") }
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].type") { value("LATHE") } }
    }

    @Test
    @DisplayName("должен вернуть результат поиска по запросу")
    fun shouldReturnSearchResultsWhenQueryProvided() {
        every { service.search("16", null, null, null, null) } returns listOf(equipment)

        mockMvc.get("/api/equipment") { param("search", "16") }
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].name") { value("16К20") } }
    }

    @Test
    @DisplayName("должен вернуть оборудование, отфильтрованное по статусу ТО")
    fun shouldReturnEquipmentFilteredByMaintenanceStatus() {
        every { service.search(null, null, MaintenanceStatus.DUE_SOON, null, null) } returns listOf(equipment)

        mockMvc.get("/api/equipment") { param("maintenanceStatus", "DUE_SOON") }
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].name") { value("16К20") } }
    }

    @Test
    @DisplayName("должен передать в сервис параметры сортировки")
    fun shouldPassSortParameters() {
        every { service.search(null, null, null, EquipmentSortField.NAME, SortDirection.ASC) } returns listOf(equipment)

        mockMvc.get("/api/equipment") {
            param("sortBy", "NAME")
            param("sortDir", "ASC")
        }.andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].name") { value("16К20") } }
    }

    @Test
    @DisplayName("должен вернуть запись по id")
    fun shouldReturnEquipmentById() {
        every { service.findById(1L) } returns equipment

        mockMvc.get("/api/equipment/1")
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$.inventoryNumber") { value("001") } }
    }

    @Test
    @DisplayName("должен вернуть 404 при обращении к несуществующей записи")
    fun shouldReturnNotFoundForMissingEquipment() {
        every { service.findById(99L) } throws ResponseStatusException(HttpStatus.NOT_FOUND, "not found")

        mockMvc.get("/api/equipment/99")
            .andExpect { status { isNotFound() } }
    }

    @Test
    @DisplayName("должен создать оборудование и вернуть 201")
    fun shouldCreateEquipment() {
        every { service.create(any()) } returns equipment

        mockMvc.post("/api/equipment") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"16К20","type":"LATHE","inventoryNumber":"001"}"""
        }.andExpect { status { isCreated() } }
            .andExpect { jsonPath("$.name") { value("16К20") } }
    }

    @Test
    @DisplayName("должен вернуть 400 при пустом обязательном поле")
    fun shouldReturnBadRequestWhenRequiredFieldIsMissing() {
        mockMvc.post("/api/equipment") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"","type":"LATHE","inventoryNumber":"001"}"""
        }.andExpect { status { isBadRequest() } }
    }

    @Test
    @DisplayName("должен обновить оборудование и вернуть обновлённую запись")
    fun shouldUpdateEquipment() {
        every { service.update(eq(1L), any()) } returns equipment

        mockMvc.put("/api/equipment/1") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"6Р12","type":"MILLING","inventoryNumber":"002"}"""
        }.andExpect { status { isOk() } }
            .andExpect { jsonPath("$.name") { value("16К20") } }
    }

    @Test
    @DisplayName("должен назначить дату следующего ТО")
    fun shouldUpdateMaintenanceDate() {
        val date = LocalDate.of(2026, 12, 20)
        every { service.updateMaintenanceDate(1L, date) } returns equipment.copy(nextMaintenanceDate = date)

        mockMvc.put("/api/equipment/1/maintenance-date") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"nextMaintenanceDate":"2026-12-20"}"""
        }.andExpect { status { isOk() } }
            .andExpect { jsonPath("$.nextMaintenanceDate") { value("2026-12-20") } }
    }

    @Test
    @DisplayName("должен вернуть 400, если дата ТО не указана")
    fun shouldReturnBadRequestWhenMaintenanceDateIsMissing() {
        mockMvc.put("/api/equipment/1/maintenance-date") {
            contentType = MediaType.APPLICATION_JSON
            content = """{}"""
        }.andExpect { status { isBadRequest() } }
    }

    @Test
    @DisplayName("должен вернуть 400 при планируемой дате ТО в прошлом")
    fun shouldReturnBadRequestWhenPlannedDateInPast() {
        every { service.updateMaintenanceDate(eq(1L), any()) } throws
            ResponseStatusException(HttpStatus.BAD_REQUEST, "nextMaintenanceDate cannot be in the past")

        mockMvc.put("/api/equipment/1/maintenance-date") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"nextMaintenanceDate":"2026-11-30"}"""
        }.andExpect { status { isBadRequest() } }
    }

    @Test
    @DisplayName("должен удалить оборудование и вернуть 204")
    fun shouldDeleteEquipment() {
        every { service.delete(1L) } returns Unit

        mockMvc.delete("/api/equipment/1")
            .andExpect { status { isNoContent() } }

        verify { service.delete(1L) }
    }

    @Test
    @DisplayName("должен зарегистрировать выполненное ТО и вернуть 201")
    fun shouldRegisterMaintenanceRecord() {
        val record = MaintenanceRecord(1L, 1L, LocalDate.of(2026, 12, 1), "Замена масла")
        every { service.addMaintenanceRecord(eq(1L), any()) } returns record

        mockMvc.post("/api/equipment/1/maintenance-records") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"maintenanceDate":"2026-12-01","description":"Замена масла"}"""
        }.andExpect { status { isCreated() } }
            .andExpect { jsonPath("$.maintenanceDate") { value("2026-12-01") } }
            .andExpect { jsonPath("$.description") { value("Замена масла") } }
    }

    @Test
    @DisplayName("должен вернуть 400 при пустом описании выполненного ТО")
    fun shouldReturnBadRequestWhenDescriptionIsMissing() {
        mockMvc.post("/api/equipment/1/maintenance-records") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"maintenanceDate":"2026-12-01","description":""}"""
        }.andExpect { status { isBadRequest() } }
    }

    @Test
    @DisplayName("должен вернуть историю обслуживания оборудования")
    fun shouldReturnMaintenanceHistory() {
        val records = listOf(
            MaintenanceRecord(2L, 1L, LocalDate.of(2026, 12, 10), "ТО декабрь"),
            MaintenanceRecord(1L, 1L, LocalDate.of(2026, 11, 5), "ТО ноябрь"),
        )
        every { service.getMaintenanceHistory(1L) } returns records

        mockMvc.get("/api/equipment/1/maintenance-records")
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$[0].description") { value("ТО декабрь") } }
    }

    @Test
    @DisplayName("должен вернуть сводку по оборудованию")
    fun shouldReturnEquipmentSummary() {
        every { service.getSummary() } returns EquipmentSummary(
            total = 5,
            ok = 2,
            dueSoon = 2,
            overdue = 1,
            byType = listOf(EquipmentTypeSummary(EquipmentType.LATHE, 3, 1, 1, 1)),
        )

        mockMvc.get("/api/equipment/summary")
            .andExpect { status { isOk() } }
            .andExpect { jsonPath("$.total") { value(5) } }
            .andExpect { jsonPath("$.overdue") { value(1) } }
            .andExpect { jsonPath("$.byType[0].type") { value("LATHE") } }
    }
}