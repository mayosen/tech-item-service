package ru.tis.equipment

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class EquipmentRequest(
    @field:NotBlank(message = "name is required")
    val name: String,

    @field:NotNull(message = "type is required")
    val type: EquipmentType,

    @field:NotBlank(message = "inventoryNumber is required")
    val inventoryNumber: String,
)