package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Track
import com.example.ui.theme.Studio
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * High-performance photorealistic brushed-aluminum turntable deck inspired by Reference 1.
 * All textures, grooves, and shadows are cached or GPU-composited (`graphicsLayer`)
 * for zero-lag 60-120fps playback.
 */
@Composable
fun TurntableDeck(
    track: Track?,
    isPlaying: Boolean,
    eqEnabled: Boolean,
    speed: Float,
    onToggleEq: () -> Unit,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Studio.colors

    // GPU-only continuous vinyl spin (zero recomposition per frame)
    val rotationAnim = remember { Animatable(0f) }
    LaunchedEffect(isPlaying, speed) {
        if (isPlaying) {
            while (true) {
                val durMs = (6000f / speed.coerceIn(0.5f, 2f)).toInt().coerceAtLeast(2500)
                rotationAnim.animateTo(
                    targetValue = rotationAnim.value + 360f,
                    animationSpec = tween(durationMillis = durMs, easing = LinearEasing),
                )
                if (rotationAnim.value > 36000f) rotationAnim.snapTo(rotationAnim.value % 360f)
            }
        }
    }

    // Smoothly glide tonearm onto vinyl groove when playing, park when paused
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 19.5f else -6f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 90f),
        label = "tonearm_glide",
    )

    // Left toggle lever angle (On / Off)
    val toggleAngle by animateFloatAsState(
        targetValue = if (isPlaying) 14f else -14f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 280f),
        label = "toggle_switch",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.98f)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Main brushed-metal square plinth
        Box(
            modifier = Modifier
                .fillMaxSize(0.96f)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.24f),
                    spotColor = Color.Black.copy(alpha = 0.30f),
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(c.deckTop, c.deckBottom),
                        start = Offset.Zero,
                        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                    ),
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(c.deckBorder, Color.Transparent, Color.Black.copy(alpha = 0.14f)),
                    ),
                    shape = RoundedCornerShape(28.dp),
                )
                // Cached brushed aluminum grain texture (drawn once, zero frame allocations!)
                .drawWithCache {
                    val rng = Random(7)
                    val grainCount = 120
                    val lines = List(grainCount) {
                        val y = rng.nextFloat() * size.height
                        val alpha = 0.015f + rng.nextFloat() * 0.03f
                        Triple(y, alpha, rng.nextBoolean())
                    }
                    onDrawBehind {
                        lines.forEach { (y, alpha, bright) ->
                            drawLine(
                                color = if (bright) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 0.8f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.2f,
                            )
                        }
                    }
                },
        ) {
            // Subtle embossed logo emblem top-left (resembles brushed silver chassis mark)
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(18.dp)
                    .size(26.dp),
            ) {
                val ink = Color.Black.copy(alpha = 0.26f)
                val r = size.minDimension * 0.40f
                val ctr = Offset(size.width * 0.46f, size.height * 0.46f)
                drawCircle(ink, radius = r, center = ctr, style = Stroke(width = 3.2f))
                drawCircle(ink, radius = r * 0.45f, center = ctr, style = Stroke(width = 2.4f))
                drawLine(
                    ink,
                    start = Offset(ctr.x + r * 0.3f, ctr.y + r * 0.3f),
                    end = Offset(size.width * 0.90f, size.height * 0.90f),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round,
                )
            }

            // Recessed circular platter bevel + spinning black vinyl record
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize(0.84f)
                    .clickable(onClick = onTogglePlay)
                    .testTag("turntable_vinyl_disc"),
                contentAlignment = Alignment.Center,
            ) {
                // Static outer metallic platter rim & light sheen
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ctr = Offset(size.width / 2f, size.height / 2f)
                    val rimR = size.minDimension / 2f
                    // Outer recessed bevel ring
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.28f), Color.White.copy(alpha = 0.45f)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                        radius = rimR,
                        center = ctr,
                    )
                    drawCircle(
                        color = Color(0xFF0E0F12),
                        radius = rimR * 0.92f,
                        center = ctr,
                    )
                }

                // Rotating vinyl grooves + album label (pure GPU rotation!)
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.89f)
                        .graphicsLayer { rotationZ = rotationAnim.value },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val ctr = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF15161A), Color(0xFF08080A), Color(0xFF131418)),
                                center = ctr,
                                radius = r,
                            ),
                            radius = r,
                            center = ctr,
                        )
                        // Realistic opposing vinyl light sheen arcs
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                center = ctr,
                            ),
                            startAngle = -35f,
                            sweepAngle = 360f,
                            useCenter = true,
                            topLeft = Offset(ctr.x - r, ctr.y - r),
                            size = Size(r * 2f, r * 2f),
                        )
                        // Crisp micro-grooves
                        for (g in 1..14) {
                            val gr = r * (0.48f + g * 0.036f)
                            drawCircle(
                                color = Color.White.copy(alpha = if (g % 3 == 0) 0.075f else 0.035f),
                                radius = gr,
                                center = ctr,
                                style = Stroke(width = 1.0f),
                            )
                        }
                    }

                    // Circular rotating album photo center label
                    VinylLabelArt(
                        track = track,
                        modifier = Modifier
                            .fillMaxSize(0.45f)
                            .border(2.dp, Color(0xFF222428), CircleShape),
                    )
                }

                // Static center chrome spindle pin
                Canvas(modifier = Modifier.size(16.dp)) {
                    val ctr = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(Color.Black.copy(alpha = 0.45f), radius = 7.dp.toPx(), center = ctr + Offset(1f, 2f))
                    drawCircle(
                        Brush.radialGradient(listOf(Color.White, Color(0xFF7D8288), Color(0xFF2A2D31))),
                        radius = 6.dp.toPx(),
                        center = ctr,
                    )
                    drawCircle(Color(0xFF141518), radius = 2.dp.toPx(), center = ctr)
                }
            }

            // Left-side tactile EQ/Sound toggle & power switch (Off / On)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Mini wave EQ toggle button
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (eqEnabled) Color(0xFF22252A) else Color.Black.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onToggleEq),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val barColor = if (eqEnabled) Color.White else Color(0xFF2B2F33)
                        listOf(0.45f, 0.9f, 0.65f, 0.4f).forEachIndexed { idx, h ->
                            val x = size.width * (0.18f + idx * 0.22f)
                            val half = size.height * h * 0.42f
                            drawLine(
                                barColor,
                                Offset(x, size.height / 2f - half),
                                Offset(x, size.height / 2f + half),
                                strokeWidth = 2.4f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }

                // Teardrop brushed lever switch
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 56.dp)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = toggleAngle
                                transformOrigin = TransformOrigin(0.5f, 0.85f)
                            },
                    ) {
                        val lever = Path().apply {
                            moveTo(size.width * 0.32f, size.height * 0.14f)
                            quadraticTo(size.width * 0.50f, size.height * 0.04f, size.width * 0.68f, size.height * 0.14f)
                            lineTo(size.width * 0.56f, size.height * 0.86f)
                            lineTo(size.width * 0.44f, size.height * 0.86f)
                            close()
                        }
                        drawPath(lever, Color(0xFF1E2024))
                        drawLine(
                            Color.White.copy(alpha = 0.25f),
                            Offset(size.width * 0.42f, size.height * 0.16f),
                            Offset(size.width * 0.47f, size.height * 0.72f),
                            strokeWidth = 2f,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Off", fontSize = 8.sp, color = Color(0xFF3E4448), fontWeight = FontWeight.Medium)
                    Text("On", fontSize = 8.sp, color = if (isPlaying) Color(0xFF121416) else Color(0xFF6B7278), fontWeight = FontWeight.Bold)
                }
            }

            // Bottom-right vertical pitch / playback speed fader
            PitchFader(
                speed = speed,
                onSpeedChange = onSpeedChange,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }

        // Sleek chrome S-curve tonearm extending slightly beyond top-right corner like Reference 1
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.84f, 0.16f)
                    rotationZ = armAngle
                },
        ) {
            val pivot = Offset(size.width * 0.84f, size.height * 0.16f)
            val armEnd = Offset(size.width * 0.67f, size.height * 0.77f)

            // Counterweight cylinder behind pivot
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF2B2E33), Color(0xFFB5BBC2), Color(0xFF2B2E33))),
                topLeft = Offset(pivot.x - 14.dp.toPx(), pivot.y - 36.dp.toPx()),
                size = Size(28.dp.toPx(), 24.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            // Gimbal collar ring
            drawCircle(Color.Black.copy(alpha = 0.25f), radius = 26.dp.toPx(), center = pivot + Offset(3f, 6f))
            drawCircle(Color(0xFF2B2D32), radius = 24.dp.toPx(), center = pivot)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFE6EAED), Color(0xFF696F75), Color(0xFF22252A))),
                radius = 19.dp.toPx(),
                center = pivot,
            )
            drawCircle(Color(0xFF2B2E33), radius = 10.dp.toPx(), center = pivot)

            // Chrome S-curve tube shadow
            val sPath = Path().apply {
                moveTo(pivot.x, pivot.y + 12.dp.toPx())
                cubicTo(
                    pivot.x - 4.dp.toPx(), size.height * 0.45f,
                    pivot.x - 8.dp.toPx(), size.height * 0.62f,
                    armEnd.x + 12.dp.toPx(), armEnd.y - 8.dp.toPx(),
                )
                lineTo(armEnd.x, armEnd.y)
            }
            drawPath(
                sPath,
                color = Color.Black.copy(alpha = 0.22f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                sPath,
                brush = Brush.linearGradient(
                    listOf(Color(0xFF3E4248), Color(0xFFF2F5F7), Color(0xFF5D6369)),
                ),
                style = Stroke(width = 5.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Cartridge headshell
            val headPos = armEnd
            drawLine(
                color = Color(0xFF1A1C1F),
                start = headPos + Offset(8.dp.toPx(), -10.dp.toPx()),
                end = headPos + Offset(-8.dp.toPx(), 10.dp.toPx()),
                strokeWidth = 10.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(Color(0xFFD5DBE0), radius = 2.5.dp.toPx(), center = headPos)
        }
    }
}

@Composable
private fun PitchFader(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var localNorm by remember(speed) {
        mutableFloatStateOf(((speed - 0.5f) / 1.5f).coerceIn(0f, 1f))
    }

    Box(
        modifier = modifier
            .width(34.dp)
            .height(66.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val norm = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    localNorm = norm
                    onSpeedChange(0.5f + norm * 1.5f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Center groove rail
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.Black.copy(alpha = 0.55f)),
        )
        // Metallic sliding handle
        val offsetY = ((0.5f - localNorm) * 40f).roundToInt()
        Box(
            modifier = Modifier
                .offset { IntOffset(0, offsetY) }
                .width(22.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF45494F), Color(0xFF1A1C1F))),
                )
                .border(0.8.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(3.dp)),
        )
    }
}
