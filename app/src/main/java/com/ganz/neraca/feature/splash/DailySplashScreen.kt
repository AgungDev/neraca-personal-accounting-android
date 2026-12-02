package com.ganz.neraca.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ganz.neraca.core.designsystem.BalanceScaleLogo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DailySplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleAnim = remember { Animatable(0.84f) }
    val alphaAnim = remember { Animatable(0f) }
    val beamTilt = remember { Animatable(-10f) }
    val textAlpha = remember { Animatable(0f) }
    val progressAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            alphaAnim.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        }
        launch {
            scaleAnim.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            beamTilt.animateTo(5f, animationSpec = tween(450, easing = FastOutSlowInEasing))
            beamTilt.animateTo(-2f, animationSpec = tween(350, easing = FastOutSlowInEasing))
            beamTilt.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
        }
        launch {
            delay(750)
            textAlpha.animateTo(1f, animationSpec = tween(600, easing = FastOutSlowInEasing))
        }
        launch {
            progressAnim.animateTo(1f, animationSpec = tween(2000, easing = LinearEasing))
        }
        delay(4150)
        onFinished()
    }

    val deepEmerald = Color(0xFF072922)
    val midEmerald = Color(0xFF0E473B)
    val darkObsidian = Color(0xFF061613)
    val mintHighlight = Color(0xFF5AE0BD)
    val champagneGold = Color(0xFFE7BC66)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(deepEmerald, midEmerald, darkObsidian)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .safeDrawingPadding()
            .padding(horizontal = 32.dp, vertical = 28.dp)
    ) {
        // Subtle ambient radial halo behind logo
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.Center)
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value * 0.25f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(mintHighlight.copy(alpha = 0.45f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(scaleAnim.value)
                    .alpha(alphaAnim.value)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                BalanceScaleLogo(
                    modifier = Modifier.size(74.dp),
                    primaryColor = mintHighlight,
                    accentColor = champagneGold,
                    tiltDegrees = beamTilt.value,
                    strokeWidthDp = 3.2.dp
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier.alpha(textAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NERACA",
                    style = MaterialTheme.typography.displaySmall.copy(
                        letterSpacing = 6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "PERSONAL ACCOUNTING",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 2.6.sp
                    ),
                    color = mintHighlight.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(champagneGold.copy(alpha = 0.8f))
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Catat. Kelola. Evaluasi.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .alpha(textAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressAnim.value)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(mintHighlight, champagneGold)
                            )
                        )
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Akuntansi Pribadi Offline",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f)
            )
        }
    }
}
