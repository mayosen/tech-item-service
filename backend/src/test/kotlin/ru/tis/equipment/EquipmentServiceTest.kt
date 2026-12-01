package ru.tis.equipment

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDate
import java.util.Optional
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.web.server.ResponseStatusException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@DisplayName("EquipmentService")
class EquipmentServiceTest {

    private val repository = mockk<EquipmentRepository>()
    private val service = EquipmentService(repository)

    @Test
    @DisplayName("должен вернуть все записи оборудования без фильтров")
    fun shouldReturnAllEquipmentWhenNoFilters() {
        val list = listOf(equipment(1L), equipment(2L))
        every { repository.findAll() } returns list

        assertEquals(list, service.search(null, null))
    }

    @Test
    @DisplayName("должен искать оборудование по названию без учёта регистра")
    fun shouldSearchEquipmentByNameCaseInsensitive() {
        every { repository.findAll() } returns listOf(
            equipment(1L, "16К20"),
            equipment(2L, "6Р12"),
        )

        val result = service.search("16к20", null)

        assertEquals(listOf(equipment(1L, "16К20")), result)
    }

    @Test
    @DisplayName("должен искать оборудование по инвентарному номеру")
    fun shouldSearchEquipmentByInventoryNumber() {
        every { repository.findAll() } returns listOf(
            equipment(1L, "16К20", "001"),
            equipment(2L, "6Р12", "002"),
        )

        val result = service.search("002", null)

        assertEquals(listOf(equipment(2L, "6Р12", "002")), result)
    }

    @Test
    @DisplayName("должен вернуть пустой список, если по запросу ничего не найдено")
    fun shouldReturnEmptyWhenSearchHasNoMatches() {
        every { repository.findAll() } returns listOf(equipment(1L))

        assertEquals(emptyList(), service.search("несуществующий", null))
    }

    @Test
    @DisplayName("должен фильтровать оборудование по типу")
    fun shouldFilterEquipmentByType() {
        every { repository.findAll() } returns listOf(
            equipment(1L, "16К20", "001", EquipmentType.LATHE),
            equipment(2L, "6Р12", "002", EquipmentType.MILLING),
        )

        val result = service.search(null, EquipmentType.MILLING)

        assertEquals(listOf(equipment(2L, "6Р12", "002", EquipmentType.MILLING)), result)
    }

    @Test
    @DisplayName("должен комбинировать поиск и фильтр по типу")
    fun shouldCombineSearchAndTypeFilter() {
        every { repository.findAll() } returns listOf(
            equipment(1L, "16К20", "001", EquipmentType.LATHE),
            equipment(2L, "16К20", "005", EquipmentType.DRILLING),
            equipment(3L, "6Р12", "002", EquipmentType.LATHE),
        )

        val result = service.search("16", EquipmentType.LATHE)

        assertEquals(listOf(equipment(1L, "16К20", "001", EquipmentType.LATHE)), result)
    }

    @Test
    @DisplayName("должен вернуть запись по id")
    fun shouldReturnEquipmentById() {
        val expected = equipment(1L)
        every { repository.findById(1L) } returns Optional.of(expected)

        assertEquals(expected, service.findById(1L))
    }

    @Test
    @DisplayName("должен вернуть 404 при обращении к несуществующей записи")
    fun shouldThrowNotFoundWhenEquipmentIsMissing() {
        every { repository.findById(99L) } returns Optional.empty()

        val exception = assertFailsWith<ResponseStatusException> { service.findById(99L) }

        assertEquals(404, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен сохранить новое оборудование")
    fun shouldCreateEquipment() {
        val request = EquipmentRequest("16К20", EquipmentType.LATHE, "001")
        every { repository.save(any()) } answers { firstArg() }

        val created = service.create(request)

        assertEquals("16К20", created.name)
        assertEquals(EquipmentType.LATHE, created.type)
        assertEquals("001", created.inventoryNumber)
        verify { repository.save(any()) }
    }

    @Test
    @DisplayName("должен обновить существующее оборудование, сохранив дату ТО")
    fun shouldUpdateEquipmentKeepingMaintenanceDate() {
        val request = EquipmentRequest("6Р12", EquipmentType.MILLING, "002")
        val existing = equipment(1L).copy(nextMaintenanceDate = LocalDate.of(2026, 12, 15))
        every { repository.findById(1L) } returns Optional.of(existing)
        every { repository.save(any()) } answers { firstArg() }

        val updated = service.update(1L, request)

        assertEquals(1L, updated.id)
        assertEquals("6Р12", updated.name)
        assertEquals(EquipmentType.MILLING, updated.type)
        assertEquals(LocalDate.of(2026, 12, 15), updated.nextMaintenanceDate)
        verify { repository.save(any()) }
    }

    @Test
    @DisplayName("должен вернуть 404 при обновлении несуществующей записи")
    fun shouldThrowNotFoundWhenUpdatingMissingEquipment() {
        every { repository.findById(99L) } returns Optional.empty()

        val exception = assertFailsWith<ResponseStatusException> {
            service.update(99L, EquipmentRequest("16К20", EquipmentType.LATHE, "001"))
        }

        assertEquals(404, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен назначить дату следующего ТО")
    fun shouldUpdateMaintenanceDate() {
        val date = LocalDate.of(2026, 12, 20)
        every { repository.findById(1L) } returns Optional.of(equipment(1L))
        every { repository.save(any()) } answers { firstArg() }

        val updated = service.updateMaintenanceDate(1L, date)

        assertEquals(date, updated.nextMaintenanceDate)
        verify { repository.save(any()) }
    }

    @Test
    @DisplayName("должен вернуть 404 при назначении даты ТО несуществующему оборудованию")
    fun shouldThrowNotFoundWhenUpdatingMaintenanceDateForMissingEquipment() {
        every { repository.findById(99L) } returns Optional.empty()

        val exception = assertFailsWith<ResponseStatusException> {
            service.updateMaintenanceDate(99L, LocalDate.of(2026, 12, 20))
        }

        assertEquals(404, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен удалить существующее оборудование")
    fun shouldDeleteEquipment() {
        every { repository.existsById(1L) } returns true
        every { repository.deleteById(1L) } returns Unit

        service.delete(1L)

        verify { repository.deleteById(1L) }
    }

    @Test
    @DisplayName("должен вернуть 404 при удалении несуществующей записи")
    fun shouldThrowNotFoundWhenDeletingMissingEquipment() {
        every { repository.existsById(99L) } returns false

        val exception = assertFailsWith<ResponseStatusException> { service.delete(99L) }

        assertEquals(404, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен пометить оборудование как OVERDUE, если дата ТО уже прошла")
    fun shouldMarkOverdueWhenDateIsInPast() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, { fixedToday })
        val overdue = equipment(1L).copy(nextMaintenanceDate = fixedToday.minusDays(1))
        every { repository.findAll() } returns listOf(overdue)

        val result = service.search(null, null)

        assertEquals(MaintenanceStatus.OVERDUE, result.single().maintenanceStatus)
    }

    @Test
    @DisplayName("должен пометить оборудование как DUE_SOON, если до ТО 7 дней или меньше")
    fun shouldMarkDueSoonWithinSevenDays() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, { fixedToday })
        val dueToday = equipment(1L).copy(nextMaintenanceDate = fixedToday)
        val dueInSeven = equipment(2L).copy(nextMaintenanceDate = fixedToday.plusDays(7))
        every { repository.findAll() } returns listOf(dueToday, dueInSeven)

        val result = service.search(null, null)

        assertEquals(listOf(MaintenanceStatus.DUE_SOON, MaintenanceStatus.DUE_SOON), result.map { it.maintenanceStatus })
    }

    @Test
    @DisplayName("должен пометить оборудование как OK, если до ТО больше 7 дней или дата не назначена")
    fun shouldMarkOkWhenMoreThanSevenDaysOrNoDate() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, { fixedToday })
        val later = equipment(1L).copy(nextMaintenanceDate = fixedToday.plusDays(8))
        val noDate = equipment(2L).copy(nextMaintenanceDate = null)
        every { repository.findAll() } returns listOf(later, noDate)

        val result = service.search(null, null)

        assertEquals(listOf(MaintenanceStatus.OK, MaintenanceStatus.OK), result.map { it.maintenanceStatus })
    }

    @Test
    @DisplayName("должен фильтровать оборудование по статусу ТО")
    fun shouldFilterEquipmentByMaintenanceStatus() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, { fixedToday })
        val dueSoon = equipment(1L).copy(nextMaintenanceDate = fixedToday.plusDays(2))
        val ok = equipment(2L, "6Р12", "002", EquipmentType.MILLING).copy(nextMaintenanceDate = fixedToday.plusDays(30))
        val overdue = equipment(3L, "2Н135", "003", EquipmentType.DRILLING).copy(nextMaintenanceDate = fixedToday.minusDays(2))
        every { repository.findAll() } returns listOf(dueSoon, ok, overdue)

        val result = service.search(null, null, MaintenanceStatus.DUE_SOON)

        assertEquals(listOf(1L), result.map { it.id })
    }

    private fun equipment(
        id: Long,
        name: String = "16К20",
        inventoryNumber: String = "001",
        type: EquipmentType = EquipmentType.LATHE,
    ) = Equipment(id, name, type, inventoryNumber, null, MaintenanceStatus.OK)
}