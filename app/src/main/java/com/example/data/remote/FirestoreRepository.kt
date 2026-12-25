package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.BillModel
import com.example.data.FsBill
import com.example.data.FsProduct
import com.example.data.FsReceipt
import com.example.data.FsShoppingItem
import com.example.data.FsUdhaar
import com.example.data.FsUserProfile
import com.example.data.ProductModel
import com.example.data.ReceiptModel
import com.example.data.ShoppingItemModel
import com.example.data.UdhaarModel
import com.example.data.UserProfileModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync with cloud.")

    private fun <T> observeUserCollection(
        uid: String,
        collectionName: String,
        clazz: Class<T>,
        mapFn: (T) -> Any
    ): Flow<List<Any>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { mapFn(it) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProducts(uid: String): Flow<List<ProductModel>> = flow {
        val path = "users/$uid/products"
        emitAll(
            db.collection("users").document(uid).collection("products")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeBills(uid: String): Flow<List<BillModel>> = flow {
        val path = "users/$uid/bills"
        emitAll(
            db.collection("users").document(uid).collection("bills")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsBill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedByDescending { it.createdEpochMs }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeUdhaar(uid: String): Flow<List<UdhaarModel>> = flow {
        val path = "users/$uid/udhaar"
        emitAll(
            db.collection("users").document(uid).collection("udhaar")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsUdhaar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedWith(compareBy<UdhaarModel> { it.settled }.thenBy { it.dueDateEpochMs })
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeReceipts(uid: String): Flow<List<ReceiptModel>> = flow {
        val path = "users/$uid/receipts"
        emitAll(
            db.collection("users").document(uid).collection("receipts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsReceipt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedByDescending { it.createdEpochMs }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeShoppingItems(uid: String): Flow<List<ShoppingItemModel>> = flow {
        val path = "users/$uid/shopping_items"
        emitAll(
            db.collection("users").document(uid).collection("shopping_items")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedWith(compareBy<ShoppingItemModel> { it.checked }.thenBy { it.name.lowercase() })
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeProfile(uid: String): Flow<UserProfileModel?> = flow {
        val path = "users/$uid/profile/main"
        emitAll(
            db.collection("users").document(uid).collection("profile").document("main")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.toDomain()
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String): Nothing {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val ex = fsError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
        throw error
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { UUID.randomUUID().toString().replace("-", "") }.take(120)
    }

    suspend fun upsertProduct(product: ProductModel, isNew: Boolean): Result<Unit> {
        var path = "users/unknown/products"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(product.id)
            val ref = db.collection("users").document(uid).collection("products").document(docId)
            path = ref.path
            val baseFields = mapOf(
                "name" to product.name.trim().take(100),
                "category" to product.category.ifBlank { "Grocery" }.take(50),
                "costPrice" to product.costPrice.coerceIn(0.0, 10_000_000.0),
                "sellPrice" to product.sellPrice.coerceIn(0.0, 10_000_000.0),
                "quantity" to product.quantity.coerceIn(0, 1_000_000),
                "lowStockLimit" to product.lowStockLimit.coerceIn(0, 100_000),
                "expiryEpochMs" to product.expiryEpochMs.coerceAtLeast(0L),
                "discountPercent" to product.discountPercent.coerceIn(0, 90),
                "flashDeal" to product.flashDeal,
                "soldCount" to product.soldCount.coerceIn(0, 10_000_000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                val snap = ref.get().await()
                if (snap.exists()) {
                    ref.update(baseFields).await()
                } else {
                    ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        deleteDoc("products", sanitizeId(productId))

    suspend fun createBill(bill: BillModel): Result<Unit> {
        var path = "users/unknown/bills"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(bill.id)
            val ref = db.collection("users").document(uid).collection("bills").document(docId)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "billNumber" to bill.billNumber.take(40).ifBlank { "SH-1" },
                "shopName" to bill.shopName.take(100).ifBlank { "My Shop" },
                "shopWhatsapp" to bill.shopWhatsapp.take(30),
                "customerName" to bill.customerName.take(100),
                "customerPhone" to bill.customerPhone.take(30),
                "itemsSummary" to bill.itemsSummary.take(4000),
                "subtotal" to bill.subtotal.coerceIn(0.0, 100_000_000.0),
                "discount" to bill.discount.coerceIn(0.0, 100_000_000.0),
                "total" to bill.total.coerceIn(0.0, 100_000_000.0),
                "estimatedProfit" to bill.estimatedProfit.coerceIn(-100_000_000.0, 100_000_000.0),
                "paymentMethod" to bill.paymentMethod.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBill(billId: String): Result<Unit> =
        deleteDoc("bills", sanitizeId(billId))

    suspend fun upsertUdhaar(entry: UdhaarModel, isNew: Boolean): Result<Unit> {
        var path = "users/unknown/udhaar"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(entry.id)
            val ref = db.collection("users").document(uid).collection("udhaar").document(docId)
            path = ref.path
            val baseFields = mapOf(
                "customerName" to entry.customerName.trim().take(100),
                "phone" to entry.phone.trim().take(30),
                "amountDue" to entry.amountDue.coerceIn(0.0, 100_000_000.0),
                "note" to entry.note.trim().take(300),
                "dueDateEpochMs" to entry.dueDateEpochMs.coerceAtLeast(0L),
                "settled" to entry.settled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                val snap = ref.get().await()
                if (snap.exists()) ref.update(baseFields).await()
                else ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUdhaar(entryId: String): Result<Unit> =
        deleteDoc("udhaar", sanitizeId(entryId))

    suspend fun upsertReceipt(receipt: ReceiptModel, isNew: Boolean): Result<Unit> {
        var path = "users/unknown/receipts"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(receipt.id)
            val ref = db.collection("users").document(uid).collection("receipts").document(docId)
            path = ref.path
            val baseFields = mapOf(
                "title" to receipt.title.trim().take(120),
                "shopName" to receipt.shopName.trim().take(100),
                "amount" to receipt.amount.coerceIn(0.0, 100_000_000.0),
                "category" to receipt.category.ifBlank { "Grocery" }.take(50),
                "warrantyExpiryEpochMs" to receipt.warrantyExpiryEpochMs.coerceAtLeast(0L),
                "notes" to receipt.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                val snap = ref.get().await()
                if (snap.exists()) ref.update(baseFields).await()
                else ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReceipt(receiptId: String): Result<Unit> =
        deleteDoc("receipts", sanitizeId(receiptId))

    suspend fun upsertShoppingItem(item: ShoppingItemModel, isNew: Boolean): Result<Unit> {
        var path = "users/unknown/shopping_items"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(item.id)
            val ref = db.collection("users").document(uid).collection("shopping_items").document(docId)
            path = ref.path
            val baseFields = mapOf(
                "name" to item.name.trim().take(100),
                "quantityText" to item.quantityText.trim().take(40),
                "estimatedPrice" to item.estimatedPrice.coerceIn(0.0, 10_000_000.0),
                "checked" to item.checked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                val snap = ref.get().await()
                if (snap.exists()) ref.update(baseFields).await()
                else ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItem(itemId: String): Result<Unit> =
        deleteDoc("shopping_items", sanitizeId(itemId))

    suspend fun saveProfile(profile: UserProfileModel): Result<Unit> {
        var path = "users/unknown/profile/main"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("profile").document("main")
            path = ref.path
            val fields = mapOf(
                "shopName" to profile.shopName.trim().take(100).ifBlank { "My Shop" },
                "shopWhatsapp" to profile.shopWhatsapp.trim().take(30),
                "currencySymbol" to profile.currencySymbol.trim().take(10).ifBlank { "Rs" },
                "loyaltyPoints" to profile.loyaltyPoints.coerceIn(0, 10_000_000),
                "streakDays" to profile.streakDays.coerceIn(0, 100_000),
                "lastCheckInDay" to profile.lastCheckInDay.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                ref.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collectionName: String, docId: String): Result<Unit> {
        var path = "users/unknown/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection(collectionName).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
