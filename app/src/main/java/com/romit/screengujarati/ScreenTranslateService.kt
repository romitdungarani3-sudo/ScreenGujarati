package com.romit.screengujarati

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions

class ScreenTranslateService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private var floatingBubble: TextView? = null
    private var resultOverlay: LinearLayout? = null
    private var resultTextView: TextView? = null
    private var isAutoMode = false
    private var lastScannedText = ""
    private val handler = Handler(Looper.getMainLooper())

    private val translator by lazy {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.GUJARATI)
            .build()
        Translation.getClient(options)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (Settings.canDrawOverlays(this)) {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            showFloatingBubble()
        }
    }

    private fun showFloatingBubble() {
        val bubble = TextView(this).apply {
            text = "અ/A"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#00B0FF"))
                setStroke(4, Color.WHITE)
            }
        }

        val params = WindowManager.LayoutParams(
            130, 130,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50
            y = 300
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        bubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(bubble, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (Math.abs(event.rawX - initialTouchX) < 10 && Math.abs(event.rawY - initialTouchY) < 10) {
                        scanAndTranslateScreen()
                    }
                    true
                }
                else -> false
            }
        }

        floatingBubble = bubble
        windowManager.addView(bubble, params)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (isAutoMode) {
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({ scanAndTranslateScreen(isAuto = true) }, 1200)
        }
    }

    private fun scanAndTranslateScreen(isAuto: Boolean = false) {
        val rootNode = rootInActiveWindow ?: return
        val extractedList = mutableListOf<String>()
        extractTextFromNode(rootNode, extractedList)

        val combinedText = extractedList.distinct().joinToString("\n")
        if (combinedText.isBlank()) return
        if (isAuto && combinedText == lastScannedText) return
        lastScannedText = combinedText

        translator.translate(combinedText)
            .addOnSuccessListener { translatedText ->
                showTranslationWindow(translatedText)
            }
    }

    private fun extractTextFromNode(node: AccessibilityNodeInfo?, list: MutableList<String>) {
        if (node == null) return
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty() && text.any { it in 'A'..'Z' || it in 'a'..'z' }) {
            list.add(text)
        }
        for (i in 0 until node.childCount) {
            extractTextFromNode(node.getChild(i), list)
        }
    }

    private fun showTranslationWindow(gujaratiText: String) {
        if (resultOverlay != null) {
            resultTextView?.text = gujaratiText
            return
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(Color.parseColor("#E61A1A1A"))
                setStroke(3, Color.parseColor("#00E5FF"))
            }
        }

        val headerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val btnAuto = Button(this).apply {
            text = if (isAutoMode) "Auto: ON" else "Auto: OFF"
            textSize = 12f
            setOnClickListener {
                isAutoMode = !isAutoMode
                text = if (isAutoMode) "Auto: ON" else "Auto: OFF"
            }
        }

        val btnClose = Button(this).apply {
            text = "બંધ કરો (X)"
            textSize = 12f
            setOnClickListener {
                windowManager.removeView(resultOverlay)
                resultOverlay = null
                isAutoMode = false
            }
        }

        headerLayout.addView(btnAuto)
        headerLayout.addView(btnClose)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 600
            )
        }

        val textView = TextView(this).apply {
            text = gujaratiText
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, 16, 0, 0)
        }

        scrollView.addView(textView)
        container.addView(headerLayout)
        container.addView(scrollView)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM
            y = 100
        }

        resultTextView = textView
        resultOverlay = container
        windowManager.addView(container, params)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        floatingBubble?.let { windowManager.removeView(it) }
        resultOverlay?.let { windowManager.removeView(it) }
    }
}
