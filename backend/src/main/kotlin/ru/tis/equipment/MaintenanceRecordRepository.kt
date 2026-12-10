package ru.tis.equipment

import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository

@Repository
interface MaintenanceRecordRepository : CrudRepository<MaintenanceRecord, Long> {
    fun findByEquipmentIdOrderByMaintenanceDateDesc(equipmentId: Long): List<MaintenanceRecord>
    fun existsByEquipmentId(equipmentId: Long): Boolean
    fun findAllByEquipmentIdIn(equipmentIds: Collection<Long>): List<MaintenanceRecord>
}