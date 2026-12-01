package com.meditrack.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ShopOrderLine(
    val name: String,
    val quantity: Int,
    val unitPrice: Int
) {
    val total: Int get() = quantity * unitPrice
}

data class ShopOrder(
    val id: Long,
    val placedAt: Long,
    val lines: List<ShopOrderLine>
) {
    val total: Int get() = lines.sumOf { it.total }
    val itemCount: Int get() = lines.sumOf { it.quantity }
}

/** Persists demo orders locally. No account or server is involved. */
class ShopStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadOrders(): List<ShopOrder> {
        val raw = prefs.getString(KEY_ORDERS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    add(array.getJSONObject(i).toOrder())
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveOrders(orders: List<ShopOrder>) {
        val array = JSONArray()
        orders.forEach { order ->
            val lines = JSONArray()
            order.lines.forEach { line ->
                lines.put(
                    JSONObject()
                        .put("name", line.name)
                        .put("quantity", line.quantity)
                        .put("unitPrice", line.unitPrice)
                )
            }
            array.put(
                JSONObject()
                    .put("id", order.id)
                    .put("placedAt", order.placedAt)
                    .put("lines", lines)
            )
        }
        prefs.edit().putString(KEY_ORDERS, array.toString()).apply()
    }

    private fun JSONObject.toOrder(): ShopOrder {
        val lineArray = optJSONArray("lines") ?: JSONArray()
        val lines = buildList(lineArray.length()) {
            for (i in 0 until lineArray.length()) {
                val line = lineArray.getJSONObject(i)
                add(
                    ShopOrderLine(
                        name = line.optString("name"),
                        quantity = line.optInt("quantity", 1),
                        unitPrice = line.optInt("unitPrice", 0)
                    )
                )
            }
        }
        return ShopOrder(
            id = optLong("id", 0L),
            placedAt = optLong("placedAt", 0L),
            lines = lines
        )
    }

    private companion object {
        const val PREFS = "shop_orders"
        const val KEY_ORDERS = "orders"
    }
}
