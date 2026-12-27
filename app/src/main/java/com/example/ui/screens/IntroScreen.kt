package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Editorial "New Age Of Music" app-open intro screen matching the left reference phone:
 * overlapping ivory vinyl discs + shimmering holographic CD at the top, a translucent
 * retro cassette drifting on the right, bold layered typography, and a glossy pill CTA.
 * Uses GPU-only Canvas & graphicsLayer animations with zero software blur filters.
 */
@Composable
fun AppOpenIntroScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "intro_motion")
    val cdSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
        label = "cd_spin",
    )
    val reelSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9_000, easing = LinearEasing)),
        label = "reel_spin",
    )
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            tween(3_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_y",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    0.0f to Color(0xFFF6F7FA),
                    0.45f to Color(0xFFF4F1EB),
                    0.75f to Color(0xFFEEF3F9),
                    1.0f to Color(0xFFEAF0F7),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 28.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top trio of overlapping ivory vinyl discs + holographic CD
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(top = 10.dp),
            ) {
                val discSize = (maxWidth * 0.50f).coerceIn(138.dp, 186.dp)
                val step = maxWidth * 0.25f

                // Leftmost ivory vinyl
                IvoryVinylDisc(
                    modifier = Modifier
                        .size(discSize)
                        .offset(x = 0.dp, y = 10.dp)
                        .graphicsLayer { rotationZ = cdSpin * 0.15f },
                )
                // Middle ivory vinyl
                IvoryVinylDisc(
                    modifier = Modifier
                        .size(discSize)
                        .offset(x = step, y = 10.dp)
                        .graphicsLayer { rotationZ = -cdSpin * 0.12f },
                )
                // Foreground holographic optical CD
                HolographicDisc(
                    modifier = Modifier
                        .size(discSize)
                        .offset(x = step * 1.98f, y = 6.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            ambientColor = Color(0xFF9EA6B8).copy(alpha = 0.35f),
                            spotColor = Color(0xFF8C96AA).copy(alpha = 0.28f),
                        )
                        .graphicsLayer { rotationZ = cdSpin },
                )
            }

            // Middle subtle shelf curve + translucent cassette drifting on the right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                // Soft curved surface reflection arc
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .align(Alignment.TopCenter),
                ) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.72f),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(-size.width * 0.08f, -size.height * 2.2f),
                        size = Size(size.width * 1.16f, size.height * 3.1f),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }

                // Translucent retro cassette deck bleeding softly off the right edge
                TranslucentCassette(
                    reelRotation = reelSpin,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 52.dp, y = floatY.dp)
                        .width(236.dp)
                        .height(152.dp),
                )
            }

            // Bold layered editorial headline + glossy pill CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.4).sp,
                            lineHeight = 50.sp,
                        ),
                        color = Color(0xFF15171C),
                    )
                    Text(
                        text = "Age Of",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.4).sp,
                            lineHeight = 50.sp,
                        ),
                        color = Color(0xFFA0A5AF),
                    )
                    Text(
                        text = "Music",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.4).sp,
                            lineHeight = 50.sp,
                        ),
                        color = Color(0xFF15171C),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(29.dp),
                            ambientColor = Color(0xFF9EAAC0).copy(alpha = 0.28f),
                            spotColor = Color(0xFF8C98B2).copy(alpha = 0.22f),
                        )
                        .clip(RoundedCornerShape(29.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFDFEFF), Color(0xFFECF0F6)),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(29.dp),
                        )
                        .clickable(onClick = onGetStarted)
                        .testTag("intro_get_started"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Get Started",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFF14161A),
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun IvoryVinylDisc(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color(0xFFE7E4DA),
                    Color(0xFFF3F1EA),
                    Color(0xFFDCD8CD),
                    Color(0xFFF4F3EC),
                    Color(0xFFE7E4DA),
                ),
                center = c,
            ),
            radius = r,
            center = c,
        )
        // Fine concentric vinyl grooves
        var gr = r * 0.94f
        while (gr > r * 0.36f) {
            drawCircle(
                color = Color(0xFFC9C4B7).copy(alpha = 0.24f),
                radius = gr,
                center = c,
                style = Stroke(width = 0.7.dp.toPx()),
            )
            gr -= 3.2.dp.toPx()
        }
        // Center white label & spindle hole
        drawCircle(color = Color(0xFFFAFAFA), radius = r * 0.31f, center = c)
        drawCircle(
            color = Color(0xFFDAD6CA),
            radius = r * 0.31f,
            center = c,
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(color = Color(0xFFEAECEF), radius = r * 0.045f, center = c)
    }
}

@Composable
private fun HolographicDisc(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        // Metallic optical rim + iridescent sweep
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color(0xFFCFD4DF),
                    Color(0xFFF7F8FC),
                    Color(0xFFD8CBEF),
                    Color(0xFFC5E5EC),
                    Color(0xFFEAE6DF),
                    Color(0xFF9EA6B6),
                    Color(0xFFCFD4DF),
                ),
                center = c,
            ),
            radius = r,
            center = c,
        )
        // Subtle optical wave rings
        for (i in 0 until 14) {
            val frac = 0.36f + i * 0.044f
            drawCircle(
                color = if (i % 2 == 0) Color(0xFF3E4451).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.48f),
                radius = r * frac,
                center = c,
                style = Stroke(width = (1.1 + (i % 3) * 0.4).dp.toPx()),
            )
        }
        // Diagonal dark data glint
        drawArc(
            brush = Brush.linearGradient(listOf(Color(0xFF282C35).copy(alpha = 0.42f), Color.Transparent)),
            startAngle = 195f,
            sweepAngle = 55f,
            useCenter = true,
            topLeft = Offset(c.x - r * 0.96f, c.y - r * 0.96f),
            size = Size(r * 1.92f, r * 1.92f),
        )
        drawArc(
            brush = Brush.linearGradient(listOf(Color(0xFF282C35).copy(alpha = 0.25f), Color.Transparent)),
            startAngle = 25f,
            sweepAngle = 45f,
            useCenter = true,
            topLeft = Offset(c.x - r * 0.96f, c.y - r * 0.96f),
            size = Size(r * 1.92f, r * 1.92f),
        )
        // Outer white crisp rim
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = r - 1.dp.toPx(),
            center = c,
            style = Stroke(width = 2.dp.toPx()),
        )
        // Clear inner polycarbonate ring + hole
        drawCircle(color = Color(0xFFE5E9F0), radius = r * 0.26f, center = c)
        drawCircle(color = Color(0xFFCBD1DC), radius = r * 0.21f, center = c, style = Stroke(width = 1.dp.toPx()))
        drawCircle(color = Color(0xFFF3F4F8), radius = r * 0.11f, center = c)
    }
}

@Composable
private fun TranslucentCassette(
    reelRotation: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color(0xFF9EA6B6).copy(alpha = 0.28f),
                spotColor = Color(0xFF8C94A8).copy(alpha = 0.20f),
            )
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFFF1F4F8).copy(alpha = 0.94f),
                        Color(0xFFDCE2EC).copy(alpha = 0.82f),
                        Color(0xFFF5F7FA).copy(alpha = 0.72f),
                    ),
                ),
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(14.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Inner white label window
            drawRoundRect(
                color = Color(0xFFE9EDF3).copy(alpha = 0.88f),
                topLeft = Offset(w * 0.06f, h * 0.10f),
                size = Size(w * 0.88f, h * 0.56f),
                cornerRadius = CornerRadius(6.dp.toPx()),
            )
            drawLine(
                color = Color(0xFFC1C7D4),
                start = Offset(w * 0.06f, h * 0.28f),
                end = Offset(w * 0.94f, h * 0.28f),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = Color(0xFFCFD5E0),
                start = Offset(w * 0.06f, h * 0.34f),
                end = Offset(w * 0.94f, h * 0.34f),
                strokeWidth = 0.8.dp.toPx(),
            )

            // Left spinning tape reel
            val reelCenter = Offset(w * 0.34f, h * 0.56f)
            val reelR = h * 0.19f
            drawCircle(color = Color.White, radius = reelR, center = reelCenter)
            drawCircle(
                color = Color(0xFFC5CCD8),
                radius = reelR,
                center = reelCenter,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            rotate(reelRotation, pivot = reelCenter) {
                for (i in 0 until 6) {
                    val angle = i * 60f * (Math.PI / 180.0)
                    val sx = reelCenter.x + cos(angle).toFloat() * reelR * 0.42f
                    val sy = reelCenter.y + sin(angle).toFloat() * reelR * 0.42f
                    val ex = reelCenter.x + cos(angle).toFloat() * reelR * 0.78f
                    val ey = reelCenter.y + sin(angle).toFloat() * reelR * 0.78f
                    drawLine(
                        color = Color(0xFFB3BBC9),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
            drawCircle(color = Color(0xFFECEFF4), radius = reelR * 0.40f, center = reelCenter)

            // Right reel subtly visible
            val rightCenter = Offset(w * 0.78f, h * 0.56f)
            drawCircle(color = Color.White.copy(alpha = 0.65f), radius = reelR, center = rightCenter)
            drawCircle(
                color = Color(0xFFC5CCD8).copy(alpha = 0.5f),
                radius = reelR,
                center = rightCenter,
                style = Stroke(width = 1.2.dp.toPx()),
            )

            // Bottom trapezoid edge
            drawRoundRect(
                color = Color(0xFFD5DCE6).copy(alpha = 0.65f),
                topLeft = Offset(w * 0.14f, h * 0.76f),
                size = Size(w * 0.72f, h * 0.24f),
                cornerRadius = CornerRadius(6.dp.toPx()),
            )
            // Corner screw dots
            listOf(
                Offset(w * 0.05f, h * 0.07f),
                Offset(w * 0.05f, h * 0.93f),
                Offset(w * 0.24f, h * 0.89f),
            ).forEach { pt ->
                drawCircle(color = Color(0xFFAEB6C5), radius = 3.dp.toPx(), center = pt)
            }
        }

        // Side label typography
        Text(
            text = "B",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = Color(0xFF282C36),
            modifier = Modifier.padding(start = 18.dp, top = 16.dp),
        )
        Text(
            text = "TYPE I / IEC I NORMAL",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 7.5.sp, letterSpacing = 0.6.sp),
            color = Color(0xFF7D8494),
            modifier = Modifier.padding(start = 66.dp, top = 26.dp),
        )
        Text(
            text = "90",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = Color(0xFF6B7280),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 10.dp),
        )
    }
}
