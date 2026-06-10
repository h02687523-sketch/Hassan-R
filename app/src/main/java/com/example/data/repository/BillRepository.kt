package com.example.data.repository

import com.example.data.local.PropertyDao
import com.example.data.local.UtilityAccountDao
import com.example.data.local.BillRecordDao
import com.example.data.local.ChatMessageDao
import com.example.data.model.Property
import com.example.data.model.UtilityAccount
import com.example.data.model.BillRecord
import com.example.data.model.ChatMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class BillRepository(
    private val propertyDao: PropertyDao,
    private val accountDao: UtilityAccountDao,
    private val billDao: BillRecordDao,
    private val messageDao: ChatMessageDao
) {
    val allProperties: Flow<List<Property>> = propertyDao.getAllProperties()
    val allAccounts: Flow<List<UtilityAccount>> = accountDao.getAllAccounts()
    val allBills: Flow<List<BillRecord>> = billDao.getAllBills()
    val allChatMessages: Flow<List<ChatMessage>> = messageDao.getAllMessages()

    fun getAccountsForProperty(propertyId: Int): Flow<List<UtilityAccount>> =
        accountDao.getAccountsForProperty(propertyId)

    fun getBillsForAccount(accountId: Int): Flow<List<BillRecord>> =
        billDao.getBillsForAccount(accountId)

    suspend fun insertProperty(property: Property): Long = propertyDao.insertProperty(property)
    suspend fun deleteProperty(id: Int) = propertyDao.deletePropertyById(id)

    suspend fun insertAccount(account: UtilityAccount): Long = accountDao.insertAccount(account)
    suspend fun deleteAccount(id: Int) = accountDao.deleteAccountById(id)

    suspend fun insertBill(bill: BillRecord) = billDao.insertBill(bill)
    suspend fun deleteBill(id: String) = billDao.deleteBillById(id)

    suspend fun markBillAsPaid(billId: String, method: String, receipt: String) {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        billDao.markAsPaid(billId, "Paid", today, method, receipt)
    }

    suspend fun insertChatMessage(message: ChatMessage) = messageDao.insertMessage(message)
    suspend fun clearChatHistory() = messageDao.clearHistory()

    suspend fun populateMockDataIfEmpty() {
        val existingProps = propertyDao.getAllProperties().first()
        if (existingProps.isNotEmpty()) return

        // Insert Properties
        val prop1Id = propertyDao.insertProperty(Property(name = "Main House (Karachi)", address = "Defense Phase 6, Karachi", isDefault = true)).toInt()
        val prop2Id = propertyDao.insertProperty(Property(name = "Rental Portion (Appt)", address = "Block 13-C, Gulshan-e-Iqbal, Karachi", isDefault = false)).toInt()

        // Insert Utility Accounts
        val accKeId = accountDao.insertAccount(UtilityAccount(
            propertyId = prop1Id,
            serviceType = "Electricity",
            providerName = "K-Electric",
            referenceNumber = "1412000456123",
            meterNumber = "KE-990088",
            consumerName = "Muhammad Ali",
            aliasName = "Home Electricity"
        )).toInt()

        val accGasId = accountDao.insertAccount(UtilityAccount(
            propertyId = prop1Id,
            serviceType = "Gas",
            providerName = "SNGPL",
            referenceNumber = "98725514032",
            meterNumber = "SG-55099",
            consumerName = "Muhammad Ali",
            aliasName = "Home Gas"
        )).toInt()

        val accWaterId = accountDao.insertAccount(UtilityAccount(
            propertyId = prop1Id,
            serviceType = "Water",
            providerName = "Water Board",
            referenceNumber = "W-44332211",
            meterNumber = "WB-0099",
            consumerName = "Muhammad Ali",
            aliasName = "Home Water"
        )).toInt()

        val accRentalKeId = accountDao.insertAccount(UtilityAccount(
            propertyId = prop2Id,
            serviceType = "Electricity",
            providerName = "K-Electric",
            referenceNumber = "1422000987654",
            meterNumber = "KE-223344",
            consumerName = "Zahid Hussain",
            aliasName = "Rental Electricity"
        )).toInt()

        // Insert Bills
        val bills = mutableListOf<BillRecord>()

        // 1. Home Electricity K-Electric: 12 months history
        // May 2026 (Current - Unpaid!)
        bills.add(BillRecord(id = "KE_05_2026", accountId = accKeId, billingMonth = "May 2026", issueDate = "2026-05-28", dueDate = "2026-06-15", amountWithinDue = 14500.0, amountAfterDue = 15600.0, unitsConsumed = 380.0, status = "Unpaid"))
        // April 2026 (Paid)
        bills.add(BillRecord(id = "KE_04_2026", accountId = accKeId, billingMonth = "April 2026", issueDate = "2026-04-26", dueDate = "2026-05-13", amountWithinDue = 11200.0, amountAfterDue = 12000.0, unitsConsumed = 310.0, status = "Paid", paymentDate = "2026-05-10", paymentMethod = "Easypaisa", paymentReceiptId = "EP-44122"))
        // March 2026 (Paid)
        bills.add(BillRecord(id = "KE_03_2026", accountId = accKeId, billingMonth = "March 2026", issueDate = "2026-03-27", dueDate = "2026-04-14", amountWithinDue = 9800.0, amountAfterDue = 10500.0, unitsConsumed = 280.0, status = "Paid", paymentDate = "2026-04-11", paymentMethod = "JazzCash", paymentReceiptId = "JC-77512"))
        // Feb 2026 (Paid)
        bills.add(BillRecord(id = "KE_02_2026", accountId = accKeId, billingMonth = "February 2026", issueDate = "2026-02-25", dueDate = "2026-03-12", amountWithinDue = 8300.0, amountAfterDue = 9000.0, unitsConsumed = 240.0, status = "Paid", paymentDate = "2026-03-09", paymentMethod = "Debit Card", paymentReceiptId = "DC-0091"))
        // Jan 2026 (Paid)
        bills.add(BillRecord(id = "KE_01_2026", accountId = accKeId, billingMonth = "January 2026", issueDate = "2026-01-26", dueDate = "2026-02-12", amountWithinDue = 8800.0, amountAfterDue = 9500.0, unitsConsumed = 255.0, status = "Paid", paymentDate = "2026-02-08", paymentMethod = "Easypaisa", paymentReceiptId = "EP-11234"))
        // Dec 2025 (Paid)
        bills.add(BillRecord(id = "KE_12_2025", accountId = accKeId, billingMonth = "December 2025", issueDate = "2025-12-25", dueDate = "2025-01-11", amountWithinDue = 10100.0, amountAfterDue = 10900.0, unitsConsumed = 295.0, status = "Paid", paymentDate = "2025-01-09", paymentMethod = "Internet Banking", paymentReceiptId = "IB-88220"))
        // Nov 2025 (Paid)
        bills.add(BillRecord(id = "KE_11_2025", accountId = accKeId, billingMonth = "November 2025", issueDate = "2025-11-26", dueDate = "2025-12-13", amountWithinDue = 11100.0, amountAfterDue = 11900.0, unitsConsumed = 315.0, status = "Paid", paymentDate = "2025-12-10", paymentMethod = "JazzCash", paymentReceiptId = "JC-1299"))
        // Oct 2025 (Paid)
        bills.add(BillRecord(id = "KE_10_2025", accountId = accKeId, billingMonth = "October 2025", issueDate = "2025-10-27", dueDate = "2025-11-13", amountWithinDue = 13800.0, amountAfterDue = 14800.0, unitsConsumed = 390.0, status = "Paid", paymentDate = "2025-11-10", paymentMethod = "Easypaisa", paymentReceiptId = "EP-3901"))
        // Sept 2025 (Paid)
        bills.add(BillRecord(id = "KE_09_2025", accountId = accKeId, billingMonth = "September 2025", issueDate = "2025-09-25", dueDate = "2025-10-12", amountWithinDue = 17900.0, amountAfterDue = 19100.0, unitsConsumed = 460.0, status = "Paid", paymentDate = "2025-10-09", paymentMethod = "Debit Card", paymentReceiptId = "DC-0321"))
        // Aug 2025 (Paid)
        bills.add(BillRecord(id = "KE_08_2025", accountId = accKeId, billingMonth = "August 2025", issueDate = "2025-08-25", dueDate = "2025-09-12", amountWithinDue = 20500.0, amountAfterDue = 22000.0, unitsConsumed = 510.0, status = "Paid", paymentDate = "2025-09-10", paymentMethod = "Internet Banking", paymentReceiptId = "IB-77215"))
        // July 2025 (Paid)
        bills.add(BillRecord(id = "KE_07_2025", accountId = accKeId, billingMonth = "July 2025", issueDate = "2025-07-26", dueDate = "2025-08-12", amountWithinDue = 19400.0, amountAfterDue = 20800.0, unitsConsumed = 485.0, status = "Paid", paymentDate = "2025-08-08", paymentMethod = "Easypaisa", paymentReceiptId = "EP-4309"))
        // June 2025 (Paid)
        bills.add(BillRecord(id = "KE_06_2025", accountId = accKeId, billingMonth = "June 2025", issueDate = "2025-06-25", dueDate = "2025-07-12", amountWithinDue = 16200.0, amountAfterDue = 17400.0, unitsConsumed = 415.0, status = "Paid", paymentDate = "2025-07-09", paymentMethod = "Easypaisa", paymentReceiptId = "EP-0922"))

        // 2. Home Gas SNGPL: 5 months history
        bills.add(BillRecord(id = "SG_05_2026", accountId = accGasId, billingMonth = "May 2026", issueDate = "2026-05-25", dueDate = "2026-06-10", amountWithinDue = 2850.0, amountAfterDue = 3200.0, unitsConsumed = 2.4, status = "Paid", paymentDate = "2026-06-05", paymentMethod = "JazzCash", paymentReceiptId = "JC-55219"))
        bills.add(BillRecord(id = "SG_04_2026", accountId = accGasId, billingMonth = "April 2026", issueDate = "2026-04-24", dueDate = "2026-05-10", amountWithinDue = 1920.0, amountAfterDue = 2200.0, unitsConsumed = 1.8, status = "Paid", paymentDate = "2026-05-08", paymentMethod = "Easypaisa", paymentReceiptId = "EP-8821"))
        bills.add(BillRecord(id = "SG_03_2026", accountId = accGasId, billingMonth = "March 2026", issueDate = "2026-03-24", dueDate = "2026-04-10", amountWithinDue = 1480.0, amountAfterDue = 1700.0, unitsConsumed = 1.3, status = "Paid", paymentDate = "2026-04-06", paymentMethod = "Debit Card", paymentReceiptId = "DC-0329"))
        bills.add(BillRecord(id = "SG_02_2026", accountId = accGasId, billingMonth = "February 2026", issueDate = "2026-02-23", dueDate = "2026-03-10", amountWithinDue = 2150.0, amountAfterDue = 2400.0, unitsConsumed = 2.0, status = "Paid", paymentDate = "2026-03-05", paymentMethod = "Internet Banking", paymentReceiptId = "IB-5521"))
        bills.add(BillRecord(id = "SG_01_2026", accountId = accGasId, billingMonth = "January 2026", issueDate = "2026-01-24", dueDate = "2026-02-10", amountWithinDue = 2480.0, amountAfterDue = 2700.0, unitsConsumed = 2.2, status = "Paid", paymentDate = "2026-02-06", paymentMethod = "Easypaisa", paymentReceiptId = "EP-0091"))

        // 3. Home Water: 2 months history
        bills.add(BillRecord(id = "WB_05_2026", accountId = accWaterId, billingMonth = "May 2026", issueDate = "2026-05-20", dueDate = "2026-06-18", amountWithinDue = 1200.0, amountAfterDue = 1400.0, unitsConsumed = 1.0, status = "Unpaid"))
        bills.add(BillRecord(id = "WB_04_2026", accountId = accWaterId, billingMonth = "April 2026", issueDate = "2026-04-20", dueDate = "2026-05-18", amountWithinDue = 1200.0, amountAfterDue = 1400.0, unitsConsumed = 1.0, status = "Paid", paymentDate = "2026-05-12", paymentMethod = "Easypaisa", paymentReceiptId = "EP-1299"))

        // 4. Rental Business Electricity: 1 month unpaid
        bills.add(BillRecord(id = "KE_RE_05_2026", accountId = accRentalKeId, billingMonth = "May 2026", issueDate = "2026-05-28", dueDate = "2026-06-15", amountWithinDue = 6800.0, amountAfterDue = 7400.0, unitsConsumed = 210.0, status = "Unpaid"))

        billDao.insertBills(bills)
    }
}
