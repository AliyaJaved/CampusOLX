package com.example.campusolx

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class AdminAnnouncementsActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var etTitle: EditText
    private lateinit var etMessage: EditText
    private lateinit var btnSend: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_announcements)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        firestore = FirebaseFirestore.getInstance()
        etTitle = findViewById(R.id.etTitle)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)

        btnSend.setOnClickListener {
            sendGlobalAnnouncement()
        }
    }

    private fun sendGlobalAnnouncement() {
        val title = etTitle.text.toString().trim()
        val message = etMessage.text.toString().trim()

        if (title.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "Please enter title and message", Toast.LENGTH_SHORT).show()
            return
        }

        btnSend.isEnabled = false
        btnSend.text = "Sending..."

        firestore.collection("Users").get()
            .addOnSuccessListener { snapshot ->
                for (doc in snapshot) {
                    val userId = doc.id
                    NotificationActivity.createNotification(
                        firestore,
                        userId,
                        title,
                        message,
                        "announcement",
                        "global"
                    )
                }
                
                Toast.makeText(this, "Announcement broadcasted to ${snapshot.size()} users!", Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener {
                btnSend.isEnabled = true
                btnSend.text = "Broadcast to All Users"
                Toast.makeText(this, "Failed to broadcast", Toast.LENGTH_SHORT).show()
            }
    }
}
