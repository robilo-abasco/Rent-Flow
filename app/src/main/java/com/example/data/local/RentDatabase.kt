package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.LandlordProfile
import com.example.data.model.MonthlyBill
import com.example.data.model.Property
import com.example.data.model.Renter

@Database(
    entities = [Renter::class, MonthlyBill::class, LandlordProfile::class, Property::class],
    version = 3,
    exportSchema = false
)
abstract class RentDatabase : RoomDatabase() {
    abstract fun renterDao(): RenterDao
    abstract fun monthlyBillDao(): MonthlyBillDao
    abstract fun landlordProfileDao(): LandlordProfileDao
    abstract fun propertyDao(): PropertyDao

    companion object {
        @Volatile
        private var INSTANCE: RentDatabase? = null

        fun getInstance(context: Context): RentDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RentDatabase::class.java,
                    "rent_flow_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
