package ru.tis.equipment

import java.time.LocalDate
import jakarta.validation.constraints.NotNull

data class MaintenanceRequest(
    @field:NotNull(message = "nextMaintenanceDate is required")
    val nextMaintenanceDate: LocalDate,
)