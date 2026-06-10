package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.Property
import com.example.data.model.UtilityAccount
import com.example.data.model.BillRecord
import com.example.data.model.ChatMessage
import kotlinx.coroutines.flow.Flow

@Dao
interface PropertyDao {
    @Query("SELECT * FROM properties ORDER BY id ASC")
    fun getAllProperties(): Flow<List<Property>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProperty(property: Property): Long

    @Query("DELETE FROM properties WHERE id = :id")
    suspend fun deletePropertyById(id: Int)
}

@Dao
interface UtilityAccountDao {
    @Query("SELECT * FROM utility_accounts ORDER BY id ASC")
    fun getAllAccounts(): Flow<List<UtilityAccount>>

    @Query("SELECT * FROM utility_accounts WHERE propertyId = :propertyId")
    fun getAccountsForProperty(propertyId: Int): Flow<List<UtilityAccount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: UtilityAccount): Long

    @Query("DELETE FROM utility_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Int)
}

@Dao
interface BillRecordDao {
    @Query("SELECT * FROM bill_records ORDER BY dueDate DESC")
    fun getAllBills(): Flow<List<BillRecord>>

    @Query("SELECT * FROM bill_records WHERE accountId = :accountId ORDER BY dueDate DESC")
    fun getBillsForAccount(accountId: Int): Flow<List<BillRecord>>

    @Query("SELECT * FROM bill_records WHERE id = :id LIMIT 1")
    suspend fun getBillById(id: String): BillRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBills(bills: List<BillRecord>)

    @Query("UPDATE bill_records SET status = :status, paymentDate = :paymentDate, paymentMethod = :method, paymentReceiptId = :receiptId WHERE id = :id")
    suspend fun markAsPaid(id: String, status: String, paymentDate: String, method: String, receiptId: String)

    @Query("DELETE FROM bill_records WHERE id = :id")
    suspend fun deleteBillById(id: String)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM ai_chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("DELETE FROM ai_chat_messages")
    suspend fun clearHistory()
}

@Database(
    entities = [Property::class, UtilityAccount::class, BillRecord::class, ChatMessage::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun propertyDao(): PropertyDao
    abstract fun utilityAccountDao(): UtilityAccountDao
    abstract fun billRecordDao(): BillRecordDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "per_bill_manager_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
