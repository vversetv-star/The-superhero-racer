package com.example

import com.example.game.audio.SoundEngine
import com.example.game.engine.GameSimulation
import com.example.game.model.ElementPower
import com.example.game.model.GameCatalog
import com.example.game.model.RealmType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameStabilityTest {

    @Test
    fun simulationRunsAllRealmsPowersBossAndVehiclesWithoutCrash() {
        val sound = SoundEngine()
        sound.enabled = false
        var lastHudTitle = ""
        val sim = GameSimulation(
            sound = sound,
            onMissionReward = { _, _, _ -> },
            onHudUpdate = { lastHudTitle = it.activeMissionTitle },
        )

        // Exercise all 8 elemental powers & double-jump & combat
        for (el in ElementPower.entries) {
            sim.selectElement(el)
            sim.energy = sim.maxEnergy
            sim.triggerEnergyBlast()
            sim.step(0.016f)
        }
        sim.triggerJump()
        sim.step(0.05f)
        sim.triggerJump() // Double-jump
        assertEquals(0, sim.jumpsRemaining)
        sim.step(0.05f)
        sim.energy = sim.maxEnergy
        sim.triggerEnergyWave()
        sim.triggerAttack()

        // Exercise all 3 realms
        for (realm in RealmType.entries) {
            sim.travelToRealm(realm)
            sim.step(0.016f)
            assertEquals(realm, sim.activeRealm)
        }

        // Exercise Shadow Warrior boss mission & combat
        val bossMission = GameCatalog.missions.first { it.hasBoss }
        sim.startMission(bossMission)
        sim.step(0.016f)
        assertTrue(sim.enemies.any { it.isBoss && it.alive })
        assertNotNull(sim.currentMissionTarget())
        for (i in 0 until 15) {
            sim.energy = sim.maxEnergy
            sim.triggerEnergyWave()
            sim.triggerEnergyBlast()
            sim.step(0.05f)
        }

        // Exercise vehicle spawning, driving, cockpit camera & exit
        sim.spawnSelectedVehicleNearPlayer("apex_gt")
        assertTrue(sim.inVehicle)
        sim.input.accel = true
        sim.toggleCameraMode()
        assertTrue(sim.cockpitCamera)
        for (i in 0 until 10) sim.step(0.03f)
        sim.input.accel = false
        sim.toggleEnterExitVehicle()
        assertTrue(!sim.inVehicle)
        assertTrue(lastHudTitle.isNotEmpty())
    }

    @Test
    fun soundEngineHandlesConcurrentSfxWithoutCrash() {
        val sound = SoundEngine()
        val threads = (0 until 4).map { t ->
            Thread {
                repeat(200) { i ->
                    when ((i + t) % 5) {
                        0 -> sound.playEnergyBlast()
                        1 -> sound.playJump()
                        2 -> sound.playEnergyWave()
                        3 -> sound.playUiClick()
                        else -> sound.playCollision()
                    }
                }
            }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join() }
        sound.pause()
        sound.stop()
    }
}
