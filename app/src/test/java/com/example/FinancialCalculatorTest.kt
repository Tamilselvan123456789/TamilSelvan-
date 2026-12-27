package com.example

import com.example.data.db.AmountGivenEntity
import com.example.data.db.ChitGroupEntity
import com.example.data.db.MemberEntity
import com.example.data.db.PaymentEntity
import com.example.domain.CurrencyUtils
import com.example.domain.FinancialCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class FinancialCalculatorTest {

    private val groupA = ChitGroupEntity(
        id = "GRP001", name = "Alpha Chit", totalAmount = 100000.0,
        memberCount = 10, durationMonths = 10,
        startDate = "2026-01-01", endDate = "2026-11-01", status = "ACTIVE"
    )
    private val groupDone = ChitGroupEntity(
        id = "GRP002", name = "Old Chit", totalAmount = 50000.0,
        memberCount = 5, durationMonths = 5,
        startDate = "2025-01-01", endDate = "2025-06-01", status = "COMPLETED"
    )
    private val mem1 = MemberEntity(
        id = "MEM001", groupId = "GRP001", name = "Karthik",
        mobile = "9876543210", address = "Madurai", joiningDate = "2026-01-01"
    )
    private val mem2 = MemberEntity(
        id = "MEM002", groupId = "GRP001", name = "Priya",
        mobile = "9123456780", address = "Chennai", joiningDate = "2026-01-01"
    )

    @Test
    fun indianCurrencyFormatting_isAccurate() {
        assertEquals("₹0", CurrencyUtils.formatInr(0.0))
        assertEquals("₹999", CurrencyUtils.formatInr(999.0))
        assertEquals("₹1,25,000", CurrencyUtils.formatInr(125000.0))
        assertEquals("₹12,34,567.50", CurrencyUtils.formatInr(1234567.5, showDecimals = true))
        assertEquals("-₹5,000", CurrencyUtils.formatInr(-5000.0))
    }

    @Test
    fun dashboardStats_separatesActiveAndCompletedGroupsAndHandlesPartialPayments() {
        val payments = listOf(
            PaymentEntity("PAY0001", "GRP001", "MEM001", 1, "2026-01", "2026-01-10", 15000.0),
            PaymentEntity("PAY0002", "GRP001", "MEM001", 2, "2026-02", "2026-02-10", 10000.0), // partial
            PaymentEntity("PAY0003", "GRP001", "MEM002", 2, "2026-02", "2026-02-10", 7500.0),  // different amount
            PaymentEntity("PAY0004", "GRP002", "MEM001", 1, "2025-01", "2025-01-10", 50000.0)  // completed group
        )
        val dist = listOf(
            AmountGivenEntity("GVN0001", "GRP001", "MEM001", 1, "2026-01", "2026-01-15", 80000.0, 20000.0)
        )

        val stats = FinancialCalculator.calculateDashboardStats(
            groups = listOf(groupA, groupDone),
            members = listOf(mem1, mem2),
            payments = payments,
            distributions = dist,
            todayIso = "2026-02-10"
        )

        assertEquals(2, stats.totalMembers)
        assertEquals(1, stats.activeGroups)
        assertEquals(1, stats.completedGroups)
        assertEquals(100000.0, stats.totalChitAmount, 0.01)
        assertEquals(32500.0, stats.totalCollection, 0.01)
        assertEquals(17500.0, stats.todaysCollection, 0.01)
        // Member 1 owes 75,000 + Member 2 owes 92,500 = 167,500
        assertEquals(167500.0, stats.pendingBalance, 0.01)
        assertEquals(80000.0, stats.totalAmountGiven, 0.01)
    }

    @Test
    fun distributionRemainingPool_excludesEditedRecord() {
        val existing = listOf(
            AmountGivenEntity("GVN0001", "GRP001", "MEM001", 1, "2026-01", "2026-01-15", 30000.0, 70000.0),
            AmountGivenEntity("GVN0002", "GRP001", "MEM002", 2, "2026-02", "2026-02-15", 20000.0, 50000.0)
        )
        val newRemaining = FinancialCalculator.calculateRemainingPoolForDistribution(
            groupTotalAmount = 100000.0,
            existingDistributionsInGroup = existing,
            newGivenAmount = 25000.0,
            excludingId = "GVN0002"
        )
        assertEquals(45000.0, newRemaining, 0.01)
    }

    @Test
    fun deletedPayments_areExcludedFromReports() {
        val payments = listOf(
            PaymentEntity("PAY0001", "GRP001", "MEM001", 1, "2026-01", "2026-01-10", 12000.0, isDeleted = false),
            PaymentEntity("PAY0002", "GRP001", "MEM001", 1, "2026-01", "2026-01-10", 8000.0, isDeleted = true)
        )
        val daily = FinancialCalculator.buildDailyReport(
            date = "2026-01-10", groupId = null, memberId = null,
            groups = listOf(groupA), members = listOf(mem1), payments = payments, distributions = emptyList()
        )
        assertEquals(12000.0, daily.collection, 0.01)
        assertEquals(1, daily.payments.size)
    }
}
