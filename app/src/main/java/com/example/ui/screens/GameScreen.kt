package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.SoundEngine
import com.example.data.ControlScheme
import com.example.data.GameRules
import com.example.data.MissionConfig
import com.example.data.MissionResult
import com.example.data.ShipConfig
import com.example.data.ShipId
import com.example.data.UpgradeLevels
import com.example.data.WorldConfig
import com.example.data.WorldId
import com.example.game.EnemyKind
import com.example.game.GameSimulation
import com.example.game.PickupKind
import com.example.game.VIRTUAL_H
import com.example.graphics.ShipSpriteCache
import com.example.ui.components.HoloPanel
import com.example.ui.dialogs.ControlSchemeDialog
import com.example.ui.theme.AmberStar
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.CyanButton
import com.example.ui.theme.CyanPrimary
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameScreen(
    missionRunId: Int,
    mission: MissionConfig,
    world: WorldConfig,
    ship: ShipConfig,
    upgrades: UpgradeLevels,
    highScore: Int,
    soundEnabled: Boolean,
    autoFireInitial: Boolean,
    controlScheme: ControlScheme,
    soundEngine: SoundEngine,
    onToggleSound: () -> Unit,
    onToggleAutoFire: (Boolean) -> Unit,
    onChangeControlScheme: (ControlScheme) -> Unit,
    onFinishMission: (MissionResult) -> Unit,
    onAbortMission: () -> Unit,
    onGoPhaseOne: () -> Unit,
    onResetToPhaseOne: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val stats = remember(ship, upgrades) { GameRules.computeEffectiveStats(ship, upgrades) }

    val sim = remember(missionRunId, mission.id, ship.id, upgrades) {
        GameSimulation(
            mission = mission,
            world = world,
            ship = ship,
            upgrades = upgrades,
            stats = stats,
            highScore = highScore,
            sound = soundEngine,
            onFinishMission = onFinishMission,
        ).apply {
            autoFire = autoFireInitial
        }
    }

    var paused by remember(missionRunId) { mutableStateOf(false) }
    var showControlModal by remember(missionRunId) { mutableStateOf(false) }
    var confirmReset by remember(missionRunId) { mutableStateOf(false) }
    var autoFire by remember(missionRunId, autoFireInitial) { mutableStateOf(autoFireInitial) }
    var hud by remember(sim) { mutableStateOf(sim.snapshotHud()) }
    var frameTick by remember(sim) { mutableIntStateOf(0) }
    var arenaScale by remember(sim) { mutableFloatStateOf(1f) }

    val effectivelyPaused = paused || showControlModal
    val currentPaused by rememberUpdatedState(effectivelyPaused)

    val shipSprite by ShipSpriteCache.shipBitmap.collectAsState()
    val worldBitmap = remember(world.imageRes) {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(context.resources, world.imageRes, opts)?.asImageBitmap()
    }

    LaunchedEffect(effectivelyPaused, autoFire) {
        if (effectivelyPaused || autoFire) {
            sim.fireHeld = false
        }
        if (effectivelyPaused) {
            sim.joyDx = 0f
            sim.joyDy = 0f
        }
    }

    BackHandler {
        if (showControlModal) {
            showControlModal = false
        } else {
            paused = !paused
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && !sim.finished) {
                paused = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(sim) {
        var lastNs = 0L
        var hudAccum = 0f
        while (!sim.finished) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    sim.step(dt, currentPaused)
                    frameTick++
                    hudAccum += dt
                    if (hudAccum >= 0.065f) {
                        hudAccum = 0f
                        hud = sim.snapshotHud()
                    }
                }
                lastNs = frameNs
            }
        }
    }

    val hpPct = (hud.hp.toFloat() / maxOf(1, hud.maxHp)).coerceIn(0f, 1f)

    val safeTopPx = WindowInsets.safeDrawing.getTop(density).toFloat()
    val safeBotPx = WindowInsets.safeDrawing.getBottom(density).toFloat()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBg)
    ) {
        // 60 FPS Responsive Full-Screen Combat Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { intSize ->
                    if (intSize.width > 0 && intSize.height > 0) {
                        val w = intSize.width.toFloat()
                        val h = intSize.height.toFloat()
                        val isPortrait = h > w
                        val scale = if (isPortrait) w / 760f else h / VIRTUAL_H
                        val virtualW = w / scale
                        val virtualH = h / scale
                        val topPx = safeTopPx + with(density) { (if (isPortrait) 152.dp else 68.dp).toPx() }
                        val botPx = safeBotPx + with(density) { (if (isPortrait) 168.dp else 142.dp).toPx() }
                        arenaScale = scale
                        sim.updateViewport(
                            width = virtualW,
                            height = virtualH,
                            topMargin = topPx / scale,
                            bottomMargin = virtualH - (botPx / scale),
                        )
                    }
                }
        ) {
            val tick = frameTick
            val scaleFactor = arenaScale.coerceAtLeast(0.1f)
            drawRect(SpaceBg)
            clipRect(0f, 0f, size.width, size.height) {
                scale(scaleFactor, scaleFactor, Offset.Zero) {
                    val shakeX = if (sim.screenShake > 0f && !effectivelyPaused) (Random.nextFloat() - 0.5f) * sim.screenShake else 0f
                    val shakeY = if (sim.screenShake > 0f && !effectivelyPaused) (Random.nextFloat() - 0.5f) * sim.screenShake else 0f
                    translate(shakeX, shakeY) {
                        renderCombatScene(sim, worldBitmap, shipSprite, tick)
                    }
                }
            }
        }

        // Safe-Drawing HUD & Controls Overlay (prevents overlap with landscape nav bar & camera cutouts)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top Tactical HUD (Compact 1-row in landscape, 2-row in narrow portrait)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                val isCompactLandscape = maxWidth >= 560.dp

                val controlPillButton: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC0F172A))
                            .border(1.dp, CyanPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .testTag("game_control_scheme_button")
                            .clickable {
                                soundEngine.playClick()
                                showControlModal = true
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = "Formato do controle",
                                tint = CyanPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = controlScheme.shortLabel,
                                color = TextWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                val autoFirePillButton: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (autoFire) CyanPrimary.copy(alpha = 0.22f) else Color(0xCC0F172A))
                            .border(
                                1.dp,
                                if (autoFire) CyanPrimary.copy(alpha = 0.55f) else SlateBorder,
                                RoundedCornerShape(10.dp),
                            )
                            .minimumInteractiveComponentSize()
                            .testTag("game_autofire_toggle")
                            .clickable {
                                val next = !autoFire
                                autoFire = next
                                sim.autoFire = next
                                onToggleAutoFire(next)
                            }
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (autoFire) "Auto" else "Manual",
                            color = if (autoFire) CyanPrimary else SlateLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                val soundIconButton: @Composable () -> Unit = {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xD9071024))
                            .border(1.dp, HoloPanelBorder, RoundedCornerShape(10.dp))
                            .testTag("game_sound_toggle"),
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Áudio",
                            tint = if (soundEnabled) CyanPrimary else SlateMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                val pauseIconButton: @Composable () -> Unit = {
                    IconButton(
                        onClick = { paused = !paused },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xD9071024))
                            .border(1.dp, HoloPanelBorder, RoundedCornerShape(10.dp))
                            .testTag("game_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = "Pausar",
                            tint = TextWhite,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (isCompactLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HoloPanel(
                            cornerRadius = 11.dp,
                            modifier = Modifier.widthIn(min = 152.dp, max = 196.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = ship.name,
                                        color = TextWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        "${hud.hp}/${hud.maxHp}",
                                        color = CyanPrimary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF0F172A))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(hpPct)
                                            .fillMaxHeight()
                                            .background(
                                                when {
                                                    hpPct > 0.5f -> CyanPrimary
                                                    hpPct > 0.25f -> AmberStar
                                                    else -> RedBoss
                                                }
                                            )
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = when {
                                            hud.shieldActive -> "Esc ${hud.shieldTimer}s"
                                            hud.shieldCooldown > 0f -> "Rec ${hud.shieldCooldown}s"
                                            else -> "Esc OK"
                                        },
                                        color = SlateMuted,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                    )
                                    Text(
                                        "Mís ${hud.missiles}/${hud.maxMissiles}",
                                        color = AmberStar,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (hud.bossName != null) {
                            HoloPanel(
                                borderColor = RedBoss.copy(alpha = 0.55f),
                                cornerRadius = 11.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            hud.bossName!!,
                                            fontFamily = OrbitronFontFamily,
                                            color = RedBoss,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "Pts ${hud.score} · ${hud.bossHp}/${hud.bossMaxHp}",
                                            color = SlateLight,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    val bossPct = (hud.bossHp.toFloat() / maxOf(1, hud.bossMaxHp)).coerceIn(0f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF0F172A))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(bossPct)
                                                .fillMaxHeight()
                                                .background(RedBoss)
                                        )
                                    }
                                }
                            }
                        } else {
                            HoloPanel(
                                cornerRadius = 11.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${mission.title} · Onda ${hud.wave}/${hud.totalWaves}",
                                        color = CyanPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Pts ${hud.score}  +${hud.energyCollected} En",
                                        color = TextWhite,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            controlPillButton()
                            autoFirePillButton()
                            soundIconButton()
                            pauseIconButton()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            HoloPanel(
                                cornerRadius = 12.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = ship.name,
                                            color = TextWhite,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "${hud.hp}/${hud.maxHp}",
                                            color = CyanPrimary,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF0F172A))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(hpPct)
                                                .fillMaxHeight()
                                                .background(
                                                    when {
                                                        hpPct > 0.5f -> CyanPrimary
                                                        hpPct > 0.25f -> AmberStar
                                                        else -> RedBoss
                                                    }
                                                )
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = when {
                                                hud.shieldActive -> "Escudo ${hud.shieldTimer}s"
                                                hud.shieldCooldown > 0f -> "Rec: ${hud.shieldCooldown}s"
                                                else -> "Escudo OK"
                                            },
                                            color = SlateMuted,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                        )
                                        Text(
                                            "Mís: ${hud.missiles}/${hud.maxMissiles}",
                                            color = AmberStar,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    autoFirePillButton()
                                    soundIconButton()
                                    pauseIconButton()
                                }
                                controlPillButton()
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HoloPanel(cornerRadius = 10.dp) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Pts ${hud.score}",
                                        color = TextWhite,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "+${hud.energyCollected} En",
                                        color = CyanPrimary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                }
                            }

                            if (hud.bossName != null) {
                                HoloPanel(
                                    borderColor = RedBoss.copy(alpha = 0.55f),
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                hud.bossName!!,
                                                fontFamily = OrbitronFontFamily,
                                                color = RedBoss,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                "${hud.bossHp}/${hud.bossMaxHp}",
                                                color = SlateLight,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        val bossPct = (hud.bossHp.toFloat() / maxOf(1, hud.bossMaxHp)).coerceIn(0f, 1f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFF0F172A))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(bossPct)
                                                    .fillMaxHeight()
                                                    .background(RedBoss)
                                            )
                                        }
                                    }
                                }
                            } else {
                                HoloPanel(
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "${mission.title} · Onda ${hud.wave}/${hud.totalWaves}",
                                        color = CyanPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Announcement Banner
            if (hud.bannerText != null && !effectivelyPaused) {
                HoloPanel(
                    borderColor = CyanPrimary.copy(alpha = 0.6f),
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 66.dp),
                ) {
                    Text(
                        text = hud.bannerText!!,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }

            // Bottom Multi-Touch Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                LeftMovementControl(
                    scheme = controlScheme,
                    facing = hud.facing,
                    sim = sim,
                )

                // Right Combat Action Cluster
                val shieldReady = hud.shieldCooldown <= 0f && !hud.shieldActive
                val flipButton: @Composable () -> Unit = {
                    ActionPadButton(
                        label = if (hud.facing == 1) "Frente" else "Trás",
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        bgColor = if (hud.facing == -1) AmberStar.copy(alpha = 0.28f) else Color(0xCC0F172A),
                        borderColor = if (hud.facing == -1) AmberStar else CyanPrimary.copy(alpha = 0.45f),
                        tag = "game_flip_button",
                        onPress = { sim.flipQueued = true },
                    )
                }
                val shieldButton: @Composable () -> Unit = {
                    ActionPadButton(
                        label = when {
                            hud.shieldActive -> "${hud.shieldTimer}s"
                            hud.shieldCooldown > 0f -> "${hud.shieldCooldown}s"
                            else -> "Escudo"
                        },
                        icon = Icons.Filled.Shield,
                        bgColor = when {
                            hud.shieldActive -> CyanPrimary.copy(alpha = 0.35f)
                            shieldReady -> BlueAccent.copy(alpha = 0.38f)
                            else -> Color(0xB30F172A)
                        },
                        borderColor = if (shieldReady || hud.shieldActive) CyanPrimary else SlateBorder,
                        tag = "game_shield_button",
                        onPress = { if (shieldReady) sim.shieldQueued = true },
                    )
                }
                val missileButton: @Composable () -> Unit = {
                    ActionPadButton(
                        label = "Mís (${hud.missiles})",
                        icon = Icons.Filled.GpsFixed,
                        bgColor = if (hud.missiles > 0) RedBoss.copy(alpha = 0.38f) else Color(0xB30F172A),
                        borderColor = if (hud.missiles > 0) RedBoss else SlateBorder,
                        tag = "game_missile_button",
                        onPress = { if (hud.missiles > 0) sim.missileQueued = true },
                    )
                }

                if (autoFire) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        flipButton()
                        shieldButton()
                        missileButton()
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            flipButton()
                            shieldButton()
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            missileButton()
                            Box(
                                modifier = Modifier
                                    .size(width = 54.dp, height = 54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CyanPrimary.copy(alpha = 0.32f))
                                    .border(1.5.dp, CyanPrimary, RoundedCornerShape(14.dp))
                                    .testTag("game_manual_fire_button")
                                    .pointerInput(sim) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            sim.fireHeld = true
                                            try {
                                                do {
                                                    val event = awaitPointerEvent()
                                                    if (event.changes.none { it.pressed }) break
                                                } while (true)
                                            } finally {
                                                sim.fireHeld = false
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.Bolt, null, tint = TextWhite, modifier = Modifier.size(18.dp))
                                    Text("Laser", color = TextWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pause Modal Overlay
        if (paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SpaceBg.copy(alpha = 0.84f))
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center,
            ) {
                HoloPanel(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth(0.9f)
                        .padding(12.dp),
                    cornerRadius = 18.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Missão Pausada", fontFamily = OrbitronFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextWhite)
                        Text("${world.name} · ${mission.title}", color = SlateLight, fontSize = 12.sp)

                        Text(
                            "Formato do Controle:",
                            color = CyanPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ControlScheme.entries.forEach { option ->
                                val selected = option == controlScheme
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) CyanPrimary.copy(alpha = 0.22f) else Color(0xFF0F172A))
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) CyanPrimary else SlateBorder,
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .minimumInteractiveComponentSize()
                                        .testTag("pause_control_${option.name.lowercase()}")
                                        .clickable {
                                            soundEngine.playClick()
                                            onChangeControlScheme(option)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = option.shortLabel,
                                        color = if (selected) CyanPrimary else SlateLight,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Button(
                            onClick = {
                                confirmReset = false
                                paused = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanButton, contentColor = SpaceBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("pause_resume_button"),
                        ) {
                            Text("Retomar Combate", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                paused = false
                                onGoPhaseOne()
                            },
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("pause_phase_one_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, null, tint = CyanPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Voltar para a 1ª Fase", color = CyanPrimary)
                        }

                        if (!confirmReset) {
                            OutlinedButton(
                                onClick = { confirmReset = true },
                                border = BorderStroke(1.dp, RedBoss.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("pause_reset_prompt"),
                            ) {
                                Text("Resetar Jogo (1ª Fase)", color = RedSoft)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        confirmReset = false
                                        paused = false
                                        onResetToPhaseOne()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RedBoss),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                ) {
                                    Text("Confirmar", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { confirmReset = false },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                ) {
                                    Text("Cancelar", fontSize = 12.sp)
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onAbortMission,
                            border = BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("pause_abort_button"),
                        ) {
                            Text("Voltar ao Menu", color = SlateLight)
                        }
                    }
                }
            }
        }

        if (showControlModal) {
            ControlSchemeDialog(
                current = controlScheme,
                onSelect = { chosen ->
                    soundEngine.playClick()
                    onChangeControlScheme(chosen)
                },
                onClose = { showControlModal = false },
            )
        }
    }
}

@Composable
private fun LeftMovementControl(
    scheme: ControlScheme,
    facing: Int,
    sim: GameSimulation,
) {
    when (scheme) {
        ControlScheme.DPAD -> TacticalDpadControl(facing = facing, sim = sim)
        ControlScheme.JOYSTICK -> AnalogStickControl(sim = sim)
        ControlScheme.TOUCH_DRAG -> FloatingTouchDragControl(facing = facing, sim = sim)
    }
}

@Composable
private fun TacticalDpadControl(
    facing: Int,
    sim: GameSimulation,
) {
    var activeDirX by remember(sim) { mutableIntStateOf(0) }
    var activeDirY by remember(sim) { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .size(width = 152.dp, height = 136.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x66020617))
            .border(1.dp, CyanPrimary.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
            .padding(6.dp)
            .testTag("game_tactical_dpad")
            .pointerInput(sim) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)

                    fun updateFrom(pos: Offset) {
                        val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val dx = when {
                            nx < 0.36f -> -1
                            nx > 0.64f -> 1
                            else -> 0
                        }
                        val dy = when {
                            ny < 0.36f -> -1
                            ny > 0.64f -> 1
                            else -> 0
                        }
                        activeDirX = dx
                        activeDirY = dy
                        sim.joyDx = dx.toFloat()
                        sim.joyDy = dy.toFloat()
                    }

                    try {
                        updateFrom(down.position)
                        down.consume()
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                updateFrom(change.position)
                                change.consume()
                            } else {
                                break
                            }
                        } while (true)
                    } finally {
                        activeDirX = 0
                        activeDirY = 0
                        sim.joyDx = 0f
                        sim.joyDy = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Up
        DpadKeyCap(
            icon = Icons.Filled.KeyboardArrowUp,
            description = "Subir",
            active = activeDirY < 0,
            accent = CyanPrimary,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(width = 48.dp, height = 40.dp),
        )

        // Down
        DpadKeyCap(
            icon = Icons.Filled.KeyboardArrowDown,
            description = "Descer",
            active = activeDirY > 0,
            accent = CyanPrimary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(width = 48.dp, height = 40.dp),
        )

        // Left / Turn Backward (Trás)
        DpadKeyCap(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            description = "Virar de costas / Esquerda",
            active = activeDirX < 0 || facing == -1,
            accent = AmberStar,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = 48.dp, height = 48.dp),
        )

        // Center indicator
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0x990F172A))
                .border(1.dp, (if (facing == -1) AmberStar else CyanPrimary).copy(alpha = 0.5f), CircleShape),
        )

        // Right / Forward (Frente)
        DpadKeyCap(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            description = "Frente / Direita",
            active = activeDirX > 0,
            accent = CyanPrimary,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = 48.dp, height = 48.dp),
        )
    }
}

@Composable
private fun DpadKeyCap(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) accent.copy(alpha = 0.34f) else Color(0xCC0F172A))
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) accent else SlateBorder,
                shape = RoundedCornerShape(12.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (active) accent else TextWhite,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun AnalogStickControl(
    sim: GameSimulation,
) {
    var joyOffsetX by remember(sim) { mutableFloatStateOf(0f) }
    var joyOffsetY by remember(sim) { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .size(108.dp)
            .clip(CircleShape)
            .background(Color(0x8C020617))
            .border(1.5.dp, CyanPrimary.copy(alpha = 0.45f), CircleShape)
            .testTag("game_virtual_joystick")
            .pointerInput(sim) {
                val maxDistPx = 38.dp.toPx()
                val knobTravelPx = 28.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    fun updateFrom(pos: Offset) {
                        val dxRaw = pos.x - cx
                        val dyRaw = pos.y - cy
                        val dist = hypot(dxRaw, dyRaw)
                        val clamped = min(dist, maxDistPx)
                        val ang = atan2(dyRaw, dxRaw)
                        val nx = if (dist > 4f) (cos(ang) * clamped) / maxDistPx else 0f
                        val ny = if (dist > 4f) (sin(ang) * clamped) / maxDistPx else 0f
                        sim.joyDx = nx
                        sim.joyDy = ny
                        joyOffsetX = nx * knobTravelPx
                        joyOffsetY = ny * knobTravelPx
                    }

                    try {
                        updateFrom(down.position)
                        down.consume()
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                updateFrom(change.position)
                                change.consume()
                            } else {
                                break
                            }
                        } while (true)
                    } finally {
                        sim.joyDx = 0f
                        sim.joyDy = 0f
                        joyOffsetX = 0f
                        joyOffsetY = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = AmberStar.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp).size(16.dp),
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = CyanPrimary.copy(alpha = 0.45f),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).size(16.dp),
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.dp, CyanPrimary.copy(alpha = 0.25f), CircleShape)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(joyOffsetX.roundToInt(), joyOffsetY.roundToInt()) }
                .size(42.dp)
                .clip(CircleShape)
                .background(CyanPrimary.copy(alpha = 0.35f))
                .border(2.dp, CyanPrimary, CircleShape)
        )
    }
}

@Composable
private fun FloatingTouchDragControl(
    facing: Int,
    sim: GameSimulation,
) {
    var active by remember(sim) { mutableStateOf(false) }
    var origin by remember(sim) { mutableStateOf(Offset.Zero) }
    var thumb by remember(sim) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(width = 166.dp, height = 118.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x66020617))
            .border(
                width = 1.2.dp,
                color = if (active) CyanPrimary.copy(alpha = 0.7f) else CyanPrimary.copy(alpha = 0.3f),
                shape = RoundedCornerShape(18.dp),
            )
            .testTag("game_floating_touch_pad")
            .pointerInput(sim) {
                val maxDragPx = 30.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = down.position
                    active = true
                    origin = start
                    thumb = start

                    fun updateFrom(pos: Offset) {
                        val dxRaw = pos.x - start.x
                        val dyRaw = pos.y - start.y
                        val dist = hypot(dxRaw, dyRaw)
                        val clamped = min(dist, maxDragPx)
                        val ang = atan2(dyRaw, dxRaw)
                        val nx = if (dist > 3f) (cos(ang) * clamped) / maxDragPx else 0f
                        val ny = if (dist > 3f) (sin(ang) * clamped) / maxDragPx else 0f
                        sim.joyDx = nx
                        sim.joyDy = ny
                        thumb = Offset(
                            start.x + cos(ang) * clamped,
                            start.y + sin(ang) * clamped,
                        )
                    }

                    try {
                        down.consume()
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                updateFrom(change.position)
                                change.consume()
                            } else {
                                break
                            }
                        } while (true)
                    } finally {
                        active = false
                        sim.joyDx = 0f
                        sim.joyDy = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (!active) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (facing == -1) "◀ Virada p/ Trás" else "Deslize p/ Mover",
                    color = if (facing == -1) AmberStar else CyanPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "◀ Trás  ·  Frente ▶",
                    color = SlateLight,
                    fontSize = 10.sp,
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = CyanPrimary.copy(alpha = 0.25f),
                    radius = 28.dp.toPx(),
                    center = origin,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawCircle(
                    color = if (sim.joyDx < -0.25f) AmberStar.copy(alpha = 0.7f) else CyanPrimary.copy(alpha = 0.7f),
                    radius = 16.dp.toPx(),
                    center = thumb,
                )
            }
        }
    }
}

@Composable
private fun ActionPadButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    borderColor: Color,
    tag: String,
    onPress: () -> Unit,
) {
    val currentOnPress by rememberUpdatedState(onPress)
    Box(
        modifier = Modifier
            .size(width = 54.dp, height = 54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.2.dp, borderColor, RoundedCornerShape(14.dp))
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    currentOnPress()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = TextWhite, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = TextWhite,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.renderCombatScene(
    sim: GameSimulation,
    worldBitmap: ImageBitmap?,
    shipSprite: ImageBitmap?,
    @Suppress("UNUSED_PARAMETER") frameTick: Int,
) {
    val aw = sim.arenaW
    val ah = sim.arenaH
    drawRect(SpaceBg, size = Size(aw, ah))

    if (worldBitmap != null) {
        val tileH = ah.roundToInt().coerceAtLeast(1)
        val bmpAspect = worldBitmap.width.toFloat() / maxOf(1, worldBitmap.height)
        val tileW = (ah * bmpAspect).roundToInt().coerceAtLeast(1)
        val period = tileW * 2
        val scroll = (sim.bgScrollX % period).roundToInt()
        var tileIdx = 0
        var drawX = -scroll
        while (drawX < aw + tileW) {
            val mirrored = tileIdx % 2 == 1
            if (mirrored) {
                scale(-1f, 1f, Offset(drawX + tileW / 2f, ah / 2f)) {
                    drawImage(
                        image = worldBitmap,
                        dstOffset = IntOffset(drawX, 0),
                        dstSize = IntSize(tileW, tileH),
                        alpha = 0.34f,
                    )
                }
            } else {
                drawImage(
                    image = worldBitmap,
                    dstOffset = IntOffset(drawX, 0),
                    dstSize = IntSize(tileW, tileH),
                    alpha = 0.34f,
                )
            }
            drawX += tileW
            tileIdx++
        }
    }

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                SpaceBg.copy(alpha = 0.72f),
                sim.world.nebulaTint,
                SpaceBg.copy(alpha = 0.82f),
            ),
            start = Offset.Zero,
            end = Offset(aw, ah),
        ),
        size = Size(aw, ah),
    )

    // Parallax stars
    sim.stars.forEach { s ->
        drawRect(
            color = Color(0xFFE2E8F0).copy(alpha = s.alpha),
            topLeft = Offset(s.x, s.y),
            size = Size(s.size * 1.4f, s.size),
        )
    }

    // Atmospheric motes
    sim.ambientMotes.forEach { m ->
        val c = sim.world.accentColor.copy(alpha = m.alpha)
        if (sim.world.id == WorldId.DESERT_AREA || sim.world.id == WorldId.NEON_CITY) {
            drawRect(c, topLeft = Offset(m.x, m.y), size = Size(m.size * 5f, 1.4f))
        } else {
            drawCircle(c, radius = m.size, center = Offset(m.x, m.y))
        }
    }

    // Pickups + magnetic tethers
    sim.pickups.forEach { p ->
        val dist = hypot(sim.playerX - p.x, sim.playerY - p.y)
        if (dist < sim.stats.magnetRadius) {
            drawLine(
                color = CyanPrimary.copy(alpha = 0.28f),
                start = Offset(p.x, p.y),
                end = Offset(sim.playerX, sim.playerY),
                strokeWidth = 1.4f,
            )
        }
        val r = 7f + sin(p.pulse) * 1.5f
        val fill = when (p.kind) {
            PickupKind.ENERGY -> Color(0xFF22D3EE)
            PickupKind.REPAIR -> Color(0xFF10B981)
            PickupKind.MISSILE -> Color(0xFFF59E0B)
        }
        drawCircle(fill, radius = r, center = Offset(p.x, p.y))
        drawCircle(Color.White, radius = r, center = Offset(p.x, p.y), style = Stroke(width = 1.4f))
    }

    // Bullets & missiles
    sim.bullets.forEach { b ->
        val angleDeg = (atan2(b.vy, b.vx) * 180f / PI.toFloat())
        translate(b.x, b.y) {
            rotate(angleDeg, Offset.Zero) {
                if (b.isMissile) {
                    val path = Path().apply {
                        moveTo(10f, 0f)
                        lineTo(-6f, -4f)
                        lineTo(-4f, 0f)
                        lineTo(-6f, 4f)
                        close()
                    }
                    drawPath(path, Color(0xFFFBBF24))
                } else {
                    drawRect(
                        color = b.color,
                        topLeft = Offset(-b.radius * 2.2f, -b.radius * 0.45f),
                        size = Size(b.radius * 4.4f, b.radius * 0.9f),
                    )
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(-b.radius, -b.radius * 0.2f),
                        size = Size(b.radius * 2f, b.radius * 0.4f),
                    )
                }
            }
        }
    }

    // Enemies
    sim.enemies.forEach { e ->
        translate(e.x, e.y) {
            if (e.kind == EnemyKind.HAZARD) {
                rotate((e.phaseTime * 1.4f * 180f / PI.toFloat()), Offset.Zero) {
                    val sides = when (sim.world.id) {
                        WorldId.AREA_51 -> 6
                        WorldId.GLACIAL_REGION -> 8
                        else -> 7
                    }
                    val fill = when {
                        e.hitFlash > 0f -> Color(0xFFFCA5A5)
                        sim.world.id == WorldId.RED_PLANET -> Color(0xFF7F1D1D)
                        sim.world.id == WorldId.DESERT_AREA -> Color(0xFF78350F)
                        sim.world.id == WorldId.GLACIAL_REGION -> Color(0xFF164E63)
                        sim.world.id == WorldId.AREA_51 -> Color(0xFF064E3B)
                        else -> Color(0xFF1E3A8A)
                    }
                    val path = Path().apply {
                        for (i in 0 until sides) {
                            val ang = (i.toFloat() / sides) * (2.0 * PI).toFloat()
                            val r = e.radius * if (i % 2 == 0) 1f else 0.72f
                            if (i == 0) moveTo(cos(ang) * r, sin(ang) * r) else lineTo(cos(ang) * r, sin(ang) * r)
                        }
                        close()
                    }
                    drawPath(path, fill)
                    drawPath(path, sim.world.accentColor, style = Stroke(width = 2f))
                }
            } else {
                val mainColor = when {
                    e.hitFlash > 0f -> Color.White
                    e.kind == EnemyKind.CRUISER -> Color(0xFFDC2626)
                    e.kind == EnemyKind.PHASER -> Color(0xFF3B82F6)
                    e.kind == EnemyKind.INTERCEPTOR -> Color(0xFFF97316)
                    else -> Color(0xFF38BDF8)
                }
                val path = Path().apply {
                    when (e.kind) {
                        EnemyKind.CRUISER -> {
                            moveTo(-30f, 0f); lineTo(-10f, -24f); lineTo(24f, -18f)
                            lineTo(30f, 0f); lineTo(24f, 18f); lineTo(-10f, 24f)
                        }
                        EnemyKind.PHASER -> {
                            moveTo(-22f, 0f); lineTo(0f, -20f); lineTo(22f, -8f)
                            lineTo(12f, 0f); lineTo(22f, 8f); lineTo(0f, 20f)
                        }
                        else -> {
                            moveTo(-20f, 0f); lineTo(8f, -16f); lineTo(20f, -6f)
                            lineTo(14f, 0f); lineTo(20f, 6f); lineTo(8f, 16f)
                        }
                    }
                    close()
                }
                drawPath(path, Color(0xFF0F172A))
                drawPath(path, mainColor, style = Stroke(width = 2.2f))
                drawCircle(mainColor, radius = if (e.kind == EnemyKind.CRUISER) 7f else 4f, center = Offset(-2f, 0f))

                if (e.hp < e.maxHp) {
                    val w = e.radius * 1.7f
                    drawRect(Color(0xD90F172A), topLeft = Offset(-w / 2f, -e.radius - 11f), size = Size(w, 4f))
                    drawRect(Color(0xFFEF4444), topLeft = Offset(-w / 2f, -e.radius - 11f), size = Size(w * (e.hp.toFloat() / e.maxHp), 4f))
                }
            }
        }
    }

    // Boss
    sim.boss?.let { b ->
        translate(b.x, b.y) {
            if (b.laserChargeTimer > 0f) {
                drawLine(
                    color = Color(0x73EF4444),
                    start = Offset(-55f, 0f),
                    end = Offset(-aw, 0f),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )
            } else if (b.laserBeamTimer > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xF2F87171), Color.Transparent),
                        startY = -22f,
                        endY = 22f,
                    ),
                    topLeft = Offset(-aw, -20f),
                    size = Size(aw - 40f, 40f),
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(-aw, -5f),
                    size = Size(aw - 40f, 10f),
                )
            }

            val chassisPath = Path().apply {
                moveTo(-72f, 0f); lineTo(-34f, -54f); lineTo(38f, -64f)
                lineTo(68f, -28f); lineTo(54f, 0f); lineTo(68f, 28f)
                lineTo(38f, 64f); lineTo(-34f, 54f); close()
            }
            drawPath(chassisPath, if (b.hitFlash > 0f) Color(0xFFFCA5A5) else Color(0xFF0F172A))
            drawPath(chassisPath, if (b.phase2) Color(0xFFEF4444) else sim.world.accentColor, style = Stroke(width = 3f))
            drawCircle(if (b.phase2) Color(0xFFEF4444) else Color(0xFF22D3EE), radius = 18f, center = Offset(-14f, 0f))
            drawCircle(
                Color.White.copy(alpha = 0.4f),
                radius = 28f + sin(sim.elapsedTotal * 6f) * 3f,
                center = Offset(-14f, 0f),
                style = Stroke(width = 1.5f),
            )
        }
    }

    // Player Ship
    translate(sim.playerX, sim.playerY) {
        val sx = if (abs(sim.visualFacing) < 0.08f) {
            if (sim.visualFacing >= 0f) 0.08f else -0.08f
        } else sim.visualFacing
        scale(sx, 1f, Offset.Zero) {
            rotate((sim.playerTilt * 0.18f * 180f / PI.toFloat()), Offset.Zero) {
                val blinkAlpha = if (sim.invulnTimer > 0f && (sim.elapsedTotal * 18f).toInt() % 2 == 0 && sim.shieldActiveTimer <= 0f) {
                    0.45f
                } else 1f

                // Ship thruster jet + class aura
                val flamePulse = 14f + sin(sim.elapsedTotal * 42f) * 5f
                drawCircle(
                    color = sim.ship.glowColor.copy(alpha = 0.38f * blinkAlpha),
                    radius = 28f,
                    center = Offset(-14f, 0f),
                )
                drawOval(
                    color = sim.ship.primaryColor.copy(alpha = 0.85f * blinkAlpha),
                    topLeft = Offset(-52f - flamePulse, -6f),
                    size = Size(20f + flamePulse, 12f),
                )

                if (shipSprite != null) {
                    drawImage(
                        image = shipSprite,
                        dstOffset = IntOffset(-60, -32),
                        dstSize = IntSize(112, 65),
                        alpha = blinkAlpha,
                    )
                    if (sim.ship.id != ShipId.VALKYRIE) {
                        drawCircle(
                            color = sim.ship.primaryColor.copy(alpha = 0.55f * blinkAlpha),
                            radius = 30f,
                            center = Offset.Zero,
                            style = Stroke(width = 1.6f),
                        )
                    }
                    if (sim.hitFlash > 0f) {
                        drawCircle(Color(0xBFFCA5A5), radius = 36f, center = Offset.Zero, style = Stroke(width = 3f))
                    }
                } else {
                    val hull = Path().apply {
                        when (sim.ship.id) {
                            ShipId.FURIA -> {
                                moveTo(28f, 0f); lineTo(12f, -16f); lineTo(-14f, -22f)
                                lineTo(-24f, -10f); lineTo(-24f, 10f); lineTo(-14f, 22f); lineTo(12f, 16f)
                            }
                            else -> {
                                moveTo(30f, 0f); lineTo(6f, -12f); lineTo(-16f, -22f)
                                lineTo(-22f, -8f); lineTo(-22f, 8f); lineTo(-16f, 22f); lineTo(6f, 12f)
                            }
                        }
                        close()
                    }
                    drawPath(hull, (if (sim.hitFlash > 0f) Color(0xFFFCA5A5) else sim.ship.secondaryColor).copy(alpha = blinkAlpha))
                    drawPath(hull, sim.ship.primaryColor.copy(alpha = blinkAlpha), style = Stroke(width = 2f))
                }

                if (sim.shieldActiveTimer > 0f) {
                    val shieldR = if (shipSprite != null) 42f else 36f
                    drawCircle(Color(0x2422D3EE), radius = shieldR, center = Offset.Zero)
                    drawCircle(
                        color = CyanPrimary,
                        radius = shieldR,
                        center = Offset.Zero,
                        style = Stroke(
                            width = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), -sim.elapsedTotal * 40f),
                        ),
                    )
                }
            }
        }
    }

    // Particles
    sim.particles.forEach { pt ->
        val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        drawCircle(pt.color.copy(alpha = alpha), radius = pt.size, center = Offset(pt.x, pt.y))
    }
}
