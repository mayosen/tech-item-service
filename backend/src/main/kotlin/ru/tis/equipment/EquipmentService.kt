package ru.tis.equipment

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class EquipmentService(
    private val repository: EquipmentRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) {

    fun search(
        search: String?,
        type: EquipmentType?,
        maintenanceStatus: MaintenanceStatus? = null,
    ): List<Equipment> =
        repository.findAll()
            .filter { equipment ->
                val matchesSearch = search.isNullOrBlank() ||
                    equipment.name.contains(search, ignoreCase = true) ||
                    equipment.inventoryNumber.contains(search, ignoreCase = true)
                val matchesType = type == null || equipment.type == type
                matchesSearch && matchesType
            }
            .map { withStatus(it) }
            .filter { maintenanceStatus == null || it.maintenanceStatus == maintenanceStatus }
            .sortedBy { it.id }

    fun findById(id: Long): Equipment =
        withStatus(repository.findById(id).orElseThrow { notFound(id) })

    fun create(request: EquipmentRequest): Equipment =
        withStatus(repository.save(toEntity(request)))

    fun update(id: Long, request: EquipmentRequest): Equipment {
        val existing = repository.findById(id).orElseThrow { notFound(id) }
        val updated = Equipment(
            id = existing.id,
            name = request.name,
            type = request.type,
            inventoryNumber = request.inventoryNumber,
            nextMaintenanceDate = existing.nextMaintenanceDate,
        )
        return withStatus(repository.save(updated))
    }

    fun updateMaintenanceDate(id: Long, date: LocalDate): Equipment {
        val existing = repository.findById(id).orElseThrow { notFound(id) }
        return withStatus(repository.save(existing.copy(nextMaintenanceDate = date)))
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

    private fun withStatus(equipment: Equipment): Equipment =
        equipment.copy(maintenanceStatus = computeStatus(equipment))

    private fun computeStatus(equipment: Equipment): MaintenanceStatus {
        val date = equipment.nextMaintenanceDate ?: return MaintenanceStatus.OK
        val daysUntil = ChronoUnit.DAYS.between(today(), date)
        return when {
            daysUntil < 0 -> MaintenanceStatus.OVERDUE
            daysUntil <= 7 -> MaintenanceStatus.DUE_SOON
            else -> MaintenanceStatus.OK
        }
    }

    private fun notFound(id: Long) =
        ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment with id $id not found")
}