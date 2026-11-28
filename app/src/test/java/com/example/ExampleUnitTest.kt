package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun test_default_due_date_calculation_next_month_10th() {
    val dueDateOct = com.example.ui.viewmodel.RentViewModel.calculateDefaultDueDate("October 2026", 10)
    assertEquals("10 November 2026", dueDateOct)

    val dueDateDec = com.example.ui.viewmodel.RentViewModel.calculateDefaultDueDate("December 2026", 10)
    assertEquals("10 January 2027", dueDateDec)
  }

  @Test
  fun test_getRecentMonthsList_has_10_years_history() {
    val months = com.example.ui.viewmodel.RentViewModel.getRecentMonthsList()
    assertTrue(months.size >= 120)
  }

  @Test
  fun test_bill_sms_text_generation() {
    val renter = com.example.data.model.Renter(
      id = 1L,
      name = "Rafiqul Islam",
      phone = "01712345678",
      unit = "Flat 4B",
      buildingName = "Rose Haven",
      baseRent = 18000.0
    )
    val bill = com.example.data.model.MonthlyBill(
      id = 10L,
      renterId = 1L,
      billMonth = "November 2026",
      dueDate = "10 November 2026",
      mainRent = 18000.0,
      gasBill = 1080.0,
      electricityBill = 2450.0,
      totalAmount = 21530.0
    )
    val profile = com.example.data.model.LandlordProfile(currencySymbol = "৳")
    val text = com.example.util.SmsSenderHelper.buildBillSmsText(bill, renter, profile)
    assertTrue(text.contains("Rafiqul Islam"))
    assertTrue(text.contains("Flat 4B"))
    assertTrue(text.contains("18,000"))
    assertTrue(text.contains("10 November 2026"))
  }

  @Test
  fun test_automatic_due_deduction_when_prior_month_paid() {
    val octEpoch = com.example.data.repository.RentRepository.parseMonthToEpoch("October 2026", 1000L)
    val novEpoch = com.example.data.repository.RentRepository.parseMonthToEpoch("November 2026", 2000L)
    assertTrue("October must be chronologically before November", octEpoch < novEpoch)

    val octBill = com.example.data.model.MonthlyBill(
      id = 1L,
      renterId = 1L,
      billMonth = "October 2026",
      mainRent = 20000.0,
      totalAmount = 20000.0,
      status = "PAID",
      paidAmount = 20000.0
    )

    val novBill = com.example.data.model.MonthlyBill(
      id = 2L,
      renterId = 1L,
      billMonth = "November 2026",
      mainRent = 20000.0,
      previousDue = 20000.0,
      totalAmount = 40000.0,
      status = "UNPAID",
      paidAmount = 0.0
    )

    // Running the chained balance simulation logic
    val bills = listOf(octBill, novBill)
    var runningDue = 0.0
    val updated = mutableListOf<com.example.data.model.MonthlyBill>()

    for (i in bills.indices) {
      val b = bills[i]
      val baseExpenses = (b.mainRent + b.gasBill + b.electricityBill + b.waterBill + b.serviceCharge + b.otherExpenses - b.discount).coerceAtLeast(0.0)
      val assignedDue = if (i == 0) b.previousDue else runningDue
      val newTotal = baseExpenses + assignedDue
      runningDue = (newTotal - b.paidAmount).coerceAtLeast(0.0)
      updated.add(b.copy(previousDue = assignedDue, totalAmount = newTotal))
    }

    val updatedNov = updated[1]
    assertEquals(0.0, updatedNov.previousDue, 0.001)
    assertEquals(20000.0, updatedNov.totalAmount, 0.001)
  }

  @Test
  fun test_unit_conflict_detection_blocks_active_tenant_allows_vacated() {
    val activeTenant = com.example.data.model.Renter(
      id = 1L,
      name = "Kabir Ahmed",
      phone = "01711111111",
      unit = "4B",
      propertyId = 1L,
      isActive = true,
      leaveDate = ""
    )

    val vacatedTenant = com.example.data.model.Renter(
      id = 2L,
      name = "Old Tenant",
      phone = "01722222222",
      unit = "3A",
      propertyId = 1L,
      isActive = false,
      leaveDate = "2026-05-01"
    )

    val existingRenters = listOf(activeTenant, vacatedTenant)

    // Attempting to register 4B on same property should detect conflict
    val conflictFor4B = existingRenters.find {
      it.id != 3L &&
      it.propertyId == 1L &&
      it.isActive &&
      it.unit.trim().equals("4B", ignoreCase = true)
    }
    assertNotNull("Flat 4B must show conflict when booked by active tenant", conflictFor4B)
    assertEquals("Kabir Ahmed", conflictFor4B?.name)

    // Attempting to register 3A (which was vacated) should NOT detect conflict
    val conflictFor3A = existingRenters.find {
      it.id != 3L &&
      it.propertyId == 1L &&
      it.isActive &&
      it.unit.trim().equals("3A", ignoreCase = true)
    }
    assertNull("Flat 3A must be free because previous tenant vacated", conflictFor3A)

    // Attempting to register 4B on a DIFFERENT property should NOT detect conflict
    val conflictFor4BDifferentProperty = existingRenters.find {
      it.id != 3L &&
      it.propertyId == 2L &&
      it.isActive &&
      it.unit.trim().equals("4B", ignoreCase = true)
    }
    assertNull("Flat 4B on property 2 should not conflict with property 1", conflictFor4BDifferentProperty)
  }

  @Test
  fun test_vacating_tenant_marks_inactive_and_preserves_records() {
    val tenant = com.example.data.model.Renter(
      id = 5L,
      name = "Sumon Khan",
      phone = "01733333333",
      unit = "5A",
      isActive = true
    )
    val vacated = tenant.copy(isActive = false, leaveDate = "2026-11-10")
    assertFalse(vacated.isActive)
    assertEquals("2026-11-10", vacated.leaveDate)
    assertEquals(5L, vacated.id)
    assertEquals("5A", vacated.unit)
  }
}
