package com.example.my_app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.ActivityResultLauncher

class MainActivity : AppCompatActivity() {

    private lateinit var switchLocation: Switch
    private lateinit var switchMotion: Switch
    private var locationGranted = false
    private var motionGranted = false

    private var profilepic: String? = null
    private lateinit var uploadBtn: TextView
    private lateinit var pickImageLauncher: ActivityResultLauncher<String>

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        locationGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] ?: locationGranted
        motionGranted = result[Manifest.permission.ACTIVITY_RECOGNITION] ?: motionGranted
        switchLocation.isChecked = locationGranted
        switchMotion.isChecked = motionGranted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionPrefs = getSharedPreferences("user_session", MODE_PRIVATE)
        val isLoggedIn = sessionPrefs.getBoolean("isLoggedIn", false)

        if (isLoggedIn) {
            val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
            val userId = sharedPref.getString("USER_ID", null)

            if (!userId.isNullOrEmpty()) {
                startActivity(Intent(this, Homepage::class.java).apply {
                    putExtra("USER_ID", userId)
                })
                finish()
                return
            } else {
                sessionPrefs.edit().clear().apply()
            }
        }

        setContentView(R.layout.activity_main)

        val etName = findViewById<EditText>(R.id.etName)
        val etAge = findViewById<EditText>(R.id.etAge)
        val etWeight = findViewById<EditText>(R.id.etWeight)
        val startBtn = findViewById<Button>(R.id.start_journey)
        val radioGroup = findViewById<RadioGroup>(R.id.rgFitness)
        uploadBtn = findViewById(R.id.btnUploadPhoto)

        var fitnessLevel = ""
        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            val selectedRadio = findViewById<RadioButton>(checkedId)
            fitnessLevel = selectedRadio?.text?.toString() ?: ""
        }

        // 🔥 LOAD SAVED IMAGE
        val savedPic = getSharedPreferences("profile", MODE_PRIVATE)
            .getString("profilepic", null)

        if (savedPic != null) {
            profilepic = savedPic
            uploadBtn.text = "Photo Uploaded ✅"
        }

        // 🔥 IMAGE PICKER (CORRECT PLACE)
        pickImageLauncher = registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {

                uploadBtn.text = "Uploading..."

                val tempUserId = getSharedPreferences("UserPrefs", MODE_PRIVATE)
                    .getString("USER_ID", "temp_user")

                try {
                    val storageRef = com.google.firebase.storage.FirebaseStorage
                        .getInstance()
                        .reference
                        .child("profile_images/$tempUserId.jpg")

                    storageRef.putFile(uri)
                        .addOnSuccessListener {
                            storageRef.downloadUrl.addOnSuccessListener { downloadUri ->

                                profilepic = downloadUri.toString()

                                // save locally
                                getSharedPreferences("profile", MODE_PRIVATE)
                                    .edit()
                                    .putString("profilepic", profilepic)
                                    .apply()

                                // firebase update (safe)
                                tempUserId?.let {
                                    FirebaseFirestore.getInstance()
                                        .collection("users")
                                        .document(it)
                                        .update("profilepic", profilepic)
                                }

                                uploadBtn.text = "Photo Uploaded ✅"
                            }
                        }
                        .addOnFailureListener {
                            uploadBtn.text = "Upload Failed ❌"
                        }

                } catch (e: Exception) {
                    uploadBtn.text = "Upload Failed ❌"
                }
            }
        }

        // 🔥 CLICK TO PICK IMAGE
        uploadBtn.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // 🔥 START BUTTON
        startBtn.setOnClickListener {

            val name = etName.text.toString().trim()
            val ageStr = etAge.text.toString().trim()
            val weightStr = etWeight.text.toString().trim()

            if (name.isEmpty() || ageStr.isEmpty() || weightStr.isEmpty() || fitnessLevel.isEmpty()) {
                Toast.makeText(this, "Fill all details!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userId = FirebaseDatabase.getInstance()
                .getReference("Users")
                .push().key ?: "user_${System.currentTimeMillis()}"

            getSharedPreferences("user_session", MODE_PRIVATE)
                .edit().putBoolean("isLoggedIn", true).apply()

            getSharedPreferences("UserPrefs", Context.MODE_PRIVATE).edit()
                .putString("USER_ID", userId)
                .putString("USER_NAME", name)
                .putString("USER_AGE", ageStr)
                .putString("USER_WEIGHT", weightStr)
                .putString("USER_FITNESS", fitnessLevel)
                .apply()

            val userMap = hashMapOf(
                "uid" to userId,
                "fullName" to name,
                "is_running" to false,
                "profilepic" to (profilepic ?: "")
            )

            FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .set(userMap)

            startActivity(Intent(this, Homepage::class.java).apply {
                putExtra("USER_ID", userId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }

    private fun isPermissionGranted(perm: String) =
        ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
}