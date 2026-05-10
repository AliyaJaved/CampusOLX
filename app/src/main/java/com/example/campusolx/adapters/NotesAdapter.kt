package com.example.campusolx.adapters

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.campusolx.R
import com.example.campusolx.models.Note

import com.google.android.material.button.MaterialButton

class NotesAdapter(
    private val notes: List<Note>,
    private val isHorizontal: Boolean = false,
    private val onNoteClick: (Note) -> Unit,
    private val onWishlistClick: (Note) -> Unit,
    private val onViewPdfClick: (Note) -> Unit
) : RecyclerView.Adapter<NotesAdapter.NoteViewHolder>() {

    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivNoteImage: ImageView = itemView.findViewById(R.id.ivNoteImage)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvSubject: TextView = itemView.findViewById(R.id.tvSubject)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val tvRating: TextView = itemView.findViewById(R.id.tvRating)
        val ivWishlist: ImageView = itemView.findViewById(R.id.ivWishlist)
        val tvSeller: TextView? = itemView.findViewById(R.id.tvSeller)
        val btnViewPdf: MaterialButton? = itemView.findViewById(R.id.btnViewPdf)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onNoteClick(notes[position])
                }
            }

            ivWishlist.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onWishlistClick(notes[position])
                }
            }

            btnViewPdf?.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onViewPdfClick(notes[position])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val layout = if (isHorizontal) {
            R.layout.item_note_horizontal
        } else {
            R.layout.item_note_vertical
        }
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return NoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        val note = notes[position]
        
        holder.tvTitle.text = note.title
        holder.tvSubject.text = "${note.subject} • ${note.semester}"
        holder.tvPrice.text = if (note.price == 0) "Free" else "₹${note.price}"
        holder.tvRating.text = "⭐ ${note.rating}"
        
        // Set seller name for vertical layout
        holder.tvSeller?.text = "By ${note.sellerName}"
        
        // Set wishlist icon based on state - using heart icon
        if (note.isWishlisted) {
            holder.ivWishlist.setImageResource(R.drawable.ic_heart_filled)
        } else {
            holder.ivWishlist.setImageResource(R.drawable.ic_heart_outline)
        }
        
        // Click on View PDF button
        holder.btnViewPdf?.setOnClickListener {
            onViewPdfClick(note)
        }
    }

    override fun getItemCount(): Int = notes.size
}
