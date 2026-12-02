package com.example.automate.feature.expenses.domain.repository

import com.example.automate.feature.expenses.domain.model.Expense
import kotlinx.coroutines.flow.Flow

/** Контракт обліку витрат. Реалізація: `RoomExpenseRepository`. */
interface ExpenseRepository {
    fun observeForVehicle(vehicleId: Long): Flow<List<Expense>>
    fun observeExpense(id: Long): Flow<Expense?>
    suspend fun add(expense: Expense): Long
    suspend fun update(expense: Expense)
    suspend fun delete(id: Long)
    suspend fun countForVehicle(vehicleId: Long): Int
}
