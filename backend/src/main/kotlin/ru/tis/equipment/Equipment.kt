package ru.tis.equipment

import java.time.LocalDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Transient

data class Equipment(
    @Id val id: Long? = null,
    val name: String,
    val type: EquipmentType,
    val inventoryNumber: String,
    val nextMaintenanceDate: LocalDate? = null,
    @Transient val maintenanceStatus: MaintenanceStatus? = null,
    @Transient val hasMaintenanceRecords: Boolean = false,
)