package com.zaikazone

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions

class MainActivity : AppCompatActivity() {
    private val cart = Cart()
    private var menu = listOf<Food>()
    private var recommendationIds = emptyList<String>()
    private var menuListener: ListenerRegistration? = null
    private var orderListener: ListenerRegistration? = null
    private var recommendationListener: ListenerRegistration? = null
    private var adminOrderListener: ListenerRegistration? = null
    private var pendingOrderId: String? = null
    private var isPlacingOrder = false
    private lateinit var db: FirebaseFirestore
    private val functions by lazy { FirebaseFunctions.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = FirebaseFirestore.getInstance()
        listenForMenu()
        listenForLatestOrder()
        listenForRecommendations()
        checkAdminRole()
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
        recommendationListener?.remove()
        adminOrderListener?.remove()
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
                if (error != null) {
                    findViewById<TextView>(R.id.orderStatus).text =
                        "Order status unavailable: ${error.message}"
                    Toast.makeText(this, "Could not load order status: ${error.message}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                val status = snapshot?.documents?.firstOrNull()?.getString("status")
                findViewById<TextView>(R.id.orderStatus).text =
                    if (status == null) "No recent order" else "Latest order: $status"
            }
    }

    private fun listenForRecommendations() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        recommendationListener = db.collection("recommendations").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Recommendations unavailable: ${error.message}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                val foodIds = snapshot?.get("foodIds")
                recommendationIds = (foodIds as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                renderRecommendations()
            }
    }

    private fun checkAdminRole() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        user.getIdToken(false)
            .addOnSuccessListener { token ->
                if (token.claims["admin"] == true) {
                    findViewById<LinearLayout>(R.id.adminPanel).visibility = View.VISIBLE
                    listenForAdminOrders()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Could not verify admin access: ${it.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun listenForAdminOrders() {
        adminOrderListener = db.collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Admin orders unavailable: ${error.message}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                val list = findViewById<LinearLayout>(R.id.adminOrders)
                list.removeAllViews()
                snapshot?.documents.orEmpty().forEach { order ->
                    val status = order.getString("status") ?: "Unknown"
                    list.addView(TextView(this).apply {
                        text = "Order ${order.id} · ${order.getString("userId") ?: "Unknown user"} · $status"
                        textSize = 15f
                        setPadding(0, 16, 0, 4)
                    })
                    list.addView(MaterialButton(this).apply {
                        text = "Update status"
                        setOnClickListener { chooseOrderStatus(order.id, status) }
                    })
                }
            }
    }

    private fun chooseOrderStatus(orderId: String, currentStatus: String) {
        val statuses = arrayOf("PREPARING", "READY", "COLLECTED", "CANCELLED")
            .filter { it != currentStatus }
            .toTypedArray()
        if (statuses.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Update order status")
            .setItems(statuses) { _, index ->
                db.collection("orders").document(orderId).update("status", statuses[index])
                    .addOnSuccessListener {
                        Toast.makeText(this, "Order status updated", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Could not update order: ${it.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .show()
    }

    private fun placeOrder() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null || cart.lines.isEmpty()) {
            Toast.makeText(this, "Sign in and add at least one item", Toast.LENGTH_SHORT).show()
            return
        }
        if (isPlacingOrder) return
        val items = cart.lines.entries.associate { (food, quantity) -> food.id to quantity }
        val orderId = pendingOrderId ?: db.collection("orders").document().id.also {
            pendingOrderId = it
        }
        isPlacingOrder = true
        render()
        functions.getHttpsCallable("submitOrder")
            .call(mapOf("orderId" to orderId, "items" to items))
            .addOnSuccessListener { result ->
                val response = result.data as? Map<*, *>
                val serverTotal = (response?.get("total") as? Number)?.toInt()
                if (response?.get("orderId") != orderId || serverTotal == null) {
                    isPlacingOrder = false
                    render()
                    Toast.makeText(this, "The server returned an invalid order response", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }
                pendingOrderId = null
                isPlacingOrder = false
                cart.lines.keys.toList().forEach { cart.setQuantity(it, 0) }
                render()
                Toast.makeText(this, "Order placed. Total: ₹$serverTotal", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                isPlacingOrder = false
                render()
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
        findViewById<TextView>(R.id.total).text = "Estimated cart total: ₹${cart.total}"
        findViewById<MaterialButton>(R.id.placeOrder).isEnabled = cart.lines.isNotEmpty() && !isPlacingOrder
        renderRecommendations()
    }

    private fun renderRecommendations() {
        val list = findViewById<LinearLayout>(R.id.recommendationsList)
        list.removeAllViews()
        val recommendedFoods = recommendationIds.mapNotNull { id -> menu.find { it.id == id } }
        if (recommendedFoods.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "No recommendations yet"
                setPadding(0, 8, 0, 8)
            })
            return
        }
        recommendedFoods.forEach { food ->
            list.addView(TextView(this).apply {
                text = "${food.name} · ₹${food.price}"
                textSize = 16f
                setPadding(0, 8, 0, 8)
            })
        }
    }

    private fun button(label: String, food: Food, step: Int) = MaterialButton(this).apply {
        text = label
        isEnabled = !isPlacingOrder && cart.quantity(food) + step in 0..Cart.MAX
        setOnClickListener {
            cart.setQuantity(food, cart.quantity(food) + step)
            render()
        }
    }
}
