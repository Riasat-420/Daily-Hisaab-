package com.example.feature.more

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.EmptyStateCard
import com.example.core.designsystem.HisabCard
import com.example.core.designsystem.MoneyText
import com.example.core.designsystem.SectionHeader
import com.example.core.designsystem.localizedCategoryName
import com.example.core.financialengine.FinancialReportSummary
import com.example.core.financialengine.MonthlyCashflowPoint
import com.example.core.localization.LocalAppStrings
import com.example.ui.theme.LocalExtendedColors

@Composable
fun ReportsScreen(
    report: FinancialReportSummary,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "${strings.reportsTitle} (${report.currencyCode})",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Net Cashflow Summary
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.netSavingsLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                MoneyText(
                    amountMinor = report.netCashflowMinor,
                    currencyCode = report.currencyCode,
                    showSign = true,
                    fontSize = 26.sp,
                    color = if (report.netCashflowMinor >= 0) ext.income else ext.expense
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(strings.monthlyIncome, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(report.monthlyIncomeMinor, report.currencyCode, color = ext.income, fontSize = 15.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(strings.monthlyExpenses, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(report.monthlyExpenseMinor, report.currencyCode, color = ext.expense, fontSize = 15.sp)
                    }
                }
            }
        }

        // 6-Month Cashflow Bar Chart (Compose Canvas)
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = strings.monthlyCashflow)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    LegendDot(color = ext.income, label = strings.filterIncome)
                    LegendDot(color = ext.expense, label = strings.filterExpense)
                }
                Spacer(Modifier.height(14.dp))
                CashflowBarChart(
                    points = report.sixMonthTrend,
                    incomeColor = ext.income,
                    expenseColor = ext.expense,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        // Responsibilities Snapshot
        item {
            HisabCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.loansBorrowed, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(report.totalBorrowedRemainingMinor, report.currencyCode, color = ext.expense, fontSize = 14.sp)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.loansLent, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(report.totalLentRemainingMinor, report.currencyCode, color = ext.income, fontSize = 14.sp)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(strings.custodyLiability, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MoneyText(report.totalCustodyLiabilityMinor, report.currencyCode, color = ext.custodyWarning, fontSize = 14.sp)
                    }
                }
            }
        }

        // Expense Category Breakdown
        item { SectionHeader(title = strings.expenseByCategory) }
        if (report.categoryBreakdown.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.BarChart,
                    title = strings.noTransactionsYet,
                    subtitle = strings.noTransactionsHint
                )
            }
        } else {
            item {
                HisabCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        report.categoryBreakdown.forEach { cat ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = localizedCategoryName(cat.categoryId, cat.categoryId),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    MoneyText(
                                        amountMinor = cat.amountMinor,
                                        currencyCode = report.currencyCode,
                                        fontSize = 14.sp,
                                        color = ext.expense
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { cat.shareFraction.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = ext.expense,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CashflowBarChart(
    points: List<MonthlyCashflowPoint>,
    incomeColor: Color,
    expenseColor: Color,
    trackColor: Color
) {
    val maxVal = (points.maxOfOrNull { maxOf(it.incomeMinor, it.expenseMinor) } ?: 1L).coerceAtLeast(1L)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val groupWidth = size.width / points.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(28.dp.toPx())
            val gap = (groupWidth * 0.08f).coerceAtMost(8.dp.toPx())
            val baselineY = size.height - 4.dp.toPx()

            drawLine(
                color = trackColor,
                start = Offset(0f, baselineY),
                end = Offset(size.width, baselineY),
                strokeWidth = 1.dp.toPx()
            )

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incHeight = (pt.incomeMinor.toFloat() / maxVal.toFloat()) * (baselineY - 10.dp.toPx())
                val expHeight = (pt.expenseMinor.toFloat() / maxVal.toFloat()) * (baselineY - 10.dp.toPx())

                if (incHeight > 2f) {
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, baselineY - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (expHeight > 2f) {
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + gap / 2f, baselineY - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Text(
                    text = pt.monthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
