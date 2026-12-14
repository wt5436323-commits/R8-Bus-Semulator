package com.example.ui.game

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BangladeshCatalog
import com.example.data.model.GearPosition
import com.example.data.model.GraphicsQuality
import com.example.data.model.TrafficVehicle
import com.example.data.model.TurnSignal
import com.example.data.model.tr
import com.example.ui.theme.BrakeCrimson
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun DriveScreen(
    viewModel: GameViewModel,
    onExit: () -> Unit
) {
    val route by viewModel.selectedRoute.collectAsStateWithLifecycle()
    val mission by viewModel.activeMission.collectAsStateWithLifecycle()
    val osmChunk by viewModel.osmChunk.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val timeOfDay by viewModel.timeOfDay.collectAsStateWithLifecycle()
    val cameraMode by viewModel.cameraMode.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val activeRoomCode by viewModel.activeRoomCode.collectAsStateWithLifecycle()
    val roomPlayers by viewModel.roomPlayers.collectAsStateWithLifecycle()

    val profile = viewModel.currentProfile()
    val lang = profile.languageCode
    val graphics = GraphicsQuality.fromRaw(profile.graphicsQuality)
    val busSpec = remember(profile.selectedBusId) { BangladeshCatalog.getBus(profile.selectedBusId) }
    val accentColor = remember(profile.liveryColorHex) { parseHexColor(profile.liveryColorHex, CyanPrimary) }
    val totalRouteMeters = (route.distanceKm * 1000.0).toFloat()

    var paused by remember { mutableStateOf(false) }
    var tripComplete by remember { mutableStateOf(false) }
    var distanceMeters by remember { mutableFloatStateOf(0f) }
    var lateralOffset by remember { mutableFloatStateOf(0f) }
    var speedKmh by remember { mutableFloatStateOf(0f) }
    var steeringInput by remember { mutableFloatStateOf(0f) }
    var steerLeftHeld by remember { mutableStateOf(false) }
    var steerRightHeld by remember { mutableStateOf(false) }
    var gasHeld by remember { mutableStateOf(false) }
    var brakeHeld by remember { mutableStateOf(false) }
    var gear by remember { mutableStateOf(GearPosition.DRIVE_2) }
    var headlightsOn by remember { mutableStateOf(true) }
    var turnSignal by remember { mutableStateOf(TurnSignal.OFF) }
    var blinkOn by remember { mutableStateOf(false) }
    var hornWaveAlpha by remember { mutableFloatStateOf(0f) }
    var collisionWarning by remember { mutableStateOf(false) }
    var fps by remember { mutableIntStateOf(60) }
    var frameTimeSec by remember { mutableFloatStateOf(0f) }

    val traffic = remember(route.id, graphics) {
        mutableStateListOf<TrafficVehicle>().apply {
            val types = listOf("CNG", "CAR", "TRUCK", "BUS")
            val colors = listOf(0xFF00A86B, 0xFFE2E8F0, 0xFFD97706, 0xFF2979FF, 0xFFEF4444)
            for (i in 0 until graphics.maxTraffic) {
                val lane = if (i % 2 == 0) -0.52f else 0.52f
                add(
                    TrafficVehicle(
                        id = i,
                        type = types[i % types.size],
                        laneOffset = lane,
                        worldZ = 140f + i * 95f,
                        speedKmh = 28f + (i * 7 % 26),
                        colorArgb = colors[i % colors.size]
                    )
                )
            }
        }
    }

    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Exception) {
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                toneGen?.release()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    BackHandler {
        if (tripComplete) {
            onExit()
        } else {
            paused = !paused
        }
    }

    // Turn signal blinker timer
    LaunchedEffect(turnSignal) {
        if (turnSignal == TurnSignal.OFF) {
            blinkOn = false
        } else {
            while (true) {
                blinkOn = !blinkOn
                delay(420L)
            }
        }
    }

    // Smooth 60 FPS driving physics & simulation loop
    LaunchedEffect(paused, tripComplete, route.id) {
        var lastNanos = 0L
        var fpsAccum = 0f
        var fpsFrames = 0
        while (!paused && !tripComplete) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                frameTimeSec += dt

                fpsAccum += dt
                fpsFrames++
                if (fpsAccum >= 0.5f) {
                    fps = (fpsFrames / fpsAccum).toInt().coerceIn(15, 60)
                    fpsAccum = 0f
                    fpsFrames = 0
                }

                // Steering inertia
                val targetSteer = when {
                    steerLeftHeld && !steerRightHeld -> -1f
                    steerRightHeld && !steerLeftHeld -> 1f
                    else -> 0f
                }
                steeringInput += (targetSteer - steeringInput) * (dt * 7.5f).coerceIn(0f, 1f)

                // Longitudinal physics
                val effectiveMax = minOf(gear.maxSpeedKmh, busSpec.topSpeedKmh.toFloat())
                val accel = if (gasHeld && gear != GearPosition.NEUTRAL) {
                    abs(gear.accelFactor) * 28f
                } else {
                    -7.5f // natural engine braking
                }
                val brakeForce = if (brakeHeld) -46f else 0f

                speedKmh = (speedKmh + (accel + brakeForce) * dt).coerceIn(0f, effectiveMax)
                if (gear == GearPosition.NEUTRAL && speedKmh < 1f) speedKmh = 0f

                val dirSign = if (gear == GearPosition.REVERSE) -1f else 1f
                distanceMeters = (distanceMeters + (speedKmh / 3.6f) * dt * dirSign * 1.45f)
                    .coerceIn(0f, totalRouteMeters)

                if (speedKmh > 1f) {
                    lateralOffset = (lateralOffset + steeringInput * (speedKmh / 72f) * dt * 1.35f)
                        .coerceIn(-0.92f, 0.92f)
                }

                // Update AI traffic & simple collision check
                var hit = false
                for (v in traffic) {
                    v.worldZ += (v.speedKmh / 3.6f) * dt
                    if (v.worldZ < distanceMeters - 25f) {
                        v.worldZ = distanceMeters + 360f + (v.id * 42f % 160f)
                    } else if (v.worldZ > distanceMeters + 560f) {
                        v.worldZ = distanceMeters + 240f
                    }
                    val dz = v.worldZ - distanceMeters
                    if (dz in 4f..14f && abs(v.laneOffset - lateralOffset) < 0.28f && speedKmh > 18f) {
                        hit = true
                        speedKmh = (speedKmh * 0.72f).coerceAtLeast(0f)
                    }
                }
                collisionWarning = hit

                if (hornWaveAlpha > 0f) {
                    hornWaveAlpha = (hornWaveAlpha - dt * 2.2f).coerceAtLeast(0f)
                }

                // Throttled live multiplayer position push (~2 Hz)
                if (!activeRoomCode.isNullOrBlank()) {
                    viewModel.pushLiveTelemetry(
                        worldX = lateralOffset.toDouble(),
                        worldZ = distanceMeters.toDouble(),
                        headingDeg = (steeringInput * 12f).toDouble(),
                        speedKmh = speedKmh.toDouble(),
                        turnSignal = turnSignal.name,
                        headlightsOn = headlightsOn
                    )
                }

                // Check trip completion
                if (distanceMeters >= totalRouteMeters - 8f) {
                    tripComplete = true
                    val fare = mission?.fareBdt ?: (route.distanceKm * 4500.0).toLong()
                    val xp = mission?.xpReward ?: (route.distanceKm * 60.0).toLong()
                    viewModel.completeTripReward(route.distanceKm, fare, xp)
                }
            }
        }
    }

    val remotePeers = remember(roomPlayers) {
        roomPlayers.filter { it.userId != viewModel.uid() }
    }

    Box(modifier = Modifier.fillMaxSize().background(NavyVoid)) {
        Highway3DCanvas(
            state = RenderSceneState(
                distanceMeters = distanceMeters,
                lateralOffset = lateralOffset,
                speedKmh = speedKmh,
                steeringAngle = steeringInput,
                isBraking = brakeHeld,
                headlightsOn = headlightsOn,
                turnSignal = turnSignal,
                blinkOn = blinkOn,
                hornWaveAlpha = hornWaveAlpha,
                cameraMode = cameraMode,
                weather = weather,
                timeOfDay = timeOfDay,
                graphicsQuality = graphics,
                busAccentColor = accentColor,
                route = route,
                osmChunk = osmChunk,
                traffic = traffic,
                remotePlayers = remotePeers,
                frameTimeSec = frameTimeSec
            ),
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Telemetry Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyVoid.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${speedKmh.toInt()}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                            color = CyanPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "KM/H",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ElectricBlue.copy(alpha = 0.35f)
                        ) {
                            Text(
                                text = "G:${gear.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Route & OSM Status Pill
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!activeRoomCode.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldReady.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.7f)),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Groups, null, tint = EmeraldReady, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$activeRoomCode (${roomPlayers.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldReady
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavyVoid.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = "$fps FPS • ${if (isOnline) "ONLINE" else "OFFLINE"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) CyanPrimary else SignalAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        onClick = { paused = true },
                        shape = CircleShape,
                        color = NavyVoid.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.size(44.dp).testTag("drive_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Pause, "Pause", tint = TextPrimary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Route progress strip
            val progress = (distanceMeters / totalRouteMeters).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NavyVoid.copy(alpha = 0.65f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${route.startStop} → ${route.endStop}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "${String.format("%.2f", distanceMeters / 1000f)} / ${route.distanceKm} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = CyanPrimary,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                }
            }

            if (collisionWarning) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrakeCrimson.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "TRAFFIC COLLISION — SLOW DOWN", "ট্রাফিক ধাক্কা — গতি কমান"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Bottom Controls Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Quick toggles row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudMiniButton(
                        label = "L",
                        active = turnSignal == TurnSignal.LEFT || turnSignal == TurnSignal.HAZARD,
                        activeColor = SignalAmber,
                        onClick = {
                            turnSignal = if (turnSignal == TurnSignal.LEFT) TurnSignal.OFF else TurnSignal.LEFT
                        }
                    )
                    HudMiniButton(
                        label = "⚠",
                        active = turnSignal == TurnSignal.HAZARD,
                        activeColor = SignalAmber,
                        onClick = {
                            turnSignal = if (turnSignal == TurnSignal.HAZARD) TurnSignal.OFF else TurnSignal.HAZARD
                        }
                    )
                    HudMiniButton(
                        label = "R",
                        active = turnSignal == TurnSignal.RIGHT || turnSignal == TurnSignal.HAZARD,
                        activeColor = SignalAmber,
                        onClick = {
                            turnSignal = if (turnSignal == TurnSignal.RIGHT) TurnSignal.OFF else TurnSignal.RIGHT
                        }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = {
                            hornWaveAlpha = 1f
                            try {
                                toneGen?.startTone(ToneGenerator.TONE_SUP_PIP, 220)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .background(NavyVoid.copy(alpha = 0.8f), CircleShape)
                            .testTag("horn_button")
                    ) {
                        Icon(Icons.Default.Campaign, "Horn", tint = CyanPrimary)
                    }
                    IconButton(
                        onClick = { headlightsOn = !headlightsOn },
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (headlightsOn) CyanPrimary.copy(alpha = 0.28f) else NavyVoid.copy(alpha = 0.8f),
                                CircleShape
                            )
                    ) {
                        Icon(Icons.Default.LightMode, "Headlights", tint = if (headlightsOn) CyanPrimary else TextSecondary)
                    }
                    IconButton(
                        onClick = { viewModel.toggleCameraMode() },
                        modifier = Modifier
                            .size(44.dp)
                            .background(NavyVoid.copy(alpha = 0.8f), CircleShape)
                            .testTag("camera_toggle_button")
                    ) {
                        Icon(Icons.Default.Videocam, "Camera", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = { viewModel.cycleWeather() },
                        modifier = Modifier
                            .size(44.dp)
                            .background(NavyVoid.copy(alpha = 0.8f), CircleShape)
                    ) {
                        Icon(Icons.Default.Cloud, "Weather", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = { viewModel.cycleTimeOfDay() },
                        modifier = Modifier
                            .size(44.dp)
                            .background(NavyVoid.copy(alpha = 0.8f), CircleShape)
                    ) {
                        Icon(Icons.Default.Brightness6, "Day/Night", tint = TextPrimary)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Primary Pedals & Steering Pad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Steering Left / Right buttons
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TouchControlButton(
                        active = steerLeftHeld,
                        color = CyanPrimary,
                        onPressChange = { steerLeftHeld = it },
                        modifier = Modifier.size(width = 68.dp, height = 68.dp).testTag("steer_left_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Steer Left", tint = if (steerLeftHeld) NavyVoid else TextPrimary)
                    }
                    TouchControlButton(
                        active = steerRightHeld,
                        color = CyanPrimary,
                        onPressChange = { steerRightHeld = it },
                        modifier = Modifier.size(width = 68.dp, height = 68.dp).testTag("steer_right_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "Steer Right", tint = if (steerRightHeld) NavyVoid else TextPrimary)
                    }
                }

                // Gear Shift Column
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(GearPosition.REVERSE, GearPosition.DRIVE_1, GearPosition.DRIVE_2, GearPosition.DRIVE_3, GearPosition.DRIVE_4).forEach { g ->
                        val selected = gear == g
                        Surface(
                            onClick = { gear = g },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) CyanPrimary else NavyVoid.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, if (selected) CyanPrimary else Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(width = 32.dp, height = 46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = g.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) NavyVoid else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Brake & Gas Pedals
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TouchControlButton(
                        active = brakeHeld,
                        color = BrakeCrimson,
                        onPressChange = { brakeHeld = it },
                        modifier = Modifier.size(width = 60.dp, height = 74.dp).testTag("brake_pedal")
                    ) {
                        Text(
                            text = tr(lang, "BRK", "ব্রেক"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TouchControlButton(
                        active = gasHeld,
                        color = EmeraldReady,
                        onPressChange = { gasHeld = it },
                        modifier = Modifier.size(width = 68.dp, height = 84.dp).testTag("gas_pedal")
                    ) {
                        Text(
                            text = tr(lang, "GAS", "গ্যাস"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (gasHeld) NavyVoid else EmeraldReady,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = osmChunk?.sourceLabel ?: "© OpenStreetMap contributors • Streaming Pilot Chunk",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary.copy(alpha = 0.75f)
            )
        }

        // Pause Overlay
        if (paused) {
            Box(
                modifier = Modifier.fillMaxSize().background(NavyVoid.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(0.84f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tr(lang, "PAUSED", "বিরতি"),
                            style = MaterialTheme.typography.headlineLarge,
                            color = CyanPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (lang == "bn") route.nameBn else route.nameEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { paused = false },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = NavyVoid),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(tr(lang, "Resume Driving", "চালানো চালিয়ে যান"))
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExit,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(tr(lang, "Exit to Menu", "মেনুতে ফিরুন"), color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Trip Complete Reward Overlay
        if (tripComplete) {
            val fare = mission?.fareBdt ?: (route.distanceKm * 4500.0).toLong()
            val xp = mission?.xpReward ?: (route.distanceKm * 60.0).toLong()
            Box(
                modifier = Modifier.fillMaxSize().background(NavyVoid.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = NavyCard,
                    border = BorderStroke(1.5.dp, EmeraldReady.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(0.88f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.EmojiEvents, null, tint = SignalAmber, modifier = Modifier.size(52.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tr(lang, "ROUTE COMPLETE!", "রুট সম্পন্ন!"),
                            style = MaterialTheme.typography.headlineLarge,
                            color = EmeraldReady
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${route.startStop} → ${route.endStop}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("৳$fare", style = MaterialTheme.typography.headlineMedium, color = CyanPrimary)
                                Text(tr(lang, "FARE EARNED", "ভাড়া"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+$xp XP", style = MaterialTheme.typography.headlineMedium, color = SignalAmber)
                                Text(tr(lang, "DRIVER XP", "এক্সপি"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = {
                                viewModel.clearMission()
                                onExit()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = NavyVoid),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Text(tr(lang, "Collect & Continue", "সংগ্রহ করুন ও চালিয়ে যান"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TouchControlButton(
    active: Boolean,
    color: Color,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) color.copy(alpha = 0.9f) else NavyVoid.copy(alpha = 0.78f),
        border = BorderStroke(1.5.dp, color.copy(alpha = if (active) 1f else 0.55f)),
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    onPressChange(true)
                    try {
                        awaitRelease()
                    } finally {
                        onPressChange(false)
                    }
                }
            )
        }
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun HudMiniButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) activeColor.copy(alpha = 0.3f) else NavyVoid.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.2f)),
        modifier = Modifier.size(width = 40.dp, height = 40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) activeColor else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
