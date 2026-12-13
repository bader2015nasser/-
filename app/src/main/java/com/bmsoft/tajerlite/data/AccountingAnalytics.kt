package com.bmsoft.tajerlite.data

import kotlin.math.abs

enum class CustomerTier(val key: String, val labelAr: String, val labelEn: String) {
    GOLDEN("golden", "ذهبي ملتزم", "Golden Committed"),
    REGULAR("regular", "عادي ملتزم", "Regular Committed"),
    DELAYED("delayed", "مماطل متأخر", "Delayed / Procrastinator"),
    INACTIVE("inactive", "متوقف عن الشراء", "Inactive"),
    BLOCKED("blocked", "محظور آجل", "Credit Blocked");

    companion object {
        fun fromKey(key: String?): CustomerTier? = entries.find { it.key == key }
    }
}

data class ClassificationConfig(
    val goldenMinPurchases: Double = 5000.0,
    val overdueGraceDays: Int = 7,
    val defaultPaymentTermDays: Int = 30,
    val inactiveDaysThreshold: Int = 45,
    val commitmentWeight: Double = 0.6
)

data class CustomerAssessment(
    val customer: Customer,
    val tier: CustomerTier,
    val stars: Int,
    val totalPurchases: Double,
    val totalPayments: Double,
    val complianceScore: Double,
    val overdueDays: Int,
    val nextDueDateMillis: Long?,
    val daysUntilDue: Int?,
    val isDueSoon: Boolean, // 0..3 days before due date
    val isOverdue: Boolean,
    val isManualOverride: Boolean,
    val daysSinceLastPurchase: Int = 0,
    val isDormant30Days: Boolean = false
)

data class TrialBalanceRow(
    val accountName: String,
    val totalDebit: Double,
    val totalCredit: Double
) {
    val netDebit: Double get() = (totalDebit - totalCredit).coerceAtLeast(0.0)
    val netCredit: Double get() = (totalCredit - totalDebit).coerceAtLeast(0.0)
}

data class TrialBalanceSummary(
    val rows: List<TrialBalanceRow>,
    val totalDebits: Double,
    val totalCredits: Double,
    val totalNetDebits: Double,
    val totalNetCredits: Double
) {
    val isBalanced: Boolean get() = abs(totalDebits - totalCredits) < 0.01 && abs(totalNetDebits - totalNetCredits) < 0.01
}

object AccountingAnalytics {
    private const val DAY_MILLIS = 86_400_000L

    fun assessCustomer(
        customer: Customer,
        allTransactions: List<Transaction>,
        config: ClassificationConfig,
        nowMillis: Long = System.currentTimeMillis()
    ): CustomerAssessment {
        val custTxs = allTransactions.filter { it.partyId == customer.id }
        val sales = custTxs.filter { it.type == "sale" }
        val creditSales = sales.filter { it.paymentMethod == "credit" }.sortedBy { it.date }
        val payments = custTxs.filter { it.type == "payment" || it.type == "sale_return" }

        val totalPurchases = sales.sumOf { it.amount }
        val totalPayments = payments.sumOf { it.amount }
        val termDays = customer.paymentTermDays.takeIf { it > 0 } ?: config.defaultPaymentTermDays

        // FIFO matching of credit sales against payments to determine oldest unpaid due date
        var remainingPaid = totalPayments + custTxs.filter { it.type == "sale" && it.paymentMethod != "credit" }.sumOf { 0.0 }
        // Note: if opening balance exists with no credit sales, estimate oldest due date
        var oldestUnpaidDue: Long? = null
        for (cs in creditSales) {
            if (remainingPaid >= cs.amount - 0.01) {
                remainingPaid -= cs.amount
            } else {
                val due = cs.dueDate ?: (cs.date + termDays * DAY_MILLIS)
                oldestUnpaidDue = due
                break
            }
        }
        if (oldestUnpaidDue == null && customer.balance > 0.01) {
            val anchor = creditSales.lastOrNull()?.date ?: customer.createdAt.takeIf { it > 0L } ?: nowMillis
            oldestUnpaidDue = anchor + termDays * DAY_MILLIS
        }

        val daysUntilDue = oldestUnpaidDue?.let { ((it - nowMillis) / DAY_MILLIS).toInt() }
        val overdueDays = if (customer.balance > 0.01 && daysUntilDue != null && daysUntilDue < 0) {
            -daysUntilDue
        } else {
            0
        }
        val isOverdue = overdueDays > config.overdueGraceDays
        val isDueSoon = customer.balance > 0.01 && daysUntilDue != null && daysUntilDue in 0..3

        val complianceRatio = when {
            totalPurchases <= 0.0 && customer.balance <= 0.01 -> 1.0
            customer.balance <= 0.01 -> 1.0
            totalPurchases > 0.0 -> (1.0 - (customer.balance / (totalPurchases + customer.balance))).coerceIn(0.0, 1.0)
            else -> 0.25
        }

        val lastPurchaseMillis = sales.maxOfOrNull { it.date }
        val daysSinceLastPurchase = when {
            lastPurchaseMillis != null -> ((nowMillis - lastPurchaseMillis) / DAY_MILLIS).toInt().coerceAtLeast(0)
            customer.createdAt > 0L -> ((nowMillis - customer.createdAt) / DAY_MILLIS).toInt().coerceAtLeast(0)
            else -> 0
        }
        val isDormant30Days = (lastPurchaseMillis != null && daysSinceLastPurchase >= 30) ||
            (lastPurchaseMillis == null && customer.createdAt > 0L && daysSinceLastPurchase >= 30)

        val creditExceeded = customer.creditLimit > 0.0 && customer.balance > customer.creditLimit
        val autoTier = when {
            creditExceeded && isOverdue -> CustomerTier.BLOCKED
            overdueDays > config.overdueGraceDays -> CustomerTier.DELAYED
            lastPurchaseMillis != null && daysSinceLastPurchase > config.inactiveDaysThreshold && customer.balance <= 0.01 ->
                CustomerTier.INACTIVE
            totalPurchases >= config.goldenMinPurchases &&
                complianceRatio >= config.commitmentWeight.coerceIn(0.3, 0.95) &&
                overdueDays == 0 ->
                CustomerTier.GOLDEN
            else -> CustomerTier.REGULAR
        }

        val manual = CustomerTier.fromKey(customer.manualTier)
        val effectiveTier = manual ?: autoTier

        val stars = when (effectiveTier) {
            CustomerTier.GOLDEN -> 5
            CustomerTier.REGULAR -> if (customer.balance <= 0.01) 5 else if (complianceRatio >= 0.8) 4 else 3
            CustomerTier.INACTIVE -> if (customer.balance > 0.01) 2 else 3
            CustomerTier.DELAYED -> 2
            CustomerTier.BLOCKED -> 1
        }

        return CustomerAssessment(
            customer = customer,
            tier = effectiveTier,
            stars = stars,
            totalPurchases = totalPurchases,
            totalPayments = totalPayments,
            complianceScore = complianceRatio,
            overdueDays = overdueDays,
            nextDueDateMillis = oldestUnpaidDue,
            daysUntilDue = daysUntilDue,
            isDueSoon = isDueSoon,
            isOverdue = isOverdue,
            isManualOverride = manual != null,
            daysSinceLastPurchase = daysSinceLastPurchase,
            isDormant30Days = isDormant30Days
        )
    }

    fun computeTrialBalance(journalEntries: List<JournalEntry>): TrialBalanceSummary {
        val debits = linkedMapOf<String, Double>()
        val credits = linkedMapOf<String, Double>()
        val accounts = linkedSetOf<String>()

        journalEntries.forEach { je ->
            val amt = je.amount.coerceAtLeast(0.0)
            if (amt > 0.0) {
                accounts.add(je.debitAccount)
                accounts.add(je.creditAccount)
                debits[je.debitAccount] = (debits[je.debitAccount] ?: 0.0) + amt
                credits[je.creditAccount] = (credits[je.creditAccount] ?: 0.0) + amt
            }
        }

        val rows = accounts.map { acct ->
            TrialBalanceRow(
                accountName = acct,
                totalDebit = debits[acct] ?: 0.0,
                totalCredit = credits[acct] ?: 0.0
            )
        }.sortedBy { it.accountName }

        return TrialBalanceSummary(
            rows = rows,
            totalDebits = rows.sumOf { it.totalDebit },
            totalCredits = rows.sumOf { it.totalCredit },
            totalNetDebits = rows.sumOf { it.netDebit },
            totalNetCredits = rows.sumOf { it.netCredit }
        )
    }
}
