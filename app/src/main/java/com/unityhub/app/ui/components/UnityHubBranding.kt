package com.unityhub.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unityhub.app.R

/** UnityHub's forest-green, terracotta, and muted-gold brand gradient. */
val UnityHubBrandGradient: Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF315C46),
        Color(0xFFA7523B),
        Color(0xFFB59A5A)
    )
)

@Composable
fun UnityHubLogoMark(
    modifier: Modifier = Modifier,
    contentDescription: String? = "UnityHub logo"
) {
    Image(
        painter = painterResource(R.drawable.unityhub_mark),
        contentDescription = contentDescription,
        modifier = modifier
    )
}

@Composable
fun UnityHubWordmark(
    modifier: Modifier = Modifier,
    baseColor: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: TextUnit = 21.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    letterSpacing: TextUnit = (-0.6).sp
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = baseColor)) { append("Unity") }
            withStyle(SpanStyle(brush = UnityHubBrandGradient)) { append("Hub") }
        },
        modifier = modifier,
        fontSize = fontSize,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing
    )
}

@Composable
fun UnityHubLoadingScreen(modifier: Modifier = Modifier) {
    val motionEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val transition = rememberInfiniteTransition(label = "unityhub-loading-logo")
    val animatedLogoScale by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "unityhub-loading-logo-scale"
    )
    val logoScale = if (motionEnabled) animatedLogoScale else 1f

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(13.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UnityHubLogoMark(Modifier.size(88.dp).scale(logoScale))
            UnityHubWordmark(
                baseColor = MaterialTheme.colorScheme.onBackground,
                fontSize = 27.sp
            )
            Text(
                "PLAN · LEAD · WORSHIP · TOGETHER",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.1.sp
            )
            if (motionEnabled) {
                CircularProgressIndicator(
                    modifier = Modifier.size(25.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.5.dp
                )
            } else {
                Text(
                    "Restoring your workspace…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
