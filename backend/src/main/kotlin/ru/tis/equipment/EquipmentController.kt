package ru.tis.equipment

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/equipment")
class EquipmentController(private val service: EquipmentService) {

    @GetMapping
    fun list(
        @RequestParam(required = false) search: String?,
        @RequestParam(required = false) type: EquipmentType?,
        @RequestParam(required = false) maintenanceStatus: MaintenanceStatus?,
        @RequestParam(required = false) sortBy: EquipmentSortField?,
        @RequestParam(required = false) sortDir: SortDirection?,
    ): List<Equipment> = service.search(search, type, maintenanceStatus, sortBy, sortDir)

    @GetMapping("/summary")
    fun summary(): EquipmentSummary = service.getSummary()

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): Equipment = service.findById(id)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: EquipmentRequest): Equipment =
        service.create(request)

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: EquipmentRequest): Equipment =
        service.update(id, request)

    @PutMapping("/{id}/maintenance-date")
    fun updateMaintenanceDate(
        @PathVariable id: Long,
        @Valid @RequestBody request: MaintenanceRequest,
    ): Equipment = service.updateMaintenanceDate(id, request.nextMaintenanceDate)

    @PostMapping("/{id}/maintenance-records")
    @ResponseStatus(HttpStatus.CREATED)
    fun addMaintenanceRecord(
        @PathVariable id: Long,
        @Valid @RequestBody request: MaintenanceRecordRequest,
    ): MaintenanceRecord = service.addMaintenanceRecord(id, request)

    @GetMapping("/{id}/maintenance-records")
    fun getMaintenanceHistory(@PathVariable id: Long): List<MaintenanceRecord> =
        service.getMaintenanceHistory(id)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) {
        service.delete(id)
    }
}