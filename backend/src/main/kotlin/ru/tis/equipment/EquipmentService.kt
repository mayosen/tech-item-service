package ru.tis.equipment

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class EquipmentService(private val repository: EquipmentRepository) {

    fun findAll(): List<Equipment> = repository.findAll().toList()

    fun findById(id: Long): Equipment =
        repository.findById(id).orElseThrow { notFound(id) }

    fun create(request: EquipmentRequest): Equipment =
        repository.save(toEntity(request))

    fun update(id: Long, request: EquipmentRequest): Equipment {
        val existing = repository.findById(id).orElseThrow { notFound(id) }
        val updated = Equipment(
            id = existing.id,
            name = request.name,
            type = request.type,
            inventoryNumber = request.inventoryNumber,
        )
        return repository.save(updated)
    }

    fun delete(id: Long) {
        if (!repository.existsById(id)) {
            throw notFound(id)
        }
        repository.deleteById(id)
    }

    private fun toEntity(request: EquipmentRequest) = Equipment(
        name = request.name,
        type = request.type,
        inventoryNumber = request.inventoryNumber,
    )

    private fun notFound(id: Long) =
        ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment with id $id not found")
}