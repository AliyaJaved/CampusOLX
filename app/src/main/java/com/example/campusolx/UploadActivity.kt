package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityUploadBinding
import com.example.campusolx.models.Note
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

class UploadActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUploadBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private var isEditMode = false
    private var currentNote: Note? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUploadBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Default fallback array while loading from Firestore
        var semesters = arrayOf("Semester 1", "Semester 2", "Semester 3", "Semester 4", "Semester 5", "Semester 6", "Semester 7", "Semester 8")
        
        isEditMode = intent.getBooleanExtra("editMode", false)
        currentNote = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("note", Note::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("note") as? Note
        }

        firestore.collection("metadata").document("categories").get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.contains("semesters")) {
                    val firestoreSemesters = doc.get("semesters") as? List<String>
                    if (firestoreSemesters != null && firestoreSemesters.isNotEmpty()) {
                        semesters = firestoreSemesters.toTypedArray()
                    }
                }
                
                val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, semesters)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.semesterSpinner.adapter = adapter
                
                if (isEditMode && currentNote != null) {
                    setupEditMode(currentNote!!, semesters)
                }
            }
            .addOnFailureListener {
                val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, semesters)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.semesterSpinner.adapter = adapter
                
                if (isEditMode && currentNote != null) {
                    setupEditMode(currentNote!!, semesters)
                }
            }

        if (!isEditMode) {
            // Check profile completion for new uploads
            checkProfileCompletion()
        }

        binding.backBtn.setOnClickListener { finish() }
        binding.uploadBtn.setOnClickListener {
            if (isEditMode && currentNote != null) {
                updateNote(currentNote!!)
            } else {
                uploadNote()
            }
        }
    }

    private fun setupEditMode(note: Note, semesters: Array<String>) {
        // Change UI for edit mode
        binding.tvTitle.text = "Edit Note"
        binding.uploadBtn.text = "Update Note"

        // Pre-fill fields
        binding.titleEt.setText(note.title)
        binding.subjectEt.setText(note.subject)
        binding.descriptionEt.setText(note.description)
        binding.priceEt.setText(if (note.price == 0) "" else note.price.toString())
        binding.driveLinkEt.setText(note.fileUrl)

        // Set spinner selection
        val semesterIndex = semesters.indexOf(note.semester)
        if (semesterIndex >= 0) {
            binding.semesterSpinner.setSelection(semesterIndex)
        }
    }

    private fun uploadNote() {
        val title = binding.titleEt.text.toString().trim()
        val subject = binding.subjectEt.text.toString().trim()
        val description = binding.descriptionEt.text.toString().trim()
        val semester = binding.semesterSpinner.selectedItem.toString()
        val priceText = binding.priceEt.text.toString().trim()
        val price = if (priceText.isEmpty()) 0 else priceText.toIntOrNull() ?: 0
        val driveLink = binding.driveLinkEt.text.toString().trim()

        if (title.isEmpty()) {
            binding.titleEt.error = "Enter title"
            return
        }
        if (subject.isEmpty()) {
            binding.subjectEt.error = "Enter subject"
            return
        }
        if (driveLink.isEmpty()) {
            binding.driveLinkEt.error = "Enter Google Drive link"
            return
        }

        val currentUser = firebaseAuth.currentUser ?: return

        binding.uploadBtn.isEnabled = false
        binding.uploadBtn.text = "Uploading..."
        binding.progressBar.visibility = View.VISIBLE

        saveNoteToFirestore(title, subject, description, semester, price, driveLink, currentUser.uid)
    }

    private fun updateNote(note: Note) {
        val title = binding.titleEt.text.toString().trim()
        val subject = binding.subjectEt.text.toString().trim()
        val description = binding.descriptionEt.text.toString().trim()
        val semester = binding.semesterSpinner.selectedItem.toString()
        val priceText = binding.priceEt.text.toString().trim()
        val price = if (priceText.isEmpty()) 0 else priceText.toIntOrNull() ?: 0
        val driveLink = binding.driveLinkEt.text.toString().trim()

        if (title.isEmpty()) {
            binding.titleEt.error = "Enter title"
            return
        }
        if (subject.isEmpty()) {
            binding.subjectEt.error = "Enter subject"
            return
        }
        if (driveLink.isEmpty()) {
            binding.driveLinkEt.error = "Enter Google Drive link"
            return
        }

        binding.uploadBtn.isEnabled = false
        binding.uploadBtn.text = "Updating..."
        binding.progressBar.visibility = View.VISIBLE

        val updatedData = hashMapOf(
            "title" to title,
            "subject" to subject,
            "description" to description,
            "semester" to semester,
            "price" to price,
            "fileUrl" to driveLink
        )

        firestore.collection("notes").document(note.noteId)
            .update(updatedData as Map<String, Any>)
            .addOnSuccessListener {
                Toast.makeText(this, "Note updated successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                resetButton()
                Toast.makeText(this, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveNoteToFirestore(title: String, subject: String, description: String, semester: String, price: Int, fileUrl: String, userId: String) {
        firestore.collection("Users").document(userId).get()
            .addOnSuccessListener { document ->
                val sellerName = document.getString("name") ?: "User"
                val branch = document.getString("branch") ?: ""
                val noteId = UUID.randomUUID().toString()

                val noteData = hashMapOf(
                    "noteId" to noteId,
                    "title" to title,
                    "subject" to subject,
                    "description" to description,
                    "semester" to semester,
                    "branch" to branch,
                    "price" to price,
                    "fileUrl" to fileUrl,
                    "userId" to userId,
                    "sellerName" to sellerName,
                    "status" to "approved",
                    "createdAt" to Timestamp.now(),
                    "rating" to 0.0f,
                    "downloadCount" to 0
                )

                firestore.collection("notes").document(noteId).set(noteData)
                    .addOnSuccessListener {
                        createUploadNotifications(noteData)
                        Toast.makeText(this, "Upload Successful", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener {
                        resetButton()
                        Toast.makeText(this, "Upload Failed", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                resetButton()
            }
    }

    private fun resetButton() {
        binding.uploadBtn.isEnabled = true
        binding.uploadBtn.text = if (isEditMode) "Update Note" else "Upload Note"
        binding.progressBar.visibility = View.GONE
    }

    private fun checkProfileCompletion() {
        val currentUser = firebaseAuth.currentUser ?: return
        val userId = currentUser.uid

        firestore.collection("Users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val name = document.getString("name") ?: ""
                    val phone = document.getString("phone") ?: ""
                    val college = document.getString("college") ?: ""
                    val branch = document.getString("branch") ?: ""
                    val semester = document.getString("semester") ?: ""

                    // Check if profile is incomplete
                    if (name.isEmpty() || phone.isEmpty() || college.isEmpty() || branch.isEmpty() || semester.isEmpty()) {
                        showProfileCompleteDialog()
                    }
                } else {
                    // Document doesn't exist - profile not created
                    showProfileCompleteDialog()
                }
            }
            .addOnFailureListener {
                // On error, allow upload but log it
                Log.e("UploadActivity", "Error checking profile", it)
            }
    }

    private fun showProfileCompleteDialog() {
        AlertDialog.Builder(this)
            .setTitle("Complete Your Profile")
            .setMessage("Please complete your profile details (Name, Phone, College, Branch, Semester) before uploading notes.")
            .setCancelable(false)
            .setPositiveButton("Complete Profile") { _, _ ->
                val intent = Intent(this, ProfileSetupActivity::class.java)
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancel") { _, _ ->
                finish()
            }
            .show()
    }

    private fun createUploadNotifications(noteData: Map<String, Any>) {
        val uploaderId = firebaseAuth.currentUser?.uid ?: return
        val noteTitle = noteData["title"] as? String ?: ""
        val noteSubject = noteData["subject"] as? String ?: ""
        val noteSemester = noteData["semester"] as? String ?: ""
        val noteId = noteData["noteId"] as? String ?: ""
        
        // Create a confirmation notification for the uploader
        NotificationActivity.createNotification(
            firestore,
            uploaderId,
            "Note Uploaded Successfully",
            "Your note '$noteTitle' has been uploaded",
            "note_upload",
            noteId
        )
        
        // Get all users except the uploader
        firestore.collection("Users")
            .get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    val userId = document.id
                    if (userId != uploaderId) {
                        val message = "New $noteSubject notes for $noteSemester uploaded!"
                        
                        NotificationActivity.createNotification(
                            firestore,
                            userId,
                            "New Note Uploaded",
                            message,
                            "note_upload",
                            noteId
                        )
                    }
                }
            }
    }
}
