package com.example.campusolx

import android.Manifest
import android.app.DownloadManager
import android.app.ProgressDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.campusolx.databinding.ActivityNoteDetailBinding
import com.example.campusolx.models.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class NoteDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityNoteDetailBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private var currentNote: Note? = null
    private var downloadId: Long = -1
    private var downloadReceiver: BroadcastReceiver? = null
    private var isPurchased = false
    private var isLoadingPurchase = true
    private var hasRated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityNoteDetailBinding.inflate(layoutInflater)
            setContentView(binding.root)

            firebaseAuth = FirebaseAuth.getInstance()
            firestore = FirebaseFirestore.getInstance()

            // Get the Note object from intent using modern API for Android 13+
            currentNote = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra("note", Note::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra("note")
            }

            if (currentNote == null) {
                Toast.makeText(this, "Error: Note data not found", Toast.LENGTH_LONG).show()
                finish()
                return
            }

            val note = currentNote!!
            Log.d("NoteDetailActivity", "Note received: ${note.title}")

            setupUI(note)
            checkPurchaseStatus(note)
            setupClickListeners(note)

            // Setup download receiver with correct flags for Android 14+
            setupDownloadReceiver()
            
        } catch (e: Exception) {
            Log.e("NoteDetailActivity", "Error in onCreate", e)
            Toast.makeText(this, "Failed to open details: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun checkPurchaseStatus(note: Note) {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) {
            isLoadingPurchase = false
            updateBuyDownloadButtons(note)
            return
        }

        // Check if user owns the note (seller) or if note is free
        if (currentUserId == note.userId || currentUserId == note.sellerId || note.price == 0) {
            isPurchased = true
            isLoadingPurchase = false
            updateBuyDownloadButtons(note)
            return
        }

        // Check in purchases collection
        firestore.collection("purchases")
            .whereEqualTo("userId", currentUserId)
            .whereEqualTo("noteId", note.noteId)
            .get()
            .addOnSuccessListener { documents ->
                var hasValidPurchase = false
                for (doc in documents) {
                    val status = doc.getString("status")
                    if (status != "refunded") {
                        hasValidPurchase = true
                        break
                    }
                }
                isPurchased = hasValidPurchase
                isLoadingPurchase = false
                updateBuyDownloadButtons(note)
            }
            .addOnFailureListener { e ->
                Log.e("NoteDetailActivity", "Error checking purchase", e)
                isLoadingPurchase = false
                updateBuyDownloadButtons(note)
            }
    }

    private fun updateBuyDownloadButtons(note: Note) {
        // Hide both initially while loading
        if (isLoadingPurchase) {
            binding.btnBuy.visibility = View.GONE
            binding.btnDownload.visibility = View.GONE
            return
        }

        val isOwner = firebaseAuth.currentUser?.uid?.let { 
            it == note.userId || it == note.sellerId 
        } ?: false

        if (isPurchased || isOwner || note.price == 0) {
            // Show download, hide buy
            binding.btnBuy.visibility = View.GONE
            binding.btnDownload.visibility = View.VISIBLE
        } else {
            // Show buy, hide download
            binding.btnBuy.visibility = View.VISIBLE
            binding.btnDownload.visibility = View.GONE
        }
    }

    private fun purchaseNote(note: Note) {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(this, "Please login to purchase", Toast.LENGTH_SHORT).show()
            return
        }

        val progressDialog = ProgressDialog(this).apply {
            setMessage("Processing purchase...")
            setCancelable(false)
            show()
        }

        val purchaseData = hashMapOf(
            "userId" to currentUserId,
            "noteId" to note.noteId,
            "title" to note.title,
            "price" to note.price,
            "purchasedAt" to com.google.firebase.Timestamp.now()
        )

        firestore.collection("purchases")
            .add(purchaseData)
            .addOnSuccessListener {
                progressDialog.dismiss()
                isPurchased = true
                updateBuyDownloadButtons(note)
                Toast.makeText(this, "Purchase successful! You can now download.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Purchase failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupDownloadReceiver() {
        downloadReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                if (id == downloadId && id != -1L) {
                    Toast.makeText(this@NoteDetailActivity, "Download completed!", Toast.LENGTH_SHORT).show()
                    // Show rating dialog after download only for free notes (price = 0)
                    currentNote?.let { note ->
                        if (note.price == 0) {
                            showRatingDialog(note)
                        }
                    }
                }
            }
        }
        
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // For system broadcasts like DownloadManager, RECEIVER_EXPORTED is required on API 34+
                registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(downloadReceiver, filter)
            }
        } catch (e: Exception) {
            Log.e("NoteDetailActivity", "Error registering receiver", e)
        }
    }

    private fun setupUI(note: Note) {
        binding.tvTitle.text = note.title
        binding.tvSellerName.text = note.sellerName
        binding.tvDegreeSem.text = "${note.branch} • ${note.semester}"
        binding.tvPrice.text = if (note.price == 0) "Free" else "₹${note.price}"
        binding.tvNoteTitle.text = note.title
        binding.tvNoteSubject.text = "${note.subject} • ${note.semester}"
        binding.tvDescription.text = note.description.ifEmpty { "No description available" }
        binding.tvRating.text = "⭐ ${note.rating}"

        val currentUserId = firebaseAuth.currentUser?.uid
        val isOwner = currentUserId != null && (currentUserId == note.userId || currentUserId == note.sellerId)

        binding.btnEdit.visibility = if (isOwner) View.VISIBLE else View.GONE
        binding.btnDelete.visibility = if (isOwner) View.VISIBLE else View.GONE
    }

    private fun setupClickListeners(note: Note) {
        binding.backBtn.setOnClickListener { finish() }

        binding.btnBuy.setOnClickListener {
            openPurchaseScreen(note)
        }

        binding.btnDownload.setOnClickListener {
            checkPermissionAndDownload(note)
        }

        binding.btnViewPdf.setOnClickListener {
            val intent = Intent(this, PdfViewerActivity::class.java)
            intent.putExtra("pdfUrl", note.fileUrl)
            intent.putExtra("title", note.title)
            startActivity(intent)
        }

        binding.btnEdit.setOnClickListener {
            openEditNote(note)
        }

        binding.btnDelete.setOnClickListener {
            showDeleteConfirmation(note)
        }
    }

    private fun isOwner(note: Note): Boolean {
        val currentUserId = firebaseAuth.currentUser?.uid
        return currentUserId != null && (currentUserId == note.userId || currentUserId == note.sellerId)
    }

    private fun openPurchaseScreen(note: Note) {
        val intent = Intent(this, PurchaseActivity::class.java)
        intent.putExtra("note", note)
        startActivityForResult(intent, PURCHASE_REQUEST_CODE)
    }

    private fun showRatingDialog(note: Note) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_rating, null)
        val ratingBar = dialogView.findViewById<android.widget.RatingBar>(R.id.ratingBar)
        val tvNoteTitle = dialogView.findViewById<android.widget.TextView>(R.id.tvNoteTitle)
        val tvRatingText = dialogView.findViewById<android.widget.TextView>(R.id.tvRatingText)
        val etReview = dialogView.findViewById<android.widget.EditText>(R.id.etReview)
        val btnSkip = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSkip)
        val btnSubmit = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSubmit)

        tvNoteTitle.text = note.title

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        ratingBar.setOnRatingBarChangeListener { _, rating, _ ->
            when (rating) {
                1f -> tvRatingText.text = "Poor"
                2f -> tvRatingText.text = "Fair"
                3f -> tvRatingText.text = "Good"
                4f -> tvRatingText.text = "Very Good"
                5f -> tvRatingText.text = "Excellent"
                else -> tvRatingText.text = "Select rating"
            }
        }

        btnSkip.setOnClickListener {
            dialog.dismiss()
        }

        btnSubmit.setOnClickListener {
            val rating = ratingBar.rating.toInt()
            if (rating > 0) {
                submitRating(note, rating, etReview.text.toString().trim())
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Please select a rating", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun submitRating(note: Note, rating: Int, review: String) {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) return

        // Check if user already rated
        firestore.collection("ratings")
            .whereEqualTo("userId", currentUserId)
            .whereEqualTo("noteId", note.noteId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    // New rating
                    val ratingData = hashMapOf(
                        "userId" to currentUserId,
                        "noteId" to note.noteId,
                        "rating" to rating,
                        "review" to review,
                        "ratedAt" to com.google.firebase.Timestamp.now()
                    )

                    firestore.collection("ratings")
                        .add(ratingData)
                        .addOnSuccessListener {
                            updateNoteRating(note.noteId)
                            hasRated = true
                            Toast.makeText(this, "Thank you for rating!", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Log.e("NoteDetailActivity", "Failed to submit rating", e)
                            Toast.makeText(this, "Failed to submit rating", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    // Update existing rating
                    val ratingDoc = documents.documents[0]
                    ratingDoc.reference.update("rating", rating, "review", review)
                        .addOnSuccessListener {
                            updateNoteRating(note.noteId)
                            Toast.makeText(this, "Rating updated!", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Log.e("NoteDetailActivity", "Failed to update rating", e)
                            Toast.makeText(this, "Failed to update rating", Toast.LENGTH_SHORT).show()
                        }
                }
            }
    }

    private fun updateNoteRating(noteId: String) {
        firestore.collection("ratings")
            .whereEqualTo("noteId", noteId)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val totalRating = documents.sumOf { it.getLong("rating") ?: 0L }
                    val averageRating = totalRating.toFloat() / documents.size()
                    
                    firestore.collection("notes").document(noteId)
                        .update("rating", averageRating)
                        .addOnSuccessListener {
                            Log.d("NoteDetailActivity", "Note rating updated: $averageRating")
                            // Refresh MainActivity to show updated rating
                            val intent = Intent("REFRESH_NOTES")
                            sendBroadcast(intent)
                        }
                        .addOnFailureListener { e ->
                            Log.e("NoteDetailActivity", "Failed to update note rating", e)
                        }
                }
            }
    }

    companion object {
        private const val STORAGE_PERMISSION_CODE = 100
        private const val PURCHASE_REQUEST_CODE = 101
    }

    private fun checkPermissionAndDownload(note: Note) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            downloadPdf(note)
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED) {
                downloadPdf(note)
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    STORAGE_PERMISSION_CODE
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                currentNote?.let { downloadPdf(it) }
            } else {
                Toast.makeText(this, "Permission required to download", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun downloadPdf(note: Note) {
        val fileUrl = note.fileUrl
        if (fileUrl.isEmpty()) {
            Toast.makeText(this, "No file URL available", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val downloadUrl = if (fileUrl.contains("drive.google.com/file/d/")) {
                val fileId = fileUrl.substringAfter("/d/").substringBefore("/").substringBefore("?")
                "https://drive.google.com/uc?export=download&id=$fileId"
            } else {
                fileUrl
            }

            // Increment download count in Firestore
            firestore.collection("notes").document(note.noteId)
                .update("downloadCount", com.google.firebase.firestore.FieldValue.increment(1))
                .addOnSuccessListener {
                    Log.d("NoteDetailActivity", "Download count incremented for note: ${note.noteId}")
                }
                .addOnFailureListener { e ->
                    Log.e("NoteDetailActivity", "Failed to increment download count", e)
                }

            val request = DownloadManager.Request(Uri.parse(downloadUrl))
                .setTitle("${note.title}.pdf")
                .setDescription("Downloading from CampusOLX")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "${note.title}.pdf")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadId = downloadManager.enqueue(request)

            Toast.makeText(this, "Download started...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("NoteDetailActivity", "Download failed", e)
            Toast.makeText(this, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openEditNote(note: Note) {
        val intent = Intent(this, UploadActivity::class.java)
        intent.putExtra("editMode", true)
        intent.putExtra("note", note)
        startActivity(intent)
    }

    private fun showDeleteConfirmation(note: Note) {
        AlertDialog.Builder(this)
            .setTitle("Delete Note")
            .setMessage("Are you sure you want to delete \"${note.title}\"?")
            .setPositiveButton("Delete") { _, _ -> deleteNote(note) }
            .setNegativeButton("Cancel", null)
            .setIcon(R.drawable.ic_delete)
            .show()
    }

    private fun deleteNote(note: Note) {
        val progressDialog = ProgressDialog(this).apply {
            setMessage("Deleting...")
            setCancelable(false)
            show()
        }

        firestore.collection("notes").document(note.noteId)
            .delete()
            .addOnSuccessListener {
                progressDialog.dismiss()
                Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onResume() {
        super.onResume()
        // Refresh purchase status when returning to the activity
        currentNote?.let { note ->
            checkPurchaseStatus(note)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PURCHASE_REQUEST_CODE && resultCode == RESULT_OK) {
            // Purchase was successful, refresh purchase status
            currentNote?.let { note ->
                isPurchased = true
                updateBuyDownloadButtons(note)
                Toast.makeText(this, "Purchase successful! You can now download the note.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        downloadReceiver?.let { receiver ->
            try {
                unregisterReceiver(receiver)
            } catch (e: Exception) {
                Log.e("NoteDetailActivity", "Error unregistering receiver", e)
            }
        }
    }
}
