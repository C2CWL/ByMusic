package com.sosauce.chocola.app

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.sosauce.chocola.core.presentation.player.LyricsDisplayStore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LockscreenLyricsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density
        val lyricsView = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = 22f
            setBackgroundColor(Color.argb(150, 0, 0, 0))
            setPadding(
                (24 * density).toInt(),
                (16 * density).toInt(),
                (24 * density).toInt(),
                (16 * density).toInt()
            )
        }
        setContentView(lyricsView)

        window.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            )
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    LyricsDisplayStore.line.collectLatest { lyricsView.text = it }
                }
                launch {
                    LyricsDisplayStore.lockscreenVisible.collectLatest { visible ->
                        if (!visible) finish()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!LyricsDisplayStore.lockscreenVisible.value) finish()
    }
}
