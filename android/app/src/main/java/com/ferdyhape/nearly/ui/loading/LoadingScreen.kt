package com.ferdyhape.nearly.ui.loading

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ferdyhape.nearly.ui.theme.Aubergine
import com.ferdyhape.nearly.ui.theme.AubergineOutline
import com.ferdyhape.nearly.ui.theme.AubergineVariant
import com.ferdyhape.nearly.ui.theme.Blush90
import com.ferdyhape.nearly.ui.theme.Orchid80
import com.ferdyhape.nearly.ui.theme.Plum30
import com.ferdyhape.nearly.ui.theme.Plum40
import com.ferdyhape.nearly.ui.theme.PlumInkVariant
import com.ferdyhape.nearly.ui.theme.PlumOutlineVariant
import kotlinx.coroutines.delay

private const val PHOTO_RES_NAME = "loading_photo"
private const val POLAROID_TILT = -5f
private const val POLAROID_WIDTH_FRACTION = 0.66f
private const val TRACK_WIDTH_FRACTION = 0.56f
private const val PROGRESS_MS = 3000
private const val HOLD_PROGRESS = 0.7f
private const val BYLINE_DELAY_MS = 700L
private const val BYLINE_FADE_MS = 900
private const val BYLINE_RISE_PX = 14f
private val BYLINE_SPACING = 1.6.sp
private val ByLineGap = 6.dp
private const val TAPE_ALPHA = 0.8f
private val PolaroidPadding = 9.dp
private val PolaroidCaptionPad = 34.dp
private val PolaroidRadius = 6.dp
private val TrackHeight = 4.dp
private val TapeWidth = 34.dp
private val TapeHeight = 16.dp
private val PolaroidShadow = 14.dp
private val WordmarkGap = 34.dp
private val TrackGap = 16.dp
private val PhotoRadius = 3.dp
private val CaptionOffset = 24.dp

/** Minimum time the overlay stays up so the bar can finish. */
const val LOADING_MIN_MS = PROGRESS_MS.toLong() + 300L

/**
 * Cold-start loading screen: the owner's photo in a tilted polaroid frame, the wordmark, and a
 * progress bar. The photo is a local resource that is not in the repository; without it a plain
 * placeholder fills the frame. [hold] (debug testing only) stalls the bar so the screen looks stuck.
 */
@Composable
fun LoadingScreen(
    modifier: Modifier = Modifier,
    hold: Boolean = false,
) {
    val dark = isSystemInDarkTheme()
    val background = if (dark) Aubergine else Blush90
    val ink = if (dark) Color.White else Plum30
    val soft = if (dark) AubergineOutline else PlumInkVariant
    val trackColor = if (dark) AubergineVariant else PlumOutlineVariant
    val accent = if (dark) Orchid80 else Plum40
    val progress = remember { Animatable(0f) }
    LaunchedEffect(hold) {
        val target = if (hold) HOLD_PROGRESS else 1f
        progress.animateTo(target, tween(PROGRESS_MS, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = modifier.fillMaxSize().background(background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Polaroid(caption = "nearly ♥", captionColor = soft)
        Text(
            text = "Nearly",
            color = ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = WordmarkGap),
        )
        ByLine(soft = soft, accent = accent)
        Box(
            Modifier
                .padding(top = TrackGap)
                .fillMaxWidth(TRACK_WIDTH_FRACTION)
                .height(TrackHeight)
                .clip(RoundedCornerShape(TrackHeight / 2))
                .background(trackColor)
                .drawBehind {
                    drawRect(accent, topLeft = Offset.Zero, size = Size(size.width * progress.value, size.height))
                },
        )
    }
}

@Composable
private fun ByLine(
    soft: Color,
    accent: Color,
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(BYLINE_DELAY_MS)
        reveal.animateTo(1f, tween(BYLINE_FADE_MS))
    }
    val text =
        buildAnnotatedString {
            withStyle(SpanStyle(color = soft, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Light)) {
                append("by ")
            }
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) { append("ferdyhape") }
            withStyle(SpanStyle(color = soft, fontWeight = FontWeight.Light)) { append(".com") }
        }
    Text(
        text = text,
        fontSize = 13.sp,
        letterSpacing = BYLINE_SPACING,
        modifier =
            Modifier
                .padding(top = ByLineGap)
                .graphicsLayer {
                    alpha = reveal.value
                    translationY = (1f - reveal.value) * BYLINE_RISE_PX
                },
    )
}

@SuppressLint("DiscouragedApi")
@Composable
private fun Polaroid(
    caption: String,
    captionColor: Color,
) {
    val context = LocalContext.current
    val photoId = remember { context.resources.getIdentifier(PHOTO_RES_NAME, "drawable", context.packageName) }
    Box(
        Modifier
            .fillMaxWidth(POLAROID_WIDTH_FRACTION)
            .rotate(POLAROID_TILT)
            .shadow(PolaroidShadow, RoundedCornerShape(PolaroidRadius))
            .background(Color.White, RoundedCornerShape(PolaroidRadius))
            .padding(
                start = PolaroidPadding,
                end = PolaroidPadding,
                top = PolaroidPadding,
                bottom = PolaroidCaptionPad,
            ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(PhotoRadius))
                .background(Orchid80),
        ) {
            if (photoId != 0) {
                Image(
                    painter = painterResource(photoId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = caption,
            color = captionColor,
            fontSize = 11.sp,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = CaptionOffset),
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(width = TapeWidth, height = TapeHeight)
                .background(Orchid80.copy(alpha = TAPE_ALPHA)),
        )
    }
}
