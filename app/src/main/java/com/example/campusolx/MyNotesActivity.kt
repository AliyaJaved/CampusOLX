package com.example.campusolx

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusolx.adapters.NotesAdapter
import com.example.campusolx.databinding.ActivityMyNotesBinding
import com.example.campusolx.models.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyNotesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyNotesBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var notesAdapter: NotesAdapter

    private val myNotes = mutableListOf<Note>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyNotesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        setupRecyclerView()
        setupClickListeners()
        fetchMyNotes()
    }

    private fun setupRecyclerView() {
        notesAdapter = NotesAdapter(
            myNotes,
            isHorizontal = false,
            onNoteClick = { note ->
                val intent = Intent(this, NoteDetailActivity::class.java)
                intent.putExtra("note", note)
                startActivity(intent)
            },
            onWishlistClick = { note ->
                Toast.makeText(this, "${note.title} added to wishlist", Toast.LENGTH_SHORT).show()
            },
            onViewPdfClick = { note ->
                val intent = Intent(this, PdfViewerActivity::class.java)
                intent.putExtra("pdfUrl", note.fileUrl)
                intent.putExtra("title", note.title)
                startActivity(intent)
            }
        )
        binding.rvMyNotes.layoutManager = LinearLayoutManager(this)
        binding.rvMyNotes.adapter = notesAdapter
    }

    private fun setupClickListeners() {
        binding.backBtn.setOnClickListener { finish() }
        binding.btnUploadNow.setOnClickListener {
            startActivity(Intent(this, UploadActivity::class.java))
        }
    }

    private fun fetchMyNotes() {
        val currentUserId = firebaseAuth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.emptyState.visibility = View.GONE

        firestore.collection("notes")
            .whereEqualTo("userId", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                binding.progressBar.visibility = View.GONE
                myNotes.clear()

                var totalDownloads = 0

                for (doc in documents) {
                    val note = doc.toObject(Note::class.java)
                    myNotes.add(note)
                    totalDownloads += note.downloadCount
                }

                // Sort by createdAt locally (descending)
                myNotes.sortByDescending { it.createdAt?.toDate()?.time ?: 0L }

                // Update stats
                binding.tvNotesCount.text = myNotes.size.toString()
                binding.tvTotalDownloads.text = totalDownloads.toString()

                // Show empty state if no notes
                if (myNotes.isEmpty()) {
                    binding.emptyState.visibility = View.VISIBLE
                    binding.rvMyNotes.visibility = View.GONE
                } else {
                    binding.emptyState.visibility = View.GONE
                    binding.rvMyNotes.visibility = View.VISIBLE
                    notesAdapter.notifyDataSetChanged()
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Log.e("MyNotesActivity", "Error loading notes", e)
                Toast.makeText(this, "Failed to load notes: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    override fun onResume() {
        super.onResume()
        // Refresh notes when returning to show updated download counts
        fetchMyNotes()
    }
}
