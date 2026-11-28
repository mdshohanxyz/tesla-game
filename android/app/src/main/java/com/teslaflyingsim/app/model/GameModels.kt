package com.teslaflyingsim.app.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val WORLD_HALF_SIZE = 1400f

enum class GameScreen {
    MENU,
    PLAYING,
    PAUSED,
    GARAGE,
    LOCATIONS,
    MISSIONS,
    SETTINGS,
}

enum class GameMode(val title: String, val subtitle: String) {
    FREE_DRIVE("Free Drive", "Open-world city, highway & mountain driving"),
    FREE_FLIGHT("Free Flight", "Take off immediately and explore the sky"),
    DRIVING_MISSION("Driving Mission", "Complete the 3-stop urban express route"),
    FLYING_MISSION("Flying Mission", "Fly through high-altitude sky rings"),
    AIRPORT_LANDING("Airport Landing", "Approach and land smoothly on Runway 27"),
    RACING("Racing Mode", "Hot-lap around the FIA Speed Circuit"),
    PARKING("Parking Challenge", "Precision park at the Central Plaza"),
    DRIVING_SCHOOL("Driving School", "Master steering, braking & indicators"),
    EXPLORATION("Open World Exploration", "Discover beaches, canyons & skyscrapers"),
}

enum class GearMode { P, R, N, D }

enum class DriveAssistMode { MANUAL, AUTO }

enum class CameraMode(val index: Int, val label: String) {
    REAR_CHASE(0, "Rear Chase"),
    FRONT_CAM(1, "Front Cam"),
    SIDE_CAM(2, "Side Cam"),
    COCKPIT_FPV(3, "Cockpit FPV"),
    INTERIOR(4, "Interior"),
    FLIGHT_CHASE(5, "Flight Chase"),
    CINEMATIC(6, "Cinematic");

    fun next(): CameraMode = entries[(index + 1) % entries.size]
}

enum class WeatherType(val label: String) {
    SUNNY("Sunny"),
    CLOUDY("Cloudy"),
    RAINY("Rainy"),
    FOGGY("Foggy"),
}

enum class TimeOfDayMode(val label: String) {
    DAWN("Dawn"),
    DAY("Day"),
    SUNSET("Sunset"),
    NIGHT("Night"),
    CYCLE("Auto Cycle"),
}

enum class GraphicsQuality(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    ULTRA("Ultra"),
}

enum class WheelStyle(val label: String) {
    TURBINE("Turbine"),
    AERO("Aero"),
    SPORT("Sport"),
    CYBER("Cyber"),
}

enum class SpoilerStyle(val label: String) {
    NONE("None"),
    LIP("Lip"),
    GT("GT Wing"),
    CYBER("Cyber"),
}

enum class FlightKitStyle(val label: String) {
    FOLDING_WINGS("Folding Wings"),
    VTOL_NACELLES("VTOL Nacelles"),
    PLASMA_FINS("Plasma Fins"),
}

enum class LocationCategory(val label: String) {
    CITY("City"),
    TRANSPORT("Transport"),
    SERVICE("Service"),
    NATURE("Nature"),
    LEISURE("Leisure"),
}

data class PaintPreset(val name: String, val argb: Long)

val PAINT_PRESETS = listOf(
    PaintPreset("Pearl White", 0xFFF3F6FA),
    PaintPreset("Glossy Black", 0xFF141820),
    PaintPreset("Metallic Silver", 0xFFAAB4C2),
    PaintPreset("Racing Red", 0xFFD92323),
    PaintPreset("Electric Blue", 0xFF0EA5E9),
    PaintPreset("Neon Green", 0xFF22C55E),
    PaintPreset("Golden", 0xFFEAB308),
    PaintPreset("Purple", 0xFF8B5CF6),
    PaintPreset("Orange", 0xFFF97316),
    PaintPreset("Crimson Rose", 0xFFBE185D),
)

val HEADLIGHT_PRESETS = listOf(
    PaintPreset("Ice White", 0xFFE0F2FE),
    PaintPreset("Xenon Blue", 0xFF38BDF8),
    PaintPreset("Amber Gold", 0xFFFBBF24),
    PaintPreset("Neon Emerald", 0xFF34D399),
)

val WHEEL_COLOR_PRESETS = listOf(
    PaintPreset("Graphite", 0xFF27272A),
    PaintPreset("Alloy Silver", 0xFFD4D4D8),
    PaintPreset("Matte Black", 0xFF09090B),
    PaintPreset("Champagne Gold", 0xFFD97706),
)

data class CarCustomization(
    val bodyColorArgb: Long = 0xFFD92323,
    val bodyColorName: String = "Racing Red",
    val wheelStyle: WheelStyle = WheelStyle.TURBINE,
    val wheelColorArgb: Long = 0xFF27272A,
    val windowTint: Float = 0.28f,
    val headlightColorArgb: Long = 0xFFE0F2FE,
    val interiorColorArgb: Long = 0xFF1E293B,
    val spoilerStyle: SpoilerStyle = SpoilerStyle.LIP,
    val flightKit: FlightKitStyle = FlightKitStyle.FOLDING_WINGS,
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val weather: WeatherType = WeatherType.SUNNY,
    val timeOfDay: TimeOfDayMode = TimeOfDayMode.DAY,
    val audioEnabled: Boolean = true,
    val masterVolume: Float = 0.78f,
    val steeringSensitivity: Float = 1.0f,
    val autoHoverAssist: Boolean = true,
    val samsungBatterySaver: Boolean = false,
)

data class WorldLocation(
    val id: String,
    val index: Int,
    val name: String,
    val category: LocationCategory,
    val x: Float,
    val y: Float,
    val z: Float,
    val headingRad: Float,
    val description: String,
    val hasLandingPad: Boolean = false,
    val hasCharger: Boolean = false,
)

val WORLD_LOCATIONS = listOf(
    WorldLocation("bus_terminal", 1, "Bus Terminal", LocationCategory.TRANSPORT, -170f, 0f, -155f, 0f, "Multi-bay electric transit terminal", hasCharger = true),
    WorldLocation("rest_area", 2, "Rest Area", LocationCategory.SERVICE, -22f, 0f, 380f, PI.toFloat(), "Scenic highway rest stop with EV Superchargers", hasCharger = true),
    WorldLocation("rocket_launch_pad", 3, "Rocket Launch Pad", LocationCategory.TRANSPORT, 540f, 0f, -520f, (PI / 4).toFloat(), "Orbital launch gantry & wide VTOL test apron", hasLandingPad = true),
    WorldLocation("driving_school", 4, "Driving School", LocationCategory.CITY, -340f, 0f, -60f, 0f, "Training cones, slalom lane & turning pad"),
    WorldLocation("airport", 5, "Airport", LocationCategory.TRANSPORT, -680f, 0f, -560f, (PI / 2).toFloat(), "International Airport with 450m tarmac runway", hasLandingPad = true, hasCharger = true),
    WorldLocation("driving_city_station", 6, "Driving City Station", LocationCategory.CITY, 4.5f, 0f, 45f, 0f, "Downtown Tesla Hub & skyscraper district", hasLandingPad = true, hasCharger = true),
    WorldLocation("parking_area", 7, "Parking Area", LocationCategory.CITY, -140f, 0f, -75f, 0f, "Marked multi-slot EV parking plaza"),
    WorldLocation("school", 8, "School", LocationCategory.CITY, 200f, 0f, -135f, (-PI / 2).toFloat(), "City campus courtyard & wide drop-off zone"),
    WorldLocation("highway", 9, "Highway", LocationCategory.TRANSPORT, 8f, 0f, -580f, 0f, "Six-lane intercity electric expressway"),
    WorldLocation("auto_repair_shop", 10, "Auto Repair Shop", LocationCategory.SERVICE, -140f, 0f, 155f, (PI / 2).toFloat(), "Service bays & performance upgrade lift", hasCharger = true),
    WorldLocation("ocean_park", 11, "Ocean Park", LocationCategory.NATURE, 620f, 0f, 420f, (-PI / 4).toFloat(), "Coastal boardwalk overlooking the bay", hasLandingPad = true),
    WorldLocation("gas_station_1", 12, "Gas Station and Car Wash 1", LocationCategory.SERVICE, 165f, 0f, 170f, (-PI / 2).toFloat(), "North Supercharger hub & automated wash", hasCharger = true),
    WorldLocation("apartment_area", 13, "Apartment Area", LocationCategory.CITY, 235f, 0f, 25f, PI.toFloat(), "Modern high-rise residential towers", hasLandingPad = true),
    WorldLocation("riverbed", 14, "Riverbed", LocationCategory.NATURE, -290f, 0f, 430f, (PI / 2).toFloat(), "Canyon river crossing & steel arch bridge"),
    WorldLocation("gas_station_2", 15, "Gas Station and Car Wash 2", LocationCategory.SERVICE, -460f, 0f, 220f, 0f, "West highway Supercharger & wash station", hasCharger = true),
    WorldLocation("supercar_store", 16, "Supercar Store", LocationCategory.CITY, 115f, 0f, -55f, 0f, "Glass flagship EV showroom & rooftop pad", hasLandingPad = true, hasCharger = true),
    WorldLocation("mountain_path", 17, "Mountain Path", LocationCategory.NATURE, 560f, 22f, -310f, (-PI / 3).toFloat(), "Alpine switchbacks & high aerial ridge", hasLandingPad = true),
    WorldLocation("ring_road", 18, "Ring Road", LocationCategory.TRANSPORT, 310f, 0f, 0f, 0f, "High-speed circular metropolitan beltway"),
    WorldLocation("racing_track", 19, "Racing Track", LocationCategory.LEISURE, -520f, 0f, 360f, 0f, "FIA-style asphalt racing circuit & pit lane", hasCharger = true),
    WorldLocation("playground", 20, "Playground", LocationCategory.LEISURE, -130f, 0f, 280f, 0f, "Stunt ramps, green park & aerial hoops"),
    WorldLocation("luxury_villa", 21, "Luxury Villa", LocationCategory.LEISURE, 430f, 0f, 360f, (-PI / 4).toFloat(), "Hillside modern estate with private helipad", hasLandingPad = true, hasCharger = true),
)

data class MissionCheckpoint(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val isAerial: Boolean = false,
    val isLandingZone: Boolean = false,
    val label: String = "Target",
)

data class ActiveMissionState(
    val mode: GameMode,
    val title: String,
    val checkpoints: List<MissionCheckpoint> = emptyList(),
    val currentIndex: Int = 0,
    val elapsedSec: Float = 0f,
    val completed: Boolean = false,
    val score: Int = 0,
    val bestLandingFeedback: String? = null,
)

data class VehicleInputs(
    val throttle: Float = 0f,
    val brake: Float = 0f,
    val steer: Float = 0f,
    val ascend: Float = 0f,
    val descend: Float = 0f,
    val boost: Boolean = false,
)

data class VehicleTelemetry(
    val speedKmh: Int = 0,
    val altitudeM: Int = 0,
    val batteryPct: Int = 96,
    val gear: GearMode = GearMode.D,
    val driveMode: DriveAssistMode = DriveAssistMode.MANUAL,
    val isFlying: Boolean = false,
    val wingDeploy: Float = 0f,
    val engineOn: Boolean = true,
    val headlightsOn: Boolean = true,
    val wipersOn: Boolean = false,
    val seatbeltOn: Boolean = true,
    val leftIndicator: Boolean = false,
    val rightIndicator: Boolean = false,
    val hazardsOn: Boolean = false,
    val hornActive: Boolean = false,
    val steerAngle: Float = 0f,
    val pitchDeg: Int = 0,
    val rollDeg: Int = 0,
    val headingDeg: Int = 0,
    val posX: Float = 4.5f,
    val posY: Float = 0f,
    val posZ: Float = 45f,
    val grounded: Boolean = true,
    val nearestLocation: String = "Driving City Station",
    val chargingActive: Boolean = false,
    val statusBanner: String? = null,
    val cameraMode: CameraMode = CameraMode.REAR_CHASE,
    val fps: Int = 60,
)

fun getTerrainHeight(x: Float, z: Float): Float {
    val distCenter = hypot(x.toDouble(), z.toDouble()).toFloat()
    // Flat urban basin, highways, ring road, and racing circuit
    if (distCenter < 330f ||
        kotlin.math.abs(x) < 42f ||
        kotlin.math.abs(z) < 42f ||
        (x < -420f && z < -360f) ||
        (x < -300f && z > 120f)
    ) {
        return 0f
    }

    // Northeast Mountain Range
    var mountain = 0f
    if (x > 340f && z < -180f) {
        val mFactor = min(1f, (x - 340f) / 380f) * min(1f, (-180f - z) / 380f)
        mountain = mFactor * (32f + 16f * sin(x * 0.015f) * cos(z * 0.015f))
    }

    // Southeast Ocean Bay depression
    if (x > 460f && z > 220f) {
        val seaFactor = min(1f, (x - 460f) / 260f) * min(1f, (z - 220f) / 260f)
        return -seaFactor * 4.5f
    }

    // Gentle countryside hills
    val ruralFactor = min(1f, max(0f, (distCenter - 330f) / 260f))
    val rolling = (sin(x * 0.008f) * cos(z * 0.008f) + 0.35f * sin((x + z) * 0.013f)) * 7f
    return max(0f, ruralFactor * rolling) + mountain
}

fun createMissionForMode(mode: GameMode): ActiveMissionState {
    return when (mode) {
        GameMode.DRIVING_MISSION -> ActiveMissionState(
            mode = mode,
            title = mode.title,
            checkpoints = listOf(
                MissionCheckpoint(0f, 3f, -220f, 18f, label = "North Expressway"),
                MissionCheckpoint(310f, 3f, 0f, 20f, label = "East Ring Road"),
                MissionCheckpoint(115f, 3f, -55f, 18f, isLandingZone = true, label = "Supercar Store"),
            ),
        )
        GameMode.FLYING_MISSION -> ActiveMissionState(
            mode = mode,
            title = mode.title,
            checkpoints = listOf(
                MissionCheckpoint(160f, 55f, -240f, 24f, isAerial = true, label = "Sky Ring Alpha"),
                MissionCheckpoint(540f, 75f, -520f, 26f, isAerial = true, label = "Rocket Pad Orbit"),
                MissionCheckpoint(620f, 5f, 420f, 24f, isLandingZone = true, label = "Ocean Park Pad"),
            ),
        )
        GameMode.AIRPORT_LANDING -> ActiveMissionState(
            mode = mode,
            title = mode.title,
            checkpoints = listOf(
                MissionCheckpoint(-420f, 45f, -560f, 28f, isAerial = true, label = "Glideslope Gate"),
                MissionCheckpoint(-680f, 2f, -560f, 24f, isLandingZone = true, label = "Airport Runway 27"),
            ),
        )
        GameMode.RACING -> ActiveMissionState(
            mode = mode,
            title = mode.title,
            checkpoints = listOf(
                MissionCheckpoint(-520f, 3f, 220f, 22f, label = "Turn 1 Apex"),
                MissionCheckpoint(-660f, 3f, 360f, 22f, label = "Back Straight"),
                MissionCheckpoint(-520f, 3f, 500f, 22f, label = "Hairpin Exit"),
                MissionCheckpoint(-390f, 3f, 360f, 24f, isLandingZone = true, label = "Finish Line"),
            ),
        )
        GameMode.PARKING -> ActiveMissionState(
            mode = mode,
            title = mode.title,
            checkpoints = listOf(
                MissionCheckpoint(-140f, 2f, -75f, 12f, isLandingZone = true, label = "Central EV Bay"),
            ),
        )
        GameMode.DRIVING_SCHOOL -> ActiveMissionState(
            mode = mode,
            title = mode.title,
            checkpoints = listOf(
                MissionCheckpoint(-340f, 3f, -150f, 14f, label = "Slalom Entry"),
                MissionCheckpoint(-280f, 3f, -60f, 14f, label = "Corner Apex"),
                MissionCheckpoint(-340f, 3f, 20f, 14f, isLandingZone = true, label = "Stop Box"),
            ),
        )
        else -> ActiveMissionState(mode = mode, title = mode.title)
    }
}
