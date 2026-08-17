package com.example.infantcryprediction

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

class SplashScreenActivity : AppCompatActivity() {

    private val splashDelay: Long = 3000 // 3 Seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge layout
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_splash_screen)

        // Handle System Insets (Status Bar Padding)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.splashRootLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Apply Heartbeat Pulse Animation to Logo
        val logoImageView = findViewById<ImageView>(R.id.ivSplashLogo)
        val pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse)
        logoImageView.startAnimation(pulseAnimation)

        // Fade in Text Container
        val textContainer = findViewById<LinearLayout>(R.id.llTextContainer)
        textContainer.alpha = 0f
        textContainer.animate()
            .alpha(1f)
            .setDuration(1200)
            .start()

        // Handler to navigate to LoginActivity after 3 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this@SplashScreenActivity, LoginActivity::class.java)
            startActivity(intent)
            finish() // Removes Splash Activity from backstack
        }, splashDelay)
    }
}