package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "shop_profile")
data class ShopProfile(
    @PrimaryKey val id: Int = 1,
    val shopName: String = "Krishna Furniture",
    val ownerName: String = "Krishna Kumar",
    val phone: String = "98290 00000",
    val address: String = "Patwar Ghar Ke Pass",
    val city: String = "Bidasar",
    val logoUri: String = "",
    val enableGst: Boolean = false,
    val gstNumber: String = "",
    val defaultGstPercent: Double = 18.0,
    val languageCode: String = "hi",
    val pinEnabled: Boolean = false,
    val pinCode: String = "",
    val isOnboardingDone: Boolean = false,
    val lastBackupAt: Long = 0L
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameEn: String,
    val nameHi: String,
    val imageKey: String = "showroom", // maps to bundled drawable or file path
    val sortOrder: Int = 0,
    val isCustom: Boolean = false
)

@Entity(
    tableName = "furniture_items",
    indices = [Index("categoryId"), Index("modelCode")]
)
data class FurnitureItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val name: String,
    val modelCode: String,
    val qualityMaterial: String = "",
    val color: String = "",
    val dimensions: String = "",
    val brand: String = "",
    val supplier: String = "",
    val description: String = "",
    val availableQty: Int = 0,
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val minSellingPrice: Double = 0.0,
    val minStockAlert: Int = 2,
    val primaryImageUri: String = "res:img_hero_showroom",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "item_images",
    foreignKeys = [
        ForeignKey(
            entity = FurnitureItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId")]
)
data class ItemImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val imageUri: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "stock_movements", indices = [Index("itemId")])
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val itemName: String,
    val deltaQty: Int, // positive = added, negative = sold
    val previousQty: Int,
    val newQty: Int,
    val reason: String,
    val referenceBillNo: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers", indices = [Index("phone")])
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val totalPurchases: Int = 0,
    val totalSpent: Double = 0.0,
    val outstandingBalance: Double = 0.0,
    val lastPurchaseAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bills", indices = [Index(value = ["billNumber"], unique = true)])
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNumber: String,
    val customerId: Long? = null,
    val customerName: String,
    val customerPhone: String,
    val subtotal: Double,
    val discountAmount: Double = 0.0,
    val gstAmount: Double = 0.0,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingBalance: Double,
    val paymentMode: String, // Cash, UPI, Card, Credit
    val paymentStatus: String, // Paid, Partially Paid, Pending
    val isCancelled: Boolean = false,
    val cancelReason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bill_items",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("billId"), Index("itemId")]
)
data class BillItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val itemId: Long,
    val itemName: String,
    val categoryName: String,
    val imageUri: String,
    val quantity: Int,
    val unitSellingPrice: Double,
    val unitPurchaseCost: Double, // Historical cost snapshot for accurate profit reports!
    val lineTotal: Double,
    val returnedQty: Int = 0
)

@Entity(tableName = "payments", indices = [Index("billId"), Index("customerId")])
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val customerId: Long?,
    val amount: Double,
    val mode: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "returns", indices = [Index("billId"), Index("itemId")])
data class ReturnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val billNumber: String,
    val itemId: Long,
    val itemName: String,
    val quantity: Int,
    val refundAmount: Double,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_designs")
data class SavedDesignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryTag: String,
    val style: String,
    val materialNote: String,
    val imageUri: String,
    val sourceLabel: String,
    val sourceUrl: String = "",
    val isFavorite: Boolean = false,
    val isAiGenerated: Boolean = false,
    val aspectHeightRatio: Float = 1.2f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val settingKey: String,
    val settingValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)

// Domain / Aggregate helper models
data class CartLine(
    val item: FurnitureItemEntity,
    val categoryName: String,
    val quantity: Int,
    val customUnitPrice: Double
) {
    val lineTotal: Double get() = quantity * customUnitPrice
}

data class SaleHistoryRow(
    val billItemId: Long,
    val billId: Long,
    val billNumber: String,
    val customerName: String,
    val itemName: String,
    val categoryName: String,
    val imageUri: String,
    val quantity: Int,
    val returnedQty: Int,
    val unitSellingPrice: Double,
    val lineTotal: Double,
    val isCancelled: Boolean,
    val createdAt: Long
)

data class CategoryReportEntry(
    val categoryName: String,
    val piecesSold: Int,
    val salesAmount: Double
)

data class ItemReportEntry(
    val itemId: Long,
    val itemName: String,
    val categoryName: String,
    val quantitySold: Int,
    val salesAmount: Double,
    val profitAmount: Double
)

data class ReportSummary(
    val totalBills: Int = 0,
    val totalPiecesSold: Int = 0,
    val totalSales: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val totalPurchaseCost: Double = 0.0,
    val grossProfit: Double = 0.0,
    val outstandingBalance: Double = 0.0,
    val bestCategory: String = "-",
    val bestItem: String = "-",
    val slowMovingItems: List<String> = emptyList(),
    val remainingStockPieces: Int = 0,
    val categoryBreakdown: List<CategoryReportEntry> = emptyList(),
    val itemBreakdown: List<ItemReportEntry> = emptyList()
)

enum class StockStatus { IN_STOCK, LOW_STOCK, OUT_OF_STOCK }

fun FurnitureItemEntity.stockStatus(): StockStatus = when {
    availableQty <= 0 -> StockStatus.OUT_OF_STOCK
    availableQty <= minStockAlert -> StockStatus.LOW_STOCK
    else -> StockStatus.IN_STOCK
}
