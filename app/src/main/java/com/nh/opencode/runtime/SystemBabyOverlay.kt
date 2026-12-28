package com.nh.opencode.runtime

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.nh.opencode.MainActivity
import com.nh.opencode.R

object SystemBabyOverlay {

    @Volatile
    var isAppInForeground: Boolean = true

    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var avatarView: ImageView? = null
    private var captionView: TextView? = null
    private var lastResId: Int = 0
    private var pendingHideRunnable: Runnable? = null

    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true
    }

    fun updateFromSpeakingState(context: Context, state: BabySpeakingState) {
        val appCtx = context.applicationContext
        mainHandler.post {
            if (isAppInForeground || !canDrawOverlays(appCtx)) {
                hideNow()
                return@post
            }
            if (!state.isSpeaking) {
                scheduleHide(1200L)
                return@post
            }
            cancelScheduledHide()
            ensureOverlayShown(appCtx)
            val targetRes = when {
                state.isBlinking -> R.drawable.baby_blink
                state.mouthLevel >= 2 -> R.drawable.baby_mouth_open
                state.mouthLevel == 1 -> R.drawable.baby_mouth_half
                else -> R.drawable.baby_mouth_closed
            }
            if (targetRes != lastResId) {
                lastResId = targetRes
                avatarView?.setImageResource(targetRes)
            }
            if (state.caption.isNotBlank()) {
                captionView?.text = state.caption
            }
        }
    }

    fun showPersistentAlert(context: Context, title: String, message: String) {
        val appCtx = context.applicationContext
        mainHandler.post {
            if (isAppInForeground || !canDrawOverlays(appCtx)) return@post
            cancelScheduledHide()
            ensureOverlayShown(appCtx)
            avatarView?.setImageResource(R.drawable.baby_mouth_closed)
            lastResId = R.drawable.baby_mouth_closed
            captionView?.text = "$title\n$message"
            scheduleHide(8500L)
        }
    }

    fun hideImmediate() {
        mainHandler.post {
            cancelScheduledHide()
            hideNow()
        }
    }

    private fun scheduleHide(delayMs: Long) {
        cancelScheduledHide()
        val r = Runnable { hideNow() }
        pendingHideRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun cancelScheduledHide() {
        pendingHideRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingHideRunnable = null
    }

    private fun ensureOverlayShown(context: Context) {
        if (rootView != null) return
        runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
            windowManager = wm
            val density = context.resources.displayMetrics.density
            fun dp(v: Int): Int = (v * density).toInt()

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(22).toFloat()
                    setColor(Color.parseColor("#F8FAF9F5"))
                    setStroke(dp(2), Color.parseColor("#111111"))
                }
                elevation = dp(10).toFloat()
            }

            val avatar = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(58), dp(58))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageResource(R.drawable.baby_mouth_closed)
                clipToOutline = true
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setOval(0, 0, view.width, view.height)
                    }
                }
            }
            avatarView = avatar
            card.addView(avatar)

            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(11)
                    marginEnd = dp(8)
                }
            }

            val titleTv = TextView(context).apply {
                text = "NH OpenCode • Baby"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#111111"))
            }
            textCol.addView(titleTv)

            val capTv = TextView(context).apply {
                text = "Working in background..."
                textSize = 12.5f
                setTextColor(Color.parseColor("#1F1E1C"))
                maxLines = 3
                ellipsize = TextUtils.TruncateAt.END
            }
            captionView = capTv
            textCol.addView(capTv)

            val btnRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, 0)
            }

            val openBtn = TextView(context).apply {
                text = "Open App"
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(dp(11), dp(4), dp(11), dp(4))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(10).toFloat()
                    setColor(Color.parseColor("#111111"))
                }
                setOnClickListener {
                    hideNow()
                    runCatching {
                        val intent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        context.startActivity(intent)
                    }
                }
            }
            btnRow.addView(openBtn)

            val closeBtn = TextView(context).apply {
                text = "Close"
                textSize = 11.5f
                setTextColor(Color.parseColor("#6B655E"))
                setPadding(dp(10), dp(4), dp(8), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { marginStart = dp(6) }
                setOnClickListener { hideNow() }
            }
            btnRow.addView(closeBtn)

            textCol.addView(btnRow)
            card.addView(textCol)

            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                dp(320),
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(46)
            }

            wm.addView(card, params)
            rootView = card
        }
    }

    private fun hideNow() {
        runCatching {
            val view = rootView
            if (view != null) {
                windowManager?.removeViewImmediate(view)
            }
        }
        rootView = null
        avatarView = null
        captionView = null
        lastResId = 0
    }
}
