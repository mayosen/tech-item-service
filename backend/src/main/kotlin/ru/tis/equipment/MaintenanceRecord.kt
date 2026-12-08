package ru.tis.equipment

import java.time.LocalDate
import org.springframework.data.annotation.Id

data class MaintenanceRecord(
    @Id val id: Long? = null,
    val equipmentId: Long,
    val maintenanceDate: LocalDate,
    val description: String,
)