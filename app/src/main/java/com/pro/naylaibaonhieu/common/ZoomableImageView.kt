package com.pro.naylaibaonhieu.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.PointF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val drawMatrix = Matrix()
    private val matrixValues = FloatArray(9)

    private var baseScale = 1f
    private var currentZoom = 1f
    private val minZoom = 1f
    private val maxZoom = 4f

    private val lastTouch = PointF()
    private var isDragging = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val factor = detector.scaleFactor
                val targetZoom = (currentZoom * factor).coerceIn(minZoom, maxZoom)
                val appliedFactor = targetZoom / currentZoom
                currentZoom = targetZoom
                drawMatrix.postScale(appliedFactor, appliedFactor, detector.focusX, detector.focusY)
                fixTranslation()
                imageMatrix = drawMatrix
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                val targetZoom = if (currentZoom > 1.5f) 1f else 2.5f
                val factor = targetZoom / currentZoom
                currentZoom = targetZoom
                drawMatrix.postScale(factor, factor, e.x, e.y)
                fixTranslation()
                imageMatrix = drawMatrix
                return true
            }
        }
    )

    init {
        scaleType = ScaleType.MATRIX
    }

    override fun setImageBitmap(bm: Bitmap?) {
        super.setImageBitmap(bm)
        post { fitToView() }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        fitToView()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouch.set(event.x, event.y)
                isDragging = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging && !scaleDetector.isInProgress && currentZoom > 1f) {
                    val dx = event.x - lastTouch.x
                    val dy = event.y - lastTouch.y
                    drawMatrix.postTranslate(dx, dy)
                    fixTranslation()
                    imageMatrix = drawMatrix
                    lastTouch.set(event.x, event.y)
                }
            }
            MotionEvent.ACTION_UP -> {
                isDragging = false
                performClick()
            }
            MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remainingIndex = if (event.actionIndex == 0) 1 else 0
                if (remainingIndex < event.pointerCount) {
                    lastTouch.set(event.getX(remainingIndex), event.getY(remainingIndex))
                }
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun fitToView() {
        val d = drawable ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        val imgW = d.intrinsicWidth.toFloat()
        val imgH = d.intrinsicHeight.toFloat()
        if (viewW <= 0f || viewH <= 0f || imgW <= 0f || imgH <= 0f) return

        val scale = minOf(viewW / imgW, viewH / imgH)
        baseScale = scale
        currentZoom = 1f

        val redundantX = (viewW - imgW * scale) / 2f
        val redundantY = (viewH - imgH * scale) / 2f

        drawMatrix.reset()
        drawMatrix.postScale(scale, scale)
        drawMatrix.postTranslate(redundantX, redundantY)
        imageMatrix = drawMatrix
    }

    private fun fixTranslation() {
        val d = drawable ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        if (viewW <= 0f || viewH <= 0f) return

        drawMatrix.getValues(matrixValues)
        val transX = matrixValues[Matrix.MTRANS_X]
        val transY = matrixValues[Matrix.MTRANS_Y]
        val contentW = d.intrinsicWidth * baseScale * currentZoom
        val contentH = d.intrinsicHeight * baseScale * currentZoom

        val fixX = calculateTranslationFix(transX, viewW, contentW)
        val fixY = calculateTranslationFix(transY, viewH, contentH)

        if (fixX != 0f || fixY != 0f) {
            drawMatrix.postTranslate(fixX, fixY)
        }
    }

    private fun calculateTranslationFix(trans: Float, viewSize: Float, contentSize: Float): Float {
        return if (contentSize <= viewSize) {
            val centered = (viewSize - contentSize) / 2f
            centered - trans
        } else {
            when {
                trans > 0f -> -trans
                trans + contentSize < viewSize -> viewSize - (trans + contentSize)
                else -> 0f
            }
        }
    }
}
