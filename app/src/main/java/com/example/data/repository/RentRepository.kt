package com.example.data.repository

import com.example.data.local.LandlordProfileDao
import com.example.data.local.MonthlyBillDao
import com.example.data.local.PropertyDao
import com.example.data.local.RenterDao
import com.example.data.model.BillWithRenter
import com.example.data.model.LandlordProfile
import com.example.data.model.MonthlyBill
import com.example.data.model.Property
import com.example.data.model.Renter
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class RentRepository(
    private val renterDao: RenterDao,
    private val monthlyBillDao: MonthlyBillDao,
    private val profileDao: LandlordProfileDao,
    private val propertyDao: PropertyDao
) {
    val allRenters: Flow<List<Renter>> = renterDao.getAllRenters()
    val activeRenters: Flow<List<Renter>> = renterDao.getActiveRenters()
    val allBills: Flow<List<BillWithRenter>> = monthlyBillDao.getAllBillsWithRenter()
    val landlordProfile: Flow<LandlordProfile?> = profileDao.getProfileFlow()
    val allProperties: Flow<List<Property>> = propertyDao.getAllProperties()

    fun getBillsByMonth(month: String): Flow<List<BillWithRenter>> =
        monthlyBillDao.getBillsByMonth(month)

    fun getBillsByRenter(renterId: Long): Flow<List<BillWithRenter>> =
        monthlyBillDao.getBillsByRenter(renterId)

    fun getRenterFlow(id: Long): Flow<Renter?> =
        renterDao.getRenterFlowById(id)

    suspend fun getRenterById(id: Long): Renter? =
        renterDao.getRenterById(id)

    suspend fun getBillById(id: Long): BillWithRenter? =
        monthlyBillDao.getBillById(id)

    suspend fun insertRenter(renter: Renter): Long =
        renterDao.insertRenter(renter)

    suspend fun updateRenter(renter: Renter) =
        renterDao.updateRenter(renter)

    suspend fun deleteRenter(renter: Renter) =
        renterDao.deleteRenter(renter)

    suspend fun insertOrUpdateBill(bill: MonthlyBill): Long {
        pruneOldHistoryBeyond10Years()
        val id = if (bill.id == 0L) {
            monthlyBillDao.insertBill(bill)
        } else {
            monthlyBillDao.updateBill(bill)
            bill.id
        }
        resyncRenterBills(bill.renterId)
        return id
    }

    suspend fun deleteBill(bill: MonthlyBill) {
        monthlyBillDao.deleteBill(bill)
        resyncRenterBills(bill.renterId)
    }

    suspend fun deleteBillById(billId: Long) {
        val billWithRenter = monthlyBillDao.getBillById(billId)
        val renterId = billWithRenter?.renter?.id
        monthlyBillDao.deleteBillById(billId)
        if (renterId != null) {
            resyncRenterBills(renterId)
        }
    }

    suspend fun pruneOldHistoryBeyond10Years(): Int {
        val cal = Calendar.getInstance().apply {
            add(Calendar.YEAR, -10)
        }
        return monthlyBillDao.deleteBillsOlderThan(cal.timeInMillis)
    }

    suspend fun updateSmsStatus(billId: Long, status: String) {
        monthlyBillDao.updateSmsStatus(billId, System.currentTimeMillis(), status)
    }

    /**
     * Records payment on a bill, and automatically resynchronizes subsequent bills
     * for this tenant so any previously added due is immediately deducted from following months.
     */
    suspend fun recordPayment(
        billId: Long,
        status: String,
        paidAmount: Double,
        paidDate: String,
        paymentMethod: String
    ) {
        monthlyBillDao.markPayment(billId, status, paidAmount, paidDate, paymentMethod)
        val billWithRenter = monthlyBillDao.getBillById(billId)
        if (billWithRenter != null) {
            resyncRenterBills(billWithRenter.renter.id)
        }
    }

    /**
     * Synchronizes all chronological bills for a renter.
     * When an earlier bill (e.g. October) is marked paid, the previous due on subsequent bills
     * (e.g. November, December) is automatically recalculated and deducted down to 0,
     * updating totalAmount and status dynamically.
     */
    suspend fun resyncRenterBills(renterId: Long) {
        val bills = monthlyBillDao.getRawBillsByRenter(renterId)
        if (bills.isEmpty()) return

        val sorted = bills.sortedWith(
            compareBy<MonthlyBill> { parseMonthToEpoch(it.billMonth, it.createdAt) }
                .thenBy { it.createdAt }
                .thenBy { it.id }
        )

        var runningDue = 0.0
        val updatedBills = mutableListOf<MonthlyBill>()

        for (i in sorted.indices) {
            val current = sorted[i]
            val baseExpenses = (
                current.mainRent +
                current.gasBill +
                current.electricityBill +
                current.waterBill +
                current.serviceCharge +
                current.otherExpenses -
                current.discount
            ).coerceAtLeast(0.0)

            // For the first bill in history, preserve initial opening previous arrears (if any)
            val assignedPreviousDue = if (i == 0) {
                current.previousDue.coerceAtLeast(0.0)
            } else {
                runningDue
            }

            val newTotal = (baseExpenses + assignedPreviousDue).coerceAtLeast(0.0)
            val newStatus = when {
                current.paidAmount >= newTotal && newTotal > 0 -> "PAID"
                current.paidAmount > 0 -> "PARTIAL"
                current.paidAmount == 0.0 && newTotal == 0.0 && current.status == "PAID" -> "PAID"
                else -> "UNPAID"
            }

            // Outstanding balance carried over to the following month's bill
            val remaining = (newTotal - current.paidAmount).coerceAtLeast(0.0)
            runningDue = remaining

            if (current.previousDue != assignedPreviousDue ||
                current.totalAmount != newTotal ||
                current.status != newStatus
            ) {
                updatedBills.add(
                    current.copy(
                        previousDue = assignedPreviousDue,
                        totalAmount = newTotal,
                        status = newStatus
                    )
                )
            }
        }

        if (updatedBills.isNotEmpty()) {
            monthlyBillDao.updateBills(updatedBills)
        }
    }

    suspend fun resyncAllBills() {
        val renters = renterDao.getAllRentersList()
        for (r in renters) {
            resyncRenterBills(r.id)
        }
    }

    // Property Management
    suspend fun insertProperty(property: Property): Long =
        propertyDao.insertProperty(property)

    suspend fun updateProperty(property: Property) =
        propertyDao.updateProperty(property)

    suspend fun deleteProperty(property: Property) =
        propertyDao.deleteProperty(property)

    suspend fun getLandlordProfile(): LandlordProfile {
        var profile = profileDao.getProfile()
        if (profile == null) {
            profile = LandlordProfile(
                id = 1,
                landlordName = "House Owner",
                landlordPhone = "",
                buildingName = "Rose Haven",
                currencySymbol = "৳",
                defaultPaymentNote = "bKash / Nagad / Bank or Cash",
                internetSenderTitle = "House Rent",
                internetSenderNumber = "HOUSE-RENT-880"
            )
            profileDao.insertProfile(profile)
        }
        return profile
    }

    suspend fun saveLandlordProfile(profile: LandlordProfile) {
        profileDao.insertProfile(profile)
    }

    suspend fun getPreviousDueForRenter(renterId: Long): Double {
        resyncRenterBills(renterId)
        val bills = monthlyBillDao.getRawBillsByRenter(renterId)
        if (bills.isEmpty()) return 0.0

        val sorted = bills.sortedWith(
            compareBy<MonthlyBill> { parseMonthToEpoch(it.billMonth, it.createdAt) }
                .thenBy { it.createdAt }
                .thenBy { it.id }
        )

        val lastBill = sorted.last()
        return (lastBill.totalAmount - lastBill.paidAmount).coerceAtLeast(0.0)
    }

    /**
     * Seeds initial sample properties and renters if database is brand new.
     */
    suspend fun checkAndSeedInitialData() {
        val propCount = propertyDao.getPropertyCount()
        var prop1Id: Long = 1
        var prop2Id: Long = 2

        if (propCount == 0) {
            prop1Id = propertyDao.insertProperty(
                Property(
                    name = "Rose Haven Tower",
                    address = "Plot 14, Road 5, Dhanmondi",
                    totalUnits = 8,
                    description = "Residential family apartments",
                    isDefault = true
                )
            )

            prop2Id = propertyDao.insertProperty(
                Property(
                    name = "Green Valley Villa",
                    address = "House 28, Sector 4, Uttara",
                    totalUnits = 6,
                    description = "Modern duplex & flat units",
                    isDefault = false
                )
            )
        }

        val count = renterDao.getRenterCount()
        if (count == 0) {
            val r1Id = renterDao.insertRenter(
                Renter(
                    name = "Tariqul Hasan",
                    phone = "01712345678",
                    unit = "Flat 4A",
                    buildingName = "Rose Haven Tower",
                    propertyId = prop1Id,
                    baseRent = 18000.0,
                    advanceDeposit = 36000.0,
                    startDate = "01 Jan 2026",
                    emergencyContact = "Brother (01811223344)",
                    notes = "Family of 4, parking slot #2"
                )
            )

            val r2Id = renterDao.insertRenter(
                Renter(
                    name = "Anika Tabassum",
                    phone = "01998765432",
                    unit = "Flat 3B",
                    buildingName = "Rose Haven Tower",
                    propertyId = prop1Id,
                    baseRent = 15000.0,
                    advanceDeposit = 30000.0,
                    startDate = "15 Feb 2026",
                    emergencyContact = "Father (01755667788)",
                    notes = "Software Engineer"
                )
            )

            val r3Id = renterDao.insertRenter(
                Renter(
                    name = "Kamrul Ahsan",
                    phone = "01855443322",
                    unit = "Unit 2A",
                    buildingName = "Green Valley Villa",
                    propertyId = prop2Id,
                    baseRent = 16500.0,
                    advanceDeposit = 33000.0,
                    startDate = "01 Dec 2025",
                    emergencyContact = "Spouse (01622334455)",
                    notes = "Banker, prefers bKash payment"
                )
            )

            // Seed current month bill for sample
            val currentMonthStr = getCurrentMonthName()
            val total1 = 18000.0 + 1080.0 + 2450.0 + 600.0 + 800.0
            monthlyBillDao.insertBill(
                MonthlyBill(
                    renterId = r1Id,
                    billMonth = currentMonthStr,
                    dueDate = "10 $currentMonthStr",
                    mainRent = 18000.0,
                    gasBill = 1080.0,
                    electricityBill = 2450.0,
                    electricityDetails = "Meter reading: 320 units",
                    waterBill = 600.0,
                    serviceCharge = 800.0,
                    otherExpenses = 0.0,
                    totalAmount = total1,
                    status = "UNPAID",
                    notes = "Regular monthly utility statement"
                )
            )

            val total2 = 15000.0 + 1080.0 + 1820.0 + 600.0 + 800.0
            monthlyBillDao.insertBill(
                MonthlyBill(
                    renterId = r2Id,
                    billMonth = currentMonthStr,
                    dueDate = "10 $currentMonthStr",
                    mainRent = 15000.0,
                    gasBill = 1080.0,
                    electricityBill = 1820.0,
                    electricityDetails = "Meter reading: 240 units",
                    waterBill = 600.0,
                    serviceCharge = 800.0,
                    otherExpenses = 500.0,
                    otherDescription = "Common generator fuel share",
                    totalAmount = total2,
                    status = "PAID",
                    paidAmount = total2,
                    paidDate = "05 $currentMonthStr",
                    paymentMethod = "bKash",
                    smsSentAt = System.currentTimeMillis() - 86400000L,
                    smsStatus = "INTERNET_HOUSE_RENT"
                )
            )

            // Seed profile
            getLandlordProfile()
        }
    }

    suspend fun restoreBackupData(data: com.example.util.BackupData) {
        if (data.profile != null) {
            profileDao.insertProfile(data.profile)
        }
        for (prop in data.properties) {
            propertyDao.insertProperty(prop)
        }
        for (renter in data.renters) {
            renterDao.insertRenter(renter)
        }
        for (bill in data.bills) {
            monthlyBillDao.insertBill(bill)
        }
        resyncAllBills()
    }

    private fun getCurrentMonthName(): String {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.US)
        return sdf.format(Date())
    }

    companion object {
        fun parseMonthToEpoch(monthStr: String, fallback: Long): Long {
            val clean = monthStr.trim()
            val formats = listOf("MMMM yyyy", "MMM yyyy", "dd MMMM yyyy", "yyyy-MM")
            for (pattern in formats) {
                try {
                    val sdf = SimpleDateFormat(pattern, Locale.US)
                    val date = sdf.parse(clean)
                    if (date != null) return date.time
                } catch (_: Exception) {}
            }
            return fallback
        }
    }
}
