package ru.tis.equipment

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
    @DisplayName("должен вернуть все записи оборудования")
    fun shouldReturnAllEquipment() {
        val list = listOf(equipment(1L), equipment(2L))
        every { repository.findAll() } returns list

        assertEquals(list, service.findAll())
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
    @DisplayName("должен обновить существующее оборудование")
    fun shouldUpdateEquipment() {
        val request = EquipmentRequest("6Р12", EquipmentType.MILLING, "002")
        every { repository.findById(1L) } returns Optional.of(equipment(1L))
        every { repository.save(any()) } answers { firstArg() }

        val updated = service.update(1L, request)

        assertEquals(1L, updated.id)
        assertEquals("6Р12", updated.name)
        assertEquals(EquipmentType.MILLING, updated.type)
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

    private fun equipment(id: Long) = Equipment(id, "16К20", EquipmentType.LATHE, "001")
}