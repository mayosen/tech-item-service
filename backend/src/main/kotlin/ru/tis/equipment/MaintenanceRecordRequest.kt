package ru.tis.equipment

import java.time.LocalDate
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class MaintenanceRecordRequest(
    @field:NotNull(message = "maintenanceDate is required")
    val maintenanceDate: LocalDate,

    @field:NotBlank(message = "description is required")
    val description: String,
)