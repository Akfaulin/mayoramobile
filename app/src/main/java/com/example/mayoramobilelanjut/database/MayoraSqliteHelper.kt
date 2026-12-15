package com.example.mayoramobilelanjut.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.mayoramobilelanjut.model.ExpenseDto
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.OrderItem
import com.example.mayoramobilelanjut.model.Product
import com.example.mayoramobilelanjut.model.Shipment
import com.example.mayoramobilelanjut.util.AesCryptoHelper
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class MayoraSqliteHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    private val gson = Gson()

    companion object {
        private const val DATABASE_NAME = "mayora_mobile.db"
        private const val DATABASE_VERSION = 6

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
        const val COL_ORDER_SHIPPING_STATUS = "shipping_status"
        const val COL_ORDER_COURIER = "courier"
        const val COL_ORDER_FLEET_PLATE = "fleet_plate"
        const val COL_ORDER_WEIGHT = "package_weight"
        const val COL_ORDER_TRACKING = "tracking_number"
        const val COL_ORDER_TOTAL = "total"
        const val COL_ORDER_QTY = "total_qty"
        const val COL_ORDER_PROOF = "payment_proof_url"
        const val COL_ORDER_POD_RECIPIENT = "pod_recipient"
        const val COL_ORDER_POD_PHOTO = "pod_photo"
        const val COL_ORDER_POD_SIGNATURE = "pod_signature"
        const val COL_ORDER_POD_NOTES = "pod_notes"
        const val COL_ORDER_ISSUE_TYPE = "issue_type"
        const val COL_ORDER_ISSUE_NOTES = "issue_notes"
        const val COL_ORDER_ITEMS_JSON = "items_json"
        const val COL_ORDER_DELIVERED_AT = "delivered_at"
        const val COL_ORDER_CREATED_AT = "created_at"

        // Table Expenses (Finance)
        const val TABLE_EXPENSES = "expenses"
        const val COL_EXP_ID = "id"
        const val COL_EXP_TITLE = "title"
        const val COL_EXP_CATEGORY = "category"
        const val COL_EXP_AMOUNT = "amount"
        const val COL_EXP_DATE = "expense_date"
        const val COL_EXP_NOTES = "notes"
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
                $COL_ORDER_SHIPPING_STATUS TEXT,
                $COL_ORDER_COURIER TEXT,
                $COL_ORDER_FLEET_PLATE TEXT,
                $COL_ORDER_WEIGHT REAL DEFAULT 0.0,
                $COL_ORDER_TRACKING TEXT,
                $COL_ORDER_TOTAL REAL,
                $COL_ORDER_QTY INTEGER DEFAULT 0,
                $COL_ORDER_PROOF TEXT,
                $COL_ORDER_POD_RECIPIENT TEXT,
                $COL_ORDER_POD_PHOTO TEXT,
                $COL_ORDER_POD_SIGNATURE TEXT,
                $COL_ORDER_POD_NOTES TEXT,
                $COL_ORDER_ISSUE_TYPE TEXT,
                $COL_ORDER_ISSUE_NOTES TEXT,
                $COL_ORDER_ITEMS_JSON TEXT,
                $COL_ORDER_DELIVERED_AT TEXT,
                $COL_ORDER_CREATED_AT TEXT
            )
        """.trimIndent()

        val createExpenses = """
            CREATE TABLE $TABLE_EXPENSES (
                $COL_EXP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_EXP_TITLE TEXT NOT NULL,
                $COL_EXP_CATEGORY TEXT,
                $COL_EXP_AMOUNT REAL DEFAULT 0.0,
                $COL_EXP_DATE TEXT,
                $COL_EXP_NOTES TEXT
            )
        """.trimIndent()

        db.execSQL(createProducts)
        db.execSQL(createCart)
        db.execSQL(createOrders)
        db.execSQL(createExpenses)

        insertDefaultProducts(db)
        insertDefaultOrders(db)
        insertDefaultExpenses(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        val alterCols = listOf(
            "$COL_ORDER_PROOF TEXT",
            "$COL_ORDER_SHIPPING_STATUS TEXT",
            "$COL_ORDER_COURIER TEXT",
            "$COL_ORDER_FLEET_PLATE TEXT",
            "$COL_ORDER_WEIGHT REAL DEFAULT 0.0",
            "$COL_ORDER_POD_RECIPIENT TEXT",
            "$COL_ORDER_POD_PHOTO TEXT",
            "$COL_ORDER_POD_SIGNATURE TEXT",
            "$COL_ORDER_POD_NOTES TEXT",
            "$COL_ORDER_ISSUE_TYPE TEXT",
            "$COL_ORDER_ISSUE_NOTES TEXT",
            "$COL_ORDER_ITEMS_JSON TEXT",
            "$COL_ORDER_DELIVERED_AT TEXT"
        )
        for (col in alterCols) {
            try {
                db.execSQL("ALTER TABLE $TABLE_ORDERS ADD COLUMN $col")
            } catch (_: Exception) {}
        }
        try {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS $TABLE_EXPENSES ($COL_EXP_ID INTEGER PRIMARY KEY AUTOINCREMENT, $COL_EXP_TITLE TEXT NOT NULL, $COL_EXP_CATEGORY TEXT, $COL_EXP_AMOUNT REAL DEFAULT 0.0, $COL_EXP_DATE TEXT, $COL_EXP_NOTES TEXT)"
            )
        } catch (_: Exception) {}
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CART")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_ORDERS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_EXPENSES")
        onCreate(db)
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onUpgrade(db, oldVersion, newVersion)
    }

    private fun insertDefaultProducts(db: SQLiteDatabase) {
        val initialProducts = listOf(
            Product(id = 1, name = "Kopiko Coffee Candy Can 150g", sku = "KPK-150", category = "Permen", price = 14500.0, weight_per_unit = 0.15, stock = 250),
            Product(id = 2, name = "Beng-Beng Cokelat Box (17 x 25g)", sku = "BNG-BX", category = "Wafer & Cokelat", price = 38000.0, weight_per_unit = 0.45, stock = 180),
            Product(id = 3, name = "Roma Kelapa Biskuit 300g (Karton 24)", sku = "RM-KLP-24", category = "Biskuit", price = 215000.0, weight_per_unit = 7.2, stock = 50),
            Product(id = 4, name = "Torabika Duo Kopi Gula (Karton 120s)", sku = "TRB-DUO-120", category = "Kopi & Minuman", price = 168000.0, weight_per_unit = 3.0, stock = 95),
            Product(id = 5, name = "Danisa Butter Cookies Tin 454g", sku = "DNS-454", category = "Biskuit Premium", price = 68500.0, weight_per_unit = 0.55, stock = 120),
            Product(id = 6, name = "Energen Sereal Cokelat Renceng 10s", sku = "ERG-CKL-10", category = "Minuman Nutrisi", price = 22500.0, weight_per_unit = 0.32, stock = 200),
            Product(id = 7, name = "Choki-Choki Chocas Box 20s", sku = "CHK-BX-20", category = "Pasta Cokelat", price = 28000.0, weight_per_unit = 0.25, stock = 300),
            Product(id = 8, name = "Roma Malkist Crackers Abon 135g", sku = "RM-MLK-ABN", category = "Biskuit", price = 9500.0, weight_per_unit = 0.14, stock = 150)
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
        val item1 = listOf(
            OrderItem(id = 101, order_id = 1, product_id = 3, quantity = 15, price = 215000.0, subtotal = 3225000.0, product = Product(id = 3, name = "Roma Kelapa Biskuit 300g (Karton 24)", sku = "RM-KLP-24")),
            OrderItem(id = 102, order_id = 1, product_id = 4, quantity = 10, price = 168000.0, subtotal = 1680000.0, product = Product(id = 4, name = "Torabika Duo Kopi Gula (Karton 120s)", sku = "TRB-DUO-120"))
        )
        val item2 = listOf(
            OrderItem(id = 103, order_id = 2, product_id = 2, quantity = 20, price = 38000.0, subtotal = 760000.0, product = Product(id = 2, name = "Beng-Beng Cokelat Box (17 x 25g)", sku = "BNG-BX"))
        )
        val item3 = listOf(
            OrderItem(id = 104, order_id = 3, product_id = 6, quantity = 28, price = 22500.0, subtotal = 630000.0, product = Product(id = 6, name = "Energen Sereal Cokelat Renceng 10s", sku = "ERG-CKL-10"))
        )
        val item4 = listOf(
            OrderItem(id = 105, order_id = 4, product_id = 3, quantity = 30, price = 215000.0, subtotal = 6450000.0, product = Product(id = 3, name = "Roma Kelapa Biskuit 300g (Karton 24)", sku = "RM-KLP-24"))
        )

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
                shipping_status = "ready_to_ship",
                courier = "Bambang Kurir",
                tracking_number = "MYR-BOX-7701",
                package_weight = 18.5,
                total_qty = 25,
                subtotal = 4905000.0,
                total = 4806900.0,
                created_at = "2026-11-26 09:30:00",
                items = item1,
                shipment = Shipment(order_id = 1, courier_name = "Bambang Kurir", fleet_plate_number = "AG 9421 PQR", tracking_number = "MYR-BOX-7701", weight_kg = 18.5, status = "ready")
            ),
            Order(
                id = 2,
                calculation_code = "MYR-202610-002",
                store_name = "Toko Berkah Mayora Kediri",
                recipient_name = "Pak Slamet (Grosir)",
                recipient_phone = "081234567891",
                shipping_address = "Jl. Mayor Bismo No. 45, Kota Kediri",
                status = "confirmed",
                payment_status = "paid",
                shipping_status = "shipped",
                courier = "Bambang Kurir",
                tracking_number = "MYR-BOX-7702",
                package_weight = 9.0,
                total_qty = 20,
                subtotal = 760000.0,
                total = 756200.0,
                created_at = "2026-11-26 10:15:00",
                items = item2,
                shipment = Shipment(order_id = 2, courier_name = "Bambang Kurir", fleet_plate_number = "AG 9421 PQR", tracking_number = "MYR-BOX-7702", weight_kg = 9.0, status = "shipped")
            ),
            Order(
                id = 3,
                calculation_code = "MYR-202610-003",
                store_name = "Agen Snack Rahayu",
                recipient_name = "Ibu Siti Rahayu",
                recipient_phone = "081398765432",
                shipping_address = "Jl. Dhoho No. 88, Kota Kediri",
                status = "pending",
                payment_status = "unpaid",
                shipping_status = "picking",
                courier = "Joko Susilo",
                tracking_number = "MYR-BOX-7703",
                package_weight = 8.2,
                total_qty = 28,
                subtotal = 920000.0,
                total = 901600.0,
                created_at = "2026-11-26 11:15:00",
                items = item3,
                shipment = Shipment(order_id = 3, courier_name = "Joko Susilo", fleet_plate_number = "AG 8924 MYR", tracking_number = "MYR-BOX-7703", weight_kg = 8.2, issue_type = "Barang Rusak / Kardus Penyok", issue_notes = "2 karton Energen penyok terkena air hujan saat bongkar.")
            ),
            Order(
                id = 4,
                calculation_code = "MYR-202610-004",
                store_name = "Toko Sembako Makmur Jaya",
                recipient_name = "Haji Usman",
                recipient_phone = "082155443322",
                shipping_address = "Jl. Lingkar Maskumambang No. 12, Kediri",
                status = "delivered",
                payment_status = "paid",
                shipping_status = "delivered",
                courier = "Bambang Kurir",
                tracking_number = "MYR-BOX-7704",
                package_weight = 21.6,
                total_qty = 30,
                subtotal = 6450000.0,
                total = 6321000.0,
                delivered_at = "2026-11-25 14:20:00",
                created_at = "2026-11-25 08:00:00",
                items = item4,
                shipment = Shipment(order_id = 4, courier_name = "Bambang Kurir", fleet_plate_number = "AG 9421 PQR", tracking_number = "MYR-BOX-7704", weight_kg = 21.6, status = "delivered", pod_recipient_name = "Haji Usman", pod_notes = "Diterima lengkap 30 karton dalam kondisi sangat baik.", delivered_at = "2026-11-25 14:20:00")
            )
        )

        for (o in initialOrders) {
            insertOrderWithDb(db, o)
        }
    }

    private fun insertDefaultExpenses(db: SQLiteDatabase) {
        val defaults = listOf(
            ExpenseDto(1, "BBM Solar Armada Box Kediri (AG 9421 PQR)", "Transportasi", 1250000.0, "2026-11-24", "Pengisian full tank pengiriman rute Kediri-Pare"),
            ExpenseDto(2, "Biaya Tol & Retribusi Hub Logistik", "Distribusi", 420000.0, "2026-11-25", "Tol Kertosono - Kediri PP"),
            ExpenseDto(3, "Pengadaan Lakban & Wrapping Kardus", "Operasional Gudang", 380000.0, "2026-11-26", "Stok packing minggu ke-4")
        )
        for (e in defaults) {
            val cv = ContentValues().apply {
                put(COL_EXP_TITLE, e.title)
                put(COL_EXP_CATEGORY, e.category)
                put(COL_EXP_AMOUNT, e.amount)
                put(COL_EXP_DATE, e.expense_date)
                put(COL_EXP_NOTES, e.notes)
            }
            db.insert(TABLE_EXPENSES, null, cv)
        }
    }

    private fun insertOrderWithDb(db: SQLiteDatabase, order: Order): Long {
        val cv = ContentValues().apply {
            put(COL_ORDER_CODE, order.calculation_code)
            put(COL_ORDER_STORE, order.store_name)
            put(COL_ORDER_RECIPIENT, order.recipient_name)
            // UAS #10: Enkripsi AES-256 pada data sensitif nomor HP & alamat pengiriman
            put(COL_ORDER_PHONE, AesCryptoHelper.encrypt(order.recipient_phone))
            put(COL_ORDER_ADDRESS, AesCryptoHelper.encrypt(order.shipping_address))
            put(COL_ORDER_STATUS, order.status)
            put(COL_ORDER_PAYMENT_STATUS, order.payment_status)
            put(COL_ORDER_SHIPPING_STATUS, order.shipping_status ?: order.status)
            put(COL_ORDER_COURIER, order.shipment?.courier_name ?: order.courier ?: "Bambang Kurir")
            put(COL_ORDER_FLEET_PLATE, order.shipment?.fleet_plate_number ?: "AG 9421 PQR")
            put(COL_ORDER_WEIGHT, order.package_weight)
            put(COL_ORDER_TRACKING, order.tracking_number)
            put(COL_ORDER_TOTAL, order.total)
            put(COL_ORDER_QTY, order.total_qty)
            put(COL_ORDER_PROOF, order.payment_proof_url)
            put(COL_ORDER_POD_RECIPIENT, AesCryptoHelper.encrypt(order.shipment?.pod_recipient_name))
            put(COL_ORDER_POD_PHOTO, order.shipment?.pod_photo)
            put(COL_ORDER_POD_SIGNATURE, order.shipment?.pod_signature)
            put(COL_ORDER_POD_NOTES, AesCryptoHelper.encrypt(order.shipment?.pod_notes))
            put(COL_ORDER_ISSUE_TYPE, order.shipment?.issue_type)
            put(COL_ORDER_ISSUE_NOTES, order.shipment?.issue_notes)
            put(COL_ORDER_ITEMS_JSON, if (!order.items.isNullOrEmpty()) gson.toJson(order.items) else null)
            put(COL_ORDER_DELIVERED_AT, order.delivered_at ?: order.shipment?.delivered_at)
            put(COL_ORDER_CREATED_AT, order.created_at)
        }
        return db.insert(TABLE_ORDERS, null, cv)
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

    private fun readOrderFromCursor(cursor: android.database.Cursor): Order {
        fun colStr(name: String): String? {
            val idx = cursor.getColumnIndex(name)
            return if (idx != -1 && !cursor.isNull(idx)) cursor.getString(idx) else null
        }

        fun colDouble(name: String): Double {
            val idx = cursor.getColumnIndex(name)
            return if (idx != -1 && !cursor.isNull(idx)) cursor.getDouble(idx) else 0.0
        }

        val orderId = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ORDER_ID))
        val status = colStr(COL_ORDER_STATUS) ?: "confirmed"
        val shipStatus = colStr(COL_ORDER_SHIPPING_STATUS) ?: when (status) {
            "delivered", "completed" -> "delivered"
            "shipped", "in_transit" -> "shipped"
            "ready_to_pick", "packed" -> "ready_to_ship"
            else -> "picking"
        }
        val itemsJson = colStr(COL_ORDER_ITEMS_JSON)
        val parsedItems: List<OrderItem>? = if (!itemsJson.isNullOrEmpty()) {
            try {
                gson.fromJson(itemsJson, object : TypeToken<List<OrderItem>>() {}.type)
            } catch (_: Exception) {
                null
            }
        } else null

        val fleetPlate = colStr(COL_ORDER_FLEET_PLATE) ?: "AG 9421 PQR"
        val courierName = colStr(COL_ORDER_COURIER) ?: "Bambang Kurir"
        val weightKg = colDouble(COL_ORDER_WEIGHT)
        val deliveredAt = colStr(COL_ORDER_DELIVERED_AT)
        val podRecipient = AesCryptoHelper.decrypt(colStr(COL_ORDER_POD_RECIPIENT))
        val podPhoto = colStr(COL_ORDER_POD_PHOTO)
        val podSignature = colStr(COL_ORDER_POD_SIGNATURE)
        val podNotes = AesCryptoHelper.decrypt(colStr(COL_ORDER_POD_NOTES))
        val issueType = colStr(COL_ORDER_ISSUE_TYPE)
        val issueNotes = colStr(COL_ORDER_ISSUE_NOTES)
        val trackingNo = colStr(COL_ORDER_TRACKING)

        val shipmentObj = Shipment(
            id = orderId,
            order_id = orderId,
            courier_name = courierName,
            fleet_plate_number = fleetPlate,
            tracking_number = trackingNo,
            weight_kg = weightKg,
            status = shipStatus,
            pod_photo = podPhoto,
            pod_signature = podSignature,
            pod_recipient_name = podRecipient,
            pod_notes = podNotes,
            issue_type = issueType,
            issue_notes = issueNotes,
            delivered_at = deliveredAt
        )

        return Order(
            id = orderId,
            calculation_code = colStr(COL_ORDER_CODE),
            store_name = colStr(COL_ORDER_STORE),
            recipient_name = colStr(COL_ORDER_RECIPIENT),
            recipient_phone = AesCryptoHelper.decrypt(colStr(COL_ORDER_PHONE)),
            shipping_address = AesCryptoHelper.decrypt(colStr(COL_ORDER_ADDRESS)),
            status = status,
            payment_status = colStr(COL_ORDER_PAYMENT_STATUS) ?: "paid",
            shipping_status = shipStatus,
            courier = courierName,
            tracking_number = trackingNo,
            package_weight = weightKg,
            total = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_ORDER_TOTAL)),
            total_qty = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ORDER_QTY)),
            payment_proof_url = colStr(COL_ORDER_PROOF),
            created_at = colStr(COL_ORDER_CREATED_AT),
            delivered_at = deliveredAt,
            items = parsedItems,
            shipment = shipmentObj
        )
    }

    fun getAllOrders(): List<Order> {
        val list = mutableListOf<Order>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_ORDERS ORDER BY $COL_ORDER_ID DESC", null)
        if (cursor.moveToFirst()) {
            do {
                list.add(readOrderFromCursor(cursor))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun insertOrder(order: Order): Long {
        return insertOrderWithDb(writableDatabase, order)
    }

    fun adjustProductStock(productId: Long, delta: Int): Int {
        val db = writableDatabase
        db.execSQL("UPDATE $TABLE_PRODUCTS SET $COL_PROD_STOCK = MAX(0, $COL_PROD_STOCK + ?) WHERE $COL_PROD_ID = ?", arrayOf<Any>(delta, productId))
        return 1
    }

    fun updateOrderShipment(orderId: Long, trackingNumber: String, status: String, courierName: String? = null, fleetPlate: String? = null): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_TRACKING, trackingNumber)
            put(COL_ORDER_STATUS, status)
            put(COL_ORDER_SHIPPING_STATUS, status)
            courierName?.let { put(COL_ORDER_COURIER, it) }
            fleetPlate?.let { put(COL_ORDER_FLEET_PLATE, it) }
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun updateOrderStatus(orderId: Long, status: String): Int {
        val db = writableDatabase
        val mappedShipping = when (status) {
            "delivered", "completed" -> "delivered"
            "shipped", "in_transit" -> "shipped"
            "ready_to_pick", "packed", "ready_to_ship" -> "ready_to_ship"
            "confirmed" -> "picking"
            else -> status
        }
        val cv = ContentValues().apply {
            put(COL_ORDER_STATUS, status)
            put(COL_ORDER_SHIPPING_STATUS, mappedShipping)
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun updateOrderPaymentStatus(orderId: Long, paymentStatus: String, status: String = "confirmed"): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_PAYMENT_STATUS, paymentStatus)
            put(COL_ORDER_STATUS, status)
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun reportOrderIssue(orderId: Long, issueType: String, issueNotes: String): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_ISSUE_TYPE, issueType)
            put(COL_ORDER_ISSUE_NOTES, issueNotes)
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun resolveOrderIssue(orderId: Long): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            putNull(COL_ORDER_ISSUE_TYPE)
            putNull(COL_ORDER_ISSUE_NOTES)
            put(COL_ORDER_SHIPPING_STATUS, "ready_to_ship")
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun updateProduct(product: Product): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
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
        val cv = ContentValues().apply {
            if (product.id > 0) put(COL_PROD_ID, product.id)
            put(COL_PROD_NAME, product.name)
            put(COL_PROD_SKU, product.sku)
            put(COL_PROD_CATEGORY, product.category)
            put(COL_PROD_PRICE, product.price)
            put(COL_PROD_WEIGHT, product.weight_per_unit)
            put(COL_PROD_STOCK, product.stock)
        }
        return db.insertWithOnConflict(TABLE_PRODUCTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getOrderById(orderId: Long): Order? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_ORDERS WHERE $COL_ORDER_ID = ?", arrayOf(orderId.toString()))
        var order: Order? = null
        if (cursor.moveToFirst()) {
            order = readOrderFromCursor(cursor)
        }
        cursor.close()
        return order
    }

    fun updateOrderPod(orderId: Long, recipientName: String, status: String = "delivered", proofData: String? = null): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_RECIPIENT, recipientName)
            put(COL_ORDER_POD_RECIPIENT, AesCryptoHelper.encrypt(recipientName))
            put(COL_ORDER_STATUS, status)
            put(COL_ORDER_SHIPPING_STATUS, "delivered")
            putNull(COL_ORDER_ISSUE_TYPE)
            putNull(COL_ORDER_ISSUE_NOTES)
            put(COL_ORDER_DELIVERED_AT, com.example.mayoramobilelanjut.util.FormatUtils.getCurrentTimestamp())
            if (proofData != null) {
                put(COL_ORDER_PROOF, proofData)
            }
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun updateOrderPodFull(
        orderId: Long,
        recipientName: String,
        photoBase64: String?,
        signatureBase64: String?,
        notes: String?,
        proofUrl: String? = null
    ): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_ORDER_RECIPIENT, recipientName)
            put(COL_ORDER_POD_RECIPIENT, AesCryptoHelper.encrypt(recipientName))
            put(COL_ORDER_STATUS, "delivered")
            put(COL_ORDER_SHIPPING_STATUS, "delivered")
            putNull(COL_ORDER_ISSUE_TYPE)
            putNull(COL_ORDER_ISSUE_NOTES)
            put(COL_ORDER_DELIVERED_AT, com.example.mayoramobilelanjut.util.FormatUtils.getCurrentTimestamp())
            if (!photoBase64.isNullOrEmpty()) put(COL_ORDER_POD_PHOTO, photoBase64)
            if (!signatureBase64.isNullOrEmpty()) put(COL_ORDER_POD_SIGNATURE, signatureBase64)
            if (!notes.isNullOrEmpty()) put(COL_ORDER_POD_NOTES, AesCryptoHelper.encrypt(notes))
            if (!proofUrl.isNullOrEmpty()) put(COL_ORDER_PROOF, proofUrl)
        }
        return db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun upsertOrderPodFull(
        order: Order,
        recipientName: String,
        photoBase64: String?,
        signatureBase64: String?,
        notes: String?,
        proofUrl: String? = null
    ): Int {
        val db = writableDatabase
        val nowTs = com.example.mayoramobilelanjut.util.FormatUtils.getCurrentTimestamp()
        val cv = ContentValues().apply {
            put(COL_ORDER_RECIPIENT, recipientName)
            put(COL_ORDER_POD_RECIPIENT, AesCryptoHelper.encrypt(recipientName))
            put(COL_ORDER_STATUS, "delivered")
            put(COL_ORDER_SHIPPING_STATUS, "delivered")
            putNull(COL_ORDER_ISSUE_TYPE)
            putNull(COL_ORDER_ISSUE_NOTES)
            put(COL_ORDER_DELIVERED_AT, nowTs)
            if (!photoBase64.isNullOrEmpty()) put(COL_ORDER_POD_PHOTO, photoBase64)
            if (!signatureBase64.isNullOrEmpty()) put(COL_ORDER_POD_SIGNATURE, signatureBase64)
            if (!notes.isNullOrEmpty()) put(COL_ORDER_POD_NOTES, AesCryptoHelper.encrypt(notes))
            if (!proofUrl.isNullOrEmpty()) put(COL_ORDER_PROOF, proofUrl)
        }
        val updated = db.update(TABLE_ORDERS, cv, "$COL_ORDER_ID = ?", arrayOf(order.id.toString()))
        if (updated > 0) return updated

        val insertCv = ContentValues().apply {
            put(COL_ORDER_ID, order.id)
            put(COL_ORDER_CODE, order.calculation_code ?: "ORD-${order.id}")
            put(COL_ORDER_STORE, order.store_name ?: "Toko Reseller")
            put(COL_ORDER_RECIPIENT, recipientName)
            put(COL_ORDER_PHONE, AesCryptoHelper.encrypt(order.recipient_phone))
            put(COL_ORDER_ADDRESS, AesCryptoHelper.encrypt(order.shipping_address))
            put(COL_ORDER_STATUS, "delivered")
            put(COL_ORDER_PAYMENT_STATUS, order.payment_status)
            put(COL_ORDER_SHIPPING_STATUS, "delivered")
            put(COL_ORDER_COURIER, order.shipment?.courier_name ?: order.courier ?: "Bambang Kurir")
            put(COL_ORDER_FLEET_PLATE, order.shipment?.fleet_plate_number ?: "AG 9421 PQR")
            put(COL_ORDER_WEIGHT, order.package_weight)
            put(COL_ORDER_TRACKING, order.tracking_number ?: "MYR-BOX-${order.id}")
            put(COL_ORDER_TOTAL, order.total)
            put(COL_ORDER_QTY, order.total_qty)
            put(COL_ORDER_PROOF, proofUrl ?: order.payment_proof_url)
            put(COL_ORDER_POD_RECIPIENT, AesCryptoHelper.encrypt(recipientName))
            if (!photoBase64.isNullOrEmpty()) put(COL_ORDER_POD_PHOTO, photoBase64)
            if (!signatureBase64.isNullOrEmpty()) put(COL_ORDER_POD_SIGNATURE, signatureBase64)
            if (!notes.isNullOrEmpty()) put(COL_ORDER_POD_NOTES, AesCryptoHelper.encrypt(notes))
            if (!order.items.isNullOrEmpty()) put(COL_ORDER_ITEMS_JSON, gson.toJson(order.items))
            put(COL_ORDER_DELIVERED_AT, nowTs)
            put(COL_ORDER_CREATED_AT, order.created_at ?: nowTs)
        }
        db.insertWithOnConflict(TABLE_ORDERS, null, insertCv, SQLiteDatabase.CONFLICT_REPLACE)
        return 1
    }

    fun getAllExpenses(): List<ExpenseDto> {
        val list = mutableListOf<ExpenseDto>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_EXPENSES ORDER BY $COL_EXP_ID DESC", null)
        if (cursor.moveToFirst()) {
            do {
                list.add(
                    ExpenseDto(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXP_ID)),
                        title = cursor.getString(cursor.getColumnIndexOrThrow(COL_EXP_TITLE)),
                        category = cursor.getString(cursor.getColumnIndexOrThrow(COL_EXP_CATEGORY)) ?: "Operasional",
                        amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_EXP_AMOUNT)),
                        expense_date = cursor.getString(cursor.getColumnIndexOrThrow(COL_EXP_DATE)),
                        notes = cursor.getString(cursor.getColumnIndexOrThrow(COL_EXP_NOTES))
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun insertExpense(expense: ExpenseDto): Long {
        val cv = ContentValues().apply {
            put(COL_EXP_TITLE, expense.title)
            put(COL_EXP_CATEGORY, expense.category)
            put(COL_EXP_AMOUNT, expense.amount)
            put(COL_EXP_DATE, expense.expense_date)
            put(COL_EXP_NOTES, AesCryptoHelper.encrypt(expense.notes))
        }
        return writableDatabase.insert(TABLE_EXPENSES, null, cv)
    }

    fun deleteOrder(orderId: Long): Int {
        return writableDatabase.delete(TABLE_ORDERS, "$COL_ORDER_ID = ?", arrayOf(orderId.toString()))
    }

    fun deleteProduct(productId: Long): Int {
        return writableDatabase.delete(TABLE_PRODUCTS, "$COL_PROD_ID = ?", arrayOf(productId.toString()))
    }

    fun deleteExpense(expenseId: Long): Int {
        return writableDatabase.delete(TABLE_EXPENSES, "$COL_EXP_ID = ?", arrayOf(expenseId.toString()))
    }

    data class EncryptedOrderAudit(
        val code: String,
        val storeName: String,
        val rawPhoneCipher: String,
        val decryptedPhone: String,
        val rawAddressCipher: String,
        val decryptedAddress: String
    )

    /**
     * UAS #10 Audit: Membaca langsung ciphertext mentah dari SQLite vs hasil dekripsi AES-256-CBC.
     */
    fun getRawEncryptedOrderSamples(): List<EncryptedOrderAudit> {
        val samples = mutableListOf<EncryptedOrderAudit>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT $COL_ORDER_CODE, $COL_ORDER_STORE, $COL_ORDER_PHONE, $COL_ORDER_ADDRESS FROM $TABLE_ORDERS ORDER BY $COL_ORDER_ID DESC LIMIT 5",
            null
        )
        if (cursor.moveToFirst()) {
            do {
                val code = cursor.getString(0) ?: "-"
                val store = cursor.getString(1) ?: "-"
                val rawPhone = cursor.getString(2) ?: ""
                val rawAddress = cursor.getString(3) ?: ""
                samples.add(
                    EncryptedOrderAudit(
                        code = code,
                        storeName = store,
                        rawPhoneCipher = rawPhone,
                        decryptedPhone = AesCryptoHelper.decrypt(rawPhone) ?: "-",
                        rawAddressCipher = rawAddress,
                        decryptedAddress = AesCryptoHelper.decrypt(rawAddress) ?: "-"
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        return samples
    }
}
