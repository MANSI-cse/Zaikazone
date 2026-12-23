package com.zaikazone

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val openMenu = Runnable {
        startActivity(Intent(this, MainActivity::class.java))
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
