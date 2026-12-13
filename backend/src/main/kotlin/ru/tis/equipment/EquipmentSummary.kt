package ru.tis.equipment

data class EquipmentSummary(
    val total: Int,
    val ok: Int,
    val dueSoon: Int,
    val overdue: Int,
    val byType: List<EquipmentTypeSummary>,
)

data class EquipmentTypeSummary(
    val type: EquipmentType,
    val total: Int,
    val ok: Int,
    val dueSoon: Int,
    val overdue: Int,
)