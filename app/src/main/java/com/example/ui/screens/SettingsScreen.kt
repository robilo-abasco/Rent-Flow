package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.SwapHoriz
import android.widget.Toast
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.MonthSelectorChipRow
import com.example.util.BackupManager
import com.example.util.PdfReportGenerator
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LandlordProfile
import com.example.data.model.Property
import com.example.ui.theme.AlertRed
import com.example.ui.theme.NavyPrimaryContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.RentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: RentViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val profileState by viewModel.landlordProfile.collectAsState()
    val properties by viewModel.allProperties.collectAsState()
    val allBills by viewModel.allBills.collectAsState()
    val allRenters by viewModel.allRenters.collectAsState()
    val context = LocalContext.current
    var selectedReportMonth by remember { mutableStateOf(RentViewModel.getCurrentMonthString()) }
    var generatedPdfFile by remember { mutableStateOf<File?>(null) }

    // PDF 2-Option States (Yearly & Individual Flat)
    var pdfMode by remember { mutableStateOf("YEARLY") } // "YEARLY" or "FLAT"
    val currentYearStr = remember { SimpleDateFormat("yyyy", Locale.US).format(Date()) }
    val storedYears = remember(allBills) {
        val fromBills = allBills.mapNotNull {
            val parts = it.bill.billMonth.trim().split(" ")
            parts.lastOrNull()?.toIntOrNull()?.toString()
        }.toSet()
        val currYear = currentYearStr.toInt()
        val standard = (currYear downTo (currYear - 9)).map { it.toString() }.toSet()
        (fromBills + standard).sortedDescending()
    }
    var selectedYear by remember { mutableStateOf(currentYearStr) }
    var selectedScopeByMonth by remember { mutableStateOf("FULL_YEAR") } // "FULL_YEAR" or specific month name

    // Individual Flat states
    val availableFlats = remember(allRenters) {
        allRenters.map { it.unit.trim() }.distinct().filter { it.isNotBlank() }
    }
    var selectedFlat by remember { mutableStateOf("") }
    LaunchedEffect(availableFlats) {
        if (selectedFlat.isBlank() && availableFlats.isNotEmpty()) {
            selectedFlat = availableFlats.first()
        }
    }
    var timelineStartYear by remember { mutableStateOf("2024") }
    var timelineEndYear by remember { mutableStateOf(currentYearStr) }

    // Google Account / Drive restore launcher
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val json = stream.bufferedReader().use { it.readText() }
                    viewModel.restoreFromBackupJson(
                        jsonString = json,
                        onSuccess = {
                            Toast.makeText(context, "All properties, tenants and rental history restored successfully!", Toast.LENGTH_LONG).show()
                        },
                        onError = { err ->
                            Toast.makeText(context, "Restore Error: $err", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error reading backup file: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    var landlordName by remember { mutableStateOf(profileState.landlordName) }
    var landlordPhone by remember { mutableStateOf(profileState.landlordPhone) }
    var defaultBuildingName by remember { mutableStateOf(profileState.buildingName) }
    var currencySymbol by remember { mutableStateOf(profileState.currencySymbol) }
    var defaultPaymentNote by remember { mutableStateOf(profileState.defaultPaymentNote) }
    var smsHeader by remember { mutableStateOf(profileState.smsHeader) }
    var smsFooter by remember { mutableStateOf(profileState.smsFooter) }

    // Internet messaging states
    var internetSenderTitle by remember { mutableStateOf(profileState.internetSenderTitle) }
    var internetSenderNumber by remember { mutableStateOf(profileState.internetSenderNumber) }
    var internetGatewayUrl by remember { mutableStateOf(profileState.internetGatewayUrl) }
    var internetApiKey by remember { mutableStateOf(profileState.internetApiKey) }
    var preferredSendMethod by remember { mutableStateOf(profileState.preferredSendMethod) }

    // Dialog for adding/editing property
    var showPropertyDialog by remember { mutableStateOf(false) }
    var propertyToEdit by remember { mutableStateOf<Property?>(null) }
    var propNameInput by remember { mutableStateOf("") }
    var propAddressInput by remember { mutableStateOf("") }
    var propUnitsInput by remember { mutableStateOf("") }
    var propDescInput by remember { mutableStateOf("") }

    LaunchedEffect(profileState) {
        landlordName = profileState.landlordName
        landlordPhone = profileState.landlordPhone
        defaultBuildingName = profileState.buildingName
        currencySymbol = profileState.currencySymbol
        defaultPaymentNote = profileState.defaultPaymentNote
        smsHeader = profileState.smsHeader
        smsFooter = profileState.smsFooter
        internetSenderTitle = profileState.internetSenderTitle
        internetSenderNumber = profileState.internetSenderNumber
        internetGatewayUrl = profileState.internetGatewayUrl
        internetApiKey = profileState.internetApiKey
        preferredSendMethod = profileState.preferredSendMethod
    }

    val currencyOptions = listOf("৳", "$", "₹", "€", "£")

    fun openAddProperty() {
        propertyToEdit = null
        propNameInput = ""
        propAddressInput = ""
        propUnitsInput = ""
        propDescInput = ""
        showPropertyDialog = true
    }

    fun openEditProperty(prop: Property) {
        propertyToEdit = prop
        propNameInput = prop.name
        propAddressInput = prop.address
        propUnitsInput = if (prop.totalUnits > 0) prop.totalUnits.toString() else ""
        propDescInput = prop.description
        showPropertyDialog = true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Landlord Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            // 1. SECTION: Multi-Property Management (requested by user)
            ElevatedCard(
                modifier = Modifier.fillMaxWidth().testTag("multi_properties_section_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Multi-Property Portfolio",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${properties.size} properties configured",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = { openAddProperty() },
                            modifier = Modifier.testTag("add_property_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Property")
                        }
                    }

                    Text(
                        text = "Add and manage multiple buildings, houses, and apartments under your landlord account. Each renter can be assigned to their specific property.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Property Cards List
                    properties.forEach { prop ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = prop.name,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (prop.isDefault) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "Primary",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (prop.address.isNotBlank()) {
                                        Text(
                                            text = prop.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (prop.totalUnits > 0) {
                                        Text(
                                            text = "${prop.totalUnits} Units / Flats",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Row {
                                    IconButton(onClick = { openEditProperty(prop) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Property", modifier = Modifier.size(18.dp))
                                    }
                                    if (properties.size > 1) {
                                        IconButton(onClick = { viewModel.deleteProperty(prop) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Property", tint = AlertRed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. SECTION: Internet Messaging & Internal Sender (requested: "House Rent" internal number)
            ElevatedCard(
                modifier = Modifier.fillMaxWidth().testTag("internet_messaging_settings_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Direct Internet Messaging",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Send statements over Internet with 'House Rent' sender ID",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavyPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "🌐 SIM-Free Internet Delivery",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Uses your device's WiFi or mobile data connection to dispatch bills directly to renters. Messages show the internal sender title '$internetSenderTitle' without consuming mobile carrier SIM balance.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Internal Sender Title
                    OutlinedTextField(
                        value = internetSenderTitle,
                        onValueChange = { internetSenderTitle = it },
                        label = { Text("Internal Sender Title *") },
                        placeholder = { Text("House Rent") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("internet_sender_title_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Internal Virtual Number
                    OutlinedTextField(
                        value = internetSenderNumber,
                        onValueChange = { internetSenderNumber = it },
                        label = { Text("Internal Virtual Number / Sender ID") },
                        placeholder = { Text("HOUSE-RENT-880") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("internet_sender_number_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Preferred default method
                    Text(
                        text = "Default Send Method:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilterChip(
                            selected = preferredSendMethod == "INTERNET",
                            onClick = { preferredSendMethod = "INTERNET" },
                            label = { Text("Direct Internet (House Rent)") },
                            leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )

                        FilterChip(
                            selected = preferredSendMethod == "SIM",
                            onClick = { preferredSendMethod = "SIM" },
                            label = { Text("Device SIM Card") },
                            leadingIcon = { Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    // Optional Custom Gateway URL
                    OutlinedTextField(
                        value = internetGatewayUrl,
                        onValueChange = { internetGatewayUrl = it },
                        label = { Text("Online SMS Gateway URL (Optional)") },
                        placeholder = { Text("https://api.your-sms-gateway.com/send") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("internet_gateway_url_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // 3. SECTION: General Landlord & Currency Details
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Landlord Contact & Profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = landlordName,
                        onValueChange = { landlordName = it },
                        label = { Text("Landlord / Owner Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_landlord_name_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = landlordPhone,
                        onValueChange = { landlordPhone = it },
                        label = { Text("Landlord Phone Number (Included in bill)") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_landlord_phone_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Text(
                        text = "Currency Symbol",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        currencyOptions.forEach { sym ->
                            FilterChip(
                                selected = currencySymbol == sym,
                                onClick = { currencySymbol = sym },
                                label = { Text(sym, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = defaultPaymentNote,
                        onValueChange = { defaultPaymentNote = it },
                        label = { Text("Payment Instructions in Messages") },
                        placeholder = { Text("e.g. Pay via bKash 017xxxxxxxx or Bank A/C") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_payment_note_input"),
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = smsHeader,
                        onValueChange = { smsHeader = it },
                        label = { Text("Bill Header Title") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sms_header_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = smsFooter,
                        onValueChange = { smsFooter = it },
                        label = { Text("Bill Footer Note") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sms_footer_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Save Settings Button
            Button(
                onClick = {
                    val updated = profileState.copy(
                        landlordName = landlordName.trim(),
                        landlordPhone = landlordPhone.trim(),
                        buildingName = defaultBuildingName.trim(),
                        currencySymbol = currencySymbol.trim().ifBlank { "৳" },
                        defaultPaymentNote = defaultPaymentNote.trim(),
                        smsHeader = smsHeader.trim(),
                        smsFooter = smsFooter.trim(),
                        internetSenderTitle = internetSenderTitle.trim().ifBlank { "House Rent" },
                        internetSenderNumber = internetSenderNumber.trim().ifBlank { "HOUSE-RENT-880" },
                        internetGatewayUrl = internetGatewayUrl.trim(),
                        internetApiKey = internetApiKey.trim(),
                        preferredSendMethod = preferredSendMethod
                    )
                    viewModel.updateLandlordProfile(updated)
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save All Settings", fontWeight = FontWeight.Bold)
            }

            // 4. SECTION: Statement & Report PDF Generator (Requested by user: 2 options - Yearly and Flat Individual)
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_report_section_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Rental Activity Reports (PDF)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Export formal A4 statements for print, tax or audit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Report Type Selector Tabs: Yearly vs Individual Flat
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = pdfMode == "YEARLY",
                            onClick = { pdfMode = "YEARLY" },
                            label = { Text("1. Yearly Statement") },
                            leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("tab_yearly_pdf")
                        )
                        FilterChip(
                            selected = pdfMode == "FLAT",
                            onClick = { pdfMode = "FLAT" },
                            label = { Text("2. Flat Individual") },
                            leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("tab_flat_pdf")
                        )
                    }

                    if (pdfMode == "YEARLY") {
                        // --- OPTION 1: YEARLY STATEMENT ---
                        Text(
                            text = "Choose Stored Rental Year:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(storedYears) { yr ->
                                FilterChip(
                                    selected = selectedYear == yr,
                                    onClick = { selectedYear = yr },
                                    label = { Text(yr, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        Text(
                            text = "Select Scope for Year $selectedYear:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Full Year vs Individual Month Chips
                        val monthNames = listOf(
                            "January", "February", "March", "April", "May", "June",
                            "July", "August", "September", "October", "November", "December"
                        )

                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedScopeByMonth == "FULL_YEAR",
                                    onClick = { selectedScopeByMonth = "FULL_YEAR" },
                                    label = { Text("⭐ Full Year $selectedYear Report", fontWeight = FontWeight.Bold) },
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                            items(monthNames) { m ->
                                FilterChip(
                                    selected = selectedScopeByMonth == m,
                                    onClick = { selectedScopeByMonth = m },
                                    label = { Text(m) }
                                )
                            }
                        }

                        val yearBills = allBills.filter { it.bill.billMonth.endsWith(selectedYear) }
                        val activeScopeBills = if (selectedScopeByMonth == "FULL_YEAR") {
                            yearBills
                        } else {
                            yearBills.filter { it.bill.billMonth.startsWith(selectedScopeByMonth, ignoreCase = true) }
                        }
                        val totalExp = activeScopeBills.sumOf { it.bill.totalAmount }
                        val totalCol = activeScopeBills.sumOf { it.bill.paidAmount }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (selectedScopeByMonth == "FULL_YEAR") "Full Year $selectedYear Financial Statement" else "$selectedScopeByMonth $selectedYear Statement",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${activeScopeBills.size} statements recorded • Collected: ${profileState.currencySymbol}${totalCol.toInt()} / ${profileState.currencySymbol}${totalExp.toInt()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    try {
                                        val file = if (selectedScopeByMonth == "FULL_YEAR") {
                                            PdfReportGenerator.generateFullYearReportPdf(
                                                context = context,
                                                year = selectedYear,
                                                bills = allBills,
                                                profile = profileState
                                            )
                                        } else {
                                            PdfReportGenerator.generateMonthlyReportPdf(
                                                context = context,
                                                month = "$selectedScopeByMonth $selectedYear",
                                                bills = activeScopeBills,
                                                profile = profileState
                                            )
                                        }
                                        generatedPdfFile = file
                                        PdfReportGenerator.sharePdf(context, file, if (selectedScopeByMonth == "FULL_YEAR") "Year_$selectedYear" else "$selectedScopeByMonth $selectedYear")
                                        Toast.makeText(context, "PDF Report generated!", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error generating PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("generate_yearly_pdf_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share PDF", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    try {
                                        val file = if (selectedScopeByMonth == "FULL_YEAR") {
                                            PdfReportGenerator.generateFullYearReportPdf(
                                                context = context,
                                                year = selectedYear,
                                                bills = allBills,
                                                profile = profileState
                                            )
                                        } else {
                                            PdfReportGenerator.generateMonthlyReportPdf(
                                                context = context,
                                                month = "$selectedScopeByMonth $selectedYear",
                                                bills = activeScopeBills,
                                                profile = profileState
                                            )
                                        }
                                        generatedPdfFile = file
                                        PdfReportGenerator.viewPdf(context, file)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error opening PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("open_yearly_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open PDF", fontSize = 13.sp)
                            }
                        }

                    } else {
                        // --- OPTION 2: INDIVIDUAL FLAT TIMELINE STATEMENT ---
                        Text(
                            text = "Choose Flat / Unit (from any property):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (availableFlats.isEmpty()) {
                            Text(
                                "No registered flats found. Please register tenants first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(availableFlats) { flat ->
                                    val flatTenants = allRenters.filter { it.unit.trim().equals(flat, ignoreCase = true) }
                                    val currentTenant = flatTenants.firstOrNull { it.isActive }
                                    val bld = flatTenants.firstOrNull()?.buildingName?.ifBlank { "" } ?: ""
                                    FilterChip(
                                        selected = selectedFlat.equals(flat, ignoreCase = true),
                                        onClick = { selectedFlat = flat },
                                        label = {
                                            Column {
                                                Text(flat, fontWeight = FontWeight.Bold)
                                                if (bld.isNotBlank()) {
                                                    Text(bld, fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // Timeline Range Selector
                        Text(
                            text = "Select Timeline Range:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = timelineStartYear == (currentYearStr.toInt() - 1).toString(),
                                onClick = {
                                    timelineStartYear = (currentYearStr.toInt() - 1).toString()
                                    timelineEndYear = currentYearStr
                                },
                                label = { Text("Past 1 Year") }
                            )
                            FilterChip(
                                selected = timelineStartYear == (currentYearStr.toInt() - 3).toString(),
                                onClick = {
                                    timelineStartYear = (currentYearStr.toInt() - 3).toString()
                                    timelineEndYear = currentYearStr
                                },
                                label = { Text("Past 3 Years") }
                            )
                            FilterChip(
                                selected = timelineStartYear == (currentYearStr.toInt() - 9).toString(),
                                onClick = {
                                    timelineStartYear = (currentYearStr.toInt() - 9).toString()
                                    timelineEndYear = currentYearStr
                                },
                                label = { Text("All Time") }
                            )
                        }

                        // Selected Flat Details & Tenant Transition Preview
                        val flatTenants = remember(selectedFlat, allRenters) {
                            allRenters.filter { it.unit.trim().equals(selectedFlat.trim(), ignoreCase = true) }
                                .sortedBy { it.createdAt }
                        }
                        val flatBills = remember(selectedFlat, allBills) {
                            allBills.filter { it.renter.unit.trim().equals(selectedFlat.trim(), ignoreCase = true) }
                                .sortedBy { it.bill.createdAt }
                        }
                        val flatPropName = flatTenants.firstOrNull()?.buildingName?.ifBlank { profileState.buildingName } ?: profileState.buildingName

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Flat: $selectedFlat • $flatPropName",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Timeline: $timelineStartYear to $timelineEndYear (${flatBills.size} billing statements recorded)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (flatTenants.size > 1 || flatTenants.any { !it.isActive }) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = AlertRed, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    "Tenant Transition in Timeline Detected",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                            val prev = flatTenants.firstOrNull { !it.isActive }
                                            val curr = flatTenants.firstOrNull { it.isActive }
                                            if (prev != null && curr != null) {
                                                Text(
                                                    "Past Tenant: ${prev.name} (Vacated ${prev.leaveDate.ifBlank { "Recorded" }}) → New Tenant: ${curr.name} (Started ${curr.startDate.ifBlank { "Recorded" }}). Both preserved in PDF.",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            } else {
                                                Text(
                                                    "${flatTenants.size} tenant registrations recorded for this flat. Past rental history intact.",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val t = flatTenants.firstOrNull()
                                    if (t != null) {
                                        Text(
                                            "Current Tenant: ${t.name} (Phone: ${t.phone})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    try {
                                        val file = PdfReportGenerator.generateFlatTimelineReportPdf(
                                            context = context,
                                            unitName = selectedFlat,
                                            propertyName = flatPropName,
                                            timelineFrom = "January $timelineStartYear",
                                            timelineTo = "December $timelineEndYear",
                                            tenants = flatTenants,
                                            bills = flatBills,
                                            profile = profileState
                                        )
                                        generatedPdfFile = file
                                        PdfReportGenerator.sharePdf(context, file, "Flat_${selectedFlat}")
                                        Toast.makeText(context, "Flat Report generated for $selectedFlat!", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error generating Flat PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("generate_flat_pdf_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Flat PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    try {
                                        val file = PdfReportGenerator.generateFlatTimelineReportPdf(
                                            context = context,
                                            unitName = selectedFlat,
                                            propertyName = flatPropName,
                                            timelineFrom = "January $timelineStartYear",
                                            timelineTo = "December $timelineEndYear",
                                            tenants = flatTenants,
                                            bills = flatBills,
                                            profile = profileState
                                        )
                                        generatedPdfFile = file
                                        PdfReportGenerator.viewPdf(context, file)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Error opening Flat PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("open_flat_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Flat PDF", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. SECTION: Google Account & Cloud Data Backup / Restore (Requested by user)
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("google_account_backup_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Google Account & Cloud Backup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Save & download all past data when connecting old account",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "🔒 10-Year Safe Data Vault",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Back up all your properties, active and past vacated tenants, and up to 10 years of monthly billing statements to your Google Drive or Google Account. When you switch devices or reconnect your old account, tap Restore to download everything back in seconds.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Backup Statistics Summary
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Tenants Protected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text("${allRenters.size} Total (${allRenters.count { it.isActive }} Active, ${allRenters.count { !it.isActive }} Vacated)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Column {
                            Text("Statements Saved", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text("${allBills.size} Monthly Bills", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Column {
                            Text("Properties", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text("${properties.size} House/Bld", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    BackupManager.exportAndShareBackupFile(
                                        context = context,
                                        profile = profileState,
                                        properties = properties,
                                        renters = allRenters,
                                        bills = allBills.map { it.bill }
                                    )
                                    Toast.makeText(context, "Backup file created! Choose Google Drive to save.", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Backup Error: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("backup_to_drive_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup to Drive", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                restoreLauncher.launch("*/*")
                            },
                            modifier = Modifier.weight(1f).testTag("restore_from_drive_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore / Download", fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. SECTION: Dedicated Tribute Footer Card (requested by user: "at the end of the setting write Maruf Hasan Rohan")
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("maruf_hasan_rohan_footer_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = NavyPrimaryContainer
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Maruf Hasan Rohan",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "RentFlow • Multi-Property House Rent System",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        text = "Built with Internet & SIM messaging dispatch for seamless house rent administration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    // Add / Edit Property Dialog
    if (showPropertyDialog) {
        AlertDialog(
            onDismissRequest = { showPropertyDialog = false },
            title = {
                Text(
                    text = if (propertyToEdit != null) "Edit Property" else "Add New Property",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = propNameInput,
                        onValueChange = { propNameInput = it },
                        label = { Text("Property / House Name *") },
                        placeholder = { Text("e.g. Green Valley Villa, Rose Haven") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("prop_name_input")
                    )

                    OutlinedTextField(
                        value = propAddressInput,
                        onValueChange = { propAddressInput = it },
                        label = { Text("Property Address") },
                        placeholder = { Text("e.g. Road 4, House 12, Mirpur") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("prop_address_input")
                    )

                    OutlinedTextField(
                        value = propUnitsInput,
                        onValueChange = { propUnitsInput = it },
                        label = { Text("Total Number of Units / Flats") },
                        placeholder = { Text("e.g. 6") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("prop_units_input")
                    )

                    OutlinedTextField(
                        value = propDescInput,
                        onValueChange = { propDescInput = it },
                        label = { Text("Description / Notes") },
                        placeholder = { Text("e.g. Commercial + residential") },
                        modifier = Modifier.fillMaxWidth().testTag("prop_desc_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (propNameInput.isNotBlank()) {
                            val newProp = Property(
                                id = propertyToEdit?.id ?: 0L,
                                name = propNameInput.trim(),
                                address = propAddressInput.trim(),
                                totalUnits = propUnitsInput.toIntOrNull() ?: 0,
                                description = propDescInput.trim(),
                                isDefault = propertyToEdit?.isDefault ?: (properties.isEmpty())
                            )
                            viewModel.saveProperty(newProp)
                            showPropertyDialog = false
                        }
                    },
                    enabled = propNameInput.isNotBlank(),
                    modifier = Modifier.testTag("save_property_confirm_button")
                ) {
                    Text("Save Property")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPropertyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
