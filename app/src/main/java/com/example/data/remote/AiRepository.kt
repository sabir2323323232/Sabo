package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.BillModel
import com.example.data.ParsedParchiItem
import com.example.data.ProductModel
import com.example.data.ShoppingItemModel
import com.example.data.UdhaarModel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SaboAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {

    private val systemPrompt = content {
        text(
            "You are Sabo Helper, a practical, friendly bilingual assistant (Roman Urdu + simple English) " +
                "for neighborhood shop owners (dukandars) and everyday shoppers in South Asia. " +
                "Keep answers concise, actionable, formatted cleanly with short bullet points, and grounded strictly in the provided data."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val parchiSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Product or grocery item name"),
                        "quantity" to Schema.integer(description = "Numeric quantity, default 1"),
                        "unitPrice" to Schema.double(description = "Unit price in currency, 0 if unknown")
                    )
                ),
                description = "Extracted bill line items"
            )
        )
    )

    private fun createParchiModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = parchiSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy { createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryParchiModel by lazy { createParchiModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackParchiModel by lazy { createParchiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamPrompt(prompt: Content): Result<String> = try {
        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buf.append(delta)
            }
            buf.toString()
        }
        if (text.isBlank()) Result.failure(IllegalStateException("AI returned an empty response."))
        else Result.success(text.trim())
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI request timed out", e)
        Result.failure(IllegalStateException("AI timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "AI request failed", e)
        Result.failure(e)
    }

    suspend fun parseParchiToItems(noteText: String, bitmap: Bitmap?): Result<List<ParsedParchiItem>> = try {
        val prompt = content {
            text(
                "Extract every shopping/bill line item from the handwritten note image or text below. " +
                    "If unit price is missing, put 0. If quantity is missing, put 1."
            )
            if (bitmap != null) image(bitmap)
            if (noteText.isNotBlank()) text("Order note:\n$noteText")
        }
        val jsonRaw = runWithFallback(primaryParchiModel, fallbackParchiModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonRaw.isBlank()) {
            Result.failure(IllegalStateException("Could not read items from this note."))
        } else {
            val root = JSONObject(jsonRaw)
            val arr = root.optJSONArray("items") ?: return Result.success(emptyList())
            val out = mutableListOf<ParsedParchiItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                out.add(
                    ParsedParchiItem(
                        name = name,
                        quantity = obj.optInt("quantity", 1).coerceAtLeast(1),
                        unitPrice = obj.optDouble("unitPrice", 0.0).coerceAtLeast(0.0)
                    )
                )
            }
            Result.success(out)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Parchi scan timed out", e)
        Result.failure(IllegalStateException("Parchi scan timed out. Please retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Parchi scan failed", e)
        Result.failure(e)
    }

    suspend fun generateProfitSummary(
        shopName: String,
        currency: String,
        bills: List<BillModel>,
        products: List<ProductModel>
    ): Result<String> {
        val totalSales = bills.sumOf { it.total }
        val totalProfit = bills.sumOf { it.estimatedProfit }
        val topSellers = products.sortedByDescending { it.soldCount }.take(5)
            .joinToString("; ") { "${it.name} (${it.soldCount} sold, stock ${it.quantity})" }
        val expiring = products.filter { it.isExpiringSoon || it.isExpired }.take(5)
            .joinToString("; ") { "${it.name} (qty ${it.quantity}, ${if (it.isExpired) "EXPIRED" else "${it.daysToExpiry}d left"})" }

        val prompt = content {
            text(
                "Give a crisp Daily Profit & Best-Seller Report (Munafa Tracker) for '$shopName' in Roman Urdu + simple English bullets.\n" +
                    "- Bills count: ${bills.size}\n" +
                    "- Total Sales: $currency ${totalSales.toInt()}\n" +
                    "- Estimated Profit: $currency ${totalProfit.toInt()}\n" +
                    "- Top sellers: ${topSellers.ifBlank { "No sales recorded yet" }}\n" +
                    "- Expiring / expired stock: ${expiring.ifBlank { "None" }}\n" +
                    "End with 2 practical tips to increase tomorrow's profit and clear slow/expiring stock."
            )
        }
        return streamPrompt(prompt)
    }

    suspend fun generateRestockPlan(
        shopName: String,
        products: List<ProductModel>
    ): Result<String> {
        val low = products.filter { it.isLowStock || it.soldCount > 0 }.take(20)
            .joinToString("\n") { "- ${it.name}: stock=${it.quantity}, limit=${it.lowStockLimit}, sold=${it.soldCount}, cost=${it.costPrice.toInt()}" }
        val prompt = content {
            text(
                "You are helping '$shopName' reorder stock.\nCurrent inventory data:\n${low.ifBlank { "No products added yet" }}\n" +
                    "1) Predict which items need urgent restocking first.\n" +
                    "2) Draft a ready-to-copy WhatsApp reorder message for the wholesaler in polite Roman Urdu + English."
            )
        }
        return streamPrompt(prompt)
    }

    suspend fun draftUdhaarReminder(
        shopName: String,
        currency: String,
        entry: UdhaarModel
    ): Result<String> {
        val prompt = content {
            text(
                "Write ONE polite, respectful WhatsApp payment reminder message (ready to send directly, no preamble) in friendly Roman Urdu from '$shopName' to '${entry.customerName}'. " +
                    "Pending Udhaar amount: $currency ${entry.amountDue.toInt()}. Note: ${entry.note.ifBlank { "Store items" }}. " +
                    "Keep it under 4 lines and respectful."
            )
        }
        return streamPrompt(prompt)
    }

    suspend fun compareShoppingList(
        currency: String,
        items: List<ShoppingItemModel>,
        nearbyDeals: List<ProductModel>
    ): Result<String> {
        val listText = items.joinToString("\n") { "- ${it.name} (${it.quantityText}) est $currency ${it.estimatedPrice.toInt()}" }
        val dealsText = nearbyDeals.take(10).joinToString("\n") {
            "- ${it.name}: $currency ${it.discountedPrice.toInt()} (${it.discountPercent}% off)"
        }
        val prompt = content {
            text(
                "Analyze this customer's shopping list:\n${listText.ifBlank { "Empty list" }}\n" +
                    "Local near-expiry / discounted deals available:\n${dealsText.ifBlank { "None listed" }}\n" +
                    "Give: 1) Total budget estimate & smart money-saving swaps, 2) Which shop categories to visit first (grocery, wholesale, pharmacy), and 3) 2 quick tips in Roman Urdu + English."
            )
        }
        return streamPrompt(prompt)
    }

    suspend fun identifyItemAndShops(
        queryText: String,
        bitmap: Bitmap?
    ): Result<String> {
        val prompt = content {
            text(
                "A customer is looking for an item or dish locally. Identify what it is, suggest which real shop category to check " +
                    "(e.g., Grocery Shop, Pharmacy, Restaurant/Cafe, Hotel, General Store), give an approximate buying checklist, " +
                    "and answer in friendly Roman Urdu + English."
            )
            if (bitmap != null) image(bitmap)
            if (queryText.isNotBlank()) text("Customer query: $queryText")
        }
        return streamPrompt(prompt)
    }
}
