package com.example.infantcryprediction

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton

class HomePage : AppCompatActivity() {

    private lateinit var welcomeText: TextView
    private lateinit var btnRedirect: MaterialButton

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge immersive layout
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_home_page)

        welcomeText = findViewById(R.id.welcomeText)
        btnRedirect = findViewById(R.id.btnRedirect)

        welcomeText.text = "Welcome, Parent! 👋"

        // Window insets to handle status bar padding cleanly
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainRootLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        btnRedirect.setOnClickListener {
            startActivity(Intent(this, InfantCryPredictionActivity::class.java))
        }
    }
}