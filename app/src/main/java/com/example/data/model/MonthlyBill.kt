package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "monthly_bills",
    foreignKeys = [
        ForeignKey(
            entity = Renter::class,
            parentColumns = ["id"],
            childColumns = ["renterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["renterId"])]
)
data class MonthlyBill(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val renterId: Long,
    val billMonth: String, // e.g. "November 2026"
    val dueDate: String = "",
    val mainRent: Double = 0.0,
    val gasBill: Double = 0.0,
    val electricityBill: Double = 0.0,
    val electricityDetails: String = "", // e.g., "120 units @ 8.5"
    val waterBill: Double = 0.0,
    val serviceCharge: Double = 0.0, // Waste, maintenance, security
    val otherExpenses: Double = 0.0,
    val otherDescription: String = "",
    val previousDue: Double = 0.0,
    val discount: Double = 0.0, // Advance adjustment or waiver
    val totalAmount: Double = 0.0,
    val status: String = "UNPAID", // UNPAID, PAID, PARTIAL
    val paidAmount: Double = 0.0,
    val paidDate: String = "",
    val paymentMethod: String = "", // Cash, bKash, Bank, etc.
    val smsSentAt: Long? = null,
    val smsStatus: String? = null, // DIRECT_SIM, SMS_APP, COPIED
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
