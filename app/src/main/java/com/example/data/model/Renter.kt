package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "renters")
data class Renter(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val phone: String,
    val unit: String, // Flat 4B, Room 102, Unit A
    val buildingName: String = "",
    val propertyId: Long? = null,
    val baseRent: Double = 0.0,
    val advanceDeposit: Double = 0.0,
    val startDate: String = "",
    val emergencyContact: String = "",
    val notes: String = "",
    val isActive: Boolean = true,
    val leaveDate: String = "", // Leave/vacate date e.g. "31 Oct 2026"
    val createdAt: Long = System.currentTimeMillis()
)
