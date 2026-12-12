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
    private val maintenanceRecordRepository = mockk<MaintenanceRecordRepository>(relaxed = true)
    private val service = EquipmentService(repository, maintenanceRecordRepository)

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
    @DisplayName("должен вернуть 400, если планируемая дата ТО в прошлом")
    fun shouldRejectPlannedMaintenanceDateInPast() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findById(1L) } returns Optional.of(equipment(1L))

        val exception = assertFailsWith<ResponseStatusException> {
            service.updateMaintenanceDate(1L, fixedToday.minusDays(1))
        }

        assertEquals(400, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен принять планируемую дату ТО, равную сегодняшней")
    fun shouldAcceptPlannedMaintenanceDateToday() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findById(1L) } returns Optional.of(equipment(1L))
        every { repository.save(any()) } answers { firstArg() }

        val updated = service.updateMaintenanceDate(1L, fixedToday)

        assertEquals(fixedToday, updated.nextMaintenanceDate)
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
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        val overdue = equipment(1L).copy(nextMaintenanceDate = fixedToday.minusDays(1))
        every { repository.findAll() } returns listOf(overdue)

        val result = service.search(null, null)

        assertEquals(MaintenanceStatus.OVERDUE, result.single().maintenanceStatus)
    }

    @Test
    @DisplayName("должен пометить оборудование как DUE_SOON, если до ТО 7 дней или меньше")
    fun shouldMarkDueSoonWithinSevenDays() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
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
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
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
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        val dueSoon = equipment(1L).copy(nextMaintenanceDate = fixedToday.plusDays(2))
        val ok = equipment(2L, "6Р12", "002", EquipmentType.MILLING).copy(nextMaintenanceDate = fixedToday.plusDays(30))
        val overdue = equipment(3L, "2Н135", "003", EquipmentType.DRILLING).copy(nextMaintenanceDate = fixedToday.minusDays(2))
        every { repository.findAll() } returns listOf(dueSoon, ok, overdue)

        val result = service.search(null, null, MaintenanceStatus.DUE_SOON)

        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    @DisplayName("должен зарегистрировать выполненное ТО для существующего оборудования")
    fun shouldAddMaintenanceRecordForExistingEquipment() {
        val date = LocalDate.of(2026, 12, 1)
        val request = MaintenanceRecordRequest(date, "Замена масла")
        every { repository.findById(1L) } returns Optional.of(equipment(1L))
        every { maintenanceRecordRepository.save(any()) } answers { firstArg() }

        val created = service.addMaintenanceRecord(1L, request)

        assertEquals(1L, created.equipmentId)
        assertEquals(date, created.maintenanceDate)
        assertEquals("Замена масла", created.description)
        verify { maintenanceRecordRepository.save(any()) }
    }

    @Test
    @DisplayName("должен вернуть 404 при регистрации ТО для несуществующего оборудования")
    fun shouldThrowNotFoundWhenAddingRecordForMissingEquipment() {
        every { repository.findById(99L) } returns Optional.empty()

        val exception = assertFailsWith<ResponseStatusException> {
            service.addMaintenanceRecord(99L, MaintenanceRecordRequest(LocalDate.of(2026, 12, 1), "ТО"))
        }

        assertEquals(404, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен вернуть 400, если дата выполненного ТО в будущем")
    fun shouldRejectPerformedMaintenanceDateInFuture() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findById(1L) } returns Optional.of(equipment(1L))

        val exception = assertFailsWith<ResponseStatusException> {
            service.addMaintenanceRecord(1L, MaintenanceRecordRequest(fixedToday.plusDays(1), "ТО"))
        }

        assertEquals(400, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен принять дату выполненного ТО, равную сегодняшней")
    fun shouldAcceptPerformedMaintenanceDateToday() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findById(1L) } returns Optional.of(equipment(1L))
        every { maintenanceRecordRepository.save(any()) } answers { firstArg() }

        val created = service.addMaintenanceRecord(1L, MaintenanceRecordRequest(fixedToday, "ТО"))

        assertEquals(fixedToday, created.maintenanceDate)
    }

    @Test
    @DisplayName("должен вернуть флаг наличия записей истории для оборудования")
    fun shouldReturnHasMaintenanceRecords() {
        every { repository.findAll() } returns listOf(equipment(1L))
        every { maintenanceRecordRepository.findAllByEquipmentIdIn(listOf(1L)) } returns
            listOf(MaintenanceRecord(1L, 1L, LocalDate.of(2026, 12, 1), "ТО"))

        val result = service.search(null, null)

        assertEquals(true, result.single().hasMaintenanceRecords)
    }

    @Test
    @DisplayName("должен вернуть историю обслуживания от новых к старым")
    fun shouldReturnMaintenanceHistoryNewestFirst() {
        val records = listOf(
            MaintenanceRecord(2L, 1L, LocalDate.of(2026, 12, 10), "ТО декабрь"),
            MaintenanceRecord(1L, 1L, LocalDate.of(2026, 11, 5), "ТО ноябрь"),
        )
        every { repository.existsById(1L) } returns true
        every { maintenanceRecordRepository.findByEquipmentIdOrderByMaintenanceDateDesc(1L) } returns records

        val result = service.getMaintenanceHistory(1L)

        assertEquals(listOf(2L, 1L), result.map { it.id })
    }

    @Test
    @DisplayName("должен вернуть 404 при получении истории несуществующего оборудования")
    fun shouldThrowNotFoundWhenGettingHistoryForMissingEquipment() {
        every { repository.existsById(99L) } returns false

        val exception = assertFailsWith<ResponseStatusException> { service.getMaintenanceHistory(99L) }

        assertEquals(404, exception.statusCode.value())
    }

    @Test
    @DisplayName("должен сбросить дату следующего ТО при регистрации, если она просрочена")
    fun shouldResetMaintenanceDateWhenOverdue() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        val overdue = equipment(1L).copy(nextMaintenanceDate = fixedToday.minusDays(1))
        every { repository.findById(1L) } returns Optional.of(overdue)
        var saved: Equipment? = null
        every { repository.save(any()) } answers { saved = firstArg(); firstArg() }
        every { maintenanceRecordRepository.save(any()) } answers { firstArg() }

        service.addMaintenanceRecord(1L, MaintenanceRecordRequest(fixedToday, "Замена масла"))

        assertEquals(null, saved?.nextMaintenanceDate)
    }

    @Test
    @DisplayName("должен сбросить дату следующего ТО при регистрации, если она сегодня")
    fun shouldResetMaintenanceDateWhenDueToday() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        val dueToday = equipment(1L).copy(nextMaintenanceDate = fixedToday)
        every { repository.findById(1L) } returns Optional.of(dueToday)
        var saved: Equipment? = null
        every { repository.save(any()) } answers { saved = firstArg(); firstArg() }
        every { maintenanceRecordRepository.save(any()) } answers { firstArg() }

        service.addMaintenanceRecord(1L, MaintenanceRecordRequest(fixedToday, "ТО"))

        assertEquals(null, saved?.nextMaintenanceDate)
    }

    @Test
    @DisplayName("должен сохранить дату следующего ТО при регистрации, если она в будущем")
    fun shouldKeepMaintenanceDateWhenInFuture() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        val future = equipment(1L).copy(nextMaintenanceDate = fixedToday.plusDays(10))
        every { repository.findById(1L) } returns Optional.of(future)
        every { maintenanceRecordRepository.save(any()) } answers { firstArg() }

        service.addMaintenanceRecord(1L, MaintenanceRecordRequest(fixedToday, "Профилактика"))

        verify(exactly = 0) { repository.save(any()) }
    }

    @Test
    @DisplayName("должен сортировать по id по возрастанию, если сортировка не задана")
    fun shouldSortByIdWhenNoSortField() {
        every { repository.findAll() } returns listOf(equipment(3L), equipment(1L), equipment(2L))

        val result = service.search(null, null)

        assertEquals(listOf(1L, 2L, 3L), result.map { it.id })
    }

    @Test
    @DisplayName("должен отсортировать по наименованию по возрастанию")
    fun shouldSortByNameAscending() {
        every { repository.findAll() } returns listOf(
            equipment(1L, "6Р12", "002"),
            equipment(2L, "16К20", "001"),
        )

        val result = service.search(null, null, null, EquipmentSortField.NAME, SortDirection.ASC)

        assertEquals(listOf(2L, 1L), result.map { it.id })
    }

    @Test
    @DisplayName("должен отсортировать по наименованию по убыванию")
    fun shouldSortByNameDescending() {
        every { repository.findAll() } returns listOf(
            equipment(1L, "6Р12", "002"),
            equipment(2L, "16К20", "001"),
        )

        val result = service.search(null, null, null, EquipmentSortField.NAME, SortDirection.DESC)

        assertEquals(listOf(1L, 2L), result.map { it.id })
    }

    @Test
    @DisplayName("должен отсортировать по дате следующего ТО, записи без даты в конце")
    fun shouldSortByNextMaintenanceDateWithNullsLast() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findAll() } returns listOf(
            equipment(1L).copy(nextMaintenanceDate = fixedToday.plusDays(5)),
            equipment(2L, "6Р12", "002", EquipmentType.MILLING).copy(nextMaintenanceDate = null),
            equipment(3L, "2Н135", "003", EquipmentType.DRILLING).copy(nextMaintenanceDate = fixedToday.minusDays(5)),
        )

        val result = service.search(null, null, null, EquipmentSortField.NEXT_MAINTENANCE_DATE, SortDirection.ASC)

        assertEquals(listOf(3L, 1L, 2L), result.map { it.id })
    }

    @Test
    @DisplayName("должен отсортировать по статусу ТО")
    fun shouldSortByMaintenanceStatus() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findAll() } returns listOf(
            equipment(1L).copy(nextMaintenanceDate = fixedToday.plusDays(30)),
            equipment(2L, "6Р12", "002", EquipmentType.MILLING).copy(nextMaintenanceDate = fixedToday.plusDays(2)),
            equipment(3L, "2Н135", "003", EquipmentType.DRILLING).copy(nextMaintenanceDate = fixedToday.minusDays(2)),
        )

        val result = service.search(null, null, null, EquipmentSortField.MAINTENANCE_STATUS, SortDirection.ASC)

        assertEquals(listOf(1L, 2L, 3L), result.map { it.id })
    }

    @Test
    @DisplayName("должен посчитать в сводке общее число станков и статусы ТО")
    fun shouldComputeSummaryCounts() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findAll() } returns listOf(
            equipment(1L).copy(nextMaintenanceDate = fixedToday.plusDays(30)),
            equipment(2L, "6Р12", "002", EquipmentType.MILLING).copy(nextMaintenanceDate = fixedToday.plusDays(8)),
            equipment(3L, "2Н135", "003", EquipmentType.DRILLING).copy(nextMaintenanceDate = fixedToday),
            equipment(4L, "3Б722", "004", EquipmentType.GRINDING).copy(nextMaintenanceDate = fixedToday.plusDays(7)),
            equipment(5L, "16К20", "005").copy(nextMaintenanceDate = fixedToday.minusDays(1)),
        )

        val summary = service.getSummary()

        assertEquals(5, summary.total)
        assertEquals(2, summary.ok)
        assertEquals(2, summary.dueSoon)
        assertEquals(1, summary.overdue)
    }

    @Test
    @DisplayName("должен разбить сводку по типам, включая типы с нулевым количеством")
    fun shouldBreakSummaryByTypeIncludingEmptyTypes() {
        val fixedToday = LocalDate.of(2026, 12, 1)
        val service = EquipmentService(repository, maintenanceRecordRepository, { fixedToday })
        every { repository.findAll() } returns listOf(
            equipment(1L, "16К20", "001", EquipmentType.LATHE).copy(nextMaintenanceDate = fixedToday.minusDays(2)),
            equipment(2L, "6Р12", "002", EquipmentType.MILLING).copy(nextMaintenanceDate = fixedToday.plusDays(3)),
        )

        val byType = service.getSummary().byType

        assertEquals(4, byType.size)
        assertEquals(listOf("LATHE", "MILLING", "DRILLING", "GRINDING"), byType.map { it.type.name })
        val lathe = byType.first { it.type == EquipmentType.LATHE }
        assertEquals(1, lathe.total)
        assertEquals(1, lathe.overdue)
        val milling = byType.first { it.type == EquipmentType.MILLING }
        assertEquals(1, milling.dueSoon)
        val drilling = byType.first { it.type == EquipmentType.DRILLING }
        assertEquals(0, drilling.total)
    }

    private fun equipment(
        id: Long,
        name: String = "16К20",
        inventoryNumber: String = "001",
        type: EquipmentType = EquipmentType.LATHE,
    ) = Equipment(id, name, type, inventoryNumber, null, MaintenanceStatus.OK)
}