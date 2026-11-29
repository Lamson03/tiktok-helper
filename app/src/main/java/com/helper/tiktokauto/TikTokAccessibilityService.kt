package com.helper.tiktokauto

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.random.Random

class TikTokAccessibilityService : AccessibilityService() {

    companion object {
        var instance: TikTokAccessibilityService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isAutomating = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        isAutomating = false
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun startSinglePostFlow(onComplete: (Boolean) -> Unit) {
        if (isAutomating) return
        val job = QueueRepository.popNext()
        if (job == null) {
            onComplete(false)
            return
        }

        isAutomating = true
        val ready = QueueRepository.prepareJobForPosting(this, job)
        if (!ready) {
            isAutomating = false
            onComplete(false)
            return
        }

        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()

        // Cek apakah layar sudah berada di mode Kamera (ada teks PHOTO / TEXT / All effects)
        val alreadyInCamera = findNodeByDescriptionOrText(
            rootInActiveWindow,
            listOf("PHOTO", "TEXT", "All effects", "Add sound")
        ) != null

        val delayBeforeGallery = if (alreadyInCamera) {
            800L
        } else {
            // Jika masih di Beranda/Profil, klik tombol '+' tengah bawah terlebih dahulu
            handler.postDelayed({
                val createNode = findNodeByDescriptionOrText(rootInActiveWindow, listOf("Create", "Buat", "+"))
                if (createNode != null) {
                    performNodeClick(createNode)
                } else {
                    tapScreen(w * 0.50f, h * 0.94f)
                }
            }, 600L)
            2600L
        }

        // Langkah 2: Klik ikon kotak Galeri di pojok kiri bawah layar kamera
        handler.postDelayed({
            val uploadNode = findNodeByDescriptionOrText(rootInActiveWindow, listOf("Upload", "Unggah", "Album", "Gallery"))
            if (uploadNode != null) {
                performNodeClick(uploadNode)
            } else {
                // Koordinat tepat kotak thumbnail foto di pojok kiri bawah (sebelah kiri All effects)
                tapScreen(w * 0.13f, h * 0.90f)
            }

            // Langkah 3: Pilih foto paling atas kiri (terbaru di galeri)
            handler.postDelayed({
                tapScreen(w * 0.18f, h * 0.25f)

                // Langkah 4: Klik 'Next' / 'Berikutnya' pertama
                handler.postDelayed({
                    val nextNode = findNodeByDescriptionOrText(rootInActiveWindow, listOf("Next", "Berikutnya"))
                    if (nextNode != null) {
                        performNodeClick(nextNode)
                    } else {
                        tapScreen(w * 0.85f, h * 0.93f)
                    }

                    // Langkah 5: Klik 'Next' / 'Berikutnya' kedua menuju halaman Caption & Post
                    handler.postDelayed({
                        val nextNode2 = findNodeByDescriptionOrText(rootInActiveWindow, listOf("Next", "Berikutnya"))
                        if (nextNode2 != null) {
                            performNodeClick(nextNode2)
                        }

                        // Langkah 6: Isi Caption ke kotak deskripsi & klik Post
                        handler.postDelayed({
                            fillCaptionNode(rootInActiveWindow, job.caption)

                            handler.postDelayed({
                                val postNode = findNodeByDescriptionOrText(rootInActiveWindow, listOf("Post", "Posting"))
                                if (postNode != null) {
                                    performNodeClick(postNode)
                                } else {
                                    tapScreen(w * 0.78f, h * 0.93f)
                                }
                                isAutomating = false
                                onComplete(true)
                            }, randomDelay(1500, 2200))
                        }, randomDelay(2200, 3000))
                    }, randomDelay(2000, 2800))
                }, randomDelay(1800, 2500))
            }, randomDelay(2000, 2700))
        }, delayBeforeGallery)
    }

    private fun randomDelay(min: Long, max: Long): Long = min + Random.nextLong(max - min)

    private fun findNodeByDescriptionOrText(root: AccessibilityNodeInfo?, keywords: List<String>): AccessibilityNodeInfo? {
        if (root == null) return null
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            for (kw in keywords) {
                if (text.equals(kw, ignoreCase = true) || desc.equals(kw, ignoreCase = true)) {
                    return node
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return null
    }

    private fun fillCaptionNode(root: AccessibilityNodeInfo?, caption: String) {
        if (root == null) return
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.className?.toString()?.contains("EditText") == true || node.isEditable) {
                val args = Bundle()
                args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, caption)
                node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                return
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
    }

    private fun performNodeClick(node: AccessibilityNodeInfo) {
        var curr: AccessibilityNodeInfo? = node
        while (curr != null) {
            if (curr.isClickable) {
                curr.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                return
            }
            curr = curr.parent
        }
    }

    private fun tapScreen(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        dispatchGesture(gesture, null, null)
    }
}
