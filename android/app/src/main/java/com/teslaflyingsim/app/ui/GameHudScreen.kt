package com.teslaflyingsim.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teslaflyingsim.app.model.ActiveMissionState
import com.teslaflyingsim.app.model.DriveAssistMode
import com.teslaflyingsim.app.model.GearMode
import com.teslaflyingsim.app.model.VehicleTelemetry
import com.teslaflyingsim.app.model.WORLD_HALF_SIZE
import com.teslaflyingsim.app.model.WORLD_LOCATIONS

private val HudGlass = Color(0xBF020617)
private val HudBorder = Color(0x3838BDF8)
private val HudSky = Color(0xFF38BDF8)
private val HudEmerald = Color(0xFF22C55E)
private val HudRed = Color(0xFFEF4444)
private val HudAmber = Color(0xFFF59E0B)

@Composable
fun GameHudScreen(
    telemetry: VehicleTelemetry,
    mission: ActiveMissionState?,
    audioEnabled: Boolean,
    onSetGear: (GearMode) -> Unit,
    onSetDriveMode: (DriveAssistMode) -> Unit,
    onToggleFlight: () -> Unit,
    onSteerLeftPress: (Boolean) -> Unit,
    onSteerRightPress: (Boolean) -> Unit,
    onSteerWheelDrag: (Float) -> Unit,
    onGasPress: (Boolean) -> Unit,
    onBrakePress: (Boolean) -> Unit,
    onAscendPress: (Boolean) -> Unit,
    onDescendPress: (Boolean) -> Unit,
    onHornPress: (Boolean) -> Unit,
    onToggleEngine: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleWipers: () -> Unit,
    onToggleSeatbelt: () -> Unit,
    onToggleLeftIndicator: () -> Unit,
    onToggleRightIndicator: () -> Unit,
    onToggleHazards: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleAudio: () -> Unit,
    onOpenLocations: () -> Unit,
    onOpenGarage: () -> Unit,
    onPause: () -> Unit,
    onMirrorBoundsNormalized: (Float, Float, Float, Float) -> Unit,
    onClearAllInputs: () -> Unit,
) {
    DisposableEffect(Unit) {
        onDispose { onClearAllInputs() }
    }

    var rootWidthPx by remember { mutableIntStateOf(1280) }
    var rootHeightPx by remember { mutableIntStateOf(720) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootWidthPx = coords.size.width.coerceAtLeast(1)
                rootHeightPx = coords.size.height.coerceAtLeast(1)
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val isCompactPhone = maxHeight < 430.dp
        val isNarrowPhone = maxWidth < 740.dp
        val wheelSize = if (isCompactPhone) 84.dp else 108.dp
        val mapSize = if (isCompactPhone) 66.dp else 88.dp

        // ─── TOP ROW: Speed/Battery + Rear Mirror Frame + Top-Right Buttons ───
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left Telemetry Cluster
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HudGlass,
                border = BorderStroke(1.dp, HudBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "${telemetry.speedKmh}",
                            color = Color.White,
                            fontSize = if (isCompactPhone) 20.sp else 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text("km/h", color = Color(0xFF94A3B8), fontSize = 9.sp)
                    }
                    Column {
                        Text(
                            text = if (telemetry.isFlying) "ALT ${telemetry.altitudeM}m" else "ROAD",
                            color = if (telemetry.isFlying) HudSky else HudEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = telemetry.nearestLocation,
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(if (isNarrowPhone) 84.dp else 110.dp),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = if (telemetry.chargingActive) HudEmerald else if (telemetry.batteryPct < 20) HudRed else HudSky,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                "${telemetry.batteryPct}%",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            if (telemetry.chargingActive) "CHARGING" else "${telemetry.fps} FPS",
                            color = if (telemetry.chargingActive) HudEmerald else Color(0xFF94A3B8),
                            fontSize = 9.sp,
                        )
                    }
                }
            }

            // Center Rear-View Mirror Bezel + Status Banner / Mission Strip
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Transparent bezel aligned over OpenGL scissor rear-view mirror region
                Box(
                    modifier = Modifier
                        .width(maxWidth * 0.20f)
                        .height(maxHeight * 0.12f)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            val rw = rootWidthPx.toFloat().coerceAtLeast(1f)
                            val rh = rootHeightPx.toFloat().coerceAtLeast(1f)
                            onMirrorBoundsNormalized(b.left / rw, b.top / rh, b.width / rw, b.height / rh)
                        }
                        .border(1.5.dp, Color(0xAA38BDF8), RoundedCornerShape(8.dp)),
                ) {
                    Text(
                        "REAR MIRROR",
                        color = Color(0xCCFFFFFF),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .background(Color(0x66020617), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }

                if (telemetry.statusBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0xDD0F172A),
                        border = BorderStroke(1.dp, HudSky),
                    ) {
                        Text(
                            text = telemetry.statusBanner,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else if (mission != null && mission.checkpoints.isNotEmpty() && !mission.completed) {
                    val cp = mission.checkpoints.getOrNull(mission.currentIndex)
                    if (cp != null) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = HudGlass,
                            border = BorderStroke(1.dp, HudEmerald),
                        ) {
                            Text(
                                "${mission.title}: ${mission.currentIndex + 1}/${mission.checkpoints.size} · ${cp.label}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Right Utility Icons (Camera, Map, Audio, Pause)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HudTopButton(
                    Icons.Rounded.CameraAlt,
                    if (isNarrowPhone) null else telemetry.cameraMode.label,
                    onClick = onCycleCamera,
                )
                HudTopButton(Icons.Rounded.Map, "21", onClick = onOpenLocations)
                HudTopButton(
                    if (audioEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    null,
                    onClick = onToggleAudio,
                )
                HudTopButton(Icons.Rounded.Pause, null, accent = HudAmber, onClick = onPause)
            }
        }

        // ─── LEFT FLANK: P/R/N/D Gears + Rotatable Steering Wheel + Left/Right Steer ───
        Row(
            modifier = Modifier.align(Alignment.BottomStart),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // Gear Selector Column
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HudGlass,
                border = BorderStroke(1.dp, HudBorder),
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    GearMode.entries.forEach { g ->
                        val active = telemetry.gear == g
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) (if (g == GearMode.R) HudRed else HudSky) else Color(0xFF1E293B),
                            modifier = Modifier
                                .size(if (isCompactPhone) 30.dp else 34.dp)
                                .clickable { onSetGear(g) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    g.name,
                                    color = if (active) Color(0xFF020617) else Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Draggable Tesla Yoke Steering Wheel + Left/Right Touch Buttons
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InteractiveSteeringWheel(
                    size = wheelSize,
                    steerAngle = telemetry.steerAngle,
                    onSteerDrag = onSteerWheelDrag,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HoldTouchButton(
                        width = if (isCompactPhone) 54.dp else 62.dp,
                        height = if (isCompactPhone) 42.dp else 48.dp,
                        color = HudGlass,
                        border = HudBorder,
                        onPressChange = onSteerLeftPress,
                    ) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Steer Left", tint = Color.White)
                    }
                    HoldTouchButton(
                        width = if (isCompactPhone) 54.dp else 62.dp,
                        height = if (isCompactPhone) 42.dp else 48.dp,
                        color = HudGlass,
                        border = HudBorder,
                        onPressChange = onSteerRightPress,
                    ) {
                        Icon(Icons.Rounded.ArrowForward, contentDescription = "Steer Right", tint = Color.White)
                    }
                }
            }
        }

        // ─── BOTTOM CENTER UTILITY DOCK ───
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter),
            shape = RoundedCornerShape(13.dp),
            color = HudGlass,
            border = BorderStroke(1.dp, HudBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmallToggleChip("ENG", telemetry.engineOn, HudEmerald, onToggleEngine)
                SmallToggleChip("LGT", telemetry.headlightsOn, HudSky, onToggleHeadlights)
                HoldTouchButton(
                    width = 48.dp,
                    height = 32.dp,
                    color = if (telemetry.hornActive) HudAmber else Color(0xFF1E293B),
                    border = Color(0x33FFFFFF),
                    onPressChange = onHornPress,
                ) {
                    Text("HORN", color = if (telemetry.hornActive) Color(0xFF020617) else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                SmallToggleChip("WIP", telemetry.wipersOn, HudSky, onToggleWipers)
                SmallToggleChip("BELT", telemetry.seatbeltOn, HudEmerald, onToggleSeatbelt)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier.clickable { onOpenGarage() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = "Customize", tint = Color(0xFFF43F5E), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // ─── RIGHT FLANK: Indicators + Mini-Map + Manual/Auto + Flight/Climb + Brake/Gas ───
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Turn Signals + Mini-Map
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallToggleChip("◀", telemetry.leftIndicator, HudAmber, onToggleLeftIndicator)
                        SmallToggleChip("▲", telemetry.hazardsOn, HudRed, onToggleHazards)
                        SmallToggleChip("▶", telemetry.rightIndicator, HudAmber, onToggleRightIndicator)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallToggleChip(
                            "MANUAL",
                            telemetry.driveMode == DriveAssistMode.MANUAL,
                            HudSky,
                            { onSetDriveMode(DriveAssistMode.MANUAL) },
                        )
                        SmallToggleChip(
                            "AUTO",
                            telemetry.driveMode == DriveAssistMode.AUTO,
                            HudEmerald,
                            { onSetDriveMode(DriveAssistMode.AUTO) },
                        )
                    }
                }

                LiveWorldMiniMap(
                    size = mapSize,
                    telemetry = telemetry,
                    mission = mission,
                    onClick = onOpenLocations,
                )
            }

            // Flight Controls + Pedals
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                // Flight Transform + Ascend/Descend
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (telemetry.isFlying) Color(0xFF4338CA) else Color(0xFF1E293B),
                        border = BorderStroke(1.dp, if (telemetry.isFlying) HudSky else HudBorder),
                        modifier = Modifier
                            .width(if (isCompactPhone) 72.dp else 82.dp)
                            .height(34.dp)
                            .clickable { onToggleFlight() },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Flight, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (telemetry.isFlying) "FLY ON" else "FLIGHT",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HoldTouchButton(
                            width = if (isCompactPhone) 34.dp else 39.dp,
                            height = if (isCompactPhone) 44.dp else 52.dp,
                            color = HudGlass,
                            border = HudBorder,
                            onPressChange = onAscendPress,
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Ascend", tint = HudSky, modifier = Modifier.size(18.dp))
                        }
                        HoldTouchButton(
                            width = if (isCompactPhone) 34.dp else 39.dp,
                            height = if (isCompactPhone) 44.dp else 52.dp,
                            color = HudGlass,
                            border = HudBorder,
                            onPressChange = onDescendPress,
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Descend / Land", tint = HudAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Multi-touch BRAKE & GAS Pedals
                HoldTouchButton(
                    width = if (isCompactPhone) 58.dp else 68.dp,
                    height = if (isCompactPhone) 68.dp else 84.dp,
                    color = Color(0xCC7F1D1D),
                    border = Color(0xFFEF4444),
                    onPressChange = onBrakePress,
                ) {
                    Text("BRAKE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }

                HoldTouchButton(
                    width = if (isCompactPhone) 64.dp else 76.dp,
                    height = if (isCompactPhone) 82.dp else 102.dp,
                    color = Color(0xCC065F46),
                    border = Color(0xFF22C55E),
                    onPressChange = onGasPress,
                ) {
                    Text("GAS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun HudTopButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    accent: Color = Color.White,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = HudGlass,
        border = BorderStroke(1.dp, HudBorder),
        modifier = Modifier.clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            if (!label.isNullOrEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SmallToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) activeColor else Color(0xFF1E293B),
        modifier = Modifier
            .height(32.dp)
            .clickable { onClick() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Text(
                text = label,
                color = if (active) Color(0xFF020617) else Color(0xFFCBD5E1),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun HoldTouchButton(
    width: Dp,
    height: Dp,
    color: Color,
    border: Color,
    onPressChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color,
        border = BorderStroke(1.5.dp, border),
        modifier = Modifier
            .width(width)
            .height(height)
            .pointerInput(width, height) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChange(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        onPressChange(false)
                    }
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun InteractiveSteeringWheel(
    size: Dp,
    steerAngle: Float,
    onSteerDrag: (Float) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = HudGlass,
        border = BorderStroke(1.5.dp, HudBorder),
        modifier = Modifier
            .size(size)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var lastX = down.position.x
                    var currentSteer = 0f
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                break
                            }
                            val dx = change.position.x - lastX
                            lastX = change.position.x
                            currentSteer = (currentSteer + dx / (this.size.width * 0.44f)).coerceIn(-1f, 1f)
                            onSteerDrag(currentSteer)
                            change.consume()
                        }
                    } finally {
                        onSteerDrag(0f)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val r = this.size.minDimension * 0.5f
            val c = center
            rotate(degrees = steerAngle * 95f, pivot = c) {
                drawCircle(color = Color(0xFFE2E8F0), radius = r, style = Stroke(width = 7f))
                drawCircle(color = HudSky, radius = r * 0.24f)
                drawLine(Color(0xFF94A3B8), Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 6f)
                drawLine(Color(0xFF94A3B8), c, Offset(c.x, c.y + r), strokeWidth = 6f)
                drawLine(HudRed, Offset(c.x, c.y - r), Offset(c.x, c.y - r + 10f), strokeWidth = 6f)
            }
        }
    }
}

@Composable
private fun LiveWorldMiniMap(
    size: Dp,
    telemetry: VehicleTelemetry,
    mission: ActiveMissionState?,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HudGlass,
        border = BorderStroke(1.dp, HudBorder),
        modifier = Modifier
            .size(size)
            .clickable { onClick() },
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val w = this.size.width
            val h = this.size.height
            fun mapX(wx: Float) = ((wx + WORLD_HALF_SIZE) / (WORLD_HALF_SIZE * 2f)) * w
            fun mapZ(wz: Float) = ((wz + WORLD_HALF_SIZE) / (WORLD_HALF_SIZE * 2f)) * h

            // Highways cross + ring road
            drawLine(Color(0x44CBD5E1), Offset(mapX(0f), 0f), Offset(mapX(0f), h), strokeWidth = 2f)
            drawLine(Color(0x44CBD5E1), Offset(0f, mapZ(0f)), Offset(w, mapZ(0f)), strokeWidth = 2f)
            drawCircle(
                color = Color(0x44CBD5E1),
                radius = (310f / (WORLD_HALF_SIZE * 2f)) * w,
                center = Offset(mapX(0f), mapZ(0f)),
                style = Stroke(width = 1.5f),
            )

            // 21 Location dots
            for (loc in WORLD_LOCATIONS) {
                drawCircle(
                    color = if (loc.hasCharger) HudEmerald else Color(0xFF94A3B8),
                    radius = 2.2f,
                    center = Offset(mapX(loc.x), mapZ(loc.z)),
                )
            }

            // Active Mission Checkpoint
            val cp = mission?.takeIf { !it.completed }?.checkpoints?.getOrNull(mission.currentIndex)
            if (cp != null) {
                drawCircle(
                    color = HudAmber,
                    radius = 5f,
                    center = Offset(mapX(cp.x), mapZ(cp.z)),
                )
            }

            // Player directional triangle
            val px = mapX(telemetry.posX)
            val py = mapZ(telemetry.posZ)
            rotate(degrees = telemetry.headingDeg.toFloat(), pivot = Offset(px, py)) {
                val path = Path().apply {
                    moveTo(px, py - 6f)
                    lineTo(px + 4.5f, py + 4.5f)
                    lineTo(px - 4.5f, py + 4.5f)
                    close()
                }
                drawPath(path, color = HudSky)
            }
        }
    }
}
