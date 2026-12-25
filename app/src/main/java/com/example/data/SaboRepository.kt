package com.example.data

import android.content.Context
import com.example.data.local.BillEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ProductEntity
import com.example.data.local.ReceiptEntity
import com.example.data.local.SaboDatabase
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.UdhaarEntity
import com.example.data.remote.FirestoreRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class SaboRepository(
    context: Context,
    val prefs: PreferencesManager = PreferencesManager(context),
    private val db: SaboDatabase = SaboDatabase.getInstance(context),
    private val firestore: FirestoreRepository = FirestoreRepository(context)
) {
    private val dao = db.saboDao()
    private val auth get() = Firebase.auth

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "")

    fun observeProducts(uid: String?): Flow<List<ProductModel>> =
        if (uid.isNullOrBlank()) dao.observeProducts().map { list -> list.map { it.toDomain() } }
        else flow {
            emitAll(firestore.observeProducts(uid).catch { emitAll(dao.observeProducts().map { l -> l.map { it.toDomain() } }) })
        }

    fun observeBills(uid: String?): Flow<List<BillModel>> =
        if (uid.isNullOrBlank()) dao.observeBills().map { list -> list.map { it.toDomain() } }
        else flow {
            emitAll(firestore.observeBills(uid).catch { emitAll(dao.observeBills().map { l -> l.map { it.toDomain() } }) })
        }

    fun observeUdhaar(uid: String?): Flow<List<UdhaarModel>> =
        if (uid.isNullOrBlank()) dao.observeUdhaar().map { list -> list.map { it.toDomain() } }
        else flow {
            emitAll(firestore.observeUdhaar(uid).catch { emitAll(dao.observeUdhaar().map { l -> l.map { it.toDomain() } }) })
        }

    fun observeReceipts(uid: String?): Flow<List<ReceiptModel>> =
        if (uid.isNullOrBlank()) dao.observeReceipts().map { list -> list.map { it.toDomain() } }
        else flow {
            emitAll(firestore.observeReceipts(uid).catch { emitAll(dao.observeReceipts().map { l -> l.map { it.toDomain() } }) })
        }

    fun observeShoppingItems(uid: String?): Flow<List<ShoppingItemModel>> =
        if (uid.isNullOrBlank()) dao.observeShoppingItems().map { list -> list.map { it.toDomain() } }
        else flow {
            emitAll(firestore.observeShoppingItems(uid).catch { emitAll(dao.observeShoppingItems().map { l -> l.map { it.toDomain() } }) })
        }

    fun observeProfile(uid: String?): Flow<UserProfileModel> =
        if (uid.isNullOrBlank()) prefs.profileFlow
        else flow {
            emitAll(firestore.observeProfile(uid).map { it ?: UserProfileModel() }.catch { emitAll(prefs.profileFlow) })
        }

    suspend fun saveProduct(product: ProductModel, uid: String?): Result<Unit> {
        val isNew = product.id.isBlank()
        val final = if (isNew) product.copy(id = newId()) else product
        dao.upsertProduct(final.toEntity())
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.upsertProduct(final, isNew)
        } else Result.success(Unit)
    }

    suspend fun deleteProduct(productId: String, uid: String?): Result<Unit> {
        dao.deleteProduct(productId)
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.deleteProduct(productId)
        } else Result.success(Unit)
    }

    suspend fun saveBill(bill: BillModel, uid: String?): Result<BillModel> {
        val final = if (bill.id.isBlank()) bill.copy(id = newId()) else bill
        dao.upsertBill(final.toEntity())
        if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            val res = firestore.createBill(final)
            if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: Exception("Cloud sync failed"))
        }
        return Result.success(final)
    }

    suspend fun deleteBill(billId: String, uid: String?): Result<Unit> {
        dao.deleteBill(billId)
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.deleteBill(billId)
        } else Result.success(Unit)
    }

    suspend fun saveUdhaar(entry: UdhaarModel, uid: String?): Result<Unit> {
        val isNew = entry.id.isBlank()
        val final = if (isNew) entry.copy(id = newId()) else entry
        dao.upsertUdhaar(final.toEntity())
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.upsertUdhaar(final, isNew)
        } else Result.success(Unit)
    }

    suspend fun deleteUdhaar(entryId: String, uid: String?): Result<Unit> {
        dao.deleteUdhaar(entryId)
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.deleteUdhaar(entryId)
        } else Result.success(Unit)
    }

    suspend fun saveReceipt(receipt: ReceiptModel, uid: String?): Result<Unit> {
        val isNew = receipt.id.isBlank()
        val final = if (isNew) receipt.copy(id = newId()) else receipt
        dao.upsertReceipt(final.toEntity())
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.upsertReceipt(final, isNew)
        } else Result.success(Unit)
    }

    suspend fun deleteReceipt(receiptId: String, uid: String?): Result<Unit> {
        dao.deleteReceipt(receiptId)
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.deleteReceipt(receiptId)
        } else Result.success(Unit)
    }

    suspend fun saveShoppingItem(item: ShoppingItemModel, uid: String?): Result<Unit> {
        val isNew = item.id.isBlank()
        val final = if (isNew) item.copy(id = newId()) else item
        dao.upsertShoppingItem(final.toEntity())
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.upsertShoppingItem(final, isNew)
        } else Result.success(Unit)
    }

    suspend fun deleteShoppingItem(itemId: String, uid: String?): Result<Unit> {
        dao.deleteShoppingItem(itemId)
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.deleteShoppingItem(itemId)
        } else Result.success(Unit)
    }

    suspend fun saveProfile(profile: UserProfileModel, uid: String?): Result<Unit> {
        prefs.saveProfile(profile)
        return if (!uid.isNullOrBlank() && auth.currentUser?.uid == uid) {
            firestore.saveProfile(profile)
        } else Result.success(Unit)
    }

    private fun ProductModel.toEntity() = ProductEntity(
        id, name, category, costPrice, sellPrice, quantity,
        lowStockLimit, expiryEpochMs, discountPercent, flashDeal, soldCount
    )

    private fun BillModel.toEntity() = BillEntity(
        id, billNumber, shopName, shopWhatsapp, customerName, customerPhone,
        itemsSummary, subtotal, discount, total, estimatedProfit, paymentMethod.name, createdEpochMs
    )

    private fun UdhaarModel.toEntity() = UdhaarEntity(
        id, customerName, phone, amountDue, note, dueDateEpochMs, settled
    )

    private fun ReceiptModel.toEntity() = ReceiptEntity(
        id, title, shopName, amount, category, warrantyExpiryEpochMs, notes, createdEpochMs
    )

    private fun ShoppingItemModel.toEntity() = ShoppingItemEntity(
        id, name, quantityText, estimatedPrice, checked
    )
}
