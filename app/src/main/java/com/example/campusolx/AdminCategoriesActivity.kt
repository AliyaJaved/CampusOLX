package com.example.campusolx

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AdminCategoriesActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var spinnerCategoryType: Spinner
    private lateinit var etNewCategory: EditText
    private lateinit var btnAddCategory: Button
    private lateinit var rvCategories: RecyclerView

    private val categoriesList = mutableListOf<String>()
    private lateinit var adapter: CategoryAdapter
    
    private val categoryTypes = arrayOf("semesters", "subjects", "colleges")
    private var currentType = "semesters"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_categories)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        firestore = FirebaseFirestore.getInstance()
        
        spinnerCategoryType = findViewById(R.id.spinnerCategoryType)
        etNewCategory = findViewById(R.id.etNewCategory)
        btnAddCategory = findViewById(R.id.btnAddCategory)
        rvCategories = findViewById(R.id.rvCategories)
        
        rvCategories.layoutManager = LinearLayoutManager(this)
        adapter = CategoryAdapter()
        rvCategories.adapter = adapter

        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, arrayOf("Semesters", "Subjects", "Colleges"))
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategoryType.adapter = spinnerAdapter
        
        spinnerCategoryType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentType = categoryTypes[position]
                loadCategories()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnAddCategory.setOnClickListener {
            val item = etNewCategory.text.toString().trim()
            if (item.isNotEmpty()) {
                addCategory(item)
            }
        }
    }

    private fun loadCategories() {
        firestore.collection("metadata").document("categories").get()
            .addOnSuccessListener { doc ->
                categoriesList.clear()
                if (doc.exists()) {
                    val items = doc.get(currentType) as? List<String>
                    if (items != null) {
                        categoriesList.addAll(items)
                    }
                }
                adapter.notifyDataSetChanged()
            }
    }

    private fun addCategory(item: String) {
        val docRef = firestore.collection("metadata").document("categories")
        docRef.get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                docRef.update(currentType, FieldValue.arrayUnion(item))
                    .addOnSuccessListener {
                        etNewCategory.text.clear()
                        categoriesList.add(item)
                        adapter.notifyItemInserted(categoriesList.size - 1)
                    }
            } else {
                val data = hashMapOf<String, Any>(currentType to listOf(item))
                docRef.set(data).addOnSuccessListener {
                    etNewCategory.text.clear()
                    categoriesList.add(item)
                    adapter.notifyItemInserted(categoriesList.size - 1)
                }
            }
        }
    }

    inner class CategoryAdapter : RecyclerView.Adapter<CategoryAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvCategoryName: TextView = itemView.findViewById(R.id.tvCategoryName)
            val btnDeleteCategory: ImageView = itemView.findViewById(R.id.btnDeleteCategory)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_category, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = categoriesList[position]
            holder.tvCategoryName.text = item
            
            holder.btnDeleteCategory.setOnClickListener {
                val currentPosition = holder.adapterPosition
                if(currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener
                
                firestore.collection("metadata").document("categories")
                    .update(currentType, FieldValue.arrayRemove(item))
                    .addOnSuccessListener {
                        categoriesList.removeAt(currentPosition)
                        notifyItemRemoved(currentPosition)
                    }
            }
        }

        override fun getItemCount(): Int = categoriesList.size
    }
}
