package com.example.automate.feature.expenses.domain.usecase

import com.example.automate.feature.expenses.domain.model.Expense
import com.example.automate.feature.expenses.domain.model.ExpenseCategory

/**
 * Результат розрахунку витрати пального.
 *
 * [NotEnoughData] це не помилка, а звичайний стан: щоб порахувати витрату,
 * потрібні щонайменше дві повні заправки з указаним пробігом. Екран має
 * показати це як підказку, а не як збій.
 */
sealed interface FuelConsumption {

    data class Calculated(
        val litersPer100Km: Double,
        val totalLiters: Double,
        val totalDistanceKm: Int,
        val totalFuelCost: Double,
        val costPer100Km: Double,
        val intervalsUsed: Int,
    ) : FuelConsumption

    data class NotEnoughData(val reason: Reason) : FuelConsumption {
        enum class Reason {
            NO_FUEL_RECORDS,
            NEED_SECOND_FULL_TANK,
            NO_MILEAGE,
            ZERO_DISTANCE,
        }
    }
}

/**
 * Рахує середню витрату пального методом повних заправок (full-to-full).
 *
 * Суть методу: якщо бак заповнено до повного двічі, то обʼєм другої заправки
 * дорівнює пальному, спаленому між цими двома точками. Тому витрата це
 * `літри другої заправки × 100 / пройдена відстань`.
 *
 * Чому саме так, а не «усі літри поділити на весь пробіг»: при частковій
 * заправці невідомо, скільько пального лишилось у баку, і сума літрів не
 * відповідає спаленому обʼєму. Часткові заправки тому враховуються у вартість,
 * але не створюють розрахункового інтервалу.
 *
 * Перша повна заправка задає лише початок відліку, її літри в розрахунок не
 * входять — саме через це потрібні дві заправки, а не одна.
 */
class CalculateFuelConsumptionUseCase {

    operator fun invoke(expenses: List<Expense>): FuelConsumption {
        val fuelRecords = expenses.filter { it.category == ExpenseCategory.FUEL }
        if (fuelRecords.isEmpty()) {
            return FuelConsumption.NotEnoughData(
                FuelConsumption.NotEnoughData.Reason.NO_FUEL_RECORDS
            )
        }

        val totalFuelCost = fuelRecords.sumOf { it.amount }

        val fullTanks = fuelRecords
            .filter { it.isFullTank && it.mileageKm != null && (it.liters ?: 0.0) > 0 }
            .sortedBy { it.mileageKm }

        if (fullTanks.none { it.mileageKm != null }) {
            return FuelConsumption.NotEnoughData(
                FuelConsumption.NotEnoughData.Reason.NO_MILEAGE
            )
        }
        if (fullTanks.size < 2) {
            return FuelConsumption.NotEnoughData(
                FuelConsumption.NotEnoughData.Reason.NEED_SECOND_FULL_TANK
            )
        }

        var litersBurned = 0.0
        var distanceKm = 0
        var intervals = 0

        // Кожна пара сусідніх повних заправок дає один інтервал. Літри беруться
        // з другої заправки пари, бо саме вона долила спалене.
        for (index in 1 until fullTanks.size) {
            val previous = fullTanks[index - 1]
            val current = fullTanks[index]
            val from = previous.mileageKm ?: continue
            val to = current.mileageKm ?: continue
            val segment = to - from
            // Нульовий або відʼємний відрізок означає помилку введення пробігу,
            // і такий інтервал пропускається, щоб не отримати ділення на нуль.
            if (segment <= 0) continue

            litersBurned += current.liters ?: 0.0
            distanceKm += segment
            intervals++
        }

        if (intervals == 0 || distanceKm <= 0) {
            return FuelConsumption.NotEnoughData(
                FuelConsumption.NotEnoughData.Reason.ZERO_DISTANCE
            )
        }

        val litersPer100 = litersBurned * 100.0 / distanceKm
        val fuelCostInIntervals = (1 until fullTanks.size)
            .filter { index ->
                val from = fullTanks[index - 1].mileageKm
                val to = fullTanks[index].mileageKm
                from != null && to != null && to - from > 0
            }
            .sumOf { fullTanks[it].amount }

        return FuelConsumption.Calculated(
            litersPer100Km = litersPer100,
            totalLiters = litersBurned,
            totalDistanceKm = distanceKm,
            totalFuelCost = totalFuelCost,
            costPer100Km = fuelCostInIntervals * 100.0 / distanceKm,
            intervalsUsed = intervals,
        )
    }
}
