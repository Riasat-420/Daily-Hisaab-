package com.example.core.financialengine

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import com.example.core.database.AccountEntity
import com.example.core.database.AuditLogEntity
import com.example.core.database.BackupRecordEntity
import com.example.core.database.BudgetEntity
import com.example.core.database.CustodyPersonEntity
import com.example.core.database.CustodyTransactionEntity
import com.example.core.database.DailyHisabDatabase
import com.example.core.database.GoalAllocationEntity
import com.example.core.database.LedgerEntryEntity
import com.example.core.database.LoanEntity
import com.example.core.database.LoanPaymentEntity
import com.example.core.database.ReminderEntity
import com.example.core.database.SavingsGoalEntity
import com.example.core.database.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupService(
    private val context: Context,
    private val db: DailyHisabDatabase
) {
    suspend fun exportToUri(uri: Uri, passphrase: String?): Result<BackupRecordEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val accounts = db.accountDao().getAllAccounts()
            val transactions = db.ledgerDao().getAllTransactions()
            val ledgerEntries = db.ledgerDao().getAllLedgerEntries()
            val loans = db.loanDao().getAllLoans()
            val loanPayments = db.loanDao().getAllLoanPayments()
            val custodyPeople = db.custodyDao().getAllCustodyPeople()
            val custodyTxs = db.custodyDao().getAllCustodyTransactions()
            val goals = db.savingsBudgetDao().getAllSavingsGoals()
            val allocations = db.savingsBudgetDao().getAllGoalAllocations()
            val budgets = db.savingsBudgetDao().getAllBudgets()
            val reminders = db.governanceDao().getAllReminders()

            val payload = JSONObject().apply {
                put("schemaVersion", 1)
                put("exportedAt", System.currentTimeMillis())
                put("accounts", JSONArray().apply {
                    accounts.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("name", a.name)
                            put("accountType", a.accountType)
                            put("subtype", a.subtype)
                            put("currencyCode", a.currencyCode)
                            put("openingBalanceMinor", a.openingBalanceMinor)
                            put("isSystemAccount", a.isSystemAccount)
                            put("isArchived", a.isArchived)
                            put("createdAt", a.createdAt)
                            put("updatedAt", a.updatedAt)
                        })
                    }
                })
                put("transactions", JSONArray().apply {
                    transactions.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("type", t.type)
                            put("categoryId", t.categoryId ?: JSONObject.NULL)
                            put("description", t.description ?: JSONObject.NULL)
                            put("transactionDate", t.transactionDate)
                            put("currencyCode", t.currencyCode)
                            put("status", t.status)
                            put("reversedTransactionId", t.reversedTransactionId ?: JSONObject.NULL)
                            put("createdAt", t.createdAt)
                            put("updatedAt", t.updatedAt)
                            put("version", t.version)
                        })
                    }
                })
                put("ledgerEntries", JSONArray().apply {
                    ledgerEntries.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id)
                            put("transactionId", e.transactionId)
                            put("accountId", e.accountId)
                            put("debitMinor", e.debitMinor)
                            put("creditMinor", e.creditMinor)
                        })
                    }
                })
                put("loans", JSONArray().apply {
                    loans.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("personName", l.personName)
                            put("direction", l.direction)
                            put("currencyCode", l.currencyCode)
                            put("principalMinor", l.principalMinor)
                            put("dueDate", l.dueDate ?: JSONObject.NULL)
                            put("notes", l.notes ?: JSONObject.NULL)
                            put("status", l.status)
                            put("accountId", l.accountId)
                            put("initialTransactionId", l.initialTransactionId)
                            put("createdAt", l.createdAt)
                            put("updatedAt", l.updatedAt)
                        })
                    }
                })
                put("loanPayments", JSONArray().apply {
                    loanPayments.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("loanId", p.loanId)
                            put("principalAmountMinor", p.principalAmountMinor)
                            put("interestAmountMinor", p.interestAmountMinor)
                            put("feeAmountMinor", p.feeAmountMinor)
                            put("accountId", p.accountId)
                            put("transactionId", p.transactionId)
                            put("paymentDate", p.paymentDate)
                            put("notes", p.notes ?: JSONObject.NULL)
                            put("createdAt", p.createdAt)
                        })
                    }
                })
                put("custodyPeople", JSONArray().apply {
                    custodyPeople.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("contactReference", c.contactReference ?: JSONObject.NULL)
                            put("currencyCode", c.currencyCode)
                            put("notes", c.notes ?: JSONObject.NULL)
                            put("createdAt", c.createdAt)
                            put("updatedAt", c.updatedAt)
                        })
                    }
                })
                put("custodyTransactions", JSONArray().apply {
                    custodyTxs.forEach { ct ->
                        put(JSONObject().apply {
                            put("id", ct.id)
                            put("personId", ct.personId)
                            put("type", ct.type)
                            put("amountMinor", ct.amountMinor)
                            put("accountId", ct.accountId)
                            put("transactionId", ct.transactionId)
                            put("date", ct.date)
                            put("notes", ct.notes ?: JSONObject.NULL)
                            put("createdAt", ct.createdAt)
                        })
                    }
                })
                put("savingsGoals", JSONArray().apply {
                    goals.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("name", g.name)
                            put("targetMinor", g.targetMinor)
                            put("currencyCode", g.currencyCode)
                            put("status", g.status)
                            put("createdAt", g.createdAt)
                            put("updatedAt", g.updatedAt)
                        })
                    }
                })
                put("goalAllocations", JSONArray().apply {
                    allocations.forEach { al ->
                        put(JSONObject().apply {
                            put("id", al.id)
                            put("goalId", al.goalId)
                            put("accountId", al.accountId)
                            put("amountMinor", al.amountMinor)
                            put("allocationType", al.allocationType)
                            put("note", al.note ?: JSONObject.NULL)
                            put("createdAt", al.createdAt)
                        })
                    }
                })
                put("budgets", JSONArray().apply {
                    budgets.forEach { b ->
                        put(JSONObject().apply {
                            put("id", b.id)
                            put("categoryId", b.categoryId)
                            put("amountMinor", b.amountMinor)
                            put("currencyCode", b.currencyCode)
                            put("period", b.period)
                            put("createdAt", b.createdAt)
                            put("updatedAt", b.updatedAt)
                        })
                    }
                })
                put("reminders", JSONArray().apply {
                    reminders.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("title", r.title)
                            put("notes", r.notes ?: JSONObject.NULL)
                            put("amountMinor", r.amountMinor ?: JSONObject.NULL)
                            put("currencyCode", r.currencyCode)
                            put("dueDate", r.dueDate)
                            put("status", r.status)
                            put("createdAt", r.createdAt)
                            put("updatedAt", r.updatedAt)
                        })
                    }
                })
            }

            val isEncrypted = !passphrase.isNullOrBlank()
            val envelope = if (isEncrypted) {
                encryptPayload(payload.toString(), passphrase!!)
            } else {
                JSONObject().apply {
                    put("format", "DAILY_HISAB_BACKUP_V1")
                    put("encrypted", false)
                    put("payload", payload)
                }.toString(2)
            }

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(envelope.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open backup destination")

            val recordCount = accounts.count { !it.isSystemAccount } + transactions.size +
                loans.size + custodyPeople.size + goals.size + budgets.size + reminders.size
            val record = BackupRecordEntity(
                id = UUID.randomUUID().toString(),
                backupDate = System.currentTimeMillis(),
                backupLocation = uri.lastPathSegment ?: "Local SAF Export",
                isEncrypted = isEncrypted,
                recordCount = recordCount,
                notes = if (isEncrypted) "AES-256-GCM Encrypted" else "Plain JSON Backup"
            )
            db.governanceDao().insertBackupRecord(record)
            db.governanceDao().insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    entityType = "BACKUP",
                    entityId = record.id,
                    action = "EXPORT",
                    summary = "Exported $recordCount records (${if (isEncrypted) "Encrypted" else "JSON"})",
                    createdAt = System.currentTimeMillis()
                )
            )
            record
        }
    }

    suspend fun restoreFromUri(uri: Uri, passphrase: String?): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to read backup file")

            val envelope = JSONObject(raw)
            val encrypted = envelope.optBoolean("encrypted", false)
            val payload = if (encrypted) {
                require(!passphrase.isNullOrBlank()) { "Passphrase required to decrypt this backup" }
                JSONObject(decryptPayload(envelope, passphrase))
            } else {
                envelope.getJSONObject("payload")
            }

            var restoredCount = 0
            db.withTransaction {
                val accountsArr = payload.optJSONArray("accounts") ?: JSONArray()
                for (i in 0 until accountsArr.length()) {
                    val o = accountsArr.getJSONObject(i)
                    db.accountDao().insertAccount(
                        AccountEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            accountType = o.getString("accountType"),
                            subtype = o.optString("subtype", "CASH"),
                            currencyCode = o.optString("currencyCode", "PKR"),
                            openingBalanceMinor = o.getLong("openingBalanceMinor"),
                            isSystemAccount = o.optBoolean("isSystemAccount", false),
                            isArchived = o.optBoolean("isArchived", false),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt")
                        )
                    )
                    restoredCount++
                }

                val txArr = payload.optJSONArray("transactions") ?: JSONArray()
                for (i in 0 until txArr.length()) {
                    val o = txArr.getJSONObject(i)
                    db.ledgerDao().insertTransaction(
                        TransactionEntity(
                            id = o.getString("id"),
                            type = o.getString("type"),
                            categoryId = o.optStringOrNull("categoryId"),
                            description = o.optStringOrNull("description"),
                            transactionDate = o.getLong("transactionDate"),
                            currencyCode = o.optString("currencyCode", "PKR"),
                            status = o.optString("status", "POSTED"),
                            reversedTransactionId = o.optStringOrNull("reversedTransactionId"),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt"),
                            version = o.optInt("version", 1)
                        )
                    )
                    restoredCount++
                }

                val entriesArr = payload.optJSONArray("ledgerEntries") ?: JSONArray()
                val entries = mutableListOf<LedgerEntryEntity>()
                for (i in 0 until entriesArr.length()) {
                    val o = entriesArr.getJSONObject(i)
                    entries += LedgerEntryEntity(
                        id = o.getString("id"),
                        transactionId = o.getString("transactionId"),
                        accountId = o.getString("accountId"),
                        debitMinor = o.getLong("debitMinor"),
                        creditMinor = o.getLong("creditMinor")
                    )
                }
                if (entries.isNotEmpty()) db.ledgerDao().insertLedgerEntries(entries)

                val loansArr = payload.optJSONArray("loans") ?: JSONArray()
                for (i in 0 until loansArr.length()) {
                    val o = loansArr.getJSONObject(i)
                    db.loanDao().insertLoan(
                        LoanEntity(
                            id = o.getString("id"),
                            personName = o.getString("personName"),
                            direction = o.getString("direction"),
                            currencyCode = o.optString("currencyCode", "PKR"),
                            principalMinor = o.getLong("principalMinor"),
                            dueDate = if (o.isNull("dueDate")) null else o.getLong("dueDate"),
                            notes = o.optStringOrNull("notes"),
                            status = o.optString("status", "ACTIVE"),
                            accountId = o.getString("accountId"),
                            initialTransactionId = o.getString("initialTransactionId"),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt")
                        )
                    )
                    restoredCount++
                }

                val lpArr = payload.optJSONArray("loanPayments") ?: JSONArray()
                for (i in 0 until lpArr.length()) {
                    val o = lpArr.getJSONObject(i)
                    db.loanDao().insertLoanPayment(
                        LoanPaymentEntity(
                            id = o.getString("id"),
                            loanId = o.getString("loanId"),
                            principalAmountMinor = o.getLong("principalAmountMinor"),
                            interestAmountMinor = o.optLong("interestAmountMinor", 0L),
                            feeAmountMinor = o.optLong("feeAmountMinor", 0L),
                            accountId = o.getString("accountId"),
                            transactionId = o.getString("transactionId"),
                            paymentDate = o.getLong("paymentDate"),
                            notes = o.optStringOrNull("notes"),
                            createdAt = o.getLong("createdAt")
                        )
                    )
                }

                val cpArr = payload.optJSONArray("custodyPeople") ?: JSONArray()
                for (i in 0 until cpArr.length()) {
                    val o = cpArr.getJSONObject(i)
                    db.custodyDao().insertCustodyPerson(
                        CustodyPersonEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            contactReference = o.optStringOrNull("contactReference"),
                            currencyCode = o.optString("currencyCode", "PKR"),
                            notes = o.optStringOrNull("notes"),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt")
                        )
                    )
                    restoredCount++
                }

                val ctArr = payload.optJSONArray("custodyTransactions") ?: JSONArray()
                for (i in 0 until ctArr.length()) {
                    val o = ctArr.getJSONObject(i)
                    db.custodyDao().insertCustodyTransaction(
                        CustodyTransactionEntity(
                            id = o.getString("id"),
                            personId = o.getString("personId"),
                            type = o.getString("type"),
                            amountMinor = o.getLong("amountMinor"),
                            accountId = o.getString("accountId"),
                            transactionId = o.getString("transactionId"),
                            date = o.getLong("date"),
                            notes = o.optStringOrNull("notes"),
                            createdAt = o.getLong("createdAt")
                        )
                    )
                }

                val goalsArr = payload.optJSONArray("savingsGoals") ?: JSONArray()
                for (i in 0 until goalsArr.length()) {
                    val o = goalsArr.getJSONObject(i)
                    db.savingsBudgetDao().insertSavingsGoal(
                        SavingsGoalEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            targetMinor = o.getLong("targetMinor"),
                            currencyCode = o.optString("currencyCode", "PKR"),
                            status = o.optString("status", "ACTIVE"),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt")
                        )
                    )
                    restoredCount++
                }

                val allocArr = payload.optJSONArray("goalAllocations") ?: JSONArray()
                for (i in 0 until allocArr.length()) {
                    val o = allocArr.getJSONObject(i)
                    db.savingsBudgetDao().insertGoalAllocation(
                        GoalAllocationEntity(
                            id = o.getString("id"),
                            goalId = o.getString("goalId"),
                            accountId = o.getString("accountId"),
                            amountMinor = o.getLong("amountMinor"),
                            allocationType = o.getString("allocationType"),
                            note = o.optStringOrNull("note"),
                            createdAt = o.getLong("createdAt")
                        )
                    )
                }

                val budgetsArr = payload.optJSONArray("budgets") ?: JSONArray()
                for (i in 0 until budgetsArr.length()) {
                    val o = budgetsArr.getJSONObject(i)
                    db.savingsBudgetDao().insertBudget(
                        BudgetEntity(
                            id = o.getString("id"),
                            categoryId = o.getString("categoryId"),
                            amountMinor = o.getLong("amountMinor"),
                            currencyCode = o.optString("currencyCode", "PKR"),
                            period = o.optString("period", "MONTHLY"),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt")
                        )
                    )
                    restoredCount++
                }

                val remArr = payload.optJSONArray("reminders") ?: JSONArray()
                for (i in 0 until remArr.length()) {
                    val o = remArr.getJSONObject(i)
                    db.governanceDao().insertReminder(
                        ReminderEntity(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            notes = o.optStringOrNull("notes"),
                            amountMinor = if (o.isNull("amountMinor")) null else o.getLong("amountMinor"),
                            currencyCode = o.optString("currencyCode", "PKR"),
                            dueDate = o.getLong("dueDate"),
                            status = o.optString("status", "PENDING"),
                            createdAt = o.getLong("createdAt"),
                            updatedAt = o.getLong("updatedAt")
                        )
                    )
                    restoredCount++
                }

                db.governanceDao().insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        entityType = "BACKUP",
                        entityId = UUID.randomUUID().toString(),
                        action = "RESTORE",
                        summary = "Restored $restoredCount records from local backup",
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
            restoredCount
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).ifEmpty { null }

    private fun encryptPayload(plainJson: String, passphrase: String): String {
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        return JSONObject().apply {
            put("format", "DAILY_HISAB_BACKUP_V1")
            put("encrypted", true)
            put("alg", "AES-256-GCM-PBKDF2")
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ciphertext", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
        }.toString(2)
    }

    private fun decryptPayload(envelope: JSONObject, passphrase: String): String {
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65_536, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}
