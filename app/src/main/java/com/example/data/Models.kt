package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppMode { CUSTOMER, OWNER }

enum class CustomerTab { HOME, NEARBY, DEALS, VAULT, LIST_AI }

enum class OwnerTab { HOME, BILLING, INVENTORY, KHATA, AI_TOOLS }

enum class PaymentMethod { CASH, ONLINE, UDHAAR }

enum class PlaceCategory(val label: String) {
    ALL("All"),
    SHOP("Shops"),
    HOTEL("Hotels"),
    FOOD("Food & Cafe"),
    PHARMACY("Pharmacy")
}

data class AdConfig(
    val bannerUrlOrHtml: String = "",
    val nativeUrlOrHtml: String = "",
    val directLinkUrl: String = "",
    val interstitialUrlOrHtml: String = "",
    val adsEnabled: Boolean = true
) {
    val hasBanner: Boolean get() = bannerUrlOrHtml.isNotBlank()
    val hasNative: Boolean get() = nativeUrlOrHtml.isNotBlank()
    val hasDirectLink: Boolean get() = directLinkUrl.isNotBlank()
    val hasInterstitial: Boolean get() = interstitialUrlOrHtml.isNotBlank()
}

data class ProductModel(
    val id: String = "",
    val name: String = "",
    val category: String = "Grocery",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val quantity: Int = 0,
    val lowStockLimit: Int = 5,
    val expiryEpochMs: Long = 0L,
    val discountPercent: Int = 0,
    val flashDeal: Boolean = false,
    val soldCount: Int = 0
) {
    val daysToExpiry: Long?
        get() = if (expiryEpochMs <= 0L) null else {
            val diff = expiryEpochMs - System.currentTimeMillis()
            diff / 86_400_000L
        }

    val isExpired: Boolean
        get() = expiryEpochMs > 0L && expiryEpochMs < System.currentTimeMillis()

    val isExpiringSoon: Boolean
        get() {
            if (expiryEpochMs <= 0L) return false
            val diff = expiryEpochMs - System.currentTimeMillis()
            return diff >= 0L && diff <= 14L * 86_400_000L
        }

    val isLowStock: Boolean
        get() = quantity <= lowStockLimit

    val discountedPrice: Double
        get() = if (discountPercent > 0) sellPrice * (1.0 - discountPercent / 100.0) else sellPrice
}

data class BillLineItem(
    val productId: String = "",
    val name: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val costPrice: Double = 0.0
) {
    val lineTotal: Double get() = quantity * unitPrice
    val lineProfit: Double get() = if (costPrice > 0.0) (unitPrice - costPrice) * quantity else unitPrice * 0.15 * quantity
}

data class BillModel(
    val id: String = "",
    val billNumber: String = "",
    val shopName: String = "",
    val shopWhatsapp: String = "",
    val customerName: String = "Walk-in Customer",
    val customerPhone: String = "",
    val itemsSummary: String = "",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val estimatedProfit: Double = 0.0,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val createdEpochMs: Long = System.currentTimeMillis()
)

data class UdhaarModel(
    val id: String = "",
    val customerName: String = "",
    val phone: String = "",
    val amountDue: Double = 0.0,
    val note: String = "",
    val dueDateEpochMs: Long = 0L,
    val settled: Boolean = false
) {
    val isOverdue: Boolean
        get() = !settled && dueDateEpochMs > 0L && dueDateEpochMs < System.currentTimeMillis()
}

data class ReceiptModel(
    val id: String = "",
    val title: String = "",
    val shopName: String = "",
    val amount: Double = 0.0,
    val category: String = "Grocery",
    val warrantyExpiryEpochMs: Long = 0L,
    val notes: String = "",
    val createdEpochMs: Long = System.currentTimeMillis()
)

data class ShoppingItemModel(
    val id: String = "",
    val name: String = "",
    val quantityText: String = "1",
    val estimatedPrice: Double = 0.0,
    val checked: Boolean = false
)

data class UserProfileModel(
    val shopName: String = "My Shop",
    val shopWhatsapp: String = "",
    val currencySymbol: String = "Rs",
    val loyaltyPoints: Int = 20,
    val streakDays: Int = 1,
    val lastCheckInDay: Long = 0L
)

data class NearbyPlace(
    val id: String,
    val name: String,
    val category: PlaceCategory,
    val categoryDetail: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int,
    val address: String,
    val phone: String
)

data class ParsedParchiItem(
    val name: String,
    val quantity: Int,
    val unitPrice: Double
)

// --- Firestore DTOs (1:1 match with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class FsProduct(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Grocery",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val quantity: Long = 0L,
    val lowStockLimit: Long = 5L,
    val expiryEpochMs: Long = 0L,
    val discountPercent: Long = 0L,
    val flashDeal: Boolean = false,
    val soldCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = ProductModel(
        id = id,
        name = name,
        category = category,
        costPrice = costPrice,
        sellPrice = sellPrice,
        quantity = quantity.toInt(),
        lowStockLimit = lowStockLimit.toInt(),
        expiryEpochMs = expiryEpochMs,
        discountPercent = discountPercent.toInt(),
        flashDeal = flashDeal,
        soldCount = soldCount.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class FsBill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val billNumber: String = "",
    val shopName: String = "",
    val shopWhatsapp: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val itemsSummary: String = "",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val estimatedProfit: Double = 0.0,
    val paymentMethod: String = "CASH",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = BillModel(
        id = id,
        billNumber = billNumber,
        shopName = shopName,
        shopWhatsapp = shopWhatsapp,
        customerName = customerName,
        customerPhone = customerPhone,
        itemsSummary = itemsSummary,
        subtotal = subtotal,
        discount = discount,
        total = total,
        estimatedProfit = estimatedProfit,
        paymentMethod = PaymentMethod.entries.firstOrNull { it.name == paymentMethod } ?: PaymentMethod.CASH,
        createdEpochMs = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsUdhaar(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val amountDue: Double = 0.0,
    val note: String = "",
    val dueDateEpochMs: Long = 0L,
    val settled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = UdhaarModel(
        id = id,
        customerName = customerName,
        phone = phone,
        amountDue = amountDue,
        note = note,
        dueDateEpochMs = dueDateEpochMs,
        settled = settled
    )
}

@Keep
@IgnoreExtraProperties
data class FsReceipt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val shopName: String = "",
    val amount: Double = 0.0,
    val category: String = "Grocery",
    val warrantyExpiryEpochMs: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = ReceiptModel(
        id = id,
        title = title,
        shopName = shopName,
        amount = amount,
        category = category,
        warrantyExpiryEpochMs = warrantyExpiryEpochMs,
        notes = notes,
        createdEpochMs = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val quantityText: String = "1",
    val estimatedPrice: Double = 0.0,
    val checked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = ShoppingItemModel(
        id = id,
        name = name,
        quantityText = quantityText,
        estimatedPrice = estimatedPrice,
        checked = checked
    )
}

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "My Shop",
    val shopWhatsapp: String = "",
    val currencySymbol: String = "Rs",
    val loyaltyPoints: Long = 20L,
    val streakDays: Long = 1L,
    val lastCheckInDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = UserProfileModel(
        shopName = shopName,
        shopWhatsapp = shopWhatsapp,
        currencySymbol = currencySymbol,
        loyaltyPoints = loyaltyPoints.toInt(),
        streakDays = streakDays.toInt(),
        lastCheckInDay = lastCheckInDay
    )
}
