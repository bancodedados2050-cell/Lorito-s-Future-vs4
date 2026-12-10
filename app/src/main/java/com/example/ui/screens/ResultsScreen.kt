package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameData
import com.example.data.GameRules
import com.example.data.MissionResult
import com.example.data.PlayerSaveData
import com.example.data.WorldAccessMode
import com.example.data.WorldConfig
import com.example.ui.components.HoloPanel
import com.example.ui.components.ShipArtwork
import com.example.ui.theme.AmberStar
import com.example.ui.theme.BlueDeep
import com.example.ui.theme.CyanButton
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldPix
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RedBoss
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SpaceBg
import com.example.ui.theme.TextWhite

@Composable
fun ResultsScreen(
    result: MissionResult,
    save: PlayerSaveData,
    paidUnlockedWorlds: List<String>,
    onReplay: () -> Unit,
    onNextMission: (String) -> Unit,
    onRequestPayWorld: (WorldConfig) -> Unit,
    onGoHangar: () -> Unit,
    onGoMenu: () -> Unit,
    onGoPhaseOne: () -> Unit,
) {
    val currentIdx = GameData.MISSIONS.indexOfFirst { it.id == result.mission.id }
    val nextMission = if (currentIdx >= 0 && currentIdx + 1 < GameData.MISSIONS.size) {
        GameData.MISSIONS[currentIdx + 1]
    } else null
    val nextWorld = nextMission?.let { GameData.worldById(it.worldId.id) }
    val nextWorldLockedPaid = nextWorld != null &&
        nextWorld.accessMode == WorldAccessMode.PAID &&
        !GameRules.isWorldAccessible(nextWorld.id, save, paidUnlockedWorlds)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        HoloPanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(16.dp),
            cornerRadius = 18.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${result.world.name} · ${result.mission.title}",
                            color = SlateMuted,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = if (result.victory) "Missão Concluída" else "Nave Abatida",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            color = if (result.victory) CyanPrimary else RedBoss,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (n in 1..3) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (n <= result.starsEarned) AmberStar else SlateBorder,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShipArtwork(
                        shipId = result.ship.id,
                        modifier = Modifier
                            .width(108.dp)
                            .height(78.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(result.ship.name, style = MaterialTheme.typography.titleLarge)
                        Text(result.ship.classLabel, color = SlateMuted, fontSize = 12.sp)
                        if (result.isNewRecord) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.EmojiEvents, null, tint = AmberStar, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Novo Recorde!", color = AmberStar, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ResultMetricBox("Pontuação Final", result.score.toString(), TextWhite, Modifier.weight(1f))
                    ResultMetricBox("Energia Obtida", "+${result.rewardEarned}", CyanPrimary, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ResultMetricBox("Alvos Destruídos", result.enemiesDestroyed.toString(), TextWhite, Modifier.weight(1f))
                    ResultMetricBox("Tempo de Voo", "${result.durationSeconds}s", TextWhite, Modifier.weight(1f))
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (result.victory && nextMission != null) {
                        if (nextWorldLockedPaid) {
                            Button(
                                onClick = { onRequestPayWorld(nextWorld) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPix, contentColor = SpaceBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("results_pay_next_world_button"),
                            ) {
                                Icon(Icons.Filled.CreditCard, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Desbloquear Fase ${nextWorld.phaseOrder} via Pix", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onNextMission(nextMission.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanButton, contentColor = SpaceBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("results_next_mission_button"),
                            ) {
                                Text("Próxima Missão", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp))
                            }
                        }
                    } else {
                        Button(
                            onClick = onReplay,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanButton, contentColor = SpaceBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("results_replay_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Jogar Novamente", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onGoHangar,
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = BlueDeep.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("results_hangar_button"),
                        ) {
                            Icon(Icons.Filled.Build, null, tint = CyanPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hangar", color = TextWhite, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = onGoMenu,
                            border = BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("results_menu_button"),
                        ) {
                            Text("Menu Principal", color = TextWhite)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (result.victory && nextMission != null) {
                            OutlinedButton(
                                onClick = onReplay,
                                border = BorderStroke(1.dp, SlateBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Text("Repetir", color = SlateMuted, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = onGoPhaseOne,
                            border = BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Text("Ir para 1ª Fase", color = CyanPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xB30F172A))
            .padding(12.dp),
    ) {
        Text(label, color = SlateMuted, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
    }
}
