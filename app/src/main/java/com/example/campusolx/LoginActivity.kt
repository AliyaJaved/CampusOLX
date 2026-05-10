package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    // Track password visibility state
    private var isPasswordVisible = false

    companion object {
        private const val TAG = "LoginActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()



        // Setup password toggle
        setupPasswordToggle()

        // Login button click listener (Email/Password)
        binding.loginBtn.setOnClickListener {
            validateData()
        }



        // Forgot password click listener
        binding.forgotPasswordTv.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        // No account click listener
        binding.noAccountTv.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    /**
     * Setup password visibility toggle
     * Eye OPEN (👁️) → Password VISIBLE (plain text)
     * Eye CLOSED (👁️‍🗨️) → Password HIDDEN (dots)
     */
    private fun setupPasswordToggle() {
        // Set initial state: eye closed, password hidden
        updatePasswordToggleState()

        // Set click listener on the end icon
        binding.passwordTil.setEndIconOnClickListener {
            // Toggle the state
            isPasswordVisible = !isPasswordVisible
            // Update the UI
            updatePasswordToggleState()
        }
    }

    /**
     * Update password field based on visibility state
     */
    private fun updatePasswordToggleState() {
        if (isPasswordVisible) {
            // 👁️ Eye OPEN → Password VISIBLE (plain text)
            binding.passwordEt.transformationMethod = HideReturnsTransformationMethod.getInstance()
        } else {
            // 👁️‍🗨️ Eye CLOSED → Password HIDDEN (dots)
            binding.passwordEt.transformationMethod = PasswordTransformationMethod.getInstance()
        }
        // Move cursor to end
        binding.passwordEt.setSelection(binding.passwordEt.text?.length ?: 0)
    }



    /**
     * Check if user profile exists in Firestore
     * IF exists → MainActivity
     * ELSE → ProfileSetupActivity
     */
    private fun checkUserProfileAndNavigate() {
        val currentUser = firebaseAuth.currentUser
        if (currentUser == null) {
            navigateToMainActivity()
            return
        }

        val userId = currentUser.uid

        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Profile exists, go to MainActivity
                    navigateToMainActivity()
                } else {
                    // Profile doesn't exist, go to ProfileSetup
                    navigateToProfileSetup()
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Error checking user profile", e)
                // On error, go to MainActivity
                navigateToMainActivity()
            }
    }

    /**
     * Navigate to MainActivity
     */
    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    /**
     * Navigate to ProfileSetupActivity
     */
    private fun navigateToProfileSetup() {
        val intent = Intent(this, ProfileSetupActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    // Email and password variables
    private var email = ""
    private var password = ""

    /**
     * Validate email and password input
     */
    private fun validateData() {
        email = binding.emailEt.text.toString().trim()
        password = binding.passwordEt.text.toString().trim()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Invalid email format", Toast.LENGTH_SHORT).show()
        } else if (password.isEmpty()) {
            Toast.makeText(this, "Enter password", Toast.LENGTH_SHORT).show()
        } else {
            loginUserWithEmailPassword()
        }
    }

    /**
     * Login user with Email and Password
     */
    private fun loginUserWithEmailPassword() {
        if (email == "aliya@gmail.com" && password == "aliya123") {
            val prefs = getSharedPreferences("AppPrefs", android.content.Context.MODE_PRIVATE)
            prefs.edit().putBoolean("isAdminLoggedIn", true).apply()
            
            startActivity(Intent(this, AdminDashboardActivity::class.java))
            finish()
            return
        }

        firebaseAuth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                checkUserBanStatusAndNavigate()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Login failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // REMOVED onStart() auto-login - users must manually login now

    private fun checkUserBanStatusAndNavigate() {
        val user = firebaseAuth.currentUser
        if (user != null) {
            FirebaseFirestore.getInstance().collection("Users").document(user.uid).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val isBanned = doc.getBoolean("isBanned") ?: false
                        val suspendedUntil = doc.getLong("suspendedUntil") ?: 0L
                        val currentTime = System.currentTimeMillis()

                        if (isBanned || suspendedUntil > currentTime) {
                            firebaseAuth.signOut()
                            val msg = if (isBanned) "Your account is permanently banned." else "Your account is temporarily suspended."
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(this, "Login Success", Toast.LENGTH_SHORT).show()
                            navigateToMainActivity()
                        }
                    } else {
                        // User document doesn't exist - account was deleted
                        firebaseAuth.signOut()
                        Toast.makeText(this, "Your account has been deleted. Please contact admin.", Toast.LENGTH_LONG).show()
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Login Success", Toast.LENGTH_SHORT).show()
                    navigateToMainActivity()
                }
        } else {
            navigateToMainActivity()
        }
    }
}
