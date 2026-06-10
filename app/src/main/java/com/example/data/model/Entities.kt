package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "properties")
data class Property(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val address: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "utility_accounts")
data class UtilityAccount(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val propertyId: Int,
    val serviceType: String, // "Electricity", "Gas", "Water"
    val providerName: String, // e.g. "K-Electric", "LESCO", "SNGPL", "SSGC", "Water Board"
    val referenceNumber: String,
    val meterNumber: String,
    val consumerName: String,
    val aliasName: String // E.g. "Home", "Offices", "Annex"
)

@Entity(tableName = "bill_records")
data class BillRecord(
    @PrimaryKey val id: String, // reference_month (or auto uuid/concat)
    val accountId: Int,
    val billingMonth: String, // "May 2026", "April 2026", etc.
    val issueDate: String,
    val dueDate: String,
    val amountWithinDue: Double,
    val amountAfterDue: Double,
    val unitsConsumed: Double, // kWh for Electricity, HM3/MMBtu for Gas, Gallons/Units for Water
    val status: String, // "Paid", "Unpaid", "Overdue"
    val paymentDate: String? = null,
    val paymentMethod: String? = null,
    val paymentReceiptId: String? = null,
    val isDownloaded: Boolean = false
)

@Entity(tableName = "ai_chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "user" or "assistant"
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
