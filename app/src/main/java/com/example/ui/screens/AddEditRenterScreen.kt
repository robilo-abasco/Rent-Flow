package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Renter
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.viewmodel.RentViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditRenterScreen(
    viewModel: RentViewModel,
    renterId: Long? = null,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val profile by viewModel.landlordProfile.collectAsState()
    val renters by viewModel.allRenters.collectAsState()
    val properties by viewModel.allProperties.collectAsState()
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var buildingName by remember { mutableStateOf(profile.buildingName) }
    var selectedPropertyId by remember { mutableStateOf<Long?>(null) }
    var baseRentText by remember { mutableStateOf("") }
    var advanceDepositText by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())) }
    var emergencyContact by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }
    var leaveDate by remember { mutableStateOf("") }
    var existingRenter by remember { mutableStateOf<Renter?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showVacateConfirm by remember { mutableStateOf(false) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        try {
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val numIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    if (numIndex != -1) {
                        val rawNumber = cursor.getString(numIndex) ?: ""
                        phone = rawNumber.replace(" ", "").replace("-", "")
                    }
                    if (nameIndex != -1) {
                        val contactName = cursor.getString(nameIndex) ?: ""
                        if (name.isBlank() && contactName.isNotBlank()) {
                            name = contactName
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Safely ignored
        }
    }

    LaunchedEffect(renterId, renters, properties) {
        if (renterId != null && renterId > 0L) {
            val r = renters.find { it.id == renterId }
            if (r != null) {
                existingRenter = r
                name = r.name
                phone = r.phone
                unit = r.unit
                buildingName = r.buildingName
                selectedPropertyId = r.propertyId
                baseRentText = if (r.baseRent > 0) r.baseRent.toString() else ""
                advanceDepositText = if (r.advanceDeposit > 0) r.advanceDeposit.toString() else ""
                startDate = r.startDate
                emergencyContact = r.emergencyContact
                notes = r.notes
                isActive = r.isActive
                leaveDate = r.leaveDate
            }
        } else if (selectedPropertyId == null && properties.isNotEmpty()) {
            val defaultProp = properties.find { it.isDefault } ?: properties.first()
            selectedPropertyId = defaultProp.id
            buildingName = defaultProp.name
        }
    }

    // Flat conflict detection: check if another active tenant already occupies this unit
    val conflictingTenant = remember(unit, selectedPropertyId, renters, existingRenter, isActive) {
        val trimmed = unit.trim()
        if (trimmed.isBlank() || !isActive) null else {
            renters.find { other ->
                other.id != (existingRenter?.id ?: 0L) &&
                other.isActive &&
                (selectedPropertyId == null || other.propertyId == null || other.propertyId == selectedPropertyId) &&
                other.unit.trim().equals(trimmed, ignoreCase = true)
            }
        }
    }
    val isUnitConflict = conflictingTenant != null

    val isFormValid = name.isNotBlank() && phone.isNotBlank() && unit.isNotBlank() && !isUnitConflict

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingRenter != null) "Edit Tenant Information" else "Register New House Renter",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("add_renter_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (existingRenter != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_renter_action_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AlertRed)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Tenant & Unit Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Tenant Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tenant Full Name *") },
                placeholder = { Text("e.g. Rafiqul Islam / John Doe") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renter_name_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Tenant Mobile Phone with Contact Book Import
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Mobile Phone Number * (For Internet & SMS)") },
                placeholder = { Text("e.g. 01712345678 or +88017...") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val pickIntent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                            contactPickerLauncher.launch(pickIntent)
                        },
                        modifier = Modifier.testTag("import_contact_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContactPhone,
                            contentDescription = "Import from Contacts",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renter_phone_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedButton(
                onClick = {
                    val pickIntent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                    contactPickerLauncher.launch(pickIntent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_contact_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.ContactPhone, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import from Phone Contacts Book", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            // Property Selection (from Multi-Properties portfolio)
            if (properties.isNotEmpty()) {
                Text(
                    text = "Select Property:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(properties, key = { it.id }) { prop ->
                        val isSelected = selectedPropertyId == prop.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPropertyId = prop.id
                                buildingName = prop.name
                            },
                            label = { Text(prop.name) },
                            leadingIcon = { Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // Unit conflict alert banner if booked
            if (isUnitConflict) {
                Surface(
                    color = AlertRedBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("unit_conflict_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = AlertRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Flat '${conflictingTenant?.unit}' is ALREADY BOOKED by active tenant '${conflictingTenant?.name}'! To register this flat, mark the existing tenant as Vacated/Left first.",
                            color = AlertRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Flat/Unit & Building
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Flat / Unit / Room *") },
                    placeholder = { Text("e.g. Flat 4B") },
                    leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                    isError = isUnitConflict,
                    supportingText = {
                        if (isUnitConflict) {
                            Text(
                                "Already booked by ${conflictingTenant?.name}",
                                color = AlertRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("renter_unit_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = buildingName,
                    onValueChange = { buildingName = it },
                    label = { Text("Property / House") },
                    placeholder = { Text("e.g. Rose Haven") },
                    leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("renter_building_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Text(
                text = "Rental Terms & Security",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )

            // Base Monthly Rent & Advance Deposit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = baseRentText,
                    onValueChange = { baseRentText = it },
                    label = { Text("Monthly Base Rent (${profile.currencySymbol})") },
                    placeholder = { Text("e.g. 18000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("renter_base_rent_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = advanceDepositText,
                    onValueChange = { advanceDepositText = it },
                    label = { Text("Advance Deposit (${profile.currencySymbol})") },
                    placeholder = { Text("e.g. 36000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("renter_advance_deposit_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Move-in Start Date & Emergency Contact
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Rent Agreement Start Date") },
                    placeholder = { Text("e.g. 01 Jan 2026") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("renter_start_date_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text("Emergency Contact") },
                    placeholder = { Text("Name / Phone") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("renter_emergency_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Additional Information / Notes") },
                placeholder = { Text("e.g. NID number, family members, parking slot...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renter_notes_input"),
                maxLines = 3,
                shape = RoundedCornerShape(12.dp)
            )

            // Tenant Occupancy Status & Vacate / Leave Options
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tenant_occupancy_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (isActive) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isActive) "Current Occupant (Flat Booked)" else "Vacated / Tenant Left (Flat Free)",
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) MaterialTheme.colorScheme.primary else AlertRed
                            )
                            Text(
                                text = if (isActive)
                                    "Flat ${unit.ifBlank { "Unit" }} is currently occupied. Toggle off when tenant moves out to free the flat."
                                else
                                    "Flat ${unit.ifBlank { "Unit" }} is FREE for new tenant. 100% of past rental history remains intact!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { checked ->
                                isActive = checked
                                if (!checked && leaveDate.isBlank()) {
                                    leaveDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
                                }
                            },
                            modifier = Modifier.testTag("renter_active_switch")
                        )
                    }

                    if (!isActive) {
                        OutlinedTextField(
                            value = leaveDate,
                            onValueChange = { leaveDate = it },
                            label = { Text("Move-out / Leave Date") },
                            placeholder = { Text("e.g. 31 Oct 2026") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("renter_leave_date_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Save Button
            Button(
                onClick = {
                    val finalLeaveDate = if (!isActive) {
                        leaveDate.ifBlank { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()) }
                    } else ""

                    val renter = Renter(
                        id = existingRenter?.id ?: 0L,
                        name = name.trim(),
                        phone = phone.trim(),
                        unit = unit.trim(),
                        buildingName = buildingName.trim(),
                        propertyId = selectedPropertyId,
                        baseRent = baseRentText.toDoubleOrNull() ?: 0.0,
                        advanceDeposit = advanceDepositText.toDoubleOrNull() ?: 0.0,
                        startDate = startDate.trim(),
                        emergencyContact = emergencyContact.trim(),
                        notes = notes.trim(),
                        isActive = isActive,
                        leaveDate = finalLeaveDate
                    )
                    viewModel.saveRenter(renter) {
                        onNavigateBack()
                    }
                },
                enabled = isFormValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_renter_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (existingRenter != null) "Update Tenant Information" else "Register Tenant & Save",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    if (showDeleteConfirm && existingRenter != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Tenant Moving Out / Leaving?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "To make Flat '${existingRenter?.unit}' available for a new tenant while keeping all past rental statements & payment history 100% intact, choose 'Vacate Flat'.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• Vacate Flat (Recommended): Frees up flat '${existingRenter?.unit}', preserves 5+ years of rent history.\n• Delete Everything: Completely removes tenant and wipes all past bills.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val today = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
                        existingRenter?.let {
                            viewModel.vacateRenter(it, today) {
                                showDeleteConfirm = false
                                onNavigateBack()
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_vacate_renter_button")
                ) {
                    Text("Vacate Flat (Keep History)")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            existingRenter?.let { viewModel.deleteRenter(it) }
                            showDeleteConfirm = false
                            onNavigateBack()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = AlertRed),
                        modifier = Modifier.testTag("confirm_delete_renter_button")
                    ) {
                        Text("Delete All")
                    }
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}
