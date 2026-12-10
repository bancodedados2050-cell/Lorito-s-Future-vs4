package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameData
import com.example.data.PlayerSaveData
import com.example.ui.components.HoloPanel
import com.example.ui.theme.CyanButton
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.HoloPanelBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SpaceBg
import com.example.ui.theme.TextWhite

@Composable
fun TitleScreen(
    save: PlayerSaveData,
    onEnterCommand: () -> Unit,
    onQuickPlay: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenAdmin: () -> Unit,
    onToggleSound: () -> Unit,
) {
    val completedCount = save.completedMissions.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBg)
    ) {
        Image(
            painter = painterResource(R.drawable.hero_space_backdrop),
            contentDescription = "Frota espacial futurista em órbita cósmica",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SpaceBg.copy(alpha = 0.55f),
                            SpaceBg.copy(alpha = 0.72f),
                            SpaceBg,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Utility Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.app_emblem_neon),
                    contentDescription = "Lorito's Future",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(42.dp)
                        .widthIn(max = 160.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xD9071024))
                            .border(1.dp, HoloPanelBorder, RoundedCornerShape(12.dp))
                            .minimumInteractiveComponentSize()
                            .testTag("title_account_button")
                            .clickable(onClick = onOpenAccount)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Conta / Pix",
                            color = SlateLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xD9071024))
                            .border(1.dp, HoloPanelBorder, RoundedCornerShape(12.dp))
                            .testTag("title_sound_toggle"),
                    ) {
                        Icon(
                            imageVector = if (save.soundEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = if (save.soundEnabled) "Desativar som" else "Ativar som",
                            tint = if (save.soundEnabled) CyanPrimary else SlateMuted,
                        )
                    }
                }
            }

            // Main Focal Content
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .padding(vertical = 24.dp),
            ) {
                val isWide = maxWidth >= 720.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroCopyColumn(
                            onQuickPlay = onQuickPlay,
                            onEnterCommand = onEnterCommand,
                            modifier = Modifier.weight(1.3f),
                        )
                        PilotSummaryCard(
                            save = save,
                            completedCount = completedCount,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        HeroCopyColumn(
                            onQuickPlay = onQuickPlay,
                            onEnterCommand = onEnterCommand,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        PilotSummaryCard(
                            save = save,
                            completedCount = completedCount,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Quiet Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1040.dp)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Progresso salvo no dispositivo",
                    color = SlateMuted,
                    fontSize = 11.sp,
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .minimumInteractiveComponentSize()
                        .testTag("title_admin_button")
                        .clickable(onClick = onOpenAdmin)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = SlateMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.cta_admin),
                        color = SlateMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCopyColumn(
    onQuickPlay: () -> Unit,
    onEnterCommand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.title_tagline),
            color = CyanPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Text(
            text = stringResource(R.string.app_name),
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            color = TextWhite,
        )

        Text(
            text = stringResource(R.string.title_description),
            style = MaterialTheme.typography.bodyLarge,
            color = SlateLight,
        )

        Row(
            modifier = Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onQuickPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanButton,
                    contentColor = SpaceBg,
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("title_play_now_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.cta_play_now),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }

            OutlinedButton(
                onClick = onEnterCommand,
                border = BorderStroke(1.dp, HoloPanelBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xD9071024),
                    contentColor = TextWhite,
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("title_main_menu_button"),
            ) {
                Text(
                    text = stringResource(R.string.cta_main_menu),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun PilotSummaryCard(
    save: PlayerSaveData,
    completedCount: Int,
    modifier: Modifier = Modifier,
) {
    HoloPanel(modifier = modifier, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.app_emblem_neon),
                contentDescription = "Logotipo Lorito's Future",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(104.dp),
            )

            HorizontalDivider(color = SlateLight.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TitleMetric(label = "Recorde", value = save.highScore.toString(), color = TextWhite)
                TitleMetric(label = "Energia", value = save.energyCoins.toString(), color = CyanPrimary)
                TitleMetric(label = "Missões", value = "$completedCount/${GameData.MISSIONS.size}", color = TextWhite)
            }
        }
    }
}

@Composable
private fun TitleMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = SlateMuted, fontSize = 12.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = color,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
    }
}
