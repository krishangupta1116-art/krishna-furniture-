package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

sealed interface CloudSyncState {
    data object Idle : CloudSyncState
    data object Syncing : CloudSyncState
    data class Success(val message: String, val syncedAtMillis: Long) : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

fun handleFirestoreError(
    exception: Exception,
    operationType: OperationType,
    path: String?
): String {
    val user = runCatching { Firebase.auth.currentUser }.getOrNull()
    val errInfo = JSONObject().apply {
        put("error", exception.message ?: exception.javaClass.simpleName)
        put("operationType", operationType.name.lowercase())
        put("path", path ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: "")
                put("email", user?.email ?: "")
                put("providerCount", user?.providerData?.size ?: 0)
            }
        )
    }
    Log.e("FirestoreError", errInfo.toString(), exception)
    return when {
        exception is FirebaseFirestoreException &&
            exception.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Cloud permission denied. Please sign in again."
        exception is FirebaseFirestoreException &&
            exception.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Offline — changes saved locally and will sync when online."
        else -> exception.localizedMessage ?: "Cloud sync failed."
    }
}

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val roomDao: FurnitureDao
) {
    constructor(context: Context, roomDao: FurnitureDao) : this(
        db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)),
        roomDao = roomDao
    )

    private fun requireUserId(): String =
        runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            ?: throw IllegalStateException("Please sign in with Google to sync cloud data.")

    private fun userDoc(uid: String): DocumentReference =
        db.collection("users").document(uid)

    private fun safeStr(raw: String, maxLen: Int): String =
        raw.trim().take(maxLen)

    private fun safeNonBlank(raw: String, fallback: String, maxLen: Int): String =
        raw.trim().ifBlank { fallback }.take(maxLen)

    private fun safeUri(raw: String): String {
        val clean = raw.trim()
        return if (clean.length <= 600) clean else "res:img_hero_showroom"
    }

    private fun safeDouble(value: Double): Double =
        if (value.isFinite() && value >= 0.0) value else 0.0

    private fun safeInt(value: Int): Int = value.coerceAtLeast(0)

    private fun safeLong(value: Long): Long = value.coerceAtLeast(0L)

    /**
     * Performs a safe create-or-partial-update so immutable fields (`createdAt`, `userId`,
     * `localId`, `billNumber`, `billId`, `itemId`) are never modified on updates.
     */
    private suspend fun upsertDoc(
        ref: DocumentReference,
        createImmutableFields: Map<String, Any>,
        mutableFields: Map<String, Any>
    ) {
        val snap = ref.get().await()
        if (snap.exists()) {
            val updateMap = mutableFields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updateMap).await()
        } else {
            val createMap = (createImmutableFields + mutableFields).toMutableMap().apply {
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(createMap).await()
        }
    }

    /** Checks whether the signed-in user already has a cloud shop profile. */
    suspend fun hasCloudProfile(): Result<Boolean> {
        val path = try {
            "users/${requireUserId()}"
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val snap = db.document(path).get().await()
            Result.success(snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /** Observes last cloud sync timestamp for the signed-in owner. */
    fun observeCloudLastUpdated(uid: String): Flow<Long?> =
        userDoc(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDate()
                    ?.time
            }
            .catch { error ->
                if (error is CancellationException) {
                    val fsError = generateSequence(error as Throwable) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError != null) {
                        handleFirestoreError(fsError, OperationType.GET, "users/$uid")
                        emit(null)
                    } else {
                        throw error
                    }
                } else {
                    if (error is Exception) {
                        handleFirestoreError(error, OperationType.GET, "users/$uid")
                    }
                    emit(null)
                }
            }

    /** Uploads shop profile only (used after onboarding or profile/language changes). */
    suspend fun syncShopProfile(profile: ShopProfile): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val lang = if (profile.languageCode.equals("en", ignoreCase = true)) "en" else "hi"
            val immutable = mapOf("userId" to uid)
            val mutable = mapOf<String, Any>(
                "shopName" to safeNonBlank(profile.shopName, "Krishna Furniture", 120),
                "ownerName" to safeStr(profile.ownerName, 120),
                "phone" to safeStr(profile.phone, 40),
                "address" to safeStr(profile.address, 300),
                "city" to safeStr(profile.city, 100),
                "enableGst" to profile.enableGst,
                "gstNumber" to safeStr(profile.gstNumber, 32),
                "defaultGstPercent" to safeDouble(profile.defaultGstPercent),
                "languageCode" to lang
            )
            upsertDoc(userDoc(uid), immutable, mutable)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, path), e))
        }
    }

    /** Deletes a mirrored cloud document safely (for item, category, or saved design removal). */
    suspend fun deleteCloudDocument(subcollection: String, docId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/$subcollection/$docId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /** Mirrors all local Room records to the signed-in owner's private Firestore space. */
    suspend fun backupAllToCloud(): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val rootPath = "users/$uid"
        return try {
            val profile = roomDao.getShopProfileOnce() ?: ShopProfile()
            syncShopProfile(profile).getOrThrow()

            val rootRef = userDoc(uid)
            val categories = roomDao.getCategoriesOnce()
            val items = roomDao.getAllItemsOnce()
            val customers = roomDao.getCustomersOnce()
            val bills = roomDao.getBillsOnce()
            val billItems = roomDao.getAllBillItemsOnce()
            val designs = roomDao.getAllSavedDesignsOnce()

            categories.forEach { c ->
                val nameEn = safeNonBlank(c.nameEn, "Category", 100)
                val nameHi = safeNonBlank(c.nameHi, nameEn, 100)
                upsertDoc(
                    rootRef.collection("categories").document("cat_${c.id}"),
                    createImmutableFields = mapOf("localId" to c.id),
                    mutableFields = mapOf(
                        "nameEn" to nameEn,
                        "nameHi" to nameHi,
                        "imageKey" to safeStr(c.imageKey, 500),
                        "sortOrder" to safeInt(c.sortOrder),
                        "customFlag" to c.isCustom
                    )
                )
            }

            items.forEach { item ->
                upsertDoc(
                    rootRef.collection("items").document("item_${item.id}"),
                    createImmutableFields = mapOf("localId" to item.id),
                    mutableFields = mapOf(
                        "categoryId" to safeLong(item.categoryId),
                        "name" to safeNonBlank(item.name, "Furniture Item", 160),
                        "modelCode" to safeStr(item.modelCode, 64),
                        "qualityMaterial" to safeStr(item.qualityMaterial, 300),
                        "color" to safeStr(item.color, 80),
                        "dimensions" to safeStr(item.dimensions, 100),
                        "brand" to safeStr(item.brand, 100),
                        "supplier" to safeStr(item.supplier, 120),
                        "description" to safeStr(item.description, 1000),
                        "availableQty" to safeInt(item.availableQty),
                        "purchasePrice" to safeDouble(item.purchasePrice),
                        "sellingPrice" to safeDouble(item.sellingPrice),
                        "minSellingPrice" to safeDouble(item.minSellingPrice),
                        "minStockAlert" to safeInt(item.minStockAlert),
                        "primaryImageUri" to safeUri(item.primaryImageUri),
                        "favoriteFlag" to item.isFavorite,
                        "createdAtMillis" to safeLong(item.createdAt)
                    )
                )
            }

            customers.forEach { cust ->
                upsertDoc(
                    rootRef.collection("customers").document("cust_${cust.id}"),
                    createImmutableFields = mapOf("localId" to cust.id),
                    mutableFields = mapOf(
                        "name" to safeNonBlank(cust.name, "Customer", 120),
                        "phone" to safeStr(cust.phone, 40),
                        "totalPurchases" to safeInt(cust.totalPurchases),
                        "totalSpent" to safeDouble(cust.totalSpent),
                        "outstandingBalance" to safeDouble(cust.outstandingBalance),
                        "lastPurchaseAt" to safeLong(cust.lastPurchaseAt)
                    )
                )
            }

            bills.forEach { bill ->
                upsertDoc(
                    rootRef.collection("bills").document("bill_${bill.id}"),
                    createImmutableFields = mapOf(
                        "localId" to bill.id,
                        "billNumber" to safeNonBlank(bill.billNumber, "KF-${bill.id}", 64)
                    ),
                    mutableFields = mapOf(
                        "customerName" to safeNonBlank(bill.customerName, "Walk-in Customer", 120),
                        "customerPhone" to safeStr(bill.customerPhone, 40),
                        "subtotal" to safeDouble(bill.subtotal),
                        "discountAmount" to safeDouble(bill.discountAmount),
                        "gstAmount" to safeDouble(bill.gstAmount),
                        "totalAmount" to safeDouble(bill.totalAmount),
                        "paidAmount" to safeDouble(bill.paidAmount),
                        "remainingBalance" to safeDouble(bill.remainingBalance),
                        "paymentMode" to safeNonBlank(bill.paymentMode, "Cash", 32),
                        "paymentStatus" to safeNonBlank(bill.paymentStatus, "Paid", 32),
                        "cancelledFlag" to bill.isCancelled,
                        "cancelReason" to safeStr(bill.cancelReason, 300),
                        "createdAtMillis" to safeLong(bill.createdAt)
                    )
                )
            }

            billItems.forEach { bi ->
                upsertDoc(
                    rootRef.collection("bill_items").document("bi_${bi.id}"),
                    createImmutableFields = mapOf(
                        "localId" to bi.id,
                        "billId" to safeLong(bi.billId),
                        "itemId" to safeLong(bi.itemId)
                    ),
                    mutableFields = mapOf(
                        "itemName" to safeNonBlank(bi.itemName, "Furniture Item", 160),
                        "categoryName" to safeStr(bi.categoryName, 100),
                        "imageUri" to safeUri(bi.imageUri),
                        "quantity" to safeInt(bi.quantity),
                        "unitSellingPrice" to safeDouble(bi.unitSellingPrice),
                        "unitPurchaseCost" to safeDouble(bi.unitPurchaseCost),
                        "lineTotal" to safeDouble(bi.lineTotal),
                        "returnedQty" to safeInt(bi.returnedQty)
                    )
                )
            }

            designs.forEach { design ->
                upsertDoc(
                    rootRef.collection("saved_designs").document("des_${design.id}"),
                    createImmutableFields = mapOf("localId" to design.id),
                    mutableFields = mapOf(
                        "title" to safeNonBlank(design.title, "Furniture Design", 200),
                        "categoryTag" to safeNonBlank(design.categoryTag, "Furniture", 100),
                        "style" to safeStr(design.style, 100),
                        "materialNote" to safeStr(design.materialNote, 500),
                        "imageUri" to safeUri(design.imageUri),
                        "sourceLabel" to safeStr(design.sourceLabel, 160),
                        "favoriteFlag" to design.isFavorite,
                        "aiGeneratedFlag" to design.isAiGenerated,
                        "aspectHeightRatio" to safeDouble(design.aspectHeightRatio.toDouble())
                    )
                )
            }

            val now = System.currentTimeMillis()
            roomDao.upsertShopProfile(profile.copy(lastBackupAt = now))
            Result.success("Cloud backup done (${items.size} items, ${bills.size} bills)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.WRITE, rootPath), e))
        }
    }

    /** Downloads all cloud records for the signed-in owner and restores them into Room. */
    suspend fun restoreAllFromCloud(): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val rootPath = "users/$uid"
        return try {
            val rootRef = userDoc(uid)
            val profileSnap = rootRef.get().await()
            val catSnap = rootRef.collection("categories").get().await()
            val itemSnap = rootRef.collection("items").get().await()
            val custSnap = rootRef.collection("customers").get().await()
            val billSnap = rootRef.collection("bills").get().await()
            val billItemSnap = rootRef.collection("bill_items").get().await()
            val designSnap = rootRef.collection("saved_designs").get().await()

            if (!profileSnap.exists() && itemSnap.isEmpty && catSnap.isEmpty && billSnap.isEmpty) {
                return Result.success("No cloud backup found yet for this Google account.")
            }

            val localProfile = roomDao.getShopProfileOnce() ?: ShopProfile()
            val now = System.currentTimeMillis()

            // Read & map cloud snapshots safely before modifying local Room tables
            val restoredProfile = if (profileSnap.exists()) {
                val data = profileSnap.data.orEmpty()
                localProfile.copy(
                    id = 1,
                    shopName = (data["shopName"] as? String).orEmpty().ifBlank { localProfile.shopName },
                    ownerName = (data["ownerName"] as? String).orEmpty().ifBlank { localProfile.ownerName },
                    phone = (data["phone"] as? String).orEmpty().ifBlank { localProfile.phone },
                    address = (data["address"] as? String).orEmpty().ifBlank { localProfile.address },
                    city = (data["city"] as? String).orEmpty().ifBlank { localProfile.city },
                    enableGst = data["enableGst"] as? Boolean ?: localProfile.enableGst,
                    gstNumber = (data["gstNumber"] as? String).orEmpty(),
                    defaultGstPercent = (data["defaultGstPercent"] as? Number)?.toDouble() ?: localProfile.defaultGstPercent,
                    languageCode = (data["languageCode"] as? String).orEmpty().ifBlank { localProfile.languageCode },
                    isOnboardingDone = true,
                    lastBackupAt = now
                )
            } else {
                localProfile.copy(lastBackupAt = now)
            }

            val restoredCategories = catSnap.documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val id = (d["localId"] as? Number)?.toLong() ?: return@mapNotNull null
                val nameEn = (d["nameEn"] as? String).orEmpty()
                if (nameEn.isBlank()) return@mapNotNull null
                CategoryEntity(
                    id = id,
                    nameEn = nameEn,
                    nameHi = (d["nameHi"] as? String).orEmpty().ifBlank { nameEn },
                    imageKey = (d["imageKey"] as? String).orEmpty().ifBlank { "res:img_hero_showroom" },
                    sortOrder = (d["sortOrder"] as? Number)?.toInt() ?: 0,
                    isCustom = d["customFlag"] as? Boolean ?: false
                )
            }

            val restoredItems = itemSnap.documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val id = (d["localId"] as? Number)?.toLong() ?: return@mapNotNull null
                val name = (d["name"] as? String).orEmpty()
                if (name.isBlank()) return@mapNotNull null
                FurnitureItemEntity(
                    id = id,
                    categoryId = (d["categoryId"] as? Number)?.toLong() ?: 1L,
                    name = name,
                    modelCode = (d["modelCode"] as? String).orEmpty(),
                    qualityMaterial = (d["qualityMaterial"] as? String).orEmpty(),
                    color = (d["color"] as? String).orEmpty(),
                    dimensions = (d["dimensions"] as? String).orEmpty(),
                    brand = (d["brand"] as? String).orEmpty(),
                    supplier = (d["supplier"] as? String).orEmpty(),
                    description = (d["description"] as? String).orEmpty(),
                    availableQty = (d["availableQty"] as? Number)?.toInt() ?: 0,
                    purchasePrice = (d["purchasePrice"] as? Number)?.toDouble() ?: 0.0,
                    sellingPrice = (d["sellingPrice"] as? Number)?.toDouble() ?: 0.0,
                    minSellingPrice = (d["minSellingPrice"] as? Number)?.toDouble() ?: 0.0,
                    minStockAlert = (d["minStockAlert"] as? Number)?.toInt() ?: 2,
                    primaryImageUri = (d["primaryImageUri"] as? String).orEmpty().ifBlank { "res:img_hero_showroom" },
                    isFavorite = d["favoriteFlag"] as? Boolean ?: false,
                    createdAt = (d["createdAtMillis"] as? Number)?.toLong() ?: now,
                    updatedAt = now
                )
            }

            val restoredCustomers = custSnap.documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val id = (d["localId"] as? Number)?.toLong() ?: return@mapNotNull null
                val name = (d["name"] as? String).orEmpty()
                if (name.isBlank()) return@mapNotNull null
                CustomerEntity(
                    id = id,
                    name = name,
                    phone = (d["phone"] as? String).orEmpty(),
                    totalPurchases = (d["totalPurchases"] as? Number)?.toInt() ?: 0,
                    totalSpent = (d["totalSpent"] as? Number)?.toDouble() ?: 0.0,
                    outstandingBalance = (d["outstandingBalance"] as? Number)?.toDouble() ?: 0.0,
                    lastPurchaseAt = (d["lastPurchaseAt"] as? Number)?.toLong() ?: now
                )
            }

            val restoredBills = billSnap.documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val id = (d["localId"] as? Number)?.toLong() ?: return@mapNotNull null
                val billNo = (d["billNumber"] as? String).orEmpty()
                if (billNo.isBlank()) return@mapNotNull null
                BillEntity(
                    id = id,
                    billNumber = billNo,
                    customerId = null,
                    customerName = (d["customerName"] as? String).orEmpty().ifBlank { "Walk-in Customer" },
                    customerPhone = (d["customerPhone"] as? String).orEmpty(),
                    subtotal = (d["subtotal"] as? Number)?.toDouble() ?: 0.0,
                    discountAmount = (d["discountAmount"] as? Number)?.toDouble() ?: 0.0,
                    gstAmount = (d["gstAmount"] as? Number)?.toDouble() ?: 0.0,
                    totalAmount = (d["totalAmount"] as? Number)?.toDouble() ?: 0.0,
                    paidAmount = (d["paidAmount"] as? Number)?.toDouble() ?: 0.0,
                    remainingBalance = (d["remainingBalance"] as? Number)?.toDouble() ?: 0.0,
                    paymentMode = (d["paymentMode"] as? String).orEmpty().ifBlank { "Cash" },
                    paymentStatus = (d["paymentStatus"] as? String).orEmpty().ifBlank { "Paid" },
                    isCancelled = d["cancelledFlag"] as? Boolean ?: false,
                    cancelReason = (d["cancelReason"] as? String).orEmpty(),
                    createdAt = (d["createdAtMillis"] as? Number)?.toLong() ?: now
                )
            }.distinctBy { it.billNumber }

            val validBillIds = restoredBills.map { it.id }.toSet()
            val restoredBillItems = billItemSnap.documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val id = (d["localId"] as? Number)?.toLong() ?: return@mapNotNull null
                val billId = (d["billId"] as? Number)?.toLong() ?: return@mapNotNull null
                if (billId !in validBillIds) return@mapNotNull null
                BillItemEntity(
                    id = id,
                    billId = billId,
                    itemId = (d["itemId"] as? Number)?.toLong() ?: 0L,
                    itemName = (d["itemName"] as? String).orEmpty().ifBlank { "Furniture Item" },
                    categoryName = (d["categoryName"] as? String).orEmpty(),
                    imageUri = (d["imageUri"] as? String).orEmpty().ifBlank { "res:img_hero_showroom" },
                    quantity = (d["quantity"] as? Number)?.toInt() ?: 0,
                    unitSellingPrice = (d["unitSellingPrice"] as? Number)?.toDouble() ?: 0.0,
                    unitPurchaseCost = (d["unitPurchaseCost"] as? Number)?.toDouble() ?: 0.0,
                    lineTotal = (d["lineTotal"] as? Number)?.toDouble() ?: 0.0,
                    returnedQty = (d["returnedQty"] as? Number)?.toInt() ?: 0
                )
            }

            val restoredDesigns = designSnap.documents.mapNotNull { doc ->
                val d = doc.data ?: return@mapNotNull null
                val id = (d["localId"] as? Number)?.toLong() ?: return@mapNotNull null
                val title = (d["title"] as? String).orEmpty()
                if (title.isBlank()) return@mapNotNull null
                SavedDesignEntity(
                    id = id,
                    title = title,
                    categoryTag = (d["categoryTag"] as? String).orEmpty().ifBlank { "Furniture" },
                    style = (d["style"] as? String).orEmpty(),
                    materialNote = (d["materialNote"] as? String).orEmpty(),
                    imageUri = (d["imageUri"] as? String).orEmpty().ifBlank { "res:img_hero_showroom" },
                    sourceLabel = (d["sourceLabel"] as? String).orEmpty(),
                    isFavorite = d["favoriteFlag"] as? Boolean ?: false,
                    isAiGenerated = d["aiGeneratedFlag"] as? Boolean ?: false,
                    aspectHeightRatio = (d["aspectHeightRatio"] as? Number)?.toFloat() ?: 1.2f,
                    createdAt = now
                )
            }

            // Apply restored snapshot cleanly (child tables cleared before parents)
            roomDao.clearBillItems()
            roomDao.clearBills()
            roomDao.clearPayments()
            roomDao.clearReturns()
            roomDao.clearStockMovements()
            roomDao.clearItemImages()
            roomDao.clearFurnitureItems()
            roomDao.clearCategories()
            roomDao.clearCustomers()
            roomDao.clearSavedDesigns()

            roomDao.upsertShopProfile(restoredProfile)
            restoredCategories.forEach { roomDao.insertCategory(it) }
            restoredItems.forEach { roomDao.insertItem(it) }
            restoredCustomers.forEach { roomDao.insertCustomer(it) }
            restoredBills.forEach { roomDao.insertBill(it) }
            restoredBillItems.forEach { roomDao.insertBillItem(it) }
            restoredDesigns.forEach { roomDao.insertSavedDesign(it) }

            Result.success(
                "Restored ${restoredItems.size} items, ${restoredBills.size} bills from cloud"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(handleFirestoreError(e, OperationType.GET, rootPath), e))
        }
    }
}
