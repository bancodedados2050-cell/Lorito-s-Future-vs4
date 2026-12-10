package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.audio.SoundEngine
import com.example.data.CompletedMissionRecord
import com.example.data.ControlScheme
import com.example.data.GameData
import com.example.data.GameRules
import com.example.data.GameScreen
import com.example.data.MissionConfig
import com.example.data.MissionResult
import com.example.data.MissionType
import com.example.data.PlayerSaveData
import com.example.data.SaveStore
import com.example.data.ShipId
import com.example.data.UpgradeKey
import com.example.data.WorldAccessMode
import com.example.data.WorldConfig
import com.example.data.WorldId
import com.example.graphics.ShipSpriteCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max

class GameViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val saveStore = SaveStore(application)
    val soundEngine = SoundEngine()

    private val _save = MutableStateFlow(saveStore.loadSaveData())
    val save: StateFlow<PlayerSaveData> = _save.asStateFlow()

    private val _screen = MutableStateFlow(GameScreen.TITLE)
    val screen: StateFlow<GameScreen> = _screen.asStateFlow()

    private val _activeMission = MutableStateFlow(GameData.MISSIONS.first())
    val activeMission: StateFlow<MissionConfig> = _activeMission.asStateFlow()

    private val _missionRunId = MutableStateFlow(0)
    val missionRunId: StateFlow<Int> = _missionRunId.asStateFlow()

    private val _lastResult = MutableStateFlow<MissionResult?>(null)
    val lastResult: StateFlow<MissionResult?> = _lastResult.asStateFlow()

    private val _paidUnlockedWorlds = MutableStateFlow<List<String>>(emptyList())
    val paidUnlockedWorlds: StateFlow<List<String>> = _paidUnlockedWorlds.asStateFlow()

    private val _pixModalWorld = MutableStateFlow<WorldConfig?>(null)
    val pixModalWorld: StateFlow<WorldConfig?> = _pixModalWorld.asStateFlow()

    private val _accountModalOpen = MutableStateFlow(false)
    val accountModalOpen: StateFlow<Boolean> = _accountModalOpen.asStateFlow()

    private val _adminModalOpen = MutableStateFlow(false)
    val adminModalOpen: StateFlow<Boolean> = _adminModalOpen.asStateFlow()

    private val _controlModalOpen = MutableStateFlow(false)
    val controlModalOpen: StateFlow<Boolean> = _controlModalOpen.asStateFlow()

    init {
        soundEngine.enabled = _save.value.soundEnabled
        ShipSpriteCache.ensureLoaded(application)
    }

    private fun updateSave(transform: (PlayerSaveData) -> PlayerSaveData) {
        val updated = transform(_save.value)
        _save.value = updated
        saveStore.persistSaveData(updated)
    }

    fun navigate(next: GameScreen) {
        _screen.value = next
    }

    fun handleBackPress(): Boolean {
        return when (_screen.value) {
            GameScreen.RESULTS -> {
                _screen.value = GameScreen.MENU
                true
            }
            GameScreen.WORLDS,
            GameScreen.MISSIONS,
            GameScreen.SHIPS,
            GameScreen.HANGAR -> {
                _screen.value = GameScreen.MENU
                true
            }
            GameScreen.MENU -> {
                _screen.value = GameScreen.TITLE
                true
            }
            GameScreen.TITLE, GameScreen.GAME -> false
        }
    }

    fun toggleSound() {
        val nextEnabled = !_save.value.soundEnabled
        soundEngine.enabled = nextEnabled
        if (nextEnabled) soundEngine.playClick()
        updateSave { it.copy(soundEnabled = nextEnabled) }
    }

    fun toggleAutoFire(next: Boolean) {
        updateSave { it.copy(autoFire = next) }
    }

    fun setControlScheme(scheme: ControlScheme) {
        updateSave { it.copy(controlScheme = scheme) }
    }

    fun selectShip(shipId: ShipId) {
        if (shipId.id !in _save.value.unlockedShips) return
        updateSave { it.copy(selectedShipId = shipId.id) }
    }

    fun unlockShip(shipId: ShipId, cost: Int) {
        val cur = _save.value
        if (shipId.id in cur.unlockedShips || cur.energyCoins < cost) return
        updateSave {
            it.copy(
                energyCoins = it.energyCoins - cost,
                unlockedShips = it.unlockedShips + shipId.id,
                selectedShipId = shipId.id,
            )
        }
    }

    fun selectWorld(worldId: WorldId) {
        if (!GameRules.isWorldAccessible(worldId, _save.value, _paidUnlockedWorlds.value)) return
        updateSave { it.copy(selectedWorldId = worldId.id) }
    }

    fun upgradeStat(key: UpgradeKey, cost: Int) {
        val cur = _save.value
        val curLevel = cur.upgrades[key]
        if (curLevel >= 6 || cur.energyCoins < cost) return
        updateSave {
            it.copy(
                energyCoins = it.energyCoins - cost,
                upgrades = it.upgrades.withIncrement(key),
            )
        }
    }

    fun launchMission(mission: MissionConfig) {
        val targetWorld = GameData.WORLDS.firstOrNull { it.id == mission.worldId } ?: GameData.WORLDS.first()
        if (!GameRules.isWorldAccessible(targetWorld.id, _save.value, _paidUnlockedWorlds.value)) {
            if (targetWorld.accessMode == WorldAccessMode.PAID) {
                _pixModalWorld.value = targetWorld
            } else {
                _screen.value = GameScreen.WORLDS
            }
            return
        }
        updateSave { it.copy(selectedWorldId = mission.worldId.id) }
        _activeMission.value = mission
        _missionRunId.value += 1
        _screen.value = GameScreen.GAME
    }

    fun quickPlay() {
        val cur = _save.value
        val selectedWorldId = WorldId.fromId(cur.selectedWorldId)
        val accessibleSelected = GameRules.isWorldAccessible(selectedWorldId, cur, _paidUnlockedWorlds.value)
        val playableWorld = if (accessibleSelected) {
            GameData.worldById(selectedWorldId.id)
        } else {
            GameData.WORLDS.first()
        }
        val worldMissions = GameData.MISSIONS.filter { it.worldId == playableWorld.id }
        val nextMission = worldMissions.firstOrNull {
            GameRules.isMissionUnlocked(it.id, cur, _paidUnlockedWorlds.value) &&
                !cur.completedMissions.containsKey(it.id)
        } ?: worldMissions.first()
        launchMission(nextMission)
    }

    fun finishMission(result: MissionResult) {
        _lastResult.value = result
        updateSave { prev ->
            val nextUnlockedWorlds = prev.unlockedWorlds.toMutableList()
            val nextCompleted = prev.completedMissions.toMutableMap()

            if (result.victory) {
                val existing = nextCompleted[result.mission.id]
                nextCompleted[result.mission.id] = CompletedMissionRecord(
                    missionId = result.mission.id,
                    bestScore = max(existing?.bestScore ?: 0, result.score),
                    stars = max(existing?.stars ?: 0, result.starsEarned),
                    shipUsed = result.ship.id.id,
                )

                if (result.mission.type == MissionType.BOSS) {
                    val nextWorldId = GameRules.getNextWorldId(result.mission.worldId)
                    val nextWorld = GameData.WORLDS.firstOrNull { it.id == nextWorldId }
                    if (nextWorld != null &&
                        nextWorld.accessMode == WorldAccessMode.PROGRESSION &&
                        nextWorld.id.id !in nextUnlockedWorlds
                    ) {
                        nextUnlockedWorlds.add(nextWorld.id.id)
                    }
                }
            }

            prev.copy(
                energyCoins = prev.energyCoins + result.rewardEarned,
                highScore = max(prev.highScore, result.score),
                totalScore = prev.totalScore + result.score,
                totalKills = prev.totalKills + result.enemiesDestroyed,
                unlockedWorlds = nextUnlockedWorlds,
                completedMissions = nextCompleted,
            )
        }
        _screen.value = GameScreen.RESULTS
    }

    fun goToPhaseOne() {
        updateSave { it.copy(selectedWorldId = WorldId.BLUE_WORLD.id) }
        launchMission(GameData.MISSIONS.first())
    }

    fun resetProgress(launchPhaseOne: Boolean = false) {
        val reset = saveStore.resetSaveData()
        _save.value = reset
        soundEngine.enabled = reset.soundEnabled
        if (launchPhaseOne) {
            _activeMission.value = GameData.MISSIONS.first()
            _missionRunId.value += 1
            _screen.value = GameScreen.GAME
        } else {
            _lastResult.value = null
            _screen.value = GameScreen.MENU
        }
    }

    fun openPixModal(world: WorldConfig) {
        _pixModalWorld.value = world
    }

    fun closePixModal() {
        _pixModalWorld.value = null
    }

    fun setAccountModalOpen(open: Boolean) {
        _accountModalOpen.value = open
    }

    fun setAdminModalOpen(open: Boolean) {
        _adminModalOpen.value = open
    }

    fun setControlModalOpen(open: Boolean) {
        _controlModalOpen.value = open
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
