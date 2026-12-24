package com.zaikazone

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query

class MainActivity : AppCompatActivity() {
    private val cart = Cart()
    private var menu = listOf<Food>()
    private var menuListener: ListenerRegistration? = null
    private var orderListener: ListenerRegistration? = null
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = FirebaseFirestore.getInstance()
        listenForMenu()
        listenForLatestOrder()
        findViewById<MaterialButton>(R.id.placeOrder).setOnClickListener { placeOrder() }
        findViewById<MaterialButton>(R.id.signOut).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(android.content.Intent(this, AuthActivity::class.java))
            finish()
        }
    }

    override fun onDestroy() {
        menuListener?.remove()
        orderListener?.remove()
        super.onDestroy()
    }

    private fun listenForMenu() {
        menuListener = db.collection("foods")
            .whereEqualTo("available", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Menu unavailable: ${error.message}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                menu = snapshot?.documents?.mapNotNull { doc ->
                    val price = (doc.getLong("price") ?: return@mapNotNull null).toInt()
                    Food(doc.id, doc.getString("name") ?: doc.id,
                        doc.getString("category") ?: "", price)
                }?.sortedBy { it.name } ?: emptyList()
                render()
            }
    }

    private fun listenForLatestOrder() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        orderListener = db.collection("orders")
            .whereEqualTo("userId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                val status = snapshot?.documents?.firstOrNull()?.getString("status")
                findViewById<TextView>(R.id.orderStatus).text =
                    if (status == null) "No recent order" else "Latest order: $status"
            }
    }

    private fun placeOrder() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null || cart.lines.isEmpty()) {
            Toast.makeText(this, "Sign in and add at least one item", Toast.LENGTH_SHORT).show()
            return
        }
        val items = cart.lines.entries.associate { (food, quantity) -> food.id to quantity }
        db.collection("orders").add(mapOf(
            "userId" to uid,
            "items" to items,
            "total" to cart.total,
            "status" to "PLACED",
            "createdAt" to FieldValue.serverTimestamp()
        )).addOnSuccessListener {
            cart.lines.keys.toList().forEach { cart.setQuantity(it, 0) }
            render()
            Toast.makeText(this, "Order placed", Toast.LENGTH_SHORT).show()
        }.addOnFailureListener {
            Toast.makeText(this, "Could not place order: ${it.message}", Toast.LENGTH_LONG).show()
        }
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
