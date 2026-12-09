package com.mydownloader.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mydownloader.app.R
import com.mydownloader.app.core.StartupSoundPlayer
import com.mydownloader.app.ui.theme.QyvroGlow
import com.mydownloader.app.ui.theme.QyvroNeon
import com.mydownloader.app.ui.theme.QyvroTeal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QyvroSplashScreen(onFinished: () -> Unit) {
    val progressAnim = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.76f) }
    val contentAlpha = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val wavePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    LaunchedEffect(Unit) {
        launch { StartupSoundPlayer.playStartupChime() }
        launch { contentAlpha.animateTo(1f, tween(650)) }
        launch { logoScale.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }

        // Smooth, unhurried progress animation (~2.8 seconds)
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing)
        )
        delay(220)
        onFinished()
    }

    val percent = (progressAnim.value * 100).toInt().coerceIn(0, 100)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E2920), Color(0xFF090D12), Color(0xFF05070A)),
                    radius = 950f
                )
            )
    ) {
        // Center Emblem + Animated Pulse Rings + Brand Text + Smooth Progress Bar
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = QyvroNeon.copy(alpha = 0.14f),
                        radius = (size.minDimension * 0.44f) * pulseScale,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = QyvroTeal.copy(alpha = 0.10f),
                        radius = (size.minDimension * 0.36f) * (1.06f - (pulseScale - 0.94f)),
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .scale(logoScale.value)
                        .clip(RoundedCornerShape(32.dp))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(listOf(QyvroGlow, QyvroTeal)),
                            shape = RoundedCornerShape(32.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_app_launcher),
                        contentDescription = "QYVRO Logo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "QYVRO",
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 5.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "PLAY & DOWNLOAD",
                color = QyvroGlow.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp
            )

            Spacer(Modifier.height(44.dp))

            // Smooth Neon Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF142024))
                    .border(1.dp, QyvroTeal.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressAnim.value.coerceAtLeast(0.02f))
                        .height(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.horizontalGradient(listOf(QyvroTeal, QyvroNeon, QyvroGlow)))
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Loading... $percent%",
                color = Color(0xFFE2F7EC),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(28.dp))

            // Subtle Audio Chime Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.alpha(0.65f + (wavePhase * 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(QyvroNeon.copy(alpha = 0.14f))
                        .border(1.dp, QyvroNeon.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = QyvroGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Clean Bottom Tagline
        Text(
            text = "Secure  •  Fast  •  Private",
            color = Color(0xFF6B8580),
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
        )
    }
}
