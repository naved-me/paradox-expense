package com.expenseparadox.app.data

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class BudgetSummary(
    val monthlyBudget: Double,
    val totalSpentInCycle: Double,
    val totalCreditsInCycle: Double,
    val remainingBudget: Double,
    val daysRemaining: Int,
    val dailyAllowance: Double,
    val spentToday: Double,
    val todayRemaining: Double,
    val cycleStart: LocalDate,
    val cycleEnd: LocalDate
)

object BudgetCalculator {
    fun compute(
        config: BudgetConfigEntity,
        debitsInCycle: List<TransactionEntity>,
        creditsInCycle: List<TransactionEntity> = emptyList(),
        today: LocalDate = LocalDate.now()
    ): BudgetSummary {
        val zone = ZoneId.systemDefault()
        val (cycleStart, cycleEnd) = currentCycleBounds(today, config.cycleStartDay)

        val todayStartMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val totalSpent = debitsInCycle.sumOf { it.amount }
        val totalCredits = creditsInCycle.sumOf { it.amount }
        val spentToday = debitsInCycle.filter { it.smsTimestamp >= todayStartMs }.sumOf { it.amount }
        val spentBeforeToday = totalSpent - spentToday

        val remainingBudget = config.monthlyBudget - totalSpent
        val daysRemaining = (ChronoUnit.DAYS.between(today, cycleEnd).toInt() + 1).coerceAtLeast(1)

        // Allowance per day based on budget left at start of today
        val budgetAtStartOfToday = config.monthlyBudget - spentBeforeToday
        val dailyAllowance = (budgetAtStartOfToday / daysRemaining).coerceAtLeast(0.0)
        val todayRemaining = dailyAllowance - spentToday

        return BudgetSummary(
            monthlyBudget = config.monthlyBudget,
            totalSpentInCycle = totalSpent,
            totalCreditsInCycle = totalCredits,
            remainingBudget = remainingBudget,
            daysRemaining = daysRemaining,
            dailyAllowance = dailyAllowance,
            spentToday = spentToday,
            todayRemaining = todayRemaining,
            cycleStart = cycleStart,
            cycleEnd = cycleEnd
        )
    }

    fun currentCycleBounds(today: LocalDate, cycleStartDay: Int): Pair<LocalDate, LocalDate> {
        return cycleBoundsForOffset(today, cycleStartDay, 0)
    }

    fun cycleBoundsForOffset(
        today: LocalDate,
        cycleStartDay: Int,
        offsetMonths: Int
    ): Pair<LocalDate, LocalDate> {
        val clampedDay = cycleStartDay.coerceIn(1, 28)
        val currentStart = if (today.dayOfMonth >= clampedDay) {
            today.withDayOfMonth(clampedDay)
        } else {
            today.minusMonths(1).withDayOfMonth(clampedDay)
        }
        val start = currentStart.plusMonths(offsetMonths.toLong())
        val end = start.plusMonths(1).minusDays(1)
        return start to end
    }
}
