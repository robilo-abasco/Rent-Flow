package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BillWithRenter
import com.example.data.model.LandlordProfile
import com.example.data.model.Property
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.AmberTertiaryContainer
import com.example.ui.theme.NavyPrimaryContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.util.InternetSmsDispatcher
import com.example.util.SmsSenderHelper

@Composable
fun StatusBadge(status: String, modifier: Modifier = Modifier) {
    val (bgColor, textColor, label) = when (status.uppercase()) {
        "PAID" -> Triple(SuccessGreenBg, SuccessGreen, "PAID")
        "PARTIAL" -> Triple(AmberTertiaryContainer, AmberTertiary, "PARTIALLY PAID")
        "UNPAID" -> Triple(AlertRedBg, AlertRed, "UNPAID")
        "ACTIVE" -> Triple(SuccessGreenBg, SuccessGreen, "ACTIVE")
        "INACTIVE" -> Triple(Color(0xFFE2E8F0), Color(0xFF64748B), "INACTIVE")
        "VACATED" -> Triple(Color(0xFFFEE2E2), Color(0xFFDC2626), "VACATED / LEFT")
        else -> Triple(Color(0xFFE2E8F0), Color(0xFF475569), status)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(textColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.8f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.75f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun MonthSelectorChipRow(
    months: List<String>,
    selectedMonth: String,
    onMonthSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(months) { month ->
            val isSelected = month.equals(selectedMonth, ignoreCase = true)
            FilterChip(
                selected = isSelected,
                onClick = { onMonthSelected(month) },
                label = {
                    Text(
                        text = month,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("month_chip_$month")
            )
        }
    }
}

@Composable
fun PropertyFilterChipRow(
    properties: List<Property>,
    selectedPropertyId: Long?,
    onSelectProperty: (Long?) -> Unit,
    onManagePropertiesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            FilterChip(
                selected = selectedPropertyId == null,
                onClick = { onSelectProperty(null) },
                label = { Text("All Properties") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("property_chip_all")
            )
        }

        items(properties, key = { it.id }) { prop ->
            val isSelected = selectedPropertyId == prop.id
            FilterChip(
                selected = isSelected,
                onClick = { onSelectProperty(prop.id) },
                label = { Text(prop.name) },
                leadingIcon = {
                    Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(14.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("property_chip_${prop.id}")
            )
        }

        item {
            TextButton(
                onClick = onManagePropertiesClick,
                modifier = Modifier.testTag("manage_properties_chip_button")
            ) {
                Text("+ Multi-Property", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SmsPreviewDialog(
    billWithRenter: BillWithRenter,
    profile: LandlordProfile,
    onDismiss: () -> Unit,
    onSendViaInternet: () -> Unit,
    onSendDirectSim: () -> Unit,
    onSendWhatsAppInternet: () -> Unit,
    onOpenInSmsApp: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit
) {
    val bill = billWithRenter.bill
    val renter = billWithRenter.renter
    val messageText = remember(bill, renter, profile) {
        InternetSmsDispatcher.buildInternetMessageText(bill, renter, profile)
    }

    val senderTitle = profile.internetSenderTitle.ifBlank { "House Rent" }
    val senderNo = profile.internetSenderNumber.ifBlank { "HOUSE-RENT-880" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Send Rent Statement",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Internal Sender: $senderTitle ($senderNo)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Direct Internet message uses online dispatch with internal title '$senderTitle' (no SIM card needed).",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Recipient: ${renter.name} (${renter.phone})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Unit: ${renter.unit} • ${bill.billMonth}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = messageText,
                        modifier = Modifier.padding(10.dp),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Option 1: Direct Carrier SMS via SIM (Guaranteed phone SMS inbox delivery)
                Button(
                    onClick = onSendDirectSim,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_send_sms_sim_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send SMS via SIM Card (Direct)", fontWeight = FontWeight.Bold)
                }

                // Option 2: Direct Internet WhatsApp (Zero SIM credit, instant to phone)
                Button(
                    onClick = onSendWhatsAppInternet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_whatsapp_internet_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Icon(Icons.Default.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send via WhatsApp (Free Internet)", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Option 3: Online SMS Gateway (Requires Gateway URL in Settings)
                OutlinedButton(
                    onClick = onSendViaInternet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_send_internet_button")
                ) {
                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send via Online SMS Gateway ($senderTitle)")
                }

                OutlinedButton(
                    onClick = onOpenInSmsApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_in_sms_app_button")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open in Phone Messaging App")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_sms_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_sms_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", fontSize = 12.sp)
                    }
                }
            }
        }
    )
}

@Composable
fun RecordPaymentDialog(
    billWithRenter: BillWithRenter,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmPayment: (isFullyPaid: Boolean, amount: Double, method: String) -> Unit
) {
    val total = billWithRenter.bill.totalAmount
    val alreadyPaid = billWithRenter.bill.paidAmount
    val remainingDue = total - alreadyPaid

    var isFullPayment by remember { mutableStateOf(true) }
    var customAmountText by remember { mutableStateOf(remainingDue.toString()) }
    var selectedMethod by remember { mutableStateOf("Cash") }

    val methods = listOf("Cash", "bKash", "Nagad", "Bank Transfer", "Other")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Record Rent Payment",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${billWithRenter.renter.name} • ${billWithRenter.renter.unit}",
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Total Bill: $currencySymbol$total | Remaining: $currencySymbol$remainingDue",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = isFullPayment,
                        onClick = {
                            isFullPayment = true
                            customAmountText = remainingDue.toString()
                        }
                    )
                    Text("Full Payment ($currencySymbol$remainingDue)", modifier = Modifier.clickable {
                        isFullPayment = true
                        customAmountText = remainingDue.toString()
                    })
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = !isFullPayment,
                        onClick = { isFullPayment = false }
                    )
                    Text("Partial Payment", modifier = Modifier.clickable { isFullPayment = false })
                }

                if (!isFullPayment) {
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = { customAmountText = it },
                        label = { Text("Amount Paid ($currencySymbol)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                Text(
                    text = "Payment Method:",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(methods) { method ->
                        val selected = selectedMethod == method
                        FilterChip(
                            selected = selected,
                            onClick = { selectedMethod = method },
                            label = { Text(method) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = if (isFullPayment) remainingDue else (customAmountText.toDoubleOrNull() ?: 0.0)
                    val totalPaidNow = alreadyPaid + amount
                    val fullyPaid = totalPaidNow >= total
                    onConfirmPayment(fullyPaid, totalPaidNow, selectedMethod)
                },
                modifier = Modifier.testTag("confirm_record_payment_button")
            ) {
                Text("Confirm Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
