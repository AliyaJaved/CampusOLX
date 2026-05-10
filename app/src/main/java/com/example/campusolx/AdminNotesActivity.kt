package com.example.campusolx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campusolx.models.Note
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AdminNotesActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var rvAdminNotes: RecyclerView
    private val notesList = mutableListOf<Note>()
    private lateinit var adapter: AdminNotesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_notes)

        findViewById<android.widget.ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        firestore = FirebaseFirestore.getInstance()
        rvAdminNotes = findViewById(R.id.rvAdminNotes)
        rvAdminNotes.layoutManager = LinearLayoutManager(this)

        adapter = AdminNotesAdapter()
        rvAdminNotes.adapter = adapter

        loadNotes()
    }

    private fun loadNotes() {
        firestore.collection("notes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Error fetching notes", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    notesList.clear()
                    for (doc in snapshot) {
                        val note = doc.toObject(Note::class.java)
                        notesList.add(note)
                    }
                    adapter.notifyDataSetChanged()
                }
            }
    }

    inner class AdminNotesAdapter : RecyclerView.Adapter<AdminNotesAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
            val tvSubject: TextView = itemView.findViewById(R.id.tvSubject)
            val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
            val btnApprove: Button = itemView.findViewById(R.id.btnApprove)
            val btnReject: Button = itemView.findViewById(R.id.btnReject)
            val btnDelete: Button = itemView.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_note, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val note = notesList[position]
            holder.tvTitle.text = note.title
            holder.tvSubject.text = note.subject
            holder.tvStatus.text = "Status: ${note.status.uppercase()}"
            
            if (note.status == "approved") {
                holder.btnApprove.isEnabled = false
                holder.btnReject.isEnabled = true
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
            } else if (note.status == "rejected") {
                holder.btnApprove.isEnabled = true
                holder.btnReject.isEnabled = false
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
            } else {
                holder.btnApprove.isEnabled = true
                holder.btnReject.isEnabled = true
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#2196F3"))
            }

            holder.btnApprove.setOnClickListener {
                updateStatus(note, "approved", holder.adapterPosition)
            }
            
            holder.btnReject.setOnClickListener {
                updateStatus(note, "rejected", holder.adapterPosition)
            }

            holder.btnDelete.setOnClickListener {
                val currentPosition = holder.adapterPosition
                if(currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener
                firestore.collection("notes").document(note.noteId).delete()
                    .addOnSuccessListener {
                        Toast.makeText(this@AdminNotesActivity, "Note Deleted", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this@AdminNotesActivity, "Error deleting note", Toast.LENGTH_SHORT).show()
                    }
            }
        }
        
        private fun updateStatus(note: Note, newStatus: String, position: Int) {
            if(position == RecyclerView.NO_POSITION) return
            firestore.collection("notes").document(note.noteId).update("status", newStatus)
                .addOnSuccessListener {
                    Toast.makeText(this@AdminNotesActivity, "Note ${newStatus}", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(this@AdminNotesActivity, "Error updating status", Toast.LENGTH_SHORT).show()
                }
        }

        override fun getItemCount(): Int = notesList.size
    }
}
