package com.example.my_app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore

class Profile : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 🔥 1. SESSION CHECK (Sabse pehle check karo)
        val sessionPrefs = getSharedPreferences("user_session", MODE_PRIVATE)
        val isLoggedIn = sessionPrefs.getBoolean("isLoggedIn", false)

        if (!isLoggedIn) {
            // Agar login nahi hai toh sidha MainActivity pe bhejo aur yahi se wapas ho jao
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return // 🔥 ISKE NICHE WALA KOI CODE EXECUTE NAHI HOGA
        }

        // 🔥 2. CONTENT SET (Sirf tab jab user logged in ho)
        setContentView(R.layout.activity_profile)

        setupBottomNav()
        setupUpperNav()

        val profileName = findViewById<TextView>(R.id.profile_name)
        val profileAge = findViewById<TextView>(R.id.profile_age)
        val profileWeight = findViewById<TextView>(R.id.profile_weight)
        val profileFitness = findViewById<TextView>(R.id.profile_fitness)

        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)

        val name = sharedPref.getString("USER_NAME", "Unknown")
        val age = sharedPref.getString("USER_AGE", "--")
        val weight = sharedPref.getString("USER_WEIGHT", "--")
        val fitness = sharedPref.getString("USER_FITNESS", "--")

        // SAFE SET (Null check ke saath)
        profileName.text = name ?: "Unknown"
        profileAge.text = age ?: "--"
        profileWeight.text = weight ?: "--"
        profileFitness.text = fitness ?: "--"

        val imgProfile = findViewById<ImageView>(R.id.imgProfile)

        val userId = getSharedPreferences("UserPrefs", MODE_PRIVATE)
            .getString("USER_ID", null)

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(userId!!)
            .get()
            .addOnSuccessListener { doc ->

                val url = doc.getString("profilepic")

                if (!url.isNullOrEmpty()) {

                    Glide.with(this)
                        .load(url)
                        .circleCrop()
                        .into(imgProfile)
                }
            }

        val logoutBtn = findViewById<Button>(R.id.btnLogout)

        logoutBtn.setOnClickListener {
            // 1. Session clear karo (Commit use karo, apply nahi)
            val sessionEditor = getSharedPreferences("user_session", MODE_PRIVATE).edit()
            sessionEditor.clear().commit()

            val userEditor = getSharedPreferences("UserPrefs", MODE_PRIVATE).edit()
            userEditor.clear().commit()

            // 2. Redirect to MainActivity
            val intent = Intent(this, MainActivity::class.java)

            // 🔥 YE FLAGS SABSE ZAROORI HAIN: Ye stack ko clean karte hain
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

            startActivity(intent)

            // 3. Current activity ko khatam karo
            finish()
        }
    }
}