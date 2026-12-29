package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FurnitureDao {

    // Shop Profile
    @Query("SELECT * FROM shop_profile WHERE id = 1")
    fun observeShopProfile(): Flow<ShopProfile?>

    @Query("SELECT * FROM shop_profile WHERE id = 1")
    suspend fun getShopProfileOnce(): ShopProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopProfile(profile: ShopProfile)

    // Categories
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    // Furniture Items
    @Query("SELECT * FROM furniture_items ORDER BY createdAt DESC")
    fun observeAllItems(): Flow<List<FurnitureItemEntity>>

    @Query("SELECT * FROM furniture_items ORDER BY createdAt DESC")
    suspend fun getAllItemsOnce(): List<FurnitureItemEntity>

    @Query("SELECT * FROM furniture_items WHERE id = :id")
    fun observeItemById(id: Long): Flow<FurnitureItemEntity?>

    @Query("SELECT * FROM furniture_items WHERE id = :id")
    suspend fun getItemByIdOnce(id: Long): FurnitureItemEntity?

    @Query("SELECT * FROM furniture_items WHERE categoryId = :categoryId ORDER BY createdAt DESC")
    fun observeItemsByCategory(categoryId: Long): Flow<List<FurnitureItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: FurnitureItemEntity): Long

    @Update
    suspend fun updateItem(item: FurnitureItemEntity)

    @Query("DELETE FROM furniture_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    // Item Images
    @Query("SELECT * FROM item_images WHERE itemId = :itemId ORDER BY sortOrder ASC, id ASC")
    fun observeImagesForItem(itemId: Long): Flow<List<ItemImageEntity>>

    @Query("SELECT * FROM item_images")
    suspend fun getAllItemImagesOnce(): List<ItemImageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItemImage(image: ItemImageEntity): Long

    @Query("DELETE FROM item_images WHERE itemId = :itemId")
    suspend fun deleteImagesForItem(itemId: Long)

    // Stock Movements
    @Query("SELECT * FROM stock_movements WHERE itemId = :itemId ORDER BY createdAt DESC")
    fun observeStockMovementsForItem(itemId: Long): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC LIMIT 100")
    fun observeAllStockMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements")
    suspend fun getAllStockMovementsOnce(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity): Long

    // Customers
    @Query("SELECT * FROM customers ORDER BY lastPurchaseAt DESC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY lastPurchaseAt DESC")
    suspend fun getCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE phone = :phone LIMIT 1")
    suspend fun getCustomerByPhone(phone: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    // Bills & Bill Items
    @Query("SELECT * FROM bills ORDER BY createdAt DESC")
    fun observeBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills ORDER BY createdAt DESC")
    suspend fun getBillsOnce(): List<BillEntity>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getBillByIdOnce(id: Long): BillEntity?

    @Query("SELECT * FROM bills WHERE id = :id")
    fun observeBillById(id: Long): Flow<BillEntity?>

    @Query("SELECT COUNT(*) FROM bills")
    suspend fun getBillCount(): Int

    @Query("SELECT * FROM bills WHERE billNumber = :billNumber LIMIT 1")
    suspend fun getBillByNumber(billNumber: String): BillEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBill(bill: BillEntity): Long

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Query("SELECT * FROM bill_items WHERE billId = :billId ORDER BY id ASC")
    fun observeBillItems(billId: Long): Flow<List<BillItemEntity>>

    @Query("SELECT * FROM bill_items WHERE billId = :billId ORDER BY id ASC")
    suspend fun getBillItemsOnce(billId: Long): List<BillItemEntity>

    @Query("SELECT * FROM bill_items")
    suspend fun getAllBillItemsOnce(): List<BillItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItem(billItem: BillItemEntity): Long

    @Update
    suspend fun updateBillItem(billItem: BillItemEntity)

    @Query(
        """
        SELECT 
            bi.id AS billItemId,
            b.id AS billId,
            b.billNumber AS billNumber,
            b.customerName AS customerName,
            bi.itemName AS itemName,
            bi.categoryName AS categoryName,
            bi.imageUri AS imageUri,
            bi.quantity AS quantity,
            bi.returnedQty AS returnedQty,
            bi.unitSellingPrice AS unitSellingPrice,
            bi.lineTotal AS lineTotal,
            b.isCancelled AS isCancelled,
            b.createdAt AS createdAt
        FROM bill_items bi
        INNER JOIN bills b ON b.id = bi.billId
        ORDER BY b.createdAt DESC, bi.id DESC
        """
    )
    fun observeSalesHistory(): Flow<List<SaleHistoryRow>>

    // Payments
    @Query("SELECT * FROM payments WHERE billId = :billId ORDER BY createdAt DESC")
    fun observePaymentsForBill(billId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments")
    suspend fun getAllPaymentsOnce(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    // Returns
    @Query("SELECT * FROM returns ORDER BY createdAt DESC")
    fun observeReturns(): Flow<List<ReturnEntity>>

    @Query("SELECT * FROM returns")
    suspend fun getAllReturnsOnce(): List<ReturnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturn(returnEntity: ReturnEntity): Long

    // Saved Designs (AI Discovery)
    @Query("SELECT * FROM saved_designs ORDER BY createdAt DESC")
    fun observeSavedDesigns(): Flow<List<SavedDesignEntity>>

    @Query("SELECT * FROM saved_designs")
    suspend fun getAllSavedDesignsOnce(): List<SavedDesignEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedDesign(design: SavedDesignEntity): Long

    @Update
    suspend fun updateSavedDesign(design: SavedDesignEntity)

    @Query("DELETE FROM saved_designs WHERE id = :id")
    suspend fun deleteSavedDesignById(id: Long)

    // App Settings
    @Query("SELECT * FROM app_settings")
    suspend fun getAllSettingsOnce(): List<AppSettingsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: AppSettingsEntity)

    // Restore helpers
    @Query("DELETE FROM bill_items") suspend fun clearBillItems()
    @Query("DELETE FROM bills") suspend fun clearBills()
    @Query("DELETE FROM payments") suspend fun clearPayments()
    @Query("DELETE FROM returns") suspend fun clearReturns()
    @Query("DELETE FROM stock_movements") suspend fun clearStockMovements()
    @Query("DELETE FROM item_images") suspend fun clearItemImages()
    @Query("DELETE FROM furniture_items") suspend fun clearFurnitureItems()
    @Query("DELETE FROM categories") suspend fun clearCategories()
    @Query("DELETE FROM customers") suspend fun clearCustomers()
    @Query("DELETE FROM saved_designs") suspend fun clearSavedDesigns()

    // =========================================================================
    // ATOMIC TRANSACTIONS (prevent mismatched stock & billing records)
    // =========================================================================

    @Transaction
    suspend fun addItemWithInitialStock(
        item: FurnitureItemEntity,
        extraImageUris: List<String>
    ): Long {
        val itemId = insertItem(item)
        val allImages = (listOf(item.primaryImageUri) + extraImageUris).distinct().filter { it.isNotBlank() }
        allImages.forEachIndexed { idx, uri ->
            insertItemImage(ItemImageEntity(itemId = itemId, imageUri = uri, sortOrder = idx))
        }
        if (item.availableQty > 0) {
            insertStockMovement(
                StockMovementEntity(
                    itemId = itemId,
                    itemName = item.name,
                    deltaQty = item.availableQty,
                    previousQty = 0,
                    newQty = item.availableQty,
                    reason = "Initial Stock Added"
                )
            )
        }
        return itemId
    }

    @Transaction
    suspend fun adjustStockAtomic(itemId: Long, deltaQty: Int, reason: String) {
        val existing = getItemByIdOnce(itemId) ?: throw IllegalStateException("Item not found")
        val newQty = existing.availableQty + deltaQty
        if (newQty < 0) throw IllegalStateException("Stock cannot go below zero")
        updateItem(existing.copy(availableQty = newQty, updatedAt = System.currentTimeMillis()))
        insertStockMovement(
            StockMovementEntity(
                itemId = itemId,
                itemName = existing.name,
                deltaQty = deltaQty,
                previousQty = existing.availableQty,
                newQty = newQty,
                reason = reason
            )
        )
    }

    @Transaction
    suspend fun createBillAtomic(
        billNumber: String,
        customerName: String,
        customerPhone: String,
        cartLines: List<CartLine>,
        discountAmount: Double,
        gstAmount: Double,
        paidAmount: Double,
        paymentMode: String,
        now: Long = System.currentTimeMillis()
    ): Long {
        require(cartLines.isNotEmpty()) { "Cart is empty" }
        // 1. Validate live stock before making any writes
        val liveItems = cartLines.map { line ->
            val live = getItemByIdOnce(line.item.id)
                ?: throw IllegalStateException("Item ${line.item.name} not found")
            if (line.quantity <= 0) {
                throw IllegalStateException("Invalid quantity for ${live.name}")
            }
            if (live.availableQty < line.quantity) {
                throw IllegalStateException("Only ${live.availableQty} pcs available for ${live.name}")
            }
            live to line
        }

        val subtotal = liveItems.sumOf { (_, line) -> line.lineTotal }
        val totalAmount = (subtotal - discountAmount + gstAmount).coerceAtLeast(0.0)
        val clampedPaid = paidAmount.coerceIn(0.0, totalAmount)
        val balance = (totalAmount - clampedPaid).coerceAtLeast(0.0)
        val status = when {
            balance <= 0.01 -> "Paid"
            clampedPaid <= 0.01 -> "Pending"
            else -> "Partially Paid"
        }

        // 2. Upsert customer record automatically from bill
        val cleanPhone = customerPhone.trim()
        val cleanName = customerName.trim().ifBlank { "Walk-in Customer" }
        val customerId: Long? = if (cleanPhone.isNotBlank() || cleanName != "Walk-in Customer") {
            val existingCust = if (cleanPhone.isNotBlank()) getCustomerByPhone(cleanPhone) else null
            if (existingCust != null) {
                updateCustomer(
                    existingCust.copy(
                        name = cleanName,
                        totalPurchases = existingCust.totalPurchases + 1,
                        totalSpent = existingCust.totalSpent + totalAmount,
                        outstandingBalance = existingCust.outstandingBalance + balance,
                        lastPurchaseAt = now
                    )
                )
                existingCust.id
            } else {
                insertCustomer(
                    CustomerEntity(
                        name = cleanName,
                        phone = cleanPhone,
                        totalPurchases = 1,
                        totalSpent = totalAmount,
                        outstandingBalance = balance,
                        lastPurchaseAt = now
                    )
                )
            }
        } else null

        // 3. Insert bill header
        val billId = insertBill(
            BillEntity(
                billNumber = billNumber,
                customerId = customerId,
                customerName = cleanName,
                customerPhone = cleanPhone,
                subtotal = subtotal,
                discountAmount = discountAmount,
                gstAmount = gstAmount,
                totalAmount = totalAmount,
                paidAmount = clampedPaid,
                remainingBalance = balance,
                paymentMode = paymentMode,
                paymentStatus = status,
                createdAt = now
            )
        )

        // 4. Insert line items with historical purchase cost snapshot + reduce stock + log movement
        liveItems.forEach { (live, line) ->
            insertBillItem(
                BillItemEntity(
                    billId = billId,
                    itemId = live.id,
                    itemName = live.name,
                    categoryName = line.categoryName,
                    imageUri = live.primaryImageUri,
                    quantity = line.quantity,
                    unitSellingPrice = line.customUnitPrice,
                    unitPurchaseCost = live.purchasePrice, // frozen historical cost!
                    lineTotal = line.lineTotal
                )
            )
            val newQty = live.availableQty - line.quantity
            updateItem(live.copy(availableQty = newQty, updatedAt = now))
            insertStockMovement(
                StockMovementEntity(
                    itemId = live.id,
                    itemName = live.name,
                    deltaQty = -line.quantity,
                    previousQty = live.availableQty,
                    newQty = newQty,
                    reason = "Sold (Bill $billNumber)",
                    referenceBillNo = billNumber,
                    createdAt = now
                )
            )
        }

        // 5. Record initial payment if paid > 0
        if (clampedPaid > 0.0) {
            insertPayment(
                PaymentEntity(
                    billId = billId,
                    customerId = customerId,
                    amount = clampedPaid,
                    mode = paymentMode,
                    note = "Initial bill payment",
                    createdAt = now
                )
            )
        }

        return billId
    }

    @Transaction
    suspend fun cancelBillAtomic(billId: Long, reason: String) {
        val bill = getBillByIdOnce(billId) ?: return
        if (bill.isCancelled) return
        val items = getBillItemsOnce(billId)
        val now = System.currentTimeMillis()

        items.forEach { bi ->
            val unreturned = (bi.quantity - bi.returnedQty).coerceAtLeast(0)
            if (unreturned > 0) {
                val live = getItemByIdOnce(bi.itemId)
                if (live != null) {
                    val newQty = live.availableQty + unreturned
                    updateItem(live.copy(availableQty = newQty, updatedAt = now))
                    insertStockMovement(
                        StockMovementEntity(
                            itemId = live.id,
                            itemName = live.name,
                            deltaQty = unreturned,
                            previousQty = live.availableQty,
                            newQty = newQty,
                            reason = "Bill Cancelled (${bill.billNumber})",
                            referenceBillNo = bill.billNumber,
                            createdAt = now
                        )
                    )
                }
                insertReturn(
                    ReturnEntity(
                        billId = bill.id,
                        billNumber = bill.billNumber,
                        itemId = bi.itemId,
                        itemName = bi.itemName,
                        quantity = unreturned,
                        refundAmount = unreturned * bi.unitSellingPrice,
                        reason = reason.ifBlank { "Bill Cancelled" },
                        createdAt = now
                    )
                )
            }
        }

        updateBill(
            bill.copy(
                isCancelled = true,
                cancelReason = reason.ifBlank { "Cancelled by owner" },
                remainingBalance = 0.0,
                paymentStatus = "Cancelled"
            )
        )

        // Reverse customer balances
        val phone = bill.customerPhone
        if (phone.isNotBlank()) {
            val cust = getCustomerByPhone(phone)
            if (cust != null) {
                updateCustomer(
                    cust.copy(
                        totalPurchases = (cust.totalPurchases - 1).coerceAtLeast(0),
                        totalSpent = (cust.totalSpent - bill.totalAmount).coerceAtLeast(0.0),
                        outstandingBalance = (cust.outstandingBalance - bill.remainingBalance).coerceAtLeast(0.0)
                    )
                )
            }
        }
    }

    @Transaction
    suspend fun collectBillPaymentAtomic(billId: Long, amount: Double, mode: String, note: String) {
        val bill = getBillByIdOnce(billId) ?: return
        if (bill.isCancelled || amount <= 0.0) return
        val applyAmount = amount.coerceAtMost(bill.remainingBalance)
        val newPaid = bill.paidAmount + applyAmount
        val newBalance = (bill.totalAmount - newPaid).coerceAtLeast(0.0)
        val status = if (newBalance <= 0.01) "Paid" else "Partially Paid"
        updateBill(bill.copy(paidAmount = newPaid, remainingBalance = newBalance, paymentStatus = status))
        insertPayment(
            PaymentEntity(
                billId = billId,
                customerId = bill.customerId,
                amount = applyAmount,
                mode = mode,
                note = note.ifBlank { "Balance payment collected" }
            )
        )
        if (bill.customerPhone.isNotBlank()) {
            getCustomerByPhone(bill.customerPhone)?.let { cust ->
                updateCustomer(
                    cust.copy(outstandingBalance = (cust.outstandingBalance - applyAmount).coerceAtLeast(0.0))
                )
            }
        }
    }
}
