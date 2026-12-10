package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.SoundEngine
import com.example.data.EffectiveShipStats
import com.example.data.HudSnapshot
import com.example.data.MissionConfig
import com.example.data.MissionResult
import com.example.data.MissionType
import com.example.data.ShipConfig
import com.example.data.ShipId
import com.example.data.UpgradeLevels
import com.example.data.WorldConfig
import com.example.data.WorldId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

const val VIRTUAL_W = 1280f
const val VIRTUAL_H = 720f

enum class EnemyKind { DRONE, INTERCEPTOR, CRUISER, PHASER, HAZARD }
enum class PickupKind { ENERGY, REPAIR, MISSILE }

data class Star(var x: Float, var y: Float, val speed: Float, val size: Float, val alpha: Float)
data class AmbientMote(var x: Float, var y: Float, val speed: Float, val driftY: Float, val size: Float, val alpha: Float)

data class Bullet(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val damage: Int,
    val fromPlayer: Boolean,
    val color: Color,
    val radius: Float,
    val isMissile: Boolean = false,
    var life: Float,
)

data class Enemy(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var hp: Int,
    val maxHp: Int,
    val radius: Float,
    var fireCooldown: Float,
    var phaseTime: Float,
    var blinkCooldown: Float,
    val scoreValue: Int,
    val energyValue: Int,
    var hitFlash: Float = 0f,
    var contactCooldown: Float = 0f,
)

data class Boss(
    val name: String,
    var x: Float,
    var y: Float,
    var targetX: Float,
    var vy: Float,
    var hp: Int,
    val maxHp: Int,
    val radius: Float,
    var fireCooldown: Float,
    var specialCooldown: Float,
    var laserChargeTimer: Float = 0f,
    var laserBeamTimer: Float = 0f,
    var hitFlash: Float = 0f,
    var phase2: Boolean = false,
)

data class Particle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
)

data class Pickup(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val kind: PickupKind,
    val value: Int,
    var pulse: Float = 0f,
)

class GameSimulation(
    val mission: MissionConfig,
    val world: WorldConfig,
    val ship: ShipConfig,
    val upgrades: UpgradeLevels,
    val stats: EffectiveShipStats,
    private val highScore: Int,
    private val sound: SoundEngine,
    private val onFinishMission: (MissionResult) -> Unit,
) {
    var arenaW = VIRTUAL_W
        private set
    var arenaH = VIRTUAL_H
        private set
    var safeTopY = 95f
        private set
    var safeBottomY = VIRTUAL_H - 85f
        private set

    fun updateViewport(width: Float, height: Float, topMargin: Float, bottomMargin: Float) {
        if (width <= 0f || height <= 0f) return
        val prevW = arenaW
        val prevH = arenaH
        val changed = abs(prevW - width) > 2f || abs(prevH - height) > 2f ||
            abs(safeTopY - topMargin) > 2f || abs(safeBottomY - bottomMargin) > 2f
        if (!changed) return

        arenaW = width
        arenaH = height
        safeTopY = topMargin.coerceIn(48f, height * 0.35f)
        safeBottomY = bottomMargin.coerceIn(safeTopY + 180f, height - 48f)

        // Rescale stars & motes proportionally when viewport changes (e.g. initial layout or rotation)
        if (prevW > 0f && prevH > 0f && (abs(prevW - width) > 2f || abs(prevH - height) > 2f)) {
            val sx = width / prevW
            val sy = height / prevH
            stars.forEach { s ->
                s.x *= sx
                s.y *= sy
            }
            ambientMotes.forEach { m ->
                m.x *= sx
                m.y *= sy
            }
            playerX = (playerX * sx).coerceIn(38f, arenaW - 44f)
            playerY = if (elapsedTotal == 0f) {
                (safeTopY + safeBottomY) / 2f
            } else {
                (playerY * sy).coerceIn(safeTopY, safeBottomY)
            }
            boss?.let { b ->
                b.targetX = max(width * 0.65f, width - 150f)
                if (b.x <= prevW) b.x = min(b.x * sx, b.targetX)
                b.y = b.y.coerceIn(safeTopY + 50f, safeBottomY - 50f)
            }
        } else {
            playerY = if (elapsedTotal == 0f) {
                (safeTopY + safeBottomY) / 2f
            } else {
                playerY.coerceIn(safeTopY, safeBottomY)
            }
        }
    }

    var elapsedTotal = 0f
    var bgScrollX = 0f
    var screenShake = 0f

    var playerX = 120f
    var playerY = VIRTUAL_H / 2f
    var playerTilt = 0f
    var playerFacing = 1
    var visualFacing = 1f
    private var prevMoveDir = 0
    val playerRadius = 22f
    var playerHp = stats.maxHp
    private var fireTimerMs = 0f
    var missiles = stats.maxMissiles
    private var missileRecharge = 0f
    var shieldActiveTimer = 0f
    var shieldCooldownTimer = 0f
    var invulnTimer = 0f
    var hitFlash = 0f

    var score = 0
    var energyCollected = 0
    var enemiesDestroyed = 0
    private var damageTaken = 0

    var currentWave = 1
    private var enemiesToSpawn = mission.enemyCountPerWave
    private var spawnTimer = 0.7f
    private var waveBreakTimer = 0f
    var boss: Boss? = null
    private var bossSpawned = false
    var bannerText: String? = "Onda 1 / ${mission.waves}"
    private var bannerTimer = 2.2f
    private var enemyIdCounter = 1
    var finished = false
        private set

    // Input flags set by UI
    @Volatile var joyDx = 0f
    @Volatile var joyDy = 0f
    @Volatile var autoFire = true
    @Volatile var fireHeld = false
    @Volatile var missileQueued = false
    @Volatile var shieldQueued = false
    @Volatile var flipQueued = false

    val stars: List<Star> = List(110) { idx ->
        val layer = idx % 3
        Star(
            x = Random.nextFloat() * VIRTUAL_W,
            y = Random.nextFloat() * VIRTUAL_H,
            speed = if (layer == 0) 38f else if (layer == 1) 85f else 155f,
            size = if (layer == 0) 1.1f else if (layer == 1) 1.8f else 2.5f,
            alpha = if (layer == 0) 0.35f else if (layer == 1) 0.65f else 0.9f,
        )
    }

    val ambientMotes: List<AmbientMote> = List(28) {
        val dy = when (world.id) {
            WorldId.RED_PLANET -> -45f - Random.nextFloat() * 40f
            WorldId.GLACIAL_REGION -> 35f + Random.nextFloat() * 35f
            else -> (Random.nextFloat() - 0.5f) * 28f
        }
        AmbientMote(
            x = Random.nextFloat() * VIRTUAL_W,
            y = Random.nextFloat() * VIRTUAL_H,
            speed = 120f + Random.nextFloat() * 190f,
            driftY = dy,
            size = 1.5f + Random.nextFloat() * 2.5f,
            alpha = 0.25f + Random.nextFloat() * 0.35f,
        )
    }

    val bullets = mutableListOf<Bullet>()
    val enemies = mutableListOf<Enemy>()
    val particles = mutableListOf<Particle>()
    val pickups = mutableListOf<Pickup>()

    fun snapshotHud(): HudSnapshot = HudSnapshot(
        hp = playerHp,
        maxHp = stats.maxHp,
        score = score,
        energyCollected = energyCollected,
        wave = currentWave,
        totalWaves = mission.waves,
        missiles = missiles,
        maxMissiles = stats.maxMissiles,
        shieldActive = shieldActiveTimer > 0f,
        shieldTimer = (shieldActiveTimer * 10f).roundToInt() / 10f,
        shieldCooldown = (shieldCooldownTimer * 10f).roundToInt() / 10f,
        shieldMaxCooldown = stats.shieldCooldownSec,
        bossName = boss?.name,
        bossHp = boss?.hp?.coerceAtLeast(0) ?: 0,
        bossMaxHp = boss?.maxHp ?: 1,
        bannerText = bannerText,
        enemiesDestroyed = enemiesDestroyed,
        facing = playerFacing,
    )

    fun step(dt: Float, paused: Boolean) {
        if (paused || finished) return

        elapsedTotal += dt
        bgScrollX += dt * 28f

        stars.forEach { s ->
            s.x -= s.speed * dt
            if (s.x < -4f) {
                s.x = arenaW + 4f
                s.y = Random.nextFloat() * arenaH
            }
        }
        ambientMotes.forEach { m ->
            m.x -= m.speed * dt
            m.y += m.driftY * dt
            if (m.x < -16f) m.x = arenaW + 12f
            if (m.y < -16f) m.y = arenaH + 12f
            if (m.y > arenaH + 16f) m.y = -12f
        }

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }
        if (screenShake > 0f) screenShake = max(0f, screenShake - dt * 28f)
        if (invulnTimer > 0f) invulnTimer -= dt
        if (hitFlash > 0f) hitFlash -= dt

        if (shieldActiveTimer > 0f) shieldActiveTimer = max(0f, shieldActiveTimer - dt)
        if (shieldCooldownTimer > 0f) shieldCooldownTimer = max(0f, shieldCooldownTimer - dt)
        if (shieldQueued) {
            shieldQueued = false
            if (shieldCooldownTimer <= 0f && shieldActiveTimer <= 0f) {
                shieldActiveTimer = stats.shieldDurationSec
                shieldCooldownTimer = stats.shieldCooldownSec
                sound.playShield()
            }
        }

        if (missiles < stats.maxMissiles) {
            missileRecharge += dt
            if (missileRecharge >= 5.5f) {
                missiles += 1
                missileRecharge = 0f
            }
        }

        var moveX = joyDx
        var moveY = joyDy
        val mag = hypot(moveX, moveY)
        if (mag > 1f) {
            moveX /= mag
            moveY /= mag
        }

        val moveDir = when {
            moveX < -0.25f -> -1
            moveX > 0.25f -> 1
            else -> 0
        }
        if (moveDir != 0 && moveDir != prevMoveDir && playerFacing != moveDir) {
            playerFacing = moveDir
            spawnExplosion(playerX, playerY, Color(0xFF38BDF8), 5, 0.4f)
        }
        prevMoveDir = moveDir

        if (flipQueued) {
            flipQueued = false
            playerFacing = if (playerFacing == 1) -1 else 1
            spawnExplosion(playerX, playerY, Color(0xFF38BDF8), 5, 0.4f)
            sound.playClick()
        }

        visualFacing += (playerFacing - visualFacing) * min(1f, dt * 18f)
        playerX = (playerX + moveX * stats.speed * dt).coerceIn(38f, arenaW - 44f)
        playerY = (playerY + moveY * stats.speed * dt).coerceIn(safeTopY, safeBottomY)
        playerTilt += (moveY - playerTilt) * min(1f, dt * 12f)

        fireTimerMs -= dt * 1000f
        if ((autoFire || fireHeld) && fireTimerMs <= 0f) {
            firePlayerWeapons()
            fireTimerMs = stats.fireIntervalMs.toFloat()
        }

        if (missileQueued) {
            missileQueued = false
            launchHomingMissile()
        }

        // Waves & boss spawning
        if (!bossSpawned) {
            if (enemiesToSpawn > 0) {
                spawnTimer -= dt
                if (spawnTimer <= 0f) {
                    spawnEnemy()
                    enemiesToSpawn -= 1
                    spawnTimer = max(0.42f, 1.05f - currentWave * 0.1f)
                }
            } else if (enemies.isEmpty()) {
                if (currentWave < mission.waves) {
                    waveBreakTimer += dt
                    if (waveBreakTimer >= 1.5f) {
                        currentWave += 1
                        waveBreakTimer = 0f
                        enemiesToSpawn = mission.enemyCountPerWave + currentWave
                        bannerText = "Onda $currentWave / ${mission.waves}"
                        bannerTimer = 2.0f
                    }
                } else if (mission.type == MissionType.BOSS) {
                    spawnBoss()
                } else {
                    finishGame(true)
                }
            }
        }

        // Update enemies
        for (i in enemies.indices.reversed()) {
            val e = enemies[i]
            e.phaseTime += dt * 3f
            if (e.hitFlash > 0f) e.hitFlash -= dt
            if (e.contactCooldown > 0f) e.contactCooldown -= dt

            when (e.kind) {
                EnemyKind.DRONE -> {
                    e.x += e.vx * dt
                    e.y += sin(e.phaseTime) * 110f * dt
                }
                EnemyKind.INTERCEPTOR -> {
                    e.x += e.vx * dt
                    val dy = playerY - e.y
                    e.y += sign(dy) * min(abs(dy), 135f * dt)
                }
                EnemyKind.PHASER -> {
                    e.x += e.vx * dt
                    e.blinkCooldown -= dt
                    if (e.blinkCooldown <= 0f && e.x > 160f) {
                        spawnExplosion(e.x, e.y, Color(0xFF60A5FA), 8, 0.5f)
                        val jump = if (Random.nextBoolean()) 140f else -140f
                        e.y = (e.y + jump).coerceIn(safeTopY + 12f, safeBottomY - 12f)
                        e.blinkCooldown = 2.6f
                        spawnExplosion(e.x, e.y, Color(0xFF22D3EE), 8, 0.5f)
                    }
                }
                else -> {
                    e.x += e.vx * dt
                    e.y += e.vy * dt
                }
            }

            e.y = e.y.coerceIn(safeTopY, safeBottomY)

            if (e.kind != EnemyKind.HAZARD && e.x < arenaW - 24f && e.x > playerX + 36f) {
                e.fireCooldown -= dt * mission.enemyFireRateMultiplier.toFloat()
                if (e.fireCooldown <= 0f) {
                    val angle = atan2(playerY - e.y, playerX - e.x)
                    if (e.kind == EnemyKind.CRUISER) {
                        for (off in floatArrayOf(-0.22f, 0f, 0.22f)) {
                            bullets.add(
                                Bullet(
                                    x = e.x - 20f,
                                    y = e.y,
                                    vx = cos(angle + off) * 340f,
                                    vy = sin(angle + off) * 340f,
                                    damage = 16,
                                    fromPlayer = false,
                                    color = Color(0xFFEF4444),
                                    radius = 5f,
                                    life = 4.5f,
                                )
                            )
                        }
                        e.fireCooldown = 2.2f
                    } else {
                        bullets.add(
                            Bullet(
                                x = e.x - 16f,
                                y = e.y,
                                vx = cos(angle) * 380f,
                                vy = sin(angle) * 380f,
                                damage = 12,
                                fromPlayer = false,
                                color = Color(0xFFF87171),
                                radius = 4.5f,
                                life = 4.2f,
                            )
                        )
                        e.fireCooldown = if (e.kind == EnemyKind.INTERCEPTOR) 1.45f else 1.95f
                    }
                }
            }

            if (e.hp > 0 && hypot(e.x - playerX, e.y - playerY) < e.radius + playerRadius - 4f) {
                if (shieldActiveTimer > 0f) {
                    if (e.contactCooldown <= 0f) {
                        e.hp -= 60
                        e.hitFlash = 0.08f
                        e.contactCooldown = 0.25f
                        e.x = min(arenaW + 20f, e.x + 22f)
                        spawnExplosion(e.x, e.y, Color(0xFF22D3EE), 8, 0.6f)
                        sound.playHitExplosion(e.kind == EnemyKind.HAZARD)
                    }
                } else if (invulnTimer <= 0f) {
                    damagePlayer(22)
                    e.hp -= 45
                    e.hitFlash = 0.08f
                    e.contactCooldown = 0.35f
                }
            }

            if (e.x < -70f) enemies.removeAt(i)
        }

        // Update boss
        val activeBoss = boss
        if (activeBoss != null) {
            if (activeBoss.hitFlash > 0f) activeBoss.hitFlash -= dt
            if (activeBoss.x > activeBoss.targetX) {
                activeBoss.x -= 130f * dt
            } else {
                val spdMult = if (activeBoss.phase2) 1.55f else 1.0f
                activeBoss.y += activeBoss.vy * spdMult * dt
                val bossMinY = safeTopY + 55f
                val bossMaxY = safeBottomY - 55f
                if (activeBoss.y < bossMinY) {
                    activeBoss.y = bossMinY
                    activeBoss.vy = abs(activeBoss.vy)
                } else if (activeBoss.y > bossMaxY) {
                    activeBoss.y = bossMaxY
                    activeBoss.vy = -abs(activeBoss.vy)
                }
            }

            if (!activeBoss.phase2 && activeBoss.hp <= activeBoss.maxHp * 0.5) {
                activeBoss.phase2 = true
                bannerText = "${activeBoss.name}: SOBRECARGA!"
                bannerTimer = 2.0f
                spawnExplosion(activeBoss.x, activeBoss.y, Color(0xFFEF4444), 28, 1.1f)
                sound.playBossWarning()
            }

            activeBoss.fireCooldown -= dt
            if (activeBoss.fireCooldown <= 0f && activeBoss.laserBeamTimer <= 0f) {
                val angle = atan2(playerY - activeBoss.y, playerX - activeBoss.x)
                val spread = if (activeBoss.phase2) floatArrayOf(-0.36f, -0.18f, 0f, 0.18f, 0.36f) else floatArrayOf(-0.24f, 0f, 0.24f)
                for (off in spread) {
                    bullets.add(
                        Bullet(
                            x = activeBoss.x - 52f,
                            y = activeBoss.y,
                            vx = cos(angle + off) * 390f,
                            vy = sin(angle + off) * 390f,
                            damage = 16,
                            fromPlayer = false,
                            color = Color(0xFFEF4444),
                            radius = 6f,
                            life = 4.5f,
                        )
                    )
                }
                sound.playBossShot(activeBoss.phase2)
                activeBoss.fireCooldown = if (activeBoss.phase2) 0.95f else 1.35f
            }

            activeBoss.specialCooldown -= dt
            if (activeBoss.specialCooldown <= 0f && activeBoss.laserChargeTimer <= 0f && activeBoss.laserBeamTimer <= 0f) {
                activeBoss.laserChargeTimer = 0.85f
                activeBoss.specialCooldown = if (activeBoss.phase2) 4.2f else 5.8f
                sound.playBossCharge()
            }
            if (activeBoss.laserChargeTimer > 0f) {
                activeBoss.laserChargeTimer -= dt
                if (activeBoss.laserChargeTimer <= 0f) {
                    activeBoss.laserBeamTimer = 1.15f
                    sound.playBossLaser()
                }
            }
            if (activeBoss.laserBeamTimer > 0f) {
                activeBoss.laserBeamTimer -= dt
                if (playerX < activeBoss.x - 36f && abs(playerY - activeBoss.y) < 28f) {
                    damagePlayer(20)
                }
            }

            if (hypot(activeBoss.x - playerX, activeBoss.y - playerY) < activeBoss.radius + playerRadius) {
                damagePlayer(26)
            }
        }

        // Update bullets
        for (i in bullets.indices.reversed()) {
            val b = bullets[i]
            b.life -= dt

            if (b.isMissile && b.fromPlayer) {
                var tx: Float? = null
                var ty: Float? = null
                var bestDist = Float.POSITIVE_INFINITY
                enemies.forEach { e ->
                    val d = hypot(e.x - b.x, e.y - b.y)
                    if (d < bestDist) {
                        bestDist = d
                        tx = e.x
                        ty = e.y
                    }
                }
                boss?.let { ab ->
                    val dBoss = hypot(ab.x - b.x, ab.y - b.y)
                    if (dBoss < bestDist) {
                        tx = ab.x
                        ty = ab.y
                    }
                }
                if (tx != null && ty != null) {
                    val desired = atan2(ty!! - b.y, tx!! - b.x)
                    val cur = atan2(b.vy, b.vx)
                    var diff = desired - cur
                    while (diff > PI) diff -= (2.0 * PI).toFloat()
                    while (diff < -PI) diff += (2.0 * PI).toFloat()
                    val nextAngle = cur + sign(diff) * min(abs(diff), 6.2f * dt)
                    b.vx = cos(nextAngle) * 560f
                    b.vy = sin(nextAngle) * 560f
                }
                if (Random.nextFloat() < 0.65f) {
                    particles.add(
                        Particle(
                            x = b.x - 6f,
                            y = b.y,
                            vx = -40f,
                            vy = (Random.nextFloat() - 0.5f) * 20f,
                            life = 0.22f,
                            maxLife = 0.22f,
                            size = 3f,
                            color = Color(0xFFFBBF24),
                        )
                    )
                }
            }

            b.x += b.vx * dt
            b.y += b.vy * dt

            var consumed = false
            if (b.fromPlayer) {
                for (j in enemies.indices.reversed()) {
                    val e = enemies[j]
                    if (e.hp <= 0) continue
                    if (hypot(b.x - e.x, b.y - e.y) < e.radius + b.radius) {
                        e.hp -= b.damage
                        e.hitFlash = 0.08f
                        score += 10
                        spawnExplosion(b.x, b.y, b.color, if (b.isMissile) 14 else 4, if (b.isMissile) 0.8f else 0.35f)
                        if (b.isMissile) {
                            sound.playExplosion(false)
                            enemies.forEach { other ->
                                if (other.id != e.id && other.hp > 0 && hypot(other.x - b.x, other.y - b.y) < 85f) {
                                    other.hp -= (b.damage * 0.5f).roundToInt()
                                    other.hitFlash = 0.08f
                                }
                            }
                        } else {
                            sound.playHitExplosion(e.kind == EnemyKind.HAZARD)
                        }
                        consumed = true
                        break
                    }
                }
                val curBoss = boss
                if (!consumed && curBoss != null && curBoss.hp > 0 && hypot(b.x - curBoss.x, b.y - curBoss.y) < curBoss.radius + b.radius) {
                    curBoss.hp -= b.damage
                    curBoss.hitFlash = 0.06f
                    score += 15
                    spawnExplosion(b.x, b.y, b.color, if (b.isMissile) 12 else 4, 0.5f)
                    if (b.isMissile) sound.playExplosion(false) else sound.playHitExplosion(true)
                    consumed = true
                }
            } else {
                if (hypot(b.x - playerX, b.y - playerY) < playerRadius + b.radius - 3f) {
                    damagePlayer(b.damage)
                    consumed = true
                }
            }

            if (consumed || b.life <= 0f || b.x < -60f || b.x > arenaW + 70f || b.y < -60f || b.y > arenaH + 60f) {
                bullets.removeAt(i)
            }
        }

        // Defeat enemies
        for (i in enemies.indices.reversed()) {
            val e = enemies[i]
            if (e.hp <= 0) {
                enemiesDestroyed += 1
                score += e.scoreValue
                sound.playExplosion(e.kind == EnemyKind.CRUISER || e.kind == EnemyKind.HAZARD)
                val explColor = when (e.kind) {
                    EnemyKind.HAZARD -> world.accentColor
                    EnemyKind.CRUISER -> Color(0xFFF87171)
                    else -> Color(0xFF38BDF8)
                }
                spawnExplosion(e.x, e.y, explColor, if (e.kind == EnemyKind.CRUISER || e.kind == EnemyKind.HAZARD) 22 else 14)
                pickups.add(
                    Pickup(e.x, e.y, -70f, (Random.nextFloat() - 0.5f) * 40f, PickupKind.ENERGY, e.energyValue)
                )
                if (Random.nextFloat() < 0.14f) {
                    pickups.add(
                        Pickup(
                            e.x + 12f,
                            e.y - 10f,
                            -60f,
                            0f,
                            if (Random.nextFloat() < 0.6f) PickupKind.REPAIR else PickupKind.MISSILE,
                            22,
                        )
                    )
                }
                enemies.removeAt(i)
            }
        }

        // Check boss defeat
        boss?.let { b ->
            if (b.hp <= 0) {
                enemiesDestroyed += 1
                score += 1200
                screenShake = 18f
                sound.playExplosion(true)
                spawnExplosion(b.x, b.y, Color(0xFFEF4444), 42, 1.5f)
                spawnExplosion(b.x, b.y, Color(0xFF22D3EE), 36, 1.3f)
                boss = null
                finishGame(true)
            }
        }

        // Update pickups
        for (i in pickups.indices.reversed()) {
            val p = pickups[i]
            p.pulse += dt * 5f
            val dist = hypot(playerX - p.x, playerY - p.y)
            if (dist < stats.magnetRadius) {
                val pullAngle = atan2(playerY - p.y, playerX - p.x)
                val pullSpeed = 480f * (1f - dist / (stats.magnetRadius * 1.15f)) + 160f
                p.vx = cos(pullAngle) * pullSpeed
                p.vy = sin(pullAngle) * pullSpeed
            }
            p.x += p.vx * dt
            p.y = (p.y + p.vy * dt).coerceIn(safeTopY, safeBottomY)

            if (dist < playerRadius + 16f) {
                sound.playPickup()
                when (p.kind) {
                    PickupKind.ENERGY -> {
                        energyCollected += p.value
                        score += p.value * 3
                    }
                    PickupKind.REPAIR -> {
                        playerHp = min(stats.maxHp, playerHp + p.value)
                    }
                    PickupKind.MISSILE -> {
                        missiles = min(stats.maxMissiles, missiles + 2)
                    }
                }
                pickups.removeAt(i)
                continue
            }
            if (p.x < -40f) pickups.removeAt(i)
        }

        // Particles
        for (i in particles.indices.reversed()) {
            val pt = particles[i]
            pt.life -= dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            if (pt.life <= 0f) particles.removeAt(i)
        }
    }

    private fun spawnExplosion(x: Float, y: Float, color: Color, count: Int, speedScale: Float = 1f) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * (2.0 * PI).toFloat()
            val spd = (45f + Random.nextFloat() * 210f) * speedScale
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    life = 0.35f + Random.nextFloat() * 0.4f,
                    maxLife = 0.75f,
                    size = 2f + Random.nextFloat() * 4.5f,
                    color = color,
                )
            )
        }
    }

    private fun spawnEnemy() {
        val roll = Random.nextFloat()
        val kind = when {
            roll > 0.86f -> EnemyKind.HAZARD
            roll > 0.66f -> EnemyKind.CRUISER
            roll > 0.42f && (world.id == WorldId.COSMIC_PORTAL || world.id == WorldId.AREA_51) -> EnemyKind.PHASER
            roll > 0.35f -> EnemyKind.INTERCEPTOR
            else -> EnemyKind.DRONE
        }
        val baseHp = when (kind) {
            EnemyKind.DRONE -> 28
            EnemyKind.INTERCEPTOR -> 38
            EnemyKind.CRUISER -> 85
            EnemyKind.PHASER -> 52
            EnemyKind.HAZARD -> 55
        }
        val radius = when (kind) {
            EnemyKind.DRONE -> 18f
            EnemyKind.INTERCEPTOR -> 20f
            EnemyKind.CRUISER -> 30f
            EnemyKind.PHASER -> 21f
            EnemyKind.HAZARD -> 24f
        }
        val speed = when (kind) {
            EnemyKind.DRONE -> 175f
            EnemyKind.INTERCEPTOR -> 235f
            EnemyKind.CRUISER -> 115f
            EnemyKind.PHASER -> 155f
            EnemyKind.HAZARD -> 195f
        }
        val maxHp = (baseHp * mission.enemyHpMultiplier).roundToInt()
        val spawnRange = max(80f, safeBottomY - safeTopY - 32f)
        enemies.add(
            Enemy(
                id = enemyIdCounter++,
                kind = kind,
                x = arenaW + 45f,
                y = safeTopY + 16f + Random.nextFloat() * spawnRange,
                vx = -speed,
                vy = (Random.nextFloat() - 0.5f) * 40f,
                hp = maxHp,
                maxHp = maxHp,
                radius = radius,
                fireCooldown = 0.8f + Random.nextFloat() * 1.1f,
                phaseTime = Random.nextFloat() * (2.0 * PI).toFloat(),
                blinkCooldown = 2.2f + Random.nextFloat() * 1.5f,
                scoreValue = if (kind == EnemyKind.CRUISER) 180 else if (kind == EnemyKind.PHASER) 140 else 95,
                energyValue = if (kind == EnemyKind.CRUISER) 24 else if (kind == EnemyKind.HAZARD) 18 else 12,
            )
        )
    }

    private fun spawnBoss() {
        bossSpawned = true
        val maxHp = mission.bossHp ?: 1100
        boss = Boss(
            name = mission.bossName ?: "Comandante Hostil",
            x = arenaW + 140f,
            y = (safeTopY + safeBottomY) / 2f,
            targetX = max(arenaW * 0.66f, arenaW - 150f),
            vy = 115f,
            hp = maxHp,
            maxHp = maxHp,
            radius = 64f,
            fireCooldown = 1.1f,
            specialCooldown = 3.4f,
        )
        bannerText = "ALERTA DE CHEFE: ${boss?.name}"
        bannerTimer = 3.2f
        sound.playBossWarning()
    }

    private fun firePlayerWeapons() {
        val dmg = stats.laserDamage
        val lvl = upgrades.cannon
        val c = ship.primaryColor
        val dir = playerFacing.toFloat()

        when (ship.laserPattern) {
            com.example.data.LaserPattern.TWIN -> {
                bullets.add(Bullet(playerX + 26f * dir, playerY - 10f, 860f * dir, 0f, dmg, true, c, 4f, life = 1.8f))
                bullets.add(Bullet(playerX + 26f * dir, playerY + 10f, 860f * dir, 0f, dmg, true, c, 4f, life = 1.8f))
                if (lvl >= 4) {
                    val sideDmg = (dmg * 0.7f).roundToInt()
                    bullets.add(Bullet(playerX + 20f * dir, playerY - 16f, 820f * dir, -95f, sideDmg, true, Color(0xFF67E8F9), 3.5f, life = 1.5f))
                    bullets.add(Bullet(playerX + 20f * dir, playerY + 16f, 820f * dir, 95f, sideDmg, true, Color(0xFF67E8F9), 3.5f, life = 1.5f))
                }
            }
            com.example.data.LaserPattern.SPREAD3 -> {
                bullets.add(Bullet(playerX + 28f * dir, playerY, 900f * dir, 0f, dmg, true, c, 4f, life = 1.8f))
                val sDmg = (dmg * 0.85f).roundToInt()
                bullets.add(Bullet(playerX + 24f * dir, playerY - 9f, 860f * dir, -120f, sDmg, true, c, 3.5f, life = 1.7f))
                bullets.add(Bullet(playerX + 24f * dir, playerY + 9f, 860f * dir, 120f, sDmg, true, c, 3.5f, life = 1.7f))
                if (lvl >= 5) {
                    val wDmg = (dmg * 0.7f).roundToInt()
                    bullets.add(Bullet(playerX + 22f * dir, playerY - 14f, 830f * dir, -220f, wDmg, true, Color(0xFF93C5FD), 3f, life = 1.5f))
                    bullets.add(Bullet(playerX + 22f * dir, playerY + 14f, 830f * dir, 220f, wDmg, true, Color(0xFF93C5FD), 3f, life = 1.5f))
                }
            }
            com.example.data.LaserPattern.HEAVY_TWIN -> {
                bullets.add(Bullet(playerX + 28f * dir, playerY - 13f, 810f * dir, 0f, dmg, true, Color(0xFFF87171), 6f, life = 1.9f))
                bullets.add(Bullet(playerX + 28f * dir, playerY + 13f, 810f * dir, 0f, dmg, true, Color(0xFFF87171), 6f, life = 1.9f))
                if (lvl >= 3) {
                    bullets.add(Bullet(playerX + 32f * dir, playerY, 850f * dir, 0f, (dmg * 0.75f).roundToInt(), true, Color(0xFFFBBF24), 4.5f, life = 1.8f))
                }
            }
            com.example.data.LaserPattern.PRISM4 -> {
                val offsets = floatArrayOf(-16f, -6f, 6f, 16f)
                offsets.forEachIndexed { idx, off ->
                    bullets.add(
                        Bullet(
                            x = playerX + 28f * dir,
                            y = playerY + off,
                            vx = 920f * dir,
                            vy = (idx - 1.5f) * 28f,
                            damage = (dmg * 0.82f).roundToInt(),
                            fromPlayer = true,
                            color = if (idx == 1 || idx == 2) Color(0xFF67E8F9) else Color(0xFF60A5FA),
                            radius = 4.2f,
                            life = 1.8f,
                        )
                    )
                }
            }
        }
        sound.playLaser()
    }

    private fun launchHomingMissile() {
        if (missiles <= 0) return
        val dir = playerFacing.toFloat()
        val salvoCount = if (ship.id == ShipId.FURIA || ship.id == ShipId.AEGIS) min(2, missiles) else 1
        for (i in 0 until salvoCount) {
            missiles -= 1
            bullets.add(
                Bullet(
                    x = playerX + 18f * dir,
                    y = playerY + if (i == 0) -14f else 14f,
                    vx = 420f * dir,
                    vy = if (i == 0) -120f else 120f,
                    damage = stats.missileDamage,
                    fromPlayer = true,
                    color = Color(0xFFFBBF24),
                    radius = 7f,
                    isMissile = true,
                    life = 3.8f,
                )
            )
        }
        sound.playMissile()
    }

    private fun damagePlayer(amount: Int) {
        if (invulnTimer > 0f || shieldActiveTimer > 0f || finished) {
            if (shieldActiveTimer > 0f) {
                spawnExplosion(playerX + 16f, playerY, Color(0xFF22D3EE), 5, 0.5f)
            }
            return
        }
        playerHp = max(0, playerHp - amount)
        damageTaken += amount
        invulnTimer = 0.55f
        hitFlash = 0.2f
        screenShake = 9f
        sound.playExplosion(false)
        spawnExplosion(playerX, playerY, Color(0xFFEF4444), 12, 0.8f)
        if (playerHp <= 0) {
            finishGame(false)
        }
    }

    private fun finishGame(victory: Boolean) {
        if (finished) return
        finished = true
        if (victory) {
            sound.playVictory()
            bullets.removeAll { !it.fromPlayer }
        } else {
            sound.playDefeat()
        }

        val finalScore = score + if (victory) mission.scoreBonus + (playerHp * 2.5f).roundToInt() else 0
        val damageRatio = min(1f, damageTaken.toFloat() / max(1, stats.maxHp))
        val starsEarned = if (victory) {
            when {
                damageRatio < 0.25f -> 3
                damageRatio < 0.65f -> 2
                else -> 1
            }
        } else 0
        val rewardEarned = if (victory) {
            mission.rewardEnergy + energyCollected
        } else {
            max(25, (energyCollected * 0.8f).roundToInt())
        }

        onFinishMission(
            MissionResult(
                mission = mission,
                world = world,
                ship = ship,
                victory = victory,
                score = finalScore,
                isNewRecord = finalScore > highScore,
                enemiesDestroyed = enemiesDestroyed,
                energyCollected = energyCollected,
                rewardEarned = rewardEarned,
                starsEarned = starsEarned,
                damageTakenPercent = (damageRatio * 100f).roundToInt(),
                durationSeconds = elapsedTotal.roundToInt(),
            )
        )
    }
}
