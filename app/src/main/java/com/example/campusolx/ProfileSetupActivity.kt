package com.example.campusolx

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityProfileSetupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions

class ProfileSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileSetupBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var progressDialog: ProgressDialog

    private var isEditMode = false
    private var isViewMode = false

    // Variables to store selected values
    private var selectedCourse = ""
    private var selectedBranch = ""
    private var selectedYear = ""
    private var selectedSemester = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Setup ProgressDialog
        progressDialog = ProgressDialog(this)
        progressDialog.setCanceledOnTouchOutside(false)

        // Check mode from intent
        isViewMode = intent.getBooleanExtra("viewMode", false)
        isEditMode = intent.getBooleanExtra("editMode", false)

        // Get pre-filled data from registration
        val nameFromIntent = intent.getStringExtra("name") ?: ""
        val phoneFromIntent = intent.getStringExtra("phone") ?: ""

        // Setup UI based on mode
        setupUI()

        // Setup spinners
        setupSpinners()

        // Fill data if coming from registration
        if (nameFromIntent.isNotEmpty()) {
            binding.nameEt.setText(nameFromIntent)
        }
        if (phoneFromIntent.isNotEmpty()) {
            binding.phoneEt.setText(phoneFromIntent)
        }

        // Load existing profile data if view or edit mode
        if (isViewMode || isEditMode) {
            loadUserProfile()
        }

        // Click listeners
        binding.backArrow.setOnClickListener { onBackPressed() }
        binding.saveBtn.setOnClickListener { saveProfile() }
        binding.editBtn.setOnClickListener { openEditMode() }
        binding.logoutBtn.setOnClickListener { logout() }
    }

    private fun setupUI() {
        when {
            isViewMode -> {
                // VIEW MODE - Show profile with Edit and Logout buttons
                binding.tvTitle.text = "My Profile"
                binding.tvSubtitle.visibility = View.GONE
                binding.logoIv.visibility = View.GONE
                
                // Hide Save, show Edit and Logout
                binding.saveBtn.visibility = View.GONE
                binding.editBtn.visibility = View.VISIBLE
                binding.logoutBtn.visibility = View.VISIBLE
                
                // Disable all inputs
                enableInputs(false)
            }
            isEditMode -> {
                // EDIT MODE - Allow editing
                binding.tvTitle.text = "Edit Profile"
                binding.tvSubtitle.text = "Update your details"
                binding.saveBtn.text = "Update Profile"
                
                // Hide Edit and Logout, show Save
                binding.saveBtn.visibility = View.VISIBLE
                binding.saveBtn.isEnabled = true
                binding.saveBtn.isClickable = true
                binding.editBtn.visibility = View.GONE
                binding.logoutBtn.visibility = View.GONE
                
                // Enable all inputs
                enableInputs(true)
            }
            else -> {
                // CREATE MODE - New user registration
                binding.tvTitle.text = "Complete Your Profile"
                binding.tvSubtitle.text = "Fill in your details to continue"
                
                // Only show Save button
                binding.saveBtn.visibility = View.VISIBLE
                binding.editBtn.visibility = View.GONE
                binding.logoutBtn.visibility = View.GONE
                
                // Enable all inputs
                enableInputs(true)
            }
        }
    }

    private fun enableInputs(enabled: Boolean) {
        binding.nameEt.isEnabled = enabled
        binding.phoneEt.isEnabled = enabled
        binding.collegeEt.isEnabled = enabled
        binding.cityEt.isEnabled = enabled
        binding.bioEt.isEnabled = enabled
        binding.courseSpinner.isEnabled = enabled
        binding.branchSpinner.isEnabled = enabled
        binding.yearSpinner.isEnabled = enabled
        binding.semesterSpinner.isEnabled = enabled
    }

    private fun setupSpinners() {
        setupSpinner(binding.courseSpinner, R.array.courses) { selectedCourse = it }
        setupSpinner(binding.branchSpinner, R.array.branches) { selectedBranch = it }
        setupSpinner(binding.yearSpinner, R.array.years) { selectedYear = it }
        
        val defaultSemesters = resources.getStringArray(R.array.semesters).toList()
        setupSpinnerDynamic(binding.semesterSpinner, defaultSemesters) { selectedSemester = it }
        
        firestore.collection("metadata").document("categories").get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.contains("semesters")) {
                    val firestoreSemesters = doc.get("semesters") as? List<String>
                    if (firestoreSemesters != null && firestoreSemesters.isNotEmpty()) {
                        setupSpinnerDynamic(binding.semesterSpinner, firestoreSemesters) { selectedSemester = it }
                        // Restore selection if profile is already loaded
                        if (selectedSemester.isNotEmpty()) {
                            setSpinnerDynamic(binding.semesterSpinner, selectedSemester, firestoreSemesters)
                        }
                    }
                }
            }
    }

    private fun setupSpinner(spinner: android.widget.Spinner, arrayResId: Int, onSelect: (String) -> Unit) {
        val adapter = ArrayAdapter.createFromResource(this, arrayResId, android.R.layout.simple_spinner_item)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val value = parent?.getItemAtPosition(position).toString()
                onSelect(value)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupSpinnerDynamic(spinner: android.widget.Spinner, items: List<String>, onSelect: (String) -> Unit) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val value = parent?.getItemAtPosition(position).toString()
                onSelect(value)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun loadUserProfile() {
        val userId = firebaseAuth.currentUser?.uid ?: return
        
        progressDialog.setMessage("Loading...")
        progressDialog.show()

        firestore.collection("Users").document(userId)
            .get()
            .addOnSuccessListener { doc ->
                progressDialog.dismiss()
                if (doc.exists()) {
                    // Fill text fields
                    binding.nameEt.setText(doc.getString("name") ?: "")
                    binding.phoneEt.setText(doc.getString("phone") ?: "")
                    binding.collegeEt.setText(doc.getString("college") ?: "")
                    binding.cityEt.setText(doc.getString("city") ?: "")
                    binding.bioEt.setText(doc.getString("bio") ?: "")

                    // Get values from Firestore
                    val course = doc.getString("course") ?: ""
                    val branch = doc.getString("branch") ?: ""
                    val year = doc.getString("year") ?: ""
                    val semester = doc.getString("semester") ?: ""

                    // IMPORTANT: Set the selected variables
                    selectedCourse = course
                    selectedBranch = branch
                    selectedYear = year
                    selectedSemester = semester

                    // Set spinner selections
                    setSpinner(binding.courseSpinner, course, R.array.courses)
                    setSpinner(binding.branchSpinner, branch, R.array.branches)
                    setSpinner(binding.yearSpinner, year, R.array.years)
                    
                    // Note: Semester is set asynchronously in the global setupSpinners fetch,
                    // but we try to set it here purely if it was fast enough, or it happens later.
                    // It will be re-set securely in the firestore callback anyway.
                    
                    Toast.makeText(this, "Profile loaded!", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Error loading profile: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setSpinner(spinner: android.widget.Spinner, value: String, arrayResId: Int) {
        val adapter = ArrayAdapter.createFromResource(this, arrayResId, android.R.layout.simple_spinner_item)
        val position = adapter.getPosition(value)
        if (position >= 0) {
            spinner.setSelection(position)
        }
    }

    private fun setSpinnerDynamic(spinner: android.widget.Spinner, value: String, items: List<String>) {
        val position = items.indexOf(value)
        if (position >= 0) {
            spinner.setSelection(position)
        }
    }

    private fun saveProfile() {
        val name = binding.nameEt.text.toString().trim()
        val phone = binding.phoneEt.text.toString().trim()
        val college = binding.collegeEt.text.toString().trim()
        val city = binding.cityEt.text.toString().trim()
        val bio = binding.bioEt.text.toString().trim()

        // Validation
        if (name.isEmpty()) {
            binding.nameEt.error = "Enter name"
            return
        }
        if (phone.length != 10) {
            binding.phoneEt.error = "Enter valid 10-digit number"
            return
        }
        if (college.isEmpty()) {
            binding.collegeEt.error = "Enter college"
            return
        }
        if (selectedCourse.isEmpty()) {
            Toast.makeText(this, "Select course", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedBranch.isEmpty()) {
            Toast.makeText(this, "Select branch", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedYear.isEmpty()) {
            Toast.makeText(this, "Select year", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedSemester.isEmpty()) {
            Toast.makeText(this, "Select semester", Toast.LENGTH_SHORT).show()
            return
        }
        if (city.isEmpty()) {
            binding.cityEt.error = "Enter city"
            return
        }

        val userId = firebaseAuth.currentUser?.uid 
        if (userId == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }
        
        progressDialog.setMessage(if (isEditMode) "Updating..." else "Saving...")
        progressDialog.show()

        val data = hashMapOf<String, Any>(
            "uid" to userId,
            "name" to name,
            "phone" to phone,
            "email" to (firebaseAuth.currentUser?.email ?: ""),
            "college" to college,
            "course" to selectedCourse,
            "branch" to selectedBranch,
            "semester" to selectedSemester,
            "year" to selectedYear,
            "city" to city,
            "bio" to bio,
            "walletBalance" to 10000L,
            "updatedAt" to System.currentTimeMillis()
        )

        if (!isEditMode) {
            data["createdAt"] = System.currentTimeMillis()
        }

        firestore.collection("Users").document(userId)
            .set(data)
            .addOnSuccessListener {
                progressDialog.dismiss()
                Toast.makeText(this, if (isEditMode) "Profile Updated!" else "Profile Saved!", Toast.LENGTH_SHORT).show()
                
                if (isEditMode) {
                    // Go back to view mode
                    openViewMode()
                } else {
                    // New user - go to MainActivity
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun openEditMode() {
        val intent = Intent(this, ProfileSetupActivity::class.java)
        intent.putExtra("editMode", true)
        startActivity(intent)
        finish()
    }

    private fun openViewMode() {
        val intent = Intent(this, ProfileSetupActivity::class.java)
        intent.putExtra("viewMode", true)
        startActivity(intent)
        finish()
    }

    private fun logout() {
        // Sign out from Firebase
        firebaseAuth.signOut()
        
        // Sign out from Google (prevents auto-login)
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        val googleSignInClient = GoogleSignIn.getClient(this, gso)
        googleSignInClient.signOut()
        
        Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
