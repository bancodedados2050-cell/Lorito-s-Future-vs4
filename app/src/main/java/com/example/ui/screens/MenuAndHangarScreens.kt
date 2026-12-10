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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Attractions
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameData
import com.example.data.GameRules
import com.example.data.GameScreen
import com.example.data.MissionConfig
import com.example.data.PlayerSaveData
import com.example.data.ShipId
import com.example.data.UpgradeKey
import com.example.data.WorldAccessMode
import com.example.data.WorldConfig
import com.example.ui.components.HoloPanel
import com.example.ui.components.ShipArtwork
import com.example.ui.theme.AmberStar
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.BlueDeep
import com.example.ui.theme.CyanButton
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.EmeraldPix
import com.example.ui.theme.HoloPanelBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RedBoss
import com.example.ui.theme.RedSoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SpaceBg
import com.example.ui.theme.TextWhite

@Composable
fun MainMenuScreen(
    save: PlayerSaveData,
    paidUnlockedWorlds: List<String>,
    onNavigate: (GameScreen) -> Unit,
    onLaunchMission: (MissionConfig) -> Unit,
    onRequestPayWorld: (WorldConfig) -> Unit,
    onOpenAdmin: () -> Unit,
    onGoPhaseOne: () -> Unit,
    onResetProgress: (Boolean) -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    val activeShip = GameData.shipById(save.selectedShipId)
    val activeWorld = GameData.worldById(save.selectedWorldId)
    val activeWorldAccessible = GameRules.isWorldAccessible(activeWorld.id, save, paidUnlockedWorlds)
    val stats = GameRules.computeEffectiveStats(activeShip, save.upgrades)

    val worldMissions = GameData.MISSIONS.filter { it.worldId == activeWorld.id }
    val recommendedMission = worldMissions.firstOrNull {
        GameRules.isMissionUnlocked(it.id, save, paidUnlockedWorlds) && !save.completedMissions.containsKey(it.id)
    } ?: worldMissions.first()
    val accessibleWorldsCount = GameData.WORLDS.count { GameRules.isWorldAccessible(it.id, save, paidUnlockedWorlds) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1040.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Active Mission Card
        HoloPanel(cornerRadius = 18.dp) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(activeWorld.imageRes),
                    contentDescription = activeWorld.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.42f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    SpaceBg.copy(alpha = 0.45f),
                                    SpaceBg.copy(alpha = 0.85f),
                                    SpaceBg,
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Fase ${activeWorld.phaseOrder} · ${activeWorld.name} · ${activeWorld.sectorName} · ${activeWorld.difficultyLabel}",
                        color = CyanPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = recommendedMission.title,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        color = TextWhite,
                    )
                    Text(
                        text = recommendedMission.objectiveText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SlateLight,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (activeWorldAccessible) {
                            Button(
                                onClick = { onLaunchMission(recommendedMission) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanButton,
                                    contentColor = SpaceBg,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("menu_launch_mission_button"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Iniciar Missão Agora", fontWeight = FontWeight.Bold)
                            }
                        } else if (activeWorld.accessMode == WorldAccessMode.PAID) {
                            Button(
                                onClick = { onRequestPayWorld(activeWorld) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPix,
                                    contentColor = SpaceBg,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("menu_pix_pay_button"),
                            ) {
                                Icon(Icons.Filled.CreditCard, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PAGAR COM PIX · R$ ${String.format(java.util.Locale.US, "%.2f", activeWorld.priceBrl).replace('.', ',')}", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onNavigate(GameScreen.WORLDS) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.Lock, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Conclua o Chefe Anterior")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(GameScreen.MISSIONS) },
                            border = BorderStroke(1.dp, SlateBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xCC0F172A),
                                contentColor = TextWhite,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("menu_all_missions_button"),
                        ) {
                            Text("Ver Missões", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onGoPhaseOne,
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xCC0F172A),
                                contentColor = CyanSoft,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("menu_go_phase_one_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("1ª Fase", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Active Ship Readiness Card
        HoloPanel(cornerRadius = 18.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Nave Selecionada", color = SlateMuted, fontSize = 11.sp)
                        Text(activeShip.name, style = MaterialTheme.typography.titleLarge)
                        Text(activeShip.classLabel, color = CyanPrimary, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onNavigate(GameScreen.SHIPS) },
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("menu_change_ship_button"),
                    ) {
                        Text("Trocar Nave", color = SlateLight, fontSize = 12.sp)
                    }
                }

                ShipArtwork(
                    shipId = activeShip.id,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiniStatTile("Blindagem", "${stats.maxHp} HP", TextWhite, Modifier.weight(1f))
                    MiniStatTile("Laser", "${stats.laserDamage} DMG", CyanPrimary, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiniStatTile("Velocidade", "${stats.speed} u/s", TextWhite, Modifier.weight(1f))
                    MiniStatTile("Mísseis", "${stats.maxMissiles} un", AmberStar, Modifier.weight(1f))
                }
            }
        }

        // 4 Command Modules Grid
        val totalLevels = save.upgrades.cannon + save.upgrades.shield + save.upgrades.propulsion + save.upgrades.magnetism
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cols = if (maxWidth >= 640.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (cols == 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CommandModuleCard(
                            icon = Icons.Filled.Public,
                            iconTint = CyanPrimary,
                            title = "Seleção de Mundos",
                            subtitle = "7 setores cósmicos da Fase 1 à Área 51.",
                            footer = "$accessibleWorldsCount/${GameData.WORLDS.size} setores liberados",
                            tag = "module_worlds",
                            onClick = { onNavigate(GameScreen.WORLDS) },
                            modifier = Modifier.weight(1f),
                        )
                        CommandModuleCard(
                            icon = Icons.Filled.Explore,
                            iconTint = BlueAccent,
                            title = "Missões & Registro",
                            subtitle = "Patrulhas, assaltos e chefes de setor.",
                            footer = "${save.completedMissions.size}/${GameData.MISSIONS.size} concluídas",
                            tag = "module_missions",
                            onClick = { onNavigate(GameScreen.MISSIONS) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CommandModuleCard(
                            icon = Icons.Filled.RocketLaunch,
                            iconTint = RedBoss,
                            title = "Seleção de Naves",
                            subtitle = "Desbloqueie naves com lasers exclusivos.",
                            footer = "${save.unlockedShips.size}/${GameData.SHIPS.size} naves no hangar",
                            tag = "module_ships",
                            onClick = { onNavigate(GameScreen.SHIPS) },
                            modifier = Modifier.weight(1f),
                        )
                        CommandModuleCard(
                            icon = Icons.Filled.Build,
                            iconTint = CyanPrimary,
                            title = "Hangar de Melhorias",
                            subtitle = "Evolua canhão, escudo, motor e magnetismo.",
                            footer = "Nv. $totalLevels/24 total",
                            tag = "module_hangar",
                            onClick = { onNavigate(GameScreen.HANGAR) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    CommandModuleCard(
                        icon = Icons.Filled.Public,
                        iconTint = CyanPrimary,
                        title = "Seleção de Mundos",
                        subtitle = "7 setores cósmicos da Fase 1 à Área 51.",
                        footer = "$accessibleWorldsCount/${GameData.WORLDS.size} setores liberados",
                        tag = "module_worlds",
                        onClick = { onNavigate(GameScreen.WORLDS) },
                    )
                    CommandModuleCard(
                        icon = Icons.Filled.Explore,
                        iconTint = BlueAccent,
                        title = "Missões & Registro",
                        subtitle = "Patrulhas, assaltos e chefes de setor.",
                        footer = "${save.completedMissions.size}/${GameData.MISSIONS.size} concluídas",
                        tag = "module_missions",
                        onClick = { onNavigate(GameScreen.MISSIONS) },
                    )
                    CommandModuleCard(
                        icon = Icons.Filled.RocketLaunch,
                        iconTint = RedBoss,
                        title = "Seleção de Naves",
                        subtitle = "Desbloqueie naves com lasers exclusivos.",
                        footer = "${save.unlockedShips.size}/${GameData.SHIPS.size} naves no hangar",
                        tag = "module_ships",
                        onClick = { onNavigate(GameScreen.SHIPS) },
                    )
                    CommandModuleCard(
                        icon = Icons.Filled.Build,
                        iconTint = CyanPrimary,
                        title = "Hangar de Melhorias",
                        subtitle = "Evolua canhão, escudo, motor e magnetismo.",
                        footer = "Nv. $totalLevels/24 total",
                        tag = "module_hangar",
                        onClick = { onNavigate(GameScreen.HANGAR) },
                    )
                }
            }
        }

        // Save Management & Admin Footer
        HorizontalDivider(color = SlateBorder)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Abates registrados: ${save.totalKills}",
                    color = SlateMuted,
                    fontSize = 12.sp,
                )
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("menu_admin_button")
                        .clickable(onClick = onOpenAdmin)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Security, null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Área Administrativa", color = SlateMuted, fontSize = 12.sp)
                }
            }

            if (!confirmReset) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("menu_reset_prompt_button")
                        .clickable { confirmReset = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Delete, null, tint = RedSoft, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Resetar Jogo e Começar da 1ª Fase", color = RedSoft, fontSize = 12.sp)
                }
            } else {
                HoloPanel(borderColor = RedBoss.copy(alpha = 0.5f), cornerRadius = 12.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Apagar progresso e recomeçar do zero?", color = RedSoft, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    confirmReset = false
                                    onResetProgress(true)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RedBoss),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("menu_confirm_reset_phase1"),
                            ) {
                                Text("Resetar + 1ª Fase", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    confirmReset = false
                                    onResetProgress(false)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Só Zerar", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { confirmReset = false },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Cancelar", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xB30F172A))
            .padding(10.dp),
    ) {
        Text(label, color = SlateMuted, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun CommandModuleCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    footer: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HoloPanel(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(tag)
            .clickable(onClick = onClick),
        cornerRadius = 16.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, color = SlateLight, fontSize = 12.sp, lineHeight = 17.sp)
            Text(footer, color = iconTint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ShipsScreen(
    save: PlayerSaveData,
    onSelectShip: (ShipId) -> Unit,
    onUnlockShip: (ShipId, Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1040.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("Frota Estelar", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Desbloqueie novas naves espaciais com padrões de disparo e capacidades táticas exclusivas.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        GameData.SHIPS.forEach { ship ->
            val unlocked = ship.id.id in save.unlockedShips
            val selected = save.selectedShipId == ship.id.id
            val canAfford = save.energyCoins >= ship.cost
            val effective = GameRules.computeEffectiveStats(ship, save.upgrades)

            HoloPanel(
                borderColor = if (selected) CyanPrimary else HoloPanelBorder,
                cornerRadius = 16.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShipArtwork(
                            shipId = ship.id,
                            modifier = Modifier
                                .width(116.dp)
                                .height(78.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ship.classLabel, color = CyanPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(ship.name, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(4.dp))
                            Text(ship.description, color = SlateLight, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniStatTile("Casco", effective.maxHp.toString(), TextWhite, Modifier.weight(1f))
                        MiniStatTile("Dano", effective.laserDamage.toString(), CyanPrimary, Modifier.weight(1f))
                        MiniStatTile("Veloc.", effective.speed.toString(), TextWhite, Modifier.weight(1f))
                        MiniStatTile("Mísseis", effective.maxMissiles.toString(), AmberStar, Modifier.weight(1f))
                    }

                    if (unlocked) {
                        Button(
                            onClick = { onSelectShip(ship.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) CyanPrimary.copy(alpha = 0.22f) else CyanButton,
                                contentColor = if (selected) CyanSoft else SpaceBg,
                            ),
                            border = if (selected) BorderStroke(1.dp, CyanPrimary) else null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("ship_equip_${ship.id.id}"),
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Nave Equipada", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Equipar Nave", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Button(
                            onClick = { onUnlockShip(ship.id, ship.cost) },
                            enabled = canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BlueDeep,
                                contentColor = TextWhite,
                                disabledContainerColor = SlateBorder,
                                disabledContentColor = SlateMuted,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("ship_unlock_${ship.id.id}"),
                        ) {
                            Icon(Icons.Filled.Lock, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Desbloquear por ${ship.cost} Energia", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HangarScreen(
    save: PlayerSaveData,
    onUpgrade: (UpgradeKey, Int) -> Unit,
) {
    val activeShip = GameData.shipById(save.selectedShipId)
    val stats = GameRules.computeEffectiveStats(activeShip, save.upgrades)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1040.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("Hangar de Personalização", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "As melhorias do hangar fortalecem todas as suas naves em combate.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        HoloPanel(cornerRadius = 14.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ShipArtwork(shipId = activeShip.id, modifier = Modifier.size(72.dp, 46.dp))
                Column {
                    Text("Nave Ativa: ${activeShip.name}", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "HP ${stats.maxHp} · Laser ${stats.laserDamage} · Escudo ${stats.shieldDurationSec}s · Raio ${stats.magnetRadius.toInt()}px",
                        color = CyanPrimary,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        GameData.UPGRADE_DEFINITIONS.forEach { def ->
            val currentLvl = save.upgrades[def.key]
            val isMax = currentLvl >= def.maxLevel
            val cost = GameData.getUpgradeCost(def, currentLvl)
            val canAfford = save.energyCoins >= cost
            val icon = when (def.key) {
                UpgradeKey.CANNON -> Icons.Filled.GpsFixed
                UpgradeKey.SHIELD -> Icons.Filled.Shield
                UpgradeKey.PROPULSION -> Icons.Filled.Bolt
                UpgradeKey.MAGNETISM -> Icons.Filled.Attractions
            }
            val iconColor = when (def.key) {
                UpgradeKey.CANNON -> RedBoss
                UpgradeKey.SHIELD -> CyanPrimary
                UpgradeKey.PROPULSION -> BlueAccent
                UpgradeKey.MAGNETISM -> AmberStar
            }

            HoloPanel(cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
                            Column {
                                Text(def.title, style = MaterialTheme.typography.titleLarge)
                                Text(def.effectPerLevel, color = CyanPrimary, fontSize = 12.sp)
                            }
                        }
                        Text(
                            text = "Nv. $currentLvl/${def.maxLevel}",
                            color = TextWhite,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }

                    Text(def.subtitle, color = SlateLight, fontSize = 12.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (lvl in 1..def.maxLevel) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (lvl <= currentLvl) CyanPrimary else SlateBorder)
                            )
                        }
                    }

                    if (isMax) {
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text("Nível Máximo Atingido", color = EmeraldPix, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { onUpgrade(def.key, cost) },
                            enabled = canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanButton,
                                contentColor = SpaceBg,
                                disabledContainerColor = SlateBorder,
                                disabledContentColor = SlateMuted,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("hangar_upgrade_${def.key.key}"),
                        ) {
                            Text("Melhorar para Nv. ${currentLvl + 1} · $cost Energia", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
