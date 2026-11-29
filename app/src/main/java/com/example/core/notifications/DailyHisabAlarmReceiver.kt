package com.example.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.database.AppDatabase
import com.example.core.financialengine.DefaultFinancialTransactionService
import com.example.core.localization.MoneyFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyHisabAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val service = DefaultFinancialTransactionService(db)
                val now = System.currentTimeMillis()

                val postedCount = service.processDueRecurringRules(now).getOrDefault(0)
                if (postedCount > 0) {
                    HisabNotificationHelper.showNotification(
                        context = context,
                        channelId = HisabNotificationHelper.CHANNEL_RECURRING,
                        notificationId = 2001,
                        title = "Daily Hisab",
                        body = "$postedCount recurring transaction(s) posted to your ledger."
                    )
                }

                val isUrdu = db.appSettingsDao().getSettings()?.languageCode == "ur"
                val dueReminders = db.governanceDao().getAllReminders()
                    .filter { it.status == "PENDING" && it.dueDate <= now }

                dueReminders.take(3).forEachIndexed { idx, rem ->
                    val amountPart = rem.amountMinor?.let {
                        " · ${MoneyFormatter.format(it, rem.currencyCode, isUrdu)}"
                    }.orEmpty()
                    HisabNotificationHelper.showNotification(
                        context = context,
                        channelId = HisabNotificationHelper.CHANNEL_REMINDERS,
                        notificationId = 3000 + idx,
                        title = rem.title,
                        body = "${MoneyFormatter.formatDate(rem.dueDate, isUrdu)}$amountPart"
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHECK_DUE = "com.example.ACTION_CHECK_DUE_HISAB"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }
}
