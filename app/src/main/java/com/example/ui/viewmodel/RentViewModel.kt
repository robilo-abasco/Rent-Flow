package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.RentDatabase
import com.example.data.model.BillWithRenter
import com.example.data.model.LandlordProfile
import com.example.data.model.MonthlyBill
import com.example.data.model.Property
import com.example.data.model.Renter
import com.example.data.repository.RentRepository
import com.example.util.InternetDispatchResult
import com.example.util.InternetSmsDispatcher
import com.example.util.SmsSendResult
import com.example.util.SmsSenderHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface BillFilter {
    object ALL : BillFilter
    object UNPAID : BillFilter
    object PAID : BillFilter
}

data class DashboardSummary(
    val totalRenters: Int = 0,
    val totalBilledThisMonth: Double = 0.0,
    val totalCollectedThisMonth: Double = 0.0,
    val totalPendingThisMonth: Double = 0.0,
    val billsCountThisMonth: Int = 0,
    val paidCountThisMonth: Int = 0
)

class RentViewModel(application: Application) : AndroidViewModel(application) {
    private val database = RentDatabase.getInstance(application)
    private val repository = RentRepository(
        database.renterDao(),
        database.monthlyBillDao(),
        database.landlordProfileDao(),
        database.propertyDao()
    )

    private val _selectedMonth = MutableStateFlow(getCurrentMonthString())
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    private val _billFilter = MutableStateFlow<BillFilter>(BillFilter.ALL)
    val billFilter: StateFlow<BillFilter> = _billFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPropertyId = MutableStateFlow<Long?>(null) // null = All properties
    val selectedPropertyId: StateFlow<Long?> = _selectedPropertyId.asStateFlow()

    val allRenters: StateFlow<List<Renter>> = repository.allRenters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRenters: StateFlow<List<Renter>> = repository.activeRenters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProperties: StateFlow<List<Property>> = repository.allProperties
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val landlordProfile: StateFlow<LandlordProfile> = repository.landlordProfile
        .combine(_selectedMonth) { profile, _ ->
            profile ?: LandlordProfile()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LandlordProfile())

    val allBills: StateFlow<List<BillWithRenter>> = repository.allBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bills filtered for current selected month, property, status filter and search query
    val currentMonthBills: StateFlow<List<BillWithRenter>> = combine(
        repository.allBills,
        _selectedMonth,
        _billFilter,
        _searchQuery
    ) { bills, month, filter, query ->
        bills.filter { item ->
            val propId = _selectedPropertyId.value
            val matchProperty = if (propId == null) true else item.renter.propertyId == propId
            val matchMonth = item.bill.billMonth.equals(month, ignoreCase = true)
            val matchFilter = when (filter) {
                BillFilter.ALL -> true
                BillFilter.UNPAID -> item.bill.status != "PAID"
                BillFilter.PAID -> item.bill.status == "PAID"
            }
            val matchQuery = if (query.isBlank()) true else {
                item.renter.name.contains(query, ignoreCase = true) ||
                        item.renter.unit.contains(query, ignoreCase = true) ||
                        item.renter.phone.contains(query, ignoreCase = true) ||
                        item.renter.buildingName.contains(query, ignoreCase = true)
            }
            matchProperty && matchMonth && matchFilter && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dashboard financial summary
    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        allRenters,
        repository.allBills,
        _selectedMonth,
        _selectedPropertyId
    ) { renters, bills, month, propId ->
        val filteredRenters = if (propId == null) renters else renters.filter { it.propertyId == propId }
        val monthBills = bills.filter { item ->
            val matchProp = if (propId == null) true else item.renter.propertyId == propId
            val matchMonth = item.bill.billMonth.equals(month, ignoreCase = true)
            matchProp && matchMonth
        }
        val totalBilled = monthBills.sumOf { it.bill.totalAmount }
        val totalCollected = monthBills.sumOf { it.bill.paidAmount }
        val totalPending = totalBilled - totalCollected
        val paidCount = monthBills.count { it.bill.status == "PAID" }

        DashboardSummary(
            totalRenters = filteredRenters.count { it.isActive },
            totalBilledThisMonth = totalBilled,
            totalCollectedThisMonth = totalCollected,
            totalPendingThisMonth = if (totalPending > 0) totalPending else 0.0,
            billsCountThisMonth = monthBills.size,
            paidCountThisMonth = paidCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    // UI Feedback state
    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.checkAndSeedInitialData()
            repository.pruneOldHistoryBeyond10Years()
            repository.resyncAllBills()
        }
    }

    fun setSelectedMonth(month: String) {
        _selectedMonth.value = month
    }

    fun setSelectedProperty(propertyId: Long?) {
        _selectedPropertyId.value = propertyId
    }

    fun setBillFilter(filter: BillFilter) {
        _billFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun showMessage(msg: String) {
        _userMessage.value = msg
    }

    fun saveRenter(renter: Renter, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (renter.id == 0L) {
                repository.insertRenter(renter)
                _userMessage.value = "Tenant '${renter.name}' registered successfully!"
            } else {
                repository.updateRenter(renter)
                _userMessage.value = "Tenant '${renter.name}' updated!"
            }
            onDone()
        }
    }

    fun deleteRenter(renter: Renter, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRenter(renter)
            _userMessage.value = "Tenant '${renter.name}' removed"
            onDone()
        }
    }

    fun vacateRenter(renter: Renter, leaveDate: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val updated = renter.copy(
                isActive = false,
                leaveDate = leaveDate.trim()
            )
            repository.updateRenter(updated)
            _userMessage.value = "Flat '${renter.unit}' vacated. All past rental history for '${renter.name}' remains intact!"
            onDone()
        }
    }

    fun reactivateRenter(renter: Renter, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val updated = renter.copy(
                isActive = true,
                leaveDate = ""
            )
            repository.updateRenter(updated)
            _userMessage.value = "Tenant '${renter.name}' reactivated!"
            onDone()
        }
    }

    fun saveProperty(property: Property, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (property.id == 0L) {
                repository.insertProperty(property)
                _userMessage.value = "Property '${property.name}' added successfully!"
            } else {
                repository.updateProperty(property)
                _userMessage.value = "Property '${property.name}' updated!"
            }
            onDone()
        }
    }

    fun deleteProperty(property: Property, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteProperty(property)
            if (_selectedPropertyId.value == property.id) {
                _selectedPropertyId.value = null
            }
            _userMessage.value = "Property '${property.name}' deleted"
            onDone()
        }
    }

    fun saveBill(bill: MonthlyBill, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.insertOrUpdateBill(bill)
            _userMessage.value = "Rent & utility bill saved successfully!"
            onDone(id)
        }
    }

    fun deleteBill(bill: MonthlyBill, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteBill(bill)
            _userMessage.value = "Bill record deleted"
            onDone()
        }
    }

    fun deleteBillById(billId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteBillById(billId)
            _userMessage.value = "Bill record deleted"
            onDone()
        }
    }

    fun recordPayment(
        billId: Long,
        isFullyPaid: Boolean,
        amountPaid: Double,
        paymentMethod: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val status = if (isFullyPaid) "PAID" else "PARTIAL"
            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
            repository.recordPayment(
                billId = billId,
                status = status,
                paidAmount = amountPaid,
                paidDate = dateStr,
                paymentMethod = paymentMethod
            )
            _userMessage.value = "Payment of $amountPaid recorded ($status)"
            onDone()
        }
    }

    // DIRECT INTERNET SENDING (Sender: "House Rent", Number: "HOUSE-RENT-880")
    fun sendBillViaInternet(
        bill: MonthlyBill,
        renter: Renter,
        onResult: (InternetDispatchResult) -> Unit
    ) {
        viewModelScope.launch {
            val profile = landlordProfile.value
            val result = InternetSmsDispatcher.sendViaInternet(bill, renter, profile)
            if (result is InternetDispatchResult.Success) {
                repository.updateSmsStatus(bill.id, "INTERNET_HOUSE_RENT")
                _userMessage.value = "Message sent via Internet directly from '${result.senderName}' (${result.senderNumber})!"
            } else if (result is InternetDispatchResult.GatewayNotConfigured) {
                _userMessage.value = "Online SMS Gateway not configured. Please use 'Send SMS via SIM Card' or 'WhatsApp (Internet)' to reach tenant's phone!"
            } else if (result is InternetDispatchResult.Error) {
                _userMessage.value = "Internet dispatch failed: ${result.message}"
            }
            onResult(result)
        }
    }

    // DIRECT SIM SMS SENDING
    fun sendBillViaSim(
        context: Context,
        bill: MonthlyBill,
        renter: Renter,
        onResult: (SmsSendResult) -> Unit
    ) {
        val profile = landlordProfile.value
        val message = SmsSenderHelper.buildBillSmsText(bill, renter, profile)
        val result = SmsSenderHelper.sendDirectSms(context, renter.phone, message)

        if (result is SmsSendResult.Success) {
            viewModelScope.launch {
                repository.updateSmsStatus(bill.id, "DIRECT_SIM")
            }
            _userMessage.value = "SMS bill sent via SIM card to ${renter.name} (${renter.phone})!"
        }
        onResult(result)
    }

    fun openBillInSmsApp(
        context: Context,
        bill: MonthlyBill,
        renter: Renter
    ) {
        val profile = landlordProfile.value
        val message = SmsSenderHelper.buildBillSmsText(bill, renter, profile)
        val success = SmsSenderHelper.openInSmsApp(context, renter.phone, message)
        if (success) {
            viewModelScope.launch {
                repository.updateSmsStatus(bill.id, "SMS_APP")
            }
            _userMessage.value = "Opened in messaging app"
        }
    }

    fun openBillInInternetWhatsApp(
        context: Context,
        bill: MonthlyBill,
        renter: Renter
    ) {
        val profile = landlordProfile.value
        val message = InternetSmsDispatcher.buildInternetMessageText(bill, renter, profile)
        InternetSmsDispatcher.openInternetWhatsApp(context, renter.phone, message)
        viewModelScope.launch {
            repository.updateSmsStatus(bill.id, "INTERNET_WHATSAPP")
        }
    }

    fun shareBillText(
        context: Context,
        bill: MonthlyBill,
        renter: Renter
    ) {
        val profile = landlordProfile.value
        val message = InternetSmsDispatcher.buildInternetMessageText(bill, renter, profile)
        SmsSenderHelper.shareText(
            context,
            "Rent & Utility Bill - ${bill.billMonth} - ${renter.unit}",
            message
        )
    }

    fun copyBillText(
        context: Context,
        bill: MonthlyBill,
        renter: Renter
    ) {
        val profile = landlordProfile.value
        val message = InternetSmsDispatcher.buildInternetMessageText(bill, renter, profile)
        SmsSenderHelper.copyToClipboard(context, "House Rent Bill", message)
        viewModelScope.launch {
            if (bill.smsStatus == null) {
                repository.updateSmsStatus(bill.id, "COPIED")
            }
        }
    }

    fun updateLandlordProfile(profile: LandlordProfile) {
        viewModelScope.launch {
            repository.saveLandlordProfile(profile)
            _userMessage.value = "Landlord profile & settings saved!"
        }
    }

    fun restoreFromBackupJson(jsonString: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val data = com.example.util.BackupManager.parseBackupJson(jsonString)
                repository.restoreBackupData(data)
                _userMessage.value = "Successfully restored ${data.renters.size} tenants and ${data.bills.size} billing statements!"
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to restore backup")
            }
        }
    }

    suspend fun getPreviousDueForRenter(renterId: Long): Double {
        return repository.getPreviousDueForRenter(renterId)
    }

    fun getBillsForRenter(renterId: Long) = repository.getBillsByRenter(renterId)

    companion object {
        fun getCurrentMonthString(): String {
            val sdf = SimpleDateFormat("MMMM yyyy", Locale.US)
            return sdf.format(Date())
        }

        fun calculateDefaultDueDate(monthString: String, day: Int = 10): String {
            return try {
                val sdf = SimpleDateFormat("MMMM yyyy", Locale.US)
                val date = sdf.parse(monthString.trim()) ?: Date()
                val cal = Calendar.getInstance().apply {
                    time = date
                    add(Calendar.MONTH, 1)
                }
                "$day ${sdf.format(cal.time)}"
            } catch (e: Exception) {
                "$day $monthString"
            }
        }

        /**
         * Generates month list supporting 10-year rolling history (120 months) + upcoming 2 months.
         */
        fun getRecentMonthsList(): List<String> {
            val list = mutableListOf<String>()
            val cal = Calendar.getInstance()
            val sdf = SimpleDateFormat("MMMM yyyy", Locale.US)
            // Add next 2 months
            cal.add(Calendar.MONTH, 2)
            list.add(sdf.format(cal.time))
            cal.add(Calendar.MONTH, -1)
            list.add(sdf.format(cal.time))
            cal.add(Calendar.MONTH, -1)
            list.add(sdf.format(cal.time)) // current month
            // Past 120 months (10 full years of history)
            for (i in 1..120) {
                cal.add(Calendar.MONTH, -1)
                list.add(sdf.format(cal.time))
            }
            return list
        }
    }
}
