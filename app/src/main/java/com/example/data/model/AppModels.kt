package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------- Firestore Models (1:1 parity with firestore.rules) ----------------

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Driver",
    val balanceBdt: Long = 50000L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val selectedBusId: String = "r8_express_ac",
    val ownedBusIds: List<String> = listOf("r8_express_ac"),
    val liveryColorHex: String = "#00E5FF",
    val completedMissions: Long = 0L,
    val distanceKm: Double = 0.0,
    val languageCode: String = "en",
    val graphicsQuality: String = "MEDIUM",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    val roomCode: String = "",
    val hostId: String = "",
    val roomName: String = "",
    val routeId: String = "dhaka_flyover",
    val status: String = "LOBBY",
    val maxPlayers: Long = 6L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    val userId: String = "",
    val displayName: String = "",
    val busId: String = "r8_express_ac",
    val liveryColorHex: String = "#00E5FF",
    val readyState: String = "WAITING",
    val worldX: Double = 0.0,
    val worldZ: Double = 0.0,
    val headingDeg: Double = 0.0,
    val speedKmh: Double = 0.0,
    val turnSignal: String = "OFF",
    val headlightsOn: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// ---------------- Game Domain Models ----------------

enum class GraphicsQuality(val labelEn: String, val labelBn: String, val drawDistance: Float, val maxTraffic: Int) {
    LOW("Low (60 FPS)", "লো (৬০ FPS)", 280f, 5),
    MEDIUM("Medium", "মিডিয়াম", 420f, 8),
    HIGH("High Detail", "হাই ডিটেইল", 580f, 12);

    companion object {
        fun fromRaw(raw: String): GraphicsQuality =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TurnSignal { OFF, LEFT, RIGHT, HAZARD }
enum class GearPosition(val label: String, val maxSpeedKmh: Float, val accelFactor: Float) {
    REVERSE("R", 24f, -0.55f),
    NEUTRAL("N", 0f, 0f),
    DRIVE_1("1", 28f, 1.35f),
    DRIVE_2("2", 52f, 1.05f),
    DRIVE_3("3", 82f, 0.85f),
    DRIVE_4("4", 118f, 0.65f)
}

enum class CameraMode { CHASE, COCKPIT }
enum class WeatherType(val labelEn: String, val labelBn: String) {
    CLEAR("Clear", "পরিষ্কার"),
    RAIN("Monsoon", "বৃষ্টি"),
    FOG("Fog", "কুয়াশা")
}

enum class TimeOfDay(val labelEn: String, val labelBn: String) {
    DAY("Day", "দিন"),
    SUNSET("Dusk", "সন্ধ্যা"),
    NIGHT("Night", "রাত")
}

data class GeoPoint(val lat: Double, val lon: Double)

data class OsmRoadSegment(
    val id: Long,
    val name: String,
    val highwayType: String,
    val isBridge: Boolean,
    val points: List<GeoPoint>
)

data class OsmChunkData(
    val routeId: String,
    val sourceLabel: String,
    val isLiveOsm: Boolean,
    val segments: List<OsmRoadSegment>,
    val chunkCount: Int
)

data class BusSpec(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val operatorTag: String,
    val priceBdt: Long,
    val horsepower: Int,
    val topSpeedKmh: Int,
    val seats: Int,
    val comfortRating: Int,
    val defaultAccentHex: String
)

data class BangladeshRoute(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val division: String,
    val highwayCode: String,
    val distanceKm: Double,
    val difficulty: String,
    val startStop: String,
    val endStop: String,
    val isPilotReady: Boolean,
    val waypoints: List<GeoPoint>,
    val curvatureProfile: List<Float>,
    val bridgeRanges: List<Pair<Float, Float>>
)

data class PassengerMission(
    val id: String,
    val routeId: String,
    val titleEn: String,
    val titleBn: String,
    val passengers: Int,
    val fareBdt: Long,
    val xpReward: Long,
    val distanceKm: Double,
    val timeLimitSec: Int
)

data class DistrictInfo(
    val name: String,
    val division: String,
    val isPilotUnlocked: Boolean
)

data class TrafficVehicle(
    val id: Int,
    val type: String, // "CNG", "CAR", "TRUCK", "BUS"
    var laneOffset: Float, // -1.0 to 1.0 of road half-width
    var worldZ: Float,
    val speedKmh: Float,
    val colorArgb: Long
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object AppTabRoutes {
    const val HOME = "home"
    const val GARAGE = "garage"
    const val MISSIONS = "missions"
    const val MULTIPLAYER = "multiplayer"
    const val SETTINGS = "settings"
    const val DRIVE = "drive"
}

/**
 * Lightweight bilingual UI text helper for English & Bangla readability.
 */
fun tr(lang: String, en: String, bn: String): String = if (lang == "bn") bn else en
