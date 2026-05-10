package com.example.campusolx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.google.firebase.firestore.FirebaseFirestore

data class ReportReview(
    var id: String = "",
    val itemId: String = "",
    var noteTitle: String = "",
    val userId: String = "",
    val content: String = "",
    val rating: Long = 0,
    val isReview: Boolean = false
)

class AdminReportsActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var rvReports: RecyclerView
    private val itemList = mutableListOf<ReportReview>()
    private lateinit var adapter: ReportAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_reports)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        firestore = FirebaseFirestore.getInstance()
        rvReports = findViewById(R.id.rvReports)
        rvReports.layoutManager = LinearLayoutManager(this)
        
        rvReports.layoutManager = LinearLayoutManager(this)
        adapter = ReportAdapter()
        rvReports.adapter = adapter
        
        loadItems("ratings")
    }

    private fun loadItems(collectionName: String) {
        firestore.collection(collectionName)
            .limit(100)
            .get()
            .addOnSuccessListener { snapshot ->
                itemList.clear()
                val tempList = mutableListOf<ReportReview>()

                for (doc in snapshot) {
                    val r = ReportReview(
                        id = doc.id,
                        itemId = doc.getString("noteId") ?: "Unknown Note",
                        userId = doc.getString("userId") ?: "Unknown User",
                        content = doc.getString("review") ?: "No Review Content",
                        rating = doc.getLong("rating") ?: 0L,
                        isReview = true
                    )
                    tempList.add(r)
                }

                // Fetch note titles for each review
                val noteIds = tempList.map { it.itemId }.distinct()
                if (noteIds.isEmpty()) {
                    itemList.addAll(tempList)
                    adapter.notifyDataSetChanged()
                    return@addOnSuccessListener
                }

                var completedCount = 0
                val noteTitles = mutableMapOf<String, String>()

                fun checkComplete() {
                    completedCount++
                    if (completedCount == noteIds.size) {
                        // All note titles fetched, update items
                        tempList.forEach { item ->
                            item.noteTitle = noteTitles[item.itemId] ?: "Deleted Note"
                        }
                        itemList.addAll(tempList)
                        adapter.notifyDataSetChanged()
                    }
                }

                noteIds.forEach { noteId ->
                    firestore.collection("notes").document(noteId).get()
                        .addOnSuccessListener { noteDoc ->
                            if (noteDoc.exists()) {
                                noteTitles[noteId] = noteDoc.getString("title") ?: "Untitled Note"
                            } else {
                                noteTitles[noteId] = "Deleted Note"
                            }
                            checkComplete()
                        }
                        .addOnFailureListener {
                            noteTitles[noteId] = "Deleted Note"
                            checkComplete()
                        }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error fetching Review Rating Notes", Toast.LENGTH_SHORT).show()
            }
    }

    inner class ReportAdapter : RecyclerView.Adapter<ReportAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvReportId: TextView = itemView.findViewById(R.id.tvReportId)
            val tvReason: TextView = itemView.findViewById(R.id.tvReason)
            val btnDelete: Button = itemView.findViewById(R.id.btnResolve)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_report, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = itemList[position]

            holder.tvReportId.text = "${item.noteTitle}"
            holder.tvReason.text = "Rating: ${item.rating}/5\n${item.content}"

            holder.btnDelete.setOnClickListener {
                val currentPosition = holder.adapterPosition
                if(currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener

                firestore.collection("ratings").document(item.id).delete()
                    .addOnSuccessListener {
                        Toast.makeText(this@AdminReportsActivity, "Review Deleted", Toast.LENGTH_SHORT).show()
                        itemList.removeAt(currentPosition)
                        notifyItemRemoved(currentPosition)
                    }
            }
        }

        override fun getItemCount(): Int = itemList.size
    }
}
