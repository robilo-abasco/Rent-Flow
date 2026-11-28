package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "landlord_profile")
data class LandlordProfile(
    @PrimaryKey
    val id: Int = 1,
    val landlordName: String = "House Owner",
    val landlordPhone: String = "",
    val buildingName: String = "Main Property",
    val currencySymbol: String = "৳", // Default Bangladeshi Taka (user can switch to $, ₹, €, etc.)
    val defaultPaymentNote: String = "Pay via bKash/Nagad or Cash",
    val defaultDueDateDay: Int = 10,
    val smsHeader: String = "🏠 MONTHLY RENT & UTILITY BILL",
    val smsFooter: String = "Thank you for your timely payment!",
    // Internet SMS / Direct Online Messaging Config
    val internetSenderTitle: String = "House Rent", // Internal sender name requested: "names the House Rent"
    val internetSenderNumber: String = "HOUSE-RENT-880", // Internal virtual number / Sender ID
    val internetGatewayUrl: String = "", // Optional custom HTTP gateway endpoint
    val internetApiKey: String = "",
    val preferredSendMethod: String = "INTERNET" // "INTERNET" or "SIM"
)
