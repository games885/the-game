package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldContainer
import com.example.ui.theme.DreadBorder
import com.example.ui.theme.DreadSurfaceElevated
import com.example.ui.theme.FogAsh
import com.example.ui.theme.OwnerPurple
import com.example.ui.theme.OwnerPurpleContainer
import com.example.ui.theme.SpectralTeal
import com.example.ui.theme.ToxicGreen

@Composable
fun CoinBadge(
    coins: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Coins",
                tint = BrassGoldBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "%,d".format(coins),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = BrassGoldBright
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = BrassGoldContainer,
            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
            modifier = modifier
        ) { content() }
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BrassGoldContainer,
            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
            modifier = modifier
        ) { content() }
    }
}

@Composable
fun OwnerBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = OwnerPurpleContainer,
        border = BorderStroke(1.dp, OwnerPurple.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Owner active",
                tint = OwnerPurple,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "OWNER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = OwnerPurple
            )
        }
    }
}

@Composable
fun OfflineModeBanner(
    modifier: Modifier = Modifier,
    isOnline: Boolean = true,
    label: String = "Cloud Multiplayer Active • Live rooms, friends & Owner sync enabled"
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isOnline) Color(0xFF0A1B1D).copy(alpha = 0.92f) else DreadSurfaceElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, if (isOnline) SpectralTeal.copy(alpha = 0.55f) else DreadBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Rounded.Shield else Icons.Rounded.WifiOff,
                contentDescription = if (isOnline) "Online multiplayer active" else "Offline mode",
                tint = if (isOnline) SpectralTeal else BrassGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOnline) SpectralTeal else FogAsh
            )
        }
    }
}

@Composable
fun VoiceVuMeter(
    level: Float,
    isSpeaking: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val barColor by animateColorAsState(
        targetValue = when {
            !isActive -> FogAsh.copy(alpha = 0.35f)
            level > 0.65f -> BloodCrimson
            isSpeaking -> SpectralTeal
            else -> ToxicGreen
        },
        label = "vu_color"
    )
    Row(
        modifier = modifier
            .height(14.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0A0C10))
            .padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val segments = 12
        for (i in 0 until segments) {
            val threshold = (i + 1).toFloat() / segments
            val lit = isActive && level >= threshold * 0.85f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (lit) barColor else Color(0xFF1F2430))
            )
        }
    }
}

@Composable
fun HorrorSectionHeader(
    label: String,
    accent: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .background(
                    Brush.verticalGradient(listOf(accent, Color.Transparent))
                )
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}
