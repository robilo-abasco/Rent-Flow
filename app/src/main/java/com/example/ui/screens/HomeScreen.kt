package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BillWithRenter
import com.example.ui.components.MonthSelectorChipRow
import com.example.ui.components.PropertyFilterChipRow
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.SmsPreviewDialog
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.AmberTertiaryContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TealSecondaryContainer
import com.example.ui.viewmodel.BillFilter
import com.example.ui.viewmodel.RentViewModel
import com.example.util.InternetDispatchResult
import com.example.util.SmsSendResult
import com.example.util.SmsSenderHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: RentViewModel,
    onCreateBillClick: () -> Unit,
    onEditBillClick: (Long) -> Unit,
    onViewRentersClick: () -> Unit,
    onManagePropertiesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val filter by viewModel.billFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val bills by viewModel.currentMonthBills.collectAsState()
    val summary by viewModel.dashboardSummary.collectAsState()
    val profile by viewModel.landlordProfile.collectAsState()
    val properties by viewModel.allProperties.collectAsState()
    val selectedPropertyId by viewModel.selectedPropertyId.collectAsState()

    var billForSms by remember { mutableStateOf<BillWithRenter?>(null) }
    var billForPayment by remember { mutableStateOf<BillWithRenter?>(null) }
    var billToDelete by remember { mutableStateOf<BillWithRenter?>(null) }

    // SMS permission launcher
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            billForSms?.let { billWithRenter ->
                viewModel.sendBillViaSim(
                    context,
                    billWithRenter.bill,
                    billWithRenter.renter
                ) { result ->
                    if (result is SmsSendResult.Success) {
                        Toast.makeText(context, "SMS sent to ${billWithRenter.renter.name} via SIM!", Toast.LENGTH_LONG).show()
                        billForSms = null
                    }
                }
            }
        } else {
            Toast.makeText(context, "SIM SMS permission not granted. You can use 'Send via Internet' directly!", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "RentFlow",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Internet & SIM Ready",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (profile.buildingName.isNotBlank()) "${profile.buildingName} • ${properties.size} Properties" else "House Rent & Utility Manager",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onViewRentersClick,
                        modifier = Modifier.testTag("nav_to_renters_button")
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tenants (${summary.totalRenters})")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateBillClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Monthly Bill") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_new_bill_fab")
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
            // Month Selector
            item {
                Text(
                    text = "Billing Month",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                MonthSelectorChipRow(
                    months = RentViewModel.getRecentMonthsList(),
                    selectedMonth = selectedMonth,
                    onMonthSelected = { viewModel.setSelectedMonth(it) }
                )
            }

            // Multi-Property Selector Row (requested by user)
            if (properties.isNotEmpty()) {
                item {
                    Text(
                        text = "Filter by Property",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    PropertyFilterChipRow(
                        properties = properties,
                        selectedPropertyId = selectedPropertyId,
                        onSelectProperty = { viewModel.setSelectedProperty(it) },
                        onManagePropertiesClick = onManagePropertiesClick
                    )
                }
            }

            // Stats Dashboard Section (Month Income, Expected, Pending Due, Pending Bills)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCard(
                            title = "Month Income",
                            value = SmsSenderHelper.formatCurrency(summary.totalCollectedThisMonth, profile.currencySymbol),
                            subtitle = "${summary.paidCountThisMonth} of ${summary.billsCountThisMonth} collected",
                            icon = Icons.Default.AttachMoney,
                            containerColor = SuccessGreenBg,
                            contentColor = SuccessGreen,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_card_collected")
                        )
                        StatCard(
                            title = "Total Expected",
                            value = SmsSenderHelper.formatCurrency(summary.totalBilledThisMonth, profile.currencySymbol),
                            subtitle = "${summary.billsCountThisMonth} bills total",
                            icon = Icons.Default.Receipt,
                            containerColor = NavyPrimaryContainer,
                            contentColor = NavyPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_card_expected")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCard(
                            title = "Pending Due",
                            value = SmsSenderHelper.formatCurrency(summary.totalPendingThisMonth, profile.currencySymbol),
                            subtitle = "Uncollected balance",
                            icon = Icons.Default.PendingActions,
                            containerColor = AlertRedBg,
                            contentColor = AlertRed,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_card_pending")
                        )
                        StatCard(
                            title = "Pending Bills",
                            value = "${summary.billsCountThisMonth - summary.paidCountThisMonth}",
                            subtitle = "Unpaid statements",
                            icon = Icons.Default.Receipt,
                            containerColor = AmberTertiaryContainer,
                            contentColor = AmberTertiary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_card_pending_bills")
                        )
                    }
                }
            }

            // Filter & Search
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Search tenant, flat, or phone...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_renter_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filter == BillFilter.ALL,
                            onClick = { viewModel.setBillFilter(BillFilter.ALL) },
                            label = { Text("All Bills (${bills.size})") },
                            modifier = Modifier.testTag("filter_all_chip")
                        )
                        FilterChip(
                            selected = filter == BillFilter.UNPAID,
                            onClick = { viewModel.setBillFilter(BillFilter.UNPAID) },
                            label = { Text("Unpaid / Due") },
                            modifier = Modifier.testTag("filter_unpaid_chip")
                        )
                        FilterChip(
                            selected = filter == BillFilter.PAID,
                            onClick = { viewModel.setBillFilter(BillFilter.PAID) },
                            label = { Text("Paid") },
                            modifier = Modifier.testTag("filter_paid_chip")
                        )
                    }
                }
            }

            // Header for bills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tenant Bills ($selectedMonth)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${bills.size} items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Empty state
            if (bills.isEmpty()) {
                item {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                            .testTag("empty_bills_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Receipt,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "No bills for $selectedMonth",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Create monthly utility & rent statements and notify tenants via Internet (House Rent) or SIM SMS.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onCreateBillClick,
                                modifier = Modifier.testTag("empty_state_create_bill_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Bill for $selectedMonth")
                            }
                        }
                    }
                }
            } else {
                items(bills, key = { it.bill.id }) { item ->
                    BillCard(
                        billWithRenter = item,
                        currencySymbol = profile.currencySymbol,
                        onSendSmsClick = { billForSms = item },
                        onRecordPaymentClick = { billForPayment = item },
                        onEditClick = { onEditBillClick(item.bill.id) },
                        onDeleteClick = { billToDelete = item }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    // 1-Click Delete Bill Confirmation Dialog
    billToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { billToDelete = null },
            title = { Text("Delete Bill Record?") },
            text = {
                Text(
                    "Are you sure you want to delete the bill of ${SmsSenderHelper.formatCurrency(item.bill.totalAmount, profile.currencySymbol)} for ${item.renter.name} (${item.bill.billMonth})?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = item.bill.id
                        viewModel.deleteBillById(id) {
                            Toast.makeText(context, "Bill deleted in 1-click!", Toast.LENGTH_SHORT).show()
                        }
                        billToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                    modifier = Modifier.testTag("confirm_delete_bill_button")
                ) {
                    Text("Delete in 1-Click")
                }
            },
            dismissButton = {
                TextButton(onClick = { billToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Dual Internet & SIM SMS Preview Dialog
    billForSms?.let { billWithRenter ->
        SmsPreviewDialog(
            billWithRenter = billWithRenter,
            profile = profile,
            onDismiss = { billForSms = null },
            onSendViaInternet = {
                viewModel.sendBillViaInternet(billWithRenter.bill, billWithRenter.renter) { result ->
                    if (result is InternetDispatchResult.Success) {
                        Toast.makeText(
                            context,
                            "Statement delivered via Internet from '${result.senderName}' (${result.senderNumber})!",
                            Toast.LENGTH_LONG
                        ).show()
                        billForSms = null
                    } else if (result is InternetDispatchResult.GatewayNotConfigured) {
                        Toast.makeText(
                            context,
                            "Internet SMS Gateway not configured in Settings. Please use 'Send SMS via SIM Card' or 'Send via WhatsApp' to reach tenant's phone!",
                            Toast.LENGTH_LONG
                        ).show()
                    } else if (result is InternetDispatchResult.Error) {
                        Toast.makeText(context, "Internet send error: ${result.message}", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onSendDirectSim = {
                val result = SmsSenderHelper.sendDirectSms(
                    context,
                    billWithRenter.renter.phone,
                    SmsSenderHelper.buildBillSmsText(billWithRenter.bill, billWithRenter.renter, profile)
                )
                when (result) {
                    is SmsSendResult.Success -> {
                        viewModel.sendBillViaSim(context, billWithRenter.bill, billWithRenter.renter) {}
                        Toast.makeText(context, "SMS sent to ${billWithRenter.renter.name} via SIM!", Toast.LENGTH_SHORT).show()
                        billForSms = null
                    }
                    is SmsSendResult.PermissionNeeded -> {
                        smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                    }
                    is SmsSendResult.Error -> {
                        Toast.makeText(context, "Error: ${result.error}. Try sending via Internet or Messaging App.", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onSendWhatsAppInternet = {
                viewModel.openBillInInternetWhatsApp(context, billWithRenter.bill, billWithRenter.renter)
                billForSms = null
            },
            onOpenInSmsApp = {
                viewModel.openBillInSmsApp(context, billWithRenter.bill, billWithRenter.renter)
                billForSms = null
            },
            onShare = {
                viewModel.shareBillText(context, billWithRenter.bill, billWithRenter.renter)
            },
            onCopy = {
                viewModel.copyBillText(context, billWithRenter.bill, billWithRenter.renter)
            }
        )
    }

    // Payment Record Dialog
    billForPayment?.let { billWithRenter ->
        RecordPaymentDialog(
            billWithRenter = billWithRenter,
            currencySymbol = profile.currencySymbol,
            onDismiss = { billForPayment = null },
            onConfirmPayment = { isFullyPaid, amount, method ->
                viewModel.recordPayment(
                    billId = billWithRenter.bill.id,
                    isFullyPaid = isFullyPaid,
                    amountPaid = amount,
                    paymentMethod = method
                )
                billForPayment = null
            }
        )
    }
}

@Composable
fun BillCard(
    billWithRenter: BillWithRenter,
    currencySymbol: String,
    onSendSmsClick: () -> Unit,
    onRecordPaymentClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bill = billWithRenter.bill
    val renter = billWithRenter.renter

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bill_card_${bill.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Tenant, Unit, Property, Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = renter.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Unit: ${renter.unit}${if (renter.buildingName.isNotBlank()) " (${renter.buildingName})" else ""} • ${renter.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(status = bill.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Utility Breakdown Chips
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• Main Rent:", style = MaterialTheme.typography.bodySmall)
                        Text(
                            SmsSenderHelper.formatCurrency(bill.mainRent, currencySymbol),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (bill.electricityBill > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "• Electricity${if (bill.electricityDetails.isNotBlank()) " (${bill.electricityDetails})" else ""}:",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                SmsSenderHelper.formatCurrency(bill.electricityBill, currencySymbol),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (bill.gasBill > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• Gas Bill:", style = MaterialTheme.typography.bodySmall)
                            Text(
                                SmsSenderHelper.formatCurrency(bill.gasBill, currencySymbol),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (bill.waterBill > 0 || bill.serviceCharge > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• Water & Service:", style = MaterialTheme.typography.bodySmall)
                            Text(
                                SmsSenderHelper.formatCurrency(bill.waterBill + bill.serviceCharge, currencySymbol),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (bill.otherExpenses > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "• Other${if (bill.otherDescription.isNotBlank()) " (${bill.otherDescription})" else ""}:",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                SmsSenderHelper.formatCurrency(bill.otherExpenses, currencySymbol),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (bill.previousDue > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• Previous Arrears:", style = MaterialTheme.typography.bodySmall, color = AlertRed)
                            Text(
                                SmsSenderHelper.formatCurrency(bill.previousDue, currencySymbol),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = AlertRed
                            )
                        }
                    }

                    if (bill.discount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• Discount/Advance:", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                            Text(
                                "-${SmsSenderHelper.formatCurrency(bill.discount, currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Total Due & Paid Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TOTAL PAYABLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = SmsSenderHelper.formatCurrency(bill.totalAmount, currencySymbol),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (bill.paidAmount > 0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Paid: ${SmsSenderHelper.formatCurrency(bill.paidAmount, currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SuccessGreen
                        )
                        if (bill.paymentMethod.isNotBlank()) {
                            Text(
                                text = "via ${bill.paymentMethod}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }

            // Message delivery badge
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (bill.smsSentAt != null) {
                    val isInternet = bill.smsStatus?.contains("INTERNET") == true
                    Icon(
                        imageVector = if (isInternet) Icons.Default.Public else Icons.Default.Check,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isInternet) "Delivered via Internet [House Rent]" else "SMS sent via SIM",
                        fontSize = 11.sp,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Message not sent yet",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendSmsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("send_sms_button_${bill.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (bill.smsSentAt == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (bill.smsSentAt == null) "Send Bill" else "Resend Bill",
                        fontSize = 13.sp
                    )
                }

                if (bill.status != "PAID") {
                    OutlinedButton(
                        onClick = onRecordPaymentClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("record_payment_button_${bill.id}")
                    ) {
                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Record Pay", fontSize = 13.sp)
                    }
                }

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_bill_button_${bill.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Bill")
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_bill_button_${bill.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Bill", tint = AlertRed)
                }
            }
        }
    }
}
