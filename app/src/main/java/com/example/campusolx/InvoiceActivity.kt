package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityInvoiceBinding
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class InvoiceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInvoiceBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("InvoiceActivity", "InvoiceActivity onCreate called")
        
        try {
            binding = ActivityInvoiceBinding.inflate(layoutInflater)
            setContentView(binding.root)
            Log.d("InvoiceActivity", "Layout binding successful")

            // Get invoice data from intent
            val invoiceId = intent.getStringExtra("invoiceId") ?: ""
            val noteTitle = intent.getStringExtra("noteTitle") ?: ""
            val noteSubject = intent.getStringExtra("noteSubject") ?: ""
            val noteSemester = intent.getStringExtra("noteSemester") ?: ""
            val notePrice = intent.getIntExtra("notePrice", 0)
            val userId = intent.getStringExtra("userId") ?: ""
            val purchaseDate = intent.getLongExtra("purchaseDate", System.currentTimeMillis())

            Log.d("InvoiceActivity", "Received data - Title: $noteTitle, Price: $notePrice")

            setupUI(invoiceId, noteTitle, noteSubject, noteSemester, notePrice, userId, purchaseDate)
            setupClickListeners()
        } catch (e: Exception) {
            Log.e("InvoiceActivity", "Error in onCreate", e)
            Toast.makeText(this, "Error loading invoice: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun setupUI(
        invoiceId: String,
        noteTitle: String,
        noteSubject: String,
        noteSemester: String,
        notePrice: Int,
        userId: String,
        purchaseDate: Long
    ) {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        // Set invoice details
        binding.tvInvoiceId.text = "Invoice ID: $invoiceId"
        binding.tvPurchaseDate.text = "Date: ${SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(purchaseDate))}"
        binding.tvUserId.text = "User ID: $userId"
        binding.tvNoteTitle.text = noteTitle
        binding.tvNoteSubject.text = "Subject: $noteSubject"
        binding.tvNoteSemester.text = "Semester: $noteSemester"
        binding.tvNotePrice.text = "₹$notePrice"
        binding.tvTotalAmount.text = "₹$notePrice"
    }

    private fun setupClickListeners() {
        binding.btnDownloadInvoice.setOnClickListener {
            downloadInvoiceAsPDF()
        }
    }

    private fun downloadInvoiceAsPDF() {
        try {
            // Create invoice content as text file
            val invoiceContent = buildString {
                appendLine("=====================================")
                appendLine("         INVOICE")
                appendLine("=====================================")
                appendLine("Invoice ID: ${binding.tvInvoiceId.text}")
                appendLine("Date: ${binding.tvPurchaseDate.text}")
                appendLine("")
                appendLine("BILL TO:")
                appendLine(binding.tvUserId.text)
                appendLine("")
                appendLine("ITEM DETAILS:")
                appendLine("Title: ${binding.tvNoteTitle.text}")
                appendLine(binding.tvNoteSubject.text)
                appendLine(binding.tvNoteSemester.text)
                appendLine("")
                appendLine("PRICE DETAILS:")
                appendLine("Note Price: ${binding.tvNotePrice.text}")
                appendLine("Total Amount: ${binding.tvTotalAmount.text}")
                appendLine("")
                appendLine("PAYMENT STATUS: PAID")
                appendLine("=====================================")
                appendLine("         Thank You!")
                appendLine("=====================================")
            }

            // Save to Downloads folder
            val fileName = "Invoice_${System.currentTimeMillis()}.txt"
            val downloadsDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
            
            FileOutputStream(downloadsDir).use { output ->
                output.write(invoiceContent.toByteArray())
            }

            Toast.makeText(this, "Invoice downloaded to Downloads folder!", Toast.LENGTH_LONG).show()
            
            // Open the file
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(android.net.Uri.fromFile(downloadsDir), "text/plain")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)

        } catch (e: Exception) {
            Log.e("InvoiceActivity", "Failed to download invoice", e)
            Toast.makeText(this, "Failed to download invoice: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
