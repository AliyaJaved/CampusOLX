package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore

    private lateinit var tvTotalUsers: TextView
    private lateinit var tvTotalNotes: TextView
    private lateinit var tvTotalDownloads: TextView
    private lateinit var cardManageUsers: View
    private lateinit var cardManageNotes: View
    private lateinit var cardReports: View
    private lateinit var cardCategories: View
    private lateinit var cardPayments: View
    private lateinit var cardAnnouncements: View
    private lateinit var cardAnalytics: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        firestore = FirebaseFirestore.getInstance()

        tvTotalUsers = findViewById(R.id.tvTotalUsers)
        tvTotalNotes = findViewById(R.id.tvTotalNotes)
        tvTotalDownloads = findViewById(R.id.tvTotalDownloads)
        
        cardManageUsers = findViewById(R.id.cardManageUsers)
        cardManageNotes = findViewById(R.id.cardManageNotes)
        cardReports = findViewById(R.id.cardReports)
        cardCategories = findViewById(R.id.cardCategories)
        cardPayments = findViewById(R.id.cardPayments)
        cardAnnouncements = findViewById(R.id.cardAnnouncements)
        cardAnalytics = findViewById(R.id.cardAnalytics)
        
        val btnLogout = findViewById<ImageView>(R.id.btnLogout)

        btnLogout.setOnClickListener {
            val prefs = getSharedPreferences("AppPrefs", android.content.Context.MODE_PRIVATE)
            prefs.edit().putBoolean("isAdminLoggedIn", false).apply()
            
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        cardManageUsers.setOnClickListener {
            startActivity(Intent(this, AdminUsersActivity::class.java))
        }

        cardManageNotes.setOnClickListener {
            startActivity(Intent(this, AdminNotesActivity::class.java))
        }
        
        cardReports.setOnClickListener {
            startActivity(Intent(this, AdminReportsActivity::class.java))
        }
        
        cardCategories.setOnClickListener {
            startActivity(Intent(this, AdminCategoriesActivity::class.java))
        }
        
        cardPayments.setOnClickListener {
            startActivity(Intent(this, AdminPaymentsActivity::class.java))
        }
        
        cardAnnouncements.setOnClickListener {
            startActivity(Intent(this, AdminAnnouncementsActivity::class.java))
        }
        
        cardAnalytics.setOnClickListener {
            startActivity(Intent(this, AdminAnalyticsActivity::class.java))
        }

        loadDashboardStats()
    }

    private fun loadDashboardStats() {
        // Load Users
        firestore.collection("Users").addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            if (snapshot != null) {
                tvTotalUsers.text = snapshot.size().toString()
            }
        }

        // Load Notes
        firestore.collection("notes").addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            if (snapshot != null) {
                tvTotalNotes.text = snapshot.size().toString()

                var downloads = 0
                for (doc in snapshot) {
                    val count = doc.getLong("downloadCount") ?: 0L
                    downloads += count.toInt()
                }
                tvTotalDownloads.text = downloads.toString()
            }
        }
    }
}
