package com.example.campusolx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campusolx.models.Note
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AdminAnalyticsActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var rvAnalytics: RecyclerView
    private val topNotesList = mutableListOf<Note>()
    private lateinit var adapter: AnalyticsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_analytics)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        firestore = FirebaseFirestore.getInstance()
        rvAnalytics = findViewById(R.id.rvAnalytics)
        rvAnalytics.layoutManager = LinearLayoutManager(this)

        adapter = AnalyticsAdapter()
        rvAnalytics.adapter = adapter

        loadTopNotes()
    }

    private fun loadTopNotes() {
        // Query highest downloads
        firestore.collection("notes")
            .orderBy("downloadCount", Query.Direction.DESCENDING)
            .limit(50) // Top 50 notes
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Error fetching analytics", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    topNotesList.clear()
                    for (doc in snapshot) {
                        val note = doc.toObject(Note::class.java)
                        topNotesList.add(note)
                    }
                    adapter.notifyDataSetChanged()
                }
            }
    }

    inner class AnalyticsAdapter : RecyclerView.Adapter<AnalyticsAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
            val tvSubject: TextView = itemView.findViewById(R.id.tvSubject)
            val tvDownloads: TextView = itemView.findViewById(R.id.tvDownloads)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_analytics_note, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val note = topNotesList[position]
            holder.tvTitle.text = "${position + 1}. ${note.title}"
            holder.tvSubject.text = "${note.subject} | ${note.semester}"
            holder.tvDownloads.text = note.downloadCount.toString()
        }

        override fun getItemCount(): Int = topNotesList.size
    }
}
