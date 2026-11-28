package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class BillWithRenter(
    @Embedded val bill: MonthlyBill,
    @Relation(
        parentColumn = "renterId",
        entityColumn = "id"
    )
    val renter: Renter
)
