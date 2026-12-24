package com.zaikazone

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val openMenu = Runnable {
        val configured = FirebaseInitializer.ensureConfigured(this)
        val destination = if (configured && FirebaseAuth.getInstance().currentUser != null)
            MainActivity::class.java else AuthActivity::class.java
        startActivity(Intent(this, destination))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text = "ZaikaZone"
            textSize = 34f
            gravity = Gravity.CENTER
        })
    }

    override fun onStart() { super.onStart(); handler.postDelayed(openMenu, 800) }
    override fun onStop() { handler.removeCallbacks(openMenu); super.onStop() }
}
