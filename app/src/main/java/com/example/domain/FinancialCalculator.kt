package com.example.domain

import com.example.data.db.AmountGivenEntity
import com.example.data.db.ChitGroupEntity
import com.example.data.db.MemberEntity
import com.example.data.db.PaymentEntity
import com.example.data.model.DailyReport
import com.example.data.model.DashboardStats
import com.example.data.model.GroupStatus
import com.example.data.model.GroupSummary
import com.example.data.model.MemberSummary
import com.example.data.model.MonthOption
import com.example.data.model.MonthlyMemberBreakdown
import com.example.data.model.MonthlyReport
import com.example.data.model.YearlyMonthRow
import com.example.data.model.YearlyReport
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

object DateUtils {
    private fun isoDateFmt() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun monthKeyFmt() = SimpleDateFormat("yyyy-MM", Locale.US)
    private fun monthDisplayFmt() = SimpleDateFormat("MMM yyyy", Locale.ENGLISH)
    private fun displayDateFmt() = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private fun dateTimeFmt() = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)

    fun todayIso(): String = isoDateFmt().format(Date())

    fun currentMonthKey(): String = monthKeyFmt().format(Date())

    fun currentYear(): String = todayIso().take(4)

    fun formatMillisDateTime(millis: Long): String = dateTimeFmt().format(Date(millis))

    fun formatIsoDisplay(isoDate: String): String {
        return try {
            val d = isoDateFmt().parse(isoDate)
            if (d != null) displayDateFmt().format(d) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatMonthKeyDisplay(monthKey: String): String {
        return try {
            val d = monthKeyFmt().parse(monthKey)
            if (d != null) monthDisplayFmt().format(d) else monthKey
        } catch (_: Exception) {
            monthKey
        }
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        return try {
            val d = monthKeyFmt().parse(monthKey) ?: return monthKey
            val cal = Calendar.getInstance().apply {
                time = d
                add(Calendar.MONTH, deltaMonths)
            }
            monthKeyFmt().format(cal.time)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun millisToIso(millis: Long): String = isoDateFmt().format(Date(millis))

    fun isoToMillis(isoDate: String): Long {
        return try {
            isoDateFmt().parse(isoDate)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun addMonthsIso(startIso: String, months: Int): String {
        return try {
            val date = isoDateFmt().parse(startIso) ?: return startIso
            val cal = Calendar.getInstance().apply {
                time = date
                add(Calendar.MONTH, max(0, months))
            }
            isoDateFmt().format(cal.time)
        } catch (_: Exception) {
            startIso
        }
    }

    fun generateMonthOptions(startDateIso: String, durationMonths: Int): List<MonthOption> {
        val safeDuration = max(1, durationMonths)
        val cal = Calendar.getInstance()
        try {
            val parsed = isoDateFmt().parse(startDateIso)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
            // fallback to current date
        }
        return (1..safeDuration).map { index ->
            val key = monthKeyFmt().format(cal.time)
            val label = "M$index • ${monthDisplayFmt().format(cal.time)}"
            cal.add(Calendar.MONTH, 1)
            MonthOption(monthNumber = index, monthKey = key, displayLabel = label)
        }
    }

    fun allMonthsOfYear(year: String): List<Pair<String, String>> {
        val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return names.mapIndexed { idx, name ->
            val mm = (idx + 1).toString().padStart(2, '0')
            "$year-$mm" to "$name $year"
        }
    }
}

object CurrencyUtils {
    /**
     * Formats amounts in Indian Rupee numbering style (e.g., ₹1,25,000 or ₹1,25,000.50).
     */
    fun formatInr(amount: Double, showDecimals: Boolean = false): String {
        val negative = amount < 0
        val absVal = abs(amount)
        val hasFraction = absVal % 1.0 != 0.0
        val roundedInt = absVal.toLong()
        val intStr = formatIndianInteger(roundedInt)
        val body = if (showDecimals || hasFraction) {
            val dec = DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(absVal)
            val frac = dec.substringAfter('.')
            if (frac == "00" && !showDecimals) intStr else "$intStr.$frac"
        } else {
            intStr
        }
        return if (negative) "-₹$body" else "₹$body"
    }

    private fun formatIndianInteger(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$grouped,$lastThree"
    }

    fun parseAmount(input: String): Double? {
        val cleaned = input.replace(",", "").replace("₹", "").trim()
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }
}

object FinancialCalculator {

    fun calculateDashboardStats(
        groups: List<ChitGroupEntity>,
        members: List<MemberEntity>,
        payments: List<PaymentEntity>,
        distributions: List<AmountGivenEntity>,
        todayIso: String = DateUtils.todayIso()
    ): DashboardStats {
        val activeGroupsList = groups.filter { it.status == GroupStatus.ACTIVE.code }
        val activeGroupIds = activeGroupsList.map { it.id }.toSet()
        val completedCount = groups.count { it.status == GroupStatus.COMPLETED.code }

        val activeMembers = members.filter { it.isActive && it.groupId in activeGroupIds }
        val totalChitAmount = activeGroupsList.sumOf { it.totalAmount }

        val activePayments = payments.filter { !it.isDeleted && it.groupId in activeGroupIds }
        val totalCollection = activePayments.sumOf { it.amount }
        val todaysCollection = activePayments.filter { it.paymentDate == todayIso }.sumOf { it.amount }

        // Pending balance across active groups = sum of each active member's remaining (chitAmount - paid)
        // OR if no members are assigned yet, group's totalAmount - group's collection
        val paymentsByMember = activePayments.groupBy { it.memberId }
        val groupMap = activeGroupsList.associateBy { it.id }
        val pendingBalance = if (activeMembers.isNotEmpty()) {
            val memberPendingSum = activeMembers.sumOf { m ->
                val groupTotal = groupMap[m.groupId]?.totalAmount ?: 0.0
                val paid = paymentsByMember[m.id]?.sumOf { it.amount } ?: 0.0
                max(0.0, groupTotal - paid)
            }
            val groupsWithoutMembersPending = activeGroupsList
                .filter { g -> activeMembers.none { it.groupId == g.id } }
                .sumOf { g ->
                    val gPaid = activePayments.filter { it.groupId == g.id }.sumOf { it.amount }
                    max(0.0, g.totalAmount - gPaid)
                }
            memberPendingSum + groupsWithoutMembersPending
        } else {
            max(0.0, totalChitAmount - totalCollection)
        }

        val totalGiven = distributions
            .filter { !it.isDeleted && it.groupId in activeGroupIds }
            .sumOf { it.givenAmount }

        return DashboardStats(
            totalMembers = activeMembers.size,
            activeGroups = activeGroupsList.size,
            completedGroups = completedCount,
            totalChitAmount = totalChitAmount,
            totalCollection = totalCollection,
            pendingBalance = pendingBalance,
            todaysCollection = todaysCollection,
            totalAmountGiven = totalGiven
        )
    }

    fun buildGroupSummaries(
        groups: List<ChitGroupEntity>,
        members: List<MemberEntity>,
        payments: List<PaymentEntity>,
        distributions: List<AmountGivenEntity>
    ): List<GroupSummary> {
        val activeMembersByGroup = members.filter { it.isActive }.groupBy { it.groupId }
        val paymentsByGroup = payments.filter { !it.isDeleted }.groupBy { it.groupId }
        val givenByGroup = distributions.filter { !it.isDeleted }.groupBy { it.groupId }

        return groups.map { g ->
            val gMembers = activeMembersByGroup[g.id].orEmpty()
            val gPayments = paymentsByGroup[g.id].orEmpty()
            val gGiven = givenByGroup[g.id].orEmpty()
            val totalCol = gPayments.sumOf { it.amount }
            val totalGvn = gGiven.sumOf { it.givenAmount }
            val pending = if (gMembers.isNotEmpty()) {
                val paidByMember = gPayments.groupBy { it.memberId }
                gMembers.sumOf { m ->
                    val paid = paidByMember[m.id]?.sumOf { it.amount } ?: 0.0
                    max(0.0, g.totalAmount - paid)
                }
            } else {
                max(0.0, g.totalAmount - totalCol)
            }
            GroupSummary(
                group = g,
                activeMembers = gMembers.size,
                totalCollection = totalCol,
                pendingBalance = pending,
                totalAmountGiven = totalGvn,
                remainingPool = max(0.0, g.totalAmount - totalGvn)
            )
        }
    }

    fun buildMemberSummaries(
        members: List<MemberEntity>,
        groups: List<ChitGroupEntity>,
        payments: List<PaymentEntity>
    ): List<MemberSummary> {
        val groupMap = groups.associateBy { it.id }
        val paymentsByMember = payments.filter { !it.isDeleted }.groupBy { it.memberId }

        return members.filter { it.isActive }.map { m ->
            val group = groupMap[m.groupId]
            val mPayments = paymentsByMember[m.id].orEmpty()
            val totalPaid = mPayments.sumOf { it.amount }
            val groupTotal = group?.totalAmount ?: 0.0
            MemberSummary(
                member = m,
                groupName = group?.name ?: "-",
                totalChitAmount = groupTotal,
                totalPaid = totalPaid,
                remainingBalance = max(0.0, groupTotal - totalPaid),
                totalPaymentsCount = mPayments.size
            )
        }
    }

    fun calculateRemainingPoolForDistribution(
        groupTotalAmount: Double,
        existingDistributionsInGroup: List<AmountGivenEntity>,
        newGivenAmount: Double,
        excludingId: String? = null
    ): Double {
        val alreadyGiven = existingDistributionsInGroup
            .filter { !it.isDeleted && it.id != excludingId }
            .sumOf { it.givenAmount }
        return max(0.0, groupTotalAmount - alreadyGiven - newGivenAmount)
    }

    fun buildDailyReport(
        date: String,
        groupId: String?,
        memberId: String?,
        groups: List<ChitGroupEntity>,
        members: List<MemberEntity>,
        payments: List<PaymentEntity>,
        distributions: List<AmountGivenEntity>
    ): DailyReport {
        val filteredPayments = payments.filter { p ->
            !p.isDeleted &&
                p.paymentDate == date &&
                (groupId == null || p.groupId == groupId) &&
                (memberId == null || p.memberId == memberId)
        }
        val filteredDist = distributions.filter { d ->
            !d.isDeleted &&
                d.givenDate == date &&
                (groupId == null || d.groupId == groupId) &&
                (memberId == null || d.memberId == memberId)
        }
        val scopedGroups = groups.filter { groupId == null || it.id == groupId }
        val scopedMembers = members.filter { it.isActive && (groupId == null || it.groupId == groupId) && (memberId == null || it.id == memberId) }
        val scopedSummaries = buildMemberSummaries(scopedMembers, scopedGroups, payments)
        val pending = scopedSummaries.sumOf { it.remainingBalance }

        return DailyReport(
            date = date,
            collection = filteredPayments.sumOf { it.amount },
            payments = filteredPayments,
            pendingBalance = pending,
            amountGivenTotal = filteredDist.sumOf { it.givenAmount },
            distributions = filteredDist
        )
    }

    fun buildMonthlyReport(
        monthKey: String,
        groupId: String?,
        groups: List<ChitGroupEntity>,
        members: List<MemberEntity>,
        payments: List<PaymentEntity>,
        distributions: List<AmountGivenEntity>
    ): MonthlyReport {
        val groupMap = groups.associateBy { it.id }
        val monthPayments = payments.filter { p ->
            !p.isDeleted && p.monthKey == monthKey && (groupId == null || p.groupId == groupId)
        }
        val monthDist = distributions.filter { d ->
            !d.isDeleted && d.monthKey == monthKey && (groupId == null || d.groupId == groupId)
        }
        val scopedMembers = members.filter { it.isActive && (groupId == null || it.groupId == groupId) }
        val paidInMonthByMember = monthPayments.groupBy { it.memberId }
        val totalPaidByMember = payments.filter { !it.isDeleted }.groupBy { it.memberId }

        val breakdown = scopedMembers.map { m ->
            val g = groupMap[m.groupId]
            val monthPaid = paidInMonthByMember[m.id]?.sumOf { it.amount } ?: 0.0
            val allPaid = totalPaidByMember[m.id]?.sumOf { it.amount } ?: 0.0
            MonthlyMemberBreakdown(
                memberId = m.id,
                memberName = m.name,
                groupId = m.groupId,
                groupName = g?.name ?: "-",
                paidInMonth = monthPaid,
                pendingBalance = max(0.0, (g?.totalAmount ?: 0.0) - allPaid)
            )
        }

        return MonthlyReport(
            monthKey = monthKey,
            collection = monthPayments.sumOf { it.amount },
            pendingAmount = breakdown.sumOf { it.pendingBalance },
            amountGivenTotal = monthDist.sumOf { it.givenAmount },
            memberPayments = breakdown,
            distributions = monthDist
        )
    }

    fun buildYearlyReport(
        year: String,
        groupId: String?,
        groups: List<ChitGroupEntity>,
        members: List<MemberEntity>,
        payments: List<PaymentEntity>,
        distributions: List<AmountGivenEntity>
    ): YearlyReport {
        val yearPayments = payments.filter { p ->
            !p.isDeleted && p.paymentDate.startsWith(year) && (groupId == null || p.groupId == groupId)
        }
        val yearDist = distributions.filter { d ->
            !d.isDeleted && d.givenDate.startsWith(year) && (groupId == null || d.groupId == groupId)
        }
        val rows = DateUtils.allMonthsOfYear(year).map { (monthKey, label) ->
            val mPays = yearPayments.filter { it.paymentDate.startsWith(monthKey) }
            val mDist = yearDist.filter { it.givenDate.startsWith(monthKey) }
            YearlyMonthRow(
                monthKey = monthKey,
                label = label,
                collection = mPays.sumOf { it.amount },
                amountGiven = mDist.sumOf { it.givenAmount },
                paymentCount = mPays.size
            )
        }
        val scopedMembers = members.filter { it.isActive && (groupId == null || it.groupId == groupId) }
        val pending = buildMemberSummaries(scopedMembers, groups, payments).sumOf { it.remainingBalance }

        return YearlyReport(
            year = year,
            collection = yearPayments.sumOf { it.amount },
            pendingBalance = pending,
            amountGivenTotal = yearDist.sumOf { it.givenAmount },
            monthSummaries = rows
        )
    }
}
