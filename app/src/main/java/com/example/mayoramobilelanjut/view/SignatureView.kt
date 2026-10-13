package com.example.mayoramobilelanjut.view

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.example.mayoramobilelanjut.util.ImageUtils

class SignatureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        isAntiAlias = true
        color = Color.parseColor("#0F172A")
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 8.0f
    }

    private val path = Path()
    private var bitmap: Bitmap? = null
    private var canvas: Canvas? = null
    private var _hasSignature = false

    init {
        setBackgroundColor(Color.WHITE)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val existingBitmap = bitmap
        if (existingBitmap == null) {
            val newBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val newCanvas = Canvas(newBmp).apply {
                drawColor(Color.WHITE)
            }
            bitmap = newBmp
            canvas = newCanvas
        } else if (existingBitmap.width != w || existingBitmap.height != h) {
            // Keep drawing preserved if dimensions changed during keyboard layout
            val newBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val newCanvas = Canvas(newBmp).apply {
                drawColor(Color.WHITE)
            }
            val srcRect = Rect(0, 0, existingBitmap.width, existingBitmap.height)
            val dstRect = Rect(0, 0, w, h)
            newCanvas.drawBitmap(existingBitmap, srcRect, dstRect, null)
            bitmap = newBmp
            canvas = newCanvas
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        canvas.drawPath(path, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                path.moveTo(x, y)
                path.lineTo(x + 0.1f, y + 0.1f)
                _hasSignature = true
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                path.lineTo(x, y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                canvas?.drawPath(path, paint)
                path.reset()
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
                return true
            }
            else -> return super.onTouchEvent(event)
        }
    }

    fun clear() {
        path.reset()
        _hasSignature = false
        bitmap?.eraseColor(Color.WHITE)
        invalidate()
    }

    fun hasSignature(): Boolean = _hasSignature

    fun getSignatureBitmap(): Bitmap? = bitmap

    fun getSignatureBase64(): String? {
        if (!_hasSignature || bitmap == null) return null
        return ImageUtils.bitmapToPngBase64(bitmap)
    }

    fun setSignatureBase64(base64: String?) {
        if (base64.isNullOrEmpty()) return
        val bmp = ImageUtils.base64ToBitmap(base64) ?: return
        val w = if (width > 0) width else bmp.width
        val h = if (height > 0) height else bmp.height
        val newBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val newCanvas = Canvas(newBmp).apply {
            drawColor(Color.WHITE)
            drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), Rect(0, 0, w, h), null)
        }
        bitmap = newBmp
        canvas = newCanvas
        _hasSignature = true
        invalidate()
    }
}
