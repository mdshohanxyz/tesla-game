package com.teslaflyingsim.app.gl

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import com.teslaflyingsim.app.audio.SoundSynthesizer
import com.teslaflyingsim.app.engine.SimulatorPhysicsEngine
import com.teslaflyingsim.app.model.ActiveMissionState
import com.teslaflyingsim.app.model.CameraMode
import com.teslaflyingsim.app.model.CarCustomization
import com.teslaflyingsim.app.model.FlightKitStyle
import com.teslaflyingsim.app.model.GameScreen
import com.teslaflyingsim.app.model.GameSettings
import com.teslaflyingsim.app.model.SpoilerStyle
import com.teslaflyingsim.app.model.TimeOfDayMode
import com.teslaflyingsim.app.model.VehicleTelemetry
import com.teslaflyingsim.app.model.WeatherType
import com.teslaflyingsim.app.platform.DeviceRenderProfile
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private data class SmokeParticle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 1f,
    var startSize: Float = 0.25f,
    var endSize: Float = 1.4f,
    var r: Float = 0.94f,
    var g: Float = 0.96f,
    var b: Float = 0.99f,
)

private data class RainStreak(
    var x: Float,
    var y: Float,
    var z: Float,
    var speed: Float,
)

class TeslaWorldRenderer(
    val engine: SimulatorPhysicsEngine,
    val engineLock: Any,
    private val soundSynth: SoundSynthesizer,
    private val onTelemetry: (VehicleTelemetry, ActiveMissionState?) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var currentScreen: GameScreen = GameScreen.MENU
    @Volatile var customization: CarCustomization = CarCustomization()
    @Volatile var settings: GameSettings = GameSettings()
    @Volatile var renderProfile: DeviceRenderProfile? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private var program = 0
    private var aPosLoc = 0
    private var aNormalLoc = 1
    private var aColorLoc = 2

    private var uMvpLoc = -1
    private var uModelLoc = -1
    private var uCameraPosLoc = -1
    private var uSunDirLoc = -1
    private var uSunColorLoc = -1
    private var uAmbientColorLoc = -1
    private var uFogColorLoc = -1
    private var uFogDensityLoc = -1
    private var uTintColorLoc = -1
    private var uEmissiveLoc = -1
    private var uClearcoatLoc = -1

    private lateinit var terrainMesh: GlMesh
    private lateinit var landmarksMesh: GlMesh
    private lateinit var bodyMesh: GlMesh
    private lateinit var glassMesh: GlMesh
    private lateinit var interiorMesh: GlMesh
    private lateinit var headlightMesh: GlMesh
    private lateinit var taillightMesh: GlMesh
    private lateinit var wheelMesh: GlMesh
    private lateinit var leftWingMesh: GlMesh
    private lateinit var rightWingMesh: GlMesh
    private lateinit var unitBoxMesh: GlMesh

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var surfaceWidth = 1280
    private var surfaceHeight = 720

    private var lastNanoTime = System.nanoTime()
    private var showcaseAngle = 0.65f
    private var fpsFrameCount = 0
    private var fpsTimer = 0f
    private var measuredFps = 60
    private var lastUiPushMs = 0L

    private val particles = Array(80) { SmokeParticle() }
    private var nextParticleIndex = 0
    private var particleEmitAccum = 0f

    private val rainDrops = Array(96) {
        RainStreak(
            x = (Random.nextFloat() - 0.5f) * 60f,
            y = Random.nextFloat() * 28f,
            z = (Random.nextFloat() - 0.5f) * 60f,
            speed = 26f + Random.nextFloat() * 14f,
        )
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        program = buildShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpLoc = GLES30.glGetUniformLocation(program, "uMvpMatrix")
        uModelLoc = GLES30.glGetUniformLocation(program, "uModelMatrix")
        uCameraPosLoc = GLES30.glGetUniformLocation(program, "uCameraPos")
        uSunDirLoc = GLES30.glGetUniformLocation(program, "uSunDir")
        uSunColorLoc = GLES30.glGetUniformLocation(program, "uSunColor")
        uAmbientColorLoc = GLES30.glGetUniformLocation(program, "uAmbientColor")
        uFogColorLoc = GLES30.glGetUniformLocation(program, "uFogColor")
        uFogDensityLoc = GLES30.glGetUniformLocation(program, "uFogDensity")
        uTintColorLoc = GLES30.glGetUniformLocation(program, "uTintColor")
        uEmissiveLoc = GLES30.glGetUniformLocation(program, "uEmissive")
        uClearcoatLoc = GLES30.glGetUniformLocation(program, "uClearcoat")

        terrainMesh = MeshBuilder.buildOpenWorldTerrain().apply { uploadToGpu() }
        landmarksMesh = MeshBuilder.buildCityAndLandmarks().apply { uploadToGpu() }
        bodyMesh = MeshBuilder.buildTeslaBodyShell().apply { uploadToGpu() }
        glassMesh = MeshBuilder.buildTeslaWhiteGlassCanopy().apply { uploadToGpu() }
        interiorMesh = MeshBuilder.buildTeslaInteriorTrim().apply { uploadToGpu() }
        headlightMesh = MeshBuilder.buildTeslaFrontHeadlights().apply { uploadToGpu() }
        taillightMesh = MeshBuilder.buildTeslaRearTaillights().apply { uploadToGpu() }
        wheelMesh = MeshBuilder.buildWheelMesh().apply { uploadToGpu() }
        leftWingMesh = MeshBuilder.buildWingMesh(-1f).apply { uploadToGpu() }
        rightWingMesh = MeshBuilder.buildWingMesh(1f).apply { uploadToGpu() }
        unitBoxMesh = MeshBuilder.buildUnitBox().apply { uploadToGpu() }

        lastNanoTime = System.nanoTime()
    }

    @Volatile private var mirrorNormLeft = 0.40f
    @Volatile private var mirrorNormTop = 0.028f
    @Volatile private var mirrorNormWidth = 0.20f
    @Volatile private var mirrorNormHeight = 0.12f

    fun setMirrorNormalizedRect(left: Float, top: Float, width: Float, height: Float) {
        if (width <= 0.02f || height <= 0.02f) return
        mirrorNormLeft = left.coerceIn(0f, 0.9f)
        mirrorNormTop = top.coerceIn(0f, 0.9f)
        mirrorNormWidth = width.coerceIn(0.05f, 0.5f)
        mirrorNormHeight = height.coerceIn(0.04f, 0.4f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = max(1, width)
        surfaceHeight = max(1, height)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = ((now - lastNanoTime) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastNanoTime = now

        fpsFrameCount++
        fpsTimer += rawDt
        if (fpsTimer >= 0.5f) {
            measuredFps = (fpsFrameCount / fpsTimer).toInt().coerceIn(1, 120)
            fpsFrameCount = 0
            fpsTimer = 0f
        }

        val screen = currentScreen
        val cust = customization
        val cfg = settings
        val profile = renderProfile

        val telemetry: VehicleTelemetry
        val missionSnapshot: ActiveMissionState?
        val brakingNow: Boolean
        val reversingNow: Boolean
        val throttleNow: Float
        val posX: Float
        val posY: Float
        val posZ: Float
        val headingRad: Float
        val pitchRad: Float
        val rollRad: Float
        val steerAngle: Float
        val wheelSpinRad: Float
        val wingDeploy: Float
        val isFlying: Boolean
        val headlightsOn: Boolean
        val leftInd: Boolean
        val rightInd: Boolean
        val hazardsOn: Boolean
        val elapsed: Float
        val camMode: CameraMode

        synchronized(engineLock) {
            engine.settings = cfg
            if (screen == GameScreen.PLAYING) {
                engine.step(rawDt)
            } else {
                showcaseAngle += rawDt * 0.42f
                engine.elapsedTime += rawDt
            }
            telemetry = engine.snapshotTelemetry(measuredFps)
            missionSnapshot = engine.activeMission
            brakingNow = engine.isBraking()
            reversingNow = engine.isReversing()
            throttleNow = engine.activeThrottleLevel()
            posX = engine.posX
            posY = engine.posY
            posZ = engine.posZ
            headingRad = engine.headingRad
            pitchRad = engine.pitchRad
            rollRad = engine.rollRad
            steerAngle = engine.steerAngle
            wheelSpinRad = engine.wheelSpinRad
            wingDeploy = engine.wingDeploy
            isFlying = engine.isFlying
            headlightsOn = engine.headlightsOn
            leftInd = engine.leftIndicator
            rightInd = engine.rightIndicator
            hazardsOn = engine.hazardsOn
            elapsed = engine.elapsedTime
            camMode = engine.cameraMode
        }

        // Update sound synthesis on active play only
        if (screen == GameScreen.PLAYING) {
            soundSynth.setPaused(false)
            soundSynth.updateState(
                speedKmh = telemetry.speedKmh.toFloat(),
                isFlying = telemetry.isFlying,
                engineOn = telemetry.engineOn,
                hornActive = telemetry.hornActive,
                braking = brakingNow,
            )
            emitSmokeParticles(
                dt = rawDt,
                posX = posX,
                posY = posY,
                posZ = posZ,
                headingRad = headingRad,
                isFlying = isFlying,
                grounded = telemetry.grounded,
                throttle = throttleNow,
                speedMps = telemetry.speedKmh / 3.6f,
            )
        } else {
            soundSynth.setPaused(true)
        }

        updateParticles(rawDt)
        if (cfg.weather == WeatherType.RAINY) {
            updateRain(rawDt)
        }

        val nowMs = System.currentTimeMillis()
        if (nowMs - lastUiPushMs >= 55L) {
            lastUiPushMs = nowMs
            mainHandler.post { onTelemetry(telemetry, missionSnapshot) }
        }

        // Compute atmosphere colors
        val (skyR, skyG, skyB, sunDir, sunCol, ambCol, fogDens) = computeAtmosphere(cfg, elapsed, profile?.drawDistance ?: 1250f)

        GLES30.glUseProgram(program)
        GLES30.glUniform3f(uSunDirLoc, sunDir[0], sunDir[1], sunDir[2])
        GLES30.glUniform3f(uSunColorLoc, sunCol[0], sunCol[1], sunCol[2])
        GLES30.glUniform3f(uAmbientColorLoc, ambCol[0], ambCol[1], ambCol[2])
        GLES30.glUniform3f(uFogColorLoc, skyR, skyG, skyB)
        GLES30.glUniform1f(uFogDensityLoc, fogDens)

        // Main viewport render
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        GLES30.glClearColor(skyR, skyG, skyB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val camPose = computeCameraPose(
            screen = screen,
            camMode = camMode,
            posX = posX,
            posY = posY,
            posZ = posZ,
            headingRad = headingRad,
            isFlying = isFlying,
            elapsed = elapsed,
        )
        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        val farClip = (profile?.drawDistance ?: 1250f).coerceAtLeast(700f)
        Matrix.perspectiveM(projMatrix, 0, camPose.fov, aspect, 0.25f, farClip)
        Matrix.setLookAtM(
            viewMatrix, 0,
            camPose.eyeX, camPose.eyeY, camPose.eyeZ,
            camPose.lookX, camPose.lookY, camPose.lookZ,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES30.glUniform3f(uCameraPosLoc, camPose.eyeX, camPose.eyeY, camPose.eyeZ)

        renderWorldScene(
            cust = cust,
            mission = missionSnapshot,
            posX = posX,
            posY = posY,
            posZ = posZ,
            headingRad = headingRad,
            pitchRad = pitchRad,
            rollRad = rollRad,
            steerAngle = steerAngle,
            wheelSpinRad = wheelSpinRad,
            wingDeploy = wingDeploy,
            isFlying = isFlying,
            headlightsOn = headlightsOn,
            braking = brakingNow,
            reversing = reversingNow,
            leftInd = leftInd,
            rightInd = rightInd,
            hazardsOn = hazardsOn,
            throttle = throttleNow,
            elapsed = elapsed,
            showRain = cfg.weather == WeatherType.RAINY,
            hideCarInFirstPerson = (screen == GameScreen.PLAYING && camMode == CameraMode.COCKPIT_FPV),
        )

        // Live Rear-View Mirror Pass when actively playing
        if (screen == GameScreen.PLAYING && camMode != CameraMode.FRONT_CAM) {
            renderRearViewMirror(
                skyR = skyR,
                skyG = skyG,
                skyB = skyB,
                cust = cust,
                mission = missionSnapshot,
                posX = posX,
                posY = posY,
                posZ = posZ,
                headingRad = headingRad,
                elapsed = elapsed,
                farClip = farClip,
            )
        }
    }

    private fun renderRearViewMirror(
        skyR: Float,
        skyG: Float,
        skyB: Float,
        cust: CarCustomization,
        mission: ActiveMissionState?,
        posX: Float,
        posY: Float,
        posZ: Float,
        headingRad: Float,
        elapsed: Float,
        farClip: Float,
    ) {
        val mirrorW = (surfaceWidth * mirrorNormWidth).toInt().coerceAtLeast(100)
        val mirrorH = (surfaceHeight * mirrorNormHeight).toInt().coerceAtLeast(48)
        val mirrorX = (surfaceWidth * mirrorNormLeft).toInt().coerceIn(0, (surfaceWidth - mirrorW).coerceAtLeast(0))
        val topOffset = (surfaceHeight * mirrorNormTop).toInt()
        val mirrorY = (surfaceHeight - mirrorH - topOffset).coerceIn(0, (surfaceHeight - mirrorH).coerceAtLeast(0))

        GLES30.glEnable(GLES30.GL_SCISSOR_TEST)
        GLES30.glScissor(mirrorX, mirrorY, mirrorW, mirrorH)
        GLES30.glViewport(mirrorX, mirrorY, mirrorW, mirrorH)
        GLES30.glClearColor(skyR, skyG, skyB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val sinH = sin(headingRad)
        val cosH = cos(headingRad)
        val eyeX = posX + sinH * 1.4f
        val eyeY = posY + 1.55f
        val eyeZ = posZ + cosH * 1.4f
        val lookX = posX + sinH * 28f
        val lookY = posY + 1.1f
        val lookZ = posZ + cosH * 28f

        Matrix.perspectiveM(projMatrix, 0, 56f, mirrorW.toFloat() / mirrorH.toFloat(), 0.25f, farClip)
        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES30.glUniform3f(uCameraPosLoc, eyeX, eyeY, eyeZ)

        drawMeshIdentity(terrainMesh, 1f, 1f, 1f, 1f, 0f, 0.05f)
        drawMeshIdentity(landmarksMesh, 1f, 1f, 1f, 1f, 0f, 0.15f)
        drawActiveCheckpoint(mission, elapsed)
        drawParticles()
        drawSpoilerRear(cust, posX, posY, posZ, headingRad)

        GLES30.glDisable(GLES30.GL_SCISSOR_TEST)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    private fun drawSpoilerRear(cust: CarCustomization, posX: Float, posY: Float, posZ: Float, headingRad: Float) {
        if (cust.spoilerStyle == SpoilerStyle.NONE) return
        val (r, g, b) = argbToRgb(cust.bodyColorArgb)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, posX, posY, posZ)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, 0.94f, 2.08f)
        Matrix.scaleM(modelMatrix, 0, 1.48f, 0.06f, 0.24f)
        drawMeshModel(unitBoxMesh, r, g, b, 1f, 0f, 0.5f)
    }

    private fun renderWorldScene(
        cust: CarCustomization,
        mission: ActiveMissionState?,
        posX: Float,
        posY: Float,
        posZ: Float,
        headingRad: Float,
        pitchRad: Float,
        rollRad: Float,
        steerAngle: Float,
        wheelSpinRad: Float,
        wingDeploy: Float,
        isFlying: Boolean,
        headlightsOn: Boolean,
        braking: Boolean,
        reversing: Boolean,
        leftInd: Boolean,
        rightInd: Boolean,
        hazardsOn: Boolean,
        throttle: Float,
        elapsed: Float,
        showRain: Boolean,
        hideCarInFirstPerson: Boolean,
    ) {
        // World terrain & landmarks
        drawMeshIdentity(terrainMesh, 1f, 1f, 1f, 1f, 0f, 0.04f)
        drawMeshIdentity(landmarksMesh, 1f, 1f, 1f, 1f, 0f, 0.14f)
        drawActiveCheckpoint(mission, elapsed)

        if (!hideCarInFirstPerson) {
            val headingDeg = Math.toDegrees(headingRad.toDouble()).toFloat()
            val pitchDeg = Math.toDegrees(pitchRad.toDouble()).toFloat()
            val rollDeg = Math.toDegrees(rollRad.toDouble()).toFloat()

            val carBase = FloatArray(16)
            Matrix.setIdentityM(carBase, 0)
            Matrix.translateM(carBase, 0, posX, posY, posZ)
            Matrix.rotateM(carBase, 0, headingDeg, 0f, 1f, 0f)
            Matrix.rotateM(carBase, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(carBase, 0, rollDeg, 0f, 0f, 1f)

            // Interior trim
            val (ir, ig, ib) = argbToRgb(cust.interiorColorArgb)
            System.arraycopy(carBase, 0, modelMatrix, 0, 16)
            drawMeshModel(interiorMesh, 0.6f + ir * 0.4f, 0.6f + ig * 0.4f, 0.6f + ib * 0.4f, 1f, 0f, 0.1f)

            // Main sculpted Tesla body shell
            val (br, bg, bb) = argbToRgb(cust.bodyColorArgb)
            System.arraycopy(carBase, 0, modelMatrix, 0, 16)
            drawMeshModel(bodyMesh, br, bg, bb, 1f, 0.04f, 0.72f)

            // Aero spoiler customization
            drawCustomSpoiler(carBase, cust.spoilerStyle, br, bg, bb)

            // Wings / VTOL / Plasma flight hardware
            if (wingDeploy > 0.02f || cust.flightKit != FlightKitStyle.FOLDING_WINGS) {
                val deploy = max(wingDeploy, if (cust.flightKit == FlightKitStyle.VTOL_NACELLES) 0.18f else 0f)
                drawWingSide(carBase, -1f, deploy, cust.flightKit, isFlying, throttle)
                drawWingSide(carBase, 1f, deploy, cust.flightKit, isFlying, throttle)
            }

            // 4 Wheels
            val (wr, wg, wb) = argbToRgb(cust.wheelColorArgb)
            val wheelTilt = wingDeploy * 32f
            val spinDeg = Math.toDegrees(wheelSpinRad.toDouble()).toFloat()
            val wheelPositions = listOf(
                Triple(-0.84f, 0.36f, -1.48f), // FL
                Triple(0.84f, 0.36f, -1.48f),  // FR
                Triple(-0.86f, 0.36f, 1.48f),  // RL
                Triple(0.86f, 0.36f, 1.48f),   // RR
            )
            wheelPositions.forEachIndexed { idx, (wx, wy, wz) ->
                val isFront = idx < 2
                val sideSign = if (wx < 0f) -1f else 1f
                System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, wx, wy, wz)
                if (isFront) {
                    Matrix.rotateM(modelMatrix, 0, -steerAngle * 28f, 0f, 1f, 0f)
                }
                if (wheelTilt > 0.5f) {
                    Matrix.rotateM(modelMatrix, 0, sideSign * wheelTilt, 0f, 0f, 1f)
                }
                Matrix.rotateM(modelMatrix, 0, spinDeg, 1f, 0f, 0f)
                val wScale = if (cust.wheelStyle.ordinal == 2) 1.04f else 1f
                Matrix.scaleM(modelMatrix, 0, wScale, wScale, wScale)
                drawMeshModel(wheelMesh, 0.65f + wr * 0.35f, 0.65f + wg * 0.35f, 0.65f + wb * 0.35f, 1f, 0f, 0.25f)
            }

            // Original Tesla front matrix headlights
            val (hr, hg, hb) = argbToRgb(cust.headlightColorArgb)
            val headEmissive = if (headlightsOn) 1.55f else 0.08f
            System.arraycopy(carBase, 0, modelMatrix, 0, 16)
            drawMeshModel(
                headlightMesh,
                if (headlightsOn) hr else 0.45f,
                if (headlightsOn) hg else 0.48f,
                if (headlightsOn) hb else 0.52f,
                1f,
                headEmissive,
                0.2f,
            )

            // Rear red tail light & active braking / reverse illumination
            val tailLit = braking || reversing
            val tailEmissive = when {
                tailLit -> 1.85f
                headlightsOn -> 0.55f
                else -> 0.10f
            }
            System.arraycopy(carBase, 0, modelMatrix, 0, 16)
            drawMeshModel(
                taillightMesh,
                1f,
                if (tailLit) 0.14f else 0.12f,
                if (tailLit) 0.14f else 0.12f,
                1f,
                tailEmissive,
                0.2f,
            )

            // Blinking amber turn indicators / hazards
            val blinkOn = ((elapsed * 2.8f).toInt() % 2) == 0
            if (blinkOn && (leftInd || hazardsOn)) {
                drawTurnSignal(carBase, -0.82f)
            }
            if (blinkOn && (rightInd || hazardsOn)) {
                drawTurnSignal(carBase, 0.82f)
            }

            // Active flight cyan thruster glow at rear diffuser
            if (isFlying && throttle > 0.05f) {
                for (sx in listOf(-0.46f, 0.46f)) {
                    System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                    Matrix.translateM(modelMatrix, 0, sx, 0.34f, 2.42f)
                    Matrix.scaleM(modelMatrix, 0, 0.22f, 0.14f, 0.28f + throttle * 0.35f)
                    drawMeshModel(unitBoxMesh, 0.22f, 0.82f, 0.98f, 0.9f, 1.6f, 0f)
                }
            }

            // Transparent White Panoramic Glass Canopy + Projected Headlight Beams
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glDepthMask(false)

            System.arraycopy(carBase, 0, modelMatrix, 0, 16)
            drawMeshModel(glassMesh, 0.96f, 0.98f, 1.0f, cust.windowTint.coerceIn(0.18f, 0.62f), 0.05f, 0.85f)

            if (headlightsOn && !isFlying) {
                // Soft light pool beams in front of the Tesla
                for (sx in listOf(-0.62f, 0.62f)) {
                    System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                    Matrix.translateM(modelMatrix, 0, sx, 0.06f, -7.2f)
                    Matrix.scaleM(modelMatrix, 0, 1.35f, 0.04f, 9.6f)
                    drawMeshModel(unitBoxMesh, hr, hg, hb, 0.16f, 1.1f, 0f)
                }
            }

            // Tail light red halo when braking or reversing
            if (tailLit) {
                System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, 0f, 0.68f, 2.44f)
                Matrix.scaleM(modelMatrix, 0, 1.78f, 0.34f, 0.28f)
                drawMeshModel(unitBoxMesh, 1f, 0.16f, 0.16f, 0.22f, 1.4f, 0f)
            }

            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
        }

        // Particles & weather
        drawParticles()
        if (showRain) {
            drawRain(posX, posY, posZ)
        }
    }

    private fun drawCustomSpoiler(
        carBase: FloatArray,
        style: SpoilerStyle,
        br: Float,
        bg: Float,
        bb: Float,
    ) {
        when (style) {
            SpoilerStyle.NONE -> return
            SpoilerStyle.LIP -> {
                System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, 0f, 0.92f, 2.18f)
                Matrix.scaleM(modelMatrix, 0, 1.46f, 0.05f, 0.16f)
                drawMeshModel(unitBoxMesh, br, bg, bb, 1f, 0f, 0.5f)
            }
            SpoilerStyle.GT -> {
                for (sx in listOf(-0.48f, 0.48f)) {
                    System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                    Matrix.translateM(modelMatrix, 0, sx, 1.02f, 2.12f)
                    Matrix.scaleM(modelMatrix, 0, 0.06f, 0.24f, 0.16f)
                    drawMeshModel(unitBoxMesh, 0.12f, 0.13f, 0.16f, 1f, 0f, 0.2f)
                }
                System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, 0f, 1.15f, 2.14f)
                Matrix.scaleM(modelMatrix, 0, 1.72f, 0.05f, 0.28f)
                drawMeshModel(unitBoxMesh, 0.12f, 0.13f, 0.16f, 1f, 0f, 0.35f)
            }
            SpoilerStyle.CYBER -> {
                System.arraycopy(carBase, 0, modelMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, 0f, 1.04f, 2.15f)
                Matrix.scaleM(modelMatrix, 0, 1.62f, 0.07f, 0.26f)
                drawMeshModel(unitBoxMesh, 0.22f, 0.74f, 0.97f, 1f, 0.45f, 0.5f)
            }
        }
    }

    private fun drawWingSide(
        carBase: FloatArray,
        sideSign: Float,
        deploy: Float,
        kit: FlightKitStyle,
        isFlying: Boolean,
        throttle: Float,
    ) {
        System.arraycopy(carBase, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, sideSign * 0.80f, 0.58f, 0.12f)
        val sweepDeg = sideSign * (1f - deploy) * 76f
        Matrix.rotateM(modelMatrix, 0, sweepDeg, 0f, 1f, 0f)
        val scaleOut = if (kit == FlightKitStyle.VTOL_NACELLES) 0.55f + deploy * 0.45f else deploy.coerceAtLeast(0.05f)
        Matrix.scaleM(modelMatrix, 0, scaleOut, 1f, if (kit == FlightKitStyle.PLASMA_FINS) 0.75f else 1f)
        val mesh = if (sideSign < 0f) leftWingMesh else rightWingMesh
        val emissive = if (kit == FlightKitStyle.PLASMA_FINS && isFlying) 0.55f else 0.06f
        drawMeshModel(mesh, 1f, 1f, 1f, 1f, emissive, 0.4f)

        if (isFlying && throttle > 0.05f) {
            Matrix.translateM(modelMatrix, 0, sideSign * 2.68f, 0.08f, 0.62f)
            Matrix.scaleM(modelMatrix, 0, 0.16f, 0.16f, 0.35f)
            drawMeshModel(unitBoxMesh, 0.22f, 0.82f, 0.98f, 1f, 1.5f, 0f)
        }
    }

    private fun drawTurnSignal(carBase: FloatArray, xOffset: Float) {
        for (zPos in listOf(-2.34f, 2.31f)) {
            System.arraycopy(carBase, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, xOffset, 0.62f, zPos)
            Matrix.scaleM(modelMatrix, 0, 0.14f, 0.07f, 0.08f)
            drawMeshModel(unitBoxMesh, 1f, 0.65f, 0.05f, 1f, 1.5f, 0f)
        }
    }

    private fun drawActiveCheckpoint(mission: ActiveMissionState?, elapsed: Float) {
        val m = mission ?: return
        if (m.completed || m.checkpoints.isEmpty()) return
        val cp = m.checkpoints.getOrNull(m.currentIndex) ?: return
        val pulse = 1f + 0.08f * sin(elapsed * 4.5f)
        val r = cp.radius * pulse

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        for (k in 0 until 8) {
            val ang = (k / 8f) * (2f * PI.toFloat()) + elapsed * 0.8f
            val bx = cp.x + cos(ang) * r * 0.7f
            val bz = cp.z + sin(ang) * r * 0.7f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx, cp.y + 4f, bz)
            Matrix.scaleM(modelMatrix, 0, 0.9f, 9f, 0.9f)
            if (cp.isLandingZone) {
                drawMeshModel(unitBoxMesh, 0.16f, 0.92f, 0.45f, 0.65f, 1.4f, 0f)
            } else {
                drawMeshModel(unitBoxMesh, 0.22f, 0.78f, 0.98f, 0.65f, 1.4f, 0f)
            }
        }
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun emitSmokeParticles(
        dt: Float,
        posX: Float,
        posY: Float,
        posZ: Float,
        headingRad: Float,
        isFlying: Boolean,
        grounded: Boolean,
        throttle: Float,
        speedMps: Float,
    ) {
        if (throttle <= 0.05f) return
        val emitRoadSmoke = !isFlying && grounded
        val emitFlightVapor = isFlying
        if (!emitRoadSmoke && !emitFlightVapor) return

        particleEmitAccum += dt * (18f + throttle * 26f)
        val sinH = sin(headingRad)
        val cosH = cos(headingRad)

        while (particleEmitAccum >= 1f) {
            particleEmitAccum -= 1f
            for (side in listOf(-0.46f, 0.46f)) {
                val p = particles[nextParticleIndex]
                nextParticleIndex = (nextParticleIndex + 1) % particles.size

                val localZ = 2.45f
                val worldX = posX + cosH * side + sinH * localZ
                val worldZ = posZ - sinH * side + cosH * localZ
                val worldY = posY + (if (emitRoadSmoke) 0.30f else 0.44f)

                p.active = true
                p.age = 0f
                p.maxAge = if (emitRoadSmoke) 0.65f + Random.nextFloat() * 0.4f else 0.45f + Random.nextFloat() * 0.25f
                p.x = worldX + (Random.nextFloat() - 0.5f) * 0.12f
                p.y = worldY
                p.z = worldZ + (Random.nextFloat() - 0.5f) * 0.12f

                val exhaustSpeed = 3.2f + throttle * 3.8f + min(8f, speedMps * 0.2f)
                p.vx = sinH * exhaustSpeed + (Random.nextFloat() - 0.5f) * 0.9f
                p.vz = cosH * exhaustSpeed + (Random.nextFloat() - 0.5f) * 0.9f
                p.vy = if (emitRoadSmoke) 0.85f + Random.nextFloat() * 0.7f else (Random.nextFloat() - 0.5f) * 0.6f

                p.startSize = if (emitRoadSmoke) 0.28f else 0.20f
                p.endSize = if (emitRoadSmoke) 1.35f + throttle * 0.45f else 0.75f
                if (emitRoadSmoke) {
                    p.r = 0.95f; p.g = 0.97f; p.b = 0.99f
                } else {
                    p.r = 0.56f; p.g = 0.88f; p.b = 1.0f
                }
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.age += dt
            if (p.age >= p.maxAge) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vx *= 0.96f
            p.vz *= 0.96f
        }
    }

    private fun drawParticles() {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        for (p in particles) {
            if (!p.active) continue
            val t = (p.age / p.maxAge).coerceIn(0f, 1f)
            val size = p.startSize + (p.endSize - p.startSize) * t
            val alpha = (1f - t) * 0.52f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, size, size, size)
            drawMeshModel(unitBoxMesh, p.r, p.g, p.b, alpha, 0.22f, 0f)
        }
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun updateRain(dt: Float) {
        for (drop in rainDrops) {
            drop.y -= drop.speed * dt
            if (drop.y < 0f) {
                drop.y = 24f + Random.nextFloat() * 8f
            }
        }
    }

    private fun drawRain(carX: Float, carY: Float, carZ: Float) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        for (drop in rainDrops) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, carX + drop.x, carY + drop.y, carZ + drop.z)
            Matrix.scaleM(modelMatrix, 0, 0.045f, 1.35f, 0.045f)
            drawMeshModel(unitBoxMesh, 0.76f, 0.88f, 0.98f, 0.36f, 0.2f, 0f)
        }
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun drawMeshIdentity(mesh: GlMesh, r: Float, g: Float, b: Float, a: Float, emissive: Float, clearcoat: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        drawMeshModel(mesh, r, g, b, a, emissive, clearcoat)
    }

    private fun drawMeshModel(mesh: GlMesh, r: Float, g: Float, b: Float, a: Float, emissive: Float, clearcoat: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform4f(uTintColorLoc, r, g, b, a)
        GLES30.glUniform1f(uEmissiveLoc, emissive)
        GLES30.glUniform1f(uClearcoatLoc, clearcoat)

        val strideBytes = 9 * 4
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mesh.vboId)

        GLES30.glEnableVertexAttribArray(aPosLoc)
        GLES30.glVertexAttribPointer(aPosLoc, 3, GLES30.GL_FLOAT, false, strideBytes, 0)

        GLES30.glEnableVertexAttribArray(aNormalLoc)
        GLES30.glVertexAttribPointer(aNormalLoc, 3, GLES30.GL_FLOAT, false, strideBytes, 3 * 4)

        GLES30.glEnableVertexAttribArray(aColorLoc)
        GLES30.glVertexAttribPointer(aColorLoc, 3, GLES30.GL_FLOAT, false, strideBytes, 6 * 4)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private data class CameraPose(
        val eyeX: Float,
        val eyeY: Float,
        val eyeZ: Float,
        val lookX: Float,
        val lookY: Float,
        val lookZ: Float,
        val fov: Float,
    )

    private fun computeCameraPose(
        screen: GameScreen,
        camMode: CameraMode,
        posX: Float,
        posY: Float,
        posZ: Float,
        headingRad: Float,
        isFlying: Boolean,
        elapsed: Float,
    ): CameraPose {
        if (screen == GameScreen.GARAGE) {
            val a = headingRad + showcaseAngle * 0.55f
            return CameraPose(
                eyeX = posX + sin(a) * 6.4f,
                eyeY = posY + 2.15f,
                eyeZ = posZ + cos(a) * 6.4f,
                lookX = posX,
                lookY = posY + 0.45f,
                lookZ = posZ,
                fov = 46f,
            )
        }

        if (screen != GameScreen.PLAYING && screen != GameScreen.PAUSED) {
            val a = headingRad + showcaseAngle
            return CameraPose(
                eyeX = posX + sin(a) * 7.6f,
                eyeY = posY + 2.65f,
                eyeZ = posZ + cos(a) * 7.6f,
                lookX = posX,
                lookY = posY + 0.85f,
                lookZ = posZ,
                fov = 48f,
            )
        }

        val sinH = sin(headingRad)
        val cosH = cos(headingRad)
        return when (camMode) {
            CameraMode.REAR_CHASE -> CameraPose(
                eyeX = posX + sinH * 8.4f,
                eyeY = posY + 3.15f,
                eyeZ = posZ + cosH * 8.4f,
                lookX = posX - sinH * 8f,
                lookY = posY + 1.05f,
                lookZ = posZ - cosH * 8f,
                fov = 56f,
            )
            CameraMode.FRONT_CAM -> CameraPose(
                eyeX = posX - sinH * 7.8f,
                eyeY = posY + 2.4f,
                eyeZ = posZ - cosH * 7.8f,
                lookX = posX + sinH * 4f,
                lookY = posY + 0.9f,
                lookZ = posZ + cosH * 4f,
                fov = 54f,
            )
            CameraMode.SIDE_CAM -> CameraPose(
                eyeX = posX + cosH * 7.5f,
                eyeY = posY + 2.1f,
                eyeZ = posZ - sinH * 7.5f,
                lookX = posX,
                lookY = posY + 0.85f,
                lookZ = posZ,
                fov = 52f,
            )
            CameraMode.COCKPIT_FPV -> CameraPose(
                eyeX = posX - sinH * 0.4f,
                eyeY = posY + 1.18f,
                eyeZ = posZ - cosH * 0.4f,
                lookX = posX - sinH * 25f,
                lookY = posY + 1.0f,
                lookZ = posZ - cosH * 25f,
                fov = 66f,
            )
            CameraMode.INTERIOR -> CameraPose(
                eyeX = posX - cosH * 0.34f + sinH * 0.25f,
                eyeY = posY + 1.08f,
                eyeZ = posZ + sinH * 0.34f + cosH * 0.25f,
                lookX = posX - sinH * 18f,
                lookY = posY + 0.95f,
                lookZ = posZ - cosH * 18f,
                fov = 64f,
            )
            CameraMode.FLIGHT_CHASE -> CameraPose(
                eyeX = posX + sinH * (if (isFlying) 11.4f else 9.2f),
                eyeY = posY + (if (isFlying) 4.1f else 3.4f),
                eyeZ = posZ + cosH * (if (isFlying) 11.4f else 9.2f),
                lookX = posX - sinH * 11f,
                lookY = posY + 0.9f,
                lookZ = posZ - cosH * 11f,
                fov = 60f,
            )
            CameraMode.CINEMATIC -> {
                val orbit = headingRad + elapsed * 0.45f
                CameraPose(
                    eyeX = posX + sin(orbit) * 10.5f,
                    eyeY = posY + 3.8f,
                    eyeZ = posZ + cos(orbit) * 10.5f,
                    lookX = posX,
                    lookY = posY + 0.9f,
                    lookZ = posZ,
                    fov = 50f,
                )
            }
        }
    }

    private data class Atmosphere(
        val skyR: Float,
        val skyG: Float,
        val skyB: Float,
        val sunDir: FloatArray,
        val sunCol: FloatArray,
        val ambCol: FloatArray,
        val fogDens: Float,
    )

    private fun computeAtmosphere(cfg: GameSettings, elapsed: Float, drawDist: Float): Atmosphere {
        val phase = when (cfg.timeOfDay) {
            TimeOfDayMode.DAWN -> 0.2f
            TimeOfDayMode.DAY -> 0.5f
            TimeOfDayMode.SUNSET -> 0.78f
            TimeOfDayMode.NIGHT -> 0.0f
            TimeOfDayMode.CYCLE -> ((elapsed * 0.015f) % 1f)
        }

        var (skyR, skyG, skyB) = when {
            phase < 0.14f || phase > 0.90f -> Triple(0.03f, 0.05f, 0.11f) // Night
            phase < 0.30f -> Triple(0.55f, 0.48f, 0.62f)                  // Dawn
            phase > 0.70f -> Triple(0.84f, 0.44f, 0.28f)                  // Sunset
            else -> Triple(0.38f, 0.66f, 0.92f)                           // Day
        }

        var fogDensity = 1f / (drawDist * 0.92f)
        when (cfg.weather) {
            WeatherType.SUNNY -> {}
            WeatherType.CLOUDY -> {
                skyR *= 0.82f; skyG *= 0.85f; skyB *= 0.88f
                fogDensity *= 1.3f
            }
            WeatherType.RAINY -> {
                skyR = 0.22f; skyG = 0.28f; skyB = 0.36f
                fogDensity *= 1.85f
            }
            WeatherType.FOGGY -> {
                skyR = 0.58f; skyG = 0.64f; skyB = 0.70f
                fogDensity *= 3.2f
            }
        }

        val isNight = (phase < 0.14f || phase > 0.90f)
        val sunCol = if (isNight) {
            floatArrayOf(0.28f, 0.36f, 0.55f)
        } else if (phase > 0.70f || phase < 0.30f) {
            floatArrayOf(1.0f, 0.72f, 0.50f)
        } else {
            floatArrayOf(1.0f, 0.96f, 0.90f)
        }

        val ambCol = if (isNight) {
            floatArrayOf(0.18f, 0.24f, 0.36f)
        } else {
            floatArrayOf(0.42f, 0.46f, 0.52f)
        }

        return Atmosphere(
            skyR = skyR,
            skyG = skyG,
            skyB = skyB,
            sunDir = floatArrayOf(0.45f, 0.78f, 0.42f),
            sunCol = sunCol,
            ambCol = ambCol,
            fogDens = fogDensity,
        )
    }

    private fun argbToRgb(argb: Long): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return Triple(r, g, b)
    }

    private fun buildShaderProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSource)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSource)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            android.util.Log.e("TeslaGL", "Program link failed: ${GLES30.glGetProgramInfoLog(prog)}")
            GLES30.glDeleteProgram(prog)
            return 0
        }
        GLES30.glDetachShader(prog, vs)
        GLES30.glDetachShader(prog, fs)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            android.util.Log.e("TeslaGL", "Shader compile failed: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;

uniform mat4 uMvpMatrix;
uniform mat4 uModelMatrix;

out vec3 vWorldPos;
out vec3 vWorldNormal;
out vec3 vColor;

void main() {
    vec4 wp = uModelMatrix * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vec3 rawN = mat3(uModelMatrix) * aNormal;
    float nLen = length(rawN);
    vWorldNormal = nLen > 0.0001 ? (rawN / nLen) : vec3(0.0, 1.0, 0.0);
    vColor = aColor;
    gl_Position = uMvpMatrix * vec4(aPos, 1.0);
}
"""

        private const val FRAGMENT_SHADER = """#version 300 es
precision mediump float;

in vec3 vWorldPos;
in vec3 vWorldNormal;
in vec3 vColor;

uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uAmbientColor;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform vec4 uTintColor;
uniform float uEmissive;
uniform float uClearcoat;

out vec4 fragColor;

void main() {
    vec3 N = normalize(vWorldNormal);
    vec3 L = normalize(uSunDir);
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 H = normalize(L + V);

    float ndl = max(dot(N, L), 0.0);
    float spec = pow(max(dot(N, H), 0.0), 42.0) * uClearcoat;
    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0) * (uClearcoat * 0.45);

    vec3 baseCol = vColor * uTintColor.rgb;
    vec3 lit = baseCol * (uAmbientColor + uSunColor * ndl * 0.92) +
               vec3(spec + fresnel) * uSunColor +
               baseCol * uEmissive;

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 2.0)), 0.0, 0.94);
    vec3 finalCol = mix(lit, uFogColor, fogFactor);
    fragColor = vec4(finalCol, uTintColor.a);
}
"""
    }
}

class TeslaGLSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : GLSurfaceView(context, attrs) {

    private var appliedScale = 1f

    init {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = true
    }

    fun applyRenderScale(scale: Float) {
        val clamped = scale.coerceIn(0.60f, 1.0f)
        if (abs(clamped - appliedScale) < 0.03f) return
        appliedScale = clamped
        if (clamped >= 0.98f) {
            holder.setSizeFromLayout()
            return
        }
        val dm = resources.displayMetrics
        val landW = max(dm.widthPixels, dm.heightPixels)
        val landH = min(dm.widthPixels, dm.heightPixels)
        val targetW = (landW * clamped).toInt().coerceAtLeast(640)
        val targetH = (landH * clamped).toInt().coerceAtLeast(360)
        holder.setFixedSize(targetW, targetH)
    }
}
