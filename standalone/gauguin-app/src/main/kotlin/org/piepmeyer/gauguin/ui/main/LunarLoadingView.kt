package org.piepmeyer.gauguin.ui.main

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.piepmeyer.gauguin.ui.lunarDiameter
import kotlin.math.roundToInt

/** Reconstructed from the archived lunar loading animation and its original frame assets. */
class LunarLoadingView(
    context: Context,
    attrs: AttributeSet?,
) : View(context, attrs) {
    private var playback: Job? = null
    private var frames = emptyList<Bitmap>()
    private var position = 0f
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val destination = RectF()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val density = resources.displayMetrics.density
        fun availableDp(spec: Int) = if (MeasureSpec.getMode(spec) == MeasureSpec.UNSPECIFIED) 300
        else (MeasureSpec.getSize(spec) / density).toInt()
        val diameter = (lunarDiameter(availableDp(widthMeasureSpec), availableDp(heightMeasureSpec)) * density).roundToInt()
        setMeasuredDimension(resolveSize(diameter, widthMeasureSpec), resolveSize(diameter, heightMeasureSpec))
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (!isVisible) {
            stopPlayback()
        } else if (playback == null) {
            playback = findViewTreeLifecycleOwner()?.lifecycleScope?.launch(start = CoroutineStart.LAZY) { play() }
            playback?.start()
        }
    }

    override fun onDetachedFromWindow() {
        stopPlayback()
        super.onDetachedFromWindow()
    }

    private fun stopPlayback() {
        val previous = playback
        playback = null
        previous?.cancel()
        frames = emptyList()
        invalidate()
    }

    private suspend fun play() {
        val owner = currentCoroutineContext()[Job]
        try {
            val decoded = withContext(Dispatchers.IO) {
                List(FRAME_COUNT) { index ->
                    ensureActive()
                    val fileName = index.toString().padStart(2, '0')
                    resources.assets.open("salire_lunar/$fileName.png").use {
                        checkNotNull(BitmapFactory.decodeStream(it))
                    }
                }
            }
            if (playback !== owner) return
            frames = decoded
            position = 0f
            invalidate()
            val animator = ValueAnimator.ofFloat(0f, FRAME_COUNT.toFloat()).apply {
                duration = CYCLE_MILLIS
                interpolator = LinearInterpolator()
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.RESTART
                addUpdateListener {
                    position = it.animatedValue as Float
                    invalidate()
                }
            }
            try {
                animator.start()
                awaitCancellation()
            } finally {
                animator.removeAllUpdateListeners()
                animator.cancel()
            }
        } finally {
            if (playback === owner) {
                playback = null
                frames = emptyList()
                invalidate()
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (frames.isEmpty()) return

        val frame = position.toInt()
        val first = frames[frame % FRAME_COUNT]
        val second = frames[(frame + 1) % FRAME_COUNT]
        val scale = minOf(width.toFloat() / first.width, height.toFloat() / first.height)
        val frameWidth = scale * first.width
        val frameHeight = scale * first.height
        val left = (width - frameWidth) / 2
        val top = (height - frameHeight) / 2
        destination.set(left, top, left + frameWidth, top + frameHeight)

        paint.alpha = 255
        canvas.drawBitmap(first, null, destination, paint)
        paint.alpha = ((position - frame) * 255).roundToInt()
        canvas.drawBitmap(second, null, destination, paint)
    }

    private companion object {
        const val FRAME_COUNT = 16

        // 80% of the 2,157 ms baseline speed is approximately 2,696 ms per cycle.
        const val CYCLE_MILLIS = 2696L
    }
}
