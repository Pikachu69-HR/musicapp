package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.MoodType
import com.example.model.Track

@DrawableRes
fun artworkResForTrack(track: Track?): Int? = when (track?.moodHint) {
    MoodType.HAPPY -> null // Featured default cover: minimalist matte blush headphones
    MoodType.SAD -> R.drawable.img_bg_sad_1798386435131
    MoodType.ENERGETIC -> R.drawable.img_bg_energetic_1798386436955
    MoodType.CALM -> R.drawable.img_bg_calm_1798386437986
    MoodType.ROMANTIC -> R.drawable.img_bg_happy_1798386436525
    MoodType.INTENSE -> null
    null -> null
}

@Composable
fun TrackArtwork(
    track: Track?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    val artUri = track?.artUri
    val resId = artworkResForTrack(track)

    Box(modifier = modifier.clip(shape)) {
        if (!artUri.isNullOrBlank()) {
            AsyncImage(
                model = artUri,
                contentDescription = track?.title ?: "Album cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (track == null || track.moodHint == MoodType.HAPPY || track.id == "demo_happy") {
            MinimalPinkHeadphonesCover(modifier = Modifier.fillMaxSize())
        } else if (resId != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
            AsyncImage(
                model = resId,
                contentDescription = track.title,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3A1F2B), Color(0xFF8C3B4E), Color(0xFF21121A)),
                        ),
                    ),
            )
        }
    }
}

/**
 * Clean studio-photography styled matte blush headphones album cover
 * drawn cleanly on GPU Canvas for crisp scaling and zero bitmap overhead.
 */
@Composable
fun MinimalPinkHeadphonesCover(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft studio matte pink backdrop with subtle directional lighting
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF6C6C9), Color(0xFFEDAAB1), Color(0xFFE399A2)),
                center = Offset(w * 0.42f, h * 0.32f),
                radius = w * 0.92f,
            ),
        )

        val bandStroke = w * 0.036f
        val cupR = w * 0.115f
        val leftCup = Offset(w * 0.355f, h * 0.50f)
        val rightCup = Offset(w * 0.645f, h * 0.50f)

        // Soft contact shadows behind headband & cords
        drawArc(
            color = Color(0xFFB56E78).copy(alpha = 0.28f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.28f + w * 0.018f, h * 0.18f + h * 0.025f),
            size = Size(w * 0.44f, h * 0.48f),
            style = Stroke(width = bandStroke * 1.15f, cap = StrokeCap.Round),
        )

        // Cords falling smoothly off the bottom edge
        val leftCord = Path().apply {
            moveTo(leftCup.x, leftCup.y + cupR * 0.85f)
            cubicTo(
                leftCup.x - w * 0.01f, h * 0.72f,
                leftCup.x + w * 0.06f, h * 0.84f,
                w * 0.435f, h * 1.02f,
            )
        }
        val rightCord = Path().apply {
            moveTo(rightCup.x, rightCup.y + cupR * 0.85f)
            cubicTo(
                rightCup.x + w * 0.01f, h * 0.72f,
                rightCup.x - w * 0.05f, h * 0.85f,
                w * 0.56f, h * 1.02f,
            )
        }
        drawPath(leftCord, Color(0xFFC47B86).copy(alpha = 0.3f), style = Stroke(w * 0.020f, cap = StrokeCap.Round))
        drawPath(rightCord, Color(0xFFC47B86).copy(alpha = 0.3f), style = Stroke(w * 0.020f, cap = StrokeCap.Round))
        drawPath(leftCord, Color(0xFFF6D5D4), style = Stroke(w * 0.012f, cap = StrokeCap.Round))
        drawPath(rightCord, Color(0xFFF6D5D4), style = Stroke(w * 0.012f, cap = StrokeCap.Round))

        // Main curved blush headband
        drawArc(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFCE2E1), Color(0xFFF2C2C0)),
            ),
            startAngle = 175f,
            sweepAngle = 190f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.18f),
            size = Size(w * 0.44f, h * 0.48f),
            style = Stroke(width = bandStroke, cap = StrokeCap.Round),
        )

        // Inner thin headband highlight
        drawArc(
            color = Color.White.copy(alpha = 0.45f),
            startAngle = 195f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.292f, h * 0.19f),
            size = Size(w * 0.416f, h * 0.46f),
            style = Stroke(width = bandStroke * 0.26f, cap = StrokeCap.Round),
        )

        // Soft earcup drop shadows + smooth matte circular earcups
        listOf(leftCup, rightCup).forEach { cup ->
            drawCircle(
                color = Color(0xFFAE6874).copy(alpha = 0.30f),
                radius = cupR * 1.04f,
                center = cup + Offset(w * 0.018f, h * 0.028f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF0EE), Color(0xFFF5CBC8), Color(0xFFE6AFB1)),
                    center = cup - Offset(cupR * 0.30f, cupR * 0.35f),
                    radius = cupR * 1.55f,
                ),
                radius = cupR,
                center = cup,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = cupR * 0.92f,
                center = cup,
                style = Stroke(width = 1.8f),
            )
        }
    }
}

@Composable
fun VinylLabelArt(
    track: Track?,
    modifier: Modifier = Modifier,
) {
    TrackArtwork(
        track = track,
        modifier = modifier,
        shape = CircleShape,
    )
}
