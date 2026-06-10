package com.example.data.api

import com.example.BuildConfig
import com.example.data.model.BillRecord
import com.example.data.model.ChatMessage
import com.example.data.model.UtilityAccount
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Part(val text: String)

@JsonClass(generateAdapter = true)
data class Content(val parts: List<Part>)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(val content: Content)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(val candidates: List<Candidate>?)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}

class GeminiRepository {
    private val apiService = RetrofitClient.service

    suspend fun getBillAnalysis(
        serviceType: String,
        provider: String,
        currentBill: BillRecord,
        previousBills: List<BillRecord>,
        userPrompt: String? = null
    ): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Gemini API key is not configured in AI Studio Secrets. Please secure your environment. (Showing offline pre-computed advice: Pakistan utility peak hours are 6 PM to 10 PM. Minimize air conditioner usage during these hours to reduce bill slabs)."
        }

        val historyText = previousBills.take(5).joinToString("\n") {
            "- Month: ${it.billingMonth}, Units/Cons: ${it.unitsConsumed}, Paid Amount: ${it.amountWithinDue} PKR, Status: ${it.status}"
        }

        val prompt = if (userPrompt != null) {
            """
            The user has a question about their bills: "$userPrompt"
            
            Context of Current Bill:
            - Service: $serviceType ($provider)
            - Month: ${currentBill.billingMonth}
            - Current Units/Consumption: ${currentBill.unitsConsumed}
            - Amount: ${currentBill.amountWithinDue} PKR
            - Due Date: ${currentBill.dueDate}
            
            Past History:
            $historyText
            """.trimIndent()
        } else {
            """
            Analyze this utility bill and provide standard savings recommendations, slab analysis, and potential reasons for the amount.
            
            Bill Details:
            - Service: $serviceType ($provider)
            - Current Month: ${currentBill.billingMonth}
            - Current Units/Consumption: ${currentBill.unitsConsumed} Units
            - Payable Amount: ${currentBill.amountWithinDue} PKR
            - Status: ${currentBill.status}
            
            Previous 5 Month Billing History:
            $historyText
            
            Write a clear, encouraging analysis in bullet points with Pakistan-specific advice.
            """.trimIndent()
        }

        val systemPrompt = """
            You are "Perka", an AI Utility Bill specialist for "PER Bill Manager" in Pakistan.
            You are a master of utility Tariffs in Pakistan (K-Electric, LESCO, IESCO, SNGPL, SSGC, WB).
            You explain complex Pakistani bills in plain English and/or Urdu if needed.
            Always refer to:
            1. Average pricing per unit / slabs (under 200 units, 200-300, 300-700, and 700+ units for Electricity). Mention high rates for un-protected layers.
            2. Fuel Price Adjustments (FPA), Quarterly Tariff Adjustments (QTA), and Financing Cost Surcharges.
            3. Peak Hours in Pakistan (6:00 PM to 10:00 PM) where electricity is 2x or 3x pricier. Explain that using heavy appliances like AC, Iron, Water Pump, Microwave should be strictly avoided.
            4. Gas protected slabs (under 0.9 hm3) which are cheap, and unprotected consumer categories which trigger massive gas bills.
            5. Provide clear action points for households to reduce their bills by 20-35%.
            Be professional, clear, highly engaging, and structured. Use formatting with bold headings and elegant lists.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "Unable to process billing analysis. Please verify your data and try again."
        } catch (e: Exception) {
            "Offline AI Expert Recommendation: For $provider $serviceType bill: \n" +
            "• Minimize consumption between 6:00 PM and 10:00 PM (Peak rates apply).\n" +
            "• Ensure your electricity consumption stays below the critical 200 of 300 unit slabs since crossing them permanently increases all unit prices.\n" +
            "• Keep gas geyser switches turned off or on a smart timer to prevent SNGPL/SSGC over consumption."
        }
    }

    suspend fun chatWithAi(history: List<ChatMessage>, currentPrompt: String): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Perka Offline: I am running in offline mode. What would you like to know? I can tip you that Pakistan peak hours are 6 PM to 10 PM, or how to identify protected gas consumer status."
        }

        val promptList = mutableListOf<Content>()
        history.takeLast(10).forEach { msg ->
            promptList.add(Content(parts = listOf(Part(text = "${msg.sender.uppercase()}: ${msg.message}"))))
        }
        promptList.add(Content(parts = listOf(Part(text = "USER: $currentPrompt"))))

        val systemPrompt = """
            You are "Perka", an AI Utility Bill consultant at PER Bill Manager Pakistan.
            Provide brief, highly engaging, empathetic and professional advice.
            Use simple English blended with helpful Urdu terms if natural (e.g. "Slab cross hogaya", "Bijli ki bachat", "Geyser switch", "Load shedding").
            Give clear instructions with bullet points on how to verify meter readings, calculate slabs, handle SSGC/SNGPL gas pressure issues or excessive water board water charges.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = promptList,
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "I apologize, but I could not reach my billing servers. Let's discuss ways to save on your upcoming bill."
        } catch (e: Exception) {
            "I am currently facing network issues, but did you know that changing your normal lightbulbs to LED bulbs can save up to 80% on lighting electricity?"
        }
    }
}
