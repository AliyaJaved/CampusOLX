package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusolx.adapters.NotesAdapter
import com.example.campusolx.databinding.ActivityMyPurchasesBinding
import com.example.campusolx.models.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyPurchasesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyPurchasesBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var notesAdapter: NotesAdapter

    private val purchasedNotes = mutableListOf<Note>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyPurchasesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        setupRecyclerView()
        setupClickListeners()
        fetchPurchasedNotes()
    }

    private fun setupRecyclerView() {
        notesAdapter = NotesAdapter(
            purchasedNotes,
            isHorizontal = false,
            onNoteClick = { note ->
                val intent = Intent(this, NoteDetailActivity::class.java)
                intent.putExtra("note", note)
                startActivity(intent)
            },
            onWishlistClick = { note ->
                // Toggle wishlist status
                val newWishlistState = !note.isWishlisted
                firestore.collection("notes").document(note.noteId)
                    .update("isWishlisted", newWishlistState)
                    .addOnSuccessListener {
                        note.isWishlisted = newWishlistState
                        notesAdapter.notifyDataSetChanged()
                        val msg = if (newWishlistState) "Added to wishlist" else "Removed from wishlist"
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to update wishlist", Toast.LENGTH_SHORT).show()
                    }
            },
            onViewPdfClick = { note ->
                val intent = Intent(this, PdfViewerActivity::class.java)
                intent.putExtra("pdfUrl", note.fileUrl)
                intent.putExtra("title", note.title)
                startActivity(intent)
            }
        )
        binding.rvPurchases.layoutManager = LinearLayoutManager(this)
        binding.rvPurchases.adapter = notesAdapter
    }

    private fun setupClickListeners() {
        binding.backBtn.setOnClickListener { finish() }
        binding.btnBrowseNotes.setOnClickListener {
            finish() // Go back to home
        }
    }

    private fun fetchPurchasedNotes() {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE

        // Step 1: Fetch purchase records for current user
        firestore.collection("purchases")
            .whereEqualTo("userId", currentUserId)
            .get()
            .addOnSuccessListener { purchaseDocs ->
                if (purchaseDocs.isEmpty) {
                    processPurchasedNotes(emptyList())
                    return@addOnSuccessListener
                }

                val purchasedNoteIds = purchaseDocs.documents.mapNotNull { 
                    if (it.getString("status") != "refunded") it.getString("noteId") else null 
                }.distinct()
                if (purchasedNoteIds.isEmpty()) {
                    processPurchasedNotes(emptyList())
                    return@addOnSuccessListener
                }

                // Step 2: Fetch all notes and filter locally 
                // Alternatively, we could fetch each note individually but this guarantees no index limits are hit
                firestore.collection("notes")
                    .get()
                    .addOnSuccessListener { notesDocs ->
                        val allNotes = mutableListOf<Note>()
                        for (doc in notesDocs) {
                            val note = doc.toObject(Note::class.java)
                            allNotes.add(note)
                        }

                        val result = allNotes.filter { purchasedNoteIds.contains(it.noteId) }
                        processPurchasedNotes(result)
                    }
                    .addOnFailureListener { e ->
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this, "Failed to load notes: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to load purchases: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun processPurchasedNotes(notes: List<Note>) {
        binding.progressBar.visibility = View.GONE
        purchasedNotes.clear()
        purchasedNotes.addAll(notes)

        // Update count
        binding.tvPurchaseCount.text = purchasedNotes.size.toString()

        // Show empty state if no items
        if (purchasedNotes.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvPurchases.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvPurchases.visibility = View.VISIBLE
            notesAdapter.notifyDataSetChanged()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::notesAdapter.isInitialized) {
            fetchPurchasedNotes()
        }
    }
}
