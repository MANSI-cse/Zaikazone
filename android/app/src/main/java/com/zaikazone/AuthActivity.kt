package com.zaikazone

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

class AuthActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private var verificationId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auth)
        if (!FirebaseInitializer.ensureConfigured(this)) {
            findViewById<MaterialButton>(R.id.sendOtp).isEnabled = false
            findViewById<MaterialButton>(R.id.verifyOtp).isEnabled = false
            return
        }
        auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            openMain()
            return
        }

        val phone = findViewById<TextInputEditText>(R.id.phoneNumber)
        val code = findViewById<TextInputEditText>(R.id.otpCode)

        findViewById<MaterialButton>(R.id.sendOtp).setOnClickListener {
            val number = phone.text?.toString()?.trim().orEmpty()
            if (!number.matches(Regex("\\+[1-9][0-9]{7,14}"))) {
                Toast.makeText(this, "Enter phone in international format, for example +15551234567", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val options = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(number)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                        signIn(credential)
                    }
                    override fun onVerificationFailed(error: FirebaseException) {
                        Toast.makeText(this@AuthActivity, "Verification failed: ${error.message}", Toast.LENGTH_LONG).show()
                    }
                    override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                        verificationId = id
                        Toast.makeText(this@AuthActivity, "OTP sent", Toast.LENGTH_SHORT).show()
                    }
                })
                .build()
            PhoneAuthProvider.verifyPhoneNumber(options)
        }

        findViewById<MaterialButton>(R.id.verifyOtp).setOnClickListener {
            val id = verificationId
            val otp = code.text?.toString()?.trim().orEmpty()
            if (id == null || otp.length < 6) {
                Toast.makeText(this, "Send an OTP and enter the code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            signIn(PhoneAuthProvider.getCredential(id, otp))
        }
    }

    private fun signIn(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
            .addOnSuccessListener { openMain() }
            .addOnFailureListener { Toast.makeText(this, "Sign-in failed: ${it.message}", Toast.LENGTH_LONG).show() }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
