package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.LandlordProfile
import com.example.data.model.MonthlyBill
import com.example.data.model.Property
import com.example.data.model.Renter
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupData(
    val profile: LandlordProfile?,
    val properties: List<Property>,
    val renters: List<Renter>,
    val bills: List<MonthlyBill>,
    val exportedAt: Long = System.currentTimeMillis()
)

object BackupManager {

    fun createBackupJson(
        profile: LandlordProfile?,
        properties: List<Property>,
        renters: List<Renter>,
        bills: List<MonthlyBill>
    ): String {
        val root = JSONObject()
        root.put("version", 3)
        root.put("appName", "RentFlow")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("exportedDate", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))

        // Profile
        if (profile != null) {
            val pObj = JSONObject().apply {
                put("id", profile.id)
                put("landlordName", profile.landlordName)
                put("landlordPhone", profile.landlordPhone)
                put("buildingName", profile.buildingName)
                put("currencySymbol", profile.currencySymbol)
                put("defaultPaymentNote", profile.defaultPaymentNote)
                put("smsHeader", profile.smsHeader)
                put("smsFooter", profile.smsFooter)
                put("internetSenderTitle", profile.internetSenderTitle)
                put("internetSenderNumber", profile.internetSenderNumber)
                put("internetGatewayUrl", profile.internetGatewayUrl)
                put("internetApiKey", profile.internetApiKey)
                put("preferredSendMethod", profile.preferredSendMethod)
            }
            root.put("profile", pObj)
        }

        // Properties
        val propArray = JSONArray()
        for (p in properties) {
            val o = JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("address", p.address)
                put("totalUnits", p.totalUnits)
                put("isDefault", p.isDefault)
            }
            propArray.put(o)
        }
        root.put("properties", propArray)

        // Renters
        val renterArray = JSONArray()
        for (r in renters) {
            val o = JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("phone", r.phone)
                put("unit", r.unit)
                put("buildingName", r.buildingName)
                put("propertyId", r.propertyId ?: JSONObject.NULL)
                put("baseRent", r.baseRent)
                put("advanceDeposit", r.advanceDeposit)
                put("startDate", r.startDate)
                put("emergencyContact", r.emergencyContact)
                put("notes", r.notes)
                put("isActive", r.isActive)
                put("leaveDate", r.leaveDate)
                put("createdAt", r.createdAt)
            }
            renterArray.put(o)
        }
        root.put("renters", renterArray)

        // Bills
        val billArray = JSONArray()
        for (b in bills) {
            val o = JSONObject().apply {
                put("id", b.id)
                put("renterId", b.renterId)
                put("billMonth", b.billMonth)
                put("dueDate", b.dueDate)
                put("mainRent", b.mainRent)
                put("gasBill", b.gasBill)
                put("electricityBill", b.electricityBill)
                put("electricityDetails", b.electricityDetails)
                put("waterBill", b.waterBill)
                put("serviceCharge", b.serviceCharge)
                put("otherExpenses", b.otherExpenses)
                put("otherDescription", b.otherDescription)
                put("previousDue", b.previousDue)
                put("discount", b.discount)
                put("totalAmount", b.totalAmount)
                put("status", b.status)
                put("paidAmount", b.paidAmount)
                put("paidDate", b.paidDate)
                put("paymentMethod", b.paymentMethod)
                put("smsStatus", b.smsStatus ?: "")
                put("notes", b.notes)
                put("createdAt", b.createdAt)
            }
            billArray.put(o)
        }
        root.put("bills", billArray)

        return root.toString(2)
    }

    fun parseBackupJson(jsonString: String): BackupData {
        val root = JSONObject(jsonString)

        var profile: LandlordProfile? = null
        if (root.has("profile") && !root.isNull("profile")) {
            val pObj = root.getJSONObject("profile")
            profile = LandlordProfile(
                id = pObj.optInt("id", 1),
                landlordName = pObj.optString("landlordName", ""),
                landlordPhone = pObj.optString("landlordPhone", ""),
                buildingName = pObj.optString("buildingName", ""),
                currencySymbol = pObj.optString("currencySymbol", "৳"),
                defaultPaymentNote = pObj.optString("defaultPaymentNote", ""),
                smsHeader = pObj.optString("smsHeader", ""),
                smsFooter = pObj.optString("smsFooter", ""),
                internetSenderTitle = pObj.optString("internetSenderTitle", "House Rent"),
                internetSenderNumber = pObj.optString("internetSenderNumber", "HOUSE-RENT-880"),
                internetGatewayUrl = pObj.optString("internetGatewayUrl", ""),
                internetApiKey = pObj.optString("internetApiKey", ""),
                preferredSendMethod = pObj.optString("preferredSendMethod", "DUAL")
            )
        }

        val properties = mutableListOf<Property>()
        if (root.has("properties")) {
            val arr = root.getJSONArray("properties")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                properties.add(
                    Property(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", "Main House"),
                        address = o.optString("address", ""),
                        totalUnits = o.optInt("totalUnits", 0),
                        isDefault = o.optBoolean("isDefault", false)
                    )
                )
            }
        }

        val renters = mutableListOf<Renter>()
        if (root.has("renters")) {
            val arr = root.getJSONArray("renters")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                renters.add(
                    Renter(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", "Tenant"),
                        phone = o.optString("phone", ""),
                        unit = o.optString("unit", ""),
                        buildingName = o.optString("buildingName", ""),
                        propertyId = if (o.isNull("propertyId")) null else o.optLong("propertyId"),
                        baseRent = o.optDouble("baseRent", 0.0),
                        advanceDeposit = o.optDouble("advanceDeposit", 0.0),
                        startDate = o.optString("startDate", ""),
                        emergencyContact = o.optString("emergencyContact", ""),
                        notes = o.optString("notes", ""),
                        isActive = o.optBoolean("isActive", true),
                        leaveDate = o.optString("leaveDate", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val bills = mutableListOf<MonthlyBill>()
        if (root.has("bills")) {
            val arr = root.getJSONArray("bills")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val rawStatus = o.optString("smsStatus", "")
                bills.add(
                    MonthlyBill(
                        id = o.optLong("id", 0L),
                        renterId = o.optLong("renterId", 0L),
                        billMonth = o.optString("billMonth", ""),
                        dueDate = o.optString("dueDate", ""),
                        mainRent = o.optDouble("mainRent", 0.0),
                        gasBill = o.optDouble("gasBill", 0.0),
                        electricityBill = o.optDouble("electricityBill", 0.0),
                        electricityDetails = o.optString("electricityDetails", ""),
                        waterBill = o.optDouble("waterBill", 0.0),
                        serviceCharge = o.optDouble("serviceCharge", 0.0),
                        otherExpenses = o.optDouble("otherExpenses", 0.0),
                        otherDescription = o.optString("otherDescription", ""),
                        previousDue = o.optDouble("previousDue", 0.0),
                        discount = o.optDouble("discount", 0.0),
                        totalAmount = o.optDouble("totalAmount", 0.0),
                        status = o.optString("status", "UNPAID"),
                        paidAmount = o.optDouble("paidAmount", 0.0),
                        paidDate = o.optString("paidDate", ""),
                        paymentMethod = o.optString("paymentMethod", ""),
                        smsStatus = if (rawStatus.isBlank()) null else rawStatus,
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return BackupData(
            profile = profile,
            properties = properties,
            renters = renters,
            bills = bills,
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
        )
    }

    /**
     * Exports backup file to cacheDir and opens Android share dialog to save to Google Drive / Account.
     */
    fun exportAndShareBackupFile(
        context: Context,
        profile: LandlordProfile?,
        properties: List<Property>,
        renters: List<Renter>,
        bills: List<MonthlyBill>
    ): File {
        val json = createBackupJson(profile, properties, renters, bills)
        val backupsDir = File(context.cacheDir, "backups").apply { mkdirs() }
        val dateStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(backupsDir, "RentFlow_Backup_${dateStamp}.json")

        FileOutputStream(file).use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "RentFlow Cloud Backup - $dateStamp")
            putExtra(
                Intent.EXTRA_TEXT,
                "RentFlow House Rent & Utility Backup file.\nSave this file to Google Drive to restore your rent history, properties, and tenants anytime."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Save Backup to Google Drive / Account"))
        return file
    }
}
