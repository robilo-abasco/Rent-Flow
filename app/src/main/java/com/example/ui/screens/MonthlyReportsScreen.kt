package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlertRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.RentViewModel
import com.example.util.SmsSenderHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyReportsScreen(
    viewModel: RentViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val allBills by viewModel.allBills.collectAsState()
    val profile by viewModel.landlordProfile.collectAsState()

    // Group bills by month
    val monthsGrouped = remember(allBills) {
        allBills.groupBy { it.bill.billMonth }
    }

    // Generate monthly text report
    fun buildMonthlySummaryText(month: String, bills: List<com.example.data.model.BillWithRenter>): String {
        val sb = StringBuilder()
        sb.appendLine("📊 RENT & UTILITY REPORT - $month")
        if (profile.buildingName.isNotBlank()) sb.appendLine("Property: ${profile.buildingName}")
        sb.appendLine("---------------------------------")
        val totalBilled = bills.sumOf { it.bill.totalAmount }
        val totalPaid = bills.sumOf { it.bill.paidAmount }
        val totalDue = totalBilled - totalPaid

        bills.forEach { item ->
            val b = item.bill
            val r = item.renter
            sb.appendLine("${r.unit} - ${r.name}: ${profile.currencySymbol}${b.totalAmount} [${b.status}]")
        }
        sb.appendLine("---------------------------------")
        sb.appendLine("Total Billed: ${profile.currencySymbol}$totalBilled")
        sb.appendLine("Total Collected: ${profile.currencySymbol}$totalPaid")
        sb.appendLine("Total Due: ${profile.currencySymbol}$totalDue")
        return sb.toString()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Monthly Reports & Ledgers", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("reports_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (monthsGrouped.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No monthly billing data recorded yet.")
                    }
                }
            } else {
                items(monthsGrouped.keys.toList()) { month ->
                    val bills = monthsGrouped[month] ?: emptyList()
                    val totalBilled = bills.sumOf { it.bill.totalAmount }
                    val totalCollected = bills.sumOf { it.bill.paidAmount }
                    val totalPending = totalBilled - totalCollected
                    val paidCount = bills.count { it.bill.status == "PAID" }

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("month_report_card_$month"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = month,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$paidCount / ${bills.size} Paid",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (paidCount == bills.size) SuccessGreen else MaterialTheme.colorScheme.outline
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Total Billed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        SmsSenderHelper.formatCurrency(totalBilled, profile.currencySymbol),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                                Column {
                                    Text("Collected", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                    Text(
                                        SmsSenderHelper.formatCurrency(totalCollected, profile.currencySymbol),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = SuccessGreen
                                    )
                                }
                                Column {
                                    Text("Outstanding Due", style = MaterialTheme.typography.labelSmall, color = AlertRed)
                                    Text(
                                        SmsSenderHelper.formatCurrency(if (totalPending > 0) totalPending else 0.0, profile.currencySymbol),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (totalPending > 0) AlertRed else SuccessGreen
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val text = buildMonthlySummaryText(month, bills)
                                        SmsSenderHelper.copyToClipboard(context, "Monthly Summary", text)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy Summary", fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val text = buildMonthlySummaryText(month, bills)
                                        SmsSenderHelper.shareText(context, "Monthly Statement - $month", text)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Share", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
