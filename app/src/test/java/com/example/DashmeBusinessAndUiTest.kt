package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DashmeDatabase
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryCategory
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.MeasurementFieldEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.PaymentType
import com.example.data.local.entity.StaffEntity
import com.example.data.local.entity.StaffRole
import com.example.data.local.model.MeasurementTemplates
import com.example.data.repository.CustomerDeleteOutcome
import com.example.data.repository.DashmeRepository
import com.example.data.repository.OrderCreationInput
import com.example.data.repository.OrderItemInput
import com.example.ui.DashmeMainApp
import com.example.util.BackupManager
import com.example.util.BackupOutcome
import com.example.util.Formatters
import com.example.util.PdfAndCsvExporter
import com.example.util.RestorePreviewResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DashmeBusinessAndUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: DashmeDatabase
    private lateinit var repo: DashmeRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DashmeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DashmeRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `customer creation duplicate check and safe archival`() = runTest {
        repo.ensureSeeded()
        val c1 = repo.saveCustomer(
            fullName = "Amina Bello",
            phoneNumber = "0803 123 4567",
            whatsappNumber = "0803 123 4567",
            address = "Lekki Phase 1, Lagos",
            gender = "Female",
            photoUri = "",
            notes = "Prefers silk lining"
        )
        val c2 = repo.saveCustomer(
            fullName = "Chidi Okafor",
            phoneNumber = "0809-555-1212",
            whatsappNumber = "",
            address = "Wuse II, Abuja",
            gender = "Male",
            photoUri = "",
            notes = ""
        )

        val dup = repo.findDuplicatePhoneCustomer("08031234567")
        assertNotNull(dup)
        assertEquals(c1, dup!!.id)

        // c2 has no orders/payments, so deletion removes permanently
        assertEquals(CustomerDeleteOutcome.Deleted, repo.deleteOrArchiveCustomer(c2))

        // c1 gets an order -> must archive instead of destroying financial records
        repo.createOrder(
            OrderCreationInput(
                customerId = c1,
                garmentCategory = "CORSET",
                garmentStyleName = "Beaded Velvet Corset Gown",
                styleDescription = "Floor length",
                fabricType = "Velvet",
                fabricColour = "Deep Purple",
                fabricQuantity = "5 yards",
                fabricSuppliedBy = "CUSTOMER",
                numberOfGarments = 1,
                sewingPreferences = "Boned bodice",
                specialInstructions = "",
                referenceImagesJson = "[]",
                agreedPrice = 120000.0,
                advancePayment = 50000.0,
                advancePaymentMethod = PaymentMethod.BANK_TRANSFER,
                advancePaymentReference = "TRF-001",
                deliveryDate = System.currentTimeMillis() + 7 * 86_400_000L,
                assignedStaffId = null,
                isUrgent = true,
                items = emptyList()
            )
        )
        assertEquals(CustomerDeleteOutcome.ArchivedDueToHistory, repo.deleteOrArchiveCustomer(c1))
        assertEquals(0, repo.observeActiveCustomers().first().size)
        assertEquals(1, repo.observeAllCustomers().first().size)
    }

    @Test
    fun `measurements multi-garment save copy and unit conversion`() = runTest {
        repo.ensureSeeded()
        val cid = repo.saveCustomer(
            fullName = "Zainab Musa",
            phoneNumber = "08021112233",
            whatsappNumber = "",
            address = "Victoria Island",
            gender = "Female",
            photoUri = "",
            notes = ""
        )

        val blouseFields = MeasurementTemplates.fieldsFor("FEMALE", "BLOUSE / TOP").mapIndexed { i, t ->
            MeasurementFieldEntity(
                measurementId = 0L,
                fieldName = t.fieldName,
                value = if (t.fieldName == "Bust") 38.0 else 16.0,
                sectionName = t.sectionName,
                sortOrder = i
            )
        }
        val m1 = repo.saveMeasurementRecord(
            customerId = cid,
            profileGender = "FEMALE",
            garmentCategoryName = "BLOUSE / TOP",
            unit = "INCHES",
            recordedAt = 1700000000000L,
            fittingNotes = "Slight waist nip",
            fields = blouseFields
        )

        val corsetFields = MeasurementTemplates.fieldsFor("FEMALE", "CORSET").mapIndexed { i, t ->
            MeasurementFieldEntity(
                measurementId = 0L,
                fieldName = t.fieldName,
                value = if (t.fieldName == "Full bust") 96.52 else 70.0,
                sectionName = t.sectionName,
                sortOrder = i
            )
        }
        repo.saveMeasurementRecord(
            customerId = cid,
            profileGender = "FEMALE",
            garmentCategoryName = "CORSET",
            unit = "CM",
            recordedAt = 1700086400000L,
            fittingNotes = "Double boning",
            fields = corsetFields
        )

        val copiedId = repo.copyMeasurementRecord(m1, newRecordedAt = 1700172800000L)
        val records = repo.observeMeasurementsForCustomer(cid).first()
        assertEquals(3, records.size)
        val copied = repo.getMeasurementWithFieldsSync(copiedId)!!
        assertEquals("BLOUSE / TOP", copied.measurement.garmentCategoryName)
        assertEquals("INCHES", copied.measurement.unit)
        assertEquals(38.0, copied.fields.first { it.fieldName == "Bust" }.value, 0.01)
        assertEquals(25.4, Formatters.convertInchesToCm(10.0), 0.01)
    }

    @Test
    fun `orders multiple payments receipts and overpayment guard`() = runTest {
        repo.ensureSeeded()
        val cid = repo.saveCustomer(fullName = "Tolu Adeyemi", phoneNumber = "08050001111", whatsappNumber = "", address = "", gender = "Female", photoUri = "", notes = "")
        val orderId = repo.createOrder(
            OrderCreationInput(
                customerId = cid,
                garmentCategory = "GOWN / KAFTAN",
                garmentStyleName = "Aso-Ebi Reception Gown",
                styleDescription = "Mermaid lace",
                fabricType = "Lace",
                fabricColour = "Gold",
                fabricQuantity = "6 yards",
                fabricSuppliedBy = "SHOP",
                numberOfGarments = 2,
                sewingPreferences = "",
                specialInstructions = "",
                referenceImagesJson = "[]",
                agreedPrice = 150000.0,
                advancePayment = 60000.0,
                advancePaymentMethod = PaymentMethod.POS,
                advancePaymentReference = "POS-10",
                deliveryDate = System.currentTimeMillis() + 5 * 86_400_000L,
                assignedStaffId = null,
                isUrgent = false,
                items = listOf(
                    OrderItemInput("Main Lace Gown", "GOWN / KAFTAN", 1, 120000.0, "Gold Lace", ""),
                    OrderItemInput("Headtie Gele", "ACCESSORY", 1, 30000.0, "Aso-Oke", "")
                )
            )
        )

        repo.updateOrderStatus(orderId, OrderStatus.STITCHING, "Bodice assembled")
        val afterAdvance = db.orderDao().getOrderWithDetailsSync(orderId)!!
        assertEquals(OrderStatus.STITCHING, afterAdvance.order.status)
        assertEquals(90000.0, afterAdvance.outstandingBalance, 0.01)

        // Instalment payment
        val receiptId2 = repo.recordOrderPayment(
            orderId = orderId,
            amount = 40000.0,
            paymentMethod = PaymentMethod.BANK_TRANSFER,
            paymentType = PaymentType.INSTALMENT,
            paymentDate = System.currentTimeMillis(),
            reference = "GTB-202",
            notes = "Second instalment",
            overpaymentConfirmed = false
        )
        val receipt2 = db.orderDao().getReceiptByIdSync(receiptId2)!!
        assertEquals(90000.0, receipt2.previousBalance, 0.01)
        assertEquals(40000.0, receipt2.amount, 0.01)
        assertEquals(50000.0, receipt2.newBalance, 0.01)
        assertEquals("Tolu Adeyemi", receipt2.customerName)

        // Overpayment without confirmation must throw
        var threwOverpayment = false
        try {
            repo.recordOrderPayment(
                orderId = orderId,
                amount = 60000.0,
                paymentMethod = PaymentMethod.CASH,
                paymentType = PaymentType.FINAL,
                paymentDate = System.currentTimeMillis(),
                reference = "",
                notes = "",
                overpaymentConfirmed = false
            )
        } catch (e: IllegalStateException) {
            threwOverpayment = true
        }
        assertTrue(threwOverpayment)

        // Verify receipt & CSV file export (native Skia PdfDocument requires device/emulator runtime)
        val settings = repo.getSettingsSync()
        assertTrue(receipt2.receiptNumber.startsWith(settings.receiptPrefix))
        assertEquals("₦40,000", Formatters.currency(receipt2.amount, settings.currencySymbol))
        val csvFile = PdfAndCsvExporter.generateCsvToFile(
            context = context,
            prefix = "Receipts",
            headers = listOf("ReceiptNo", "Customer", "Previous", "Paid", "NewBalance"),
            rows = listOf(
                listOf(
                    receipt2.receiptNumber,
                    receipt2.customerName,
                    receipt2.previousBalance.toString(),
                    receipt2.amount.toString(),
                    receipt2.newBalance.toString()
                )
            )
        )
        assertTrue(csvFile.exists() && csvFile.readText().contains(receipt2.receiptNumber))
    }

    @Test
    fun `inventory staff attendance expenses and encrypted backup restore`() = runTest {
        repo.ensureSeeded()
        val staffId = repo.saveStaff(
            StaffEntity(
                fullName = "Kemi Apprentice",
                phoneNumber = "08123456789",
                role = StaffRole.APPRENTICE,
                learningProgress = 65
            )
        )
        val attId = repo.recordAttendance(
            AttendanceEntity(
                staffId = staffId,
                dateMillis = Formatters.startOfDayMillis(),
                checkInTimeMinutes = 10 * 60 + 25,
                status = AttendanceStatus.LATE,
                permissionBeforeDeadline = false,
                lateActionType = "FINE_PENDING",
                fineAmount = 1000.0,
                fineConfirmedByOwner = false,
                notes = "Traffic"
            )
        )
        repo.confirmAttendanceFine(attId, 1000.0)

        val invId = repo.addInventoryItem(
            InventoryItemEntity(
                itemName = "Swiss Voile Lace",
                category = InventoryCategory.LACE,
                quantity = 20.0,
                unit = "Yards",
                purchasePrice = 8500.0,
                minimumStockLevel = 6.0
            ),
            "Opening stock"
        )
        repo.recordInventoryMovement(invId, "USAGE", 15.0, 0.0, null, "Used for bridal order")
        val invState = repo.observeInventoryWithTransactions().first().first()
        assertEquals(5.0, invState.item.quantity, 0.01)
        assertTrue(invState.isLowStock)
        assertEquals(2, invState.transactions.size)

        repo.saveExpense(
            ExpenseEntity(
                category = ExpenseCategory.ELECTRICITY,
                amount = 15000.0,
                description = "Generator fuel"
            )
        )

        // Encrypted backup export & restore
        val backupFile = File(context.cacheDir, "test_backup_enc.json")
        val backupUri = Uri.fromFile(backupFile)
        val out = BackupManager.exportBackupToUri(context, db, backupUri, "Dashme2026!")
        assertTrue(out is BackupOutcome.Success)

        // Clear DB and restore
        db.clearAllTables()
        assertEquals(0, repo.observeAllStaff().first().size)

        // Wrong password fails
        val badPreview = BackupManager.inspectBackupFromUri(context, backupUri, "wrongpass")
        assertTrue(badPreview is RestorePreviewResult.Error)

        // Correct password restores all records
        val goodPreview = BackupManager.inspectBackupFromUri(context, backupUri, "Dashme2026!")
        assertTrue(goodPreview is RestorePreviewResult.Ready)
        val restoredCount = BackupManager.restoreFromJson(db, (goodPreview as RestorePreviewResult.Ready).rawJson)
        assertTrue(restoredCount >= 3)
        assertEquals(1, repo.observeAllStaff().first().size)
        assertEquals(5.0, repo.observeInventoryWithTransactions().first().first().item.quantity, 0.01)
        assertEquals(1, repo.observeAllExpenses().first().size)

        // CSV generation test
        val csv = PdfAndCsvExporter.buildCsvContent(
            listOf("Name", "Qty"),
            listOf(listOf("Swiss \"Voile\", Lace", "5"))
        )
        assertTrue(csv.contains("\"Swiss \"\"Voile\"\", Lace\""))
    }

    @Test
    fun `compose ui navigates across all five bottom navigation tabs`() {
        composeTestRule.setContent {
            DashmeMainApp(skipSplashForTest = true)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_dashboard_list").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_customers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_customer_fab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_orders").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_order_fab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_finance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_payment_fab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Measurements").assertIsDisplayed()
        composeTestRule.onNodeWithTag("more_hub_list")
            .performScrollToNode(hasText("Backup and Restore"))
        composeTestRule.onNodeWithText("Backup and Restore").assertIsDisplayed()
    }
}
