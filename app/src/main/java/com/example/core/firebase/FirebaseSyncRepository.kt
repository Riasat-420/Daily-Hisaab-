package com.example.core.firebase

import android.content.Context
import com.example.R
import com.example.core.database.AccountEntity
import com.example.core.database.BudgetEntity
import com.example.core.database.CategoryEntity
import com.example.core.database.CustodyPersonEntity
import com.example.core.database.CustodyTransactionEntity
import com.example.core.database.DailyHisabDatabase
import com.example.core.database.GoalAllocationEntity
import com.example.core.database.LedgerEntryEntity
import com.example.core.database.LoanEntity
import com.example.core.database.LoanPaymentEntity
import com.example.core.database.RecurringRuleEntity
import com.example.core.database.ReminderEntity
import com.example.core.database.SavingsGoalEntity
import com.example.core.database.TransactionEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private data class SyncDelta(val pushed: Int = 0, val pulled: Int = 0)

class FirebaseSyncRepository(
    private val firestore: FirebaseFirestore,
    private val db: DailyHisabDatabase
) {
    constructor(context: Context, db: DailyHisabDatabase) : this(
        firestore = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        db = db
    )

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid ?: throw IllegalStateException("User is not signed in.")

    private fun userDocRef(userId: String) =
        firestore.collection("users").document(userId)

    private fun categoriesCollection(userId: String) =
        userDocRef(userId).collection("categories")

    private fun accountsCollection(userId: String) =
        userDocRef(userId).collection("accounts")

    private fun transactionsCollection(userId: String) =
        userDocRef(userId).collection("transactions")

    private fun loansCollection(userId: String) =
        userDocRef(userId).collection("loans")

    private fun custodyCollection(userId: String) =
        userDocRef(userId).collection("custody_people")

    private fun savingsGoalsCollection(userId: String) =
        userDocRef(userId).collection("savings_goals")

    private fun budgetsCollection(userId: String) =
        userDocRef(userId).collection("budgets")

    private fun recurringRulesCollection(userId: String) =
        userDocRef(userId).collection("recurring_rules")

    private fun remindersCollection(userId: String) =
        userDocRef(userId).collection("reminders")

    fun observeCloudProfile(userId: String): Flow<UserCloudProfile?> {
        val path = "users/$userId"
        return userDocRef(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserCloudProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.GET, path)
                throw error
            }
    }

    fun observeCloudAccounts(userId: String): Flow<List<CloudAccount>> {
        val path = "users/$userId/accounts"
        return accountsCollection(userId)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeCloudTransactions(userId: String): Flow<List<CloudTransaction>> {
        val path = "users/$userId/transactions"
        return transactionsCollection(userId)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeCloudLoans(userId: String): Flow<List<CloudLoan>> {
        val path = "users/$userId/loans"
        return loansCollection(userId)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudLoan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeCloudReminders(userId: String): Flow<List<CloudReminder>> {
        val path = "users/$userId/reminders"
        return remindersCollection(userId)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    /**
     * Bidirectional conflict-safe sync between Room and Cloud Firestore across ALL modules.
     * - Propagates queued DELETE events first so deleted records are never resurrected on pull.
     * - Uses insert vs update on Room parent entities so SQLite RESTRICT/CASCADE foreign keys are never violated.
     * - Newer local records are never silently overwritten by older cloud snapshots.
     * - Restores complete state on reinstall or new-phone sign-in, including UserCloudProfile metadata.
     */
    suspend fun syncBidirectional(
        displayName: String,
        email: String?,
        languageCode: String,
        currencyCode: String
    ): Result<CloudSyncSummary> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        return try {
            val localUserAccountsBeforePull = db.accountDao().getAllAccounts().count { !it.isSystemAccount }

            var pushed = propagatePendingDeletes(uid)
            var pulled = 0

            val profilePath = "users/$uid"
            val existingProfileSnap = guardedOp(OperationType.GET, profilePath) {
                userDocRef(uid).get().await()
            }
            val existingRemoteProfile = if (existingProfileSnap.exists()) {
                existingProfileSnap.toObject(UserCloudProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }

            val deltas = listOf(
                syncCategories(uid),
                syncAccounts(uid),
                syncTransactions(uid),
                syncLoans(uid),
                syncCustody(uid),
                syncSavingsGoals(uid),
                syncBudgets(uid),
                syncRecurringRules(uid),
                syncReminders(uid)
            )
            deltas.forEach {
                pushed += it.pushed
                pulled += it.pulled
            }

            val now = System.currentTimeMillis()
            upsertUserProfile(
                uid = uid,
                existingProfileSnap = existingProfileSnap,
                existingRemoteProfile = existingRemoteProfile,
                localUserAccountsBeforePull = localUserAccountsBeforePull,
                displayName = displayName,
                email = email,
                languageCode = languageCode,
                currencyCode = currencyCode,
                now = now
            )

            db.governanceDao().markAllSynced()

            Result.success(
                CloudSyncSummary(
                    pushedCount = pushed,
                    pulledCount = pulled,
                    syncedAt = now,
                    restoredProfile = existingRemoteProfile
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun propagatePendingDeletes(uid: String): Int {
        var pushed = 0
        val pendingDeletes = db.governanceDao().getPendingDeleteSyncEvents()
        for (del in pendingDeletes) {
            val colRef = when (del.entityType) {
                "ACCOUNT" -> accountsCollection(uid)
                "TRANSACTION" -> transactionsCollection(uid)
                "LOAN" -> loansCollection(uid)
                "CUSTODY_PERSON" -> custodyCollection(uid)
                "SAVINGS_GOAL" -> savingsGoalsCollection(uid)
                "BUDGET" -> budgetsCollection(uid)
                "RECURRING_RULE" -> recurringRulesCollection(uid)
                "REMINDER" -> remindersCollection(uid)
                "CATEGORY" -> categoriesCollection(uid)
                else -> null
            }
            if (colRef != null && del.entityId.isNotBlank()) {
                val docPath = "users/$uid/${colRef.id}/${del.entityId}"
                guardedOp(OperationType.DELETE, docPath) {
                    colRef.document(del.entityId).delete().await()
                }
                pushed++
            }
            db.governanceDao().markSyncEventSynced(del.id)
        }
        return pushed
    }

    private suspend fun syncCategories(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val categoriesPath = "users/$uid/categories"
        val remoteCategories = guardedOp(OperationType.LIST, categoriesPath) {
            categoriesCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localCategories = db.coreConfigDao().getAllCategories().associateBy { it.id }

        for ((id, remote) in remoteCategories) {
            val local = localCategories[id]
            val entity = CategoryEntity(
                id = id,
                name = remote.name,
                type = remote.type,
                parentId = null,
                iconKey = remote.iconKey,
                isSystem = remote.systemCategory,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt
            )
            if (local == null) {
                db.coreConfigDao().insertCategory(entity)
                pulled++
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.coreConfigDao().updateCategory(entity)
                pulled++
            }
        }
        for ((id, local) in localCategories) {
            val remote = remoteCategories[id]
            val model = CloudCategory(
                id = id,
                userId = uid,
                name = local.name,
                type = local.type,
                iconKey = local.iconKey,
                systemCategory = local.isSystem,
                localCreatedAt = local.createdAt,
                localUpdatedAt = local.updatedAt
            )
            val docPath = "$categoriesPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    categoriesCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (local.updatedAt > remote.localUpdatedAt) {
                guardedOp(OperationType.UPDATE, docPath) {
                    categoriesCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun syncAccounts(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val accountsPath = "users/$uid/accounts"
        val remoteAccounts = guardedOp(OperationType.LIST, accountsPath) {
            accountsCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localAccounts = db.accountDao().getAllAccounts().associateBy { it.id }

        for ((id, remote) in remoteAccounts) {
            val local = localAccounts[id]
            val entity = AccountEntity(
                id = id,
                name = remote.name,
                accountType = remote.accountType,
                subtype = remote.subtype,
                currencyCode = remote.currencyCode,
                openingBalanceMinor = remote.openingBalanceMinor,
                isSystemAccount = remote.systemAccount,
                isArchived = remote.archived,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt,
                version = remote.version,
                syncStatus = "SYNCED"
            )
            if (local == null) {
                db.accountDao().insertAccount(entity)
                pulled++
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.accountDao().updateAccount(entity)
                pulled++
            }
        }
        for ((id, local) in localAccounts) {
            val remote = remoteAccounts[id]
            val model = CloudAccount(
                id = id,
                userId = uid,
                name = local.name,
                accountType = local.accountType,
                subtype = local.subtype,
                currencyCode = local.currencyCode,
                openingBalanceMinor = local.openingBalanceMinor,
                systemAccount = local.isSystemAccount,
                archived = local.isArchived,
                localCreatedAt = local.createdAt,
                localUpdatedAt = local.updatedAt,
                version = local.version
            )
            val docPath = "$accountsPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    accountsCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (local.updatedAt > remote.localUpdatedAt) {
                guardedOp(OperationType.UPDATE, docPath) {
                    accountsCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun syncTransactions(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val txPath = "users/$uid/transactions"
        val remoteTxs = guardedOp(OperationType.LIST, txPath) {
            transactionsCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localTxs = db.ledgerDao().getAllTransactions().filter { it.deletedAt == null }.associateBy { it.id }
        val localEntriesByTx = db.ledgerDao().getAllLedgerEntries().groupBy { it.transactionId }

        for ((id, remote) in remoteTxs) {
            if (remote.entries.isEmpty()) continue
            val local = localTxs[id]
            val txEntity = TransactionEntity(
                id = id,
                type = remote.type,
                categoryId = remote.categoryId,
                description = remote.description,
                transactionDate = remote.transactionDate,
                currencyCode = remote.currencyCode,
                status = remote.status,
                reversedTransactionId = remote.reversedTransactionId,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt,
                deletedAt = null,
                version = remote.version,
                syncStatus = "SYNCED"
            )
            var changed = false
            if (local == null) {
                db.ledgerDao().insertTransaction(txEntity)
                db.ledgerDao().insertLedgerEntries(
                    remote.entries.filter { it.id.isNotBlank() }.map { entry ->
                        LedgerEntryEntity(
                            id = entry.id,
                            transactionId = id,
                            accountId = entry.accountId,
                            debitMinor = entry.debitMinor,
                            creditMinor = entry.creditMinor
                        )
                    }
                )
                changed = true
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.ledgerDao().updateTransaction(txEntity)
                db.ledgerDao().deleteLedgerEntriesForTransaction(id)
                db.ledgerDao().insertLedgerEntries(
                    remote.entries.filter { it.id.isNotBlank() }.map { entry ->
                        LedgerEntryEntity(
                            id = entry.id,
                            transactionId = id,
                            accountId = entry.accountId,
                            debitMinor = entry.debitMinor,
                            creditMinor = entry.creditMinor
                        )
                    }
                )
                changed = true
            } else {
                val existingEntryIds = localEntriesByTx[id].orEmpty().map { it.id }.toSet()
                val missingEntries = remote.entries.filter { it.id.isNotBlank() && it.id !in existingEntryIds }
                if (missingEntries.isNotEmpty()) {
                    db.ledgerDao().insertLedgerEntries(
                        missingEntries.map { entry ->
                            LedgerEntryEntity(
                                id = entry.id,
                                transactionId = id,
                                accountId = entry.accountId,
                                debitMinor = entry.debitMinor,
                                creditMinor = entry.creditMinor
                            )
                        }
                    )
                    changed = true
                }
            }
            if (changed) pulled++
        }
        for ((id, local) in localTxs) {
            val entries = localEntriesByTx[id].orEmpty()
            if (entries.isEmpty()) continue
            val remote = remoteTxs[id]
            val model = CloudTransaction(
                id = id,
                userId = uid,
                type = local.type,
                categoryId = local.categoryId,
                description = local.description,
                transactionDate = local.transactionDate,
                currencyCode = local.currencyCode,
                status = local.status,
                reversedTransactionId = local.reversedTransactionId,
                entries = entries.map {
                    CloudLedgerEntry(
                        id = it.id,
                        accountId = it.accountId,
                        debitMinor = it.debitMinor,
                        creditMinor = it.creditMinor
                    )
                },
                localCreatedAt = local.createdAt,
                localUpdatedAt = local.updatedAt,
                version = local.version
            )
            val docPath = "$txPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    transactionsCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (local.updatedAt > remote.localUpdatedAt) {
                guardedOp(OperationType.UPDATE, docPath) {
                    transactionsCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun syncLoans(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val loansPath = "users/$uid/loans"
        val remoteLoans = guardedOp(OperationType.LIST, loansPath) {
            loansCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudLoan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localLoans = db.loanDao().getAllLoans().associateBy { it.id }
        val localPaymentsByLoan = db.loanDao().getAllLoanPayments().groupBy { it.loanId }

        for ((id, remote) in remoteLoans) {
            val local = localLoans[id]
            val loanEntity = LoanEntity(
                id = id,
                personName = remote.personName,
                direction = remote.direction,
                currencyCode = remote.currencyCode,
                principalMinor = remote.principalMinor,
                dueDate = remote.dueDate,
                notes = remote.notes,
                status = remote.status,
                accountId = remote.accountId,
                initialTransactionId = remote.initialTransactionId,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt,
                syncStatus = "SYNCED"
            )
            var changed = false
            if (local == null) {
                db.loanDao().insertLoan(loanEntity)
                insertRemoteLoanPayments(id, remote.payments)
                changed = true
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.loanDao().updateLoan(loanEntity)
                db.loanDao().deletePaymentsForLoan(id)
                insertRemoteLoanPayments(id, remote.payments)
                changed = true
            } else {
                val existingPaymentIds = localPaymentsByLoan[id].orEmpty().map { it.id }.toSet()
                val missing = remote.payments.filter { it.id.isNotBlank() && it.id !in existingPaymentIds }
                if (missing.isNotEmpty()) {
                    insertRemoteLoanPayments(id, missing)
                    changed = true
                }
            }
            if (changed) pulled++
        }
        val refreshedPaymentsByLoan = db.loanDao().getAllLoanPayments().groupBy { it.loanId }
        for ((id, local) in localLoans) {
            val remote = remoteLoans[id]
            val payments = refreshedPaymentsByLoan[id].orEmpty()
            val effectiveUpdatedAt = maxOf(local.updatedAt, payments.maxOfOrNull { it.createdAt } ?: 0L)
            val model = CloudLoan(
                id = id,
                userId = uid,
                personName = local.personName,
                direction = local.direction,
                currencyCode = local.currencyCode,
                principalMinor = local.principalMinor,
                dueDate = local.dueDate,
                notes = local.notes,
                status = local.status,
                accountId = local.accountId,
                initialTransactionId = local.initialTransactionId,
                payments = payments.map {
                    CloudLoanPayment(
                        id = it.id,
                        principalAmountMinor = it.principalAmountMinor,
                        interestAmountMinor = it.interestAmountMinor,
                        feeAmountMinor = it.feeAmountMinor,
                        accountId = it.accountId,
                        transactionId = it.transactionId,
                        paymentDate = it.paymentDate,
                        notes = it.notes,
                        createdAt = it.createdAt
                    )
                },
                localCreatedAt = local.createdAt,
                localUpdatedAt = effectiveUpdatedAt
            )
            val docPath = "$loansPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    loansCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (effectiveUpdatedAt > remote.localUpdatedAt || payments.size != remote.payments.size) {
                guardedOp(OperationType.UPDATE, docPath) {
                    loansCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun insertRemoteLoanPayments(loanId: String, payments: List<CloudLoanPayment>) {
        for (p in payments) {
            if (p.id.isNotBlank()) {
                db.loanDao().insertLoanPayment(
                    LoanPaymentEntity(
                        id = p.id,
                        loanId = loanId,
                        principalAmountMinor = p.principalAmountMinor,
                        interestAmountMinor = p.interestAmountMinor,
                        feeAmountMinor = p.feeAmountMinor,
                        accountId = p.accountId,
                        transactionId = p.transactionId,
                        paymentDate = p.paymentDate,
                        notes = p.notes,
                        createdAt = p.createdAt
                    )
                )
            }
        }
    }

    private suspend fun syncCustody(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val custodyPath = "users/$uid/custody_people"
        val remoteCustody = guardedOp(OperationType.LIST, custodyPath) {
            custodyCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudCustodyPerson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localCustody = db.custodyDao().getAllCustodyPeople().associateBy { it.id }
        val localCustodyTxsByPerson = db.custodyDao().getAllCustodyTransactions().groupBy { it.personId }

        for ((id, remote) in remoteCustody) {
            val local = localCustody[id]
            val personEntity = CustodyPersonEntity(
                id = id,
                name = remote.name,
                contactReference = remote.contactReference,
                currencyCode = remote.currencyCode,
                notes = remote.notes,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt,
                syncStatus = "SYNCED"
            )
            var changed = false
            if (local == null) {
                db.custodyDao().insertCustodyPerson(personEntity)
                changed = true
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.custodyDao().updateCustodyPerson(personEntity)
                changed = true
            }
            val existingOpIds = localCustodyTxsByPerson[id].orEmpty().map { it.id }.toSet()
            for (op in remote.operations) {
                if (op.id.isNotBlank() && op.id !in existingOpIds) {
                    db.custodyDao().insertCustodyTransaction(
                        CustodyTransactionEntity(
                            id = op.id,
                            personId = id,
                            type = op.type,
                            amountMinor = op.amountMinor,
                            accountId = op.accountId,
                            transactionId = op.transactionId,
                            date = op.date,
                            notes = op.notes,
                            createdAt = op.createdAt
                        )
                    )
                    changed = true
                }
            }
            if (changed) pulled++
        }
        val refreshedCustodyTxs = db.custodyDao().getAllCustodyTransactions().groupBy { it.personId }
        for ((id, local) in localCustody) {
            val remote = remoteCustody[id]
            val ops = refreshedCustodyTxs[id].orEmpty()
            val effectiveUpdatedAt = maxOf(local.updatedAt, ops.maxOfOrNull { it.createdAt } ?: 0L)
            val model = CloudCustodyPerson(
                id = id,
                userId = uid,
                name = local.name,
                contactReference = local.contactReference,
                currencyCode = local.currencyCode,
                notes = local.notes,
                operations = ops.map {
                    CloudCustodyOperation(
                        id = it.id,
                        type = it.type,
                        amountMinor = it.amountMinor,
                        accountId = it.accountId,
                        transactionId = it.transactionId,
                        date = it.date,
                        notes = it.notes,
                        createdAt = it.createdAt
                    )
                },
                localCreatedAt = local.createdAt,
                localUpdatedAt = effectiveUpdatedAt
            )
            val docPath = "$custodyPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    custodyCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (effectiveUpdatedAt > remote.localUpdatedAt || ops.size > remote.operations.size) {
                guardedOp(OperationType.UPDATE, docPath) {
                    custodyCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun syncSavingsGoals(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val goalsPath = "users/$uid/savings_goals"
        val remoteGoals = guardedOp(OperationType.LIST, goalsPath) {
            savingsGoalsCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudSavingsGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localGoals = db.savingsBudgetDao().getAllSavingsGoals().associateBy { it.id }
        val localAllocByGoal = db.savingsBudgetDao().getAllGoalAllocations().groupBy { it.goalId }

        for ((id, remote) in remoteGoals) {
            val local = localGoals[id]
            val goalEntity = SavingsGoalEntity(
                id = id,
                name = remote.name,
                targetMinor = remote.targetMinor,
                currencyCode = remote.currencyCode,
                targetDate = remote.targetDate,
                priority = remote.priority,
                status = remote.status,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt,
                syncStatus = "SYNCED"
            )
            var changed = false
            if (local == null) {
                db.savingsBudgetDao().insertSavingsGoal(goalEntity)
                insertRemoteGoalAllocations(id, remote.allocations)
                changed = true
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.savingsBudgetDao().updateSavingsGoal(goalEntity)
                db.savingsBudgetDao().deleteGoalAllocationsForGoal(id)
                insertRemoteGoalAllocations(id, remote.allocations)
                changed = true
            } else {
                val existingAllocIds = localAllocByGoal[id].orEmpty().map { it.id }.toSet()
                val missing = remote.allocations.filter { it.id.isNotBlank() && it.id !in existingAllocIds }
                if (missing.isNotEmpty()) {
                    insertRemoteGoalAllocations(id, missing)
                    changed = true
                }
            }
            if (changed) pulled++
        }
        val refreshedAllocs = db.savingsBudgetDao().getAllGoalAllocations().groupBy { it.goalId }
        for ((id, local) in localGoals) {
            val remote = remoteGoals[id]
            val allocs = refreshedAllocs[id].orEmpty()
            val effectiveUpdatedAt = maxOf(local.updatedAt, allocs.maxOfOrNull { it.createdAt } ?: 0L)
            val model = CloudSavingsGoal(
                id = id,
                userId = uid,
                name = local.name,
                targetMinor = local.targetMinor,
                currencyCode = local.currencyCode,
                targetDate = local.targetDate,
                priority = local.priority,
                status = local.status,
                allocations = allocs.map {
                    CloudGoalAllocation(
                        id = it.id,
                        accountId = it.accountId,
                        amountMinor = it.amountMinor,
                        allocationType = it.allocationType,
                        note = it.note,
                        createdAt = it.createdAt
                    )
                },
                localCreatedAt = local.createdAt,
                localUpdatedAt = effectiveUpdatedAt
            )
            val docPath = "$goalsPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    savingsGoalsCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (effectiveUpdatedAt > remote.localUpdatedAt || allocs.size != remote.allocations.size) {
                guardedOp(OperationType.UPDATE, docPath) {
                    savingsGoalsCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun insertRemoteGoalAllocations(goalId: String, allocations: List<CloudGoalAllocation>) {
        for (a in allocations) {
            if (a.id.isNotBlank()) {
                db.savingsBudgetDao().insertGoalAllocation(
                    GoalAllocationEntity(
                        id = a.id,
                        goalId = goalId,
                        accountId = a.accountId,
                        amountMinor = a.amountMinor,
                        allocationType = a.allocationType,
                        note = a.note,
                        createdAt = a.createdAt
                    )
                )
            }
        }
    }

    private suspend fun syncBudgets(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val budgetsPath = "users/$uid/budgets"
        val remoteBudgets = guardedOp(OperationType.LIST, budgetsPath) {
            budgetsCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudBudget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localBudgets = db.savingsBudgetDao().getAllBudgets().associateBy { it.id }

        for ((id, remote) in remoteBudgets) {
            val local = localBudgets[id]
            val entity = BudgetEntity(
                id = id,
                categoryId = remote.categoryId,
                amountMinor = remote.amountMinor,
                currencyCode = remote.currencyCode,
                period = remote.period,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt,
                syncStatus = "SYNCED"
            )
            if (local == null) {
                db.savingsBudgetDao().insertBudget(entity)
                pulled++
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.savingsBudgetDao().updateBudget(entity)
                pulled++
            }
        }
        for ((id, local) in localBudgets) {
            val remote = remoteBudgets[id]
            val model = CloudBudget(
                id = id,
                userId = uid,
                categoryId = local.categoryId,
                amountMinor = local.amountMinor,
                currencyCode = local.currencyCode,
                period = local.period,
                localCreatedAt = local.createdAt,
                localUpdatedAt = local.updatedAt
            )
            val docPath = "$budgetsPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    budgetsCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (local.updatedAt > remote.localUpdatedAt) {
                guardedOp(OperationType.UPDATE, docPath) {
                    budgetsCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun syncRecurringRules(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val rulesPath = "users/$uid/recurring_rules"
        val remoteRules = guardedOp(OperationType.LIST, rulesPath) {
            recurringRulesCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudRecurringRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localRules = db.governanceDao().getAllRecurringRules().associateBy { it.id }

        for ((id, remote) in remoteRules) {
            val local = localRules[id]
            val entity = RecurringRuleEntity(
                id = id,
                type = remote.type,
                title = remote.title,
                amountMinor = remote.amountMinor,
                accountId = remote.accountId,
                categoryId = remote.categoryId,
                frequency = remote.frequency,
                nextDate = remote.nextDate,
                isActive = remote.active,
                createdAt = remote.localCreatedAt
            )
            if (local == null) {
                db.governanceDao().insertRecurringRule(entity)
                pulled++
            } else if (remote.nextDate > local.nextDate) {
                db.governanceDao().updateRecurringRule(entity)
                pulled++
            }
        }
        for ((id, local) in localRules) {
            val remote = remoteRules[id]
            val model = CloudRecurringRule(
                id = id,
                userId = uid,
                type = local.type,
                title = local.title,
                amountMinor = local.amountMinor,
                accountId = local.accountId,
                categoryId = local.categoryId,
                frequency = local.frequency,
                nextDate = local.nextDate,
                active = local.isActive,
                localCreatedAt = local.createdAt
            )
            val docPath = "$rulesPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    recurringRulesCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (local.nextDate > remote.nextDate || local.isActive != remote.active) {
                guardedOp(OperationType.UPDATE, docPath) {
                    recurringRulesCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun syncReminders(uid: String): SyncDelta {
        var pushed = 0
        var pulled = 0
        val remindersPath = "users/$uid/reminders"
        val remoteReminders = guardedOp(OperationType.LIST, remindersPath) {
            remindersCollection(uid).get().await().documents.mapNotNull {
                it.toObject(CloudReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.associateBy { it.id }
        }
        val localReminders = db.governanceDao().getAllReminders().associateBy { it.id }

        for ((id, remote) in remoteReminders) {
            val local = localReminders[id]
            val entity = ReminderEntity(
                id = id,
                title = remote.title,
                notes = remote.notes,
                amountMinor = remote.amountMinor,
                currencyCode = remote.currencyCode,
                dueDate = remote.dueDate,
                status = remote.status,
                createdAt = remote.localCreatedAt,
                updatedAt = remote.localUpdatedAt
            )
            if (local == null) {
                db.governanceDao().insertReminder(entity)
                pulled++
            } else if (remote.localUpdatedAt > local.updatedAt) {
                db.governanceDao().updateReminder(entity)
                pulled++
            }
        }
        for ((id, local) in localReminders) {
            val remote = remoteReminders[id]
            val model = CloudReminder(
                id = id,
                userId = uid,
                title = local.title,
                notes = local.notes,
                amountMinor = local.amountMinor,
                currencyCode = local.currencyCode,
                dueDate = local.dueDate,
                status = local.status,
                localCreatedAt = local.createdAt,
                localUpdatedAt = local.updatedAt
            )
            val docPath = "$remindersPath/$id"
            if (remote == null) {
                guardedOp(OperationType.CREATE, docPath) {
                    remindersCollection(uid).document(id).set(model.toCreateMap()).await()
                }
                pushed++
            } else if (local.updatedAt > remote.localUpdatedAt) {
                guardedOp(OperationType.UPDATE, docPath) {
                    remindersCollection(uid).document(id).update(model.toUpdateMap()).await()
                }
                pushed++
            }
        }
        return SyncDelta(pushed, pulled)
    }

    private suspend fun upsertUserProfile(
        uid: String,
        existingProfileSnap: DocumentSnapshot,
        existingRemoteProfile: UserCloudProfile?,
        localUserAccountsBeforePull: Int,
        displayName: String,
        email: String?,
        languageCode: String,
        currencyCode: String,
        now: Long
    ) {
        val profilePath = "users/$uid"
        val finalAccountCount = db.accountDao().getAllAccounts().count { !it.isSystemAccount }.toLong()
        val finalTxCount = db.ledgerDao().getAllTransactions().count { it.deletedAt == null }.toLong()
        val isFreshRestore = localUserAccountsBeforePull == 0 && existingRemoteProfile != null

        val resolvedName = if (isFreshRestore) {
            existingRemoteProfile!!.displayName.ifBlank { displayName.ifBlank { "Daily Hisab User" } }
        } else {
            displayName.ifBlank { existingRemoteProfile?.displayName ?: "Daily Hisab User" }
        }
        val resolvedLanguage = if (isFreshRestore) {
            existingRemoteProfile!!.languageCode
        } else {
            languageCode
        }
        val resolvedCurrency = if (isFreshRestore) {
            existingRemoteProfile!!.currencyCode
        } else {
            currencyCode
        }

        val profileModel = UserCloudProfile(
            id = uid,
            userId = uid,
            displayName = resolvedName,
            email = email ?: existingRemoteProfile?.email,
            languageCode = resolvedLanguage,
            currencyCode = resolvedCurrency,
            accountCount = finalAccountCount,
            transactionCount = finalTxCount,
            lastSyncedAt = now
        )

        if (!existingProfileSnap.exists()) {
            guardedOp(OperationType.CREATE, profilePath) {
                userDocRef(uid).set(profileModel.toCreateMap()).await()
            }
        } else {
            guardedOp(OperationType.UPDATE, profilePath) {
                userDocRef(uid).update(profileModel.toUpdateMap()).await()
            }
        }
    }

    /**
     * Wipes all cloud documents for the currently signed-in user across all subcollections.
     * When [deleteUserProfileDoc] is true, also deletes the root /users/{uid} document.
     */
    suspend fun wipeCloudUserData(deleteUserProfileDoc: Boolean): Result<Unit> {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val subcollections = listOf(
                categoriesCollection(uid),
                accountsCollection(uid),
                transactionsCollection(uid),
                loansCollection(uid),
                custodyCollection(uid),
                savingsGoalsCollection(uid),
                budgetsCollection(uid),
                recurringRulesCollection(uid),
                remindersCollection(uid)
            )
            for (col in subcollections) {
                val path = "users/$uid/${col.id}"
                val snap = guardedOp(OperationType.LIST, path) { col.get().await() }
                for (doc in snap.documents) {
                    guardedOp(OperationType.DELETE, "$path/${doc.id}") {
                        doc.reference.delete().await()
                    }
                }
            }
            if (deleteUserProfileDoc) {
                guardedOp(OperationType.DELETE, "users/$uid") {
                    userDocRef(uid).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> guardedOp(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): T {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            throw e
        }
    }
}
