package ru.tis.equipment

import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository

@Repository
interface EquipmentRepository : CrudRepository<Equipment, Long>