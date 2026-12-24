package com.zaikazone

data class Food(val id: String, val name: String, val category: String, val price: Int)

/** In-memory cart. Prices are whole rupees. */
class Cart {
    private val quantities = linkedMapOf<Food, Int>()
    val lines: Map<Food, Int> get() = quantities.toMap()
    val total: Int get() = quantities.entries.sumOf { it.key.price * it.value }

    fun quantity(food: Food) = quantities[food] ?: 0

    /** Zero removes the item. Values outside 0..MAX are rejected. */
    fun setQuantity(food: Food, qty: Int): Boolean {
        if (qty !in 0..MAX) return false
        if (qty == 0) quantities.remove(food) else quantities[food] = qty
        return true
    }

    companion object { const val MAX = 10 }
}
