package com.example.infantcryprediction

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
//import com.example.infantcryprediction.

// ✅ Removed wrong R import (from another module)

class MainActivity : AppCompatActivity() {

    private lateinit var eip: EditText
    private lateinit var dreg: Button
    private lateinit var sharedPreferences: SharedPreferences

    companion object {
        var serverip: String = ""
        const val SHARED_PREFS = "MyAppPreffs"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main) // ✅ Now works with correct R

        sharedPreferences = getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE)

        eip = findViewById(R.id.sip)
        dreg = findViewById(R.id.con)

        val savedIp = sharedPreferences.getString("eip", "192.168.1.16")
        eip.setText(savedIp)

        dreg.setOnClickListener {
            serverip = eip.text.toString().trim()

            if (serverip.isEmpty()) {
                Toast.makeText(this, "Enter Server IP", Toast.LENGTH_SHORT).show()
                eip.error = "Enter Server IP"
            } else {
                sharedPreferences.edit().putString("eip", serverip).apply()
                startActivity(Intent(this, HomePage::class.java))
            }
        }
    }
}
