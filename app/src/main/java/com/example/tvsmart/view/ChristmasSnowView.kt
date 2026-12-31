package com.example.tvsmart.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

/**
 * Vista navideña avanzada estilo bosque nevado con pinos silueteados, cielo nocturno estelar,
 * luces bokeh, destellos dorados, nevada fluida y Santa Claus volando en trineo.
 */
class ChristmasSnowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Particle(
        var x: Float,
        var y: Float,
        var radius: Float,
        var speedY: Float,
        var speedX: Float,
        var alpha: Int,
        var angle: Float,
        var spinSpeed: Float,
        val type: Int // 0 = snowflake, 1 = golden sparkle, 2 = bokeh light
    )

    private val particles = mutableListOf<Particle>()
    private val paintSnow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }
    private val paintSparkle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFD700.toInt()
        style = Paint.Style.FILL
    }
    private val paintBokehRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF3366.toInt()
        style = Paint.Style.FILL
    }
    private val paintBokehGreen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF00E676.toInt()
        style = Paint.Style.FILL
    }
    private val paintBokehGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFAB00.toInt()
        style = Paint.Style.FILL
    }

    // Pinceles para el bosque de pinos nevados
    private val paintDistantPine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF10222E.toInt()
        style = Paint.Style.FILL
    }
    private val paintNearPine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF07121A.toInt()
        style = Paint.Style.FILL
    }

    // Pinceles para Santa y el Trineo
    private val paintSleigh = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD32F2F.toInt()
        style = Paint.Style.FILL
    }
    private val paintReindeer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5D4037.toInt()
        style = Paint.Style.FILL
    }
    private val paintHarness = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFD700.toInt()
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    private val paintRudolphNose = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF1744.toInt()
        style = Paint.Style.FILL
    }
    private val paintRudolphGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x66FF1744.toInt()
        style = Paint.Style.FILL
    }

    private var santaX = -300f
    private var santaY = 150f
    private var santaSpeed = 2.5f

    private var animating = false
    private var windowVisible = true

    // Rutas reutilizadas: evita crear objetos Path en cada fotograma.
    private val distantForestPath = Path()
    private val nearForestPath = Path()
    private val santaPath = Path()
    private var forestWidth = 0f
    private var forestHeight = 0f

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        initParticles(w, h)
        buildForestPaths(w.toFloat(), h.toFloat())
        if (santaX < 0) {
            santaX = -300f
            santaY = h * 0.18f
        }
    }

    private fun initParticles(w: Int, h: Int) {
        particles.clear()
        if (w <= 0 || h <= 0) return

        // 1) Bokeh
        repeat(15) {
            particles.add(
                Particle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * (h * 0.75f),
                    radius = 20f + Random.nextFloat() * 40f,
                    speedY = 0.2f + Random.nextFloat() * 0.4f,
                    speedX = (Random.nextFloat() - 0.5f) * 0.2f,
                    alpha = 20 + Random.nextInt(30),
                    angle = Random.nextFloat() * 360f,
                    spinSpeed = 0.005f + Random.nextFloat() * 0.01f,
                    type = 2
                )
            )
        }

        // 2) Destellos dorados
        repeat(20) {
            particles.add(
                Particle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    radius = 2.5f + Random.nextFloat() * 3.5f,
                    speedY = 0.5f + Random.nextFloat() * 1.5f,
                    speedX = (Random.nextFloat() - 0.5f) * 0.5f,
                    alpha = 100 + Random.nextInt(120),
                    angle = Random.nextFloat() * 360f,
                    spinSpeed = 0.02f + Random.nextFloat() * 0.05f,
                    type = 1
                )
            )
        }

        // 3) Copos de nieve
        repeat(50) {
            particles.add(
                Particle(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    radius = 1.5f + Random.nextFloat() * 3f,
                    speedY = 1f + Random.nextFloat() * 2f,
                    speedX = (Random.nextFloat() - 0.5f) * 0.8f,
                    alpha = 80 + Random.nextInt(160),
                    angle = Random.nextFloat() * 360f,
                    spinSpeed = 0.01f + Random.nextFloat() * 0.03f,
                    type = 0
                )
            )
        }
    }

    fun startAnimation() {
        if (animating) return
        animating = true
        invalidate()
    }

    fun stopAnimation() {
        animating = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startAnimation()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopAnimation()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        windowVisible = visibility == VISIBLE
        if (windowVisible && animating) invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Dibujar bosque de pinos en el fondo (rutas ya calculadas)
        if (forestWidth != w || forestHeight != h) buildForestPaths(w, h)
        canvas.drawPath(distantForestPath, paintDistantPine)
        canvas.drawPath(nearForestPath, paintNearPine)

        // 2. Dibujar nevada, bokeh y destellos
        for (p in particles) {
            p.y += p.speedY
            p.angle += p.spinSpeed
            p.x += p.speedX + sin(p.angle) * 0.4f

            if (p.y > h + 50f) {
                p.y = -50f
                p.x = Random.nextFloat() * w
            }
            if (p.x > w + 50f) {
                p.x = -50f
            } else if (p.x < -50f) {
                p.x = w + 50f
            }

            when (p.type) {
                2 -> {
                    val paint = when (p.x.toInt() % 3) {
                        0 -> paintBokehRed
                        1 -> paintBokehGreen
                        else -> paintBokehGold
                    }
                    paint.alpha = p.alpha
                    canvas.drawCircle(p.x, p.y, p.radius, paint)
                }
                1 -> {
                    paintSparkle.alpha = p.alpha
                    canvas.drawCircle(p.x, p.y, p.radius, paintSparkle)
                }
                else -> {
                    paintSnow.alpha = p.alpha
                    canvas.drawCircle(p.x, p.y, p.radius, paintSnow)
                }
            }
        }

        // 3. Animar y dibujar a Santa Claus en trineo con renos cruzando el cielo nocturno
        santaX += santaSpeed
        if (santaX > w + 350f) {
            santaX = -350f
            santaY = h * (0.12f + Random.nextFloat() * 0.18f)
        }

        drawSantaSleighAndReindeer(canvas, santaX, santaY + sin(santaX * 0.02f) * 6f)

        if (animating && windowVisible) {
            postInvalidateDelayed(FRAME_DELAY_MS)
        }
    }

    private fun buildForestPaths(w: Float, h: Float) {
        forestWidth = w
        forestHeight = h
        val groundY = h * 0.95f

        // Pinos lejanos (siluetas oscuras de fondo)
        distantForestPath.reset()
        distantForestPath.moveTo(0f, h + 30f)
        var currentX = 0f
        while (currentX < w + 60f) {
            val peakH = 100f + (currentX.toInt() % 7) * 15f
            distantForestPath.lineTo(currentX + 30f, groundY - 20f - peakH)
            distantForestPath.lineTo(currentX + 60f, groundY - 10f)
            currentX += 60f
        }
        distantForestPath.lineTo(w, h + 30f)
        distantForestPath.close()

        // Pinos cercanos
        nearForestPath.reset()
        nearForestPath.moveTo(0f, h + 30f)
        currentX = -20f
        while (currentX < w + 80f) {
            val peakH = 130f + ((currentX.toInt() * 3) % 9) * 20f
            nearForestPath.lineTo(currentX + 40f, groundY - peakH)
            nearForestPath.lineTo(currentX + 80f, groundY + 30f)
            currentX += 75f
        }
        nearForestPath.lineTo(w, h + 30f)
        nearForestPath.close()
    }

    private fun drawSantaSleighAndReindeer(canvas: Canvas, startX: Float, startY: Float) {
        // Estela mágica dorada
        canvas.drawCircle(startX - 15f, startY + 12f, 4f, paintSparkle.apply { alpha = 180 })
        canvas.drawCircle(startX - 30f, startY + 8f, 3f, paintSparkle.apply { alpha = 120 })
        canvas.drawCircle(startX - 45f, startY + 14f, 2f, paintSparkle.apply { alpha = 80 })

        // 3 Renos
        for (i in 0..2) {
            val rx = startX + 50f + (i * 35f)
            val ry = startY + (if (i % 2 == 0) -4f else 4f)
            canvas.drawOval(rx, ry, rx + 24f, ry + 12f, paintReindeer)
            canvas.drawCircle(rx + 22f, ry - 6f, 6f, paintReindeer)
            canvas.drawLine(rx + 6f, ry + 12f, rx + 4f, ry + 22f, paintReindeer)
            canvas.drawLine(rx + 18f, ry + 12f, rx + 20f, ry + 22f, paintReindeer)

            if (i == 2) {
                canvas.drawCircle(rx + 27f, ry - 6f, 5f, paintRudolphGlow)
                canvas.drawCircle(rx + 27f, ry - 6f, 2.5f, paintRudolphNose)
            }
        }

        canvas.drawLine(startX + 40f, startY + 10f, startX + 60f, startY + 6f, paintHarness)

        santaPath.reset()
        santaPath.moveTo(startX, startY + 15f)
        santaPath.quadTo(startX + 10f, startY + 28f, startX + 35f, startY + 28f)
        santaPath.lineTo(startX + 45f, startY + 10f)
        santaPath.lineTo(startX + 20f, startY + 10f)
        santaPath.close()
        canvas.drawPath(santaPath, paintSleigh)

        canvas.drawCircle(startX + 25f, startY + 4f, 8f, paintSleigh)
        canvas.drawCircle(startX + 28f, startY - 2f, 3f, paintSnow)
    }

    companion object {
        // La nieve decorativa no necesita 60 fps; limitar el redibujado reduce CPU/GPU.
        private const val FRAME_DELAY_MS = 50L
    }
}
