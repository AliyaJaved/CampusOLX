package com.example.campusolx

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityForgotPasswordBinding
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private var resetCode: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        // Handle the link if the app was opened from the email
        handleIntent(intent)

        binding.sendBtn.setOnClickListener {
            validateEmail()
        }

        binding.resetBtn.setOnClickListener {
            validateNewPassword()
        }

        // Back to Login click listener
        binding.backToLoginTv.setOnClickListener {
            onBackPressed()
        }
    }

    private fun handleIntent(intent: android.content.Intent?) {
        val data = intent?.data
        if (data != null && data.getQueryParameter("mode") == "resetPassword") {
            resetCode = data.getQueryParameter("oobCode")
            if (resetCode != null) {
                // Automatically show Step 2 (New Password fields)
                binding.step1Layout.visibility = View.GONE
                binding.step2Layout.visibility = View.VISIBLE
                binding.codeEt.setText(resetCode)
                binding.codeEt.isEnabled = false // User doesn't need to touch this
                Toast.makeText(this, "Link verified! Set your new password.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun validateEmail() {
        val email = binding.emailEt.text.toString().trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Invalid email format", Toast.LENGTH_SHORT).show()
        } else {
            sendResetLink(email)
        }
    }

    private fun sendResetLink(email: String) {
        firebaseAuth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                Toast.makeText(this, "Reset link sent! Check your email and click the link.", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun validateNewPassword() {
        val newPassword = binding.newPasswordEt.text.toString().trim()
        val confirmPassword = binding.confirmPasswordEt.text.toString().trim()
        val code = binding.codeEt.text.toString().trim()

        if (code.isEmpty()) {
            Toast.makeText(this, "Reset code is missing", Toast.LENGTH_SHORT).show()
        } else if (newPassword.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
        } else if (newPassword != confirmPassword) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
        } else {
            updatePassword(code, newPassword)
        }
    }

    private fun updatePassword(code: String, newPassword: String) {
        firebaseAuth.confirmPasswordReset(code, newPassword)
            .addOnSuccessListener {
                Toast.makeText(this, "Password updated! You can now log in.", Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}