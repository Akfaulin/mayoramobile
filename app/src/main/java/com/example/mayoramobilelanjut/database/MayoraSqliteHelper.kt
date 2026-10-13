package com.example.mayoramobilelanjut.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.mayoramobilelanjut.model.CartItem
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.Product

class MayoraSqliteHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "mayora_mobile.db"
        private const val DATABASE_VERSION = 4

        // Table Products
        const val TABLE_PRODUCTS = "products"
        const val COL_PROD_ID = "id"
        const val COL_PROD_NAME = "name"
        const val COL_PROD_SKU = "sku"
        const val COL_PROD_CATEGORY = "category"
        const val COL_PROD_PRICE = "price"
        const val COL_PROD_STOCK = "stock"
        const val COL_PROD_WEIGHT = "weight"

        // Table Cart
        const val TABLE_CART = "cart_items"
        const val COL_CART_PROD_ID = "product_id"
        const val COL_CART_QTY = "quantity"

        // Table Orders
        const val TABLE_ORDERS = "orders"
        const val COL_ORDER_ID = "id"
        const val COL_ORDER_CODE = "calculation_code"
        const val COL_ORDER_STORE = "store_name"
        const val COL_ORDER_RECIPIENT = "recipient_name"
        const val COL_ORDER_PHONE = "recipient_phone"
        const val COL_ORDER_ADDRESS = "shipping_address"
        const val COL_ORDER_STATUS = "status"
        const val COL_ORDER_PAYMENT_STATUS = "payment_status"
        const val COL_ORDER_TRACKING = "tracking_number"
        const val COL_ORDER_TOTAL = "total"
        const val COL_ORDER_QTY = "total_qty"
        const val COL_ORDER_PROOF = "payment_proof_url"
        const val COL_ORDER_CREATED_AT = "created_at"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createProducts = """
            CREATE TABLE $TABLE_PRODUCTS (
                $COL_PROD_ID INTEGER PRIMARY KEY,
                $COL_PROD_NAME TEXT NOT NULL,
                $COL_PROD_SKU TEXT,
                $COL_PROD_CATEGORY TEXT,
                $COL_PROD_PRICE REAL,
                $COL_PROD_STOCK INTEGER,
                $COL_PROD_WEIGHT REAL
            )
        """.trimIndent()

        val createCart = """
            CREATE TABLE $TABLE_CART (
                $COL_CART_PROD_ID INTEGER PRIMARY KEY,
                $COL_CART_QTY INTEGER NOT NULL
            )
        """.trimIndent()

        val createOrders = """
            CREATE TABLE $TABLE_ORDERS (
                $COL_ORDER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ORDER_CODE TEXT,
                $COL_ORDER_STORE TEXT,
                $COL_ORDER_RECIPIENT TEXT,
                $COL_ORDER_PHONE TEXT,
                $COL_ORDER_ADDRESS TEXT,
                $COL_ORDER_STATUS TEXT,
                $COL_ORDER_PAYMENT_STATUS TEXT,
                $COL_ORDER_TRACKING TEXT,
                $COL_ORDER_TOTAL REAL,
        const val COL_ORDER_QTY = "total_qty"
        const val COL_ORDER_PROOF = "payment_proof_url"
                $COL_ORDER_CREATED_AT TEXT
            )
        """.trimIndent()

        db.execSQL(createProducts)
        db.execSQL(createCart)
        db.execSQL(createOrders)

        // Seed initial Mayora products
        insertDefaultProducts(db)
        insertDefaultOrders(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        try {
            db.execSQL("ALTER TABLE $TABLE_ORDERS ADD COLUMN $COL_ORDER_PROOF TEXT")
        } catch (_: Exception) {}
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CART")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_ORDERS")
        onCreate(db)
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CART")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_ORDERS")
        onCreate(db)
    }

    private fun insertDefaultProducts(db: SQLiteDatabase) {
        val initialProducts = listOf(
            Product(1, "Kopiko Coffee Candy Can 150g", "KPK-150", "Permen", 14500.0, 0.15, 250),
            Product(2, "Beng-Beng Cokelat Box (17 x 25g)", "BNG-BX", "Wafer & Cokelat", 38000.0, 0.45, 180),
            Product(3, "Roma Kelapa Biskuit 300g (Karton 24)", "RM-KLP-24", "Biskuit", 215000.0, 7.2, 50),
            Product(4, "Torabika Duo Kopi Gula (Karton 120s)", "TRB-DUO-120", "Kopi & Minuman", 168000.0, 3.0, 95),
            Product(5, "Danisa Butter Cookies Tin 454g", "DNS-454", "Biskuit Premium", 68500.0, 0.55, 120),
            Product(6, "Energen Sereal Cokelat Renceng 10s", "ERG-CKL-10", "Minuman Nutrisi", 22500.0, 0.32, 200),
            Product(7, "Choki-Choki Chocas Box 20s", "CHK-BX-20", "Pasta Cokelat", 28000.0, 0.25, 300),
            Product(8, "Roma Malkist Crackers Abon 135g", "RM-MLK-ABN", "Biskuit", 9500.0, 0.14, 150)
        )

        for (p in initialProducts) {
            val cv = ContentValues().apply {
                put(COL_PROD_ID, p.id)
                put(COL_PROD_NAME, p.name)
                put(COL_PROD_SKU, p.sku)
                put(COL_PROD_CATEGORY, p.category)
                put(COL_PROD_PRICE, p.price)
                put(COL_PROD_STOCK, p.stock)
                put(COL_PROD_WEIGHT, p.weight_per_unit)
            }
            db.insert(TABLE_PRODUCTS, null, cv)
        }
    }

    private fun insertDefaultOrders(db: SQLiteDatabase) {
        val initialOrders = listOf(
            Order(
                id = 1,
                calculation_code = "MYR-202610-001",
                store_name = "Toko Berkah Mayora Kediri",
                recipient_name = "Pak Slamet (Grosir)",
                recipient_phone = "081234567891",
                shipping_address = "Jl. Mayor Bismo No. 45, Kota Kediri",
                status = "confirmed",
                payment_status = "paid",
                shipping_status = "ready",
                courier = "Bambang Kurir",
                tracking_number = "MYR-TRK-7701",
                package_weight = 12.5,
                total_qty = 45,
                subtotal = 1450000.0,
                total = 1421000.0,
                created_at = "2026-10-10 09:30:00"
            ),
            Order(
                id = 2,
                calculation_code = "MYR-202610-002",
                store_name = "Agen Snack Rahayu",
                recipient_name = "Ibu Siti Rahayu",
                recipient_phone = "081398765432",
                shipping_address = "Jl. Dhoho No. 88, Kota Kediri",
                status = "shipped",
                payment_status = "paid",
                shipping_status = "in_transit",
                courier = "Bambang Kurir",
                tracking_number = "MYR-TRK-7702",
                package_weight = 8.2,
                total_qty = 28,
                subtotal = 920000.0,
                total = 901600.0,
                created_at = "2026-10-11 11:15:00"
            ),
            Order(
                id = 3,
                calculation_code = "MYR-202610-003",
                store_name = "Toko Sembako Makmur Jaya",
                recipient_name = "Haji Usman",
                recipient_phone = "082155443322",
                shipping_address = "Jl. Lingkar Maskumambang No. 12, Kediri",
                status = "delivered",
                payment_status = "paid",
                shipping_status = "delivered",
                courier = "Bambang Kurir",
                tracking_number = "MYR-TRK-7703",
                package_weight = 15.0,
                total_qty = 60,
                subtotal = 2100000.0,
                total = 2058000.0,
                created_at = "2026-10-12 08:00:00"
            )
        )

        for (o in initialOrders) {
            val cv = ContentValues().apply {
                put(COL_ORDER_CODE, o.calculation_code)
                put(COL_ORDER_STORE, o.store_name)
                put(COL_ORDER_RECIPIENT, o.recipient_name)
                put(COL_ORDER_PHONE, o.recipient_phone)
                put(COL_ORDER_ADDRESS, o.shipping_address)
                put(COL_ORDER_STATUS, o.status)
                put(COL_ORDER_PAYMENT_STATUS, o.payment_status)
                put(COL_ORDER_TRACKING, o.tracking_number)
                put(COL_ORDER_TOTAL, o.total)
                put(COL_ORDER_QTY, o.total_qty)
                put(COL_ORDER_CREATED_AT, o.created_at)
            }
            db.insert(TABLE_ORDERS, null, cv)
        }
    }

    fun getAllProducts(): List<Product> {
        val list = mutableListOf<Product>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_PRODUCTS ORDER BY $COL_PROD_NAME ASC", null)
        if (cursor.moveToFirst()) {
            do {
                val p = Product(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PROD_ID)),
                    name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PROD_NAME)),
                    sku = cursor.getString(cursor.getColumnIndexOrThrow(COL_PROD_SKU)),
                    category = cursor.getString(cursor.getColumnIndexOrThrow(COL_PROD_CATEGORY)),
                    price = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PROD_PRICE)),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PROD_STOCK)),
                    weight_per_unit = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PROD_WEIGHT))
                )
                list.add(p)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun getAllOrders(): List<Order> {
        val list = mutableListOf<Order>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_ORDERS ORDER BY $COL_ORDER_ID DESC", null)
        if (cursor.moveToFirst()) {
            do {
                val o = Order(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ORDER_ID)),
                    calculation_code = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_CODE)),
                    store_name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_STORE)),
                    recipient_name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_RECIPIENT)),
                    recipient_phone = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_PHONE)),
                    shipping_address = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_ADDRESS)),
                    status = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_STATUS)),
                    payment_status = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_PAYMENT_STATUS)),
                    tracking_number = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_TRACKING)),
                    total = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_ORDER_TOTAL)),
                    total_qty = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ORDER_QTY)),
                    created_at = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_CREATED_AT))
                )
                list.add(o)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun insertOrder(order: Order): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_CODE, order.calculation_code)
            put(COL_ORDER_STORE, order.store_name)
            put(COL_ORDER_RECIPIENT, order.recipient_name)
            put(COL_ORDER_PHONE, order.recipient_phone)
            put(COL_ORDER_ADDRESS, order.shipping_address)
            put(COL_ORDER_STATUS, order.status)
            put(COL_ORDER_PAYMENT_STATUS, order.payment_status)
            put(COL_ORDER_TRACKING, order.tracking_number)
            put(COL_ORDER_TOTAL, order.total)
            put(COL_ORDER_QTY, order.total_qty)
            put(COL_ORDER_CREATED_AT, order.created_at)
        }
        return db.insert(TABLE_ORDERS, null, cv)
    }

    fun adjustProductStock(productId: Long, delta: Int): Int {
        val db = writableDatabase
        db.execSQL("UPDATE $TABLE_PRODUCTS SET $COL_PROD_STOCK = $COL_PROD_STOCK + ? WHERE $COL_PROD_ID = ?", arrayOf<Any>(delta, productId))
        return 1
    }

    fun updateOrderShipment(orderId: Long, trackingNumber: String, status: String): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_TRACKING, trackingNumber)
            put(COL_ORDER_STATUS, status)
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun updateOrderStatus(orderId: Long, status: String): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_STATUS, status)
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun updateProduct(product: Product): Int {
        val db = writableDatabase
        val cv = android.content.ContentValues().apply {
            put(COL_PROD_NAME, product.name)
            put(COL_PROD_SKU, product.sku)
            put(COL_PROD_CATEGORY, product.category)
            put(COL_PROD_PRICE, product.price)
            put(COL_PROD_WEIGHT, product.weight_per_unit)
            put(COL_PROD_STOCK, product.stock)
        }
        return db.update(TABLE_PRODUCTS, cv, "$COL_PROD_ID = ?", arrayOf(product.id.toString()))
    }

    fun insertProduct(product: Product): Long {
        val db = writableDatabase
        val cv = android.content.ContentValues().apply {
            if (product.id > 0) put(COL_PROD_ID, product.id)
            put(COL_PROD_NAME, product.name)
            put(COL_PROD_SKU, product.sku)
            put(COL_PROD_CATEGORY, product.category)
            put(COL_PROD_PRICE, product.price)
            put(COL_PROD_WEIGHT, product.weight_per_unit)
            put(COL_PROD_STOCK, product.stock)
        }
        return db.insertWithOnConflict(TABLE_PRODUCTS, null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getOrderById(orderId: Long): Order? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_ORDERS WHERE $COL_ORDER_ID = ?", arrayOf(orderId.toString()))
        var order: Order? = null
        if (cursor.moveToFirst()) {
            val proofIndex = cursor.getColumnIndex(COL_ORDER_PROOF)
            val proofUrl = if (proofIndex != -1 && !cursor.isNull(proofIndex)) cursor.getString(proofIndex) else null
            order = Order(
                id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ORDER_ID)),
                calculation_code = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_CODE)),
                store_name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_STORE)),
                recipient_name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_RECIPIENT)),
                recipient_phone = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_PHONE)),
                shipping_address = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_ADDRESS)),
                status = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_STATUS)),
                payment_status = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_PAYMENT_STATUS)),
                shipping_status = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_STATUS)),
                tracking_number = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_TRACKING)),
                total = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_ORDER_TOTAL)),
                total_qty = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ORDER_QTY)),
                payment_proof_url = proofUrl,
                created_at = cursor.getString(cursor.getColumnIndexOrThrow(COL_ORDER_CREATED_AT))
            )
        }
        cursor.close()
        return order
    }

    fun updateOrderPod(orderId: Long, recipientName: String, status: String = "delivered", proofData: String? = null): Int {
        val db = writableDatabase
        val cv = android.content.ContentValues().apply {
            put(COL_ORDER_RECIPIENT, recipientName)
            put(COL_ORDER_STATUS, status)
            if (proofData != null) {
                put(COL_ORDER_PROOF, proofData)
            }
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

}
