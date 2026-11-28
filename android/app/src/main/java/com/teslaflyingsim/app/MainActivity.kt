package com.teslaflyingsim.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.teslaflyingsim.app.audio.SoundSynthesizer
import com.teslaflyingsim.app.data.GameStorage
import com.teslaflyingsim.app.engine.SimulatorPhysicsEngine
import com.teslaflyingsim.app.gl.TeslaGLSurfaceView
import com.teslaflyingsim.app.gl.TeslaWorldRenderer
import com.teslaflyingsim.app.model.ActiveMissionState
import com.teslaflyingsim.app.model.CarCustomization
import com.teslaflyingsim.app.model.DriveAssistMode
import com.teslaflyingsim.app.model.GameMode
import com.teslaflyingsim.app.model.GameScreen
import com.teslaflyingsim.app.model.GameSettings
import com.teslaflyingsim.app.model.VehicleInputs
import com.teslaflyingsim.app.model.VehicleTelemetry
import com.teslaflyingsim.app.platform.DeviceRenderProfile
import com.teslaflyingsim.app.platform.SamsungOptimizer
import com.teslaflyingsim.app.ui.GameHudScreen
import com.teslaflyingsim.app.ui.GarageModal
import com.teslaflyingsim.app.ui.LocationsModal
import com.teslaflyingsim.app.ui.MainMenuOverlay
import com.teslaflyingsim.app.ui.MissionsModal
import com.teslaflyingsim.app.ui.PauseOverlay
import com.teslaflyingsim.app.ui.SettingsModal

class MainActivity : ComponentActivity() {

    private val engineLock = Any()
    private lateinit var storage: GameStorage
    private lateinit var soundSynth: SoundSynthesizer
    private lateinit var physicsEngine: SimulatorPhysicsEngine
    private lateinit var renderer: TeslaWorldRenderer
    private var glSurfaceView: TeslaGLSurfaceView? = null

    private var leftSteerPressed = false
    private var rightSteerPressed = false
    private var wheelSteerDrag = 0f

    private var screenState by mutableStateOf(GameScreen.MENU)
    private var returnScreenAfterModal by mutableStateOf(GameScreen.MENU)
    private var customizationState by mutableStateOf(CarCustomization())
    private var settingsState by mutableStateOf(GameSettings())
    private var telemetryState by mutableStateOf(VehicleTelemetry())
    private var missionState by mutableStateOf<ActiveMissionState?>(null)
    private var renderProfileState by mutableStateOf(
        DeviceRenderProfile(
            isSamsungDevice = false,
            deviceLabel = "Android Device",
            totalRamGb = 6f,
            renderScale = 1f,
            drawDistance = 1250f,
            targetFps = 60,
        ),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SamsungOptimizer.applyImmersiveFullscreen(this)
        SamsungOptimizer.requestSmoothRefreshRate(this)

        storage = GameStorage(this)
        customizationState = storage.loadCustomization()
        settingsState = storage.loadSettings()
        renderProfileState = SamsungOptimizer.buildRenderProfile(
            context = this,
            quality = settingsState.graphicsQuality,
            batterySaver = settingsState.samsungBatterySaver,
        )

        soundSynth = SoundSynthesizer().apply {
            setAudioConfig(settingsState.audioEnabled, settingsState.masterVolume)
            setPaused(true)
            start()
        }

        physicsEngine = SimulatorPhysicsEngine().apply {
            settings = settingsState
            onChime = { high -> soundSynth.playChime(high) }
        }

        renderer = TeslaWorldRenderer(
            engine = physicsEngine,
            engineLock = engineLock,
            soundSynth = soundSynth,
            onTelemetry = { tel, mission ->
                telemetryState = tel
                missionState = mission
            },
        ).apply {
            currentScreen = screenState
            customization = customizationState
            settings = settingsState
            renderProfile = renderProfileState
        }

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                BackHandler(enabled = screenState != GameScreen.MENU) {
                    when (screenState) {
                        GameScreen.PLAYING -> {
                            clearVehicleInputs()
                            switchScreen(GameScreen.PAUSED)
                        }
                        GameScreen.PAUSED -> switchScreen(GameScreen.PLAYING)
                        GameScreen.GARAGE,
                        GameScreen.LOCATIONS,
                        GameScreen.MISSIONS,
                        GameScreen.SETTINGS -> switchScreen(returnScreenAfterModal)
                        GameScreen.MENU -> Unit
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            TeslaGLSurfaceView(ctx).also { view ->
                                view.setRenderer(renderer)
                                view.applyRenderScale(renderProfileState.renderScale)
                                glSurfaceView = view
                            }
                        },
                        update = { view ->
                            view.applyRenderScale(renderProfileState.renderScale)
                        },
                    )

                    when (screenState) {
                        GameScreen.MENU -> MainMenuOverlay(
                            customization = customizationState,
                            onStartManualDrive = {
                                synchronized(engineLock) {
                                    physicsEngine.startMode(GameMode.FREE_DRIVE, autoDrive = false)
                                }
                                switchScreen(GameScreen.PLAYING)
                            },
                            onStartAutoDrive = {
                                synchronized(engineLock) {
                                    physicsEngine.startMode(GameMode.FREE_DRIVE, autoDrive = true)
                                }
                                switchScreen(GameScreen.PLAYING)
                            },
                            onStartFreeFlight = {
                                synchronized(engineLock) {
                                    physicsEngine.startMode(GameMode.FREE_FLIGHT, autoDrive = false)
                                }
                                switchScreen(GameScreen.PLAYING)
                            },
                            onOpenLocations = { openModal(GameScreen.LOCATIONS) },
                            onOpenGarage = { openModal(GameScreen.GARAGE) },
                            onOpenMissions = { openModal(GameScreen.MISSIONS) },
                            onOpenSettings = { openModal(GameScreen.SETTINGS) },
                            onResetWorld = {
                                synchronized(engineLock) {
                                    physicsEngine.restartCurrentSession()
                                }
                            },
                        )

                        GameScreen.PLAYING -> GameHudScreen(
                            telemetry = telemetryState,
                            mission = missionState,
                            audioEnabled = settingsState.audioEnabled,
                            onSetGear = { gear ->
                                synchronized(engineLock) {
                                    physicsEngine.gear = gear
                                    soundSynth.playChime(true)
                                }
                            },
                            onSetDriveMode = { mode ->
                                synchronized(engineLock) {
                                    physicsEngine.setDriveAssistMode(mode)
                                }
                            },
                            onToggleFlight = {
                                synchronized(engineLock) {
                                    physicsEngine.toggleFlightMode()
                                }
                            },
                            onSteerLeftPress = { pressed ->
                                leftSteerPressed = pressed
                                applyCombinedSteer()
                            },
                            onSteerRightPress = { pressed ->
                                rightSteerPressed = pressed
                                applyCombinedSteer()
                            },
                            onSteerWheelDrag = { value ->
                                wheelSteerDrag = value
                                applyCombinedSteer()
                            },
                            onGasPress = { pressed ->
                                synchronized(engineLock) {
                                    physicsEngine.inputs = physicsEngine.inputs.copy(throttle = if (pressed) 1f else 0f)
                                }
                            },
                            onBrakePress = { pressed ->
                                synchronized(engineLock) {
                                    physicsEngine.inputs = physicsEngine.inputs.copy(brake = if (pressed) 1f else 0f)
                                }
                            },
                            onAscendPress = { pressed ->
                                synchronized(engineLock) {
                                    physicsEngine.inputs = physicsEngine.inputs.copy(ascend = if (pressed) 1f else 0f)
                                }
                            },
                            onDescendPress = { pressed ->
                                synchronized(engineLock) {
                                    physicsEngine.inputs = physicsEngine.inputs.copy(descend = if (pressed) 1f else 0f)
                                }
                            },
                            onHornPress = { pressed ->
                                synchronized(engineLock) {
                                    physicsEngine.hornActive = pressed
                                }
                            },
                            onToggleEngine = {
                                synchronized(engineLock) {
                                    physicsEngine.engineOn = !physicsEngine.engineOn
                                    physicsEngine.showBanner(if (physicsEngine.engineOn) "Powertrain Online" else "Powertrain Standby")
                                }
                            },
                            onToggleHeadlights = {
                                synchronized(engineLock) {
                                    physicsEngine.headlightsOn = !physicsEngine.headlightsOn
                                    physicsEngine.showBanner(if (physicsEngine.headlightsOn) "Headlights ON" else "Headlights OFF")
                                }
                            },
                            onToggleWipers = {
                                synchronized(engineLock) {
                                    physicsEngine.wipersOn = !physicsEngine.wipersOn
                                    physicsEngine.showBanner(if (physicsEngine.wipersOn) "Wipers Active" else "Wipers Parked")
                                }
                            },
                            onToggleSeatbelt = {
                                synchronized(engineLock) {
                                    physicsEngine.seatbeltOn = !physicsEngine.seatbeltOn
                                    physicsEngine.showBanner(if (physicsEngine.seatbeltOn) "Seatbelt Fastened" else "Seatbelt Unbuckled")
                                }
                            },
                            onToggleLeftIndicator = {
                                synchronized(engineLock) {
                                    physicsEngine.leftIndicator = !physicsEngine.leftIndicator
                                    if (physicsEngine.leftIndicator) physicsEngine.rightIndicator = false
                                }
                            },
                            onToggleRightIndicator = {
                                synchronized(engineLock) {
                                    physicsEngine.rightIndicator = !physicsEngine.rightIndicator
                                    if (physicsEngine.rightIndicator) physicsEngine.leftIndicator = false
                                }
                            },
                            onToggleHazards = {
                                synchronized(engineLock) {
                                    physicsEngine.hazardsOn = !physicsEngine.hazardsOn
                                }
                            },
                            onCycleCamera = {
                                synchronized(engineLock) {
                                    physicsEngine.cameraMode = physicsEngine.cameraMode.next()
                                    physicsEngine.showBanner("Camera: ${physicsEngine.cameraMode.label}")
                                }
                            },
                            onToggleAudio = {
                                val next = settingsState.copy(audioEnabled = !settingsState.audioEnabled)
                                updateSettings(next)
                            },
                            onOpenLocations = { openModal(GameScreen.LOCATIONS) },
                            onOpenGarage = { openModal(GameScreen.GARAGE) },
                            onPause = {
                                clearVehicleInputs()
                                switchScreen(GameScreen.PAUSED)
                            },
                            onMirrorBoundsNormalized = { l, t, w, h ->
                                renderer.setMirrorNormalizedRect(l, t, w, h)
                            },
                            onClearAllInputs = { clearVehicleInputs() },
                        )

                        GameScreen.PAUSED -> PauseOverlay(
                            onResume = { switchScreen(GameScreen.PLAYING) },
                            onRestart = {
                                synchronized(engineLock) {
                                    physicsEngine.restartCurrentSession()
                                }
                                switchScreen(GameScreen.PLAYING)
                            },
                            onOpenSettings = { openModal(GameScreen.SETTINGS) },
                            onOpenGarage = { openModal(GameScreen.GARAGE) },
                            onOpenLocations = { openModal(GameScreen.LOCATIONS) },
                            onMainMenu = {
                                clearVehicleInputs()
                                switchScreen(GameScreen.MENU)
                            },
                        )

                        GameScreen.LOCATIONS -> LocationsModal(
                            onSelectLocation = { locationId, flyThere ->
                                synchronized(engineLock) {
                                    physicsEngine.teleportToLocation(locationId, flyThere)
                                }
                                switchScreen(GameScreen.PLAYING)
                            },
                            onClose = { switchScreen(returnScreenAfterModal) },
                        )

                        GameScreen.GARAGE -> GarageModal(
                            customization = customizationState,
                            onUpdate = { updated ->
                                customizationState = updated
                                renderer.customization = updated
                                storage.saveCustomization(updated)
                            },
                            onDone = { switchScreen(returnScreenAfterModal) },
                        )

                        GameScreen.MISSIONS -> MissionsModal(
                            onStartMode = { mode ->
                                synchronized(engineLock) {
                                    physicsEngine.startMode(mode, autoDrive = false)
                                }
                                switchScreen(GameScreen.PLAYING)
                            },
                            onClose = { switchScreen(returnScreenAfterModal) },
                        )

                        GameScreen.SETTINGS -> SettingsModal(
                            settings = settingsState,
                            renderProfile = renderProfileState,
                            onUpdate = { updateSettings(it) },
                            onResetDefaults = { updateSettings(GameSettings()) },
                            onClose = { switchScreen(returnScreenAfterModal) },
                        )
                    }
                }
            }
        }
    }

    private fun openModal(target: GameScreen) {
        returnScreenAfterModal = if (screenState == GameScreen.PLAYING) GameScreen.PAUSED else screenState
        clearVehicleInputs()
        switchScreen(target)
    }

    private fun switchScreen(target: GameScreen) {
        screenState = target
        renderer.currentScreen = target
        soundSynth.setPaused(target != GameScreen.PLAYING)
    }

    private fun applyCombinedSteer() {
        val combined = when {
            leftSteerPressed && !rightSteerPressed -> -1f
            rightSteerPressed && !leftSteerPressed -> 1f
            else -> wheelSteerDrag.coerceIn(-1f, 1f)
        }
        synchronized(engineLock) {
            physicsEngine.inputs = physicsEngine.inputs.copy(steer = combined)
        }
    }

    private fun clearVehicleInputs() {
        leftSteerPressed = false
        rightSteerPressed = false
        wheelSteerDrag = 0f
        synchronized(engineLock) {
            physicsEngine.inputs = VehicleInputs()
            physicsEngine.hornActive = false
        }
    }

    private fun updateSettings(updated: GameSettings) {
        settingsState = updated
        storage.saveSettings(updated)
        val profile = SamsungOptimizer.buildRenderProfile(
            context = this,
            quality = updated.graphicsQuality,
            batterySaver = updated.samsungBatterySaver,
        )
        renderProfileState = profile
        renderer.settings = updated
        renderer.renderProfile = profile
        glSurfaceView?.applyRenderScale(profile.renderScale)
        soundSynth.setAudioConfig(updated.audioEnabled, updated.masterVolume)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            SamsungOptimizer.applyImmersiveFullscreen(this)
        }
    }

    override fun onResume() {
        super.onResume()
        SamsungOptimizer.applyImmersiveFullscreen(this)
        glSurfaceView?.onResume()
        soundSynth.setPaused(screenState != GameScreen.PLAYING)
    }

    override fun onPause() {
        clearVehicleInputs()
        soundSynth.setPaused(true)
        glSurfaceView?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        soundSynth.stop()
        super.onDestroy()
    }
}
