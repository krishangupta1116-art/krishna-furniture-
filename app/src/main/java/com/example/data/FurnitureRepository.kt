package com.example.data

import android.content.Context
import android.net.Uri
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class FurnitureRepository(private val dao: FurnitureDao) {

    val shopProfile: Flow<ShopProfile?> = dao.observeShopProfile()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val allItems: Flow<List<FurnitureItemEntity>> = dao.observeAllItems()
    val bills: Flow<List<BillEntity>> = dao.observeBills()
    val salesHistory: Flow<List<SaleHistoryRow>> = dao.observeSalesHistory()
    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()
    val stockMovements: Flow<List<StockMovementEntity>> = dao.observeAllStockMovements()
    val savedDesigns: Flow<List<SavedDesignEntity>> = dao.observeSavedDesigns()
    val returns: Flow<List<ReturnEntity>> = dao.observeReturns()

    fun observeItemById(id: Long): Flow<FurnitureItemEntity?> = dao.observeItemById(id)
    fun observeItemsByCategory(categoryId: Long): Flow<List<FurnitureItemEntity>> = dao.observeItemsByCategory(categoryId)
    fun observeImagesForItem(itemId: Long): Flow<List<ItemImageEntity>> = dao.observeImagesForItem(itemId)
    fun observeStockMovementsForItem(itemId: Long): Flow<List<StockMovementEntity>> = dao.observeStockMovementsForItem(itemId)
    fun observeBillById(billId: Long): Flow<BillEntity?> = dao.observeBillById(billId)
    fun observeBillItems(billId: Long): Flow<List<BillItemEntity>> = dao.observeBillItems(billId)
    fun observePaymentsForBill(billId: Long): Flow<List<PaymentEntity>> = dao.observePaymentsForBill(billId)

    suspend fun ensureSeeded() {
        SeedData.seed(dao)
    }

    suspend fun saveShopProfile(profile: ShopProfile) = dao.upsertShopProfile(profile)

    suspend fun addCategory(nameEn: String, nameHi: String, imageKey: String = "res:img_hero_showroom") {
        val current = dao.getCategoriesOnce()
        dao.insertCategory(
            CategoryEntity(
                nameEn = nameEn.trim(),
                nameHi = nameHi.trim().ifBlank { nameEn.trim() },
                imageKey = imageKey,
                sortOrder = (current.maxOfOrNull { it.sortOrder } ?: 0) + 1,
                isCustom = true
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity) = dao.updateCategory(category)
    suspend fun deleteCategory(id: Long) = dao.deleteCategoryById(id)

    suspend fun addFurnitureItem(item: FurnitureItemEntity, extraImages: List<String>): Long {
        val finalCode = item.modelCode.ifBlank { Formatters.generateItemCode(item.name.take(3)) }
        return dao.addItemWithInitialStock(item.copy(modelCode = finalCode), extraImages)
    }

    suspend fun updateFurnitureItem(item: FurnitureItemEntity, allImages: List<String>?) {
        dao.updateItem(item.copy(updatedAt = System.currentTimeMillis()))
        if (allImages != null) {
            dao.deleteImagesForItem(item.id)
            allImages.distinct().filter { it.isNotBlank() }.forEachIndexed { idx, uri ->
                dao.insertItemImage(ItemImageEntity(itemId = item.id, imageUri = uri, sortOrder = idx))
            }
        }
    }

    suspend fun toggleItemFavorite(item: FurnitureItemEntity) {
        dao.updateItem(item.copy(isFavorite = !item.isFavorite))
    }

    suspend fun deleteItem(id: Long) = dao.deleteItemById(id)

    suspend fun adjustStock(itemId: Long, deltaQty: Int, reason: String) =
        dao.adjustStockAtomic(itemId, deltaQty, reason)

    suspend fun createBill(
        customerName: String,
        customerPhone: String,
        cartLines: List<CartLine>,
        discountAmount: Double,
        gstAmount: Double,
        paidAmount: Double,
        paymentMode: String
    ): Long {
        var seq = dao.getBillCount() + 1
        var billNo = Formatters.generateBillNumber(seq)
        while (dao.getBillByNumber(billNo) != null) {
            seq++
            billNo = Formatters.generateBillNumber(seq)
        }
        return dao.createBillAtomic(
            billNumber = billNo,
            customerName = customerName,
            customerPhone = customerPhone,
            cartLines = cartLines,
            discountAmount = discountAmount,
            gstAmount = gstAmount,
            paidAmount = paidAmount,
            paymentMode = paymentMode
        )
    }

    suspend fun cancelBill(billId: Long, reason: String) = dao.cancelBillAtomic(billId, reason)

    suspend fun collectPayment(billId: Long, amount: Double, mode: String, note: String = "") =
        dao.collectBillPaymentAtomic(billId, amount, mode, note)

    suspend fun getBillWithItems(billId: Long): Pair<BillEntity?, List<BillItemEntity>> =
        dao.getBillByIdOnce(billId) to dao.getBillItemsOnce(billId)

    suspend fun saveDesign(design: SavedDesignEntity): Long = dao.insertSavedDesign(design)
    suspend fun toggleDesignFavorite(design: SavedDesignEntity) =
        dao.updateSavedDesign(design.copy(isFavorite = !design.isFavorite))
    suspend fun deleteSavedDesign(id: Long) = dao.deleteSavedDesignById(id)

    /** Builds accurate sales & profit report using historical cost snapshots on BillItemEntity. */
    suspend fun computeReport(startMillis: Long, endMillis: Long): ReportSummary {
        val bills = dao.getBillsOnce().filter { !it.isCancelled && it.createdAt in startMillis..endMillis }
        val allBillItems = dao.getAllBillItemsOnce()
        val billIds = bills.map { it.id }.toSet()
        val soldItems = allBillItems.filter { it.billId in billIds }
        val inventory = dao.getAllItemsOnce()

        val totalSales = bills.sumOf { it.totalAmount }
        val totalDiscount = bills.sumOf { it.discountAmount }
        val totalPurchaseCost = soldItems.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) * it.unitPurchaseCost }
        val netLineSales = soldItems.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) * it.unitSellingPrice }
        val grossProfit = (netLineSales - totalDiscount - totalPurchaseCost)
        val totalPiecesSold = soldItems.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) }
        val outstandingBalance = dao.getBillsOnce().filter { !it.isCancelled }.sumOf { it.remainingBalance }

        val catBreakdown = soldItems.groupBy { it.categoryName.ifBlank { "Other" } }
            .map { (cat, rows) ->
                CategoryReportEntry(
                    categoryName = cat,
                    piecesSold = rows.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) },
                    salesAmount = rows.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) * it.unitSellingPrice }
                )
            }
            .sortedByDescending { it.piecesSold }

        val itemBreakdown = soldItems.groupBy { it.itemId to it.itemName }
            .map { (key, rows) ->
                val qty = rows.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) }
                val sales = rows.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) * it.unitSellingPrice }
                val cost = rows.sumOf { (it.quantity - it.returnedQty).coerceAtLeast(0) * it.unitPurchaseCost }
                ItemReportEntry(
                    itemId = key.first,
                    itemName = key.second,
                    categoryName = rows.firstOrNull()?.categoryName.orEmpty(),
                    quantitySold = qty,
                    salesAmount = sales,
                    profitAmount = sales - cost
                )
            }
            .sortedByDescending { it.quantitySold }

        val soldItemIds = itemBreakdown.map { it.itemId }.toSet()
        val slowMoving = inventory.filter { it.id !in soldItemIds && it.availableQty > 0 }.map { it.name }.take(6)

        return ReportSummary(
            totalBills = bills.size,
            totalPiecesSold = totalPiecesSold,
            totalSales = totalSales,
            totalDiscount = totalDiscount,
            totalPurchaseCost = totalPurchaseCost,
            grossProfit = grossProfit,
            outstandingBalance = outstandingBalance,
            bestCategory = catBreakdown.firstOrNull()?.categoryName ?: "-",
            bestItem = itemBreakdown.firstOrNull()?.itemName ?: "-",
            slowMovingItems = slowMoving,
            remainingStockPieces = inventory.sumOf { it.availableQty },
            categoryBreakdown = catBreakdown,
            itemBreakdown = itemBreakdown
        )
    }

    /** Exports the entire local shop database to a portable JSON backup file. */
    suspend fun exportBackupJson(context: Context): File {
        val root = JSONObject()
        val profile = dao.getShopProfileOnce()
        if (profile != null) {
            root.put("shopProfile", JSONObject().apply {
                put("shopName", profile.shopName)
                put("ownerName", profile.ownerName)
                put("phone", profile.phone)
                put("address", profile.address)
                put("city", profile.city)
                put("enableGst", profile.enableGst)
                put("gstNumber", profile.gstNumber)
                put("defaultGstPercent", profile.defaultGstPercent)
                put("languageCode", profile.languageCode)
            })
        }

        root.put("categories", JSONArray().apply {
            dao.getCategoriesOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("nameEn", c.nameEn)
                    put("nameHi", c.nameHi)
                    put("imageKey", c.imageKey)
                    put("sortOrder", c.sortOrder)
                    put("isCustom", c.isCustom)
                })
            }
        })

        root.put("items", JSONArray().apply {
            dao.getAllItemsOnce().forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id)
                    put("categoryId", i.categoryId)
                    put("name", i.name)
                    put("modelCode", i.modelCode)
                    put("qualityMaterial", i.qualityMaterial)
                    put("color", i.color)
                    put("dimensions", i.dimensions)
                    put("brand", i.brand)
                    put("supplier", i.supplier)
                    put("description", i.description)
                    put("availableQty", i.availableQty)
                    put("purchasePrice", i.purchasePrice)
                    put("sellingPrice", i.sellingPrice)
                    put("minSellingPrice", i.minSellingPrice)
                    put("minStockAlert", i.minStockAlert)
                    put("primaryImageUri", i.primaryImageUri)
                    put("isFavorite", i.isFavorite)
                    put("createdAt", i.createdAt)
                })
            }
        })

        root.put("customers", JSONArray().apply {
            dao.getCustomersOnce().forEach { cu ->
                put(JSONObject().apply {
                    put("id", cu.id)
                    put("name", cu.name)
                    put("phone", cu.phone)
                    put("totalPurchases", cu.totalPurchases)
                    put("totalSpent", cu.totalSpent)
                    put("outstandingBalance", cu.outstandingBalance)
                    put("lastPurchaseAt", cu.lastPurchaseAt)
                })
            }
        })

        root.put("bills", JSONArray().apply {
            dao.getBillsOnce().forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("billNumber", b.billNumber)
                    put("customerId", b.customerId ?: JSONObject.NULL)
                    put("customerName", b.customerName)
                    put("customerPhone", b.customerPhone)
                    put("subtotal", b.subtotal)
                    put("discountAmount", b.discountAmount)
                    put("gstAmount", b.gstAmount)
                    put("totalAmount", b.totalAmount)
                    put("paidAmount", b.paidAmount)
                    put("remainingBalance", b.remainingBalance)
                    put("paymentMode", b.paymentMode)
                    put("paymentStatus", b.paymentStatus)
                    put("isCancelled", b.isCancelled)
                    put("cancelReason", b.cancelReason)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("billItems", JSONArray().apply {
            dao.getAllBillItemsOnce().forEach { bi ->
                put(JSONObject().apply {
                    put("id", bi.id)
                    put("billId", bi.billId)
                    put("itemId", bi.itemId)
                    put("itemName", bi.itemName)
                    put("categoryName", bi.categoryName)
                    put("imageUri", bi.imageUri)
                    put("quantity", bi.quantity)
                    put("unitSellingPrice", bi.unitSellingPrice)
                    put("unitPurchaseCost", bi.unitPurchaseCost)
                    put("lineTotal", bi.lineTotal)
                    put("returnedQty", bi.returnedQty)
                })
            }
        })

        root.put("exportedAt", System.currentTimeMillis())

        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "KrishnaFurniture_Backup_${System.currentTimeMillis()}.json")
        file.writeText(root.toString(2))

        if (profile != null) {
            dao.upsertShopProfile(profile.copy(lastBackupAt = System.currentTimeMillis()))
        }
        return file
    }

    /** Restores backup JSON safely from a Storage Access Framework Uri. */
    suspend fun restoreBackupJson(context: Context, uri: Uri): Result<String> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Could not read backup file")
        val root = JSONObject(text)
        require(root.has("items") && root.has("categories")) { "Invalid Krishna Furniture backup format" }

        dao.clearBillItems()
        dao.clearBills()
        dao.clearPayments()
        dao.clearReturns()
        dao.clearStockMovements()
        dao.clearItemImages()
        dao.clearFurnitureItems()
        dao.clearCategories()
        dao.clearCustomers()

        root.optJSONObject("shopProfile")?.let { sp ->
            val current = dao.getShopProfileOnce() ?: ShopProfile()
            dao.upsertShopProfile(
                current.copy(
                    shopName = sp.optString("shopName", current.shopName),
                    ownerName = sp.optString("ownerName", current.ownerName),
                    phone = sp.optString("phone", current.phone),
                    address = sp.optString("address", current.address),
                    city = sp.optString("city", current.city),
                    enableGst = sp.optBoolean("enableGst", current.enableGst),
                    gstNumber = sp.optString("gstNumber", current.gstNumber),
                    defaultGstPercent = sp.optDouble("defaultGstPercent", current.defaultGstPercent),
                    languageCode = sp.optString("languageCode", current.languageCode),
                    isOnboardingDone = true
                )
            )
        }

        val cats = root.getJSONArray("categories")
        for (i in 0 until cats.length()) {
            val c = cats.getJSONObject(i)
            dao.insertCategory(
                CategoryEntity(
                    id = c.getLong("id"),
                    nameEn = c.getString("nameEn"),
                    nameHi = c.optString("nameHi", c.getString("nameEn")),
                    imageKey = c.optString("imageKey", "res:img_hero_showroom"),
                    sortOrder = c.optInt("sortOrder", i),
                    isCustom = c.optBoolean("isCustom", false)
                )
            )
        }

        val items = root.getJSONArray("items")
        for (i in 0 until items.length()) {
            val it = items.getJSONObject(i)
            dao.insertItem(
                FurnitureItemEntity(
                    id = it.getLong("id"),
                    categoryId = it.getLong("categoryId"),
                    name = it.getString("name"),
                    modelCode = it.getString("modelCode"),
                    qualityMaterial = it.optString("qualityMaterial"),
                    color = it.optString("color"),
                    dimensions = it.optString("dimensions"),
                    brand = it.optString("brand"),
                    supplier = it.optString("supplier"),
                    description = it.optString("description"),
                    availableQty = it.optInt("availableQty"),
                    purchasePrice = it.optDouble("purchasePrice"),
                    sellingPrice = it.optDouble("sellingPrice"),
                    minSellingPrice = it.optDouble("minSellingPrice"),
                    minStockAlert = it.optInt("minStockAlert", 2),
                    primaryImageUri = it.optString("primaryImageUri", "res:img_hero_showroom"),
                    isFavorite = it.optBoolean("isFavorite", false),
                    createdAt = it.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        root.optJSONArray("customers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val cu = arr.getJSONObject(i)
                dao.insertCustomer(
                    CustomerEntity(
                        id = cu.getLong("id"),
                        name = cu.getString("name"),
                        phone = cu.optString("phone"),
                        totalPurchases = cu.optInt("totalPurchases"),
                        totalSpent = cu.optDouble("totalSpent"),
                        outstandingBalance = cu.optDouble("outstandingBalance"),
                        lastPurchaseAt = cu.optLong("lastPurchaseAt", System.currentTimeMillis())
                    )
                )
            }
        }

        root.optJSONArray("bills")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.getJSONObject(i)
                dao.insertBill(
                    BillEntity(
                        id = b.getLong("id"),
                        billNumber = b.getString("billNumber"),
                        customerId = if (b.isNull("customerId")) null else b.optLong("customerId"),
                        customerName = b.optString("customerName"),
                        customerPhone = b.optString("customerPhone"),
                        subtotal = b.optDouble("subtotal"),
                        discountAmount = b.optDouble("discountAmount"),
                        gstAmount = b.optDouble("gstAmount"),
                        totalAmount = b.optDouble("totalAmount"),
                        paidAmount = b.optDouble("paidAmount"),
                        remainingBalance = b.optDouble("remainingBalance"),
                        paymentMode = b.optString("paymentMode", "Cash"),
                        paymentStatus = b.optString("paymentStatus", "Paid"),
                        isCancelled = b.optBoolean("isCancelled", false),
                        cancelReason = b.optString("cancelReason"),
                        createdAt = b.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        root.optJSONArray("billItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val bi = arr.getJSONObject(i)
                dao.insertBillItem(
                    BillItemEntity(
                        id = bi.getLong("id"),
                        billId = bi.getLong("billId"),
                        itemId = bi.getLong("itemId"),
                        itemName = bi.optString("itemName"),
                        categoryName = bi.optString("categoryName"),
                        imageUri = bi.optString("imageUri"),
                        quantity = bi.optInt("quantity"),
                        unitSellingPrice = bi.optDouble("unitSellingPrice"),
                        unitPurchaseCost = bi.optDouble("unitPurchaseCost"),
                        lineTotal = bi.optDouble("lineTotal"),
                        returnedQty = bi.optInt("returnedQty")
                    )
                )
            }
        }

        "Restored ${items.length()} items and ${root.optJSONArray("bills")?.length() ?: 0} bills"
    }
}
