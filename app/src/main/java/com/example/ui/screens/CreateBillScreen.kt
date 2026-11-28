package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MonthlyBill
import com.example.data.model.Renter
import com.example.ui.components.MonthSelectorChipRow
import com.example.ui.theme.AlertRed
import com.example.ui.theme.NavyPrimaryContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.RentViewModel
import com.example.util.SmsSenderHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBillScreen(
    viewModel: RentViewModel,
    initialBillId: Long? = null,
    preselectedRenterId: Long? = null,
    onNavigateBack: () -> Unit,
    onBillSaved: (billId: Long, openSmsDialog: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val scope = rememberCoroutineScope()
    val renters by viewModel.activeRenters.collectAsState()
    val allBills by viewModel.allBills.collectAsState()
    val profile by viewModel.landlordProfile.collectAsState()
    val currentSelectedMonth by viewModel.selectedMonth.collectAsState()

    var selectedRenter by remember { mutableStateOf<Renter?>(null) }
    var billMonth by remember { mutableStateOf(currentSelectedMonth) }
    var dueDate by remember { mutableStateOf(RentViewModel.calculateDefaultDueDate(currentSelectedMonth)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Expense fields
    var mainRentText by remember { mutableStateOf("") }
    var gasBillText by remember { mutableStateOf("") }
    var electricityBillText by remember { mutableStateOf("") }
    var electricityDetailsText by remember { mutableStateOf("") }
    var waterBillText by remember { mutableStateOf("") }
    var serviceChargeText by remember { mutableStateOf("") }
    var otherExpensesText by remember { mutableStateOf("") }
    var otherDescriptionText by remember { mutableStateOf("") }
    var previousDueText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }

    // Meter calculator expanded toggle
    var showMeterCalculator by remember { mutableStateOf(false) }
    var meterPrevReading by remember { mutableStateOf("") }
    var meterCurrReading by remember { mutableStateOf("") }
    var meterUnitRate by remember { mutableStateOf("8.5") }

    var expandedRenterDropdown by remember { mutableStateOf(false) }

    // Pre-populate if editing existing bill
    LaunchedEffect(initialBillId, allBills) {
        if (initialBillId != null && initialBillId > 0L) {
            val existing = allBills.find { it.bill.id == initialBillId }
            if (existing != null) {
                selectedRenter = existing.renter
                val b = existing.bill
                billMonth = b.billMonth
                dueDate = b.dueDate
                mainRentText = if (b.mainRent > 0) b.mainRent.toString() else ""
                gasBillText = if (b.gasBill > 0) b.gasBill.toString() else ""
                electricityBillText = if (b.electricityBill > 0) b.electricityBill.toString() else ""
                electricityDetailsText = b.electricityDetails
                waterBillText = if (b.waterBill > 0) b.waterBill.toString() else ""
                serviceChargeText = if (b.serviceCharge > 0) b.serviceCharge.toString() else ""
                otherExpensesText = if (b.otherExpenses > 0) b.otherExpenses.toString() else ""
                otherDescriptionText = b.otherDescription
                previousDueText = if (b.previousDue > 0) b.previousDue.toString() else ""
                discountText = if (b.discount > 0) b.discount.toString() else ""
                notesText = b.notes
            }
        } else if (preselectedRenterId != null && selectedRenter == null) {
            val r = renters.find { it.id == preselectedRenterId }
            if (r != null) {
                selectedRenter = r
                mainRentText = if (r.baseRent > 0) r.baseRent.toString() else ""
                scope.launch {
                    val prevDue = viewModel.getPreviousDueForRenter(r.id)
                    if (prevDue > 0) previousDueText = prevDue.toString()
                }
            }
        }
    }

    // When renter selected from dropdown, fill defaults
    fun onSelectRenter(renter: Renter) {
        selectedRenter = renter
        if (mainRentText.isBlank() || mainRentText == "0.0") {
            mainRentText = if (renter.baseRent > 0) renter.baseRent.toString() else ""
        }
        scope.launch {
            val prevDue = viewModel.getPreviousDueForRenter(renter.id)
            if (prevDue > 0 && previousDueText.isBlank()) {
                previousDueText = prevDue.toString()
            }
        }
    }

    // Live total calculation
    val mainRentVal = mainRentText.toDoubleOrNull() ?: 0.0
    val gasVal = gasBillText.toDoubleOrNull() ?: 0.0
    val electricityVal = electricityBillText.toDoubleOrNull() ?: 0.0
    val waterVal = waterBillText.toDoubleOrNull() ?: 0.0
    val serviceVal = serviceChargeText.toDoubleOrNull() ?: 0.0
    val otherVal = otherExpensesText.toDoubleOrNull() ?: 0.0
    val prevDueVal = previousDueText.toDoubleOrNull() ?: 0.0
    val discountVal = discountText.toDoubleOrNull() ?: 0.0

    val totalPayable by remember(
        mainRentVal, gasVal, electricityVal, waterVal, serviceVal, otherVal, prevDueVal, discountVal
    ) {
        derivedStateOf {
            val sum = mainRentVal + gasVal + electricityVal + waterVal + serviceVal + otherVal + prevDueVal - discountVal
            if (sum < 0) 0.0 else sum
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (initialBillId != null) "Edit Monthly Bill" else "Create Monthly Bill",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("create_bill_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (initialBillId != null && initialBillId > 0L) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_bill_top_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Bill", tint = AlertRed)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Renter Selector
            Text(
                text = "1. Select Tenant / Flat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            ExposedDropdownMenuBox(
                expanded = expandedRenterDropdown,
                onExpandedChange = { expandedRenterDropdown = !expandedRenterDropdown }
            ) {
                OutlinedTextField(
                    value = selectedRenter?.let { "${it.name} (${it.unit})" } ?: "Choose tenant...",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("House Renter") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedRenterDropdown) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                        .testTag("select_renter_dropdown"),
                    shape = RoundedCornerShape(12.dp)
                )

                ExposedDropdownMenu(
                    expanded = expandedRenterDropdown,
                    onDismissRequest = { expandedRenterDropdown = false }
                ) {
                    if (renters.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No active renters found. Please add a renter first.") },
                            onClick = { expandedRenterDropdown = false }
                        )
                    } else {
                        renters.forEach { renter ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(renter.name, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Unit: ${renter.unit} • Phone: ${renter.phone} • Base: ${SmsSenderHelper.formatCurrency(renter.baseRent, profile.currencySymbol)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectRenter(renter)
                                    expandedRenterDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            // Quick Month Selection (Auto-generates all 12 calendar months including February across 10 years)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Select Billing Month (Auto-sets Due Date to next month 10th):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MonthSelectorChipRow(
                    months = RentViewModel.getRecentMonthsList().take(15),
                    selectedMonth = billMonth,
                    onMonthSelected = { selected ->
                        billMonth = selected
                        dueDate = RentViewModel.calculateDefaultDueDate(selected)
                    }
                )
            }

            // Month and Due Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = billMonth,
                    onValueChange = {
                        billMonth = it
                        dueDate = RentViewModel.calculateDefaultDueDate(it)
                    },
                    label = { Text("Billing Month") },
                    placeholder = { Text("e.g. November 2026") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bill_month_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Payment Due Date") },
                    placeholder = { Text("e.g. 10 Nov 2026") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("due_date_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Expense Breakdown Section
            Text(
                text = "2. Monthly Rent & Utility Expenses",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Main Rent
            OutlinedTextField(
                value = mainRentText,
                onValueChange = { mainRentText = it },
                label = { Text("Main House Rent Amount (${profile.currencySymbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("main_rent_input"),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Receipt, contentDescription = null) },
                shape = RoundedCornerShape(12.dp)
            )

            // Electricity Bill + Meter Calculator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = electricityBillText,
                    onValueChange = { electricityBillText = it },
                    label = { Text("Electricity Bill (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("electricity_bill_input"),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.ElectricBolt, contentDescription = null) },
                    trailingIcon = {
                        TextButton(
                            onClick = { showMeterCalculator = !showMeterCalculator },
                            modifier = Modifier.testTag("toggle_meter_calculator")
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showMeterCalculator) "Hide Meter" else "Meter Calc", fontSize = 11.sp)
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )

                AnimatedVisibility(visible = showMeterCalculator) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "⚡ Sub-meter Unit Calculator",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = meterPrevReading,
                                    onValueChange = { meterPrevReading = it },
                                    label = { Text("Prev Reading") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = meterCurrReading,
                                    onValueChange = { meterCurrReading = it },
                                    label = { Text("Curr Reading") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = meterUnitRate,
                                    onValueChange = { meterUnitRate = it },
                                    label = { Text("Rate/Unit") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }

                            Button(
                                onClick = {
                                    val prev = meterPrevReading.toDoubleOrNull() ?: 0.0
                                    val curr = meterCurrReading.toDoubleOrNull() ?: 0.0
                                    val rate = meterUnitRate.toDoubleOrNull() ?: 0.0
                                    val units = if (curr > prev) (curr - prev) else 0.0
                                    val computed = units * rate
                                    electricityBillText = computed.toString()
                                    electricityDetailsText = "$units units ($prev to $curr) @ $rate"
                                    showMeterCalculator = false
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Apply Units")
                            }
                        }
                    }
                }

                if (electricityDetailsText.isNotBlank()) {
                    Text(
                        text = "Calculation note: $electricityDetailsText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            // Gas Bill with presets
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = gasBillText,
                    onValueChange = { gasBillText = it },
                    label = { Text("Gas Bill (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gas_bill_input"),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.LocalGasStation, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = gasBillText == "1080",
                        onClick = { gasBillText = "1080" },
                        label = { Text("৳1,080 (Govt 2-Burner)") }
                    )
                    FilterChip(
                        selected = gasBillText == "975",
                        onClick = { gasBillText = "975" },
                        label = { Text("৳975 (1-Burner)") }
                    )
                    FilterChip(
                        selected = gasBillText == "1250",
                        onClick = { gasBillText = "1250" },
                        label = { Text("৳1,250 (LPG)") }
                    )
                }
            }

            // Water Bill & Service Charge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = waterBillText,
                    onValueChange = { waterBillText = it },
                    label = { Text("Water Bill (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("water_bill_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = serviceChargeText,
                    onValueChange = { serviceChargeText = it },
                    label = { Text("Service / Waste (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("service_charge_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Other Expenses with Description
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = otherExpensesText,
                    onValueChange = { otherExpensesText = it },
                    label = { Text("Other Expenses (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("other_expenses_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = otherDescriptionText,
                    onValueChange = { otherDescriptionText = it },
                    label = { Text("Description") },
                    placeholder = { Text("e.g. Pump repair, Garage") },
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("other_desc_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Previous Arrears & Advance Deduction
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = previousDueText,
                    onValueChange = { previousDueText = it },
                    label = { Text("Previous Due (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("previous_due_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("Advance / Waiver (${profile.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discount_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Extra note
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Special Instructions / Note to Renter") },
                placeholder = { Text("e.g. Please clear dues before the 10th") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bill_notes_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Dynamic Total Payable Card
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("total_payable_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = NavyPrimaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "BILL CALCULATION SUMMARY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal Utilities & Rent:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            SmsSenderHelper.formatCurrency(
                                mainRentVal + gasVal + electricityVal + waterVal + serviceVal + otherVal,
                                profile.currencySymbol
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (prevDueVal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Plus Previous Due:", color = AlertRed, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "+${SmsSenderHelper.formatCurrency(prevDueVal, profile.currencySymbol)}",
                                color = AlertRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (discountVal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Less Advance / Discount:", color = SuccessGreen, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "-${SmsSenderHelper.formatCurrency(discountVal, profile.currencySymbol)}",
                                color = SuccessGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL AMOUNT DUE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = SmsSenderHelper.formatCurrency(totalPayable, profile.currencySymbol),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Save Actions
            val isFormValid = selectedRenter != null && totalPayable > 0

            Button(
                onClick = {
                    selectedRenter?.let { renter ->
                        val bill = MonthlyBill(
                            id = initialBillId ?: 0L,
                            renterId = renter.id,
                            billMonth = billMonth.ifBlank { "Current Month" },
                            dueDate = dueDate,
                            mainRent = mainRentVal,
                            gasBill = gasVal,
                            electricityBill = electricityVal,
                            electricityDetails = electricityDetailsText,
                            waterBill = waterVal,
                            serviceCharge = serviceVal,
                            otherExpenses = otherVal,
                            otherDescription = otherDescriptionText,
                            previousDue = prevDueVal,
                            discount = discountVal,
                            totalAmount = totalPayable,
                            notes = notesText
                        )
                        viewModel.saveBill(bill) { newId ->
                            onBillSaved(newId, true)
                        }
                    }
                },
                enabled = isFormValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_and_send_sms_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save & Send Bill (Internet / SMS)", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    selectedRenter?.let { renter ->
                        val bill = MonthlyBill(
                            id = initialBillId ?: 0L,
                            renterId = renter.id,
                            billMonth = billMonth.ifBlank { "Current Month" },
                            dueDate = dueDate,
                            mainRent = mainRentVal,
                            gasBill = gasVal,
                            electricityBill = electricityVal,
                            electricityDetails = electricityDetailsText,
                            waterBill = waterVal,
                            serviceCharge = serviceVal,
                            otherExpenses = otherVal,
                            otherDescription = otherDescriptionText,
                            previousDue = prevDueVal,
                            discount = discountVal,
                            totalAmount = totalPayable,
                            notes = notesText
                        )
                        viewModel.saveBill(bill) { newId ->
                            onBillSaved(newId, false)
                        }
                    }
                },
                enabled = isFormValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_bill_only_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Bill Record Only")
            }

            if (initialBillId != null && initialBillId > 0L) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_bill_bottom_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = AlertRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete This Bill (1-Click)", color = AlertRed, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm && initialBillId != null && initialBillId > 0L) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Bill Record?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete this monthly bill? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBillById(initialBillId) {
                            showDeleteConfirm = false
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                    modifier = Modifier.testTag("confirm_delete_bill_dialog_button")
                ) {
                    Text("Delete Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
