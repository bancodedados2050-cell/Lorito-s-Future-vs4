package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameData
import com.example.data.ShipId
import com.example.graphics.ShipSpriteCache
import com.example.ui.theme.HoloPanelBg
import com.example.ui.theme.HoloPanelBorder

@Composable
fun HoloPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = HoloPanelBorder,
    cornerRadius: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = HoloPanelBg,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(content = content)
    }
}

@Composable
fun ShipArtwork(
    shipId: ShipId,
    modifier: Modifier = Modifier,
) {
    val sprite by ShipSpriteCache.shipBitmap.collectAsState()
    val ship = GameData.shipById(shipId.id)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ship.glowColor.copy(alpha = 0.25f),
                        Color(0xFF040814),
                    )
                )
            )
            .border(1.dp, ship.primaryColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (sprite != null) {
            Image(
                bitmap = sprite!!,
                contentDescription = "Nave ${ship.name}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(0.88f),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.player_ship_cropped),
                contentDescription = "Nave ${ship.name}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(0.88f),
            )
        }
    }
}
