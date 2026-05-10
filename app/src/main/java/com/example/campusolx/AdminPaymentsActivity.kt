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
import com.google.firebase.firestore.FirebaseFirestore

data class Payment(
    var id: String = "",
    val userId: String = "",
    val noteId: String = "",
    val title: String = "",
    val amount: Long = 0,
    var status: String = "completed"
)

class AdminPaymentsActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var rvPayments: RecyclerView
    private val paymentsList = mutableListOf<Payment>()
    private lateinit var adapter: PaymentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_payments)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        firestore = FirebaseFirestore.getInstance()
        rvPayments = findViewById(R.id.rvPayments)
        rvPayments.layoutManager = LinearLayoutManager(this)

        adapter = PaymentAdapter()
        rvPayments.adapter = adapter

        loadPayments()
    }

    override fun onResume() {
        super.onResume()
        loadPayments()
    }

    private fun loadPayments() {
        firestore.collection("purchases")
            .orderBy("purchasedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(100)
            .get()
            .addOnSuccessListener { snapshot ->
                paymentsList.clear()
                for (doc in snapshot) {
                    val p = Payment(
                        id = doc.id,
                        userId = doc.getString("userId") ?: "Unknown User",
                        noteId = doc.getString("noteId") ?: "Unknown Note",
                        title = doc.getString("title") ?: "Unknown Note",
                        amount = doc.getLong("price") ?: doc.getLong("amount") ?: 0L,
                        status = doc.getString("status") ?: "completed"
                    )
                    paymentsList.add(p)
                }
                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error fetching payments", Toast.LENGTH_SHORT).show()
            }
    }

    inner class PaymentAdapter : RecyclerView.Adapter<PaymentAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvTransactionId: TextView = itemView.findViewById(R.id.tvTransactionId)
            val tvUser: TextView = itemView.findViewById(R.id.tvUser)
            val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
            val btnRefund: Button = itemView.findViewById(R.id.btnRefund)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_payment, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val payment = paymentsList[position]
            holder.tvTransactionId.text = "TXN: ${payment.id}"
            
            // Initial render with note title
            holder.tvUser.text = "Loading User... | Note: ${payment.title}"
            
            // Fetch real user name instantly
            FirebaseFirestore.getInstance().collection("Users").document(payment.userId).get()
                .addOnSuccessListener { userDoc ->
                    if (userDoc.exists()) {
                        val userName = userDoc.getString("name") ?: "Unknown"
                        holder.tvUser.text = "User: $userName | Note: ${payment.title}"
                    }
                }
            
            if (payment.amount > 0) {
                holder.tvAmount.text = "₹${payment.amount}"
            } else {
                holder.tvAmount.text = "Paid"
            }
            
            if (payment.status == "refunded") {
                holder.btnRefund.isEnabled = false
                holder.btnRefund.text = "Refunded"
            } else {
                holder.btnRefund.isEnabled = true
                holder.btnRefund.text = "Refund"
            }

            holder.btnRefund.setOnClickListener {
                val currentPosition = holder.adapterPosition
                if (currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener

                firestore.collection("purchases").document(payment.id)
                    .update("status", "refunded")
                    .addOnSuccessListener {
                        // Fully refund the user's wallet
                        val userRef = firestore.collection("Users").document(payment.userId)
                        userRef.get().addOnSuccessListener { doc ->
                            if (doc.exists()) {
                                val currentBalance = doc.getLong("walletBalance") ?: 0L
                                val newBalance = currentBalance + payment.amount
                                userRef.update("walletBalance", newBalance)
                            }
                        }
                        
                        Toast.makeText(this@AdminPaymentsActivity, "Refund Processed & Wallet Updated!", Toast.LENGTH_SHORT).show()
                        payment.status = "refunded"
                        notifyItemChanged(currentPosition)
                    }
                    .addOnFailureListener {
                        Toast.makeText(this@AdminPaymentsActivity, "Refund Failed", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        override fun getItemCount(): Int = paymentsList.size
    }
}
