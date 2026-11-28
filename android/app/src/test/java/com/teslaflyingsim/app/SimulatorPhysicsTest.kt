package com.teslaflyingsim.app

import com.teslaflyingsim.app.engine.SimulatorPhysicsEngine
import com.teslaflyingsim.app.model.CameraMode
import com.teslaflyingsim.app.model.DriveAssistMode
import com.teslaflyingsim.app.model.GameMode
import com.teslaflyingsim.app.model.GearMode
import com.teslaflyingsim.app.model.VehicleInputs
import com.teslaflyingsim.app.model.WORLD_HALF_SIZE
import com.teslaflyingsim.app.model.WORLD_LOCATIONS
import com.teslaflyingsim.app.model.getTerrainHeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SimulatorPhysicsTest {

    @Test
    fun all21WorldLocationsExistAndTeleportCleanly() {
        assertEquals(21, WORLD_LOCATIONS.size)
        val uniqueIds = WORLD_LOCATIONS.map { it.id }.toSet()
        assertEquals(21, uniqueIds.size)
        assertEquals((1..21).toList(), WORLD_LOCATIONS.map { it.index })

        val engine = SimulatorPhysicsEngine()
        for (loc in WORLD_LOCATIONS) {
            engine.teleportToLocation(loc.id, startFlying = false)
            assertEquals(loc.x, engine.posX, 0.01f)
            assertEquals(loc.z, engine.posZ, 0.01f)
            assertFalse(engine.isFlying)

            engine.teleportToLocation(loc.id, startFlying = true)
            assertTrue(engine.isFlying)
            assertTrue(engine.posY >= getTerrainHeight(loc.x, loc.z) + 30f)
        }
    }

    @Test
    fun all9GameModesInitializeWithoutError() {
        val engine = SimulatorPhysicsEngine()
        assertEquals(9, GameMode.entries.size)
        for (mode in GameMode.entries) {
            engine.startMode(mode, autoDrive = false)
            assertEquals(mode, engine.activeMission?.mode)
            engine.step(1f / 60f)
        }
    }

    @Test
    fun drivingAccelerationBrakingAndSteeringRespondCorrectly() {
        val engine = SimulatorPhysicsEngine()
        val startZ = engine.posZ
        val startHeading = engine.headingRad

        // Accelerate & steer right
        engine.inputs = VehicleInputs(throttle = 1f, steer = 0.8f)
        repeat(60) { engine.step(1f / 60f) }

        assertTrue("Car should accelerate forward", engine.forwardSpeed > 10f)
        assertTrue("Car should move forward", engine.posZ < startZ)
        assertTrue("Steer angle should change heading", abs(engine.headingRad - startHeading) > 0.1f)
        assertTrue("Road throttle should enable rear smoke particles", engine.activeThrottleLevel() > 0.9f)

        // Apply brakes
        val peakSpeed = engine.forwardSpeed
        engine.inputs = VehicleInputs(brake = 1f)
        assertTrue("Braking should illuminate rear tail lights", engine.isBraking())
        repeat(40) { engine.step(1f / 60f) }
        assertTrue("Braking should slow vehicle", engine.forwardSpeed < peakSpeed)
    }

    @Test
    fun reverseAndParkingAndNeutralBehaveCorrectly() {
        val engine = SimulatorPhysicsEngine()

        // Reverse gear illuminates rear lights and moves backward
        engine.gear = GearMode.R
        engine.inputs = VehicleInputs(throttle = 1f)
        repeat(35) { engine.step(1f / 60f) }
        assertTrue("Reverse gear should report reversing state", engine.isReversing())
        assertTrue("Reverse gear should yield negative forwardSpeed", engine.forwardSpeed < -1f)

        // Park holds vehicle stopped
        engine.forwardSpeed = 0f
        engine.gear = GearMode.P
        engine.inputs = VehicleInputs(throttle = 1f)
        repeat(30) { engine.step(1f / 60f) }
        assertEquals(0f, engine.forwardSpeed, 0.01f)
    }

    @Test
    fun flightToggleClimbAeroThrottleAndLandingWork() {
        val engine = SimulatorPhysicsEngine()
        engine.toggleFlightMode(true)
        assertTrue(engine.isFlying)

        // Climb using throttle + ascend
        engine.inputs = VehicleInputs(throttle = 1f, ascend = 1f)
        repeat(120) { engine.step(1f / 60f) }
        assertTrue("Altitude should increase in flight", engine.posY > 15f)
        assertTrue("Wings should deploy in flight", engine.wingDeploy > 0.9f)

        // Descend back to ground to auto-transition to driving mode
        engine.inputs = VehicleInputs(descend = 1f)
        repeat(240) { engine.step(1f / 60f) }
        assertFalse("Descending to surface should land into driving mode", engine.isFlying)
    }

    @Test
    fun autoDriveEngagesCruiseAndYieldsToBrake() {
        val engine = SimulatorPhysicsEngine()
        engine.setDriveAssistMode(DriveAssistMode.AUTO)
        repeat(45) { engine.step(1f / 60f) }
        assertTrue("Auto drive should accelerate without gas pedal", engine.forwardSpeed > 8f)

        engine.inputs = VehicleInputs(brake = 1f)
        engine.step(1f / 60f)
        assertEquals("Braking should disengage Auto Drive to Manual", DriveAssistMode.MANUAL, engine.driveMode)
    }

    @Test
    fun superchargerWorldBoundsAndRestartWork() {
        val engine = SimulatorPhysicsEngine()
        engine.teleportToLocation("driving_city_station", startFlying = false)
        engine.batteryPct = 40f
        repeat(60) { engine.step(1f / 60f) }
        assertTrue("EV Supercharger should recharge battery", engine.batteryPct > 45f)

        // World perimeter clamping
        engine.posX = WORLD_HALF_SIZE + 100f
        engine.step(1f / 60f)
        assertTrue("Vehicle stays within world perimeter", engine.posX < WORLD_HALF_SIZE)

        // Restart resets battery & position
        engine.restartCurrentSession()
        assertEquals(96f, engine.batteryPct, 0.01f)
    }

    @Test
    fun headlightsAndCameraModesCycleCleanly() {
        val engine = SimulatorPhysicsEngine()
        assertTrue(engine.headlightsOn)
        engine.headlightsOn = false
        assertFalse(engine.headlightsOn)

        var mode = CameraMode.REAR_CHASE
        repeat(CameraMode.entries.size) {
            mode = mode.next()
        }
        assertEquals(CameraMode.REAR_CHASE, mode)
    }

    @Test
    fun mountainTerrainHasElevationWhileCityRemainsFlat() {
        assertEquals(0f, getTerrainHeight(4.5f, 45f), 0.01f)
        assertTrue(getTerrainHeight(680f, -480f) > 15f)
    }
}
