package com.example.campusolx.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.example.campusolx.R
import com.example.campusolx.models.Note

class WishlistAdapter(
    private val notes: MutableList<Note>,
    private val onNoteClick: (Note) -> Unit,
    private val onDeleteClick: (Note) -> Unit,
    private val onViewPdfClick: (Note) -> Unit
) : RecyclerView.Adapter<WishlistAdapter.WishlistViewHolder>() {

    inner class WishlistViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivNoteImage: ImageView = itemView.findViewById(R.id.ivNoteImage)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvSubject: TextView = itemView.findViewById(R.id.tvSubject)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val tvRating: TextView = itemView.findViewById(R.id.tvRating)
        val tvSeller: TextView = itemView.findViewById(R.id.tvSeller)
        val ivDelete: ImageView = itemView.findViewById(R.id.ivDelete)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onNoteClick(notes[position])
                }
            }

            ivDelete.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    showDeleteConfirmation(notes[position])
                }
            }
        }

        private fun showDeleteConfirmation(note: Note) {
            AlertDialog.Builder(itemView.context)
                .setTitle("Remove from Wishlist")
                .setMessage("Are you sure you want to remove '${note.title}' from your wishlist?")
                .setPositiveButton("Remove") { _, _ ->
                    onDeleteClick(note)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WishlistViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_wishlist_note, parent, false)
        return WishlistViewHolder(view)
    }

    override fun onBindViewHolder(holder: WishlistViewHolder, position: Int) {
        val note = notes[position]

        holder.tvTitle.text = note.title
        holder.tvSubject.text = "${note.subject} • ${note.semester}"
        holder.tvPrice.text = if (note.price == 0) "Free" else "₹${note.price}"
        holder.tvRating.text = "⭐ ${note.rating}"
        holder.tvSeller.text = "By ${note.sellerName}"

        // Set note image
        holder.ivNoteImage.setImageResource(R.drawable.ic_book)
    }

    override fun getItemCount(): Int = notes.size

    fun removeNote(note: Note) {
        val position = notes.indexOfFirst { it.noteId == note.noteId }
        if (position != -1) {
            notes.removeAt(position)
            notifyItemRemoved(position)
        }
    }
}
