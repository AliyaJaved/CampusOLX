package com.example.campusolx

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusolx.adapters.NotesAdapter
import com.example.campusolx.databinding.ActivityMainBinding
import com.example.campusolx.models.Note
import com.google.android.material.chip.Chip
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private val allNotes = mutableListOf<Note>()
    private val recentNotes = mutableListOf<Note>()
    private val trendingNotes = mutableListOf<Note>()
    private lateinit var recentAdapter: NotesAdapter
    private lateinit var trendingAdapter: NotesAdapter

    private var currentSearchQuery = ""
    private var currentSemesterFilter = ""
    private var currentSubjectFilter = ""
    private var minPriceFilter = 0
    private var maxPriceFilter = Int.MAX_VALUE

    private lateinit var refreshReceiver: BroadcastReceiver
    private lateinit var walletBalanceReceiver: BroadcastReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            // Initialize Firebase
            try {
                firebaseAuth = FirebaseAuth.getInstance()
                firestore = FirebaseFirestore.getInstance()
            } catch (e: Exception) {
                Log.e("MainActivity", "Firebase initialization failed", e)
                Toast.makeText(this, "Firebase initialization error: ${e.message}", Toast.LENGTH_LONG).show()
                return
            }

            // Temporarily comment out complex setup to isolate crash
            try {
                // Setup RecyclerViews
                setupRecyclerViews()

                // Setup Bottom Navigation
                setupBottomNavigation()

                // Setup Click Listeners
                setupClickListeners()

                // Setup Search and Filter Functionality
                setupSearchListener()
                setupFilterButton()
                setupChips()

                // Fetch User Name
                fetchUserName()

                // Setup refresh receiver
                refreshReceiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        if (intent?.action == "REFRESH_NOTES") {
                            fetchAllNotes()
                        }
                    }
                }

                // Setup wallet balance receiver
                walletBalanceReceiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        if (intent?.action == "WALLET_BALANCE_CHANGED") {
                            loadWalletBalance()
                        }
                    }
                }

                // Fetch Notes and Wallet Balance
                fetchAllNotes()
                loadWalletBalance()
            } catch (e: Exception) {
                Log.e("MainActivity", "Setup failed", e)
                Toast.makeText(this, "Setup error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "App error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onStart() {
        super.onStart()
        // Register refresh receiver only if initialized
        if (::refreshReceiver.isInitialized) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(refreshReceiver, IntentFilter("REFRESH_NOTES"), Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(refreshReceiver, IntentFilter("REFRESH_NOTES"))
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Error registering receiver", e)
            }
        }
        // Register wallet balance receiver only if initialized
        if (::walletBalanceReceiver.isInitialized) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(walletBalanceReceiver, IntentFilter("WALLET_BALANCE_CHANGED"), Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(walletBalanceReceiver, IntentFilter("WALLET_BALANCE_CHANGED"))
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Error registering wallet receiver", e)
            }
        }
        // Refresh user name and wallet balance when returning
        fetchUserName()
        loadWalletBalance()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Unregister refresh receiver only if initialized
        if (::refreshReceiver.isInitialized) {
            try {
                unregisterReceiver(refreshReceiver)
            } catch (e: Exception) {
                Log.e("MainActivity", "Error unregistering receiver", e)
            }
        }
        // Unregister wallet balance receiver only if initialized
        if (::walletBalanceReceiver.isInitialized) {
            try {
                unregisterReceiver(walletBalanceReceiver)
            } catch (e: Exception) {
                Log.e("MainActivity", "Error unregistering wallet receiver", e)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Reset bottom navigation to Home when returning to MainActivity
        binding.bottomNavigation.selectedItemId = R.id.nav_home
        // Refresh notes when returning from other activities
        if (::trendingAdapter.isInitialized && ::recentAdapter.isInitialized) {
            fetchAllNotes()
        }
    }

    private fun setupRecyclerViews() {
        try {
            // Trending Notes - Horizontal
            trendingAdapter = NotesAdapter(
                trendingNotes,
                isHorizontal = true,
                onNoteClick = { note ->
                    openNoteDetails(note)
                },
                onWishlistClick = { note ->
                    toggleWishlist(note)
                },
                onViewPdfClick = { note ->
                    openPdfViewer(note)
                }
            )

            binding.rvTrendingNotes.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            binding.rvTrendingNotes.adapter = trendingAdapter

            // Recent Notes - Vertical
            recentAdapter = NotesAdapter(
                recentNotes,
                isHorizontal = false,
                onNoteClick = { note ->
                    openNoteDetails(note)
                },
                onWishlistClick = { note ->
                    toggleWishlist(note)
                },
                onViewPdfClick = { note ->
                    openPdfViewer(note)
                }
            )

            binding.rvRecentNotes.layoutManager = LinearLayoutManager(this)
            binding.rvRecentNotes.adapter = recentAdapter
        } catch (e: Exception) {
            Log.e("MainActivity", "Error setting up RecyclerViews", e)
            Toast.makeText(this, "RecyclerView setup error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupChips() {
        Log.d("MainActivity", "Setting up semester chips dynamically...")
        binding.chipGroupSemester.removeAllViews()

        val addChip = { text: String, filterValue: String, isCheckedDefault: Boolean ->
            val chip = Chip(this)
            chip.text = text
            chip.isCheckable = true
            chip.isChecked = isCheckedDefault
            chip.setOnClickListener {
                currentSemesterFilter = filterValue
                applyFilters()
            }
            binding.chipGroupSemester.addView(chip)
        }

        // Add 'All' master chip
        addChip("All", "", true)

        firestore.collection("metadata").document("categories").get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.contains("semesters")) {
                    val firestoreSemesters = doc.get("semesters") as? List<String>
                    if (firestoreSemesters != null && firestoreSemesters.isNotEmpty()) {
                        for (semester in firestoreSemesters) {
                            addChip(semester, semester, false)
                        }
                        return@addOnSuccessListener
                    }
                }
                
                // Fallback to static values if no internet or categories empty
                val defaultSemesters = listOf("Semester 1", "Semester 2", "Semester 3", "Semester 4", "Semester 5", "Semester 6", "Semester 7", "Semester 8")
                for (semester in defaultSemesters) {
                    addChip(semester, semester, false)
                }
            }
            .addOnFailureListener {
                val defaultSemesters = listOf("Semester 1", "Semester 2", "Semester 3", "Semester 4", "Semester 5", "Semester 6", "Semester 7", "Semester 8")
                for (semester in defaultSemesters) {
                    addChip(semester, semester, false)
                }
            }
        Log.d("MainActivity", "Semester chips successfully attached to live Cloud data")
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    // Already on home
                    true
                }
                R.id.nav_upload -> {
                    // Open Upload Activity
                    startActivity(Intent(this, UploadActivity::class.java))
                    true
                }
                R.id.nav_my_notes -> {
                    // Open My Notes Activity
                    startActivity(Intent(this, MyNotesActivity::class.java))
                    true
                }
                R.id.nav_wishlist -> {
                    // Open Wishlist Activity
                    startActivity(Intent(this, WishlistActivity::class.java))
                    true
                }
                R.id.nav_profile -> {
                    openProfile()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupClickListeners() {
        // FAB Upload
        binding.fabUpload.setOnClickListener {
            startActivity(Intent(this, UploadActivity::class.java))
        }

        // Purchase Icon
        binding.purchaseIcon.setOnClickListener {
            startActivity(Intent(this, MyPurchasesActivity::class.java))
        }

        // Notification Icon
        binding.notificationIcon.setOnClickListener {
            try {
                startActivity(Intent(this, NotificationActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "Error opening notifications", Toast.LENGTH_SHORT).show()
                Log.e("MainActivity", "Error opening NotificationActivity", e)
            }
        }
    }

    private fun fetchUserName() {
        val currentUser = firebaseAuth.currentUser
        if (currentUser != null) {
            val userId = currentUser.uid
            firestore.collection("Users").document(userId)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val name = document.getString("name") ?: "User"
                        binding.tvWelcome.text = "Hello, $name 👋"
                    }
                }
                .addOnFailureListener {
                    binding.tvWelcome.text = "Hello, User 👋"
                }
        } else {
            binding.tvWelcome.text = "Hello, Guest 👋"
        }
    }

    private fun fetchAllNotes() {
        firestore.collection("notes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                allNotes.clear()
                for (doc in documents) {
                    val note = doc.toObject(Note::class.java)
                    if (note.status == "approved") {
                        allNotes.add(note)
                    }
                }
                applyFilters()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load notes", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupSearchListener() {
        Log.d("MainActivity", "Setting up search listener...")
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s.toString().trim().lowercase()
                Log.d("MainActivity", "Search query changed: '$currentSearchQuery'")
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        Log.d("MainActivity", "Search listener setup completed")
    }

    private fun setupFilterButton() {
        Log.d("MainActivity", "Setting up filter button...")
        binding.filterBtn.setOnClickListener {
            Log.d("MainActivity", "Filter button clicked")
            showAdvancedFiltersDialog()
        }
        Log.d("MainActivity", "Filter button setup completed")
    }

    private fun applyFilters() {
        Log.d("MainActivity", "=== APPLYING FILTERS ===")
        Log.d("MainActivity", "Total notes before filter: ${allNotes.size}")
        Log.d("MainActivity", "Search query: '$currentSearchQuery'")
        Log.d("MainActivity", "Semester filter: '$currentSemesterFilter'")
        Log.d("MainActivity", "Subject filter: '$currentSubjectFilter'")
        Log.d("MainActivity", "Price range: $minPriceFilter - $maxPriceFilter")
        
        val filtered = allNotes.filter { note ->
            val matchesSearch = currentSearchQuery.isEmpty() ||
                note.title.lowercase().contains(currentSearchQuery) ||
                note.subject.lowercase().contains(currentSearchQuery) ||
                note.semester.lowercase().contains(currentSearchQuery)
            
            val matchesSemester = currentSemesterFilter.isEmpty() || note.semester == currentSemesterFilter
            val matchesSubject = currentSubjectFilter.isEmpty() || note.subject == currentSubjectFilter
            val matchesPrice = note.price in minPriceFilter..maxPriceFilter
            
            val matchesAll = matchesSearch && matchesSemester && matchesSubject && matchesPrice
            if (matchesAll) {
                Log.d("MainActivity", "✅ Note matches: ${note.title} (${note.semester})")
            }
            matchesAll
        }
        
        Log.d("MainActivity", "Notes after filter: ${filtered.size}")
        
        recentNotes.clear()
        recentNotes.addAll(filtered)
        recentAdapter.notifyDataSetChanged()
        
        trendingNotes.clear()
        trendingNotes.addAll(filtered.sortedByDescending { it.rating }.take(10))
        trendingAdapter.notifyDataSetChanged()
        
        Log.d("MainActivity", "=== FILTERS APPLIED ===")
    }

    private fun showAdvancedFiltersDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_filters, null)
        
        val semesterSpinner = dialogView.findViewById<android.widget.Spinner>(R.id.filterSemesterSpinner)
        val subjectSpinner = dialogView.findViewById<android.widget.Spinner>(R.id.filterSubjectSpinner)
        val minPriceEt = dialogView.findViewById<android.widget.EditText>(R.id.filterMinPrice)
        val maxPriceEt = dialogView.findViewById<android.widget.EditText>(R.id.filterMaxPrice)
        
        // Setup semester spinner
        var semesters = arrayOf("All Semesters", "Semester 1", "Semester 2", "Semester 3", "Semester 4",
            "Semester 5", "Semester 6", "Semester 7", "Semester 8")
        semesterSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, semesters)
        
        firestore.collection("metadata").document("categories").get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.contains("semesters")) {
                    val firestoreSemesters = doc.get("semesters") as? List<String>
                    if (firestoreSemesters != null && firestoreSemesters.isNotEmpty()) {
                        val dynamicSemesters = mutableListOf("All Semesters")
                        dynamicSemesters.addAll(firestoreSemesters)
                        semesters = dynamicSemesters.toTypedArray()
                        semesterSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, semesters)
                    }
                }
            }
        
        // Get unique subjects from notes
        val subjects = mutableListOf("All Subjects")
        subjects.addAll(allNotes.map { it.subject }.distinct())
        subjectSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, subjects)
        
        AlertDialog.Builder(this)
            .setTitle("Filter Notes")
            .setView(dialogView)
            .setPositiveButton("Apply") { _, _ ->
                currentSemesterFilter = if (semesterSpinner.selectedItemPosition == 0) "" else semesters[semesterSpinner.selectedItemPosition]
                currentSubjectFilter = if (subjectSpinner.selectedItemPosition == 0) "" else subjects[subjectSpinner.selectedItemPosition]
                minPriceFilter = minPriceEt.text.toString().toIntOrNull() ?: 0
                maxPriceFilter = maxPriceEt.text.toString().toIntOrNull() ?: Int.MAX_VALUE
                applyFilters()
            }
            .setNegativeButton("Clear") { _, _ ->
                currentSemesterFilter = ""
                currentSubjectFilter = ""
                minPriceFilter = 0
                maxPriceFilter = Int.MAX_VALUE
                applyFilters()
            }
            .show()
    }

    private fun openNoteDetails(note: Note) {
        Log.d("MainActivity", "Opening note: ${note.title}, fileUrl: ${note.fileUrl}")
        val intent = Intent(this, NoteDetailActivity::class.java)
        intent.putExtra("note", note)
        startActivity(intent)
    }

    private fun openPdfViewer(note: Note) {
        Log.d("MainActivity", "Opening PDF viewer for: ${note.title}")
        val intent = Intent(this, PdfViewerActivity::class.java)
        intent.putExtra("pdfUrl", note.fileUrl)
        intent.putExtra("title", note.title)
        startActivity(intent)
    }

    private fun openPdfDirectly(fileUrl: String?) {
        val url = fileUrl ?: return
        if (url.isEmpty()) {
            Toast.makeText(this, "No PDF URL available", Toast.LENGTH_SHORT).show()
            return
        }

        // Try to open with PDF viewer
        try {
            val intent = Intent(Intent.ACTION_VIEW)
            intent.setDataAndType(Uri.parse(url), "application/pdf")
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(intent)
            return
        } catch (e: Exception) { }

        // Fallback: open in browser
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(browserIntent)
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open PDF. Install Chrome or PDF viewer.", Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleWishlist(note: Note) {
        val currentUser = firebaseAuth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Please login to use wishlist", Toast.LENGTH_SHORT).show()
            return
        }

        // Check if noteId is valid
        if (note.noteId.isEmpty()) {
            Toast.makeText(this, "Error: Invalid note ID", Toast.LENGTH_SHORT).show()
            Log.e("MainActivity", "Cannot toggle wishlist: noteId is empty")
            return
        }

        val newWishlistState = !note.isWishlisted
        val message = if (newWishlistState) "Added to wishlist" else "Removed from wishlist"

        Log.d("MainActivity", "Toggling wishlist for note: ${note.noteId}, new state: $newWishlistState")

        // Update Firestore
        firestore.collection("notes").document(note.noteId)
            .update("isWishlisted", newWishlistState)
            .addOnSuccessListener {
                Log.d("MainActivity", "Wishlist updated successfully in Firestore")
                // Update local data
                updateNoteWishlistState(note.noteId, newWishlistState)
                Toast.makeText(this, "$message: ${note.title}", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e("MainActivity", "Failed to update wishlist in Firestore", e)
                Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun updateNoteWishlistState(noteId: String, isWishlisted: Boolean) {
        // Update in allNotes
        allNotes.find { it.noteId == noteId }?.let { it.isWishlisted = isWishlisted }
        // Update in recentNotes
        recentNotes.find { it.noteId == noteId }?.let { it.isWishlisted = isWishlisted }
        // Update in trendingNotes
        trendingNotes.find { it.noteId == noteId }?.let { it.isWishlisted = isWishlisted }
        // Refresh adapters
        recentAdapter.notifyDataSetChanged()
        trendingAdapter.notifyDataSetChanged()
    }

    private fun openProfile() {
        val intent = Intent(this, ProfileSetupActivity::class.java)
        intent.putExtra("viewMode", true)
        startActivity(intent)
    }

    private fun loadWalletBalance() {
        val currentUser = firebaseAuth.currentUser ?: return
        val userId = currentUser.uid

        firestore.collection("Users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val balance = document.getLong("walletBalance") ?: 0L
                    try {
                        binding.tvWalletBalance.text = "₹$balance"
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Error setting wallet balance", e)
                    }
                } else {
                    try {
                        binding.tvWalletBalance.text = "₹0"
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Error setting wallet balance to 0", e)
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e("MainActivity", "Failed to load wallet balance", e)
                try {
                    binding.tvWalletBalance.text = "₹0"
                } catch (ex: Exception) {
                    Log.e("MainActivity", "Error setting wallet balance on failure", ex)
                }
            }
    }
}
