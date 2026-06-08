package com.example.my_app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class LoadingScreen : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loading_screen)

        val logo = findViewById<ImageView>(R.id.logo)
        val glow = findViewById<View>(R.id.glowView)

        /* LOGO POP-IN */
        logo.scaleX = 0.7f
        logo.scaleY = 0.7f
        logo.alpha = 0f

        logo.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(800)
            .setInterpolator(OvershootInterpolator())
            .start()

        /* GLOW HEARTBEAT */
        val glowBeat = ObjectAnimator.ofPropertyValuesHolder(
            glow,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.25f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.25f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.3f, 0.9f, 0.3f)
        )

        /* LOGO HEARTBEAT (SYNCED) */
        val logoBeat = ObjectAnimator.ofPropertyValuesHolder(
            logo,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f)
        )

        listOf(glowBeat, logoBeat).forEach {
            it.duration = 700
            it.repeatCount = 6       // ~4–5 seconds
            it.repeatMode = ObjectAnimator.REVERSE
        }

        glowBeat.start()
        logoBeat.start()

        /* AUTO MOVE TO MAIN SCREEN */
        Handler(Looper.getMainLooper()).postDelayed({

            val prefs = getSharedPreferences("user_session", MODE_PRIVATE)
            val isLoggedIn = prefs.getBoolean("isLoggedIn", false)

            if (isLoggedIn) {
                startActivity(Intent(this, Homepage::class.java))
            } else {
                startActivity(Intent(this, MainActivity::class.java))
            }

            finish()

        }, 4500)

    }
}