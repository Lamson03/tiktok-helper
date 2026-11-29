package com.helper.tiktokauto

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvQueueStatus: TextView

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            val loaded = QueueRepository.loadFromFolder(this, uri)
            updateStatusText()
            Toast.makeText(this, "Berhasil memuat $loaded bahan aman!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvQueueStatus = findViewById(R.id.tvQueueStatus)
        updateStatusText()

        findViewById<Button>(R.id.btnPickAssetsFolder).setOnClickListener {
            folderPicker.launch(null)
        }

        findViewById<Button>(R.id.btnGrantOverlay).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivity(intent)
            } else {
                Toast.makeText(this, "Izin Overlay sudah aktif!", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnGrantAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnStartFloating).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin tombol melayang terlebih dahulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val serviceIntent = Intent(this, FloatingControlService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }

            // Buka aplikasi TikTok resmi jika terinstal
            val tiktokIntent = packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")
                ?: packageManager.getLaunchIntentForPackage("com.ss.android.ugc.trill")
            if (tiktokIntent != null) {
                startActivity(tiktokIntent)
            } else {
                Toast.makeText(this, "Tombol aktif! Silakan buka aplikasi TikTok.", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnResetQueue).setOnClickListener {
            QueueRepository.clear()
            updateStatusText()
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatusText()
    }

    private fun updateStatusText() {
        tvQueueStatus.text = "Antrean Bahan: ${QueueRepository.getCount()} item siap post"
    }
}