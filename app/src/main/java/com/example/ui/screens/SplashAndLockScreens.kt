package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DashmeMonogramLogo
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.DeepPurpleDark
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import kotlinx.coroutines.delay

@Composable
fun DashmeSplashScreen(
    businessName: String,
    tagline: String,
    onSplashFinished: () -> Unit
) {
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        alpha.animateTo(1f, animationSpec = tween(450))
        delay(650)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DeepPurpleDark, DeepPurple, RoyalPurple)
                )
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            DashmeMonogramLogo(
                size = 112.dp,
                modifier = Modifier.scale(scale.value)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = businessName.ifBlank { "Dashme Couture" },
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                ),
                modifier = Modifier.alpha(alpha.value)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MANAGER",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = CoutureGold,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.alpha(alpha.value)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = tagline.ifBlank { "Create. Manage. Deliver." },
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = PureWhite.copy(alpha = 0.85f),
                    letterSpacing = 1.sp
                ),
                modifier = Modifier.alpha(alpha.value)
            )
        }
    }
}

@Composable
fun PinLockScreen(
    businessName: String,
    onPinAttempt: (String, (Boolean) -> Unit) -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submitDigit(digit: String) {
        if (entered.length >= 4) return
        errorMessage = null
        val updated = entered + digit
        entered = updated
        if (updated.length == 4) {
            onPinAttempt(updated) { ok ->
                if (!ok) {
                    entered = ""
                    errorMessage = "Incorrect PIN. Please try again."
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepPurpleDark, DeepPurple)))
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            DashmeMonogramLogo(size = 76.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = businessName.ifBlank { "Dashme Couture" },
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = CormorantGaramondFamily,
                    color = PureWhite
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = CoutureGold, modifier = Modifier.size(16.dp))
                Text(
                    text = "  Enter 4-Digit Owner PIN",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { index ->
                    val filled = index < entered.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (filled) CoutureGold else PureWhite.copy(alpha = 0.15f))
                            .border(1.5.dp, CoutureGold, CircleShape)
                    )
                }
            }
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoutureGold
                )
            }
            Spacer(modifier = Modifier.height(28.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(modifier = Modifier.size(68.dp))
                            "DEL" -> Surface(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (entered.isNotEmpty()) {
                                            entered = entered.dropLast(1)
                                            errorMessage = null
                                        }
                                    }
                                    .testTag("pin_backspace"),
                                color = PureWhite.copy(alpha = 0.08f),
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = PureWhite
                                    )
                                }
                            }
                            else -> Surface(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable { submitDigit(key) }
                                    .testTag("pin_key_$key"),
                                color = PureWhite.copy(alpha = 0.14f),
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            color = PureWhite,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
