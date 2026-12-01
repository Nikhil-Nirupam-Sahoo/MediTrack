package com.meditrack.app.ui.shop

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.meditrack.app.data.CatalogMedicine
import com.meditrack.app.data.MedicineCatalog
import com.meditrack.app.data.ShopOrder
import com.meditrack.app.data.ShopOrderLine
import com.meditrack.app.data.ShopStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ShopViewModel(app: Application) : AndroidViewModel(app) {

    private val store = ShopStore(app)

    private val _cart = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cart: StateFlow<Map<String, Int>> = _cart.asStateFlow()

    private val _orders = MutableStateFlow(store.loadOrders())
    val orders: StateFlow<List<ShopOrder>> = _orders.asStateFlow()

    val cartItemCount: Int get() = _cart.value.values.sum()
    val cartTotal: Int
        get() = _cart.value.entries.sumOf { (id, qty) ->
            (MedicineCatalog.find(id)?.price ?: 0) * qty
        }

    fun addToCart(item: CatalogMedicine) {
        _cart.update { it + (item.id to ((it[item.id] ?: 0) + 1)) }
    }

    fun increment(id: String) {
        _cart.update { it + (id to ((it[id] ?: 0) + 1)) }
    }

    fun decrement(id: String) {
        _cart.update { cart ->
            val current = cart[id] ?: return@update cart
            if (current <= 1) cart - id else cart + (id to (current - 1))
        }
    }

    fun remove(id: String) {
        _cart.update { it - id }
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    /** Saves the current cart as a local order and empties the cart. */
    fun placeOrder(): ShopOrder? {
        val entries = _cart.value
        if (entries.isEmpty()) return null
        val lines = entries.mapNotNull { (id, qty) ->
            val item = MedicineCatalog.find(id) ?: return@mapNotNull null
            ShopOrderLine(item.name, qty, item.price)
        }
        if (lines.isEmpty()) return null
        val order = ShopOrder(
            id = System.currentTimeMillis(),
            placedAt = System.currentTimeMillis(),
            lines = lines
        )
        _orders.update { listOf(order) + it }
        store.saveOrders(_orders.value)
        _cart.value = emptyMap()
        return order
    }
}
