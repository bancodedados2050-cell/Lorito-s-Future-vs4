package com.example

import com.example.audio.SoundEngine
import com.example.data.ControlScheme
import com.example.data.GameData
import com.example.data.GameRules
import com.example.data.MissionResult
import com.example.data.MissionType
import com.example.data.PlayerSaveData
import com.example.data.ShipId
import com.example.data.UpgradeKey
import com.example.data.UpgradeLevels
import com.example.data.WorldAccessMode
import com.example.data.WorldId
import com.example.game.GameSimulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameAuditTest {

    @Test
    fun `worlds and missions catalog integrity is valid`() {
        assertEquals(7, GameData.WORLDS.size)
        assertEquals(21, GameData.MISSIONS.size)
        assertEquals(4, GameData.SHIPS.size)
        assertEquals(4, GameData.UPGRADE_DEFINITIONS.size)

        // Each world has exactly 3 ordered missions ending with a BOSS
        for (w in GameData.WORLDS) {
            val worldMissions = GameData.MISSIONS.filter { it.worldId == w.id }
            assertEquals(3, worldMissions.size)
            assertEquals(listOf(1, 2, 3), worldMissions.map { it.order })
            assertEquals(MissionType.BOSS, worldMissions.last().type)
            assertNotNull(worldMissions.last().bossName)
            assertTrue((worldMissions.last().bossHp ?: 0) > 0)
            if (w.accessMode == WorldAccessMode.PAID) {
                assertTrue(w.priceBrl > 0.0)
            }
        }
    }

    @Test
    fun `progression and paid world gating works accurately`() {
        val initial = PlayerSaveData()
        assertTrue(GameRules.isWorldAccessible(WorldId.BLUE_WORLD, initial))
        assertFalse(GameRules.isWorldAccessible(WorldId.RED_PLANET, initial))
        assertFalse(GameRules.isWorldAccessible(WorldId.DESERT_AREA, initial))
        assertFalse(GameRules.isWorldAccessible(WorldId.AREA_51, initial))

        assertTrue(GameRules.isMissionUnlocked("bw_1", initial))
        assertFalse(GameRules.isMissionUnlocked("bw_2", initial))

        // Paid world accessible only when present in paidUnlockedWorlds
        assertTrue(GameRules.isWorldAccessible(WorldId.DESERT_AREA, initial, listOf(WorldId.DESERT_AREA.id)))
        assertTrue(GameRules.isMissionUnlocked("da_1", initial, listOf(WorldId.DESERT_AREA.id)))
    }

    @Test
    fun `upgrades scale ship stats cleanly`() {
        val baseShip = GameData.shipById(ShipId.VALKYRIE.id)
        val lvl1 = GameRules.computeEffectiveStats(baseShip, UpgradeLevels())
        val maxed = GameRules.computeEffectiveStats(
            baseShip,
            UpgradeLevels(cannon = 6, shield = 6, propulsion = 6, magnetism = 6),
        )
        assertTrue(maxed.maxHp > lvl1.maxHp)
        assertTrue(maxed.laserDamage > lvl1.laserDamage)
        assertTrue(maxed.fireIntervalMs < lvl1.fireIntervalMs)
        assertTrue(maxed.speed > lvl1.speed)
        assertTrue(maxed.magnetRadius > lvl1.magnetRadius)
        assertTrue(maxed.shieldDurationSec > lvl1.shieldDurationSec)
        assertTrue(maxed.shieldCooldownSec < lvl1.shieldCooldownSec)

        // Ensure upgrade costs stay monotonic
        GameData.UPGRADE_DEFINITIONS.forEach { def ->
            var prev = 0
            for (lvl in 1 until def.maxLevel) {
                val c = GameData.getUpgradeCost(def, lvl)
                assertTrue(c > prev)
                prev = c
            }
        }
    }

    @Test
    fun `simulation completes patrol mission when all waves are cleared`() {
        val sound = SoundEngine().apply { enabled = false }
        val mission = GameData.missionById("bw_1")
        val world = GameData.worldById(WorldId.BLUE_WORLD.id)
        val ship = GameData.shipById(ShipId.VALKYRIE.id)
        val stats = GameRules.computeEffectiveStats(ship, UpgradeLevels())

        var capturedResult: MissionResult? = null
        val sim = GameSimulation(
            mission = mission,
            world = world,
            ship = ship,
            upgrades = UpgradeLevels(),
            stats = stats,
            highScore = 0,
            sound = sound,
            onFinishMission = { capturedResult = it },
        )
        sim.updateViewport(760f, 1520f, 220f, 1280f)

        // Simulate clearing waves cleanly
        var steps = 0
        while (!sim.finished && steps < 3000) {
            // Destroy spawned enemies via player weapon hits in front of ship
            sim.enemies.forEach { it.hp = 0 }
            sim.step(0.05f, paused = false)
            steps++
        }

        assertTrue("Mission should finish cleanly", sim.finished)
        assertNotNull(capturedResult)
        assertTrue(capturedResult!!.victory)
        assertEquals(3, capturedResult!!.starsEarned)
        assertTrue(capturedResult!!.rewardEarned >= mission.rewardEnergy)
    }

    @Test
    fun `simulation spawns boss triggers phase2 and completes on defeat`() {
        val sound = SoundEngine().apply { enabled = false }
        val mission = GameData.missionById("bw_3")
        val world = GameData.worldById(WorldId.BLUE_WORLD.id)
        val ship = GameData.shipById(ShipId.AEGIS.id)
        val stats = GameRules.computeEffectiveStats(ship, UpgradeLevels())

        var capturedResult: MissionResult? = null
        val sim = GameSimulation(
            mission = mission,
            world = world,
            ship = ship,
            upgrades = UpgradeLevels(),
            stats = stats,
            highScore = 0,
            sound = sound,
            onFinishMission = { capturedResult = it },
        )
        sim.updateViewport(1280f, 720f, 96f, 620f)

        // Clear regular waves until boss spawns
        var steps = 0
        while (sim.boss == null && !sim.finished && steps < 3000) {
            sim.enemies.forEach { it.hp = 0 }
            sim.step(0.05f, paused = false)
            steps++
        }

        val boss = sim.boss
        assertNotNull("Boss must spawn after wave 3", boss)
        assertFalse(boss!!.phase2)

        // Trigger phase 2 at 50% HP
        boss.hp = boss.maxHp / 2
        sim.step(0.05f, paused = false)
        assertTrue("Boss should enter phase 2 below 50% HP", boss.phase2)

        // Defeat boss
        boss.hp = 0
        sim.step(0.05f, paused = false)
        assertTrue(sim.finished)
        assertNull(sim.boss)
        assertTrue(capturedResult!!.victory)
    }

    @Test
    fun `moving joystick left turns ship backward to shoot enemies behind and right turns forward`() {
        val sound = SoundEngine().apply { enabled = false }
        val sim = GameSimulation(
            mission = GameData.MISSIONS.first(),
            world = GameData.WORLDS.first(),
            ship = GameData.SHIPS.first(),
            upgrades = UpgradeLevels(),
            stats = GameRules.computeEffectiveStats(GameData.SHIPS.first(), UpgradeLevels()),
            highScore = 0,
            sound = sound,
            onFinishMission = {},
        )
        sim.updateViewport(760f, 1520f, 220f, 1280f)
        sim.playerX = 400f

        // Pull joystick left -> faces backward (-1) and fires bullets toward left (vx < 0)
        sim.joyDx = -1f
        sim.step(0.1f, paused = false)
        assertTrue(sim.playerX < 400f)
        assertEquals(-1, sim.playerFacing)
        assertTrue(sim.bullets.any { it.fromPlayer && it.vx < 0f })

        // Release joystick -> keeps facing backward while hovering
        sim.joyDx = 0f
        sim.step(0.05f, paused = false)
        assertEquals(-1, sim.playerFacing)

        // Push joystick right -> faces forward (+1) and fires bullets toward right (vx > 0)
        sim.bullets.clear()
        sim.joyDx = 1f
        sim.step(0.25f, paused = false)
        assertEquals(1, sim.playerFacing)
        assertTrue(sim.bullets.any { it.fromPlayer && it.vx > 0f })

        // Explicit flip button also toggles facing immediately
        sim.joyDx = 0f
        sim.flipQueued = true
        sim.step(0.05f, paused = false)
        assertEquals(-1, sim.playerFacing)
    }

    @Test
    fun `control scheme defaults to tactical dpad and exposes three mobile formats`() {
        val initial = PlayerSaveData()
        assertEquals(ControlScheme.DPAD, initial.controlScheme)
        assertEquals(listOf(ControlScheme.DPAD, ControlScheme.JOYSTICK, ControlScheme.TOUCH_DRAG), ControlScheme.entries)
    }
}
