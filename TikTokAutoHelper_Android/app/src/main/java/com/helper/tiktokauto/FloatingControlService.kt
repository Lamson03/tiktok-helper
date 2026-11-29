package com.helper.tiktokauto

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat

class FloatingControlService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_floating, null)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 260
        }

        val tvTitle = overlayView.findViewById<TextView>(R.id.tvBubbleTitle)
        val btnAutoPost = overlayView.findViewById<Button>(R.id.btnAutoPostOne)
        val btnPrepManual = overlayView.findViewById<Button>(R.id.btnPrepNextManual)
        val btnClose = overlayView.findViewById<Button>(R.id.btnCloseBubble)

        fun updateTitle() {
            tvTitle.text = "TikTok Helper (${QueueRepository.getCount()})"
        }
        updateTitle()

        // Drag bubble
        overlayView.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(overlayView, params)
                        return true
                    }
                }
                return false
            }
        })

        btnAutoPost.setOnClickListener {
            val service = TikTokAccessibilityService.instance
            if (service == null) {
                Toast.makeText(this, "Aktifkan Accessibility Service dulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (QueueRepository.getCount() == 0) {
                Toast.makeText(this, "Antrean bahan habis!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnAutoPost.isEnabled = false
            service.startSinglePostFlow { ok ->
                btnAutoPost.isEnabled = true
                updateTitle()
                Toast.makeText(this, if (ok) "Selesai 1 Post!" else "Gagal memproses bahan", Toast.LENGTH_SHORT).show()
            }
        }

        btnPrepManual.setOnClickListener {
            val job = QueueRepository.popNext()
            if (job == null) {
                Toast.makeText(this, "Antrean habis!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val ok = QueueRepository.prepareJobForPosting(this, job)
            updateTitle()
            Toast.makeText(
                this,
                if (ok) "Foto masuk Galeri & Caption di-Copy!" else "Gagal menyiapkan foto",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnClose.setOnClickListener {
            stopSelf()
        }

        windowManager.addView(overlayView, params)
    }

    private fun startForegroundNotification() {
        val channelId = "tiktok_helper_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "TikTok Helper Overlay", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("TikTok Auto Helper Aktif")
            .setContentText("Tombol melayang siap digunakan di TikTok.")
            .setSmallIcon(android.R.drawable.ic_menu_upload)
            .build()
        startForeground(101, notification)
    }

    override fun onDestroy() {
        if (::overlayView.isInitialized) {
            windowManager.removeView(overlayView)
        }
        super.onDestroy()
    }
}