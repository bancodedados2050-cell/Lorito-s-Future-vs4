package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameData
import com.example.data.GameRules
import com.example.data.MissionConfig
import com.example.data.MissionType
import com.example.data.PlayerSaveData
import com.example.data.WorldAccessMode
import com.example.data.WorldConfig
import com.example.data.WorldId
import com.example.ui.components.HoloPanel
import com.example.ui.theme.AmberStar
import com.example.ui.theme.CyanButton
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.EmeraldPix
import com.example.ui.theme.HoloPanelBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RedBoss
import com.example.ui.theme.RedSoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SpaceBg
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.TextWhite

@Composable
fun WorldsScreen(
    save: PlayerSaveData,
    paidUnlockedWorlds: List<String>,
    onSelectWorld: (WorldId) -> Unit,
    onRequestPayWorld: (WorldConfig) -> Unit,
    onGoMissions: () -> Unit,
    onGoPhaseOne: () -> Unit,
    onResetToPhaseOne: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1040.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("Universo do Jogo", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Fases 1 a 5 (até a 15ª missão) são gratuitas e liberadas ao vencer cada setor; a partir da Fase 6 (16ª missão) o acesso é liberado via pagamento Pix validado.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onGoPhaseOne,
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("worlds_phase_one_button"),
            ) {
                Icon(Icons.Filled.Refresh, null, tint = CyanSoft, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Voltar à 1ª Fase", color = CyanSoft, fontSize = 12.sp)
            }

            if (!confirmReset) {
                OutlinedButton(
                    onClick = { confirmReset = true },
                    border = BorderStroke(1.dp, RedBoss.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("worlds_reset_button"),
                ) {
                    Icon(Icons.Filled.Delete, null, tint = RedSoft, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Resetar Jogo", color = RedSoft, fontSize = 12.sp)
                }
            } else {
                Button(
                    onClick = {
                        confirmReset = false
                        onResetToPhaseOne()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedBoss),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Confirmar Reset", fontSize = 12.sp)
                }
            }
        }

        GameData.WORLDS.forEach { w ->
            val unlocked = GameRules.isWorldAccessible(w.id, save, paidUnlockedWorlds)
            val selected = save.selectedWorldId == w.id.id
            val worldMissions = GameData.MISSIONS.filter { it.worldId == w.id }
            val completedInWorld = worldMissions.count { save.completedMissions.containsKey(it.id) }
            val grayscaleFilter = if (!unlocked) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            } else null

            HoloPanel(
                borderColor = if (selected) CyanPrimary else HoloPanelBorder,
                cornerRadius = 18.dp,
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp),
                    ) {
                        Image(
                            painter = painterResource(w.imageRes),
                            contentDescription = w.name,
                            contentScale = ContentScale.Crop,
                            colorFilter = grayscaleFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (unlocked) 0.9f else 0.4f),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, SpaceSurface)
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Fase ${w.phaseOrder} · ${w.sectorName} · ${w.difficultyLabel}",
                                    color = CyanPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(w.name, style = MaterialTheme.typography.titleLarge)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$completedInWorld/${worldMissions.size} missões",
                                    color = SlateLight,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = when {
                                        w.accessMode == WorldAccessMode.PAID && unlocked -> "Acesso Pago Ativo"
                                        w.accessMode == WorldAccessMode.PAID -> "R$ ${String.format(java.util.Locale.US, "%.2f", w.priceBrl).replace('.', ',')}"
                                        unlocked -> "Liberada"
                                        else -> "Progressão"
                                    },
                                    color = EmeraldPix,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(w.description, color = SlateLight, fontSize = 13.sp, lineHeight = 19.sp)
                        HorizontalDivider(color = SlateBorder)

                        if (unlocked) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onSelectWorld(w.id) },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) CyanPrimary else SlateBorder,
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selected) CyanPrimary.copy(alpha = 0.16f) else Color(0xFF0F172A),
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("world_select_${w.id.id}"),
                                ) {
                                    Text(
                                        if (selected) "Setor Ativo" else "Selecionar",
                                        color = if (selected) CyanSoft else TextWhite,
                                        fontSize = 13.sp,
                                    )
                                }
                                Button(
                                    onClick = {
                                        onSelectWorld(w.id)
                                        onGoMissions()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyanButton,
                                        contentColor = SpaceBg,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("world_missions_${w.id.id}"),
                                ) {
                                    Text("Ver Missões", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        } else if (w.accessMode == WorldAccessMode.PROGRESSION) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Conclua o chefe da Fase ${maxOf(1, w.phaseOrder - 1)}",
                                    color = SlateMuted,
                                    fontSize = 12.sp,
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF0F172A))
                                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Lock, null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bloqueada", color = SlateMuted, fontSize = 12.sp)
                                }
                            }
                        } else {
                            Button(
                                onClick = { onRequestPayWorld(w) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPix,
                                    contentColor = SpaceBg,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_pay_${w.id.id}"),
                            ) {
                                Icon(Icons.Filled.CreditCard, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "PAGAR COM PIX · R$ ${String.format(java.util.Locale.US, "%.2f", w.priceBrl).replace('.', ',')}",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsScreen(
    save: PlayerSaveData,
    paidUnlockedWorlds: List<String>,
    onSelectWorld: (WorldId) -> Unit,
    onLaunchMission: (MissionConfig) -> Unit,
    onRequestPayWorld: (WorldConfig) -> Unit,
    onGoPhaseOne: () -> Unit,
    onResetToPhaseOne: () -> Unit,
) {
    var filterWorld by remember { mutableStateOf(WorldId.fromId(save.selectedWorldId)) }
    LaunchedEffect(save.selectedWorldId) {
        filterWorld = WorldId.fromId(save.selectedWorldId)
    }

    val world = GameData.WORLDS.first { it.id == filterWorld }
    val worldAccessible = GameRules.isWorldAccessible(world.id, save, paidUnlockedWorlds)
    val list = GameData.MISSIONS.filter { it.worldId == filterWorld }
    val completedRecords = save.completedMissions.values.toList()

    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1040.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("Sistema de Missões", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Escolha um setor espacial e lance sua nave em combate real.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onGoPhaseOne,
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Filled.Refresh, null, tint = CyanSoft, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("1ª Fase", color = CyanSoft, fontSize = 12.sp)
            }
            if (!confirmReset) {
                OutlinedButton(
                    onClick = { confirmReset = true },
                    border = BorderStroke(1.dp, RedBoss.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Delete, null, tint = RedSoft, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Resetar", color = RedSoft, fontSize = 12.sp)
                }
            } else {
                Button(
                    onClick = {
                        confirmReset = false
                        onResetToPhaseOne()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedBoss),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Confirmar Reset", fontSize = 12.sp)
                }
            }
        }

        // World Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SpaceSurface)
                .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                .horizontalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GameData.WORLDS.forEach { w ->
                val active = filterWorld == w.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) CyanButton else Color.Transparent)
                        .minimumInteractiveComponentSize()
                        .testTag("missions_tab_${w.id.id}")
                        .clickable {
                            filterWorld = w.id
                            if (GameRules.isWorldAccessible(w.id, save, paidUnlockedWorlds)) {
                                onSelectWorld(w.id)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = w.name,
                        color = if (active) SpaceBg else SlateLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (!worldAccessible && world.accessMode == WorldAccessMode.PAID) {
            HoloPanel(borderColor = EmeraldPix.copy(alpha = 0.45f), cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Fase ${world.phaseOrder} · Acesso Pago Exclusivo", color = EmeraldPix, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Desbloqueie todas as missões de ${world.name} por R$ ${String.format(java.util.Locale.US, "%.2f", world.priceBrl).replace('.', ',')} via Pix.",
                        color = SlateLight,
                        fontSize = 13.sp,
                    )
                    Button(
                        onClick = { onRequestPayWorld(world) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPix, contentColor = SpaceBg),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.CreditCard, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PAGAR COM PIX", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        list.forEach { m ->
            val unlocked = GameRules.isMissionUnlocked(m.id, save, paidUnlockedWorlds)
            val record = save.completedMissions[m.id]

            HoloPanel(
                borderColor = if (m.type == MissionType.BOSS) RedBoss.copy(alpha = 0.45f) else HoloPanelBorder,
                cornerRadius = 16.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${world.name} · Missão ${m.order}", color = CyanPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Row {
                            for (n in 1..3) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (record != null && n <= record.stars) AmberStar else SlateBorder,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Text(m.title, style = MaterialTheme.typography.titleLarge)
                    Text(m.objectiveText, color = SlateLight, fontSize = 13.sp, lineHeight = 19.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Ondas: ${m.waves}", color = TextWhite, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                        Text("Recompensa: +${m.rewardEnergy}", color = CyanPrimary, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                    }

                    if (m.bossName != null) {
                        Text("Chefe: ${m.bossName}", color = RedSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (unlocked) {
                        Button(
                            onClick = { onLaunchMission(m) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (m.type == MissionType.BOSS) RedBoss else CyanButton,
                                contentColor = if (m.type == MissionType.BOSS) TextWhite else SpaceBg,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("mission_start_${m.id}"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (record != null) "Jogar Novamente" else "Iniciar Missão", fontWeight = FontWeight.Bold)
                        }
                    } else if (!worldAccessible && world.accessMode == WorldAccessMode.PAID) {
                        Button(
                            onClick = { onRequestPayWorld(world) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPix, contentColor = SpaceBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.CreditCard, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PAGAR COM PIX · R$ ${String.format(java.util.Locale.US, "%.2f", world.priceBrl).replace('.', ',')}", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F172A))
                                .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (worldAccessible) "Conclua a missão anterior" else "Conclua o chefe da Fase ${maxOf(1, world.phaseOrder - 1)}",
                                color = SlateMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // Completed Missions Log
        HoloPanel(cornerRadius = 16.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Missões Concluídas", style = MaterialTheme.typography.titleLarge)
                    Text("${completedRecords.size}/${GameData.MISSIONS.size}", color = SlateMuted, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                }

                if (completedRecords.isEmpty()) {
                    Text(
                        "Nenhuma missão concluída ainda. Inicie a Patrulha de Safira para registrar sua primeira vitória.",
                        color = SlateMuted,
                        fontSize = 13.sp,
                    )
                } else {
                    completedRecords.forEach { rec ->
                        val m = GameData.missionById(rec.missionId)
                        val w = GameData.worldById(m.worldId.id)
                        val s = GameData.shipById(rec.shipUsed)
                        HorizontalDivider(color = SlateBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("${w.name} · ${s.name}", color = SlateMuted, fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rec.bestScore.toString(), color = CyanPrimary, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row {
                                    for (n in 1..3) {
                                        Icon(
                                            Icons.Filled.Star,
                                            null,
                                            tint = if (n <= rec.stars) AmberStar else SlateBorder,
                                            modifier = Modifier.size(13.dp),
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
}
