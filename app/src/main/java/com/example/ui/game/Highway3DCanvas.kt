package com.example.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.data.model.BangladeshRoute
import com.example.data.model.CameraMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.OsmChunkData
import com.example.data.model.RoomPlayer
import com.example.data.model.TimeOfDay
import com.example.data.model.TrafficVehicle
import com.example.data.model.TurnSignal
import com.example.data.model.WeatherType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class RenderSceneState(
    val distanceMeters: Float,
    val lateralOffset: Float, // -1.0 (left edge) .. +1.0 (right edge)
    val speedKmh: Float,
    val steeringAngle: Float, // -1f .. +1f
    val isBraking: Boolean,
    val headlightsOn: Boolean,
    val turnSignal: TurnSignal,
    val blinkOn: Boolean,
    val hornWaveAlpha: Float,
    val cameraMode: CameraMode,
    val weather: WeatherType,
    val timeOfDay: TimeOfDay,
    val graphicsQuality: GraphicsQuality,
    val busAccentColor: Color,
    val route: BangladeshRoute,
    val osmChunk: OsmChunkData?,
    val traffic: List<TrafficVehicle>,
    val remotePlayers: List<RoomPlayer>,
    val frameTimeSec: Float
)

@Composable
fun Highway3DCanvas(
    state: RenderSceneState,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horizonY = h * if (state.cameraMode == CameraMode.COCKPIT) 0.44f else 0.40f

        drawSkyAndAtmosphere(w, h, horizonY, state)
        drawHorizonSkyline(w, horizonY, state)
        drawRoadAndWorld(w, h, horizonY, state, textMeasurer)

        if (state.weather == WeatherType.RAIN) {
            drawRainParticles(w, h, state.frameTimeSec, state.graphicsQuality)
        } else if (state.weather == WeatherType.FOG) {
            drawFogOverlay(w, h, horizonY)
        }

        if (state.hornWaveAlpha > 0.02f) {
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = state.hornWaveAlpha * 0.35f),
                radius = w * (0.28f + (1f - state.hornWaveAlpha) * 0.25f),
                center = Offset(w * 0.5f, h * 0.62f),
                style = Stroke(width = 6f)
            )
        }

        if (state.cameraMode == CameraMode.CHASE) {
            drawPlayerBusChase(w, h, state)
        } else {
            drawCockpitOverlay(w, h, state)
        }

        drawMiniMapRadar(w, h, state)
    }
}

private fun DrawScope.drawSkyAndAtmosphere(
    w: Float,
    h: Float,
    horizonY: Float,
    state: RenderSceneState
) {
    val skyColors = when (state.timeOfDay) {
        TimeOfDay.DAY -> listOf(Color(0xFF0E3A6D), Color(0xFF1E6FB8), Color(0xFF62B8F0))
        TimeOfDay.SUNSET -> listOf(Color(0xFF061124), Color(0xFF122C54), Color(0xFF28558F), Color(0xFF3E6F9E))
        TimeOfDay.NIGHT -> listOf(Color(0xFF020611), Color(0xFF071329), Color(0xFF0E2346))
    }
    drawRect(
        brush = Brush.verticalGradient(skyColors, startY = 0f, endY = horizonY),
        topLeft = Offset.Zero,
        size = Size(w, horizonY + 4f)
    )

    // Sun / Moon glow
    val orbX = w * 0.72f
    val orbY = horizonY * when (state.timeOfDay) {
        TimeOfDay.DAY -> 0.38f
        TimeOfDay.SUNSET -> 0.76f
        TimeOfDay.NIGHT -> 0.34f
    }
    val orbColor = when (state.timeOfDay) {
        TimeOfDay.DAY -> Color(0xFFFFF3C4)
        TimeOfDay.SUNSET -> Color(0xFF00E5FF)
        TimeOfDay.NIGHT -> Color(0xFFD6EAFF)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(orbColor.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(orbX, orbY),
            radius = w * 0.22f
        ),
        radius = w * 0.22f,
        center = Offset(orbX, orbY)
    )
    drawCircle(
        color = orbColor.copy(alpha = if (state.timeOfDay == TimeOfDay.SUNSET) 0.55f else 0.9f),
        radius = if (state.timeOfDay == TimeOfDay.DAY) 26f else 18f,
        center = Offset(orbX, orbY)
    )

    // Ground base below horizon
    val groundColor = when (state.timeOfDay) {
        TimeOfDay.DAY -> Color(0xFF143A2E)
        TimeOfDay.SUNSET -> Color(0xFF0A1D2C)
        TimeOfDay.NIGHT -> Color(0xFF050F1E)
    }
    drawRect(
        color = groundColor,
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )

    // Night stars
    if (state.timeOfDay == TimeOfDay.NIGHT && state.graphicsQuality != GraphicsQuality.LOW) {
        for (i in 0 until 24) {
            val sx = ((i * 197 + 43) % 1000) / 1000f * w
            val sy = ((i * 89 + 17) % 1000) / 1000f * (horizonY * 0.7f)
            val twinkle = 0.35f + 0.55f * abs(sin(state.frameTimeSec * 1.4f + i))
            drawCircle(
                color = Color.White.copy(alpha = twinkle),
                radius = if (i % 4 == 0) 2.2f else 1.3f,
                center = Offset(sx, sy)
            )
        }
    }
}

private fun DrawScope.drawHorizonSkyline(
    w: Float,
    horizonY: Float,
    state: RenderSceneState
) {
    val buildingColor = when (state.timeOfDay) {
        TimeOfDay.DAY -> Color(0xFF1D4063)
        TimeOfDay.SUNSET -> Color(0xFF0B1C36)
        TimeOfDay.NIGHT -> Color(0xFF061022)
    }
    val parallax = (state.distanceMeters * 0.08f) % w
    val count = if (state.graphicsQuality == GraphicsQuality.LOW) 10 else 18
    for (i in -2 until count) {
        val bx = ((i * (w / 10f)) - (parallax % (w / 10f)))
        val bh = 28f + ((i * 53 + 29) and 0x3F).toFloat()
        val bw = 38f + ((i * 31) and 0x1F).toFloat()
        drawRect(
            color = buildingColor,
            topLeft = Offset(bx, horizonY - bh + 2f),
            size = Size(bw, bh)
        )
        if (state.timeOfDay != TimeOfDay.DAY && i % 2 == 0) {
            val winColor = if (i % 4 == 0) Color(0xFF00E5FF).copy(alpha = 0.45f)
            else Color(0xFFFFD166).copy(alpha = 0.35f)
            drawRect(
                color = winColor,
                topLeft = Offset(bx + bw * 0.25f, horizonY - bh + 12f),
                size = Size(bw * 0.18f, 5f)
            )
            drawRect(
                color = winColor,
                topLeft = Offset(bx + bw * 0.58f, horizonY - bh + 20f),
                size = Size(bw * 0.18f, 5f)
            )
        }
    }
}

private fun DrawScope.drawRoadAndWorld(
    w: Float,
    h: Float,
    horizonY: Float,
    state: RenderSceneState,
    textMeasurer: TextMeasurer
) {
    val segLength = 12f
    val maxDist = state.graphicsQuality.drawDistance
    val totalSteps = (maxDist / segLength).toInt().coerceIn(22, 48)
    val baseIndex = (state.distanceMeters / segLength).toInt()
    val fractional = (state.distanceMeters % segLength) / segLength
    val camHeight = if (state.cameraMode == CameraMode.COCKPIT) 2.25f else 3.1f
    val roadBaseHalf = w * 0.62f

    // Precompute projected road slices from far to near (painter's algorithm)
    val roadSlices = ArrayList<RoadSlice>(totalSteps)
    var curveAccum = 0f
    var curveVel = 0f

    for (i in 0 until totalSteps) {
        val segZ = (i + 1 - fractional) * segLength
        val worldZ = (baseIndex + i) * segLength
        val curve = sampleCurvature(state.route, worldZ)
        curveVel += curve * 0.0042f
        curveAccum += curveVel

        val scale = (camHeight / (segZ * 0.085f + 0.55f)).coerceIn(0.02f, 2.2f)
        val sy = horizonY + (h - horizonY) * (scale * 0.44f).coerceIn(0f, 1.05f)
        val centerX = w * 0.5f + (curveAccum * w * 0.45f) - (state.lateralOffset * w * 0.28f * scale)
        val halfWidth = roadBaseHalf * scale * 0.46f
        val isBridge = state.route.bridgeRanges.any { worldZ in it.first..it.second }
        roadSlices.add(RoadSlice(worldZ, segZ, centerX, sy, halfWidth, scale, isBridge, (baseIndex + i)))
    }

    for (i in roadSlices.lastIndex downTo 1) {
        val far = roadSlices[i]
        val near = roadSlices[i - 1]
        if (near.y <= far.y) continue

        // Grass / water shoulder
        val shoulderColor = if (far.isBridge) {
            if (state.timeOfDay == TimeOfDay.DAY) Color(0xFF0E4D78) else Color(0xFF061B36)
        } else {
            val alt = far.index % 2 == 0
            when (state.timeOfDay) {
                TimeOfDay.DAY -> if (alt) Color(0xFF154734) else Color(0xFF1B5740)
                TimeOfDay.SUNSET -> if (alt) Color(0xFF0A2030) else Color(0xFF0E293D)
                TimeOfDay.NIGHT -> if (alt) Color(0xFF061322) else Color(0xFF08192C)
            }
        }
        drawRect(
            color = shoulderColor,
            topLeft = Offset(0f, far.y),
            size = Size(w, near.y - far.y + 1.5f)
        )

        // Asphalt surface
        val asphaltColor = if (far.index % 2 == 0) Color(0xFF182230) else Color(0xFF1F2B3D)
        val roadPath = Path().apply {
            moveTo(far.centerX - far.halfWidth, far.y)
            lineTo(far.centerX + far.halfWidth, far.y)
            lineTo(near.centerX + near.halfWidth, near.y + 1.5f)
            lineTo(near.centerX - near.halfWidth, near.y + 1.5f)
            close()
        }
        drawPath(roadPath, color = asphaltColor)

        // Bridge railings / curbs
        val curbColor = if (far.isBridge) {
            Color(0xFF00E5FF).copy(alpha = 0.65f)
        } else if (far.index % 2 == 0) Color(0xFFCBD5E1) else Color(0xFF2979FF)
        val leftCurb = Path().apply {
            moveTo(far.centerX - far.halfWidth * 1.04f, far.y)
            lineTo(far.centerX - far.halfWidth, far.y)
            lineTo(near.centerX - near.halfWidth, near.y + 1f)
            lineTo(near.centerX - near.halfWidth * 1.04f, near.y + 1f)
            close()
        }
        val rightCurb = Path().apply {
            moveTo(far.centerX + far.halfWidth, far.y)
            lineTo(far.centerX + far.halfWidth * 1.04f, far.y)
            lineTo(near.centerX + near.halfWidth * 1.04f, near.y + 1f)
            lineTo(near.centerX + near.halfWidth, near.y + 1f)
            close()
        }
        drawPath(leftCurb, color = curbColor)
        drawPath(rightCurb, color = curbColor)

        // Highway dashed lane divider
        if (far.index % 2 == 0) {
            val lw = (near.halfWidth * 0.032f).coerceAtLeast(1.4f)
            drawLine(
                color = Color(0xFFE2EEFF).copy(alpha = 0.85f),
                start = Offset(far.centerX, far.y),
                end = Offset(near.centerX, near.y),
                strokeWidth = lw
            )
            // Sub-lanes
            drawLine(
                color = Color(0xFF00E5FF).copy(alpha = 0.28f),
                start = Offset(far.centerX - far.halfWidth * 0.5f, far.y),
                end = Offset(near.centerX - near.halfWidth * 0.5f, near.y),
                strokeWidth = lw * 0.65f
            )
            drawLine(
                color = Color(0xFF00E5FF).copy(alpha = 0.28f),
                start = Offset(far.centerX + far.halfWidth * 0.5f, far.y),
                end = Offset(near.centerX + near.halfWidth * 0.5f, near.y),
                strokeWidth = lw * 0.65f
            )
        }

        // Roadside props: street lamps, low-poly Dhaka buildings, or bridge pylons
        if (far.index % 3 == 0 && far.scale > 0.08f) {
            drawRoadsideProps(far, state)
        }

        // Draw AI traffic vehicles in this slice depth band
        val sliceStartZ = far.worldZ
        val sliceEndZ = far.worldZ + segLength
        for (vehicle in state.traffic) {
            if (vehicle.worldZ in sliceStartZ..sliceEndZ) {
                drawTrafficVehicle(vehicle, far, state)
            }
        }

        // Draw Remote Multiplayer Players' buses in this depth band
        for (player in state.remotePlayers) {
            val pz = player.worldZ.toFloat()
            if (pz in sliceStartZ..sliceEndZ) {
                drawRemotePlayerBus(player, far, textMeasurer)
            }
        }
    }
}

private fun DrawScope.drawRoadsideProps(slice: RoadSlice, state: RenderSceneState) {
    val s = slice.scale
    val leftX = slice.centerX - slice.halfWidth * 1.16f
    val rightX = slice.centerX + slice.halfWidth * 1.16f

    // Streetlight pole
    val poleH = (120f * s).coerceAtLeast(8f)
    val poleW = (4f * s).coerceAtLeast(1.2f)
    drawRect(Color(0xFF334E73), Offset(leftX - poleW / 2f, slice.y - poleH), Size(poleW, poleH))
    drawRect(Color(0xFF334E73), Offset(rightX - poleW / 2f, slice.y - poleH), Size(poleW, poleH))

    if (state.timeOfDay != TimeOfDay.DAY) {
        val glowR = (28f * s).coerceAtLeast(3f)
        val lampColor = if (slice.isBridge) Color(0xFF00E5FF) else Color(0xFFFFD166)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lampColor.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(leftX, slice.y - poleH),
                radius = glowR
            ),
            radius = glowR,
            center = Offset(leftX, slice.y - poleH)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lampColor.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(rightX, slice.y - poleH),
                radius = glowR
            ),
            radius = glowR,
            center = Offset(rightX, slice.y - poleH)
        )
    }

    if (!slice.isBridge && state.graphicsQuality != GraphicsQuality.LOW) {
        // Low-poly roadside buildings / Bangladesh trees
        if (slice.index % 6 == 0) {
            val bw = (90f * s).coerceAtLeast(8f)
            val bh = (150f * s).coerceAtLeast(14f)
            val bColor = Color(0xFF102440)
            drawRect(bColor, Offset(rightX + 26f * s, slice.y - bh), Size(bw, bh))
            drawRect(
                Color(0xFF00E5FF).copy(alpha = 0.25f),
                Offset(rightX + 34f * s, slice.y - bh * 0.72f),
                Size(bw * 0.6f, 6f * s)
            )
            drawRect(bColor, Offset(leftX - bw - 26f * s, slice.y - bh * 0.8f), Size(bw, bh * 0.8f))
        } else {
            // Tropical palm / rain tree
            val trunkH = (56f * s).coerceAtLeast(6f)
            val canopyR = (26f * s).coerceAtLeast(4f)
            val tx = leftX - 28f * s
            drawRect(Color(0xFF3E2F23), Offset(tx - 2f * s, slice.y - trunkH), Size(4f * s, trunkH))
            drawCircle(Color(0xFF14533C), canopyR, Offset(tx, slice.y - trunkH))
        }
    }
}

private fun DrawScope.drawTrafficVehicle(
    vehicle: TrafficVehicle,
    slice: RoadSlice,
    state: RenderSceneState
) {
    val s = slice.scale
    val vx = slice.centerX + vehicle.laneOffset * slice.halfWidth * 0.68f
    val vw = when (vehicle.type) {
        "CNG" -> 42f * s
        "TRUCK" -> 64f * s
        "BUS" -> 68f * s
        else -> 50f * s
    }.coerceAtLeast(8f)
    val vh = when (vehicle.type) {
        "CNG" -> 34f * s
        "TRUCK" -> 58f * s
        "BUS" -> 66f * s
        else -> 32f * s
    }.coerceAtLeast(7f)

    // Shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(vx - vw * 0.52f, slice.y - vh * 0.1f),
        size = Size(vw * 1.04f, vh * 0.22f),
        cornerRadius = CornerRadius(6f * s, 6f * s)
    )

    // Body
    drawRoundRect(
        color = Color(vehicle.colorArgb),
        topLeft = Offset(vx - vw / 2f, slice.y - vh),
        size = Size(vw, vh),
        cornerRadius = CornerRadius(8f * s, 8f * s)
    )

    // Rear window
    drawRoundRect(
        color = Color(0xFF0A1424),
        topLeft = Offset(vx - vw * 0.38f, slice.y - vh * 0.85f),
        size = Size(vw * 0.76f, vh * 0.32f),
        cornerRadius = CornerRadius(4f * s, 4f * s)
    )

    // Brake / tail lights
    val lightSize = (6f * s).coerceAtLeast(2f)
    drawRect(Color(0xFFFF3D57), Offset(vx - vw * 0.42f, slice.y - vh * 0.28f), Size(lightSize * 1.4f, lightSize))
    drawRect(Color(0xFFFF3D57), Offset(vx + vw * 0.26f, slice.y - vh * 0.28f), Size(lightSize * 1.4f, lightSize))

    if (state.timeOfDay != TimeOfDay.DAY) {
        drawCircle(
            Color(0xFFFF3D57).copy(alpha = 0.3f),
            radius = lightSize * 2.2f,
            center = Offset(vx - vw * 0.36f, slice.y - vh * 0.25f)
        )
        drawCircle(
            Color(0xFFFF3D57).copy(alpha = 0.3f),
            radius = lightSize * 2.2f,
            center = Offset(vx + vw * 0.36f, slice.y - vh * 0.25f)
        )
    }
}

private fun DrawScope.drawRemotePlayerBus(
    player: RoomPlayer,
    slice: RoadSlice,
    textMeasurer: TextMeasurer
) {
    val s = slice.scale
    val px = slice.centerX + (player.worldX.toFloat().coerceIn(-1f, 1f)) * slice.halfWidth * 0.65f
    val bw = (74f * s).coerceAtLeast(12f)
    val bh = (68f * s).coerceAtLeast(11f)
    val accent = parseHexColor(player.liveryColorHex, Color(0xFF00E5FF))

    drawRoundRect(
        color = Color(0xFF0F2038),
        topLeft = Offset(px - bw / 2f, slice.y - bh),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(10f * s, 10f * s)
    )
    drawRect(accent, Offset(px - bw * 0.48f, slice.y - bh * 0.55f), Size(bw * 0.96f, bh * 0.14f))
    drawRect(Color(0xFF06101D), Offset(px - bw * 0.4f, slice.y - bh * 0.88f), Size(bw * 0.8f, bh * 0.26f))

    // Floating driver name tag
    val tag = player.displayName.take(14)
    if (s > 0.14f && tag.isNotBlank()) {
        val measured = textMeasurer.measure(
            text = tag,
            style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        )
        val padX = 8f
        val padY = 3f
        val tagX = px - measured.size.width / 2f
        val tagY = slice.y - bh - measured.size.height - 12f
        drawRoundRect(
            color = Color(0xCC061326),
            topLeft = Offset(tagX - padX, tagY - padY),
            size = Size(measured.size.width + padX * 2, measured.size.height + padY * 2),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawText(measured, topLeft = Offset(tagX, tagY))
    }
}

private fun DrawScope.drawPlayerBusChase(w: Float, h: Float, state: RenderSceneState) {
    val busW = w * 0.34f
    val busH = h * 0.24f
    val swayX = state.steeringAngle * 14f
    val cx = w * 0.5f + swayX
    val bottomY = h * 0.89f
    val topY = bottomY - busH

    // Headlight beam forward on road
    if (state.headlightsOn && state.timeOfDay != TimeOfDay.DAY) {
        val beamPath = Path().apply {
            moveTo(cx - busW * 0.42f, topY + busH * 0.65f)
            lineTo(cx - busW * 1.15f, h * 0.46f)
            lineTo(cx + busW * 1.15f, h * 0.46f)
            lineTo(cx + busW * 0.42f, topY + busH * 0.65f)
            close()
        }
        drawPath(
            beamPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x0000E5FF), Color(0x2800E5FF)),
                startY = h * 0.46f,
                endY = topY + busH * 0.65f
            )
        )
    }

    // Ground shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.6f),
        topLeft = Offset(cx - busW * 0.56f, bottomY - 10f),
        size = Size(busW * 1.12f, 26f),
        cornerRadius = CornerRadius(14f, 14f)
    )

    // Wheels
    drawRoundRect(Color(0xFF0A0F18), Offset(cx - busW * 0.44f, bottomY - 22f), Size(busW * 0.16f, 28f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFF0A0F18), Offset(cx + busW * 0.28f, bottomY - 22f), Size(busW * 0.16f, 28f), CornerRadius(6f, 6f))

    // Main Coach Body
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1A2D4A), Color(0xFF0D1B30)),
            startY = topY,
            endY = bottomY
        ),
        topLeft = Offset(cx - busW / 2f, topY),
        size = Size(busW, busH - 8f),
        cornerRadius = CornerRadius(24f, 24f)
    )

    // Livery Accent Stripe
    drawRoundRect(
        color = state.busAccentColor,
        topLeft = Offset(cx - busW * 0.48f, topY + busH * 0.50f),
        size = Size(busW * 0.96f, busH * 0.11f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Rear Panoramic Glass
    drawRoundRect(
        color = Color(0xFF050B16),
        topLeft = Offset(cx - busW * 0.41f, topY + busH * 0.12f),
        size = Size(busW * 0.82f, busH * 0.32f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Cyan roof marker lights
    drawCircle(state.busAccentColor, 4.5f, Offset(cx - busW * 0.26f, topY + 10f))
    drawCircle(state.busAccentColor, 4.5f, Offset(cx, topY + 8f))
    drawCircle(state.busAccentColor, 4.5f, Offset(cx + busW * 0.26f, topY + 10f))

    // Brake / Tail Lights
    val brakeColor = if (state.isBraking) Color(0xFFFF1744) else Color(0xFF991B2C)
    drawRoundRect(brakeColor, Offset(cx - busW * 0.43f, topY + busH * 0.68f), Size(busW * 0.18f, 12f), CornerRadius(4f, 4f))
    drawRoundRect(brakeColor, Offset(cx + busW * 0.25f, topY + busH * 0.68f), Size(busW * 0.18f, 12f), CornerRadius(4f, 4f))
    if (state.isBraking) {
        drawCircle(Color(0xFFFF1744).copy(alpha = 0.45f), 28f, Offset(cx - busW * 0.34f, topY + busH * 0.72f))
        drawCircle(Color(0xFFFF1744).copy(alpha = 0.45f), 28f, Offset(cx + busW * 0.34f, topY + busH * 0.72f))
    }

    // Turn Indicators
    val leftSignalOn = state.blinkOn && (state.turnSignal == TurnSignal.LEFT || state.turnSignal == TurnSignal.HAZARD)
    val rightSignalOn = state.blinkOn && (state.turnSignal == TurnSignal.RIGHT || state.turnSignal == TurnSignal.HAZARD)
    if (leftSignalOn) {
        drawCircle(Color(0xFFFFB300), 9f, Offset(cx - busW * 0.42f, topY + busH * 0.56f))
        drawCircle(Color(0xFFFFB300).copy(alpha = 0.4f), 22f, Offset(cx - busW * 0.42f, topY + busH * 0.56f))
    }
    if (rightSignalOn) {
        drawCircle(Color(0xFFFFB300), 9f, Offset(cx + busW * 0.42f, topY + busH * 0.56f))
        drawCircle(Color(0xFFFFB300).copy(alpha = 0.4f), 22f, Offset(cx + busW * 0.42f, topY + busH * 0.56f))
    }

    // R8 Rear Badge
    drawRoundRect(
        color = state.busAccentColor.copy(alpha = 0.9f),
        topLeft = Offset(cx - 20f, topY + busH * 0.72f),
        size = Size(40f, 14f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

private fun DrawScope.drawCockpitOverlay(w: Float, h: Float, state: RenderSceneState) {
    // Windshield pillar frames
    val frameColor = Color(0xFF060E1B)
    drawRect(frameColor, Offset.Zero, Size(w * 0.055f, h))
    drawRect(frameColor, Offset(w * 0.945f, 0f), Size(w * 0.055f, h))
    drawRect(frameColor, Offset.Zero, Size(w, h * 0.06f))

    // Dashboard curve
    val dashTop = h * 0.70f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF0E1D34), Color(0xFF060D1A)),
            startY = dashTop,
            endY = h
        ),
        topLeft = Offset(0f, dashTop),
        size = Size(w, h - dashTop),
        cornerRadius = CornerRadius(24f, 24f)
    )
    // Cyan ambient dashboard strip
    drawLine(
        color = state.busAccentColor.copy(alpha = 0.7f),
        start = Offset(w * 0.08f, dashTop + 10f),
        end = Offset(w * 0.92f, dashTop + 10f),
        strokeWidth = 3f
    )

    // Animated wiper blades in rain
    if (state.weather == WeatherType.RAIN) {
        val sweep = sin(state.frameTimeSec * 4.5f) * 0.65f
        val pivotX = w * 0.35f
        val pivotY = dashTop + 4f
        rotate(degrees = sweep * 55f, pivot = Offset(pivotX, pivotY)) {
            drawLine(Color(0xFF1F2B3D), Offset(pivotX, pivotY), Offset(pivotX + 12f, pivotY - h * 0.28f), strokeWidth = 6f)
        }
    }

    // Steering Wheel
    val wheelCx = w * 0.5f
    val wheelCy = h * 0.87f
    val wheelR = (w * 0.17f).coerceAtMost(115f)
    rotate(degrees = state.steeringAngle * 42f, pivot = Offset(wheelCx, wheelCy)) {
        drawCircle(Color(0xFF1E2E47), wheelR, Offset(wheelCx, wheelCy), style = Stroke(width = 20f))
        drawCircle(state.busAccentColor.copy(alpha = 0.65f), wheelR, Offset(wheelCx, wheelCy), style = Stroke(width = 3f))
        drawLine(Color(0xFF1E2E47), Offset(wheelCx - wheelR, wheelCy), Offset(wheelCx + wheelR, wheelCy), strokeWidth = 16f)
        drawLine(Color(0xFF1E2E47), Offset(wheelCx, wheelCy), Offset(wheelCx, wheelCy + wheelR), strokeWidth = 16f)
        drawCircle(Color(0xFF0A1628), wheelR * 0.24f, Offset(wheelCx, wheelCy))
        drawCircle(state.busAccentColor, wheelR * 0.08f, Offset(wheelCx, wheelCy))
    }
}

private fun DrawScope.drawRainParticles(
    w: Float,
    h: Float,
    t: Float,
    quality: GraphicsQuality
) {
    val count = if (quality == GraphicsQuality.LOW) 24 else 48
    for (i in 0 until count) {
        val rx = ((i * 173 + t * 140f) % w)
        val ry = ((i * 229 + t * 980f) % h)
        drawLine(
            color = Color(0xFFB3E5FC).copy(alpha = 0.35f),
            start = Offset(rx, ry),
            end = Offset(rx - 7f, ry + 26f),
            strokeWidth = 1.6f
        )
    }
}

private fun DrawScope.drawFogOverlay(w: Float, h: Float, horizonY: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x00A7C7E7), Color(0x8894B4D4), Color(0x00A7C7E7)),
            startY = horizonY - 40f,
            endY = horizonY + 240f
        ),
        topLeft = Offset(0f, horizonY - 40f),
        size = Size(w, 280f)
    )
}

private fun DrawScope.drawMiniMapRadar(w: Float, h: Float, state: RenderSceneState) {
    val mapSize = (w * 0.23f).coerceIn(82f, 118f)
    val left = w - mapSize - 18f
    val top = 96f

    drawRoundRect(
        color = Color(0xCC061326),
        topLeft = Offset(left, top),
        size = Size(mapSize, mapSize),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = Color(0xFF00E5FF).copy(alpha = 0.45f),
        topLeft = Offset(left, top),
        size = Size(mapSize, mapSize),
        cornerRadius = CornerRadius(14f, 14f),
        style = Stroke(width = 1.8f)
    )

    // Draw OSM or route polyline inside radar
    val pts = state.osmChunk?.segments?.firstOrNull()?.points ?: state.route.waypoints
    if (pts.size >= 2) {
        val minLat = pts.minOf { it.lat }
        val maxLat = (pts.maxOf { it.lat }).coerceAtLeast(minLat + 0.001)
        val minLon = pts.minOf { it.lon }
        val maxLon = (pts.maxOf { it.lon }).coerceAtLeast(minLon + 0.001)
        val pad = 16f
        val path = Path()
        pts.forEachIndexed { idx, p ->
            val mx = left + pad + ((p.lon - minLon) / (maxLon - minLon)).toFloat() * (mapSize - pad * 2)
            val my = top + mapSize - pad - ((p.lat - minLat) / (maxLat - minLat)).toFloat() * (mapSize - pad * 2)
            if (idx == 0) path.moveTo(mx, my) else path.lineTo(mx, my)
        }
        drawPath(path, Color(0xFF2979FF), style = Stroke(width = 4f))

        // Player dot interpolated along route
        val progress = (state.distanceMeters / (state.route.distanceKm.toFloat() * 1000f)).coerceIn(0f, 1f)
        val segF = progress * (pts.size - 1)
        val i0 = segF.toInt().coerceIn(0, pts.lastIndex)
        val i1 = (i0 + 1).coerceIn(0, pts.lastIndex)
        val f = segF - i0
        val lat = pts[i0].lat + (pts[i1].lat - pts[i0].lat) * f
        val lon = pts[i0].lon + (pts[i1].lon - pts[i0].lon) * f
        val px = left + pad + ((lon - minLon) / (maxLon - minLon)).toFloat() * (mapSize - pad * 2)
        val py = top + mapSize - pad - ((lat - minLat) / (maxLat - minLat)).toFloat() * (mapSize - pad * 2)
        drawCircle(Color(0xFF00E5FF), 5f, Offset(px, py))

        // Remote multiplayer dots
        for (rp in state.remotePlayers) {
            val rpProgress = (rp.worldZ / (state.route.distanceKm * 1000.0)).coerceIn(0.0, 1.0).toFloat()
            val ri = (rpProgress * (pts.size - 1)).toInt().coerceIn(0, pts.lastIndex)
            val rpx = left + pad + ((pts[ri].lon - minLon) / (maxLon - minLon)).toFloat() * (mapSize - pad * 2)
            val rpy = top + mapSize - pad - ((pts[ri].lat - minLat) / (maxLat - minLat)).toFloat() * (mapSize - pad * 2)
            drawCircle(Color(0xFF00E676), 4f, Offset(rpx, rpy))
        }
    }
}

private fun sampleCurvature(route: BangladeshRoute, worldZ: Float): Float {
    val profile = route.curvatureProfile
    if (profile.isEmpty()) return 0f
    val span = 320f
    val idx = (worldZ / span).toInt().mod(profile.size)
    val nextIdx = (idx + 1).mod(profile.size)
    val frac = ((worldZ % span) / span).coerceIn(0f, 1f)
    return profile[idx] + (profile[nextIdx] - profile[idx]) * frac
}

private data class RoadSlice(
    val worldZ: Float,
    val distZ: Float,
    val centerX: Float,
    val y: Float,
    val halfWidth: Float,
    val scale: Float,
    val isBridge: Boolean,
    val index: Int
)

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}
