package com.example.core.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val languageCode: String = "en",
    val currencyCode: String = "PKR",
    val accountCount: Long = 0L,
    val transactionCount: Long = 0L,
    val lastSyncedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("displayName", displayName.trim().ifBlank { "Daily Hisab User" }.take(80))
        put("email", email?.trim()?.takeIf { it.length in 3..120 })
        put("languageCode", if (languageCode == "ur") "ur" else "en")
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("accountCount", accountCount.coerceIn(0L, 10_000L))
        put("transactionCount", transactionCount.coerceIn(0L, 1_000_000L))
        put("lastSyncedAt", lastSyncedAt.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("displayName", displayName.trim().ifBlank { "Daily Hisab User" }.take(80))
        put("email", email?.trim()?.takeIf { it.length in 3..120 })
        put("languageCode", if (languageCode == "ur") "ur" else "en")
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("accountCount", accountCount.coerceIn(0L, 10_000L))
        put("transactionCount", transactionCount.coerceIn(0L, 1_000_000L))
        put("lastSyncedAt", lastSyncedAt.coerceAtLeast(0L))
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = "EXPENSE",
    val iconKey: String = "category",
    val systemCategory: Boolean = false,
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "name" to name.trim().ifBlank { "Category" }.take(80),
        "type" to type.takeIf { it in VALID_TYPES }.orEmpty().ifBlank { "EXPENSE" },
        "iconKey" to iconKey.trim().ifBlank { "category" }.take(40),
        "systemCategory" to systemCategory,
        "localCreatedAt" to localCreatedAt.coerceAtLeast(0L),
        "localUpdatedAt" to localUpdatedAt.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifBlank { "Category" }.take(80),
        "type" to type.takeIf { it in VALID_TYPES }.orEmpty().ifBlank { "EXPENSE" },
        "iconKey" to iconKey.trim().ifBlank { "category" }.take(40),
        "systemCategory" to systemCategory,
        "localCreatedAt" to localCreatedAt.coerceAtLeast(0L),
        "localUpdatedAt" to localUpdatedAt.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        private val VALID_TYPES = setOf("INCOME", "EXPENSE", "ADJUSTMENT")
    }
}

@Keep
@IgnoreExtraProperties
data class CloudAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val accountType: String = "ASSET",
    val subtype: String = "CASH",
    val currencyCode: String = "PKR",
    val openingBalanceMinor: Long = 0L,
    val systemAccount: Boolean = false,
    val archived: Boolean = false,
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    val version: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "name" to name.trim().ifBlank { "Account" }.take(100),
        "accountType" to accountType.takeIf { it in VALID_ACCOUNT_TYPES }.orEmpty().ifBlank { "ASSET" },
        "subtype" to subtype.takeIf { it in VALID_SUBTYPES }.orEmpty().ifBlank { "CASH" },
        "currencyCode" to currencyCode.trim().ifBlank { "PKR" }.take(5),
        "openingBalanceMinor" to openingBalanceMinor,
        "systemAccount" to systemAccount,
        "archived" to archived,
        "localCreatedAt" to localCreatedAt.coerceAtLeast(0L),
        "localUpdatedAt" to localUpdatedAt.coerceAtLeast(0L),
        "version" to version.coerceAtLeast(1),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifBlank { "Account" }.take(100),
        "accountType" to accountType.takeIf { it in VALID_ACCOUNT_TYPES }.orEmpty().ifBlank { "ASSET" },
        "subtype" to subtype.takeIf { it in VALID_SUBTYPES }.orEmpty().ifBlank { "CASH" },
        "currencyCode" to currencyCode.trim().ifBlank { "PKR" }.take(5),
        "openingBalanceMinor" to openingBalanceMinor,
        "systemAccount" to systemAccount,
        "archived" to archived,
        "localCreatedAt" to localCreatedAt.coerceAtLeast(0L),
        "localUpdatedAt" to localUpdatedAt.coerceAtLeast(0L),
        "version" to version.coerceAtLeast(1),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        private val VALID_ACCOUNT_TYPES = setOf("ASSET", "LIABILITY", "INCOME", "EXPENSE", "EQUITY")
        private val VALID_SUBTYPES = setOf("CASH", "BANK", "MOBILE_WALLET", "SAVINGS", "SYSTEM")
    }
}

@Keep
@IgnoreExtraProperties
data class CloudLedgerEntry(
    val id: String = "",
    val accountId: String = "",
    val debitMinor: Long = 0L,
    val creditMinor: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "accountId" to accountId,
        "debitMinor" to debitMinor,
        "creditMinor" to creditMinor
    )
}

@Keep
@IgnoreExtraProperties
data class CloudTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "EXPENSE",
    val categoryId: String? = null,
    val description: String? = null,
    val transactionDate: Long = 0L,
    val currencyCode: String = "PKR",
    val status: String = "POSTED",
    val reversedTransactionId: String? = null,
    val entries: List<CloudLedgerEntry> = emptyList(),
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    val version: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("type", type.trim().ifBlank { "EXPENSE" }.take(40))
        put("categoryId", categoryId?.trim()?.takeIf { it.isNotEmpty() }?.take(128))
        put("description", description?.take(500))
        put("transactionDate", transactionDate.coerceAtLeast(0L))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("status", if (status == "REVERSED") "REVERSED" else "POSTED")
        put("reversedTransactionId", reversedTransactionId?.trim()?.takeIf { it.isNotEmpty() }?.take(128))
        put("entries", this@CloudTransaction.entries.take(20).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("version", version.coerceAtLeast(1))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("type", type.trim().ifBlank { "EXPENSE" }.take(40))
        put("categoryId", categoryId?.trim()?.takeIf { it.isNotEmpty() }?.take(128))
        put("description", description?.take(500))
        put("transactionDate", transactionDate.coerceAtLeast(0L))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("status", if (status == "REVERSED") "REVERSED" else "POSTED")
        put("reversedTransactionId", reversedTransactionId?.trim()?.takeIf { it.isNotEmpty() }?.take(128))
        put("entries", this@CloudTransaction.entries.take(20).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("version", version.coerceAtLeast(1))
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudLoanPayment(
    val id: String = "",
    val principalAmountMinor: Long = 0L,
    val interestAmountMinor: Long = 0L,
    val feeAmountMinor: Long = 0L,
    val accountId: String = "",
    val transactionId: String = "",
    val paymentDate: Long = 0L,
    val notes: String? = null,
    val createdAt: Long = 0L
) {
    fun toMap(): Map<String, Any> = buildMap<String, Any?> {
        put("id", id)
        put("principalAmountMinor", principalAmountMinor)
        put("interestAmountMinor", interestAmountMinor)
        put("feeAmountMinor", feeAmountMinor)
        put("accountId", accountId)
        put("transactionId", transactionId)
        put("paymentDate", paymentDate)
        put("notes", notes?.take(500))
        put("createdAt", createdAt)
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudLoan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val direction: String = "BORROWED",
    val currencyCode: String = "PKR",
    val principalMinor: Long = 1L,
    val dueDate: Long? = null,
    val notes: String? = null,
    val status: String = "ACTIVE",
    val accountId: String = "",
    val initialTransactionId: String = "",
    val payments: List<CloudLoanPayment> = emptyList(),
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("personName", personName.trim().ifBlank { "Contact" }.take(120))
        put("direction", if (direction == "LENT") "LENT" else "BORROWED")
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("principalMinor", principalMinor.coerceAtLeast(1L))
        put("dueDate", dueDate?.coerceAtLeast(0L))
        put("notes", notes?.take(500))
        put("status", if (status == "SETTLED") "SETTLED" else "ACTIVE")
        put("accountId", accountId.trim().ifBlank { "default" }.take(128))
        put("initialTransactionId", initialTransactionId.trim().ifBlank { "default" }.take(128))
        put("payments", this@CloudLoan.payments.take(200).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("personName", personName.trim().ifBlank { "Contact" }.take(120))
        put("direction", if (direction == "LENT") "LENT" else "BORROWED")
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("principalMinor", principalMinor.coerceAtLeast(1L))
        put("dueDate", dueDate?.coerceAtLeast(0L))
        put("notes", notes?.take(500))
        put("status", if (status == "SETTLED") "SETTLED" else "ACTIVE")
        put("accountId", accountId.trim().ifBlank { "default" }.take(128))
        put("initialTransactionId", initialTransactionId.trim().ifBlank { "default" }.take(128))
        put("payments", this@CloudLoan.payments.take(200).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudCustodyOperation(
    val id: String = "",
    val type: String = "RECEIVED",
    val amountMinor: Long = 0L,
    val accountId: String = "",
    val transactionId: String = "",
    val date: Long = 0L,
    val notes: String? = null,
    val createdAt: Long = 0L
) {
    fun toMap(): Map<String, Any> = buildMap<String, Any?> {
        put("id", id)
        put("type", type)
        put("amountMinor", amountMinor)
        put("accountId", accountId)
        put("transactionId", transactionId)
        put("date", date)
        put("notes", notes?.take(500))
        put("createdAt", createdAt)
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudCustodyPerson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val contactReference: String? = null,
    val currencyCode: String = "PKR",
    val notes: String? = null,
    val operations: List<CloudCustodyOperation> = emptyList(),
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("name", name.trim().ifBlank { "Contact" }.take(120))
        put("contactReference", contactReference?.take(120))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("notes", notes?.take(500))
        put("operations", this@CloudCustodyPerson.operations.take(200).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("name", name.trim().ifBlank { "Contact" }.take(120))
        put("contactReference", contactReference?.take(120))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("notes", notes?.take(500))
        put("operations", this@CloudCustodyPerson.operations.take(200).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudGoalAllocation(
    val id: String = "",
    val accountId: String = "",
    val amountMinor: Long = 0L,
    val allocationType: String = "ALLOCATE",
    val note: String? = null,
    val createdAt: Long = 0L
) {
    fun toMap(): Map<String, Any> = buildMap<String, Any?> {
        put("id", id)
        put("accountId", accountId)
        put("amountMinor", amountMinor)
        put("allocationType", allocationType)
        put("note", note?.take(500))
        put("createdAt", createdAt)
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudSavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val targetMinor: Long = 1L,
    val currencyCode: String = "PKR",
    val targetDate: Long? = null,
    val priority: String = "MEDIUM",
    val status: String = "ACTIVE",
    val allocations: List<CloudGoalAllocation> = emptyList(),
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("name", name.trim().ifBlank { "Goal" }.take(120))
        put("targetMinor", targetMinor.coerceAtLeast(1L))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("targetDate", targetDate?.coerceAtLeast(0L))
        put("priority", priority.trim().ifBlank { "MEDIUM" }.take(20))
        put("status", status.trim().ifBlank { "ACTIVE" }.take(20))
        put("allocations", this@CloudSavingsGoal.allocations.take(200).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("name", name.trim().ifBlank { "Goal" }.take(120))
        put("targetMinor", targetMinor.coerceAtLeast(1L))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("targetDate", targetDate?.coerceAtLeast(0L))
        put("priority", priority.trim().ifBlank { "MEDIUM" }.take(20))
        put("status", status.trim().ifBlank { "ACTIVE" }.take(20))
        put("allocations", this@CloudSavingsGoal.allocations.take(200).map { it.toMap() })
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CloudBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val amountMinor: Long = 1L,
    val currencyCode: String = "PKR",
    val period: String = "MONTHLY",
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "categoryId" to categoryId.trim().ifBlank { "cat_other_expense" }.take(128),
        "amountMinor" to amountMinor.coerceAtLeast(1L),
        "currencyCode" to currencyCode.trim().ifBlank { "PKR" }.take(5),
        "period" to if (period == "WEEKLY") "WEEKLY" else "MONTHLY",
        "localCreatedAt" to localCreatedAt.coerceAtLeast(0L),
        "localUpdatedAt" to localUpdatedAt.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "categoryId" to categoryId.trim().ifBlank { "cat_other_expense" }.take(128),
        "amountMinor" to amountMinor.coerceAtLeast(1L),
        "currencyCode" to currencyCode.trim().ifBlank { "PKR" }.take(5),
        "period" to if (period == "WEEKLY") "WEEKLY" else "MONTHLY",
        "localCreatedAt" to localCreatedAt.coerceAtLeast(0L),
        "localUpdatedAt" to localUpdatedAt.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudRecurringRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "EXPENSE",
    val title: String = "",
    val amountMinor: Long = 1L,
    val accountId: String = "",
    val categoryId: String? = null,
    val frequency: String = "MONTHLY",
    val nextDate: Long = 0L,
    val active: Boolean = true,
    val localCreatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("type", if (type == "INCOME") "INCOME" else "EXPENSE")
        put("title", title.trim().ifBlank { "Recurring" }.take(120))
        put("amountMinor", amountMinor.coerceAtLeast(1L))
        put("accountId", accountId.trim().ifBlank { "default" }.take(128))
        put("categoryId", categoryId?.trim()?.takeIf { it.isNotEmpty() }?.take(128))
        put("frequency", frequency.takeIf { it in VALID_FREQUENCIES }.orEmpty().ifBlank { "MONTHLY" })
        put("nextDate", nextDate.coerceAtLeast(0L))
        put("active", active)
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("type", if (type == "INCOME") "INCOME" else "EXPENSE")
        put("title", title.trim().ifBlank { "Recurring" }.take(120))
        put("amountMinor", amountMinor.coerceAtLeast(1L))
        put("accountId", accountId.trim().ifBlank { "default" }.take(128))
        put("categoryId", categoryId?.trim()?.takeIf { it.isNotEmpty() }?.take(128))
        put("frequency", frequency.takeIf { it in VALID_FREQUENCIES }.orEmpty().ifBlank { "MONTHLY" })
        put("nextDate", nextDate.coerceAtLeast(0L))
        put("active", active)
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    companion object {
        private val VALID_FREQUENCIES = setOf("DAILY", "WEEKLY", "MONTHLY")
    }
}

@Keep
@IgnoreExtraProperties
data class CloudReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String? = null,
    val amountMinor: Long? = null,
    val currencyCode: String = "PKR",
    val dueDate: Long = 0L,
    val status: String = "PENDING",
    val localCreatedAt: Long = 0L,
    val localUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("title", title.trim().ifBlank { "Reminder" }.take(150))
        put("notes", notes?.take(500))
        put("amountMinor", amountMinor?.coerceAtLeast(0L))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("dueDate", dueDate.coerceAtLeast(0L))
        put("status", if (status == "DONE") "DONE" else "PENDING")
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("title", title.trim().ifBlank { "Reminder" }.take(150))
        put("notes", notes?.take(500))
        put("amountMinor", amountMinor?.coerceAtLeast(0L))
        put("currencyCode", currencyCode.trim().ifBlank { "PKR" }.take(5))
        put("dueDate", dueDate.coerceAtLeast(0L))
        put("status", if (status == "DONE") "DONE" else "PENDING")
        put("localCreatedAt", localCreatedAt.coerceAtLeast(0L))
        put("localUpdatedAt", localUpdatedAt.coerceAtLeast(0L))
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

data class CloudSyncSummary(
    val pushedCount: Int,
    val pulledCount: Int,
    val syncedAt: Long,
    val restoredProfile: UserCloudProfile? = null
)
