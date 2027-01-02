package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class IntroMoodChar(
    val emoji: String,
    val label: String,
    val bodyTop: Color,
    val bodyBottom: Color,
    val headphone: Color,
    val cheek: Color,
    val skyTop: Color,
    val skyBottom: Color,
)

private val INTRO_MOODS = listOf(
    IntroMoodChar(
        emoji = "🎧",
        label = "Vibing",
        bodyTop = Color(0xFFFFF8E8),
        bodyBottom = Color(0xFFFFE5B8),
        headphone = Color(0xFFFF7D85),
        cheek = Color(0xFFFF9FAA),
        skyTop = Color(0xFFD8F1FF),
        skyBottom = Color(0xFFFFF4E3),
    ),
    IntroMoodChar(
        emoji = "🎵",
        label = "Dreamy",
        bodyTop = Color(0xFFF3ECFF),
        bodyBottom = Color(0xFFD9C9FF),
        headphone = Color(0xFF4ECDC4),
        cheek = Color(0xFFFF9CC4),
        skyTop = Color(0xFFE7DDFF),
        skyBottom = Color(0xFFFFEEF4),
    ),
    IntroMoodChar(
        emoji = "✨",
        label = "Joyful",
        bodyTop = Color(0xFFE4FBF0),
        bodyBottom = Color(0xFFBCEBD6),
        headphone = Color(0xFFFFA94D),
        cheek = Color(0xFFFF96A8),
        skyTop = Color(0xFFD6F7E8),
        skyBottom = Color(0xFFFFF9DF),
    ),
)

/**
 * Playful, joyful, character-led opening screen with:
 * - Expressive animated headphone music buddy + tap-to-switch mood emoji pills
 * - Vibrant sky-cream-mint-lavender theme (completely distinct from the inner player)
 * - Tactile 3D extruded pill "Let's Play!" button with real physical press travel
 * - ZERO file-access / storage permission prompts on startup!
 */
@Composable
fun AppOpenIntroScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
    mediaPermissionGranted: Boolean = false,
    isScanningDevice: Boolean = false,
    mediaSummary: String? = null,
    onScanDeviceMedia: () -> Unit = {},
    onOpenSection: (BottomSection) -> Unit = {},
    onOpenVinyl: () -> Unit = {},
    onOpenEq: () -> Unit = {},
) {
    var moodIdx by remember { mutableIntStateOf(0) }
    val mood = INTRO_MOODS[moodIdx]

    val entryScale = remember { Animatable(0.84f) }
    val entryAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { entryAlpha.animateTo(1f, tween(300)) }
        launch {
            entryScale.animateTo(
                1f,
                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    // One single super-lightweight bob transition (GPU translationY only!)
    val bob by rememberInfiniteTransition(label = "buddy_bob").animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob_y",
    )

    // Tactile 3D button press state
    val btnInteraction = remember { MutableInteractionSource() }
    val btnPressed by btnInteraction.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (btnPressed) 5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "btn_3d_press",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to mood.skyTop,
                    0.58f to Color(0xFFFFFBF4),
                    1.0f to mood.skyBottom,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 500.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top playful brand tag
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.78f))
                    .border(1.5.dp, Color(0xFF28232E).copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = mood.emoji, fontSize = 15.sp)
                Text(
                    text = "MOODCLAY",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.8.sp,
                    ),
                    color = Color(0xFF28232E),
                )
            }

            // Centerpiece cute music buddy character + floating emoji notes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer {
                        alpha = entryAlpha.value
                        scaleX = entryScale.value
                        scaleY = entryScale.value
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { moodIdx = (moodIdx + 1) % INTRO_MOODS.size },
                contentAlignment = Alignment.Center,
            ) {
                // Floating expressive emoji notes around the character
                Text(
                    text = "🎶",
                    fontSize = 30.sp,
                    modifier = Modifier
                        .offset(x = (-104).dp, y = (-72 + bob * 0.8f).dp)
                        .graphicsLayer { rotationZ = -12f },
                )
                Text(
                    text = "✨",
                    fontSize = 24.sp,
                    modifier = Modifier.offset(x = 102.dp, y = (-84 - bob * 0.6f).dp),
                )
                Text(
                    text = "💛",
                    fontSize = 22.sp,
                    modifier = Modifier.offset(x = 108.dp, y = (46 + bob * 0.7f).dp),
                )
                Text(
                    text = "🎧",
                    fontSize = 26.sp,
                    modifier = Modifier
                        .offset(x = (-102).dp, y = (54 - bob * 0.5f).dp)
                        .graphicsLayer { rotationZ = 10f },
                )

                // Cute bobbing music buddy drawn cleanly on GPU Canvas
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer { translationY = bob },
                ) {
                    CuteMusicBuddy(
                        bodyTop = mood.bodyTop,
                        bodyBottom = mood.bodyBottom,
                        headphoneColor = mood.headphone,
                        cheekColor = mood.cheek,
                        modifier = Modifier.size(220.dp),
                    )
                    // Soft grounding oval shadow
                    Box(
                        modifier = Modifier
                            .size(width = 128.dp, height = 16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF28232E).copy(alpha = 0.08f)),
                    )
                }
            }

            // Interactive Mood Emoji Selector + Playful Headline + 3D Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Tap-to-change character mood pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    INTRO_MOODS.forEachIndexed { idx, item ->
                        val active = idx == moodIdx
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) Color(0xFF28232E) else Color.White.copy(alpha = 0.76f))
                                .border(
                                    width = 1.5.dp,
                                    color = if (active) Color(0xFF28232E) else Color(0xFF28232E).copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(18.dp),
                                )
                                .clickable { moodIdx = idx }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(item.emoji, fontSize = 13.sp)
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (active) Color.White else Color(0xFF28232E),
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Your Music,\nYour Mood!",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.9).sp,
                            lineHeight = 40.sp,
                        ),
                        color = Color(0xFF28232E),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Tap the buddy to switch vibes, then jump straight into your player.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                        color = Color(0xFF5D5668),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }

                // Distinctive 3D extruded candy-pill button (ZERO file access buttons here!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp),
                ) {
                    // Solid 3D bottom lip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .align(Alignment.BottomCenter)
                            .clip(RoundedCornerShape(29.dp))
                            .background(Color(0xFFC94B5A)),
                    )
                    // Raised tappable face that physically depresses down on tap
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .offset(y = pressOffset)
                            .clip(RoundedCornerShape(29.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFF7A88), Color(0xFFFF9B85)),
                                ),
                            )
                            .border(2.dp, Color(0xFF28232E), RoundedCornerShape(29.dp))
                            .clickable(
                                interactionSource = btnInteraction,
                                indication = null,
                                onClick = onGetStarted,
                            )
                            .testTag("intro_get_started"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.92f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF28232E),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = "Let's Play!",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = Color(0xFF28232E),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun CuteMusicBuddy(
    bodyTop: Color,
    bodyBottom: Color,
    headphoneColor: Color,
    cheekColor: Color,
    modifier: Modifier = Modifier,
) {
    val outline = Color(0xFF28232E)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.54f
        val bodyR = w * 0.34f

        // Little cute cat-like musical tufts / ears peeking above headphones
        val leftEar = Path().apply {
            moveTo(cx - bodyR * 0.68f, cy - bodyR * 0.56f)
            lineTo(cx - bodyR * 0.80f, cy - bodyR * 1.08f)
            lineTo(cx - bodyR * 0.24f, cy - bodyR * 0.84f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(cx + bodyR * 0.68f, cy - bodyR * 0.56f)
            lineTo(cx + bodyR * 0.80f, cy - bodyR * 1.08f)
            lineTo(cx + bodyR * 0.24f, cy - bodyR * 0.84f)
            close()
        }
        drawPath(leftEar, bodyTop)
        drawPath(leftEar, outline, style = Stroke(width = 4.dp.toPx()))
        drawPath(rightEar, bodyTop)
        drawPath(rightEar, outline, style = Stroke(width = 4.dp.toPx()))

        // Headphone headband arch
        drawArc(
            color = outline,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - bodyR * 1.18f, cy - bodyR * 1.24f),
            size = Size(bodyR * 2.36f, bodyR * 2.1f),
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = headphoneColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - bodyR * 1.18f, cy - bodyR * 1.24f),
            size = Size(bodyR * 2.36f, bodyR * 2.1f),
            style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round),
        )

        // Plump soft buddy body
        drawCircle(
            brush = Brush.verticalGradient(listOf(bodyTop, bodyBottom)),
            radius = bodyR,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = outline,
            radius = bodyR,
            center = Offset(cx, cy),
            style = Stroke(width = 4.dp.toPx()),
        )

        // Headphone earcups on left & right sides
        listOf(-1f, 1f).forEach { dir ->
            val cupW = w * 0.14f
            val cupH = h * 0.25f
            val left = if (dir < 0) cx - bodyR - cupW * 0.62f else cx + bodyR - cupW * 0.38f
            val top = cy - cupH * 0.52f
            drawRoundRect(
                color = headphoneColor,
                topLeft = Offset(left, top),
                size = Size(cupW, cupH),
                cornerRadius = CornerRadius(cupW / 2f, cupW / 2f),
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(left, top),
                size = Size(cupW, cupH),
                cornerRadius = CornerRadius(cupW / 2f, cupW / 2f),
                style = Stroke(width = 4.dp.toPx()),
            )
            // Glossy cup dot
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = cupW * 0.18f,
                center = Offset(left + cupW * 0.5f, top + cupH * 0.30f),
            )
        }

        // Cute happy closed-arc smiling eyes
        listOf(-1f, 1f).forEach { dir ->
            val ex = cx + dir * bodyR * 0.34f
            val ey = cy - bodyR * 0.08f
            drawArc(
                color = outline,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(ex - 11.dp.toPx(), ey - 7.dp.toPx()),
                size = Size(22.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Rosy blush cheeks
        listOf(-1f, 1f).forEach { dir ->
            drawOval(
                color = cheekColor.copy(alpha = 0.58f),
                topLeft = Offset(cx + dir * bodyR * 0.54f - 11.dp.toPx(), cy + bodyR * 0.08f),
                size = Size(22.dp.toPx(), 12.dp.toPx()),
            )
        }

        // Cheerful singing smile mouth
        val smile = Path().apply {
            moveTo(cx - 12.dp.toPx(), cy + bodyR * 0.18f)
            quadraticTo(cx, cy + bodyR * 0.38f, cx + 12.dp.toPx(), cy + bodyR * 0.18f)
        }
        drawPath(smile, outline, style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round))

        // Forehead glossy highlight
        drawOval(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(cx - bodyR * 0.32f, cy - bodyR * 0.72f),
            size = Size(bodyR * 0.38f, bodyR * 0.18f),
        )
    }
}
