package ru.tis.equipment

import java.time.LocalDate
import org.springframework.data.annotation.Id

data class Equipment(
    @Id val id: Long? = null,
    val name: String,
    val type: EquipmentType,
    val inventoryNumber: String,
    val nextMaintenanceDate: LocalDate? = null,
)