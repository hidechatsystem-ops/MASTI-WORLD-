package com.example.ui.components

import android.animation.ValueAnimator
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.LocalMastiColors
import kotlin.math.PI
import kotlin.math.sin

enum class MastiTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    VIDEOS("videos", "Videos", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    AI("ai", "AI", Icons.Filled.SmartToy, Icons.Outlined.SmartToy),
    GAMES("games", "Games", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    CHAT("chat", "Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@DrawableRes
fun resolveMastiDrawable(key: String): Int {
    return when (key) {
        "neon_stage" -> R.drawable.img_video_neon_stage_1796398709226
        "neon_arena" -> R.drawable.img_game_neon_arena_1796398710750
        "creator_vibe" -> R.drawable.img_video_creator_vibe_1796398709772
        else -> R.drawable.img_masti_3d_emblem_1796398708731
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val animatorsEnabled = runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        !animatorsEnabled || scale == 0f
    }
}

private data class PurpleParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phase: Float,
    val baseAlpha: Float
)

@Composable
fun MastiParticleBackground(
    reducedMotion: Boolean = rememberReducedMotion(),
    modifier: Modifier = Modifier
) {
    val mastiColors = LocalMastiColors.current
    val particles = remember {
        listOf(
            PurpleParticle(0.12f, 0.16f, 22f, 1.0f, 0.2f, 0.26f),
            PurpleParticle(0.84f, 0.12f, 34f, 0.7f, 1.1f, 0.20f),
            PurpleParticle(0.28f, 0.34f, 10f, 1.4f, 2.0f, 0.35f),
            PurpleParticle(0.72f, 0.28f, 14f, 1.1f, 0.8f, 0.30f),
            PurpleParticle(0.08f, 0.52f, 26f, 0.8f, 2.6f, 0.22f),
            PurpleParticle(0.92f, 0.48f, 18f, 1.2f, 1.7f, 0.28f),
            PurpleParticle(0.45f, 0.20f, 8f, 1.6f, 3.1f, 0.40f),
            PurpleParticle(0.60f, 0.65f, 28f, 0.9f, 0.4f, 0.18f),
            PurpleParticle(0.22f, 0.78f, 16f, 1.3f, 2.3f, 0.32f),
            PurpleParticle(0.80f, 0.82f, 24f, 0.85f, 1.5f, 0.24f),
            PurpleParticle(0.50f, 0.88f, 12f, 1.5f, 0.9f, 0.36f),
            PurpleParticle(0.35f, 0.58f, 7f, 1.7f, 2.9f, 0.42f)
        )
    }

    val phaseProgress = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "masti_particles")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_phase"
        )
        anim
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { p ->
            val driftY = if (reducedMotion) 0f else sin(phaseProgress * p.speedFactor + p.phase) * 18.dp.toPx()
            val driftX = if (reducedMotion) 0f else sin(phaseProgress * p.speedFactor * 0.6f + p.phase) * 10.dp.toPx()
            val cx = (size.width * p.xFraction) + driftX
            val cy = (size.height * p.yFraction) + driftY
            val radius = p.radiusDp.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mastiColors.neonPurple.copy(alpha = p.baseAlpha),
                        mastiColors.electricPurple.copy(alpha = p.baseAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius * 2.2f
                ),
                radius = radius * 2.2f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = mastiColors.neonPurple.copy(alpha = (p.baseAlpha + 0.15f).coerceAtMost(0.75f)),
                radius = radius * 0.25f,
                center = Offset(cx, cy)
            )
        }
    }
}

@Composable
fun MastiAmbientBackground(
    showParticles: Boolean = false,
    reducedMotion: Boolean = rememberReducedMotion(),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val mastiColors = LocalMastiColors.current
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            mastiColors.secondaryBackground,
            MaterialTheme.colorScheme.background
        )
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        if (showParticles) {
            MastiParticleBackground(reducedMotion = reducedMotion)
        }
        content()
    }
}

@Composable
fun MastiAnimatedLogo(
    size: Dp = 104.dp,
    showLightSweep: Boolean = false,
    reducedMotion: Boolean = rememberReducedMotion(),
    modifier: Modifier = Modifier
) {
    val mastiColors = LocalMastiColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "logo_pulse")
    val pulseScale = if (reducedMotion) {
        1f
    } else {
        val anim by infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        anim
    }

    val sweepProgress = if (!showLightSweep || reducedMotion) {
        -1f
    } else {
        val anim by infiniteTransition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "light_sweep"
        )
        anim
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .scale(pulseScale)
            .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                ambientColor = mastiColors.neonPurple,
                spotColor = mastiColors.neonPurple
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        mastiColors.neonPurple.copy(alpha = 0.35f),
                        mastiColors.electricPurple.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(mastiColors.neonPurple, mastiColors.cyanPulse, mastiColors.electricPurple)
                ),
                shape = CircleShape
            )
            .padding(6.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_masti_3d_emblem_1796398708731),
            contentDescription = "Masti World 3D emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
        if (showLightSweep && !reducedMotion && sweepProgress >= -0.4f) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            ) {
                val bandWidth = this.size.width * 0.45f
                val startX = (this.size.width * sweepProgress) - bandWidth
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            mastiColors.neonPurple.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + bandWidth, this.size.height)
                    )
                )
            }
        }
    }
}

@Composable
fun GoogleMulticolorLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        val style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Red (top)
        drawArc(
            color = GoogleRed,
            startAngle = 205f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Yellow (left)
        drawArc(
            color = GoogleYellow,
            startAngle = 135f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Green (bottom)
        drawArc(
            color = GoogleGreen,
            startAngle = 42f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Blue (right arc)
        drawArc(
            color = GoogleBlue,
            startAngle = -5f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Blue (horizontal bar of G)
        val cy = size.height / 2f
        drawLine(
            color = GoogleBlue,
            start = Offset(size.width * 0.5f, cy),
            end = Offset(size.width - inset * 0.4f, cy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowingBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val mastiColors = LocalMastiColors.current
    val borderBrush = if (glowingBorder) {
        Brush.linearGradient(listOf(mastiColors.neonPurple, mastiColors.electricPurple.copy(alpha = 0.6f)))
    } else {
        Brush.linearGradient(listOf(mastiColors.subtleBorder, mastiColors.glowBorder.copy(alpha = 0.35f)))
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = mastiColors.glassSurface,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 4.dp,
        modifier = modifier
            .shadow(
                elevation = if (glowingBorder) 14.dp else 6.dp,
                shape = MaterialTheme.shapes.large,
                ambientColor = mastiColors.electricPurple.copy(alpha = 0.35f),
                spotColor = mastiColors.neonPurple.copy(alpha = 0.35f)
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onClick)
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NeonGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "neon_button"
) {
    val mastiColors = LocalMastiColors.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val interactiveScale by animateFloatAsState(
        targetValue = when {
            reducedMotion || !enabled -> 1f
            isPressed -> 0.96f
            isHovered -> 1.02f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "neon_button_scale"
    )

    val gradient = Brush.horizontalGradient(
        colors = listOf(mastiColors.electricPurple, mastiColors.neonPurple)
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = mastiColors.mutedText.copy(alpha = 0.25f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .height(52.dp)
            .scale(interactiveScale)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = mastiColors.neonPurple,
                spotColor = mastiColors.neonPurple
            )
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) gradient else Brush.horizontalGradient(
                        listOf(mastiColors.mutedText.copy(alpha = 0.3f), mastiColors.mutedText.copy(alpha = 0.3f))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MastiBottomNavBar(
    currentTab: MastiTab,
    onSelectTab: (MastiTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val mastiColors = LocalMastiColors.current
    Surface(
        color = mastiColors.secondaryBackground.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, mastiColors.glowBorder.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                ambientColor = mastiColors.neonPurple,
                spotColor = mastiColors.neonPurple
            )
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            MastiTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tab_scale"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) mastiColors.neonPurple else mastiColors.mutedText,
                    label = "tab_tint"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) mastiColors.electricPurple.copy(alpha = 0.22f)
                            else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp)
                        .testTag("nav_tab_${tab.route}")
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = iconTint,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(scale)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onSurface else mastiColors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MastiNavRail(
    currentTab: MastiTab,
    onSelectTab: (MastiTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val mastiColors = LocalMastiColors.current
    NavigationRail(
        containerColor = mastiColors.secondaryBackground,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        MastiAnimatedLogo(size = 44.dp)
        Spacer(modifier = Modifier.height(20.dp))
        MastiTab.entries.forEach { tab ->
            val selected = tab == currentTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label, maxLines = 1) },
                modifier = Modifier.testTag("rail_tab_${tab.route}")
            )
        }
    }
}
