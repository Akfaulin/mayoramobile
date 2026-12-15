package com.example.mayoramobilelanjut

import com.example.mayoramobilelanjut.model.WarehousePickingResponse
import com.example.mayoramobilelanjut.model.WarehouseStockResponse
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ModelParsingTest {

    @Test
    fun gsonParsesCategoryAsObjectAndStringInWarehousePickingAndStock() {
        val gson = Gson()
        val pickingJson = """
            {
              "orders": {
                "current_page": 1,
                "data": [
                  {
                    "id": 37,
                    "calculation_code": "CALC-20261214-Y26T5Y",
                    "store_name": "Toko Berkah Jaya",
                    "recipient_name": "Jillyan reseller",
                    "recipient_phone": "081234567890",
                    "shipping_address": "Jl. Bawang Kota Kediri",
                    "tracking_number": "MYR-BOX-261214-000037",
                    "status": "confirmed",
                    "payment_status": "paid",
                    "shipping_status": "unprocessed",
                    "total_qty": 4,
                    "total": "756375.00",
                    "items": [
                      {
                        "id": 45,
                        "order_id": 37,
                        "product_id": 71,
                        "quantity": 1,
                        "price": "190000.00",
                        "subtotal": "188104.00",
                        "product": {
                          "id": 71,
                          "name": "TORABIKA MOKA",
                          "sku": "MYR-0071",
                          "price": "190000.00",
                          "stock": 99,
                          "weight_per_unit": 3,
                          "category": { "id": 5, "name": "COFFEE" }
                        }
                      }
                    ]
                  }
                ]
              },
              "counts": { "all": 1, "pending": 1, "packed": 0, "delivered": 0 }
            }
        """.trimIndent()

        val parsed = gson.fromJson(pickingJson, WarehousePickingResponse::class.java)
        val order = parsed.orders?.data?.firstOrNull()
        assertNotNull(order)
        assertEquals("COFFEE", order!!.items!!.first().product!!.category)
        assertEquals("Jillyan reseller", order.displayRecipientName)
        assertEquals("Jl. Bawang Kota Kediri", order.displayShippingAddress)
        assertEquals("MYR-BOX-261214-000037", order.displayTrackingNumber)
        assertEquals("unprocessed", order.effectiveShippingStatus)

        val stockJson = """
            {
              "products": {
                "data": [
                  {
                    "id": 64,
                    "name": "TORABIKA BUBUK",
                    "sku": "MYR-0064",
                    "price": "168000.00",
                    "stock": 95,
                    "weight_per_unit": 3,
                    "category": "COFFEE"
                  }
                ],
                "total": 1
              }
            }
        """.trimIndent()

        val stockParsed = gson.fromJson(stockJson, WarehouseStockResponse::class.java)
        assertEquals("COFFEE", stockParsed.products?.data?.first()?.category)
    }
}
