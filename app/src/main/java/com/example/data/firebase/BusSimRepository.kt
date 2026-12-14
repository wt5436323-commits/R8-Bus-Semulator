package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.MultiplayerRoom
import com.example.data.model.RoomMessage
import com.example.data.model.RoomPlayer
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class BusSimRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access cloud features.")

    private fun currentDisplayNameFallback(): String {
        val raw = auth.currentUser?.displayName?.trim().orEmpty()
        return if (raw.isNotEmpty()) raw.take(36) else "R8 Driver"
    }

    // ---------------- User Profile ----------------

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to currentDisplayNameFallback(),
                    "balanceBdt" to 50000L,
                    "xp" to 0L,
                    "level" to 1L,
                    "selectedBusId" to "r8_express_ac",
                    "ownedBusIds" to listOf("r8_express_ac"),
                    "liveryColorHex" to "#00E5FF",
                    "completedMissions" to 0L,
                    "distanceKm" to 0.0,
                    "languageCode" to "en",
                    "graphicsQuality" to "MEDIUM",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseBus(profile: UserProfile, busId: String, priceBdt: Long): Result<Unit> {
        if (profile.ownedBusIds.contains(busId)) {
            return updateProfileFields(mapOf("selectedBusId" to busId))
        }
        if (profile.balanceBdt < priceBdt) {
            return Result.failure(IllegalStateException("Insufficient BDT balance"))
        }
        val updatedOwned = (profile.ownedBusIds + busId).distinct().take(20)
        return updateProfileFields(
            mapOf(
                "balanceBdt" to (profile.balanceBdt - priceBdt),
                "ownedBusIds" to updatedOwned,
                "selectedBusId" to busId
            )
        )
    }

    suspend fun recordMissionComplete(
        profile: UserProfile,
        fareBdt: Long,
        xpEarned: Long,
        distanceKm: Double
    ): Result<Unit> {
        val newXp = profile.xp + xpEarned
        val newLevel = (1L + (newXp / 500L)).coerceAtMost(999L)
        return updateProfileFields(
            mapOf(
                "balanceBdt" to (profile.balanceBdt + fareBdt).coerceAtMost(100_000_000L),
                "xp" to newXp.coerceAtMost(100_000_000L),
                "level" to newLevel,
                "completedMissions" to (profile.completedMissions + 1L),
                "distanceKm" to (profile.distanceKm + distanceKm)
            )
        )
    }

    // ---------------- Private Multiplayer Rooms ----------------

    fun observeMyRooms(): Flow<List<MultiplayerRoom>> = flow {
        val uid = requireUserId()
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MultiplayerRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<MultiplayerRoom?> = flow {
        val uid = requireUserId()
        val normalized = normalizeCode(roomCode)
        val path = "rooms/$normalized"
        emitAll(
            db.collection("rooms").document(normalized)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        MultiplayerRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomPlayers(roomCode: String): Flow<List<RoomPlayer>> = flow {
        val uid = requireUserId()
        val normalized = normalizeCode(roomCode)
        val path = "rooms/$normalized/players"
        emitAll(
            db.collection("rooms").document(normalized).collection("players")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        RoomPlayer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomMessages(roomCode: String): Flow<List<RoomMessage>> = flow {
        val uid = requireUserId()
        val normalized = normalizeCode(roomCode)
        val path = "rooms/$normalized/messages"
        emitAll(
            db.collection("rooms").document(normalized).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        RoomMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createRoom(
        roomName: String,
        routeId: String,
        profile: UserProfile
    ): Result<String> {
        val code = generateRoomCode()
        val docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            val safeName = roomName.trim().ifEmpty { "R8 Convoy" }.take(38)
            val roomRef = db.collection("rooms").document(code)
            val playerRef = roomRef.collection("players").document(uid)

            val roomPayload = mapOf(
                "roomCode" to code,
                "hostId" to uid,
                "roomName" to safeName,
                "routeId" to routeId,
                "status" to "LOBBY",
                "maxPlayers" to 6L,
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(roomPayload).await()

            playerRef.set(initialPlayerMap(uid, profile)).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, profile: UserProfile): Result<String> {
        val code = normalizeCode(rawCode)
        if (code.length < 4 || code.length > 12 || !code.matches(Regex("^[A-Z0-9]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 4–12 character room code."))
        }
        val docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room $code not found."))
            }
            val room = snap.toObject(
                MultiplayerRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Room data is invalid."))

            if (room.status == "CLOSED") {
                return Result.failure(IllegalStateException("Room $code is closed."))
            }

            if (!room.memberUids.contains(uid)) {
                if (room.memberUids.size >= room.maxPlayers.toInt()) {
                    return Result.failure(IllegalStateException("Room $code is full."))
                }
                roomRef.update(
                    mapOf(
                        "memberUids" to (room.memberUids + uid).distinct(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            roomRef.collection("players").document(uid)
                .set(initialPlayerMap(uid, profile))
                .await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String): Result<Unit> {
        val code = normalizeCode(roomCode)
        val docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            // Delete own player telemetry first while still a member
            try {
                roomRef.collection("players").document(uid).delete().await()
            } catch (_: Exception) {
                // Ignore if already removed
            }
            val snap = roomRef.get().await()
            if (snap.exists()) {
                val room = snap.toObject(
                    MultiplayerRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (room != null && room.memberUids.contains(uid)) {
                    val remaining = room.memberUids.filterNot { it == uid }
                    roomRef.update(
                        mapOf(
                            "memberUids" to remaining,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoomStatus(roomCode: String, status: String): Result<Unit> {
        val code = normalizeCode(roomCode)
        val docPath = "rooms/$code"
        return try {
            requireUserId()
            db.collection("rooms").document(code).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMyPlayerState(
        roomCode: String,
        displayName: String,
        busId: String,
        liveryColorHex: String,
        readyState: String,
        worldX: Double,
        worldZ: Double,
        headingDeg: Double,
        speedKmh: Double,
        turnSignal: String,
        headlightsOn: Boolean
    ): Result<Unit> {
        val code = normalizeCode(roomCode)
        var docPath = "rooms/$code/players"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(code).collection("players").document(uid)
            docPath = ref.path
            val payload = mapOf(
                "displayName" to displayName.take(38).ifBlank { "Driver" },
                "busId" to busId,
                "liveryColorHex" to liveryColorHex,
                "readyState" to readyState,
                "worldX" to worldX.coerceIn(-99999.0, 99999.0),
                "worldZ" to worldZ.coerceIn(-99999.0, 99999.0),
                "headingDeg" to headingDeg.coerceIn(-360.0, 360.0),
                "speedKmh" to speedKmh.coerceIn(0.0, 220.0),
                "turnSignal" to turnSignal,
                "headlightsOn" to headlightsOn,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(roomCode: String, senderName: String, text: String): Result<Unit> {
        val code = normalizeCode(roomCode)
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return Result.success(Unit)
        var docPath = "rooms/$code/messages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(code).collection("messages").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.take(38).ifBlank { "Driver" },
                    "text" to cleanText.take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun initialPlayerMap(uid: String, profile: UserProfile): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to profile.displayName.take(38).ifBlank { currentDisplayNameFallback() },
        "busId" to profile.selectedBusId,
        "liveryColorHex" to profile.liveryColorHex,
        "readyState" to "WAITING",
        "worldX" to 0.0,
        "worldZ" to 0.0,
        "headingDeg" to 0.0,
        "speedKmh" to 0.0,
        "turnSignal" to "OFF",
        "headlightsOn" to true,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
    }

    private fun normalizeCode(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            append("R8")
            repeat(4) { append(chars.random()) }
        }
    }
}
