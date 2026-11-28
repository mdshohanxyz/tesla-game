package com.teslaflyingsim.app.engine

import com.teslaflyingsim.app.model.ActiveMissionState
import com.teslaflyingsim.app.model.CameraMode
import com.teslaflyingsim.app.model.DriveAssistMode
import com.teslaflyingsim.app.model.GameMode
import com.teslaflyingsim.app.model.GameSettings
import com.teslaflyingsim.app.model.GearMode
import com.teslaflyingsim.app.model.VehicleInputs
import com.teslaflyingsim.app.model.VehicleTelemetry
import com.teslaflyingsim.app.model.WORLD_HALF_SIZE
import com.teslaflyingsim.app.model.WORLD_LOCATIONS
import com.teslaflyingsim.app.model.createMissionForMode
import com.teslaflyingsim.app.model.getTerrainHeight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

data class BuildingCollider(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val maxY: Float,
)

data class RooftopPad(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val y: Float,
)

data class ChargerZone(
    val x: Float,
    val z: Float,
    val radius: Float = 16f,
)

class SimulatorPhysicsEngine {
    // Vehicle spatial state
    var posX = 4.5f
    var posY = 0f
    var posZ = 45f
    var headingRad = 0f
    var forwardSpeed = 0f
    var verticalSpeed = 0f
    var steerAngle = 0f
    var pitchRad = 0f
    var rollRad = 0f
    var wheelSpinRad = 0f

    var isFlying = false
    var wingDeploy = 0f
    var gear = GearMode.D
    var driveMode = DriveAssistMode.MANUAL
    var engineOn = true
    var headlightsOn = true
    var wipersOn = false
    var seatbeltOn = true
    var leftIndicator = false
    var rightIndicator = false
    var hazardsOn = false
    var hornActive = false
    var batteryPct = 96f
    var cameraMode = CameraMode.REAR_CHASE

    var elapsedTime = 0f
    var statusBanner: String? = null
    private var bannerTimer = 0f

    var inputs = VehicleInputs()
    var settings = GameSettings()
    var activeMission: ActiveMissionState? = null

    val colliders = mutableListOf<BuildingCollider>()
    val rooftopPads = mutableListOf<RooftopPad>()
    val chargerZones = mutableListOf<ChargerZone>()

    var onChime: ((Boolean) -> Unit)? = null

    init {
        buildWorldCollidersAndZones()
    }

    private fun buildWorldCollidersAndZones() {
        colliders.clear()
        rooftopPads.clear()
        chargerZones.clear()

        // Downtown & district skyscraper/building colliders matching visual landmarks
        val buildings = listOf(
            BuildingCollider(-95f, -55f, -100f, -60f, 52f),
            BuildingCollider(55f, 95f, -100f, -60f, 64f),
            BuildingCollider(-95f, -55f, 70f, 110f, 44f),
            BuildingCollider(55f, 95f, 70f, 110f, 56f),
            BuildingCollider(100f, 134f, -72f, -38f, 14f), // Supercar Store
            BuildingCollider(215f, 255f, 5f, 45f, 48f),    // Apartment Area
            BuildingCollider(412f, 448f, 342f, 378f, 12f), // Luxury Villa
            BuildingCollider(526f, 554f, -534f, -506f, 38f), // Rocket Pad tower
        )
        colliders.addAll(buildings)

        // Rooftop landing pads above key buildings
        rooftopPads.add(RooftopPad(-95f, -55f, -100f, -60f, 52f))
        rooftopPads.add(RooftopPad(55f, 95f, -100f, -60f, 64f))
        rooftopPads.add(RooftopPad(100f, 134f, -72f, -38f, 14f))
        rooftopPads.add(RooftopPad(215f, 255f, 5f, 45f, 48f))

        // EV Supercharger zones
        WORLD_LOCATIONS.filter { it.hasCharger }.forEach { loc ->
            chargerZones.add(ChargerZone(loc.x, loc.z, 18f))
        }
    }

    fun getSurfaceHeightAt(x: Float, z: Float): Float {
        var h = getTerrainHeight(x, z)
        for (pad in rooftopPads) {
            if (x >= pad.minX && x <= pad.maxX && z >= pad.minZ && z <= pad.maxZ && posY >= pad.y - 2.5f) {
                h = max(h, pad.y)
            }
        }
        return max(-0.5f, h)
    }

    fun showBanner(msg: String, durationSec: Float = 2.6f) {
        statusBanner = msg
        bannerTimer = durationSec
    }

    fun setDriveAssistMode(mode: DriveAssistMode) {
        driveMode = mode
        if (mode == DriveAssistMode.AUTO) {
            engineOn = true
            if (gear == GearMode.P || gear == GearMode.N) gear = GearMode.D
            showBanner("Auto Drive Engaged")
        } else {
            showBanner("Manual Drive Engaged")
        }
        onChime?.invoke(true)
    }

    fun toggleFlightMode(forceFlight: Boolean? = null) {
        val target = forceFlight ?: !isFlying
        if (target == isFlying) return
        if (target) {
            engineOn = true
            isFlying = true
            gear = GearMode.D
            val surface = getSurfaceHeightAt(posX, posZ)
            if (posY <= surface + 0.6f) {
                verticalSpeed = 10.5f
            }
            if (cameraMode == CameraMode.REAR_CHASE) {
                cameraMode = CameraMode.FLIGHT_CHASE
            }
            showBanner("Flight Mode Engaged · Wings Deployed")
            onChime?.invoke(true)
        } else {
            isFlying = false
            if (cameraMode == CameraMode.FLIGHT_CHASE) {
                cameraMode = CameraMode.REAR_CHASE
            }
            showBanner("Driving Mode Engaged")
            onChime?.invoke(false)
        }
    }

    fun triggerTakeoffOrLand() {
        if (!isFlying) {
            toggleFlightMode(true)
        } else {
            verticalSpeed = -12f
            showBanner("Controlled Descent")
        }
    }

    fun teleportToLocation(locationId: String, startFlying: Boolean = false) {
        val loc = WORLD_LOCATIONS.find { it.id == locationId } ?: return
        val ground = getSurfaceHeightAt(loc.x, loc.z)
        posX = loc.x
        posZ = loc.z
        posY = if (startFlying) ground + 35f else ground
        headingRad = loc.headingRad
        forwardSpeed = if (startFlying) 24f else 0f
        verticalSpeed = 0f
        pitchRad = 0f
        rollRad = 0f
        isFlying = startFlying
        wingDeploy = if (startFlying) 1f else 0f
        gear = GearMode.D
        engineOn = true
        driveMode = DriveAssistMode.MANUAL
        cameraMode = if (startFlying) CameraMode.FLIGHT_CHASE else CameraMode.REAR_CHASE
        showBanner("Arrived: ${loc.name}")
    }

    fun startMode(mode: GameMode, autoDrive: Boolean = false) {
        activeMission = createMissionForMode(mode)
        when (mode) {
            GameMode.FREE_FLIGHT -> teleportToLocation("driving_city_station", true)
            GameMode.AIRPORT_LANDING -> {
                val base = getSurfaceHeightAt(-110f, -560f)
                posX = -110f
                posY = base + 85f
                posZ = -560f
                headingRad = (PI / 2).toFloat()
                forwardSpeed = 38f
                verticalSpeed = 0f
                isFlying = true
                wingDeploy = 1f
                gear = GearMode.D
                engineOn = true
                cameraMode = CameraMode.FLIGHT_CHASE
            }
            GameMode.RACING -> {
                teleportToLocation("racing_track", false)
                posX = -515f
                posZ = 220f
                headingRad = 0f
            }
            GameMode.PARKING -> teleportToLocation("parking_area", false)
            GameMode.DRIVING_SCHOOL -> teleportToLocation("driving_school", false)
            GameMode.FLYING_MISSION -> teleportToLocation("driving_city_station", true)
            GameMode.EXPLORATION -> teleportToLocation("ocean_park", true)
            else -> teleportToLocation("driving_city_station", false)
        }
        setDriveAssistMode(if (autoDrive) DriveAssistMode.AUTO else DriveAssistMode.MANUAL)
    }

    fun restartCurrentSession() {
        val currentMode = activeMission?.mode ?: GameMode.FREE_DRIVE
        startMode(currentMode, driveMode == DriveAssistMode.AUTO)
        batteryPct = 96f
        showBanner("Session Restarted")
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        elapsedTime += dt

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) statusBanner = null
        }

        if (inputs.brake > 0.1f && driveMode == DriveAssistMode.AUTO) {
            driveMode = DriveAssistMode.MANUAL
        }

        wingDeploy = damp(wingDeploy, if (isFlying) 1f else 0f, 4.5f, dt)

        var rawSteer = inputs.steer
        if (driveMode == DriveAssistMode.AUTO && abs(rawSteer) < 0.05f) {
            val edgeDist = hypot(posX.toDouble(), posZ.toDouble()).toFloat()
            if (edgeDist > WORLD_HALF_SIZE - 180f) {
                rawSteer = 0.65f
            }
        }
        val targetSteer = (rawSteer * settings.steeringSensitivity).coerceIn(-1f, 1f)
        steerAngle = damp(steerAngle, targetSteer, 9f, dt)

        val surfaceY = getSurfaceHeightAt(posX, posZ)
        val altitude = max(0f, posY - surfaceY)
        val canPower = engineOn && batteryPct > 0.5f

        val effectiveThrottle =
            if (driveMode == DriveAssistMode.AUTO && canPower && (isFlying || gear == GearMode.D)) {
                max(inputs.throttle, 0.72f)
            } else {
                inputs.throttle
            }

        if (isFlying) {
            val maxFlight = if (inputs.boost) 92f else 66f
            if (canPower) {
                when {
                    effectiveThrottle > 0.01f -> forwardSpeed += effectiveThrottle * 38f * dt
                    inputs.brake > 0.01f -> forwardSpeed -= inputs.brake * 28f * dt
                    else -> forwardSpeed = damp(forwardSpeed, 0f, 0.55f, dt)
                }
            } else {
                forwardSpeed = damp(forwardSpeed, 0f, 0.8f, dt)
            }
            forwardSpeed = forwardSpeed.coerceIn(-18f, maxFlight)

            if (canPower) {
                when {
                    inputs.ascend > 0.05f || inputs.descend > 0.05f -> {
                        val targetV = (inputs.ascend - inputs.descend) * 20f
                        verticalSpeed = damp(verticalSpeed, targetV, 5f, dt)
                    }
                    effectiveThrottle > 0.05f -> {
                        // Gas pressure lifts and thrusts the flying car smoothly
                        verticalSpeed = damp(verticalSpeed, effectiveThrottle * 7.5f, 3.2f, dt)
                    }
                    !settings.autoHoverAssist -> {
                        verticalSpeed = damp(verticalSpeed, -3.5f, 2.5f, dt)
                    }
                    else -> {
                        verticalSpeed = damp(verticalSpeed, 0f, 4.5f, dt)
                    }
                }
            } else {
                verticalSpeed = damp(verticalSpeed, -6f, 3f, dt)
            }

            headingRad += -steerAngle * 1.45f * dt
            rollRad = damp(rollRad, -steerAngle * 0.42f, 5.5f, dt)
            val targetPitch = (verticalSpeed * 0.025f).coerceIn(-0.35f, 0.35f) -
                effectiveThrottle * 0.09f + inputs.brake * 0.08f
            pitchRad = damp(pitchRad, targetPitch, 5.5f, dt)

            val sinH = sin(headingRad)
            val cosH = cos(headingRad)
            posX += -sinH * forwardSpeed * dt
            posZ += -cosH * forwardSpeed * dt
            posY = min(420f, posY + verticalSpeed * dt)

            val newSurface = getSurfaceHeightAt(posX, posZ)
            if (posY <= newSurface + 0.08f) {
                val impact = abs(verticalSpeed)
                posY = newSurface
                verticalSpeed = 0f
                if (inputs.descend > 0.1f) {
                    isFlying = false
                    if (cameraMode == CameraMode.FLIGHT_CHASE) cameraMode = CameraMode.REAR_CHASE
                    showBanner(if (impact < 8f) "Smooth Touchdown · Driving Mode" else "Firm Landing · Driving Mode")
                    onChime?.invoke(false)
                }
            }
        } else {
            val grounded = altitude < 0.45f
            if (grounded) {
                posY = surfaceY
                verticalSpeed = 0f

                if (!canPower || gear == GearMode.P || gear == GearMode.N) {
                    val drag = if (gear == GearMode.P) 7.5f else 1.1f
                    forwardSpeed = damp(forwardSpeed, 0f, drag + inputs.brake * 6f, dt)
                } else if (gear == GearMode.D) {
                    val maxDrive = if (inputs.boost) 68f else 52f
                    if (effectiveThrottle > 0f) {
                        forwardSpeed += effectiveThrottle * 36f * dt
                    }
                    if (inputs.brake > 0f) {
                        if (forwardSpeed > 0.5f) {
                            forwardSpeed = max(0f, forwardSpeed - inputs.brake * 40f * dt)
                        } else {
                            forwardSpeed = max(-14f, forwardSpeed - inputs.brake * 12f * dt)
                        }
                    }
                    if (effectiveThrottle == 0f && inputs.brake == 0f) {
                        forwardSpeed = damp(forwardSpeed, 0f, 1.15f, dt)
                    }
                    forwardSpeed = forwardSpeed.coerceIn(-16f, maxDrive)
                } else if (gear == GearMode.R) {
                    when {
                        inputs.throttle > 0f -> forwardSpeed -= inputs.throttle * 20f * dt
                        inputs.brake > 0f -> forwardSpeed = damp(forwardSpeed, 0f, 7f, dt)
                        else -> forwardSpeed = damp(forwardSpeed, 0f, 1.5f, dt)
                    }
                    forwardSpeed = forwardSpeed.coerceIn(-22f, 0f)
                }

                val speedNorm = min(1f, abs(forwardSpeed) / 14f)
                val turnSign = if (forwardSpeed >= -0.2f) 1f else -1f
                val turnSpeed = 2.15f * speedNorm * (1f - min(0.45f, abs(forwardSpeed) / 95f))
                headingRad -= steerAngle * turnSpeed * turnSign * dt

                pitchRad = damp(pitchRad, (inputs.brake - effectiveThrottle) * 0.035f, 8f, dt)
                rollRad = damp(rollRad, steerAngle * speedNorm * 0.045f, 8f, dt)
            } else {
                verticalSpeed -= 18f * dt
                posY += verticalSpeed * dt
                val landingY = getSurfaceHeightAt(posX, posZ)
                if (posY <= landingY) {
                    posY = landingY
                    verticalSpeed = 0f
                }
            }

            val sinH = sin(headingRad)
            val cosH = cos(headingRad)
            posX += -sinH * forwardSpeed * dt
            posZ += -cosH * forwardSpeed * dt

            val nextGround = getSurfaceHeightAt(posX, posZ)
            if (posY <= nextGround + 0.35f && verticalSpeed <= 0f) {
                posY = nextGround
            }
        }

        // World perimeter bounce
        val limit = WORLD_HALF_SIZE - 40f
        if (abs(posX) > limit) {
            posX = sign(posX) * limit
            forwardSpeed *= 0.4f
            showBanner("World Boundary Reached")
        }
        if (abs(posZ) > limit) {
            posZ = sign(posZ) * limit
            forwardSpeed *= 0.4f
            showBanner("World Boundary Reached")
        }

        // Building AABB push-out
        val carRadius = 2.1f
        for (col in colliders) {
            if (posY >= col.maxY - 0.3f) continue
            if (posX + carRadius > col.minX &&
                posX - carRadius < col.maxX &&
                posZ + carRadius > col.minZ &&
                posZ - carRadius < col.maxZ
            ) {
                val dxL = abs(posX + carRadius - col.minX)
                val dxR = abs(col.maxX - (posX - carRadius))
                val dzF = abs(posZ + carRadius - col.minZ)
                val dzB = abs(col.maxZ - (posZ - carRadius))
                val minPen = min(min(dxL, dxR), min(dzF, dzB))
                when (minPen) {
                    dxL -> posX = col.minX - carRadius
                    dxR -> posX = col.maxX + carRadius
                    dzF -> posZ = col.minZ - carRadius
                    else -> posZ = col.maxZ + carRadius
                }
                forwardSpeed *= 0.35f
            }
        }

        // Battery drain & EV Supercharger charging
        var charging = false
        for (cz in chargerZones) {
            if (hypot((posX - cz.x).toDouble(), (posZ - cz.z).toDouble()) < cz.radius && altitude < 3f) {
                charging = true
                batteryPct = min(100f, batteryPct + 14f * dt)
                break
            }
        }
        if (!charging && engineOn) {
            val drain = if (isFlying) 0.08f + abs(forwardSpeed) * 0.004f else abs(forwardSpeed) * 0.002f
            batteryPct = max(0f, batteryPct - drain * dt)
        }

        if (!isFlying) {
            wheelSpinRad -= (forwardSpeed * dt) / 0.36f
        }

        updateMissionProgress(dt)
    }

    private fun updateMissionProgress(dt: Float) {
        val m = activeMission ?: return
        if (m.completed || m.checkpoints.isEmpty()) return
        val cp = m.checkpoints.getOrNull(m.currentIndex) ?: return

        val cpGround = getTerrainHeight(cp.x, cp.z)
        val targetY = if (cp.isAerial) cp.y else cpGround + 2.5f
        val dist = hypot(
            hypot((posX - cp.x).toDouble(), (posZ - cp.z).toDouble()),
            (if (cp.isAerial) posY - targetY else (posY - cpGround) * 0.4f).toDouble(),
        ).toFloat()

        var nextIdx = m.currentIndex
        var completed = m.completed
        var score = m.score
        if (dist <= cp.radius) {
            score += 250
            nextIdx += 1
            onChime?.invoke(true)
            if (nextIdx >= m.checkpoints.size) {
                completed = true
                showBanner("Mission Complete! ${m.title}", 4f)
            } else {
                showBanner("Checkpoint Cleared · Next: ${m.checkpoints[nextIdx].label}")
            }
        }

        activeMission = m.copy(
            elapsedSec = m.elapsedSec + dt,
            currentIndex = nextIdx,
            completed = completed,
            score = score,
        )
    }

    fun activeThrottleLevel(): Float {
        val canPower = engineOn && batteryPct > 0.5f
        if (!canPower) return 0f
        return if (driveMode == DriveAssistMode.AUTO && (isFlying || gear == GearMode.D)) {
            max(inputs.throttle, 0.72f)
        } else {
            inputs.throttle
        }
    }

    fun isBraking(): Boolean = inputs.brake > 0.1f

    fun isReversing(): Boolean = gear == GearMode.R || forwardSpeed < -0.5f

    fun snapshotTelemetry(fps: Int): VehicleTelemetry {
        val surface = getSurfaceHeightAt(posX, posZ)
        val altitude = max(0f, posY - surface)
        var charging = false
        for (cz in chargerZones) {
            if (hypot((posX - cz.x).toDouble(), (posZ - cz.z).toDouble()) < cz.radius && altitude < 3f) {
                charging = true
                break
            }
        }
        val nearest = findNearestLocationName()
        val headingDeg = (((-Math.toDegrees(headingRad.toDouble()).toInt()) % 360) + 360) % 360

        return VehicleTelemetry(
            speedKmh = hypot(forwardSpeed.toDouble(), verticalSpeed.toDouble()).times(3.6).toInt(),
            altitudeM = altitude.toInt(),
            batteryPct = batteryPct.toInt(),
            gear = gear,
            driveMode = driveMode,
            isFlying = isFlying,
            wingDeploy = wingDeploy,
            engineOn = engineOn,
            headlightsOn = headlightsOn,
            wipersOn = wipersOn,
            seatbeltOn = seatbeltOn,
            leftIndicator = leftIndicator,
            rightIndicator = rightIndicator,
            hazardsOn = hazardsOn,
            hornActive = hornActive,
            steerAngle = steerAngle,
            pitchDeg = Math.toDegrees(pitchRad.toDouble()).toInt(),
            rollDeg = Math.toDegrees(rollRad.toDouble()).toInt(),
            headingDeg = headingDeg,
            posX = posX,
            posY = posY,
            posZ = posZ,
            grounded = altitude < 0.6f,
            nearestLocation = nearest,
            chargingActive = charging,
            statusBanner = statusBanner,
            cameraMode = cameraMode,
            fps = fps,
        )
    }

    fun findNearestLocationName(): String {
        var best = "Open World"
        var bestDist = Float.MAX_VALUE
        for (loc in WORLD_LOCATIONS) {
            val d = hypot((posX - loc.x).toDouble(), (posZ - loc.z).toDouble()).toFloat()
            if (d < bestDist) {
                bestDist = d
                best = loc.name
            }
        }
        return if (bestDist < 140f) best else "Near $best"
    }

    private fun damp(current: Float, target: Float, lambda: Float, dt: Float): Float {
        val factor = 1f - exp((-lambda * dt).toDouble()).toFloat()
        return current + (target - current) * factor
    }
}
