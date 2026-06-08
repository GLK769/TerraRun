package com.example.my_app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity

class Homepage : BaseActivity() {

    private lateinit var videoView: VideoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPref = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        val userId = sharedPref.getString("USER_ID", null)

        if (userId.isNullOrEmpty()) {
            finish()
            return
        }
        setContentView(R.layout.activity_homepage)

        // 🔥 Navigations Setup
        setupBottomNav()
        setupUpperNav()

        // ❌ YAHAN SE WOH CLEAR SESSION AUR STARTACTIVITY WALI LINES HATA DI HAIN

        // 🎥 Background Video
        videoView = findViewById(R.id.bgVideo)
        val uri = Uri.parse("android.resource://$packageName/${R.raw.bg_video}")
        videoView.setVideoURI(uri)

        videoView.setOnPreparedListener { mp ->
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.start()
        }

        val startBtn = findViewById<View>(R.id.startRunBtn)

        startBtn.setOnClickListener {
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100)
                startActivity(Intent(this, GPSrunner::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::videoView.isInitialized) {
            videoView.start()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::videoView.isInitialized) {
            videoView.pause()
        }
    }
}