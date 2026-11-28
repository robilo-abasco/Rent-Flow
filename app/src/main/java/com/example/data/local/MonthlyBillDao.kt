package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.BillWithRenter
import com.example.data.model.MonthlyBill
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyBillDao {
    @Transaction
    @Query("SELECT * FROM monthly_bills ORDER BY createdAt DESC")
    fun getAllBillsWithRenter(): Flow<List<BillWithRenter>>

    @Transaction
    @Query("SELECT * FROM monthly_bills WHERE billMonth = :month ORDER BY createdAt DESC")
    fun getBillsByMonth(month: String): Flow<List<BillWithRenter>>

    @Transaction
    @Query("SELECT * FROM monthly_bills WHERE renterId = :renterId ORDER BY createdAt DESC")
    fun getBillsByRenter(renterId: Long): Flow<List<BillWithRenter>>

    @Transaction
    @Query("SELECT * FROM monthly_bills WHERE id = :billId")
    suspend fun getBillById(billId: Long): BillWithRenter?

    @Query("SELECT * FROM monthly_bills WHERE renterId = :renterId AND billMonth = :month LIMIT 1")
    suspend fun findBillForRenterInMonth(renterId: Long, month: String): MonthlyBill?

    @Query("SELECT * FROM monthly_bills WHERE renterId = :renterId")
    suspend fun getRawBillsByRenter(renterId: Long): List<MonthlyBill>

    @Query("SELECT * FROM monthly_bills WHERE renterId = :renterId AND status != 'PAID' ORDER BY createdAt DESC")
    suspend fun getUnpaidBillsForRenter(renterId: Long): List<MonthlyBill>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: MonthlyBill): Long

    @Update
    suspend fun updateBill(bill: MonthlyBill)

    @Update
    suspend fun updateBills(bills: List<MonthlyBill>)

    @Delete
    suspend fun deleteBill(bill: MonthlyBill)

    @Query("DELETE FROM monthly_bills WHERE id = :billId")
    suspend fun deleteBillById(billId: Long)

    @Query("DELETE FROM monthly_bills WHERE createdAt < :cutoffTimestamp")
    suspend fun deleteBillsOlderThan(cutoffTimestamp: Long): Int

    @Query("UPDATE monthly_bills SET smsSentAt = :timestamp, smsStatus = :status WHERE id = :billId")
    suspend fun updateSmsStatus(billId: Long, timestamp: Long, status: String)

    @Query("UPDATE monthly_bills SET status = :status, paidAmount = :paidAmount, paidDate = :paidDate, paymentMethod = :method WHERE id = :billId")
    suspend fun markPayment(billId: Long, status: String, paidAmount: Double, paidDate: String, method: String)
}
