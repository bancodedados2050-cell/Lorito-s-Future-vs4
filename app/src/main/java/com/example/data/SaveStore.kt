package com.example.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.roundToInt

class SaveStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadSaveData(): PlayerSaveData {
        val raw = prefs.getString(STORAGE_KEY, null) ?: return PlayerSaveData()
        return try {
            val parsed = json.decodeFromString<PlayerSaveData>(raw)
            val progressionWorlds = GameData.WORLDS.filter { it.accessMode == WorldAccessMode.PROGRESSION }
            val progressionIds = progressionWorlds.map { it.id.id }.toSet()
            val loadedWorlds = parsed.unlockedWorlds.filter { it in progressionIds }.toMutableList()
            if (WorldId.BLUE_WORLD.id !in loadedWorlds) {
                loadedWorlds.add(0, WorldId.BLUE_WORLD.id)
            }

            for (i in 1 until progressionWorlds.size) {
                val prevWorld = progressionWorlds[i - 1]
                val curWorld = progressionWorlds[i]
                val prevBoss = GameData.MISSIONS.firstOrNull {
                    it.worldId == prevWorld.id && it.type == MissionType.BOSS
                }
                if (prevBoss != null && parsed.completedMissions.containsKey(prevBoss.id) && curWorld.id.id !in loadedWorlds) {
                    loadedWorlds.add(curWorld.id.id)
                }
            }

            parsed.copy(
                unlockedShips = parsed.unlockedShips.ifEmpty { listOf(ShipId.VALKYRIE.id) },
                unlockedWorlds = loadedWorlds,
            )
        } catch (_: Exception) {
            PlayerSaveData()
        }
    }

    fun persistSaveData(data: PlayerSaveData) {
        try {
            prefs.edit().putString(STORAGE_KEY, json.encodeToString(data)).apply()
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun resetSaveData(): PlayerSaveData {
        val defaults = PlayerSaveData()
        persistSaveData(defaults)
        return defaults
    }

    companion object {
        private const val PREFS_NAME = "loritos_future_prefs"
        private const val STORAGE_KEY = "loritos_future_save_v1"
    }
}

object GameRules {
    fun computeEffectiveStats(ship: ShipConfig, upgrades: UpgradeLevels): EffectiveShipStats {
        val cannonLvl = upgrades.cannon
        val shieldLvl = upgrades.shield
        val propLvl = upgrades.propulsion
        val magLvl = upgrades.magnetism

        return EffectiveShipStats(
            maxHp = (ship.baseHp * (1.0 + (shieldLvl - 1) * 0.2)).roundToInt(),
            speed = (ship.baseSpeed * (1.0 + (propLvl - 1) * 0.1)).roundToInt(),
            laserDamage = (ship.baseDamage * (1.0 + (cannonLvl - 1) * 0.2)).roundToInt(),
            fireIntervalMs = max(95, (185.0 - (cannonLvl - 1) * 16.0).roundToInt()),
            missileDamage = (58.0 + ship.baseDamage * 1.6 + (cannonLvl - 1) * 18.0).roundToInt(),
            maxMissiles = ship.missileCount + (cannonLvl - 1) / 2,
            shieldDurationSec = (((3.2 * (ship.baseShieldCapacity / 100.0) + (shieldLvl - 1) * 0.55) * 10.0).roundToInt() / 10.0).toFloat(),
            shieldCooldownSec = max(5.5f, (((11.5 - (shieldLvl - 1) * 0.9) * 10.0).roundToInt() / 10.0).toFloat()),
            magnetRadius = (85 + (magLvl - 1) * 48).toFloat(),
        )
    }

    fun isWorldAccessible(
        worldId: WorldId,
        save: PlayerSaveData,
        paidUnlockedWorlds: List<String> = emptyList(),
    ): Boolean {
        val world = GameData.WORLDS.firstOrNull { it.id == worldId } ?: return false
        return if (world.accessMode == WorldAccessMode.PAID) {
            world.id.id in paidUnlockedWorlds
        } else {
            world.id.id in save.unlockedWorlds
        }
    }

    fun isMissionUnlocked(
        missionId: String,
        save: PlayerSaveData,
        paidUnlockedWorlds: List<String> = emptyList(),
    ): Boolean {
        val mission = GameData.MISSIONS.firstOrNull { it.id == missionId } ?: return false
        if (!isWorldAccessible(mission.worldId, save, paidUnlockedWorlds)) return false
        if (mission.order == 1) return true
        val prevMission = GameData.MISSIONS.firstOrNull {
            it.worldId == mission.worldId && it.order == mission.order - 1
        } ?: return true
        return save.completedMissions.containsKey(prevMission.id)
    }

    fun getNextWorldId(worldId: WorldId): WorldId? {
        val idx = GameData.WORLDS.indexOfFirst { it.id == worldId }
        if (idx == -1 || idx + 1 >= GameData.WORLDS.size) return null
        return GameData.WORLDS[idx + 1].id
    }
}
