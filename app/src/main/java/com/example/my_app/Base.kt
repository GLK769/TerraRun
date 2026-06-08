package com.example.my_app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore

open class BaseActivity : AppCompatActivity() {

    private fun navigate(target: Class<*>) {
        if (this::class.java == target) return

        val intent = Intent(this, target)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(intent)
    }

    fun setupBottomNav() {

        findViewById<View>(R.id.btnStartRun)?.setOnClickListener {
            navigate(Homepage::class.java)
        }

        findViewById<View>(R.id.btnFuel)?.setOnClickListener {
            navigate(Fuel::class.java)
        }

        findViewById<View>(R.id.btnRanks)?.setOnClickListener {
            navigate(Leaderboard::class.java)
        }

        findViewById<View>(R.id.btnProfile)?.setOnClickListener {
            navigate(Profile::class.java)
        }
    }

    fun setupUpperNav() {

        val imgProfile = findViewById<ImageView>(R.id.imgProfile)

        val userId = getSharedPreferences("UserPrefs", MODE_PRIVATE)
            .getString("USER_ID", null)

        if (userId != null) {

            FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener { doc ->

                    val url = doc.getString("profilepic")

                    if (!url.isNullOrEmpty()) {
                        Glide.with(this@BaseActivity)
                            .load(url)
                            .circleCrop()
                            .into(imgProfile)
                    } else {
                        imgProfile.setImageResource(R.drawable.profile)
                    }
                }
                .addOnFailureListener {
                    imgProfile.setImageResource(R.drawable.profile)
                }

        } else {
            imgProfile.setImageResource(R.drawable.profile)
        }

        findViewById<View>(R.id.DietCoach)?.setOnClickListener {
            navigate(Chatbot::class.java)
        }
    }
}