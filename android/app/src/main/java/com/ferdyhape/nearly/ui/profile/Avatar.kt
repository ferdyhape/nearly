package com.ferdyhape.nearly.ui.profile

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.ferdyhape.nearly.ui.components.rememberReducedMotion
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion
import com.ferdyhape.nearly.ui.theme.nearly

/** The person's photo, or their initials in a coloured circle when there is no photo. */
@Composable
fun Avatar(
    name: String,
    photo: Bitmap?,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.Avatar96,
) {
    val base = modifier.size(size).clip(CircleShape).semantics { contentDescription = description }
    val reduced = rememberReducedMotion()
    if (photo != null) {
        val fade = remember(photo) { Animatable(if (reduced) 1f else 0f) }
        LaunchedEffect(photo) { if (fade.value < 1f) fade.animateTo(1f, tween(Motion.SLOW)) }
        Image(
            photo.asImageBitmap(),
            contentDescription = null,
            modifier = base.graphicsLayer { alpha = fade.value },
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(base.background(MaterialTheme.nearly.self), contentAlignment = Alignment.Center) {
            Text(
                initialsOf(name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.nearly.onSelf,
            )
        }
    }
}

/** Opens the system photo picker (no permission needed) and reports the chosen image. */
@Composable
fun rememberPhotoPicker(onPicked: (Uri) -> Unit): () -> Unit {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onPicked(uri)
        }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}
