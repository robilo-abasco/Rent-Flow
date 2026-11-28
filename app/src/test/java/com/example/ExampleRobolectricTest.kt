package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LandlordProfile
import com.example.data.model.MonthlyBill
import com.example.data.model.Property
import com.example.data.model.Renter
import com.example.util.InternetSmsDispatcher
import com.example.util.SmsSenderHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app_name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("RentFlow", appName)
    }

    @Test
    fun `test bill sms text generation contains all utility expenses`() {
        val renter = Renter(
            id = 1L,
            name = "Rafiqul Islam",
            phone = "01712345678",
            unit = "Flat 4B",
            buildingName = "Rose Haven",
            baseRent = 18000.0
        )

        val bill = MonthlyBill(
            id = 10L,
            renterId = 1L,
            billMonth = "November 2026",
            dueDate = "10 November 2026",
            mainRent = 18000.0,
            gasBill = 1080.0,
            electricityBill = 2450.0,
            electricityDetails = "150 units",
            waterBill = 600.0,
            serviceCharge = 800.0,
            otherExpenses = 500.0,
            otherDescription = "Lift maintenance",
            totalAmount = 23430.0
        )

        val profile = LandlordProfile(
            currencySymbol = "৳",
            landlordPhone = "01811223344"
        )

        val smsText = SmsSenderHelper.buildBillSmsText(bill, renter, profile)

        assertTrue("SMS should contain tenant name", smsText.contains("Rafiqul Islam"))
        assertTrue("SMS should contain unit", smsText.contains("Flat 4B"))
        assertTrue("SMS should contain main rent", smsText.contains("18,000"))
        assertTrue("SMS should contain electricity", smsText.contains("2,450"))
        assertTrue("SMS should contain gas", smsText.contains("1,080"))
        assertTrue("SMS should contain water & service", smsText.contains("600"))
        assertTrue("SMS should contain other expense description", smsText.contains("Lift maintenance"))
        assertTrue("SMS should contain total amount due", smsText.contains("23,430"))
        assertTrue("SMS should contain due date", smsText.contains("10 November 2026"))
    }

    @Test
    fun `test internet message text contains House Rent sender and internal number`() {
        val renter = Renter(
            id = 2L,
            name = "Sarah Khan",
            phone = "01912345678",
            unit = "Apt 5A",
            buildingName = "Green Valley Villa",
            propertyId = 1L
        )

        val bill = MonthlyBill(
            id = 11L,
            renterId = 2L,
            billMonth = "November 2026",
            dueDate = "10 November 2026",
            mainRent = 20000.0,
            gasBill = 1080.0,
            electricityBill = 1900.0,
            totalAmount = 22980.0
        )

        val profile = LandlordProfile(
            internetSenderTitle = "House Rent",
            internetSenderNumber = "HOUSE-RENT-880"
        )

        val internetMsg = InternetSmsDispatcher.buildInternetMessageText(bill, renter, profile)

        assertTrue("Message should contain House Rent title", internetMsg.contains("HOUSE RENT"))
        assertTrue("Message should contain internal sender number", internetMsg.contains("HOUSE-RENT-880"))
        assertTrue("Message should mention Internet Dispatch", internetMsg.contains("Internet Dispatch"))
        assertTrue("Message should contain total amount", internetMsg.contains("22,980"))
    }

    @Test
    fun `test default due date is 10th of following month for any given billing month`() {
        val calculatedOct = com.example.ui.viewmodel.RentViewModel.calculateDefaultDueDate("October 2026", 10)
        assertEquals("10 November 2026", calculatedOct)

        val calculatedDec = com.example.ui.viewmodel.RentViewModel.calculateDefaultDueDate("December 2026", 10)
        assertEquals("10 January 2027", calculatedDec)
    }

    @Test
    fun `test getRecentMonthsList supports 10 years of rolling history`() {
        val monthsList = com.example.ui.viewmodel.RentViewModel.getRecentMonthsList()
        assertTrue("Months list should support at least 120 months for 10-year rolling history", monthsList.size >= 120)
    }
}
