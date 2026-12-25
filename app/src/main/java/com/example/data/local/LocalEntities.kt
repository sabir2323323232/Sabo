package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.BillModel
import com.example.data.PaymentMethod
import com.example.data.ProductModel
import com.example.data.ReceiptModel
import com.example.data.ShoppingItemModel
import com.example.data.UdhaarModel
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val costPrice: Double,
    val sellPrice: Double,
    val quantity: Int,
    val lowStockLimit: Int,
    val expiryEpochMs: Long,
    val discountPercent: Int,
    val flashDeal: Boolean,
    val soldCount: Int
) {
    fun toDomain() = ProductModel(
        id, name, category, costPrice, sellPrice, quantity,
        lowStockLimit, expiryEpochMs, discountPercent, flashDeal, soldCount
    )
}

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val billNumber: String,
    val shopName: String,
    val shopWhatsapp: String,
    val customerName: String,
    val customerPhone: String,
    val itemsSummary: String,
    val subtotal: Double,
    val discount: Double,
    val total: Double,
    val estimatedProfit: Double,
    val paymentMethod: String,
    val createdEpochMs: Long
) {
    fun toDomain() = BillModel(
        id, billNumber, shopName, shopWhatsapp, customerName, customerPhone,
        itemsSummary, subtotal, discount, total, estimatedProfit,
        PaymentMethod.entries.firstOrNull { it.name == paymentMethod } ?: PaymentMethod.CASH,
        createdEpochMs
    )
}

@Entity(tableName = "udhaar")
data class UdhaarEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val phone: String,
    val amountDue: Double,
    val note: String,
    val dueDateEpochMs: Long,
    val settled: Boolean
) {
    fun toDomain() = UdhaarModel(id, customerName, phone, amountDue, note, dueDateEpochMs, settled)
}

@Entity(tableName = "receipts")
data class ReceiptEntity(
    @PrimaryKey val id: String,
    val title: String,
    val shopName: String,
    val amount: Double,
    val category: String,
    val warrantyExpiryEpochMs: Long,
    val notes: String,
    val createdEpochMs: Long
) {
    fun toDomain() = ReceiptModel(
        id, title, shopName, amount, category, warrantyExpiryEpochMs, notes, createdEpochMs
    )
}

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val quantityText: String,
    val estimatedPrice: Double,
    val checked: Boolean
) {
    fun toDomain() = ShoppingItemModel(id, name, quantityText, estimatedPrice, checked)
}

@Dao
interface SaboDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: String)

    @Query("SELECT * FROM bills ORDER BY createdEpochMs DESC")
    fun observeBills(): Flow<List<BillEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBill(bill: BillEntity)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteBill(id: String)

    @Query("SELECT * FROM udhaar ORDER BY settled ASC, dueDateEpochMs ASC")
    fun observeUdhaar(): Flow<List<UdhaarEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUdhaar(entry: UdhaarEntity)

    @Query("DELETE FROM udhaar WHERE id = :id")
    suspend fun deleteUdhaar(id: String)

    @Query("SELECT * FROM receipts ORDER BY createdEpochMs DESC")
    fun observeReceipts(): Flow<List<ReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReceipt(receipt: ReceiptEntity)

    @Query("DELETE FROM receipts WHERE id = :id")
    suspend fun deleteReceipt(id: String)

    @Query("SELECT * FROM shopping_items ORDER BY checked ASC, name ASC")
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShoppingItem(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteShoppingItem(id: String)
}

@Database(
    entities = [
        ProductEntity::class,
        BillEntity::class,
        UdhaarEntity::class,
        ReceiptEntity::class,
        ShoppingItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SaboDatabase : RoomDatabase() {
    abstract fun saboDao(): SaboDao

    companion object {
        @Volatile
        private var INSTANCE: SaboDatabase? = null

        fun getInstance(context: Context): SaboDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaboDatabase::class.java,
                    "sabo_helper.db"
                ).build().also { INSTANCE = it }
            }
    }
}
