package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.BillWithRenter
import com.example.data.model.LandlordProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    /**
     * Generates a high-quality multi-page PDF monthly statement report using native Android PdfDocument.
     */
    fun generateMonthlyReportPdf(
        context: Context,
        month: String,
        bills: List<BillWithRenter>,
        profile: LandlordProfile
    ): File {
        val document = PdfDocument()
        val pageWidth = 595 // Standard A4 width in points
        val pageHeight = 842 // Standard A4 height in points
        var pageNumber = 1

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // Paints
        val titlePaint = Paint().apply {
            color = Color.rgb(30, 58, 138) // Navy Primary
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val subPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.5f
            isAntiAlias = true
        }

        val boldSubPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val tableHeaderPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val tableTextPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8f
            isAntiAlias = true
        }

        val tableBoldTextPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val bgPaint = Paint().apply { isAntiAlias = true }

        var y = 35f

        // 1. Draw Document Header
        fun drawHeader(c: Canvas) {
            c.drawText("RENTFLOW • MONTHLY RENTAL STATEMENT", 30f, y, titlePaint)
            y += 15f

            val building = profile.buildingName.ifBlank { "House Rent Management" }
            val landlord = profile.landlordName.ifBlank { "Landlord" }
            val phone = if (profile.landlordPhone.isNotBlank()) " • Tel: ${profile.landlordPhone}" else ""
            c.drawText("Property: $building • Owner: $landlord$phone", 30f, y, boldSubPaint)
            y += 13f

            val dateStr = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.US).format(Date())
            c.drawText("Statement Month: $month   |   Generated: $dateStr", 30f, y, subPaint)
            y += 18f

            // Dividing line
            bgPaint.color = Color.rgb(203, 213, 225)
            c.drawRect(30f, y, pageWidth - 30f, y + 1.5f, bgPaint)
            y += 15f
        }

        drawHeader(canvas)

        // 2. Financial KPI Cards
        val totalExpected = bills.sumOf { it.bill.totalAmount }
        val totalCollected = bills.sumOf { it.bill.paidAmount }
        val totalPending = (totalExpected - totalCollected).coerceAtLeast(0.0)
        val paidCount = bills.count { it.bill.status == "PAID" }
        val sym = profile.currencySymbol

        val cardWidth = 125f
        val cardHeight = 44f
        val gap = 12f
        var startX = 30f

        fun drawKpi(c: Canvas, label: String, amountStr: String, sub: String, bgColor: Int, textColor: Int, x: Float) {
            bgPaint.color = bgColor
            c.drawRoundRect(RectF(x, y, x + cardWidth, y + cardHeight), 8f, 8f, bgPaint)

            val lp = Paint().apply { color = textColor; textSize = 7.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val vp = Paint().apply { color = textColor; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val sp = Paint().apply { color = textColor; textSize = 7f; isAntiAlias = true }

            c.drawText(label, x + 8f, y + 13f, lp)
            c.drawText(amountStr, x + 8f, y + 27f, vp)
            c.drawText(sub, x + 8f, y + 38f, sp)
        }

        // Expected
        drawKpi(canvas, "TOTAL EXPECTED", SmsSenderHelper.formatCurrency(totalExpected, sym), "${bills.size} total bills", Color.rgb(224, 231, 255), Color.rgb(30, 58, 138), startX)
        startX += cardWidth + gap
        // Month Income / Collected
        drawKpi(canvas, "MONTH INCOME", SmsSenderHelper.formatCurrency(totalCollected, sym), "$paidCount bills collected", Color.rgb(220, 252, 231), Color.rgb(22, 101, 52), startX)
        startX += cardWidth + gap
        // Pending Due
        drawKpi(canvas, "PENDING DUE", SmsSenderHelper.formatCurrency(totalPending, sym), "${bills.size - paidCount} unpaid bills", Color.rgb(254, 226, 226), Color.rgb(153, 27, 27), startX)
        startX += cardWidth + gap
        // Rate
        val ratePercent = if (totalExpected > 0) ((totalCollected / totalExpected) * 100).toInt() else 0
        drawKpi(canvas, "COLLECTION RATE", "$ratePercent%", "${bills.size} Units Active", Color.rgb(254, 243, 199), Color.rgb(146, 64, 14), startX)

        y += cardHeight + 20f

        // 3. Activity Table Header
        fun drawTableHeader(c: Canvas) {
            bgPaint.color = Color.rgb(30, 41, 59) // Dark Slate
            c.drawRoundRect(RectF(30f, y, pageWidth - 30f, y + 20f), 4f, 4f, bgPaint)

            c.drawText("Flat", 35f, y + 13f, tableHeaderPaint)
            c.drawText("Tenant Name", 80f, y + 13f, tableHeaderPaint)
            c.drawText("Rent", 185f, y + 13f, tableHeaderPaint)
            c.drawText("Elect.", 235f, y + 13f, tableHeaderPaint)
            c.drawText("Gas/Wtr", 280f, y + 13f, tableHeaderPaint)
            c.drawText("Arrears", 330f, y + 13f, tableHeaderPaint)
            c.drawText("Total Due", 380f, y + 13f, tableHeaderPaint)
            c.drawText("Paid", 435f, y + 13f, tableHeaderPaint)
            c.drawText("Pending", 485f, y + 13f, tableHeaderPaint)
            c.drawText("Status", 535f, y + 13f, tableHeaderPaint)

            y += 22f
        }

        drawTableHeader(canvas)

        // 4. Activity Table Rows
        var rowIndex = 0
        for (item in bills) {
            // Check for page overflow
            if (y > pageHeight - 65f) {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = 35f
                drawHeader(canvas)
                drawTableHeader(canvas)
            }

            val b = item.bill
            val r = item.renter

            // Alternate row background
            if (rowIndex % 2 == 1) {
                bgPaint.color = Color.rgb(248, 250, 252)
                canvas.drawRect(30f, y, pageWidth - 30f, y + 18f, bgPaint)
            }

            canvas.drawText(r.unit.take(8), 35f, y + 12f, tableBoldTextPaint)
            canvas.drawText(r.name.take(18), 80f, y + 12f, tableTextPaint)
            canvas.drawText(SmsSenderHelper.formatCurrency(b.mainRent, ""), 185f, y + 12f, tableTextPaint)
            canvas.drawText(if (b.electricityBill > 0) SmsSenderHelper.formatCurrency(b.electricityBill, "") else "-", 235f, y + 12f, tableTextPaint)
            val gasWater = b.gasBill + b.waterBill + b.serviceCharge
            canvas.drawText(if (gasWater > 0) SmsSenderHelper.formatCurrency(gasWater, "") else "-", 280f, y + 12f, tableTextPaint)
            canvas.drawText(if (b.previousDue > 0) SmsSenderHelper.formatCurrency(b.previousDue, "") else "-", 330f, y + 12f, tableTextPaint)
            canvas.drawText(SmsSenderHelper.formatCurrency(b.totalAmount, ""), 380f, y + 12f, tableBoldTextPaint)
            canvas.drawText(if (b.paidAmount > 0) SmsSenderHelper.formatCurrency(b.paidAmount, "") else "-", 435f, y + 12f, tableTextPaint)
            val pendingDue = (b.totalAmount - b.paidAmount).coerceAtLeast(0.0)
            canvas.drawText(if (pendingDue > 0) SmsSenderHelper.formatCurrency(pendingDue, "") else "0", 485f, y + 12f, tableTextPaint)

            // Status chip badge
            val isPaid = b.status == "PAID"
            val statusColor = if (isPaid) Color.rgb(22, 101, 52) else Color.rgb(185, 28, 28)
            val statusBg = if (isPaid) Color.rgb(220, 252, 231) else Color.rgb(254, 226, 226)

            bgPaint.color = statusBg
            canvas.drawRoundRect(RectF(532f, y + 2f, 568f, y + 15f), 3f, 3f, bgPaint)

            val statusTextPaint = Paint().apply {
                color = statusColor
                textSize = 7f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText(if (isPaid) "PAID" else "DUE", 537f, y + 11f, statusTextPaint)

            y += 18f
            rowIndex++
        }

        // Summary row at table bottom
        y += 4f
        bgPaint.color = Color.rgb(226, 232, 240)
        canvas.drawRect(30f, y, pageWidth - 30f, y + 18f, bgPaint)

        canvas.drawText("TOTAL (${bills.size} Units):", 35f, y + 12f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalExpected, sym), 380f, y + 12f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalCollected, sym), 435f, y + 12f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalPending, sym), 485f, y + 12f, tableBoldTextPaint)

        y += 35f

        // 5. Official Footer Tribute
        bgPaint.color = Color.rgb(203, 213, 225)
        canvas.drawRect(30f, pageHeight - 45f, pageWidth - 30f, pageHeight - 43.5f, bgPaint)

        val footerPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8f
            isAntiAlias = true
        }

        val footerTributePaint = Paint().apply {
            color = Color.rgb(30, 58, 138)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText(
            "RentFlow • House Rent & Utility Management System",
            30f,
            pageHeight - 30f,
            footerPaint
        )

        canvas.drawText(
            "Developed by Maruf Hasan Rohan",
            pageWidth - 175f,
            pageHeight - 30f,
            footerTributePaint
        )

        document.finishPage(page)

        // Write to file
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val sanitizedMonth = month.replace(" ", "_")
        val pdfFile = File(reportsDir, "RentFlow_Statement_${sanitizedMonth}.pdf")

        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        return pdfFile
    }

    /**
     * Generates an Annual Full-Year Summary PDF Statement for a specific year (e.g. "2026").
     */
    fun generateFullYearReportPdf(
        context: Context,
        year: String,
        bills: List<BillWithRenter>,
        profile: LandlordProfile
    ): File {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(30, 58, 138)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val subPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.5f
            isAntiAlias = true
        }

        val boldSubPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val tableHeaderPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val tableTextPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8f
            isAntiAlias = true
        }

        val tableBoldTextPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val bgPaint = Paint().apply { isAntiAlias = true }

        var y = 35f

        // Document Header
        canvas.drawText("RENTFLOW • ANNUAL FULL YEAR REPORT ($year)", 30f, y, titlePaint)
        y += 15f

        val building = profile.buildingName.ifBlank { "All Properties" }
        val landlord = profile.landlordName.ifBlank { "Landlord" }
        canvas.drawText("Property: $building • Owner: $landlord", 30f, y, boldSubPaint)
        y += 13f

        val dateStr = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.US).format(Date())
        canvas.drawText("Reporting Year: $year   |   Generated: $dateStr", 30f, y, subPaint)
        y += 18f

        bgPaint.color = Color.rgb(203, 213, 225)
        canvas.drawRect(30f, y, pageWidth - 30f, y + 1.5f, bgPaint)
        y += 15f

        // Year KPI Calculations
        val yearBills = bills.filter { it.bill.billMonth.endsWith(year) }
        val totalExpected = yearBills.sumOf { it.bill.totalAmount }
        val totalCollected = yearBills.sumOf { it.bill.paidAmount }
        val totalPending = (totalExpected - totalCollected).coerceAtLeast(0.0)
        val sym = profile.currencySymbol

        val cardWidth = 125f
        val cardHeight = 44f
        val gap = 12f
        var startX = 30f

        fun drawKpi(label: String, amountStr: String, sub: String, bgColor: Int, textColor: Int, x: Float) {
            bgPaint.color = bgColor
            canvas.drawRoundRect(RectF(x, y, x + cardWidth, y + cardHeight), 8f, 8f, bgPaint)

            val lp = Paint().apply { color = textColor; textSize = 7.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val vp = Paint().apply { color = textColor; textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val sp = Paint().apply { color = textColor; textSize = 7f; isAntiAlias = true }

            canvas.drawText(label, x + 8f, y + 13f, lp)
            canvas.drawText(amountStr, x + 8f, y + 27f, vp)
            canvas.drawText(sub, x + 8f, y + 38f, sp)
        }

        drawKpi("ANNUAL EXPECTED", SmsSenderHelper.formatCurrency(totalExpected, sym), "${yearBills.size} bills in $year", Color.rgb(224, 231, 255), Color.rgb(30, 58, 138), startX)
        startX += cardWidth + gap
        drawKpi("ANNUAL INCOME", SmsSenderHelper.formatCurrency(totalCollected, sym), "Total collected", Color.rgb(220, 252, 231), Color.rgb(22, 101, 52), startX)
        startX += cardWidth + gap
        drawKpi("UNPAID ARREARS", SmsSenderHelper.formatCurrency(totalPending, sym), "Pending dues", Color.rgb(254, 226, 226), Color.rgb(153, 27, 27), startX)
        startX += cardWidth + gap
        val ratePercent = if (totalExpected > 0) ((totalCollected / totalExpected) * 100).toInt() else 0
        drawKpi("COLLECTION EFFICIENCY", "$ratePercent%", "Yearly Performance", Color.rgb(254, 243, 199), Color.rgb(146, 64, 14), startX)

        y += cardHeight + 20f

        // Table Header
        bgPaint.color = Color.rgb(30, 41, 59)
        canvas.drawRoundRect(RectF(30f, y, pageWidth - 30f, y + 20f), 4f, 4f, bgPaint)

        canvas.drawText("Month", 35f, y + 13f, tableHeaderPaint)
        canvas.drawText("Bills", 110f, y + 13f, tableHeaderPaint)
        canvas.drawText("Rent", 155f, y + 13f, tableHeaderPaint)
        canvas.drawText("Electricity", 215f, y + 13f, tableHeaderPaint)
        canvas.drawText("Gas / Water", 280f, y + 13f, tableHeaderPaint)
        canvas.drawText("Total Billed", 350f, y + 13f, tableHeaderPaint)
        canvas.drawText("Collected", 420f, y + 13f, tableHeaderPaint)
        canvas.drawText("Pending", 485f, y + 13f, tableHeaderPaint)
        canvas.drawText("Rate", 540f, y + 13f, tableHeaderPaint)

        y += 22f

        val monthNames = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        var mIndex = 0
        for (m in monthNames) {
            val monthKey = "$m $year"
            val mBills = yearBills.filter { it.bill.billMonth.equals(monthKey, ignoreCase = true) }

            if (mIndex % 2 == 1) {
                bgPaint.color = Color.rgb(248, 250, 252)
                canvas.drawRect(30f, y, pageWidth - 30f, y + 18f, bgPaint)
            }

            val mRent = mBills.sumOf { it.bill.mainRent }
            val mElec = mBills.sumOf { it.bill.electricityBill }
            val mGasWater = mBills.sumOf { it.bill.gasBill + it.bill.waterBill + it.bill.serviceCharge }
            val mTotal = mBills.sumOf { it.bill.totalAmount }
            val mPaid = mBills.sumOf { it.bill.paidAmount }
            val mDue = (mTotal - mPaid).coerceAtLeast(0.0)
            val mRate = if (mTotal > 0) ((mPaid / mTotal) * 100).toInt() else 0

            canvas.drawText(m, 35f, y + 12f, tableBoldTextPaint)
            canvas.drawText("${mBills.size}", 110f, y + 12f, tableTextPaint)
            canvas.drawText(if (mRent > 0) SmsSenderHelper.formatCurrency(mRent, "") else "-", 155f, y + 12f, tableTextPaint)
            canvas.drawText(if (mElec > 0) SmsSenderHelper.formatCurrency(mElec, "") else "-", 215f, y + 12f, tableTextPaint)
            canvas.drawText(if (mGasWater > 0) SmsSenderHelper.formatCurrency(mGasWater, "") else "-", 280f, y + 12f, tableTextPaint)
            canvas.drawText(if (mTotal > 0) SmsSenderHelper.formatCurrency(mTotal, "") else "-", 350f, y + 12f, tableBoldTextPaint)
            canvas.drawText(if (mPaid > 0) SmsSenderHelper.formatCurrency(mPaid, "") else "-", 420f, y + 12f, tableTextPaint)
            canvas.drawText(if (mDue > 0) SmsSenderHelper.formatCurrency(mDue, "") else "0", 485f, y + 12f, tableTextPaint)
            canvas.drawText("$mRate%", 540f, y + 12f, tableBoldTextPaint)

            y += 18f
            mIndex++
        }

        // Summary Totals Row
        y += 4f
        bgPaint.color = Color.rgb(226, 232, 240)
        canvas.drawRect(30f, y, pageWidth - 30f, y + 20f, bgPaint)

        canvas.drawText("YEAR $year TOTALS:", 35f, y + 13f, tableBoldTextPaint)
        canvas.drawText("${yearBills.size}", 110f, y + 13f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(yearBills.sumOf { it.bill.mainRent }, sym), 155f, y + 13f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalExpected, sym), 350f, y + 13f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalCollected, sym), 420f, y + 13f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalPending, sym), 485f, y + 13f, tableBoldTextPaint)
        canvas.drawText("$ratePercent%", 540f, y + 13f, tableBoldTextPaint)

        // Footer Tribute
        bgPaint.color = Color.rgb(203, 213, 225)
        canvas.drawRect(30f, pageHeight - 45f, pageWidth - 30f, pageHeight - 43.5f, bgPaint)

        val footerPaint = Paint().apply { color = Color.rgb(100, 116, 139); textSize = 8f; isAntiAlias = true }
        val footerTributePaint = Paint().apply { color = Color.rgb(30, 58, 138); textSize = 8.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        canvas.drawText("RentFlow • Annual Financial Statement", 30f, pageHeight - 30f, footerPaint)
        canvas.drawText("Developed by Maruf Hasan Rohan", pageWidth - 175f, pageHeight - 30f, footerTributePaint)

        document.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val pdfFile = File(reportsDir, "RentFlow_Annual_${year}.pdf")
        FileOutputStream(pdfFile).use { out -> document.writeTo(out) }
        document.close()
        return pdfFile
    }

    /**
     * Generates an Individual Flat Timeline PDF Report, highlighting tenant details
     * and any tenant change / move-in / move-out transitions across the selected timeline.
     */
    fun generateFlatTimelineReportPdf(
        context: Context,
        unitName: String,
        propertyName: String,
        timelineFrom: String,
        timelineTo: String,
        tenants: List<com.example.data.model.Renter>,
        bills: List<BillWithRenter>,
        profile: LandlordProfile
    ): File {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(30, 58, 138)
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val subPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9f
            isAntiAlias = true
        }

        val boldSubPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val tableHeaderPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val tableTextPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8f
            isAntiAlias = true
        }

        val tableBoldTextPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val bgPaint = Paint().apply { isAntiAlias = true }

        var y = 35f

        fun drawFlatHeader(c: Canvas) {
            c.drawText("RENTFLOW • INDIVIDUAL FLAT REPORT", 30f, y, titlePaint)
            y += 15f

            c.drawText("Unit / Flat: $unitName • Property: $propertyName • Landlord: ${profile.landlordName.ifBlank { "Owner" }}", 30f, y, boldSubPaint)
            y += 13f

            val dateStr = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.US).format(Date())
            c.drawText("Timeline: $timelineFrom to $timelineTo   |   Generated: $dateStr", 30f, y, subPaint)
            y += 16f

            bgPaint.color = Color.rgb(203, 213, 225)
            c.drawRect(30f, y, pageWidth - 30f, y + 1.5f, bgPaint)
            y += 14f
        }

        drawFlatHeader(canvas)

        // 1. Tenant Chronology & Tenant Change Details Section
        val hasTenantChange = tenants.size > 1 || tenants.any { !it.isActive }

        bgPaint.color = if (hasTenantChange) Color.rgb(254, 243, 199) else Color.rgb(241, 245, 249)
        val boxHeight = if (tenants.size > 1) (28f + (tenants.size * 18f) + 16f) else 44f
        canvas.drawRoundRect(RectF(30f, y, pageWidth - 30f, y + boxHeight), 6f, 6f, bgPaint)

        val sectionTitlePaint = Paint().apply {
            color = if (hasTenantChange) Color.rgb(146, 64, 14) else Color.rgb(30, 41, 59)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val tenantInfoPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8f
            isAntiAlias = true
        }
        val boldTenantInfoPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        var boxY = y + 14f
        if (hasTenantChange && tenants.size > 1) {
            canvas.drawText("⚠️ TENANT OCCUPANCY HISTORY & CHANGE RECORD IN THIS TIMELINE:", 38f, boxY, sectionTitlePaint)
            boxY += 14f

            tenants.forEachIndexed { idx, t ->
                val statusText = if (t.isActive) "ACTIVE OCCUPANT" else "VACATED / MOVED OUT (Leave Date: ${t.leaveDate.ifBlank { "Recorded" }})"
                val agreement = if (t.startDate.isNotBlank()) " | Move-in: ${t.startDate}" else ""
                val line = "${idx + 1}. ${t.name} (Phone: ${t.phone}$agreement) — Status: $statusText"
                canvas.drawText(line, 42f, boxY, boldTenantInfoPaint)
                boxY += 16f
            }

            // Explicit tenant change note
            val prevTenant = tenants.firstOrNull { !it.isActive }
            val newTenant = tenants.firstOrNull { it.isActive }
            if (prevTenant != null && newTenant != null) {
                canvas.drawText("Tenant Transition: '${prevTenant.name}' vacated on ${prevTenant.leaveDate.ifBlank { "Move-out" }} → '${newTenant.name}' registered & moved in on ${newTenant.startDate.ifBlank { "Move-in" }}.", 42f, boxY, tenantInfoPaint)
            }
        } else {
            val t = tenants.firstOrNull()
            if (t != null) {
                canvas.drawText("FLAT TENANT INFORMATION:", 38f, boxY, sectionTitlePaint)
                boxY += 13f
                val status = if (t.isActive) "Currently Active" else "Vacated on ${t.leaveDate}"
                canvas.drawText("Tenant: ${t.name} • Phone: ${t.phone} • Agreement: ${t.startDate.ifBlank { "N/A" }} • Status: $status", 42f, boxY, boldTenantInfoPaint)
            } else {
                canvas.drawText("FLAT OCCUPANCY: No active registered tenant in this timeline.", 38f, boxY, sectionTitlePaint)
            }
        }

        y += boxHeight + 14f

        // Financial KPI Cards for this flat
        val totalExpected = bills.sumOf { it.bill.totalAmount }
        val totalCollected = bills.sumOf { it.bill.paidAmount }
        val totalPending = (totalExpected - totalCollected).coerceAtLeast(0.0)
        val sym = profile.currencySymbol

        val cardWidth = 125f
        val cardHeight = 40f
        val gap = 12f
        var startX = 30f

        fun drawKpi(label: String, amountStr: String, sub: String, bgColor: Int, textColor: Int, x: Float) {
            bgPaint.color = bgColor
            canvas.drawRoundRect(RectF(x, y, x + cardWidth, y + cardHeight), 6f, 6f, bgPaint)

            val lp = Paint().apply { color = textColor; textSize = 7f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val vp = Paint().apply { color = textColor; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
            val sp = Paint().apply { color = textColor; textSize = 6.5f; isAntiAlias = true }

            canvas.drawText(label, x + 8f, y + 12f, lp)
            canvas.drawText(amountStr, x + 8f, y + 25f, vp)
            canvas.drawText(sub, x + 8f, y + 35f, sp)
        }

        drawKpi("TOTAL BILLED", SmsSenderHelper.formatCurrency(totalExpected, sym), "${bills.size} statements", Color.rgb(224, 231, 255), Color.rgb(30, 58, 138), startX)
        startX += cardWidth + gap
        drawKpi("TOTAL COLLECTED", SmsSenderHelper.formatCurrency(totalCollected, sym), "Total paid", Color.rgb(220, 252, 231), Color.rgb(22, 101, 52), startX)
        startX += cardWidth + gap
        drawKpi("OUTSTANDING DUE", SmsSenderHelper.formatCurrency(totalPending, sym), "Arrears due", Color.rgb(254, 226, 226), Color.rgb(153, 27, 27), startX)
        startX += cardWidth + gap
        val ratePercent = if (totalExpected > 0) ((totalCollected / totalExpected) * 100).toInt() else 0
        drawKpi("COLLECTION RATE", "$ratePercent%", "Timeline Record", Color.rgb(254, 243, 199), Color.rgb(146, 64, 14), startX)

        y += cardHeight + 16f

        // Table Header
        fun drawTableHeader(c: Canvas) {
            bgPaint.color = Color.rgb(30, 41, 59)
            c.drawRoundRect(RectF(30f, y, pageWidth - 30f, y + 20f), 4f, 4f, bgPaint)

            c.drawText("Bill Month", 35f, y + 13f, tableHeaderPaint)
            c.drawText("Tenant Name", 110f, y + 13f, tableHeaderPaint)
            c.drawText("Main Rent", 210f, y + 13f, tableHeaderPaint)
            c.drawText("Electricity", 270f, y + 13f, tableHeaderPaint)
            c.drawText("Gas / Wtr", 330f, y + 13f, tableHeaderPaint)
            c.drawText("Total Due", 390f, y + 13f, tableHeaderPaint)
            c.drawText("Paid", 445f, y + 13f, tableHeaderPaint)
            c.drawText("Pending", 495f, y + 13f, tableHeaderPaint)
            c.drawText("Status", 545f, y + 13f, tableHeaderPaint)

            y += 22f
        }

        drawTableHeader(canvas)

        // Bills Rows
        var rowIndex = 0
        for (item in bills) {
            if (y > pageHeight - 65f) {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = 35f
                drawFlatHeader(canvas)
                drawTableHeader(canvas)
            }

            val b = item.bill
            val r = item.renter

            if (rowIndex % 2 == 1) {
                bgPaint.color = Color.rgb(248, 250, 252)
                canvas.drawRect(30f, y, pageWidth - 30f, y + 18f, bgPaint)
            }

            canvas.drawText(b.billMonth, 35f, y + 12f, tableBoldTextPaint)
            canvas.drawText(r.name.take(16), 110f, y + 12f, tableTextPaint)
            canvas.drawText(SmsSenderHelper.formatCurrency(b.mainRent, ""), 210f, y + 12f, tableTextPaint)
            canvas.drawText(if (b.electricityBill > 0) SmsSenderHelper.formatCurrency(b.electricityBill, "") else "-", 270f, y + 12f, tableTextPaint)
            val gasWater = b.gasBill + b.waterBill + b.serviceCharge
            canvas.drawText(if (gasWater > 0) SmsSenderHelper.formatCurrency(gasWater, "") else "-", 330f, y + 12f, tableTextPaint)
            canvas.drawText(SmsSenderHelper.formatCurrency(b.totalAmount, ""), 390f, y + 12f, tableBoldTextPaint)
            canvas.drawText(if (b.paidAmount > 0) SmsSenderHelper.formatCurrency(b.paidAmount, "") else "-", 445f, y + 12f, tableTextPaint)
            val pendingDue = (b.totalAmount - b.paidAmount).coerceAtLeast(0.0)
            canvas.drawText(if (pendingDue > 0) SmsSenderHelper.formatCurrency(pendingDue, "") else "0", 495f, y + 12f, tableTextPaint)

            val isPaid = b.status == "PAID"
            val statusColor = if (isPaid) Color.rgb(22, 101, 52) else Color.rgb(185, 28, 28)
            val statusBg = if (isPaid) Color.rgb(220, 252, 231) else Color.rgb(254, 226, 226)

            bgPaint.color = statusBg
            canvas.drawRoundRect(RectF(542f, y + 2f, 575f, y + 15f), 3f, 3f, bgPaint)

            val statusTextPaint = Paint().apply {
                color = statusColor
                textSize = 7f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText(if (isPaid) "PAID" else "DUE", 546f, y + 11f, statusTextPaint)

            y += 18f
            rowIndex++
        }

        // Summary row at table bottom
        y += 4f
        bgPaint.color = Color.rgb(226, 232, 240)
        canvas.drawRect(30f, y, pageWidth - 30f, y + 18f, bgPaint)

        canvas.drawText("TOTAL (${bills.size} Statements):", 35f, y + 12f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalExpected, sym), 390f, y + 12f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalCollected, sym), 445f, y + 12f, tableBoldTextPaint)
        canvas.drawText(SmsSenderHelper.formatCurrency(totalPending, sym), 495f, y + 12f, tableBoldTextPaint)

        // Footer Tribute
        bgPaint.color = Color.rgb(203, 213, 225)
        canvas.drawRect(30f, pageHeight - 45f, pageWidth - 30f, pageHeight - 43.5f, bgPaint)

        val footerPaint = Paint().apply { color = Color.rgb(100, 116, 139); textSize = 8f; isAntiAlias = true }
        val footerTributePaint = Paint().apply { color = Color.rgb(30, 58, 138); textSize = 8.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        canvas.drawText("RentFlow • Flat Detail Statement", 30f, pageHeight - 30f, footerPaint)
        canvas.drawText("Developed by Maruf Hasan Rohan", pageWidth - 175f, pageHeight - 30f, footerTributePaint)

        document.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val sanitizedUnit = unitName.replace(" ", "_").replace("/", "-")
        val pdfFile = File(reportsDir, "RentFlow_Flat_${sanitizedUnit}_Statement.pdf")
        FileOutputStream(pdfFile).use { out -> document.writeTo(out) }
        document.close()
        return pdfFile
    }

    /**
     * Opens Android system Share Sheet to send or print the PDF.
     */
    fun sharePdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Rent Statement - $title")
            putExtra(
                Intent.EXTRA_TEXT,
                "Please find attached the official House Rent & Utility Statement for $title."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share or Print Statement ($title)"))
    }

    /**
     * Directly views the PDF in Google Drive Viewer or Android system PDF viewer.
     */
    fun viewPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open PDF Statement"))
    }
}
