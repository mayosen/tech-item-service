package ru.tis.equipment

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Comparator
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class EquipmentService(
    private val repository: EquipmentRepository,
    private val maintenanceRecordRepository: MaintenanceRecordRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) {

    fun search(
        search: String?,
        type: EquipmentType?,
        maintenanceStatus: MaintenanceStatus? = null,
        sortBy: EquipmentSortField? = null,
        sortDir: SortDirection? = null,
    ): List<Equipment> {
        val candidates = repository.findAll().filter { equipment ->
            val matchesSearch = search.isNullOrBlank() ||
                equipment.name.contains(search, ignoreCase = true) ||
                equipment.inventoryNumber.contains(search, ignoreCase = true)
            val matchesType = type == null || equipment.type == type
            matchesSearch && matchesType
        }
        val equipmentIds = candidates.mapNotNull { it.id }
        val idsWithRecords = if (equipmentIds.isEmpty()) {
            emptySet()
        } else {
            maintenanceRecordRepository.findAllByEquipmentIdIn(equipmentIds)
                .mapTo(mutableSetOf()) { it.equipmentId }
        }
        return candidates
            .map { withDetails(it, it.id?.let(idsWithRecords::contains) ?: false) }
            .filter { maintenanceStatus == null || it.maintenanceStatus == maintenanceStatus }
            .let { sort(it, sortBy, sortDir) }
    }

    private fun sort(
        items: List<Equipment>,
        sortBy: EquipmentSortField?,
        sortDir: SortDirection?,
    ): List<Equipment> {
        if (sortBy == null) {
            return items.sortedBy { it.id }
        }
        val comparator: Comparator<Equipment> = when (sortBy) {
            EquipmentSortField.NAME -> compareBy { it.name.lowercase() }
            EquipmentSortField.TYPE -> compareBy { it.type }
            EquipmentSortField.INVENTORY_NUMBER -> compareBy { it.inventoryNumber.lowercase() }
            EquipmentSortField.NEXT_MAINTENANCE_DATE -> Comparator { a, b ->
                val da = a.nextMaintenanceDate
                val db = b.nextMaintenanceDate
                when {
                    da == null && db == null -> 0
                    da == null -> 1
                    db == null -> -1
                    else -> da.compareTo(db)
                }
            }
            EquipmentSortField.MAINTENANCE_STATUS ->
                compareBy { it.maintenanceStatus ?: MaintenanceStatus.OK }
        }
        return items.sortedWith(if (sortDir == SortDirection.DESC) comparator.reversed() else comparator)
    }

    fun getSummary(): EquipmentSummary {
        val items = repository.findAll().map { withDetails(it, false) }
        return EquipmentSummary(
            total = items.size,
            ok = items.count { it.maintenanceStatus == MaintenanceStatus.OK },
            dueSoon = items.count { it.maintenanceStatus == MaintenanceStatus.DUE_SOON },
            overdue = items.count { it.maintenanceStatus == MaintenanceStatus.OVERDUE },
            byType = EquipmentType.entries.map { type ->
                val typed = items.filter { it.type == type }
                EquipmentTypeSummary(
                    type = type,
                    total = typed.size,
                    ok = typed.count { it.maintenanceStatus == MaintenanceStatus.OK },
                    dueSoon = typed.count { it.maintenanceStatus == MaintenanceStatus.DUE_SOON },
                    overdue = typed.count { it.maintenanceStatus == MaintenanceStatus.OVERDUE },
                )
            },
        )
    }

    fun findById(id: Long): Equipment {
        val equipment = repository.findById(id).orElseThrow { notFound(id) }
        return withDetails(equipment, hasRecords(equipment))
    }

    fun create(request: EquipmentRequest): Equipment {
        val saved = repository.save(toEntity(request))
        return withDetails(saved, hasRecords(saved))
    }

    fun update(id: Long, request: EquipmentRequest): Equipment {
        val existing = repository.findById(id).orElseThrow { notFound(id) }
        val updated = Equipment(
            id = existing.id,
            name = request.name,
            type = request.type,
            inventoryNumber = request.inventoryNumber,
            nextMaintenanceDate = existing.nextMaintenanceDate,
        )
        val saved = repository.save(updated)
        return withDetails(saved, hasRecords(saved))
    }

    fun updateMaintenanceDate(id: Long, date: LocalDate): Equipment {
        if (date.isBefore(today())) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "nextMaintenanceDate cannot be in the past")
        }
        val existing = repository.findById(id).orElseThrow { notFound(id) }
        val saved = repository.save(existing.copy(nextMaintenanceDate = date))
        return withDetails(saved, hasRecords(saved))
    }

    fun delete(id: Long) {
        if (!repository.existsById(id)) {
            throw notFound(id)
        }
        repository.deleteById(id)
    }

    fun addMaintenanceRecord(equipmentId: Long, request: MaintenanceRecordRequest): MaintenanceRecord {
        if (request.maintenanceDate.isAfter(today())) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "maintenanceDate cannot be in the future")
        }
        val equipment = repository.findById(equipmentId).orElseThrow { notFound(equipmentId) }
        if (equipment.nextMaintenanceDate != null && !equipment.nextMaintenanceDate.isAfter(today())) {
            repository.save(equipment.copy(nextMaintenanceDate = null))
        }
        return maintenanceRecordRepository.save(
            MaintenanceRecord(
                equipmentId = equipmentId,
                maintenanceDate = request.maintenanceDate,
                description = request.description.trim(),
            ),
        )
    }

    fun getMaintenanceHistory(equipmentId: Long): List<MaintenanceRecord> {
        if (!repository.existsById(equipmentId)) {
            throw notFound(equipmentId)
        }
        return maintenanceRecordRepository.findByEquipmentIdOrderByMaintenanceDateDesc(equipmentId)
    }

    private fun toEntity(request: EquipmentRequest) = Equipment(
        name = request.name,
        type = request.type,
        inventoryNumber = request.inventoryNumber,
    )

    private fun hasRecords(equipment: Equipment): Boolean =
        equipment.id?.let { maintenanceRecordRepository.existsByEquipmentId(it) } ?: false

    private fun withDetails(equipment: Equipment, hasMaintenanceRecords: Boolean): Equipment =
        equipment.copy(
            maintenanceStatus = computeStatus(equipment),
            hasMaintenanceRecords = hasMaintenanceRecords,
        )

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