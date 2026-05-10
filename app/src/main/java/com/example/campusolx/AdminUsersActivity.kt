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
import com.google.firebase.firestore.FirebaseFirestore

data class AdminUser(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    var isVerified: Boolean = false,
    var isBanned: Boolean = false,
    var suspendedUntil: Long = 0L,
    var notesCount: Int = 0
)

class AdminUsersActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var rvAdminUsers: RecyclerView
    private val usersList = mutableListOf<AdminUser>()
    private lateinit var adapter: AdminUserAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_users)

        findViewById<android.widget.ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        firestore = FirebaseFirestore.getInstance()
        rvAdminUsers = findViewById(R.id.rvAdminUsers)
        rvAdminUsers.layoutManager = LinearLayoutManager(this)

        adapter = AdminUserAdapter()
        rvAdminUsers.adapter = adapter

        loadUsers()
    }

    private fun loadUsers() {
        firestore.collection("Users").get().addOnSuccessListener { snapshot ->
            usersList.clear()
            for (doc in snapshot) {
                val userId = doc.id
                val user = AdminUser(
                    id = userId,
                    name = doc.getString("name") ?: "Unknown User",
                    email = doc.getString("email") ?: "No Email",
                    isVerified = doc.getBoolean("isVerified") ?: false,
                    isBanned = doc.getBoolean("isBanned") ?: false,
                    suspendedUntil = doc.getLong("suspendedUntil") ?: 0L
                )
                usersList.add(user)

                // Load notes count for each user
                firestore.collection("notes").whereEqualTo("userId", userId).get()
                    .addOnSuccessListener { notesSnapshot ->
                        val index = usersList.indexOfFirst { it.id == userId }
                        if (index != -1) {
                            usersList[index].notesCount = notesSnapshot.size()
                            adapter.notifyItemChanged(index)
                        }
                    }
            }
            adapter.notifyDataSetChanged()
        }
    }
    
    fun showSuspendDialog(user: AdminUser, position: Int) {
        val options = arrayOf("1 Day", "3 Days", "7 Days", "30 Days")
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Suspend User")
            .setItems(options) { _, which ->
                val daysToSuspend = when(which) {
                    0 -> 1L
                    1 -> 3L
                    2 -> 7L
                    3 -> 30L
                    else -> 0L
                }
                val durationMs = daysToSuspend * 24 * 60 * 60 * 1000
                val suspendUntil = System.currentTimeMillis() + durationMs
                
                firestore.collection("Users").document(user.id).update("suspendedUntil", suspendUntil)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Suspended for $daysToSuspend days", Toast.LENGTH_SHORT).show()
                        user.suspendedUntil = suspendUntil
                        adapter.notifyItemChanged(position)
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    inner class AdminUserAdapter : RecyclerView.Adapter<AdminUserAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvName: TextView = itemView.findViewById(R.id.tvName)
            val tvEmail: TextView = itemView.findViewById(R.id.tvEmail)
            val tvNotesCount: TextView = itemView.findViewById(R.id.tvNotesCount)
            val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
            val btnVerify: Button = itemView.findViewById(R.id.btnVerify)
            val btnSuspend: Button = itemView.findViewById(R.id.btnSuspend)
            val btnBan: Button = itemView.findViewById(R.id.btnBan)
            val btnDelete: Button = itemView.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_user, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val user = usersList[position]
            holder.tvName.text = user.name
            holder.tvEmail.text = user.email
            
            holder.tvNotesCount.text = "Notes: ${user.notesCount}"
            val currentTime = System.currentTimeMillis()
            var statusText = ""
            
            if (user.isBanned) {
                statusText = "Banned Permanently"
                holder.tvStatus.setTextColor(android.graphics.Color.RED)
                holder.btnBan.text = "Unban"
                holder.btnSuspend.isEnabled = false
            } else if (user.suspendedUntil > currentTime) {
                val daysLeft = ((user.suspendedUntil - currentTime) / (1000 * 60 * 60 * 24)).coerceAtLeast(1)
                statusText = "Suspended ($daysLeft days left)"
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
                holder.btnBan.text = "Ban"
                holder.btnSuspend.isEnabled = true
                holder.btnSuspend.text = "Unsuspend"
            } else {
                statusText = if (user.isVerified) "Verified" else "Not Verified"
                holder.tvStatus.setTextColor(if (user.isVerified) android.graphics.Color.parseColor("#4CAF50") else android.graphics.Color.GRAY)
                holder.btnBan.text = "Ban"
                holder.btnSuspend.isEnabled = true
                holder.btnSuspend.text = "Suspend"
            }
            
            holder.tvStatus.text = statusText
            
            holder.btnVerify.isEnabled = !user.isVerified
            holder.btnVerify.text = if (user.isVerified) "Verified" else "Verify"

            holder.btnVerify.setOnClickListener {
                firestore.collection("Users").document(user.id).update("isVerified", true)
                    .addOnSuccessListener {
                        Toast.makeText(this@AdminUsersActivity, "User Verified", Toast.LENGTH_SHORT).show()
                        user.isVerified = true
                        notifyItemChanged(holder.adapterPosition)
                    }
                    .addOnFailureListener {
                        Toast.makeText(this@AdminUsersActivity, "Error verifying user", Toast.LENGTH_SHORT).show()
                    }
            }

            holder.btnSuspend.setOnClickListener {
                val currentPosition = holder.adapterPosition
                if (currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener
                
                if (user.suspendedUntil > currentTime) {
                    firestore.collection("Users").document(user.id).update("suspendedUntil", 0)
                        .addOnSuccessListener {
                            user.suspendedUntil = 0
                            notifyItemChanged(currentPosition)
                            Toast.makeText(this@AdminUsersActivity, "User Unsuspended", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    showSuspendDialog(user, currentPosition)
                }
            }

            holder.btnBan.setOnClickListener {
                val currentPosition = holder.adapterPosition
                if (currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener
                
                val newBanStatus = !user.isBanned
                firestore.collection("Users").document(user.id).update("isBanned", newBanStatus)
                    .addOnSuccessListener {
                        Toast.makeText(this@AdminUsersActivity, if (newBanStatus) "User Banned" else "User Unbanned", Toast.LENGTH_SHORT).show()
                        user.isBanned = newBanStatus
                        notifyItemChanged(currentPosition)
                    }
            }

            holder.btnDelete.setOnClickListener {
                val currentPosition = holder.adapterPosition
                if (currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener
                
                androidx.appcompat.app.AlertDialog.Builder(this@AdminUsersActivity)
                    .setTitle("Delete User")
                    .setMessage("Are you sure you want to delete this user? This action will also remove all their associated data.")
                    .setPositiveButton("Delete") { _, _ ->
                        // Delete user's notes first
                        firestore.collection("notes").whereEqualTo("userId", user.id).get()
                            .addOnSuccessListener { notesSnapshot ->
                                val batch = firestore.batch()
                                for (note in notesSnapshot) {
                                    batch.delete(firestore.collection("notes").document(note.id))
                                }
                                batch.commit()
                                    .addOnSuccessListener {
                                        // Delete user document
                                        firestore.collection("Users").document(user.id).delete()
                                            .addOnSuccessListener {
                                                Toast.makeText(this@AdminUsersActivity, "User Deleted", Toast.LENGTH_SHORT).show()
                                                usersList.removeAt(currentPosition)
                                                notifyItemRemoved(currentPosition)
                                                // Reload users to update all notes counts
                                                loadUsers()
                                            }
                                            .addOnFailureListener {
                                                Toast.makeText(this@AdminUsersActivity, "Error deleting user", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                    .addOnFailureListener {
                                        Toast.makeText(this@AdminUsersActivity, "Error deleting notes", Toast.LENGTH_SHORT).show()
                                    }
                            }
                            .addOnFailureListener {
                                Toast.makeText(this@AdminUsersActivity, "Error fetching notes", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        override fun getItemCount(): Int = usersList.size
    }
}
