package com.example.automate.feature.expenses.data

import com.example.automate.data.local.ExpenseDao
import com.example.automate.data.local.ExpenseEntity
import com.example.automate.feature.expenses.domain.repository.ExpenseRepository
import com.example.automate.feature.expenses.domain.model.Expense
import com.example.automate.feature.expenses.domain.model.ExpenseCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Доступ до витрат одного авто. */
class RoomExpenseRepository(
    private val dao: ExpenseDao,
) : ExpenseRepository {

    override fun observeForVehicle(vehicleId: Long): Flow<List<Expense>> =
        dao.observeForVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override fun observeExpense(id: Long): Flow<Expense?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun add(expense: Expense): Long = dao.insert(expense.toEntity())

    override suspend fun update(expense: Expense) = dao.update(expense.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun countForVehicle(vehicleId: Long): Int = dao.countForVehicle(vehicleId)
}

private fun ExpenseEntity.toDomain(): Expense = Expense(
    id = id,
    vehicleId = vehicleId,
    category = ExpenseCategory.fromStorage(category),
    amount = amount,
    spentAt = spentAt,
    mileageKm = mileageKm,
    liters = liters,
    isFullTank = isFullTank,
    note = note,
)

private fun Expense.toEntity(): ExpenseEntity = ExpenseEntity(
    id = id,
    vehicleId = vehicleId,
    category = category.name,
    amount = amount,
    spentAt = spentAt,
    mileageKm = mileageKm,
    liters = liters,
    isFullTank = isFullTank,
    note = note?.trim()?.takeIf { it.isNotEmpty() },
)
