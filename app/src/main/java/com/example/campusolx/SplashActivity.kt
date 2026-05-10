package com.example.campusolx

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivitySplashBinding
import com.google.firebase.auth.FirebaseAuth

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivitySplashBinding.inflate(layoutInflater)
            setContentView(binding.root)

            firebaseAuth = FirebaseAuth.getInstance()

            // 3 seconds delay
            Handler(Looper.getMainLooper()).postDelayed({
                checkUser()
            }, 3000)
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(this, "Splash error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun checkUser() {
        val prefs = getSharedPreferences("AppPrefs", android.content.Context.MODE_PRIVATE)
        val isAdminLoggedIn = prefs.getBoolean("isAdminLoggedIn", false)

        if (isAdminLoggedIn) {
            startActivity(Intent(this, AdminDashboardActivity::class.java))
            finish()
            return
        }

        val firebaseUser = firebaseAuth.currentUser
        if (firebaseUser == null) {
            // Not logged in -> LoginActivity
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        } else {
            // Logged in -> Check Ban System
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("Users").document(firebaseUser.uid).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val isBanned = doc.getBoolean("isBanned") ?: false
                        val suspendedUntil = doc.getLong("suspendedUntil") ?: 0L
                        val currentTime = System.currentTimeMillis()

                        if (isBanned || suspendedUntil > currentTime) {
                            firebaseAuth.signOut()
                            android.widget.Toast.makeText(this@SplashActivity, "Account restricted. Please login.", android.widget.Toast.LENGTH_LONG).show()
                            startActivity(Intent(this@SplashActivity, LoginActivity::class.java))
                        } else {
                            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                        }
                    } else {
                        startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                    }
                    finish()
                }
                .addOnFailureListener {
                    startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                    finish()
                }
        }
    }
}