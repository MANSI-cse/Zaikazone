package com.zaikazone

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {
    private val cart = Cart()
    private val menu = listOf(
        Food("f1", "Masala dosa", "South Indian", 70),
        Food("f2", "Chole bhature", "North Indian", 80),
        Food("f3", "Veg momos", "Snacks", 60),
        Food("f4", "Cold coffee", "Drinks", 50),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        menu.forEach { f ->
            savedInstanceState?.let { cart.setQuantity(f, it.getInt(f.id)) }
        }
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        menu.forEach { outState.putInt(it.id, cart.quantity(it)) }
    }

    private fun render() {
        val list = findViewById<LinearLayout>(R.id.menuList)
        list.removeAllViews()
        menu.forEach { food ->
            list.addView(TextView(this).apply {
                text = "${food.name}, ₹${food.price}\n${food.category}. In cart: ${cart.quantity(food)}"
                textSize = 17f
                setPadding(0, 32, 0, 8)
            })
            val row = LinearLayout(this)
            row.addView(button("Add", food, 1))
            row.addView(button("Remove", food, -1))
            list.addView(row)
        }
        findViewById<TextView>(R.id.total).text = "Cart total: ₹${cart.total}"
    }

    private fun button(label: String, food: Food, step: Int) = MaterialButton(this).apply {
        text = label
        isEnabled = cart.quantity(food) + step in 0..Cart.MAX
        setOnClickListener {
            cart.setQuantity(food, cart.quantity(food) + step)
            render()
        }
    }
}
