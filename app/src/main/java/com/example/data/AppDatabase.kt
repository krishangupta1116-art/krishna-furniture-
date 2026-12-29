package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        ShopProfile::class,
        CategoryEntity::class,
        FurnitureItemEntity::class,
        ItemImageEntity::class,
        StockMovementEntity::class,
        CustomerEntity::class,
        BillEntity::class,
        BillItemEntity::class,
        PaymentEntity::class,
        ReturnEntity::class,
        SavedDesignEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun furnitureDao(): FurnitureDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "krishna_furniture.db"
                )
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object SeedData {
    private val seedMutex = Mutex()

    suspend fun seed(dao: FurnitureDao) = seedMutex.withLock {
        if (dao.getShopProfileOnce() != null || dao.getCategoriesOnce().isNotEmpty()) return@withLock

        dao.upsertShopProfile(
            ShopProfile(
                id = 1,
                shopName = "Krishna Furniture",
                ownerName = "Rajesh Sharma",
                phone = "98290 45678",
                address = "Patwar Ghar Ke Pass",
                city = "Bidasar",
                languageCode = "hi",
                isOnboardingDone = false
            )
        )

        val defaultCategories = listOf(
            CategoryEntity(nameEn = "Almirah", nameHi = "अलमारी", imageKey = "res:img_cat_almirah", sortOrder = 1),
            CategoryEntity(nameEn = "Sofa", nameHi = "सोफा", imageKey = "res:img_cat_sofa", sortOrder = 2),
            CategoryEntity(nameEn = "Bed", nameHi = "बेड", imageKey = "res:img_cat_bed", sortOrder = 3),
            CategoryEntity(nameEn = "L Shape Sofa", nameHi = "एल शेप सोफा", imageKey = "res:img_cat_sofa", sortOrder = 4),
            CategoryEntity(nameEn = "Dining Table", nameHi = "डाइनिंग टेबल", imageKey = "res:img_hero_showroom", sortOrder = 5),
            CategoryEntity(nameEn = "Dressing Table", nameHi = "ड्रेसिंग टेबल", imageKey = "res:img_cat_bed", sortOrder = 6),
            CategoryEntity(nameEn = "Centre Table", nameHi = "सेंटर टेबल", imageKey = "res:img_hero_showroom", sortOrder = 7),
            CategoryEntity(nameEn = "Chair", nameHi = "कुर्सी", imageKey = "res:img_hero_showroom", sortOrder = 8),
            CategoryEntity(nameEn = "Office Chair", nameHi = "ऑफिस चेयर", imageKey = "res:img_hero_showroom", sortOrder = 9),
            CategoryEntity(nameEn = "Study Table", nameHi = "स्टडी टेबल", imageKey = "res:img_cat_almirah", sortOrder = 10),
            CategoryEntity(nameEn = "Wardrobe", nameHi = "वॉर्डरोब", imageKey = "res:img_cat_almirah", sortOrder = 11),
            CategoryEntity(nameEn = "Furniture Box / Baksha", nameHi = "बक्सा", imageKey = "res:img_cat_almirah", sortOrder = 12),
            CategoryEntity(nameEn = "Mattress", nameHi = "गद्दा", imageKey = "res:img_cat_bed", sortOrder = 13),
            CategoryEntity(nameEn = "TV Unit", nameHi = "टीवी यूनिट", imageKey = "res:img_cat_sofa", sortOrder = 14),
            CategoryEntity(nameEn = "Computer Table", nameHi = "कंप्यूटर टेबल", imageKey = "res:img_cat_almirah", sortOrder = 15),
            CategoryEntity(nameEn = "Other Furniture", nameHi = "अन्य फर्नीचर", imageKey = "res:img_hero_showroom", sortOrder = 16)
        )

        val catIds = defaultCategories.associate { it.nameEn to dao.insertCategory(it) }
        val now = System.currentTimeMillis()
        val day = 86_400_000L

        val almirahId = dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Almirah"]!!,
                name = "Steel Almirah 3 Door",
                modelCode = "ALM-301",
                qualityMaterial = "Heavy gauge steel, walnut finish",
                color = "Walnut Brown",
                dimensions = "78 x 48 x 20 in",
                brand = "Krishna Craft",
                supplier = "Jaipur Steel Works",
                description = "3-door heavy gauge powder-coated steel almirah with internal locker and fluted glass center door.",
                availableQty = 5,
                purchasePrice = 8000.0,
                sellingPrice = 11500.0,
                minSellingPrice = 10800.0,
                minStockAlert = 2,
                primaryImageUri = "res:img_cat_almirah",
                isFavorite = true,
                createdAt = now - 5 * day
            ), emptyList()
        )
        val steel2DoorId = dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Almirah"]!!,
                name = "Royal 2 Door Mirror Almirah",
                modelCode = "ALM-205",
                qualityMaterial = "18-gauge CRCA steel, brass handles",
                color = "Forest Olive",
                dimensions = "72 x 36 x 19 in",
                brand = "Godrej-grade Finish",
                supplier = "Bikaner Metal Traders",
                description = "Compact bedroom almirah with full dressing mirror and anti-rust coating.",
                availableQty = 2,
                purchasePrice = 6200.0,
                sellingPrice = 8900.0,
                minSellingPrice = 8200.0,
                minStockAlert = 3,
                primaryImageUri = "res:img_cat_almirah",
                createdAt = now - 14 * day
            ), emptyList()
        )
        val sofaId = dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["L Shape Sofa"]!!,
                name = "Oatmeal Bouclé L-Shape Sofa",
                modelCode = "SOF-L08",
                qualityMaterial = "Solid Sheesham base, high-density foam",
                color = "Cream & Forest Green",
                dimensions = "108 x 68 x 32 in",
                brand = "Krishna Signature",
                supplier = "Jodhpur Timber House",
                description = "6-seater modern L-shape sofa with washable oatmeal fabric and velvet cushions.",
                availableQty = 3,
                purchasePrice = 24000.0,
                sellingPrice = 34500.0,
                minSellingPrice = 31500.0,
                minStockAlert = 2,
                primaryImageUri = "res:img_cat_sofa",
                isFavorite = true,
                createdAt = now - 3 * day
            ), emptyList()
        )
        val teakSofaId = dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Sofa"]!!,
                name = "Teakwood 3-Seater Classic Sofa",
                modelCode = "SOF-T30",
                qualityMaterial = "Seasoned Sagwan teakwood, linen",
                color = "Honey Teak",
                dimensions = "76 x 31 x 33 in",
                brand = "Krishna Heritage",
                supplier = "Jodhpur Timber House",
                description = "Hand-polished classic wooden sofa frame with extra-thick removable cushions.",
                availableQty = 4,
                purchasePrice = 13500.0,
                sellingPrice = 19500.0,
                minSellingPrice = 18000.0,
                minStockAlert = 2,
                primaryImageUri = "res:img_hero_showroom",
                createdAt = now - 8 * day
            ), emptyList()
        )
        val bedId = dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Bed"]!!,
                name = "Cane Headboard King Double Bed",
                modelCode = "BED-K12",
                qualityMaterial = "Solid teakwood, box storage",
                color = "Natural Teak",
                dimensions = "78 x 72 in",
                brand = "Krishna Heritage",
                supplier = "Shekhawati Woodcraft",
                description = "Handcrafted king-size double bed with breathable cane weave headboard and hydraulic box storage.",
                availableQty = 6,
                purchasePrice = 18000.0,
                sellingPrice = 26500.0,
                minSellingPrice = 24500.0,
                minStockAlert = 2,
                primaryImageUri = "res:img_cat_bed",
                isFavorite = true,
                createdAt = now - 2 * day
            ), emptyList()
        )
        val diningId = dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Dining Table"]!!,
                name = "6-Seater Sheesham Dining Set",
                modelCode = "DIN-601",
                qualityMaterial = "Solid Sheesham wood, matte lacquer",
                color = "Warm Walnut",
                dimensions = "60 x 36 x 30 in",
                brand = "Krishna Craft",
                supplier = "Churu Furniture Hub",
                description = "Elegant 6-chair dining set crafted from termite-resistant seasoned Sheesham.",
                availableQty = 1, // Low stock!
                purchasePrice = 19000.0,
                sellingPrice = 27800.0,
                minSellingPrice = 25500.0,
                minStockAlert = 2,
                primaryImageUri = "res:img_hero_showroom",
                createdAt = now - 20 * day
            ), emptyList()
        )
        dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Centre Table"]!!,
                name = "Round Solid Wood Centre Table",
                modelCode = "CTB-104",
                qualityMaterial = "Acacia solid wood, bevel edge",
                color = "Rich Walnut",
                dimensions = "36 in Dia x 16 in H",
                brand = "Krishna Signature",
                description = "Sculptural round coffee table ideal for modern living rooms.",
                availableQty = 7,
                purchasePrice = 4200.0,
                sellingPrice = 6500.0,
                minSellingPrice = 5800.0,
                minStockAlert = 3,
                primaryImageUri = "res:img_cat_sofa",
                createdAt = now - 10 * day
            ), emptyList()
        )
        dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Dressing Table"]!!,
                name = "Arched Brass Mirror Dressing",
                modelCode = "DRS-202",
                qualityMaterial = "Teakwood & 5mm Saint-Gobain mirror",
                color = "Natural Teak",
                dimensions = "70 x 28 x 16 in",
                brand = "Krishna Heritage",
                description = "Traditional arched mirror vanity with hidden jewellery drawers and cushioned stool.",
                availableQty = 0, // Out of stock demo!
                purchasePrice = 5800.0,
                sellingPrice = 8500.0,
                minSellingPrice = 7900.0,
                minStockAlert = 2,
                primaryImageUri = "res:img_cat_bed",
                createdAt = now - 30 * day
            ), emptyList()
        )
        val chairId = dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Chair"]!!,
                name = "Premium Wooden Arm Chair",
                modelCode = "CHR-44",
                qualityMaterial = "Solid teakwood, cotton cushion",
                color = "Teak & Cream",
                dimensions = "24 x 22 x 34 in",
                brand = "Krishna Craft",
                description = "Comfortable lounge accent chair with curved wooden armrests.",
                availableQty = 10,
                purchasePrice = 2600.0,
                sellingPrice = 3900.0,
                minSellingPrice = 3500.0,
                minStockAlert = 4,
                primaryImageUri = "res:img_hero_showroom",
                createdAt = now - 6 * day
            ), emptyList()
        )
        dao.addItemWithInitialStock(
            FurnitureItemEntity(
                categoryId = catIds["Mattress"]!!,
                name = "Orthopedic King Mattress (6 in)",
                modelCode = "MAT-K06",
                qualityMaterial = "High-density rebonded + memory foam",
                color = "Ivory Quilted",
                dimensions = "78 x 72 x 6 in",
                brand = "SleepComfort India",
                description = "Breathable orthopedic back-support mattress with 7-year warranty.",
                availableQty = 5,
                purchasePrice = 7200.0,
                sellingPrice = 10500.0,
                minSellingPrice = 9600.0,
                minStockAlert = 2,
                primaryImageUri = "res:img_cat_bed",
                createdAt = now - 11 * day
            ), emptyList()
        )

        // Seed 4 realistic historical bills across last 3 months (for Reports & History!)
        val c1Lines = listOf(
            CartLine(dao.getItemByIdOnce(bedId)!!, "Bed", 1, 26500.0),
            CartLine(dao.getItemByIdOnce(almirahId)!!, "Almirah", 1, 11500.0)
        )
        dao.createBillAtomic(
            billNumber = "KF-261201-001",
            customerName = "Suresh Agrawal",
            customerPhone = "9414011223",
            cartLines = c1Lines,
            discountAmount = 1500.0,
            gstAmount = 0.0,
            paidAmount = 36500.0,
            paymentMode = "UPI",
            now = now - 4 * day
        )

        val c2Lines = listOf(
            CartLine(dao.getItemByIdOnce(sofaId)!!, "L Shape Sofa", 1, 34500.0)
        )
        dao.createBillAtomic(
            billNumber = "KF-261118-002",
            customerName = "Rameshwar Dudi",
            customerPhone = "9828155442",
            cartLines = c2Lines,
            discountAmount = 1000.0,
            gstAmount = 0.0,
            paidAmount = 20000.0, // Partially paid -> Udhar ₹13,500
            paymentMode = "Cash",
            now = now - 18 * day
        )

        val c3Lines = listOf(
            CartLine(dao.getItemByIdOnce(diningId)!!, "Dining Table", 1, 27800.0),
            CartLine(dao.getItemByIdOnce(chairId)!!, "Chair", 2, 3900.0)
        )
        dao.createBillAtomic(
            billNumber = "KF-261025-003",
            customerName = "Meena Choudhary",
            customerPhone = "9784599001",
            cartLines = c3Lines,
            discountAmount = 600.0,
            gstAmount = 0.0,
            paidAmount = 35000.0,
            paymentMode = "Card",
            now = now - 42 * day
        )

        val c4Lines = listOf(
            CartLine(dao.getItemByIdOnce(teakSofaId)!!, "Sofa", 1, 19500.0),
            CartLine(dao.getItemByIdOnce(steel2DoorId)!!, "Almirah", 1, 8900.0)
        )
        dao.createBillAtomic(
            billNumber = "KF-261005-004",
            customerName = "Mahesh Swami",
            customerPhone = "9602334455",
            cartLines = c4Lines,
            discountAmount = 900.0,
            gstAmount = 0.0,
            paidAmount = 20000.0,
            paymentMode = "Credit",
            now = now - 68 * day
        )

        // Seed initial curated inspiration designs (separate from inventory!)
        val starterDesigns = listOf(
            SavedDesignEntity(
                title = "Fluted Glass & Walnut Steel Almirah",
                categoryTag = "Latest Almirah Designs",
                style = "Modern Indian Minimal",
                materialNote = "Heavy-gauge matte steel with walnut laminate panels & brass pulls",
                imageUri = "res:img_cat_almirah",
                sourceLabel = "Krishna Curated Lookbook",
                aspectHeightRatio = 1.25f,
                isFavorite = true
            ),
            SavedDesignEntity(
                title = "Oatmeal Bouclé Plinth L-Shape Sofa",
                categoryTag = "L Shape Sofas",
                style = "Warm Contemporary",
                materialNote = "Textured bouclé upholstery on solid sheesham plinth base",
                imageUri = "res:img_cat_sofa",
                sourceLabel = "Krishna Curated Lookbook",
                aspectHeightRatio = 0.95f
            ),
            SavedDesignEntity(
                title = "Artisanal Cane & Teak King Bed",
                categoryTag = "Luxury Beds",
                style = "Boutique Heritage",
                materialNote = "Handwoven rattan cane headboard framed in seasoned teakwood",
                imageUri = "res:img_cat_bed",
                sourceLabel = "Krishna Curated Lookbook",
                aspectHeightRatio = 1.15f,
                isFavorite = true
            ),
            SavedDesignEntity(
                title = "Sunlit Teak Lounge & Arched Niche",
                categoryTag = "Trending Indian Furniture",
                style = "Rajasthani Modern",
                materialNote = "Hand-rubbed Sagwan teakwood frame with earthy linen cushions",
                imageUri = "res:img_hero_showroom",
                sourceLabel = "Krishna Curated Lookbook",
                aspectHeightRatio = 0.85f
            )
        )
        starterDesigns.forEach { dao.insertSavedDesign(it) }
    }
}
