package com.example.campusolx

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityPurchaseBinding
import com.example.campusolx.models.Note
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class PurchaseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPurchaseBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var currentNote: Note? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPurchaseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Get note from intent
        currentNote = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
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

        setupUI()
        setupClickListeners()
    }

    private fun setupUI() {
        val note = currentNote!!
        
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.tvTitle.text = note.title
        binding.tvSubject.text = note.subject
        binding.tvSemester.text = note.semester
        binding.tvDescription.text = if (note.description.isEmpty()) "No description available" else note.description
        binding.tvPrice.text = if (note.price == 0) "Free" else "₹${note.price}"
        
        // Load user wallet balance (mock for now)
        loadWalletBalance()
    }

    private fun loadWalletBalance() {
        val currentUser = firebaseAuth.currentUser ?: return
        val userId = currentUser.uid

        firestore.collection("Users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val balance = document.getLong("walletBalance") ?: 0L
                    if (balance == 0L) {
                        // Set default balance for existing users
                        firestore.collection("Users").document(userId)
                            .update("walletBalance", 10000L)
                            .addOnSuccessListener {
                                binding.tvWalletBalance.text = "₹10000"
                            }
                            .addOnFailureListener {
                                binding.tvWalletBalance.text = "₹0"
                            }
                    } else {
                        binding.tvWalletBalance.text = "₹$balance"
                    }
                } else {
                    binding.tvWalletBalance.text = "₹0"
                }
            }
            .addOnFailureListener {
                binding.tvWalletBalance.text = "₹0"
            }
    }

    private fun setupClickListeners() {
        binding.btnBuy.setOnClickListener {
            processPurchase()
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh wallet balance when returning to activity
        loadWalletBalance()
    }

    private fun processPurchase() {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(this, "Please login to purchase", Toast.LENGTH_SHORT).show()
            return
        }

        val note = currentNote!!
        val price = note.price

        // Check if free
        if (price == 0) {
            completePurchase(note, 0)
            return
        }

        // Check wallet balance (mock check - in real app, this would be a proper wallet system)
        firestore.collection("Users").document(currentUserId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val balance = document.getLong("walletBalance") ?: 0L
                    if (balance >= price) {
                        // Deduct from wallet and complete purchase
                        deductFromWallet(currentUserId, price) {
                            // Refresh wallet balance after deduction
                            loadWalletBalance()
                            completePurchase(note, price)
                        }
                    } else {
                        Toast.makeText(this, "Insufficient wallet balance", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "Error loading wallet", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun deductFromWallet(userId: String, amount: Int, onComplete: () -> Unit) {
        firestore.collection("Users").document(userId)
            .update("walletBalance", com.google.firebase.firestore.FieldValue.increment(-amount.toLong()))
            .addOnSuccessListener {
                Log.d("PurchaseActivity", "Wallet balance deducted: ₹$amount")
                // Broadcast balance change
                val intent = Intent("WALLET_BALANCE_CHANGED")
                sendBroadcast(intent)
                onComplete()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to deduct from wallet: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun completePurchase(note: Note, price: Int) {
        val currentUserId = firebaseAuth.currentUser?.uid ?: return

        binding.btnBuy.isEnabled = false
        binding.btnBuy.text = "Processing..."

        // Create purchase record
        val purchaseData = hashMapOf(
            "userId" to currentUserId,
            "noteId" to note.noteId,
            "title" to note.title,
            "subject" to note.subject,
            "semester" to note.semester,
            "price" to price,
            "purchasedAt" to Timestamp.now(),
            "invoiceId" to generateInvoiceId()
        )

        firestore.collection("purchases")
            .add(purchaseData)
            .addOnSuccessListener { purchaseDoc ->
                // Update note purchase count
                firestore.collection("notes").document(note.noteId)
                    .update("downloadCount", com.google.firebase.firestore.FieldValue.increment(1))
                    .addOnSuccessListener {
                        Log.d("PurchaseActivity", "Download count incremented for note: ${note.noteId}")
                    }
                    .addOnFailureListener { e ->
                        Log.e("PurchaseActivity", "Failed to increment download count", e)
                    }

                // Generate and save invoice
                generateInvoice(purchaseDoc.id, note, price, currentUserId) { invoicePath ->
                    binding.btnBuy.isEnabled = true
                    binding.btnBuy.text = "Purchase Successful!"
                    
                    // Create purchase notification for the note uploader
                    createPurchaseNotification(note, currentUserId, price)
                    
                    Toast.makeText(this, "Purchase successful! Invoice saved.", Toast.LENGTH_LONG).show()
                    
                    // Show rating dialog after purchase
                    showRatingDialogAfterPurchase(note)
                    
                    // Show invoice download dialog
                    showInvoiceDownloadDialog(invoicePath, purchaseDoc.id)
                    
                    // Return success to NoteDetailActivity
                    setResult(RESULT_OK)
                }
            }
            .addOnFailureListener { e ->
                binding.btnBuy.isEnabled = true
                binding.btnBuy.text = "Buy Note"
                Toast.makeText(this, "Purchase failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun generateInvoiceId(): String {
        return "INV-${System.currentTimeMillis()}-${(1000..9999).random()}"
    }

    private fun generateInvoice(purchaseId: String, note: Note, price: Int, userId: String, onComplete: (String) -> Unit) {
        val invoiceContent = buildString {
            appendLine("=====================================")
            appendLine("         INVOICE")
            appendLine("=====================================")
            appendLine("Invoice ID: ${generateInvoiceId()}")
            appendLine("Date: ${SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())}")
            appendLine("")
            appendLine("PURCHASED BY:")
            appendLine("User ID: $userId")
            appendLine("")
            appendLine("ITEM DETAILS:")
            appendLine("Title: ${note.title}")
            appendLine("Subject: ${note.subject}")
            appendLine("Semester: ${note.semester}")
            appendLine("Description: ${note.description.take(100)}...")
            appendLine("")
            appendLine("PRICE DETAILS:")
            appendLine("Note Price: ₹$price")
            appendLine("Total Amount: ₹$price")
            appendLine("")
            appendLine("PAYMENT STATUS: PAID")
            appendLine("=====================================")
            appendLine("         Thank You!")
            appendLine("=====================================")
        }

        // Save invoice to app's internal storage
        val fileName = "Invoice_${generateInvoiceId()}.txt"
        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
        
        try {
            FileOutputStream(file).use { output ->
                output.write(invoiceContent.toByteArray())
            }
            onComplete(file.absolutePath)
        } catch (e: Exception) {
            Log.e("PurchaseActivity", "Failed to save invoice", e)
            onComplete("")
        }
    }

    private fun showInvoiceDownloadDialog(invoicePath: String, purchaseId: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Purchase Complete!")
            .setMessage("Your purchase was successful. Would you like to view the invoice?")
            .setPositiveButton("View Invoice") { _, _ ->
                openInvoiceScreen()
                // Don't finish immediately - let user navigate back from invoice
            }
            .setNegativeButton("Done") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun openInvoiceScreen() {
        try {
            Log.d("PurchaseActivity", "Opening invoice screen for note: ${currentNote?.title}")
            val intent = Intent(this, InvoiceActivity::class.java).apply {
                putExtra("invoiceId", generateInvoiceId())
                putExtra("noteTitle", currentNote?.title ?: "")
                putExtra("noteSubject", currentNote?.subject ?: "")
                putExtra("noteSemester", currentNote?.semester ?: "")
                putExtra("notePrice", currentNote?.price ?: 0)
                putExtra("userId", firebaseAuth.currentUser?.uid ?: "")
                putExtra("purchaseDate", System.currentTimeMillis())
            }
            Log.d("PurchaseActivity", "Starting InvoiceActivity with intent")
            startActivity(intent)
        } catch (e: Exception) {
            Log.e("PurchaseActivity", "Error opening invoice screen", e)
            Toast.makeText(this, "Error opening invoice: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun downloadInvoice(invoicePath: String) {
        try {
            val file = File(invoicePath)
            if (file.exists()) {
                // Share the file instead of downloading to Downloads
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, android.net.Uri.fromFile(file))
                    putExtra(Intent.EXTRA_SUBJECT, "Invoice - ${file.name}")
                    putExtra(Intent.EXTRA_TEXT, "Your purchase invoice from CampusOLX")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Share Invoice"))
                Toast.makeText(this, "Invoice ready to share/save", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Invoice file not found", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("PurchaseActivity", "Failed to share invoice", e)
            Toast.makeText(this, "Failed to share invoice: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createPurchaseNotification(note: Note, buyerId: String, price: Int) {
        // Get buyer details
        firestore.collection("Users").document(buyerId).get()
            .addOnSuccessListener { buyerDoc ->
                val buyerName = buyerDoc.getString("name") ?: "Someone"
                val message = if (price > 0) {
                    "$buyerName purchased your note '${note.title}' for ₹$price"
                } else {
                    "$buyerName downloaded your free note '${note.title}'"
                }
                
                NotificationActivity.createNotification(
                    firestore,
                    note.userId,
                    "Note Sold!",
                    message,
                    "purchase",
                    note.noteId
                )
            }
    }

    private fun showRatingDialogAfterPurchase(note: Note) {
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
            .whereEqualTo("noteId", note.noteId)
            .whereEqualTo("userId", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                val ratingData = hashMapOf(
                    "noteId" to note.noteId,
                    "userId" to currentUserId,
                    "rating" to rating,
                    "review" to review,
                    "ratedAt" to Timestamp.now()
                )

                if (documents.isEmpty) {
                    // Add new rating
                    firestore.collection("ratings")
                        .add(ratingData)
                        .addOnSuccessListener {
                            updateNoteRating(note.noteId)
                            createRatingNotification(note, currentUserId, rating)
                            Toast.makeText(this, "Thank you for rating!", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Log.e("PurchaseActivity", "Failed to submit rating", e)
                        }
                } else {
                    // Update existing rating
                    val ratingDoc = documents.documents[0]
                    ratingDoc.reference.update("rating", rating, "review", review)
                        .addOnSuccessListener {
                            updateNoteRating(note.noteId)
                            createRatingNotification(note, currentUserId, rating)
                            Toast.makeText(this, "Rating updated!", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Log.e("PurchaseActivity", "Failed to update rating", e)
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.e("PurchaseActivity", "Failed to check existing rating", e)
            }
    }

    private fun createRatingNotification(note: Note, raterId: String, rating: Int) {
        // Get rater details
        firestore.collection("Users").document(raterId).get()
            .addOnSuccessListener { raterDoc ->
                val raterName = raterDoc.getString("name") ?: "Someone"
                val stars = "⭐".repeat(rating)
                val message = "$raterName rated your note '${note.title}' $stars"
                
                NotificationActivity.createNotification(
                    firestore,
                    note.userId,
                    "New Rating! $stars",
                    message,
                    "rating",
                    note.noteId
                )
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
                            Log.d("PurchaseActivity", "Note rating updated: $averageRating")
                            // Refresh MainActivity to show updated rating
                            val intent = Intent("REFRESH_NOTES")
                            sendBroadcast(intent)
                        }
                        .addOnFailureListener { e ->
                            Log.e("PurchaseActivity", "Failed to update note rating", e)
                        }
                }
            }
    }
}
