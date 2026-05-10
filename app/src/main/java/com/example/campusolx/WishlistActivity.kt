package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusolx.adapters.WishlistAdapter
import com.example.campusolx.databinding.ActivityWishlistBinding
import com.example.campusolx.models.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class WishlistActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWishlistBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var wishlistAdapter: WishlistAdapter

    private val wishlistNotes = mutableListOf<Note>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWishlistBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        setupRecyclerView()
        setupClickListeners()
        fetchWishlistNotes()
    }

    private fun setupRecyclerView() {
        wishlistAdapter = WishlistAdapter(
            wishlistNotes,
            onNoteClick = { note ->
                val intent = Intent(this, NoteDetailActivity::class.java)
                intent.putExtra("note", note)
                startActivity(intent)
            },
            onDeleteClick = { note ->
                removeFromWishlist(note)
            },
            onViewPdfClick = { note ->
                val intent = Intent(this, PdfViewerActivity::class.java)
                intent.putExtra("pdfUrl", note.fileUrl)
                intent.putExtra("title", note.title)
                startActivity(intent)
            }
        )
        binding.rvWishlist.layoutManager = LinearLayoutManager(this)
        binding.rvWishlist.adapter = wishlistAdapter
    }

    private fun setupClickListeners() {
        binding.backBtn.setOnClickListener { finish() }
        binding.btnBrowseNotes.setOnClickListener {
            finish() // Go back to home
        }
    }

    private fun fetchWishlistNotes() {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE

        // For now, fetch all notes with isWishlisted = true
        // In a real app, you'd have a separate wishlist collection
        firestore.collection("notes")
            .whereEqualTo("isWishlisted", true)
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = View.GONE
                wishlistNotes.clear()

                for (doc in documents) {
                    val note = doc.toObject(Note::class.java)
                    wishlistNotes.add(note)
                }

                // Update count
                binding.tvWishlistCount.text = wishlistNotes.size.toString()

                // Show empty state if no items
                if (wishlistNotes.isEmpty()) {
                    binding.emptyState.visibility = View.VISIBLE
                    binding.rvWishlist.visibility = View.GONE
                } else {
                    binding.emptyState.visibility = View.GONE
                    binding.rvWishlist.visibility = View.VISIBLE
                    wishlistAdapter.notifyDataSetChanged()
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to load wishlist: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun removeFromWishlist(note: Note) {
        firestore.collection("notes").document(note.noteId)
            .update("isWishlisted", false)
            .addOnSuccessListener {
                wishlistAdapter.removeNote(note)
                binding.tvWishlistCount.text = wishlistNotes.size.toString()
                Toast.makeText(this, "Removed from wishlist", Toast.LENGTH_SHORT).show()

                // Show empty state if no items left
                if (wishlistNotes.isEmpty()) {
                    binding.emptyState.visibility = View.VISIBLE
                    binding.rvWishlist.visibility = View.GONE
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onResume() {
        super.onResume()
        // Refresh wishlist when returning
        if (::wishlistAdapter.isInitialized) {
            fetchWishlistNotes()
        }
    }
}
