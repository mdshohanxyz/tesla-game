package com.teslaflyingsim.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teslaflyingsim.app.model.CarCustomization
import com.teslaflyingsim.app.model.FlightKitStyle
import com.teslaflyingsim.app.model.GameMode
import com.teslaflyingsim.app.model.GameSettings
import com.teslaflyingsim.app.model.GraphicsQuality
import com.teslaflyingsim.app.model.HEADLIGHT_PRESETS
import com.teslaflyingsim.app.model.LocationCategory
import com.teslaflyingsim.app.model.PAINT_PRESETS
import com.teslaflyingsim.app.model.SpoilerStyle
import com.teslaflyingsim.app.model.TimeOfDayMode
import com.teslaflyingsim.app.model.WHEEL_COLOR_PRESETS
import com.teslaflyingsim.app.model.WORLD_LOCATIONS
import com.teslaflyingsim.app.model.WeatherType
import com.teslaflyingsim.app.model.WheelStyle
import com.teslaflyingsim.app.platform.DeviceRenderProfile

private val DarkPanel = Color(0xD8020617)
private val SlateCard = Color(0xCC0F172A)
private val SkyAccent = Color(0xFF38BDF8)
private val EmeraldAccent = Color(0xFF22C55E)
private val AmberAccent = Color(0xFFF59E0B)

@Composable
fun MainMenuOverlay(
    customization: CarCustomization,
    onStartManualDrive: () -> Unit,
    onStartAutoDrive: () -> Unit,
    onStartFreeFlight: () -> Unit,
    onOpenLocations: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onResetWorld: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xBB020617), Color(0x22020617), Color(0x44020617)),
                ),
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        val isCompactPhone = maxHeight < 430.dp
        val cardWidth = if (maxWidth > 900.dp) 355.dp else 305.dp

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "TESLA FLYING CAR",
                    color = Color.White,
                    fontSize = if (isCompactPhone) 20.sp else 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                )
                Text(
                    text = "OPEN-WORLD DRIVING & FLIGHT SIMULATOR · ${customization.bodyColorName.uppercase()}",
                    color = SkyAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.clickable { onOpenSettings() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Settings", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.clickable { onResetWorld() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Left Action Card (leaves center 3D Tesla clear & unobstructed)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(top = if (isCompactPhone) 46.dp else 64.dp)
                .width(cardWidth)
                .heightIn(max = maxHeight - 66.dp),
            shape = RoundedCornerShape(18.dp),
            color = DarkPanel,
            border = BorderStroke(1.dp, Color(0x3838BDF8)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onStartManualDrive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompactPhone) 42.dp else 46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                ) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Manual Drive", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onStartAutoDrive,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCompactPhone) 38.dp else 42.dp),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text("Auto Drive", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onStartFreeFlight,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCompactPhone) 38.dp else 42.dp),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4338CA)),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Free Flight", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                    }
                }

                MenuSecondaryTile(
                    icon = Icons.Rounded.LocationOn,
                    label = "Select Location (21)",
                    accent = SkyAccent,
                    onClick = onOpenLocations,
                )
                MenuSecondaryTile(
                    icon = Icons.Rounded.Palette,
                    label = "Customize Car",
                    accent = Color(0xFFF43F5E),
                    onClick = onOpenGarage,
                )
                MenuSecondaryTile(
                    icon = Icons.Rounded.SportsScore,
                    label = "Missions & Modes (9)",
                    accent = EmeraldAccent,
                    onClick = onOpenMissions,
                )
            }
        }

        // Bottom-right subtle open-world hint
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd),
            shape = RoundedCornerShape(12.dp),
            color = Color(0x990F172A),
            border = BorderStroke(1.dp, Color(0x26FFFFFF)),
        ) {
            Text(
                text = "21 Locations · VTOL Flight · Dynamic Weather",
                color = Color(0xFFCBD5E1),
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun MenuSecondaryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(11.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenLocations: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8020617)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 420.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xF00F172A),
            border = BorderStroke(1.dp, Color(0x4438BDF8)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("SIMULATION PAUSED", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)

                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyAccent, contentColor = Color(0xFF020617)),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Resume Game", fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRestart,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                    ) {
                        Text("Restart", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                    ) {
                        Text("Settings", color = Color.White)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenGarage,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                    ) {
                        Text("Customize", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onOpenLocations,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                    ) {
                        Text("Locations", color = Color.White)
                    }
                }

                Button(
                    onClick = onMainMenu,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                ) {
                    Text("Exit to Main Menu", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun LocationsModal(
    onSelectLocation: (locationId: String, flyThere: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<LocationCategory?>(null) }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == null) WORLD_LOCATIONS else WORLD_LOCATIONS.filter { it.category == selectedCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBF020617))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xF20F172A),
            border = BorderStroke(1.dp, Color(0x4438BDF8)),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("WORLD LOCATIONS (21)", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Teleport cleanly for driving or high-altitude VTOL entry", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChipItem("All (21)", selectedCategory == null) { selectedCategory = null }
                    LocationCategory.entries.forEach { cat ->
                        FilterChipItem(cat.label, selectedCategory == cat) { selectedCategory = cat }
                    }
                }

                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 230.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filtered, key = { it.id }) { loc ->
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                        ) {
                            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${loc.index}. ${loc.name}",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        loc.category.label,
                                        color = SkyAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(loc.description, color = Color(0xFFCBD5E1), fontSize = 11.sp, maxLines = 2)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (loc.hasCharger) {
                                        Text("EV Charger", color = EmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (loc.hasLandingPad) {
                                        Text("VTOL Pad", color = AmberAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onSelectLocation(loc.id, false) },
                                        modifier = Modifier.weight(1f).height(34.dp),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                    ) {
                                        Text("Drive Here", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Button(
                                        onClick = { onSelectLocation(loc.id, true) },
                                        modifier = Modifier.weight(1f).height(34.dp),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4338CA)),
                                    ) {
                                        Text("Fly Here", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) SkyAccent else Color(0xFF1E293B),
        modifier = Modifier.clickable { onClick() },
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF020617) else Color(0xFFCBD5E1),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarageModal(
    customization: CarCustomization,
    onUpdate: (CarCustomization) -> Unit,
    onDone: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Paint & Tint", "Wheels", "Aero & Flight", "Lights")

    // Bottom dock leaves top & center 3D Tesla visible while customizing live!
    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkPanel,
                border = BorderStroke(1.dp, Color(0x4438BDF8)),
            ) {
                Text(
                    "TESLA STUDIO GARAGE · ${customization.bodyColorName}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkyAccent, contentColor = Color(0xFF020617)),
            ) {
                Text("Save & Back", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xE8020617),
            border = BorderStroke(1.dp, Color(0x4438BDF8)),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChipItem(label, tab == idx) { tab = idx }
                    }
                }

                when (tab) {
                    0 -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PAINT_PRESETS.forEach { preset ->
                                val selected = customization.bodyColorArgb == preset.argb
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.argb))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) SkyAccent else Color(0x66FFFFFF),
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            onUpdate(
                                                customization.copy(
                                                    bodyColorArgb = preset.argb,
                                                    bodyColorName = preset.name,
                                                ),
                                            )
                                        },
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Glass Tint ${(customization.windowTint * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 11.sp, modifier = Modifier.width(120.dp))
                            Slider(
                                value = customization.windowTint,
                                onValueChange = { onUpdate(customization.copy(windowTint = it)) },
                                valueRange = 0.18f..0.62f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = SkyAccent, activeTrackColor = SkyAccent),
                            )
                        }
                    }
                    1 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WheelStyle.entries.forEach { ws ->
                                FilterChipItem(ws.label, customization.wheelStyle == ws) {
                                    onUpdate(customization.copy(wheelStyle = ws))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Rim Finish:", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                            WHEEL_COLOR_PRESETS.forEach { preset ->
                                val selected = customization.wheelColorArgb == preset.argb
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.argb))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) SkyAccent else Color.White, CircleShape)
                                        .clickable { onUpdate(customization.copy(wheelColorArgb = preset.argb)) },
                                )
                            }
                        }
                    }
                    2 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Spoiler:", color = Color(0xFFCBD5E1), fontSize = 11.sp, modifier = Modifier.width(68.dp))
                            SpoilerStyle.entries.forEach { sp ->
                                FilterChipItem(sp.label, customization.spoilerStyle == sp) {
                                    onUpdate(customization.copy(spoilerStyle = sp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Flight Kit:", color = Color(0xFFCBD5E1), fontSize = 11.sp, modifier = Modifier.width(68.dp))
                            FlightKitStyle.entries.forEach { fk ->
                                FilterChipItem(fk.label, customization.flightKit == fk) {
                                    onUpdate(customization.copy(flightKit = fk))
                                }
                            }
                        }
                    }
                    3 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Tesla Matrix Headlights:", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            HEADLIGHT_PRESETS.forEach { preset ->
                                val selected = customization.headlightColorArgb == preset.argb
                                FilterChipItem(preset.name, selected) {
                                    onUpdate(customization.copy(headlightColorArgb = preset.argb))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsModal(
    onStartMode: (GameMode) -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBF020617))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xF20F172A),
            border = BorderStroke(1.dp, Color(0x4438BDF8)),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("GAMEPLAY MODES & MISSIONS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Choose a challenge or explore the open world", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameMode.entries) { mode ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartMode(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0x2838BDF8)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(mode.subtitle, color = Color(0xFFCBD5E1), fontSize = 11.sp)
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = SkyAccent) {
                                    Text(
                                        "Launch",
                                        color = Color(0xFF020617),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsModal(
    settings: GameSettings,
    renderProfile: DeviceRenderProfile,
    onUpdate: (GameSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBF020617))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xF20F172A),
            border = BorderStroke(1.dp, Color(0x4438BDF8)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("SIMULATOR & DEVICE SETTINGS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${renderProfile.deviceLabel} · Render Scale ${(renderProfile.renderScale * 100).toInt()}%" +
                                if (renderProfile.isSamsungDevice) " · Samsung Tuned" else "",
                            color = SkyAccent,
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // Graphics Quality
                SettingOptionRow("Graphics Quality") {
                    GraphicsQuality.entries.forEach { q ->
                        FilterChipItem(q.label, settings.graphicsQuality == q) {
                            onUpdate(settings.copy(graphicsQuality = q))
                        }
                    }
                }

                // Weather
                SettingOptionRow("Weather") {
                    WeatherType.entries.forEach { w ->
                        FilterChipItem(w.label, settings.weather == w) {
                            onUpdate(settings.copy(weather = w))
                        }
                    }
                }

                // Time of Day
                SettingOptionRow("Time of Day") {
                    TimeOfDayMode.entries.forEach { t ->
                        FilterChipItem(t.label, settings.timeOfDay == t) {
                            onUpdate(settings.copy(timeOfDay = t))
                        }
                    }
                }

                // Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Engine & Flight Audio", color = Color.White, fontSize = 13.sp)
                    Switch(
                        checked = settings.audioEnabled,
                        onCheckedChange = { onUpdate(settings.copy(audioEnabled = it)) },
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Master Volume ${(settings.masterVolume * 100).toInt()}%", color = Color(0xFFCBD5E1), fontSize = 12.sp, modifier = Modifier.width(150.dp))
                    Slider(
                        value = settings.masterVolume,
                        onValueChange = { onUpdate(settings.copy(masterVolume = it)) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Steering Sensitivity ${"%.1f".format(settings.steeringSensitivity)}x", color = Color(0xFFCBD5E1), fontSize = 12.sp, modifier = Modifier.width(150.dp))
                    Slider(
                        value = settings.steeringSensitivity,
                        onValueChange = { onUpdate(settings.copy(steeringSensitivity = it)) },
                        valueRange = 0.5f..1.6f,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Flight Auto-Hover Assist", color = Color.White, fontSize = 13.sp)
                    Switch(
                        checked = settings.autoHoverAssist,
                        onCheckedChange = { onUpdate(settings.copy(autoHoverAssist = it)) },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Samsung Battery & Thermal Saver", color = Color.White, fontSize = 13.sp)
                    Switch(
                        checked = settings.samsungBatterySaver,
                        onCheckedChange = { onUpdate(settings.copy(samsungBatterySaver = it)) },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OutlinedButton(onClick = onResetDefaults) {
                        Text("Restore Defaults", color = Color.White)
                    }
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = SkyAccent, contentColor = Color(0xFF020617)),
                    ) {
                        Text("Apply & Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingOptionRow(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = Color(0xFFCBD5E1), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            content()
        }
    }
}
