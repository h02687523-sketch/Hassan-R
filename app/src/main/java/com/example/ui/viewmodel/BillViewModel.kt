package com.example.ui.viewmodel

import android.app.Application
import com.example.BuildConfig
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiRepository
import com.example.data.local.AppDatabase
import com.example.data.model.BillRecord
import com.example.data.model.ChatMessage
import com.example.data.model.Property
import com.example.data.model.UtilityAccount
import com.example.data.repository.BillRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BillViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = BillRepository(
        db.propertyDao(),
        db.utilityAccountDao(),
        db.billRecordDao(),
        db.chatMessageDao()
    )
    private val geminiRepo = GeminiRepository()

    // Base Database flows
    val properties: StateFlow<List<Property>> = repository.allProperties.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val accounts: StateFlow<List<UtilityAccount>> = repository.allAccounts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bills: StateFlow<List<BillRecord>> = repository.allBills.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val chatMessages: StateFlow<List<ChatMessage>> = repository.allChatMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // UI state filters
    val selectedPropertyId = MutableStateFlow<Int>(-1) // -1 for "All"
    val selectedServiceFilter = MutableStateFlow<String>("All") // "All", "Electricity", "Gas", "Water"
    val isPremium = MutableStateFlow<Boolean>(false)
    val appLanguage = MutableStateFlow<String>("en") // "en" or "ur"
    val appDarkMode = MutableStateFlow<Boolean>(true) // default to smart dark mode

    // AI States
    val aiResponseText = MutableStateFlow<String>("")
    val isAiLoading = MutableStateFlow<Boolean>(false)
    val chosenBillForAnalysis = MutableStateFlow<BillRecord?>(null)
    val aiEfficiencyTips = MutableStateFlow<String>("")
    val isEfficiencyLoading = MutableStateFlow<Boolean>(false)

    // Chatbot States
    val isChatLoading = MutableStateFlow<Boolean>(false)

    init {
        // Run database population
        viewModelScope.launch {
            repository.populateMockDataIfEmpty()
        }
    }

    // Combined billing state for active visual updates
    val filteredBills: StateFlow<List<BillRecord>> = combine(
        bills,
        accounts,
        selectedPropertyId,
        selectedServiceFilter
    ) { billList, accountList, propId, service ->
        var res = billList
        if (propId != -1) {
            val validAccountIds = accountList.filter { it.propertyId == propId }.map { it.id }
            res = res.filter { it.accountId in validAccountIds }
        }
        if (service != "All") {
            val validAccountIds = accountList.filter { it.serviceType == service }.map { it.id }
            res = res.filter { it.accountId in validAccountIds }
        }
        res
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Language Pack Translation Engine helper
    fun translate(key: String): String {
        val isUrdu = appLanguage.value == "ur"
        return if (isUrdu) {
            when (key) {
                // Main Navigation
                "nav_dashboard" -> "ڈیش بورڈ"
                "nav_my_bills" -> "میرے بل"
                "nav_analytics" -> "تجزیہ"
                "nav_ai_assistant" -> "اے آئی معاون"
                "nav_properties" -> "پراپرٹیز"
                
                // Dashboard Card
                "title_unpaid" -> "کل غیر ادا شدہ رقم"
                "title_monthly_expense" -> "موجودہ مہینے کے اخراجات"
                "title_savings" -> "AI تجویز کردہ بچت"
                "due_alerts" -> "اہم انتباہات"
                "bill_near_due" -> "بل کی آخری تاریخ قریب ہے!"
                "pkr" -> "روپے"
                "recent_bills" -> "حالیہ بلز"
                "pay_button" -> "ادائیگی کریں"
                "paid_status" -> "ادا شدہ"
                "unpaid_status" -> "غیر ادا شدہ"
                "overdue_status" -> "واجب الادا"

                // Analytics Screen
                "consumption_stats" -> "صارفین کے اعداد و شمار"
                "forecast_header" -> "کلو واٹ یونٹ کی پیش گوئی"
                "forecast_description" -> "اگلے مہینے کا تخمینہ (AI اور موسمی درجہ حرارت کے مطابق):"
                "highest_bill_month" -> "سب سے زیادہ بل کا مہینہ"
                "avg_monthly_expense" -> "اوسط ماہانہ خرچ"
                "slab_rate_advisor" -> "سلیب ریٹ ایڈوائزر"
                "current_slab" -> "موجودہ سلیب"

                // AI Analyst Screen
                "ai_advisor_title" -> "پرکا: بجلی بل بچاؤ معاون"
                "ai_intro" -> "پوچھیں کہ آپ کا بجلی یا گیس کا بل کیوں زیادہ ہے، اور سلیب کراس ہونے سے بچنے کے آسان طریقے جانیے۔"
                "analyze_bill_btn" -> "اس بل کا تفصیلی تجزیہ کریں"
                "chat_placeholder" -> "آپ کا سوال (مثال: بل آدھا کیسے کریں؟)..."
                "ask_button" -> "پوچھیں"
                "why_bill_high" -> "میرا بل اس مہینے کیوں زیادہ ہے؟"
                "reduction_tips" -> "لوڈ شیڈنگ اور پلمبنگ بچت کے مشورے"
                "peak_hours_question" -> "بجلی کے پیک آورز (Peak Hours) کیا ہیں؟"

                // Bill Management
                "add_meter_btn" -> "+ نیا میٹر شامل کریں"
                "service_type" -> "سروس کی قسم"
                "provider" -> "فراہم کنندہ"
                "ref_number" -> "ریفرنس نمبر"
                "meter_number" -> "میٹر نمبر"
                "alias" -> "عرفی نام (جیسے: گھر، دکان)"
                "consumer_name" -> "صارف کا نام"
                "save_meter" -> "میٹر محفوظ کریں"

                // Billing info
                "units_consumed" -> "استعمال شدہ یونٹس / مقدار"
                "billing_month" -> "بلنگ کا مہینہ"
                "amount_due" -> "مقررہ تاریخ تک رقم"
                "amount_after_due" -> "تاریخ کے بعد رقم"
                "due_date" -> "آخری تاریخ"
                "add_manual_bill" -> "+ نیا اضافی بل درج کریں"

                // Payment Screen
                "pay_title" -> "بل کی ادائیگی"
                "payment_channel" -> "ادائیگی کا چینل منتخب کریں"
                "simulated_receipt" -> "ادائیگی کامیابی سے مکمل ہوگئی! ادائیگی کی رسید محفوظ کرلی گئی ہے۔"
                "done" -> "مکمل"

                // Properties Screen
                "add_new_property" -> "نئی پراپرٹی شامل کریں"
                "property_name" -> "پراپرٹی کا نام"
                "property_address" -> "پراپرٹی کا پتہ"
                
                // Settings Screen
                "language_setting" -> "زبان تبدیل کریں"
                "dark_mode" -> "ڈارک موڈ"
                "premium_upgrade" -> "پریمیم پیکیج حاصل کریں"
                "premium_active" -> "پریمیم ممبر لاگو ہے ✓"
                "premium_sub" -> "لامحدود ہسٹری، اگلا بل پیش گوئی، اور جدید ترین AI کا فوری استعمال حاصل کریں۔"
                "backup_data" -> "بادل پر ڈیٹا کا بیک اپ"
                "backup_success" -> "ڈیٹا بادل پر محفوظ کر دیا گیا ہے!"

                else -> key
            }
        } else {
            // Default English
            when (key) {
                "nav_dashboard" -> "Dashboard"
                "nav_my_bills" -> "My Bills"
                "nav_analytics" -> "Analytics & Charts"
                "nav_ai_assistant" -> "AI Analyst"
                "nav_properties" -> "Properties"
                "title_unpaid" -> "Total Unpaid Balance"
                "title_monthly_expense" -> "Active Month Expense"
                "title_savings" -> "AI Target Savings"
                "due_alerts" -> "Due Reminders"
                "bill_near_due" -> "Due date is approaching!"
                "pkr" -> "PKR"
                "recent_bills" -> "Recent Utilities"
                "pay_button" -> "Pay Now"
                "paid_status" -> "Paid"
                "unpaid_status" -> "Unpaid"
                "overdue_status" -> "Overdue"
                "consumption_stats" -> "Consumption Overview"
                "forecast_header" -> "Electricity Forecast"
                "forecast_description" -> "Predicted next month units (calculated with seasonal temp shift):"
                "highest_bill_month" -> "Highest Bill Month"
                "avg_monthly_expense" -> "Avg Monthly Expense"
                "slab_rate_advisor" -> "Tariff Slab Advisor"
                "current_slab" -> "Current Active Slab"
                "ai_advisor_title" -> "Perka: Pakistan Utility Expert"
                "ai_intro" -> "Upload or select a bill to run an intelligent audit, calculate slab warnings, tax details, and find active consumption traps."
                "analyze_bill_btn" -> "Audit Selected Bill"
                "chat_placeholder" -> "Ask Perka (e.g. How to save on peak hours?)"
                "ask_button" -> "Ask"
                "why_bill_high" -> "Why is my bill higher this month?"
                "reduction_tips" -> "Personalized reduction tips for Pakistan"
                "peak_hours_question" -> "What are the expensive peak power hours?"
                "add_meter_btn" -> "+ Add Connection / Meter"
                "service_type" -> "Service Type"
                "provider" -> "Utility Provider"
                "ref_number" -> "Reference Number"
                "meter_number" -> "Meter Number"
                "alias" -> "Alias (e.g. Home, Office)"
                "consumer_name" -> "Consumer Name"
                "save_meter" -> "Save Connection"
                "units_consumed" -> "Units Consumed"
                "billing_month" -> "Billing Month"
                "amount_due" -> "Payable (Within Due Date)"
                "amount_after_due" -> "Payable (After Due Date)"
                "due_date" -> "Due Date"
                "add_manual_bill" -> "Add Manual Bill Record"
                "pay_title" -> "Secure Bill Payment"
                "payment_channel" -> "Select Payment Channel"
                "simulated_receipt" -> "Payment Successful! Encrypted Receipt logged in transaction history."
                "done" -> "Close"
                "add_new_property" -> "Add New Property"
                "property_name" -> "Property Name"
                "property_address" -> "Property Address"
                "language_setting" -> "Language"
                "dark_mode" -> "Dark Mode Theme"
                "premium_upgrade" -> "Upgrade to Premium Plan"
                "premium_active" -> "Premium Active User ✓"
                "premium_sub" -> "Unlocks advanced tariff projection, 12-month metrics, deep smart prediction audits, and premium support."
                "backup_data" -> "Cloud Sync & Data Backup"
                "backup_success" -> "Encrypted database uploaded and synced to secure account cloud."
                else -> key
            }
        }
    }

    // AI Actions
    fun analyzeBillDirect(bill: BillRecord) {
        chosenBillForAnalysis.value = bill
        isAiLoading.value = true
        aiResponseText.value = ""

        viewModelScope.launch {
            val accountList = accounts.value
            val associatedAccount = accountList.find { it.id == bill.accountId }
            val provider = associatedAccount?.providerName ?: "General"
            val service = associatedAccount?.serviceType ?: "Electricity"
            
            // Get past history for this account
            val previous = bills.value
                .filter { it.accountId == bill.accountId && it.id != bill.id }
                .sortedByDescending { it.dueDate }

            val result = geminiRepo.getBillAnalysis(
                serviceType = service,
                provider = provider,
                currentBill = bill,
                previousBills = previous
            )
            aiResponseText.value = result
            isAiLoading.value = false
        }
    }

    fun generateEfficiencyTips(
        bill: BillRecord,
        accountHistoricalBills: List<BillRecord>,
        service: String,
        provider: String
    ) {
        isEfficiencyLoading.value = true
        aiEfficiencyTips.value = ""

        viewModelScope.launch {
            val chartDataString = accountHistoricalBills.takeLast(11).joinToString("\n") {
                "- Month: ${it.billingMonth}, Consumed: ${it.unitsConsumed} units, Paid: ${it.amountWithinDue} PKR"
            }

            val prompt = """
                The user needs personalized energy-saving/efficiency advice based on their 12-month utility bill history.
                
                Current Bill Details:
                - Service: $service ($provider)
                - Active Month: ${bill.billingMonth}
                - Consumed Units/Amount: ${bill.unitsConsumed} units / ${bill.amountWithinDue} PKR
                
                Previous 11-Month Billing History:
                $chartDataString
                
                Please generate dynamic, personalized and actionable 'Efficiency Tips' suitable for this customer.
                Use the historical data to:
                1. Detect seasonal spikes (e.g. higher electricity in summer or higher gas in winter).
                2. Call out if their current month crossed any major protective tariff slabs (e.g. the 200 or 300 unit slab for electricity, or peak gas categories).
                3. Offer realistic, household-level conservation actions in Pakistan (like avoiding air conditioners during peak hours 6-10 PM, switching to inverters, or using gas geyser timers).
                4. Estimate potential monthly savings (e.g. 20-30% saving equivalent to PKR amount).
                
                Keep the output clean, formatted with bullet points, using professional and highly engaging language.
                If the application language is set to Urdu (active Language is '${appLanguage.value}'), please write the entire response in clean Urdu. Otherwise write in English.
            """.trimIndent()

            val systemPrompt = """
                You are "Perka", the AI Conservation & Energy-Saving Specialist for "PER Bill Manager" in Pakistan.
                You translate energy data into clear, empathetic, and exceptionally practical daily bachat (saving) hacks.
                Always write beautifully with markdown bullet points and bold headers. Do not use generic filler words.
            """.trimIndent()

            val request = com.example.data.api.GenerateContentRequest(
                contents = listOf(
                    com.example.data.api.Content(parts = listOf(com.example.data.api.Part(text = prompt)))
                ),
                systemInstruction = com.example.data.api.Content(parts = listOf(com.example.data.api.Part(text = systemPrompt)))
            )

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val response = com.example.data.api.RetrofitClient.service.generateContent(apiKey, request)
                val resultText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                aiEfficiencyTips.value = resultText ?: "No recommendations found. Keep up the utility monitoring!"
            } catch (e: Exception) {
                // Fallback smart calculation in case of failure or offline mode.
                val seasonalNote = if (service == "Electricity") {
                    "Your electricity consumption patterns indicate high seasonal cooling loads in summer months. Setting your inverter AC temperature to exactly 26°C and utilizing ceiling fans concurrently can save a massive 20-30% in power draw."
                } else {
                    "Your patterns outline high usage in winter months, characteristic of gas geysers. Set your geyser switch to 'Warm' or install a smart timing valve to decrease fuel units."
                }
                aiEfficiencyTips.value = """
                    **Offline Smart Savings Report (Based on trends):**
                    
                    • **Slab Alert:** Your consumption of ${bill.unitsConsumed} indicates you are currently near critical tariff escalation levels. Ensure your active usage does not cross into higher fee slabs.
                    • **Seasonal Factor:** $seasonalNote
                    • **Peak Avoidance:** Absolutely minimize heavy load operations (Water pump, Iron, Air Conditioner, Microwave) during Pakistan national peak hours (6:00 PM to 10:00 PM). Doing so avoids high multi-slab charges!
                """.trimIndent()
            } finally {
                isEfficiencyLoading.value = false
            }
        }
    }

    fun submitQuickQuestion(prompt: String) {
        viewModelScope.launch {
            val userMsg = ChatMessage(sender = "user", message = prompt)
            repository.insertChatMessage(userMsg)
            
            isChatLoading.value = true
            
            val activeHistory = chatMessages.value
            val result = geminiRepo.chatWithAi(activeHistory + userMsg, prompt)
            
            val assistantMsg = ChatMessage(sender = "assistant", message = result)
            repository.insertChatMessage(assistantMsg)
            isChatLoading.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatHistory()
        }
    }

    // Crud operations
    fun addProperty(name: String, address: String) {
        viewModelScope.launch {
            repository.insertProperty(Property(name = name, address = address))
        }
    }

    fun deleteProperty(id: Int) {
        viewModelScope.launch {
            repository.deleteProperty(id)
        }
    }

    fun addUtilityAccount(
        propertyId: Int,
        serviceType: String,
        provider: String,
        refNumber: String,
        meterNumber: String,
        consumerName: String,
        alias: String
    ) {
        viewModelScope.launch {
            repository.insertAccount(
                UtilityAccount(
                    propertyId = propertyId,
                    serviceType = serviceType,
                    providerName = provider,
                    referenceNumber = refNumber,
                    meterNumber = meterNumber,
                    consumerName = consumerName,
                    aliasName = alias
                )
            )
        }
    }

    fun deleteUtilityAccount(id: Int) {
        viewModelScope.launch {
            repository.deleteAccount(id)
        }
    }

    fun addManualBill(
        accountId: Int,
        month: String,
        units: Double,
        payableWithin: Double,
        payableAfter: Double,
        dueDate: String,
        issueDate: String,
        status: String
    ) {
        viewModelScope.launch {
            val id = "MANUAL_${accountId}_${month.replace(" ", "_")}"
            repository.insertBill(
                BillRecord(
                    id = id,
                    accountId = accountId,
                    billingMonth = month,
                    unitsConsumed = units,
                    amountWithinDue = payableWithin,
                    amountAfterDue = payableAfter,
                    dueDate = dueDate,
                    issueDate = issueDate,
                    status = status
                )
            )
        }
    }

    fun payBillSimulated(billId: String, paymentMethod: String) {
        viewModelScope.launch {
            val randomReceipt = when (paymentMethod) {
                "Easypaisa" -> "EP-${(10000..99999).random()}"
                "JazzCash" -> "JC-${(10000..99999).random()}"
                "Debit Card" -> "DC-${(10000..99999).random()}"
                "Internet Banking" -> "IB-${(10000..99999).random()}"
                else -> "TX-${(10000..99999).random()}"
            }
            repository.markBillAsPaid(billId, paymentMethod, randomReceipt)
        }
    }

    fun removeBillRecord(billId: String) {
        viewModelScope.launch {
            repository.deleteBill(billId)
        }
    }

    // SMART FORECASTING & SLABS ALGORITHMS
    fun getSlabAnalysis(bill: BillRecord, account: UtilityAccount): String {
        return if (account.serviceType == "Electricity") {
            val units = bill.unitsConsumed
            when {
                units <= 100 -> "Protected Baseline Slab (Cheap - Rate: ~16 PKR/unit)"
                units <= 200 -> "Protected Base Slab 2 (Rate: ~22 PKR/unit). Be careful: Crossing 200 units forces you permanently into higher, expensive Unprotected layers."
                units <= 300 -> "Medium Slab 1 (Unprotected - Rate: ~34 PKR/unit). Try to conserve energy to drop below the active 200 unit threshold."
                units <= 700 -> "High Consumption Slab (Rate: ~42 PKR/unit). Heavy taxes and fuel adjustment charges apply in this slab."
                else -> "Commercial-Level / Luxury Slab (700+ Units - Rate: ~49+ PKR/unit). Highly recommended to investigate solar setup or switch away from heavy peak hour usage."
            }
        } else if (account.serviceType == "Gas") {
            val fuel = bill.unitsConsumed
            when {
                fuel <= 0.9 -> "Protected Consumer Slab (Cheap - Rate: ~200-400 PKR/MMBtu). Gas geysers can easily cross this and inflate rates 4x."
                else -> "Unprotected Gas consumer slab (High rate applied). SNGPL / SSGC charges escalate rapidly here."
            }
        } else {
            "Water flat billing rate"
        }
    }

    // Weighted Weather seasonal forecasting for Electricity
    fun calculateForecastedUnits(currentUnits: Double, providerName: String): Double {
        // Temperature rises typically in Pakistan between June - September, which raises AC consumption by 20-30% on average.
        // Let's implement a clean mathematical seasonal forecast
        val baseMultiplier = when (providerName) {
            "K-Electric" -> 1.18 // Karachi summers are humid, heavy AC
            "LESCO" -> 1.25 // Punjab intense sun
            "PESCO" -> 1.15
            "IESCO" -> 1.10
            else -> 1.12
        }
        return Math.round(currentUnits * baseMultiplier * 10.0) / 10.0
    }

    fun calculateForecastedBill(forecastedUnits: Double, serviceType: String): Double {
        return if (serviceType == "Electricity") {
            // Apply standard Pakistani graded residential tariffs
            val baseCost = when {
                forecastedUnits <= 100 -> forecastedUnits * 16.0
                forecastedUnits <= 200 -> forecastedUnits * 22.0
                forecastedUnits <= 300 -> forecastedUnits * 34.0
                forecastedUnits <= 700 -> forecastedUnits * 42.0
                else -> forecastedUnits * 49.0
            }
            // Add approximately 30% taxes + FPA
            Math.round(baseCost * 1.32 * 10.0) / 10.0
        } else {
            Math.round(forecastedUnits * 1250.0) / 10.0
        }
    }
}
