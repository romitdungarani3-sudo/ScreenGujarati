package com.romit.screengujarati

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val statusText = findViewById<TextView>(R.id.statusText)
        val btnDownload = findViewById<Button>(R.id.btnDownloadModel)
        val btnOverlay = findViewById<Button>(R.id.btnOverlayPerm)
        val btnAccess = findViewById<Button>(R.id.btnAccessPerm)

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.GUJARATI)
            .build()
        val translator = Translation.getClient(options)

        btnDownload.setOnClickListener {
            statusText.text = "મોડેલ ડાઉનલોડ થઈ રહ્યું છે (આશરે 30MB)..."
            val conditions = DownloadConditions.Builder().build()
            translator.downloadModelIfNeeded(conditions)
                .addOnSuccessListener {
                    statusText.text = "મોડેલ સ્ટેટસ: તૈયાર છે! (ઓફલાઇન કામ કરશે)"
                    Toast.makeText(this, "ગુજરાતી મોડેલ ડાઉનલોડ થઈ ગયું!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    statusText.text = "ભૂલ: ${e.message}"
                }
        }

        btnOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivity(intent)
            } else {
                Toast.makeText(this, "ફ્લોટિંગ પરમિશન પહેલેથી ચાલુ છે", Toast.LENGTH_SHORT).show()
            }
        }

        btnAccess.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }
    }
}
