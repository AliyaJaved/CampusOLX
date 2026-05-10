package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusolx.adapters.NotificationAdapter
import com.example.campusolx.databinding.ActivityNotificationBinding
import com.example.campusolx.models.AppNotification
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class NotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var notificationAdapter: NotificationAdapter

    private val notifications = mutableListOf<AppNotification>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        setupToolbar()
        setupRecyclerView()
        loadNotifications()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
        binding.tvClearAll.setOnClickListener {
            clearAllNotifications()
        }
    }

    private fun clearAllNotifications() {
        val currentUserId = firebaseAuth.currentUser?.uid ?: return

        firestore.collection("notifications")
            .whereEqualTo("userId", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    return@addOnSuccessListener
                }
                
                Toast.makeText(this, "Clearing notifications...", Toast.LENGTH_SHORT).show()
                
                val batch = firestore.batch()
                for (document in documents) {
                    batch.delete(document.reference)
                }
                batch.commit().addOnSuccessListener {
                    notifications.clear()
                    updateUI()
                    Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show()
                }.addOnFailureListener {
                    Toast.makeText(this, "Failed to clear notifications", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to fetch notifications to clear", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupRecyclerView() {
        notificationAdapter = NotificationAdapter(notifications) { notification ->
            handleNotificationClick(notification)
        }

        binding.rvNotifications.apply {
            layoutManager = LinearLayoutManager(this@NotificationActivity)
            adapter = notificationAdapter
        }
    }

    private fun loadNotifications() {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) {
            updateUI()
            return
        }

        firestore.collection("notifications")
            .whereEqualTo("userId", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                notifications.clear()
                val tempNotifications = mutableListOf<AppNotification>()
                for (document in documents) {
                    try {
                        val notification = document.toObject(AppNotification::class.java).copy(
                            id = document.id
                        )
                        tempNotifications.add(notification)
                    } catch (e: Exception) {
                        // Skip invalid notifications
                    }
                }
                
                // Sort locally to avoid Firestore composite index requirement
                tempNotifications.sortByDescending { it.timestamp }
                notifications.addAll(tempNotifications)

                updateUI()
                markAllAsRead()
            }
            .addOnFailureListener { e ->
                // Show error for debugging
                android.util.Log.e("NotificationActivity", "Load failed: ${e.message}")
                updateUI()
            }
    }

    private fun updateUI() {
        if (notifications.isEmpty()) {
            binding.rvNotifications.visibility = View.GONE
            binding.emptyState.visibility = View.VISIBLE
        } else {
            binding.rvNotifications.visibility = View.VISIBLE
            binding.emptyState.visibility = View.GONE
            notificationAdapter.updateNotifications(notifications)
        }
    }

    private fun handleNotificationClick(notification: AppNotification) {
        markNotificationAsRead(notification)
        
        when (notification.type) {
            "note_upload", "purchase", "rating" -> {
                if (notification.relatedNoteId.isNotEmpty()) {
                    openNoteDetails(notification.relatedNoteId)
                }
            }
        }
    }

    private fun openNoteDetails(noteId: String) {
        firestore.collection("notes")
            .document(noteId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val note = document.toObject(com.example.campusolx.models.Note::class.java)
                    if (note != null) {
                        val noteWithId = note.copy(noteId = document.id)
                        val intent = Intent(this, NoteDetailActivity::class.java)
                        intent.putExtra("note", noteWithId)
                        startActivity(intent)
                    }
                }
            }
            .addOnFailureListener { e ->
                // Silent failure
            }
    }

    private fun markNotificationAsRead(notification: AppNotification) {
        firestore.collection("notifications")
            .document(notification.id)
            .update("isRead", true)
    }

    private fun markAllAsRead() {
        val currentUserId = firebaseAuth.currentUser?.uid ?: return
        
        firestore.collection("notifications")
            .whereEqualTo("userId", currentUserId)
            .whereEqualTo("isRead", false)
            .get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    document.reference.update("isRead", true)
                }
            }
    }

    companion object {
        fun createNotification(
            firestore: FirebaseFirestore,
            userId: String,
            title: String,
            message: String,
            type: String,
            relatedNoteId: String = ""
        ) {
            val notification = AppNotification(
                title = title,
                message = message,
                type = type,
                relatedNoteId = relatedNoteId,
                userId = userId
            )

            firestore.collection("notifications")
                .add(notification)
        }
    }
}
