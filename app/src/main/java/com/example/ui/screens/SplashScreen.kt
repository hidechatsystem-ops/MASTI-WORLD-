package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MastiAmbientBackground
import com.example.ui.components.MastiAnimatedLogo
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.LocalMastiColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val scale = remember { Animatable(if (reducedMotion) 1f else 0.8f) }
    val alpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val mastiColors = LocalMastiColors.current

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            scale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
            alpha.animateTo(1f, animationSpec = tween(450))
            delay(950)
        } else {
            delay(650)
        }
        onFinished()
    }

    MastiAmbientBackground(showParticles = true, reducedMotion = reducedMotion) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .alpha(alpha.value)
        ) {
            MastiAnimatedLogo(
                size = 140.dp,
                showLightSweep = true,
                reducedMotion = reducedMotion,
                modifier = Modifier.scale(scale.value)
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "MASTI WORLD",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your Friends. Your Videos. Your Masti.",
                style = MaterialTheme.typography.titleMedium,
                color = mastiColors.neonPurple,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(36.dp))
            LinearProgressIndicator(
                color = mastiColors.neonPurple,
                trackColor = mastiColors.electricPurple.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier.size(width = 180.dp, height = 5.dp)
            )
        }
    }
}
