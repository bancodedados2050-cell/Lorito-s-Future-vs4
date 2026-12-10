package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class ShipId(val id: String) {
    VALKYRIE("valkyrie"),
    SPECTRE("spectre"),
    FURIA("furia"),
    AEGIS("aegis");

    companion object {
        fun fromId(id: String): ShipId = entries.firstOrNull { it.id == id } ?: VALKYRIE
    }
}

enum class WorldId(val id: String) {
    BLUE_WORLD("blue_world"),
    RED_PLANET("red_planet"),
    COSMIC_PORTAL("cosmic_portal"),
    NEON_CITY("neon_city"),
    GLACIAL_REGION("glacial_region"),
    DESERT_AREA("desert_area"),
    AREA_51("area_51");

    companion object {
        fun fromId(id: String): WorldId = entries.firstOrNull { it.id == id } ?: BLUE_WORLD
    }
}

enum class GameScreen {
    TITLE,
    MENU,
    WORLDS,
    MISSIONS,
    SHIPS,
    HANGAR,
    GAME,
    RESULTS,
}

enum class LaserPattern {
    TWIN,
    SPREAD3,
    HEAVY_TWIN,
    PRISM4,
}

enum class UpgradeKey(val key: String) {
    CANNON("cannon"),
    SHIELD("shield"),
    PROPULSION("propulsion"),
    MAGNETISM("magnetism"),
}

enum class MissionType {
    PATROL,
    ASSAULT,
    BOSS,
}

@Serializable
enum class ControlScheme(val shortLabel: String, val title: String, val description: String) {
    DPAD("Setas", "Setas Táteis (D-Pad)", "Botões ◀ ▲ ▼ ▶ na esquerda: toque ◀ para virar a nave de costas e atirar para trás."),
    JOYSTICK("Analógico", "Analógico 360°", "Alavanca redonda livre para movimentar e girar em qualquer direção."),
    TOUCH_DRAG("Toque Livre", "Toque Livre (Flutuante)", "Deslize em qualquer ponto da área esquerda para mover e virar para trás."),
}

enum class WorldAccessMode {
    PROGRESSION,
    PAID,
}

enum class HazardType {
    ICE_ASTEROIDS,
    MAGMA_METEORS,
    RIFT_ANOMALIES,
    ORBITAL_DRONES,
    GLACIAL_SHARDS,
    SAND_STORMS,
    CLASSIFIED_TURRETS,
}

data class ShipConfig(
    val id: ShipId,
    val name: String,
    val classLabel: String,
    val description: String,
    val cost: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    val laserPattern: LaserPattern,
    val baseHp: Int,
    val baseSpeed: Int,
    val baseDamage: Int,
    val baseShieldCapacity: Int,
    val missileCount: Int,
)

data class WorldConfig(
    val id: WorldId,
    val name: String,
    val sectorName: String,
    val description: String,
    @param:DrawableRes val imageRes: Int,
    val accentColor: Color,
    val nebulaTint: Color,
    val hazardType: HazardType,
    val unlockCost: Int,
    val difficultyLabel: String,
    val phaseOrder: Int,
    val accessMode: WorldAccessMode,
    val priceBrl: Double,
)

data class MissionConfig(
    val id: String,
    val worldId: WorldId,
    val order: Int,
    val title: String,
    val objectiveText: String,
    val type: MissionType,
    val waves: Int,
    val enemyCountPerWave: Int,
    val enemyHpMultiplier: Double,
    val enemyFireRateMultiplier: Double,
    val bossName: String? = null,
    val bossHp: Int? = null,
    val rewardEnergy: Int,
    val scoreBonus: Int,
)

data class UpgradeDefinition(
    val key: UpgradeKey,
    val title: String,
    val subtitle: String,
    val maxLevel: Int,
    val baseCost: Int,
    val costStep: Int,
    val effectPerLevel: String,
)

@Serializable
data class UpgradeLevels(
    val cannon: Int = 1,
    val shield: Int = 1,
    val propulsion: Int = 1,
    val magnetism: Int = 1,
) {
    operator fun get(key: UpgradeKey): Int = when (key) {
        UpgradeKey.CANNON -> cannon
        UpgradeKey.SHIELD -> shield
        UpgradeKey.PROPULSION -> propulsion
        UpgradeKey.MAGNETISM -> magnetism
    }

    fun withIncrement(key: UpgradeKey): UpgradeLevels = when (key) {
        UpgradeKey.CANNON -> copy(cannon = cannon + 1)
        UpgradeKey.SHIELD -> copy(shield = shield + 1)
        UpgradeKey.PROPULSION -> copy(propulsion = propulsion + 1)
        UpgradeKey.MAGNETISM -> copy(magnetism = magnetism + 1)
    }
}

@Serializable
data class CompletedMissionRecord(
    val missionId: String,
    val bestScore: Int,
    val stars: Int,
    val shipUsed: String,
)

@Serializable
data class PlayerSaveData(
    val energyCoins: Int = 260,
    val highScore: Int = 0,
    val totalScore: Int = 0,
    val totalKills: Int = 0,
    val selectedShipId: String = "valkyrie",
    val selectedWorldId: String = "blue_world",
    val unlockedShips: List<String> = listOf("valkyrie"),
    val unlockedWorlds: List<String> = listOf("blue_world"),
    val upgrades: UpgradeLevels = UpgradeLevels(),
    val completedMissions: Map<String, CompletedMissionRecord> = emptyMap(),
    val soundEnabled: Boolean = true,
    val autoFire: Boolean = true,
    val controlScheme: ControlScheme = ControlScheme.DPAD,
)

data class EffectiveShipStats(
    val maxHp: Int,
    val speed: Int,
    val laserDamage: Int,
    val fireIntervalMs: Int,
    val missileDamage: Int,
    val maxMissiles: Int,
    val shieldDurationSec: Float,
    val shieldCooldownSec: Float,
    val magnetRadius: Float,
)

data class MissionResult(
    val mission: MissionConfig,
    val world: WorldConfig,
    val ship: ShipConfig,
    val victory: Boolean,
    val score: Int,
    val isNewRecord: Boolean,
    val enemiesDestroyed: Int,
    val energyCollected: Int,
    val rewardEarned: Int,
    val starsEarned: Int,
    val damageTakenPercent: Int,
    val durationSeconds: Int,
)

data class HudSnapshot(
    val hp: Int,
    val maxHp: Int,
    val score: Int,
    val energyCollected: Int,
    val wave: Int,
    val totalWaves: Int,
    val missiles: Int,
    val maxMissiles: Int,
    val shieldActive: Boolean,
    val shieldTimer: Float,
    val shieldCooldown: Float,
    val shieldMaxCooldown: Float,
    val bossName: String?,
    val bossHp: Int,
    val bossMaxHp: Int,
    val bannerText: String?,
    val enemiesDestroyed: Int,
    val facing: Int,
)
