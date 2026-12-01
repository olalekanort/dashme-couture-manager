package com.example

import com.example.data.local.entity.BusinessSettingsEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.OrderPaymentEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.PaymentType
import com.example.data.local.model.MeasurementTemplates
import com.example.data.local.model.OrderWithDetails
import com.example.util.Formatters
import com.example.util.PdfAndCsvExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashmePureUnitTest {

    @Test
    fun `female and male measurement templates include all required categories`() {
        assertEquals(8, MeasurementTemplates.femaleCategories.size)
        assertEquals(2, MeasurementTemplates.maleCategories.size)

        val blouseFields = MeasurementTemplates.fieldsFor("FEMALE", "BLOUSE / TOP").map { it.fieldName }
        assertTrue(blouseFields.contains("Nipple to nipple"))
        assertTrue(blouseFields.contains("Under bust"))
        assertTrue(blouseFields.contains("Bust line"))

        val corsetFields = MeasurementTemplates.fieldsFor("FEMALE", "CORSET").map { it.fieldName }
        assertTrue(corsetFields.contains("Overbust"))
        assertTrue(corsetFields.contains("Shoulder to bust point"))
        assertTrue(corsetFields.contains("Corset length"))

        val jumpsuitFields = MeasurementTemplates.fieldsFor("FEMALE", "JUMPSUIT").map { it.fieldName }
        assertTrue(jumpsuitFields.contains("Crotch depth"))
        assertTrue(jumpsuitFields.contains("Waist to hip"))

        val senatorFields = MeasurementTemplates.fieldsFor("MALE", "TOP / SHIRT / SENATOR").map { it.fieldName }
        assertTrue(senatorFields.contains("Chest"))
        assertTrue(senatorFields.contains("Across back"))
        assertTrue(senatorFields.contains("Wrist round"))
    }

    @Test
    fun `order balance payment status and overdue detection calculate accurately`() {
        val now = 1_750_000_000_000L
        val customer = CustomerEntity(id = 1, customerNumber = "DC-CUS-0001", fullName = "Ngozi Eze", phoneNumber = "08012345678")
        val order = OrderEntity(
            id = 10,
            orderNumber = "DC-ORD-0001",
            customerId = 1,
            garmentCategory = "GOWN / KAFTAN",
            garmentStyleName = "Silk A-Line Gown",
            agreedPrice = 85_000.0,
            deliveryDate = now - 86_400_000L, // yesterday -> overdue
            status = OrderStatus.STITCHING
        )
        val p1 = OrderPaymentEntity(id = 1, orderId = 10, customerId = 1, amount = 35_000.0, paymentMethod = PaymentMethod.CASH, paymentType = PaymentType.ADVANCE)
        val p2 = OrderPaymentEntity(id = 2, orderId = 10, customerId = 1, amount = 50_000.0, paymentMethod = PaymentMethod.BANK_TRANSFER, paymentType = PaymentType.FINAL)

        val partialOrder = OrderWithDetails(order, customer, null, emptyList(), listOf(p1), emptyList())
        assertEquals(35_000.0, partialOrder.totalPaid, 0.01)
        assertEquals(50_000.0, partialOrder.outstandingBalance, 0.01)
        assertEquals("Partially Paid", partialOrder.paymentStatusLabel)
        assertTrue(partialOrder.isOverdue(now))

        val paidDeliveredOrder = OrderWithDetails(
            order.copy(status = OrderStatus.DELIVERED),
            customer,
            null,
            emptyList(),
            listOf(p1, p2),
            emptyList()
        )
        assertEquals(85_000.0, paidDeliveredOrder.totalPaid, 0.01)
        assertEquals(0.0, paidDeliveredOrder.outstandingBalance, 0.01)
        assertEquals("Fully Paid", paidDeliveredOrder.paymentStatusLabel)
        assertFalse(paidDeliveredOrder.isOverdue(now))
    }

    @Test
    fun `naira currency unit conversion and csv escaping behave accurately`() {
        assertEquals("₦45,000", Formatters.currency(45000.0, "₦"))
        assertEquals(25.4, Formatters.convertInchesToCm(10.0), 0.01)
        assertEquals(10.0, Formatters.convertCmToInches(25.4), 0.01)

        val csv = PdfAndCsvExporter.buildCsvContent(
            listOf("Customer", "Notes"),
            listOf(listOf("Ada, Obi", "Needs \"gold\" buttons"))
        )
        assertTrue(csv.contains("\"Ada, Obi\""))
        assertTrue(csv.contains("\"Needs \"\"gold\"\" buttons\""))
    }

    @Test
    fun `financial net cash summary whatsapp url and business defaults behave accurately`() {
        val defaults = BusinessSettingsEntity()
        assertEquals("Dashme Couture", defaults.businessName)
        assertEquals("Create. Manage. Deliver.", defaults.tagline)
        assertEquals("₦", defaults.currencySymbol)
        assertEquals("DC-CUS", defaults.customerPrefix)
        assertEquals("DC-ORD", defaults.orderPrefix)
        assertEquals("DC-RCT", defaults.receiptPrefix)

        val payments = listOf(
            OrderPaymentEntity(orderId = 1, customerId = 1, amount = 75_000.0, paymentMethod = PaymentMethod.BANK_TRANSFER, paymentType = PaymentType.ADVANCE),
            OrderPaymentEntity(orderId = 2, customerId = 2, amount = 45_000.0, paymentMethod = PaymentMethod.POS, paymentType = PaymentType.INSTALMENT)
        )
        val expenses = listOf(
            ExpenseEntity(category = "ELECTRICITY", amount = 18_500.0, description = "Fuel"),
            ExpenseEntity(category = "FABRIC", amount = 22_000.0, description = "Lining")
        )
        val totalReceived = payments.sumOf { it.amount }
        val totalExpenses = expenses.sumOf { it.amount }
        val netCash = totalReceived - totalExpenses
        assertEquals(120_000.0, totalReceived, 0.01)
        assertEquals(40_500.0, totalExpenses, 0.01)
        assertEquals(79_500.0, netCash, 0.01)

        val waUrl = Formatters.buildWhatsAppUrl("0803 123 4567", "Hello")
        assertTrue(waUrl.startsWith("https://wa.me/2348031234567"))
    }
}
