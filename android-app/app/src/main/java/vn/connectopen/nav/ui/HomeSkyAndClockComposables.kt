package vn.connectopen.nav.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.delay
import vn.connectopen.nav.data.DayPhase
import vn.connectopen.nav.data.WeatherEffect
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight Compose Canvas atmospheric sky layer for CarLauncherActivity:
 * - Moving Sun along a gentle daytime arc (Dawn / Noon / Sunset; hidden at Night)
 * - Live weather overlay (rotating sun rays, drifting clouds, diagonal raindrops, subtle storm glow)
 * - Animated red diamond kite with curved strings & fluttering twin ribbon tails attached to the kids' hands
 * Automatically pauses when [isActive] is false (0% CPU while using Maps/YouTube!).
 */
@Composable
fun HomeDynamicSkyCanvas(
    phase: DayPhase,
    weatherEffect: WeatherEffect,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isActive) return

    val transition = rememberInfiniteTransition(label = "xl7_sky")
    val phaseSec by transition.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f, // 20*PI seamless periodic loop (~62s cycle)
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 62_832, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sky_time"
    )
    val t = phaseSec
    val isNight = phase == DayPhase.NIGHT
    val isRainOrStorm = weatherEffect == WeatherEffect.RAIN || weatherEffect == WeatherEffect.STORM
    val isStorm = weatherEffect == WeatherEffect.STORM

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Subtle overcast tint during rain / storm
        if (isRainOrStorm) {
            drawRect(
                color = if (isStorm) Color(0x520F172A) else Color(0x2D1E293B),
                size = size
            )
        }

        // 2. Time-of-day Sun arc (avoids top-center Art title & centered analog dial)
        if (!isNight) {
            val sunDim = when (weatherEffect) {
                WeatherEffect.SUNNY, WeatherEffect.NONE -> 1.0f
                WeatherEffect.CLOUDY -> 0.56f
                WeatherEffect.RAIN -> 0.25f
                WeatherEffect.STORM -> 0.12f
            }
            val (sunXRatio, sunYRatio, sunRadius, coreColor, rayColor, haloColor) = when (phase) {
                DayPhase.DAWN -> SunSpec(0.22f, 0.45f, h * 0.062f, Color(0xFFFEF08A), Color(0xB8FDBA74), Color(0x70FED7AA))
                DayPhase.NOON -> SunSpec(0.81f, 0.22f, h * 0.064f, Color(0xFFFDE047), Color(0xC7FDE047), Color(0x80FEF08A))
                else -> SunSpec(0.74f, 0.48f, h * 0.070f, Color(0xFFFB923C), Color(0xC7FB923C), Color(0x75FDBA74))
            }
            val sc = Offset(w * sunXRatio, h * sunYRatio)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(haloColor.copy(alpha = haloColor.alpha * sunDim), Color.Transparent),
                    center = sc,
                    radius = sunRadius * 3.1f
                ),
                radius = sunRadius * 3.1f,
                center = sc
            )

            rotate(degrees = (t * 8f) % 360f, pivot = sc) {
                for (i in 0 until 12) {
                    val ang = i * (PI / 6.0)
                    val r1 = sunRadius + h * 0.015f
                    val r2 = sunRadius + h * (if (i % 2 == 0) 0.042f else 0.030f)
                    drawLine(
                        color = rayColor.copy(alpha = rayColor.alpha * sunDim),
                        start = Offset(sc.x + (cos(ang) * r1).toFloat(), sc.y + (sin(ang) * r1).toFloat()),
                        end = Offset(sc.x + (cos(ang) * r2).toFloat(), sc.y + (sin(ang) * r2).toFloat()),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(
                color = coreColor.copy(alpha = sunDim),
                radius = sunRadius,
                center = sc
            )
        }

        // 3. Drifting clouds matched to weather condition
        val cloudCount = when (weatherEffect) {
            WeatherEffect.NONE, WeatherEffect.SUNNY -> 2
            else -> 4
        }
        val cloudColor = when {
            isStorm -> Color(0x88475569)
            weatherEffect == WeatherEffect.RAIN -> Color(0x7E94A3B8)
            isNight -> Color(0x3394A3B8)
            else -> Color(0x8CFFFFFF)
        }
        val cloudDefs = listOf(
            CloudSeed(0.15f, 0.22f, 1.0f, 0.014f),
            CloudSeed(0.70f, 0.30f, 1.15f, 0.011f),
            CloudSeed(0.38f, 0.40f, 0.85f, 0.017f),
            CloudSeed(0.85f, 0.20f, 0.90f, 0.009f)
        )
        for (i in 0 until cloudCount) {
            val cl = cloudDefs[i]
            val speedBoost = if (isStorm) 2.0f else 1.0f
            val cx = (((cl.x0 + (t * cl.speed * speedBoost)) % 1.24f) - 0.12f) * w
            val cy = cl.y0 * h
            val cr = h * 0.042f * cl.scale
            drawCircle(cloudColor, radius = cr * 0.78f, center = Offset(cx - cr * 0.95f, cy + cr * 0.15f))
            drawCircle(cloudColor, radius = cr * 1.02f, center = Offset(cx, cy - cr * 0.22f))
            drawCircle(cloudColor, radius = cr * 0.78f, center = Offset(cx + cr * 1.02f, cy + cr * 0.15f))
            drawRoundRect(
                color = cloudColor,
                topLeft = Offset(cx - cr * 1.0f, cy + cr * 0.05f),
                size = Size(cr * 2.15f, cr * 0.85f),
                cornerRadius = CornerRadius(cr * 0.42f, cr * 0.42f)
            )
        }

        // 4. Subtle distant lightning pulse during storm
        if (isStorm) {
            val flashPhase = t % 4.6f
            if (flashPhase in 4.44f..4.52f) {
                drawRect(color = Color(0x2CF8FAFC), size = size)
            }
        }

        // 5. Flying red diamond kite connected to the two kids' hands on the lower-right hill
        val windAmp = if (isRainOrStorm) 1.55f else 1.0f
        val handA = Offset(w * 0.767f, h * 0.750f)
        val handB = Offset(w * 0.808f, h * 0.744f)
        val kx = w * 0.856f + (sin(t * 0.9f * windAmp) * w * 0.022f) + (cos(t * 0.45f) * w * 0.008f)
        val ky = h * 0.488f + (sin(t * 1.35f * windAmp) * h * 0.028f)
        val kiteCenter = Offset(kx, ky)
        val tiltDeg = (sin(t * 1.1f * windAmp) * 9f) + 7f
        val kScale = h * 0.00285f

        val stringColor = if (isNight) Color(0x6EE2E8F0) else Color(0x88475569)
        listOf(handA, handB).forEachIndexed { idx, hand ->
            val ctrlX = (hand.x + kx) / 2f + sin(t * 1.6f + idx) * w * 0.01f + (if (idx == 0) -w * 0.018f else w * 0.016f)
            val ctrlY = (hand.y + ky) / 2f + h * 0.03f + cos(t * 1.2f) * h * 0.014f
            val path = Path().apply {
                moveTo(hand.x, hand.y)
                quadraticTo(ctrlX, ctrlY, kx + (if (idx == 0) -3f * kScale else 2f * kScale), ky + 10f * kScale)
            }
            drawPath(path, color = stringColor, style = Stroke(width = 1.8f))
        }

        rotate(degrees = tiltDeg, pivot = kiteCenter) {
            val tailColor = when {
                isNight -> Color(0xE8FB7185)
                phase == DayPhase.SUNSET -> Color(0xFFFED7AA)
                else -> Color(0xFFEF4444)
            }
            for (idx in 0..1) {
                val off = if (idx == 0) -1.5f * kScale else 1.5f * kScale
                val tailPath = Path().apply {
                    moveTo(kx + off, ky + 17f * kScale)
                    cubicTo(
                        kx + (10f + sin(t * 3.8f * windAmp + idx) * 6f) * kScale,
                        ky + 26f * kScale,
                        kx + (18f + cos(t * 3.4f * windAmp + idx) * 8f) * kScale,
                        ky + 34f * kScale,
                        kx + (30f + sin(t * 4.2f * windAmp + idx * 1.4f) * 7f) * kScale,
                        ky + (42f + idx * 3f) * kScale
                    )
                }
                drawPath(tailPath, color = tailColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            }

            val diamond = Path().apply {
                moveTo(kx, ky - 18f * kScale)
                lineTo(kx + 14f * kScale, ky - 2f * kScale)
                lineTo(kx, ky + 18f * kScale)
                lineTo(kx - 14f * kScale, ky - 2f * kScale)
                close()
            }
            val rightFacet = Path().apply {
                moveTo(kx, ky - 18f * kScale)
                lineTo(kx + 14f * kScale, ky - 2f * kScale)
                lineTo(kx, ky + 18f * kScale)
                close()
            }
            drawPath(diamond, color = if (isNight) Color(0xFFFB7185) else Color(0xFFE11D48))
            drawPath(rightFacet, color = if (isNight) Color(0xFFFDA4AF) else Color(0xFFF97316))
            drawLine(
                color = Color(0x99FFFFFF),
                start = Offset(kx, ky - 18f * kScale),
                end = Offset(kx, ky + 18f * kScale),
                strokeWidth = 1.4f
            )
            drawLine(
                color = Color(0x99FFFFFF),
                start = Offset(kx - 14f * kScale, ky - 2f * kScale),
                end = Offset(kx + 14f * kScale, ky - 2f * kScale),
                strokeWidth = 1.4f
            )
        }

        // 6. Gentle diagonal raindrops when raining / storming
        if (isRainOrStorm) {
            val count = if (isStorm) 54 else 34
            val rainColor = if (isStorm) Color(0x73E2E8F0) else Color(0x5CE2E8F0)
            val slope = if (isStorm) 0.34f else 0.22f
            val fallSpeed = if (isStorm) 0.92f else 0.65f
            for (i in 0 until count) {
                val seedX = ((i * 137) % 1000) / 1000f
                val seedY = ((i * 293) % 1000) / 1000f
                val ry = ((seedY + t * fallSpeed) % 1.08f) - 0.04f
                val rx = ((seedX - t * fallSpeed * slope * 0.45f) % 1.08f + 1.08f) % 1.08f - 0.04f
                val len = h * (0.032f + (i % 5) * 0.008f)
                val x1 = rx * w
                val y1 = ry * h
                drawLine(
                    color = rainColor,
                    start = Offset(x1, y1),
                    end = Offset(x1 - len * slope, y1 + len),
                    strokeWidth = if (isStorm) 2.2f else 1.7f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private data class SunSpec(
    val xRatio: Float,
    val yRatio: Float,
    val radius: Float,
    val core: Color,
    val ray: Color,
    val halo: Color
)

private data class CloudSeed(
    val x0: Float,
    val y0: Float,
    val scale: Float,
    val speed: Float
)

/**
 * Centered Round Analog Car Dial Clock with all 12 inner numerals (1..12), 60 ticks,
 * date readout, subtle XL7 mark, and smooth orange second hand.
 */
@Composable
fun AnalogCarDialClock(
    isDarkDial: Boolean,
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(isActive) {
        while (isActive) {
            nowMs = System.currentTimeMillis()
            val delayMs = 1_000L - (nowMs % 1_000L)
            delay(delayMs.coerceIn(100L, 1_000L))
        }
    }

    val cal = remember(nowMs) {
        Calendar.getInstance().apply { timeInMillis = nowMs }
    }
    val second = cal.get(Calendar.SECOND).toFloat()
    val minute = cal.get(Calendar.MINUTE).toFloat() + second / 60f
    val hour = (cal.get(Calendar.HOUR) % 12).toFloat() + minute / 60f
    val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "T2"
        Calendar.TUESDAY -> "T3"
        Calendar.WEDNESDAY -> "T4"
        Calendar.THURSDAY -> "T5"
        Calendar.FRIDAY -> "T6"
        Calendar.SATURDAY -> "T7"
        else -> "CN"
    }
    val dateLabel = String.format(
        java.util.Locale.US,
        "%s %02d/%02d",
        dayOfWeek,
        cal.get(Calendar.DAY_OF_MONTH),
        cal.get(Calendar.MONTH) + 1
    )

    val glowPulse = if (isActive) {
        val transition = rememberInfiniteTransition(label = "xl7_glow")
        val p by transition.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "xl7_glow_alpha"
        )
        p
    } else {
        0.85f
    }

    val numPaintCardinal = remember(isDarkDial) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            color = if (isDarkDial) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#020617")
            setShadowLayer(
                if (isDarkDial) 5f else 2f,
                0f,
                1f,
                if (isDarkDial) android.graphics.Color.argb(180, 56, 189, 248) else android.graphics.Color.argb(90, 15, 23, 42)
            )
        }
    }
    val numPaintNormal = remember(isDarkDial) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            color = if (isDarkDial) android.graphics.Color.parseColor("#F1F5F9") else android.graphics.Color.parseColor("#0F172A")
            setShadowLayer(
                if (isDarkDial) 3f else 1f,
                0f,
                1f,
                if (isDarkDial) android.graphics.Color.argb(120, 0, 0, 0) else android.graphics.Color.argb(55, 15, 23, 42)
            )
        }
    }
    val datePaint = remember(isDarkDial) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            color = if (isDarkDial) android.graphics.Color.parseColor("#FBBF24") else android.graphics.Color.parseColor("#B45309")
        }
    }
    val brandGlowPaint = remember(isDarkDial) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            letterSpacing = 0.08f
            color = if (isDarkDial) android.graphics.Color.parseColor("#E0F2FE") else android.graphics.Color.parseColor("#0369A1")
        }
    }

    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = (minOf(size.width, size.height) / 2f) - 4f

        // Subtle outer shadow ring
        drawCircle(
            color = Color(0x38000000),
            radius = r + 3f,
            center = Offset(c.x, c.y + 3f)
        )
        // Main circular dial face
        drawCircle(
            color = if (isDarkDial) Color(0xD60A0F1C) else Color(0xDDFFFFFF),
            radius = r,
            center = c
        )
        drawCircle(
            color = if (isDarkDial) Color(0x55FFFFFF) else Color(0xF5FFFFFF),
            radius = r,
            center = c,
            style = Stroke(width = r * 0.042f)
        )
        drawCircle(
            color = if (isDarkDial) Color(0x4738BDF8) else Color(0x380284C7),
            radius = r * 0.93f,
            center = c,
            style = Stroke(width = 1.6f)
        )

        // 60 ticks
        for (i in 0 until 60) {
            val ang = (i * PI / 30.0) - (PI / 2.0)
            val isHour = i % 5 == 0
            val inner = if (isHour) r * 0.855f else r * 0.90f
            val outer = r * 0.93f
            drawLine(
                color = if (isHour) {
                    if (isDarkDial) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                } else {
                    if (isDarkDial) Color(0x48FFFFFF) else Color(0x3D0F172A)
                },
                start = Offset(c.x + (cos(ang) * inner).toFloat(), c.y + (sin(ang) * inner).toFloat()),
                end = Offset(c.x + (cos(ang) * outer).toFloat(), c.y + (sin(ang) * outer).toFloat()),
                strokeWidth = if (isHour) r * 0.032f else r * 0.013f,
                cap = StrokeCap.Round
            )
        }

        // All 12 inner numerals (1..12) — bold & high-contrast
        val numR = r * 0.72f
        numPaintCardinal.textSize = r * 0.235f
        numPaintNormal.textSize = r * 0.195f
        for (num in 1..12) {
            val ang = (num * PI / 6.0) - (PI / 2.0)
            val paint = if (num % 3 == 0) numPaintCardinal else numPaintNormal
            val baselineOffset = -(paint.ascent() + paint.descent()) / 2f
            drawContext.canvas.nativeCanvas.drawText(
                num.toString(),
                c.x + (cos(ang) * numR).toFloat(),
                c.y + (sin(ang) * numR).toFloat() + baselineOffset,
                paint
            )
        }

        // Luminous glowing "XL7" emblem right in the center of the dial
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDarkDial) {
                    listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.42f * glowPulse),
                        Color(0xFF0284C7).copy(alpha = 0.14f * glowPulse),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        Color(0xFF0EA5E9).copy(alpha = 0.28f * glowPulse),
                        Color(0xFF38BDF8).copy(alpha = 0.08f * glowPulse),
                        Color.Transparent
                    )
                },
                center = c,
                radius = r * 0.42f
            ),
            radius = r * 0.42f,
            center = c
        )
        brandGlowPaint.textSize = r * 0.285f
        brandGlowPaint.setShadowLayer(
            r * 0.18f * glowPulse,
            0f,
            0f,
            if (isDarkDial) {
                android.graphics.Color.argb((235 * glowPulse).toInt(), 56, 189, 248)
            } else {
                android.graphics.Color.argb((190 * glowPulse).toInt(), 2, 132, 199)
            }
        )
        val brandOffset = -(brandGlowPaint.ascent() + brandGlowPaint.descent()) / 2f
        drawContext.canvas.nativeCanvas.drawText("XL7", c.x, c.y + brandOffset, brandGlowPaint)

        datePaint.textSize = r * 0.145f
        val dateOffset = -(datePaint.ascent() + datePaint.descent()) / 2f
        drawContext.canvas.nativeCanvas.drawText(dateLabel, c.x, c.y + r * 0.43f + dateOffset, datePaint)

        // Hands
        fun hand(angleRad: Double, backRatio: Float, frontRatio: Float, strokeRatio: Float, color: Color) {
            drawLine(
                color = color,
                start = Offset(
                    c.x - (cos(angleRad) * r * backRatio).toFloat(),
                    c.y - (sin(angleRad) * r * backRatio).toFloat()
                ),
                end = Offset(
                    c.x + (cos(angleRad) * r * frontRatio).toFloat(),
                    c.y + (sin(angleRad) * r * frontRatio).toFloat()
                ),
                strokeWidth = r * strokeRatio,
                cap = StrokeCap.Round
            )
        }

        val hAng = (hour * PI / 6.0) - (PI / 2.0)
        val mAng = (minute * PI / 30.0) - (PI / 2.0)
        val sAng = (second * PI / 30.0) - (PI / 2.0)

        hand(hAng, 0.08f, 0.45f, 0.068f, if (isDarkDial) Color(0xFFF8FAFC) else Color(0xFF0F172A))
        hand(mAng, 0.11f, 0.67f, 0.044f, if (isDarkDial) Color(0xFFE2E8F0) else Color(0xFF1E293B))
        hand(sAng, 0.16f, 0.77f, 0.024f, Color(0xFFF97316))
        drawCircle(color = Color(0xFFF97316), radius = r * 0.062f, center = c)
    }
}
