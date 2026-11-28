package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.BillWithRenter
import com.example.data.model.LandlordProfile
import com.example.data.model.MonthlyBill
import com.example.data.model.Renter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface InternetDispatchResult {
    data class Success(val senderName: String, val senderNumber: String, val method: String) : InternetDispatchResult
    data class GatewayNotConfigured(val message: String) : InternetDispatchResult
    data class Error(val message: String) : InternetDispatchResult
}

object InternetSmsDispatcher {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Builds the message formatted specifically with the "House Rent" official header.
     */
    fun buildInternetMessageText(
        bill: MonthlyBill,
        renter: Renter,
        profile: LandlordProfile
    ): String {
        val sym = profile.currencySymbol
        val senderTitle = profile.internetSenderTitle.ifBlank { "House Rent" }
        val senderNo = profile.internetSenderNumber.ifBlank { "HOUSE-RENT-880" }

        val sb = StringBuilder()
        sb.appendLine("🏢 [${senderTitle.uppercase()}] - OFFICIAL RENT STATEMENT")
        sb.appendLine("Sender: $senderTitle ($senderNo - Internet Dispatch)")
        sb.appendLine("Month: ${bill.billMonth}")
        sb.appendLine("Tenant: ${renter.name} (${renter.phone})")
        sb.appendLine("Unit: ${renter.unit}${if (renter.buildingName.isNotBlank()) " | Property: ${renter.buildingName}" else ""}")
        sb.appendLine("---------------------------------------")
        sb.appendLine("• Main House Rent: ${SmsSenderHelper.formatCurrency(bill.mainRent, sym)}")

        if (bill.electricityBill > 0) {
            val elecNote = if (bill.electricityDetails.isNotBlank()) " (${bill.electricityDetails})" else ""
            sb.appendLine("• Electricity: ${SmsSenderHelper.formatCurrency(bill.electricityBill, sym)}$elecNote")
        }

        if (bill.gasBill > 0) {
            sb.appendLine("• Gas Bill: ${SmsSenderHelper.formatCurrency(bill.gasBill, sym)}")
        }

        if (bill.waterBill > 0) {
            sb.appendLine("• Water Bill: ${SmsSenderHelper.formatCurrency(bill.waterBill, sym)}")
        }

        if (bill.serviceCharge > 0) {
            sb.appendLine("• Service / Waste: ${SmsSenderHelper.formatCurrency(bill.serviceCharge, sym)}")
        }

        if (bill.otherExpenses > 0) {
            val otherDesc = if (bill.otherDescription.isNotBlank()) " (${bill.otherDescription})" else ""
            sb.appendLine("• Other Exp$otherDesc: ${SmsSenderHelper.formatCurrency(bill.otherExpenses, sym)}")
        }

        if (bill.previousDue > 0) {
            sb.appendLine("• Previous Arrears: ${SmsSenderHelper.formatCurrency(bill.previousDue, sym)}")
        }

        if (bill.discount > 0) {
            sb.appendLine("• Advance / Waiver: -${SmsSenderHelper.formatCurrency(bill.discount, sym)}")
        }

        sb.appendLine("---------------------------------------")
        sb.appendLine("TOTAL DUE: ${SmsSenderHelper.formatCurrency(bill.totalAmount, sym)}")

        if (bill.dueDate.isNotBlank()) {
            sb.appendLine("Due Date: ${bill.dueDate}")
        }

        if (bill.notes.isNotBlank()) {
            sb.appendLine("Note: ${bill.notes}")
        }

        if (profile.defaultPaymentNote.isNotBlank()) {
            sb.appendLine("Payment: ${profile.defaultPaymentNote}")
        }

        sb.appendLine("---------------------------------------")
        sb.appendLine("Sent from House Rent Management System")

        return sb.toString().trim()
    }

    /**
     * Dispatches message via Internet directly.
     * If an Online SMS Gateway is configured (e.g. Greenweb, Twilio, Infobip), it sends the HTTP POST to telecom servers.
     * If no gateway is configured, informs the user so they can either use WhatsApp (Internet) or SIM SMS!
     */
    suspend fun sendViaInternet(
        bill: MonthlyBill,
        renter: Renter,
        profile: LandlordProfile
    ): InternetDispatchResult = withContext(Dispatchers.IO) {
        val senderTitle = profile.internetSenderTitle.ifBlank { "House Rent" }
        val senderNo = profile.internetSenderNumber.ifBlank { "HOUSE-RENT-880" }
        val message = buildInternetMessageText(bill, renter, profile)

        val gatewayUrl = profile.internetGatewayUrl.trim()

        if (gatewayUrl.isBlank()) {
            // Telecom networks do not accept unrouted anonymous internet packets without an SMS Gateway API
            return@withContext InternetDispatchResult.GatewayNotConfigured(
                "To deliver directly to a phone's SMS inbox via Internet without a SIM card, an Online SMS Gateway API URL is needed (configure in Settings). Alternatively, tap 'Send via WhatsApp (Free Internet)' or 'Send SMS via SIM Card'!"
            )
        }

        try {
            val json = JSONObject().apply {
                put("sender_name", senderTitle)
                put("sender_number", senderNo)
                put("recipient_phone", renter.phone)
                put("recipient_name", renter.name)
                put("unit", renter.unit)
                put("total_amount", bill.totalAmount)
                put("message", message)
                put("timestamp", System.currentTimeMillis())
            }

            val requestBuilder = Request.Builder()
                .url(gatewayUrl)
                .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))

            if (profile.internetApiKey.isNotBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer ${profile.internetApiKey}")
                requestBuilder.addHeader("X-API-Key", profile.internetApiKey)
            }

            val response = httpClient.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful) {
                return@withContext InternetDispatchResult.Success(
                    senderName = senderTitle,
                    senderNumber = senderNo,
                    method = "Online Gateway API (${response.code})"
                )
            } else {
                return@withContext InternetDispatchResult.Error(
                    "SMS Gateway returned HTTP ${response.code}: ${response.message}"
                )
            }
        } catch (e: Exception) {
            return@withContext InternetDispatchResult.Error(
                "Network error connecting to SMS Gateway: ${e.message}"
            )
        }
    }

    /**
     * Internet WhatsApp Web direct delivery (zero SIM SMS credit consumed)
     */
    fun openInternetWhatsApp(
        context: Context,
        phoneNumber: String,
        message: String
    ) {
        try {
            var cleanPhone = phoneNumber.replace(Regex("[^0-9]"), "")
            // Normalize BD local numbers (e.g., 017... -> 88017...)
            if (cleanPhone.startsWith("01") && cleanPhone.length == 11) {
                cleanPhone = "88$cleanPhone"
            }
            val url = "https://api.whatsapp.com/send?phone=$cleanPhone&text=${Uri.encode(message)}"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            SmsSenderHelper.shareText(context, "House Rent Statement", message)
        }
    }
}
