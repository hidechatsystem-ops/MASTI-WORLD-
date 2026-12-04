package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalMastiColors

data class ProfileThemePalette(
    val key: String,
    val label: String,
    val accent: Color,
    val secondary: Color
)

@Composable
fun profileThemePalette(themeKey: String): ProfileThemePalette {
    val masti = LocalMastiColors.current
    return when (themeKey) {
        "cyber_magenta" -> ProfileThemePalette("cyber_magenta", "Cyber Magenta", masti.magentaSpark, masti.neonPurple)
        "midnight_cyan" -> ProfileThemePalette("midnight_cyan", "Midnight Cyan", masti.cyanPulse, masti.electricPurple)
        "aurora_gold" -> ProfileThemePalette("aurora_gold", "Aurora Gold", masti.warnAmber, masti.magentaSpark)
        "crimson_pulse" -> ProfileThemePalette("crimson_pulse", "Crimson Pulse", masti.dangerRose, masti.neonPurple)
        else -> ProfileThemePalette("obsidian_neon", "Obsidian Neon", masti.neonPurple, masti.electricPurple)
    }
}

fun frameLabel(frameKey: String): String = when (frameKey) {
    "neon_halo" -> "Neon Halo"
    "cyber_ring" -> "Cyber Ring"
    "solar_flare" -> "Solar Flare"
    "emerald_shield" -> "Emerald Shield"
    else -> "Classic"
}

@Composable
fun AnimatedFrameAvatar(
    profileFrame: String,
    avatarKey: String,
    photoUrl: String,
    size: Dp,
    contentDescription: String,
    reducedMotion: Boolean = rememberReducedMotion(),
    modifier: Modifier = Modifier
) {
    val masti = LocalMastiColors.current
    val context = LocalContext.current
    val fallbackRes = resolveMastiDrawable(avatarKey)

    val ringColors = when (profileFrame) {
        "neon_halo" -> listOf(masti.neonPurple, masti.cyanPulse, masti.magentaSpark, masti.neonPurple)
        "cyber_ring" -> listOf(masti.cyanPulse, masti.electricPurple, masti.cyanPulse)
        "solar_flare" -> listOf(masti.warnAmber, masti.magentaSpark, masti.neonPurple, masti.warnAmber)
        "emerald_shield" -> listOf(masti.safeGreen, masti.cyanPulse, masti.safeGreen)
        else -> listOf(masti.neonPurple, masti.electricPurple)
    }

    val rotation = if (profileFrame == "none" || reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "avatar_frame_spin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frame_angle"
        )
        angle
    }

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        if (profileFrame != "none") {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .rotate(rotation)
                    .border(width = 3.dp, brush = Brush.sweepGradient(ringColors), shape = CircleShape)
            )
        }
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(photoUrl.ifBlank { fallbackRes })
                .crossfade(!reducedMotion)
                .build(),
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(if (profileFrame == "none") size else size - 8.dp)
                .clip(CircleShape)
                .then(
                    if (profileFrame == "none") {
                        Modifier.border(2.dp, masti.neonPurple, CircleShape)
                    } else Modifier
                )
        )
    }
}

@Composable
fun ShimmerPlaceholderCard(
    height: Dp = 120.dp,
    reducedMotion: Boolean = rememberReducedMotion(),
    modifier: Modifier = Modifier
) {
    val masti = LocalMastiColors.current
    val shift = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "shimmer_loading")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        )
        anim
    }

    val brush = Brush.linearGradient(
        colors = listOf(
            masti.secondaryBackground,
            masti.electricPurple.copy(alpha = 0.25f),
            masti.secondaryBackground
        ),
        start = Offset(shift * 600f - 300f, 0f),
        end = Offset(shift * 600f + 200f, 180f)
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, masti.subtleBorder),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
    ) {}
}

@Composable
fun OfflineStatusBanner(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val masti = LocalMastiColors.current
    AnimatedVisibility(
        visible = !isOnline,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = masti.warnAmber.copy(alpha = 0.20f),
            border = BorderStroke(1.dp, masti.warnAmber),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("offline_status_banner")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = "Offline indicator",
                    tint = masti.warnAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Offline mode — cached data shown; cloud changes sync when back online.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
