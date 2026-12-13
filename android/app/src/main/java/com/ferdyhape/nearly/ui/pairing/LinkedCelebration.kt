package com.ferdyhape.nearly.ui.pairing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.LINK_STEP
import com.ferdyhape.nearly.ui.components.LinkThread
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.Motion

/** The moment two phones link: the line fills and a heart pops, then the flow moves on. */
@Composable
fun LinkedCelebration(modifier: Modifier = Modifier) {
    var joined by remember { mutableStateOf(false) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        joined = true
        pop.animateTo(1f, tween(Motion.SLOW, easing = Motion.EaseOut))
    }
    val initials = rememberThreadInitials(withPartner = true)
    OnboardingPage(modifier = modifier, step = LINK_STEP, foot = {}) {
        LinkThread(
            linked = joined,
            description = stringResource(R.string.pairing_linked_description),
            selfInitial = initials.self,
            partnerInitial = initials.partner,
            celebrate = true,
        )
        OnboardingHeading(stringResource(R.string.pairing_link_title), lead = null)
        Icon(
            Icons.Default.Favorite,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Dimens.Icon32).graphicsLayer(scaleX = pop.value, scaleY = pop.value),
        )
        Text(
            stringResource(R.string.pairing_linked_now),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
