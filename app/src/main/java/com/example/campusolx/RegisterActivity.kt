package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        // Register button click listener
        binding.registerBtn.setOnClickListener {
            validateData()
        }

        // Already have account click listener
        binding.alreadyHaveAccountTv.setOnClickListener {
            onBackPressed()
        }
    }

    private var fullName = ""
    private var email = ""
    private var phone = ""
    private var password = ""

    private fun validateData() {
        fullName = binding.nameEt.text.toString().trim()
        email = binding.emailEt.text.toString().trim()
        phone = binding.phoneEt.text.toString().trim()
        password = binding.passwordEt.text.toString().trim()

        when {
            fullName.isEmpty() -> {
                Toast.makeText(this, "Enter full name", Toast.LENGTH_SHORT).show()
            }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                Toast.makeText(this, "Invalid email format", Toast.LENGTH_SHORT).show()
            }
            phone.isEmpty() || phone.length != 10 -> {
                Toast.makeText(this, "Enter valid 10-digit mobile number", Toast.LENGTH_SHORT).show()
            }
            password.isEmpty() -> {
                Toast.makeText(this, "Enter password", Toast.LENGTH_SHORT).show()
            }
            password.length < 6 -> {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            }
            else -> {
                registerUser()
            }
        }
    }

    private fun registerUser() {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                Toast.makeText(this, "Registered Successfully", Toast.LENGTH_SHORT).show()
                // Go to Profile Setup
                val intent = Intent(this, ProfileSetupActivity::class.java)
                intent.putExtra("name", fullName)
                intent.putExtra("email", email)
                intent.putExtra("phone", phone)
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Registration failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
