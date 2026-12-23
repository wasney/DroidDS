package com.aynthor.simulator.input

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class VirtualDpadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onKeyEvent: ((keyCode: Int, isDown: Boolean) -> Unit)? = null
    var fourWayOnly: Boolean = false

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var upPressed = false
    private var downPressed = false
    private var leftPressed = false
    private var rightPressed = false

    private val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
    private val upRect = RectF()
    private val downRect = RectF()
    private val leftRect = RectF()
    private val rightRect = RectF()
    private val centerRect = RectF()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#242429")
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#484852")
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4C9AFF")
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D0D0D8")
        textSize = 10f * density
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val size = minOf(w, h) * 0.9f
        val cx = w / 2f
        val cy = h / 2f
        val arm = size / 3f
        val halfArm = arm / 2f
        val r = 5.5f * density
        val textOffset = 3.5f * density

        // Up
        upRect.set(cx - halfArm, cy - size / 2f, cx + halfArm, cy - halfArm)
        canvas.drawRoundRect(upRect, r, r, if (upPressed) activePaint else bgPaint)
        canvas.drawRoundRect(upRect, r, r, borderPaint)
        canvas.drawText("▲", cx, upRect.centerY() + textOffset, labelPaint)

        // Down
        downRect.set(cx - halfArm, cy + halfArm, cx + halfArm, cy + size / 2f)
        canvas.drawRoundRect(downRect, r, r, if (downPressed) activePaint else bgPaint)
        canvas.drawRoundRect(downRect, r, r, borderPaint)
        canvas.drawText("▼", cx, downRect.centerY() + textOffset, labelPaint)

        // Left
        leftRect.set(cx - size / 2f, cy - halfArm, cx - halfArm, cy + halfArm)
        canvas.drawRoundRect(leftRect, r, r, if (leftPressed) activePaint else bgPaint)
        canvas.drawRoundRect(leftRect, r, r, borderPaint)
        canvas.drawText("◀", leftRect.centerX(), cy + textOffset, labelPaint)

        // Right
        rightRect.set(cx + halfArm, cy - halfArm, cx + size / 2f, cy + halfArm)
        canvas.drawRoundRect(rightRect, r, r, if (rightPressed) activePaint else bgPaint)
        canvas.drawRoundRect(rightRect, r, r, borderPaint)
        canvas.drawText("▶", rightRect.centerX(), cy + textOffset, labelPaint)

        // Center
        centerRect.set(cx - halfArm, cy - halfArm, cx + halfArm, cy + halfArm)
        canvas.drawRect(centerRect, bgPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val tx = event.getX(idx)
                val ty = event.getY(idx)
                val maxHitR = minOf(width, height) * 0.52f
                if (event.actionMasked == MotionEvent.ACTION_DOWN &&
                    hypot(tx - width / 2f, ty - height / 2f) > maxHitR
                ) {
                    return false
                }
                parent?.requestDisallowInterceptTouchEvent(true)
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                    activePointerId = event.getPointerId(idx)
                    updateDirection(tx, ty)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = event.findPointerIndex(activePointerId)
                if (idx >= 0) {
                    updateDirection(event.getX(idx), event.getY(idx))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val idx = event.actionIndex
                val isFinalUp = event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL
                if (isFinalUp || event.getPointerId(idx) == activePointerId) {
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    setDirections(false, false, false, false)
                }
            }
        }
        return true
    }

    private fun updateDirection(x: Float, y: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val dx = x - cx
        val dy = y - cy
        val deadzone = minOf(width, height) * 0.06f
        if (hypot(dx, dy) < deadzone) {
            setDirections(false, false, false, false)
            return
        }
        if (fourWayOnly) {
            if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                setDirections(u = false, d = false, l = dx < 0f, r = dx >= 0f)
            } else {
                setDirections(u = dy < 0f, d = dy >= 0f, l = false, r = false)
            }
            return
        }
        val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
        // 8-way directional sectors with slightly crisper cardinal zones (30 deg diagonals)
        val r = angle > -60.0 && angle < 60.0
        val d = angle > 30.0 && angle < 150.0
        val l = angle > 120.0 || angle < -120.0
        val u = angle < -30.0 && angle > -150.0
        setDirections(u, d, l, r)
    }

    private fun setDirections(u: Boolean, d: Boolean, l: Boolean, r: Boolean) {
        var changed = false
        // Always send releases (ACTION_UP) before new presses (ACTION_DOWN)
        if (!u && upPressed) {
            upPressed = false
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_UP, false)
        }
        if (!d && downPressed) {
            downPressed = false
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_DOWN, false)
        }
        if (!l && leftPressed) {
            leftPressed = false
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_LEFT, false)
        }
        if (!r && rightPressed) {
            rightPressed = false
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_RIGHT, false)
        }

        if (u && !upPressed) {
            upPressed = true
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_UP, true)
        }
        if (d && !downPressed) {
            downPressed = true
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_DOWN, true)
        }
        if (l && !leftPressed) {
            leftPressed = true
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_LEFT, true)
        }
        if (r && !rightPressed) {
            rightPressed = true
            changed = true
            onKeyEvent?.invoke(KeyEvent.KEYCODE_DPAD_RIGHT, true)
        }
        if (changed) {
            invalidate()
        }
    }

    fun applyTheme(isLight: Boolean) {
        bgPaint.color = Color.parseColor(if (isLight) "#E4E4E7" else "#242429")
        borderPaint.color = Color.parseColor(if (isLight) "#A1A1AA" else "#484852")
        labelPaint.color = Color.parseColor(if (isLight) "#27272A" else "#D0D0D8")
        invalidate()
    }

    override fun onDetachedFromWindow() {
        setDirections(false, false, false, false)
        activePointerId = MotionEvent.INVALID_POINTER_ID
        super.onDetachedFromWindow()
    }
}

class VirtualThumbstickView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onStickMove: ((axisX: Float, axisY: Float) -> Unit)? = null

    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var anchorX = 0f
    private var anchorY = 0f
    private var knobX = 0f
    private var knobY = 0f
    private var lastSentX = 0f
    private var lastSentY = 0f

    private val density = context.resources.displayMetrics.density.coerceAtLeast(1f)

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1D1D22")
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#484852")
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#52525E")
        style = Paint.Style.FILL
    }
    private val knobActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4C9AFF")
        style = Paint.Style.FILL
    }

    private fun computeOuterRadius(): Float {
        val minDim = minOf(width, height).toFloat()
        if (minDim <= 0f) return 0f
        val halfMin = minDim * 0.46f
        return (minDim * 0.40f).coerceAtMost(halfMin)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        anchorX = w / 2f
        anchorY = h / 2f
        knobX = anchorX
        knobY = anchorY
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val outerR = computeOuterRadius()
        if (outerR <= 0f) return
        val knobR = outerR * 0.42f

        canvas.drawCircle(anchorX, anchorY, outerR, basePaint)
        canvas.drawCircle(anchorX, anchorY, outerR, ringPaint)
        canvas.drawCircle(
            knobX,
            knobY,
            knobR,
            if (activePointerId != MotionEvent.INVALID_POINTER_ID) knobActivePaint else knobPaint
        )
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val outerR = computeOuterRadius()
        val maxDist = outerR * 0.92f

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val tx = event.getX(idx)
                val ty = event.getY(idx)
                if (event.actionMasked == MotionEvent.ACTION_DOWN &&
                    hypot(tx - width / 2f, ty - height / 2f) > outerR * 1.12f
                ) {
                    return false
                }
                parent?.requestDisallowInterceptTouchEvent(true)
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                    activePointerId = event.getPointerId(idx)
                    // Locked-in-place center
                    anchorX = width / 2f
                    anchorY = height / 2f
                    updateStick(tx, ty, maxDist)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = event.findPointerIndex(activePointerId)
                if (idx >= 0) {
                    updateStick(event.getX(idx), event.getY(idx), maxDist)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val idx = event.actionIndex
                val isFinalUp = event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL
                if (isFinalUp || event.getPointerId(idx) == activePointerId) {
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    anchorX = width / 2f
                    anchorY = height / 2f
                    knobX = anchorX
                    knobY = anchorY
                    emitIfChanged(0f, 0f)
                    invalidate()
                }
            }
        }
        return true
    }

    private fun updateStick(x: Float, y: Float, maxDist: Float) {
        if (maxDist <= 0f) return
        val dx = x - anchorX
        val dy = y - anchorY
        val dist = hypot(dx, dy)
        val deadzone = maxDist * 0.06f

        val nx: Float
        val ny: Float
        if (dist <= deadzone) {
            knobX = x
            knobY = y
            nx = 0f
            ny = 0f
        } else if (dist > maxDist) {
            val angle = atan2(dy, dx)
            knobX = anchorX + cos(angle) * maxDist
            knobY = anchorY + sin(angle) * maxDist
            nx = cos(angle)
            ny = sin(angle)
        } else {
            knobX = x
            knobY = y
            nx = (dx / maxDist).coerceIn(-1f, 1f)
            ny = (dy / maxDist).coerceIn(-1f, 1f)
        }
        emitIfChanged(nx, ny)
        invalidate()
    }

    private fun emitIfChanged(nx: Float, ny: Float) {
        if (nx != lastSentX || ny != lastSentY) {
            lastSentX = nx
            lastSentY = ny
            onStickMove?.invoke(nx, ny)
        }
    }

    fun applyTheme(isLight: Boolean) {
        basePaint.color = Color.parseColor(if (isLight) "#E4E4E7" else "#1D1D22")
        ringPaint.color = Color.parseColor(if (isLight) "#A1A1AA" else "#484852")
        knobPaint.color = Color.parseColor(if (isLight) "#71717A" else "#52525E")
        invalidate()
    }

    override fun onDetachedFromWindow() {
        activePointerId = MotionEvent.INVALID_POINTER_ID
        anchorX = width / 2f
        anchorY = height / 2f
        knobX = anchorX
        knobY = anchorY
        emitIfChanged(0f, 0f)
        super.onDetachedFromWindow()
    }
}

class VirtualFaceButtonsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onKeyEvent: ((keyCode: Int, isDown: Boolean) -> Unit)? = null

    private data class FaceBtn(
        var label: String,
        var keyCode: Int,
        var color: Int,
        var cx: Float = 0f,
        var cy: Float = 0f,
        var radius: Float = 0f
    )

    // Order: [0]=Top, [1]=Right, [2]=Bottom, [3]=Left
    private val buttons = listOf(
        FaceBtn("Y", KeyEvent.KEYCODE_BUTTON_Y, Color.parseColor("#EAB308")),
        FaceBtn("B", KeyEvent.KEYCODE_BUTTON_B, Color.parseColor("#EF4444")),
        FaceBtn("A", KeyEvent.KEYCODE_BUTTON_A, Color.parseColor("#22C55E")),
        FaceBtn("X", KeyEvent.KEYCODE_BUTTON_X, Color.parseColor("#3B82F6"))
    )

    var isXboxLayout: Boolean = true
        set(value) {
            field = value
            if (value) {
                // Xbox / GameSir: Top=Y, Right=B, Bottom=A, Left=X
                buttons[0].apply { label = "Y"; keyCode = KeyEvent.KEYCODE_BUTTON_Y; color = Color.parseColor("#EAB308") }
                buttons[1].apply { label = "B"; keyCode = KeyEvent.KEYCODE_BUTTON_B; color = Color.parseColor("#EF4444") }
                buttons[2].apply { label = "A"; keyCode = KeyEvent.KEYCODE_BUTTON_A; color = Color.parseColor("#22C55E") }
                buttons[3].apply { label = "X"; keyCode = KeyEvent.KEYCODE_BUTTON_X; color = Color.parseColor("#3B82F6") }
            } else {
                // Nintendo: Top=X, Right=A, Bottom=B, Left=Y
                buttons[0].apply { label = "X"; keyCode = KeyEvent.KEYCODE_BUTTON_X; color = Color.parseColor("#3B82F6") }
                buttons[1].apply { label = "A"; keyCode = KeyEvent.KEYCODE_BUTTON_A; color = Color.parseColor("#EF4444") }
                buttons[2].apply { label = "B"; keyCode = KeyEvent.KEYCODE_BUTTON_B; color = Color.parseColor("#EAB308") }
                buttons[3].apply { label = "Y"; keyCode = KeyEvent.KEYCODE_BUTTON_Y; color = Color.parseColor("#22C55E") }
            }
            pointerToKey.clear()
            recomputeActiveKeys()
        }

    private val pointerToKey = mutableMapOf<Int, Int>()
    private val activeKeys = mutableSetOf<Int>()

    private val density = context.resources.displayMetrics.density.coerceAtLeast(1f)

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#242429")
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#484852")
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 11f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cx = w / 2f
        val cy = h / 2f
        val spread = minOf(w, h) * 0.29f
        val r = minOf(w, h) * 0.16f

        buttons[0].apply { this.cx = cx; this.cy = cy - spread; radius = r } // X (Top)
        buttons[1].apply { this.cx = cx + spread; this.cy = cy; radius = r } // A (Right)
        buttons[2].apply { this.cx = cx; this.cy = cy + spread; radius = r } // B (Bottom)
        buttons[3].apply { this.cx = cx - spread; this.cy = cy; radius = r } // Y (Left)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val textOffset = 4f * density
        for (btn in buttons) {
            val isPressed = activeKeys.contains(btn.keyCode)
            if (isPressed) {
                activePaint.color = btn.color
                canvas.drawCircle(btn.cx, btn.cy, btn.radius, activePaint)
            } else {
                canvas.drawCircle(btn.cx, btn.cy, btn.radius, bgPaint)
            }
            canvas.drawCircle(btn.cx, btn.cy, btn.radius, borderPaint)
            canvas.drawText(btn.label, btn.cx, btn.cy + textOffset, textPaint)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val pid = event.getPointerId(idx)
                val hit = findButtonAt(event.getX(idx), event.getY(idx), 1.45f)
                if (hit == null && event.actionMasked == MotionEvent.ACTION_DOWN) {
                    return false
                }
                parent?.requestDisallowInterceptTouchEvent(true)
                if (hit != null) {
                    pointerToKey[pid] = hit.keyCode
                    recomputeActiveKeys()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pid = event.getPointerId(i)
                    val currentKey = pointerToKey[pid]
                    if (currentKey != null) {
                        val currentBtn = buttons.firstOrNull { it.keyCode == currentKey }
                        if (currentBtn != null && hypot(event.getX(i) - currentBtn.cx, event.getY(i) - currentBtn.cy) <= currentBtn.radius * 2.4f) {
                            continue
                        }
                    }
                    val hit = findButtonAt(event.getX(i), event.getY(i), 1.85f)
                    if (hit != null) {
                        pointerToKey[pid] = hit.keyCode
                    } else {
                        pointerToKey.remove(pid)
                    }
                }
                recomputeActiveKeys()
            }
            MotionEvent.ACTION_UP -> {
                pointerToKey.clear()
                recomputeActiveKeys()
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val pid = event.getPointerId(event.actionIndex)
                pointerToKey.remove(pid)
                recomputeActiveKeys()
            }
            MotionEvent.ACTION_CANCEL -> {
                pointerToKey.clear()
                recomputeActiveKeys()
            }
        }
        return true
    }

    private fun findButtonAt(x: Float, y: Float, multiplier: Float = 1.85f): FaceBtn? {
        return buttons
            .filter { hypot(x - it.cx, y - it.cy) <= it.radius * multiplier }
            .minByOrNull { hypot(x - it.cx, y - it.cy) }
    }

    private fun recomputeActiveKeys() {
        val newKeys = pointerToKey.values.toSet()
        if (newKeys == activeKeys) return
        for (k in activeKeys - newKeys) {
            onKeyEvent?.invoke(k, false)
        }
        for (k in newKeys - activeKeys) {
            onKeyEvent?.invoke(k, true)
        }
        activeKeys.clear()
        activeKeys.addAll(newKeys)
        invalidate()
    }

    fun applyTheme(isLight: Boolean) {
        bgPaint.color = Color.parseColor(if (isLight) "#E4E4E7" else "#242429")
        borderPaint.color = Color.parseColor(if (isLight) "#A1A1AA" else "#484852")
        textPaint.color = Color.parseColor(if (isLight) "#18181B" else "#FFFFFF")
        invalidate()
    }

    override fun onDetachedFromWindow() {
        pointerToKey.clear()
        recomputeActiveKeys()
        super.onDetachedFromWindow()
    }
}

class VirtualButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var keyCode: Int = KeyEvent.KEYCODE_UNKNOWN
    var label: String = ""
        set(value) {
            field = value
            invalidate()
        }
    var onKeyEvent: ((keyCode: Int, isDown: Boolean) -> Unit)? = null

    private var isPressedState = false
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
    private val drawRect = RectF()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#242429")
        style = Paint.Style.FILL
    }
    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4C9AFF")
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#484852")
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E8E8F0")
        textSize = 9.5f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = 1.5f * density
        val radius = 6f * density
        drawRect.set(inset, inset, width - inset, height - inset)
        canvas.drawRoundRect(drawRect, radius, radius, if (isPressedState) activePaint else bgPaint)
        canvas.drawRoundRect(drawRect, radius, radius, borderPaint)
        canvas.drawText(label, width / 2f, height / 2f + 3.2f * density, textPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) {
                    activePointerId = event.getPointerId(event.actionIndex)
                    setPressedState(true)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val pid = event.getPointerId(event.actionIndex)
                val isFinalUp = event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL
                if (isFinalUp || pid == activePointerId) {
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    setPressedState(false)
                }
            }
        }
        return true
    }

    private fun setPressedState(down: Boolean) {
        if (isPressedState != down && keyCode != KeyEvent.KEYCODE_UNKNOWN) {
            isPressedState = down
            onKeyEvent?.invoke(keyCode, down)
            invalidate()
        }
    }

    fun applyTheme(isLight: Boolean) {
        bgPaint.color = Color.parseColor(if (isLight) "#E4E4E7" else "#242429")
        borderPaint.color = Color.parseColor(if (isLight) "#A1A1AA" else "#484852")
        textPaint.color = Color.parseColor(if (isLight) "#18181B" else "#E8E8F0")
        invalidate()
    }

    override fun onDetachedFromWindow() {
        setPressedState(false)
        activePointerId = MotionEvent.INVALID_POINTER_ID
        super.onDetachedFromWindow()
    }
}
