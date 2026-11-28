package com.example.util

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.data.model.BillWithRenter
import com.example.data.model.LandlordProfile
import com.example.data.model.MonthlyBill
import com.example.data.model.Renter
import java.text.NumberFormat
import java.util.Locale

sealed interface SmsSendResult {
    data class Success(val partsCount: Int) : SmsSendResult
    data class PermissionNeeded(val message: String) : SmsSendResult
    data class Error(val error: String) : SmsSendResult
}

object SmsSenderHelper {

    fun formatCurrency(amount: Double, symbol: String = "৳"): String {
        val format = NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        }
        return "$symbol${format.format(amount)}"
    }

    fun buildBillSmsText(
        bill: MonthlyBill,
        renter: Renter,
        profile: LandlordProfile
    ): String {
        val sym = profile.currencySymbol
        val sb = StringBuilder()

        sb.appendLine(profile.smsHeader.ifBlank { "🏠 RENT & UTILITY BILL" })
        sb.appendLine("Month: ${bill.billMonth}")
        sb.appendLine("Tenant: ${renter.name}")
        sb.appendLine("Unit: ${renter.unit}${if (renter.buildingName.isNotBlank()) " (${renter.buildingName})" else ""}")
        sb.appendLine("---------------------------")
        sb.appendLine("• Main Rent: ${formatCurrency(bill.mainRent, sym)}")

        if (bill.electricityBill > 0) {
            val elecNote = if (bill.electricityDetails.isNotBlank()) " (${bill.electricityDetails})" else ""
            sb.appendLine("• Electricity: ${formatCurrency(bill.electricityBill, sym)}$elecNote")
        }

        if (bill.gasBill > 0) {
            sb.appendLine("• Gas Bill: ${formatCurrency(bill.gasBill, sym)}")
        }

        if (bill.waterBill > 0) {
            sb.appendLine("• Water Bill: ${formatCurrency(bill.waterBill, sym)}")
        }

        if (bill.serviceCharge > 0) {
            sb.appendLine("• Service/Waste: ${formatCurrency(bill.serviceCharge, sym)}")
        }

        if (bill.otherExpenses > 0) {
            val otherDesc = if (bill.otherDescription.isNotBlank()) " (${bill.otherDescription})" else ""
            sb.appendLine("• Other Exp$otherDesc: ${formatCurrency(bill.otherExpenses, sym)}")
        }

        if (bill.previousDue > 0) {
            sb.appendLine("• Previous Arrears: ${formatCurrency(bill.previousDue, sym)}")
        }

        if (bill.discount > 0) {
            sb.appendLine("• Advance/Discount: -${formatCurrency(bill.discount, sym)}")
        }

        sb.appendLine("---------------------------")
        sb.appendLine("TOTAL DUE: ${formatCurrency(bill.totalAmount, sym)}")

        if (bill.dueDate.isNotBlank()) {
            sb.appendLine("Due Date: ${bill.dueDate}")
        }

        if (bill.notes.isNotBlank()) {
            sb.appendLine("Note: ${bill.notes}")
        }

        if (profile.defaultPaymentNote.isNotBlank()) {
            sb.appendLine("Pay info: ${profile.defaultPaymentNote}")
        }

        if (profile.landlordPhone.isNotBlank()) {
            sb.appendLine("Landlord Contact: ${profile.landlordPhone}")
        }

        if (profile.smsFooter.isNotBlank()) {
            sb.appendLine(profile.smsFooter)
        }

        return sb.toString().trim()
    }

    /**
     * Sends SMS directly using device SIM card via SmsManager.
     * Handles multipart message automatically for messages exceeding 160 characters.
     */
    fun sendDirectSms(
        context: Context,
        phoneNumber: String,
        message: String
    ): SmsSendResult {
        // Sanitize phone number (strip whitespace, dashes)
        val cleanPhone = phoneNumber.replace(Regex("[^0-9+]"), "")
        if (cleanPhone.isBlank()) {
            return SmsSendResult.Error("Phone number is invalid or empty")
        }

        // Verify SEND_SMS permission
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            return SmsSendResult.PermissionNeeded("SMS permission is required to send messages via SIM.")
        }

        return try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(
                cleanPhone,
                null,
                parts,
                null,
                null
            )
            SmsSendResult.Success(parts.size)
        } catch (e: SecurityException) {
            SmsSendResult.PermissionNeeded(e.message ?: "Security exception sending SMS")
        } catch (e: Exception) {
            SmsSendResult.Error(e.message ?: "Failed to send SMS via SIM")
        }
    }

    /**
     * Fallback: Opens the device's default SMS app with pre-filled recipient and text.
     */
    fun openInSmsApp(context: Context, phoneNumber: String, message: String): Boolean {
        return try {
            val cleanPhone = phoneNumber.replace(Regex("[^0-9+]"), "")
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(cleanPhone)}")
                putExtra("sms_body", message)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                // Secondary fallback
                val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                    type = "vnd.android-dir/mms-sms"
                    putExtra("address", phoneNumber)
                    putExtra("sms_body", message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                true
            } catch (ex: Exception) {
                Toast.makeText(context, "Could not open messaging app: ${ex.message}", Toast.LENGTH_SHORT).show()
                false
            }
        }
    }

    /**
     * Share full invoice description via WhatsApp, Telegram, or any installed messaging app.
     */
    fun shareText(context: Context, subject: String, message: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Share Bill via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            Toast.makeText(context, "Share error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Copies text to Android clipboard
     */
    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Bill details copied to clipboard!", Toast.LENGTH_SHORT).show()
    }
}
