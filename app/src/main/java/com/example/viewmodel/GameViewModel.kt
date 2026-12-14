package com.example.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.BusSimRepository
import com.example.data.model.BangladeshCatalog
import com.example.data.model.BangladeshRoute
import com.example.data.model.CameraMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.MultiplayerRoom
import com.example.data.model.OsmChunkData
import com.example.data.model.PassengerMission
import com.example.data.model.RoomMessage
import com.example.data.model.RoomPlayer
import com.example.data.model.TimeOfDay
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WeatherType
import com.example.data.osm.OsmRoadRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val currentUserId: String,
    private val repository: BusSimRepository?,
    private val osmRepository: OsmRoadRepository,
    appContext: Context
) : ViewModel() {

    private val _localProfile = MutableStateFlow(
        UserProfile(userId = currentUserId, displayName = "R8 Driver")
    )

    private val _selectedRoute = MutableStateFlow(BangladeshCatalog.pilotRoutes.first())
    val selectedRoute: StateFlow<BangladeshRoute> = _selectedRoute.asStateFlow()

    private val _activeMission = MutableStateFlow<PassengerMission?>(null)
    val activeMission: StateFlow<PassengerMission?> = _activeMission.asStateFlow()

    private val _osmChunk = MutableStateFlow<OsmChunkData?>(null)
    val osmChunk: StateFlow<OsmChunkData?> = _osmChunk.asStateFlow()

    private val _osmLoading = MutableStateFlow(false)
    val osmLoading: StateFlow<Boolean> = _osmLoading.asStateFlow()

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    private val _weather = MutableStateFlow(WeatherType.CLEAR)
    val weather: StateFlow<WeatherType> = _weather.asStateFlow()

    private val _timeOfDay = MutableStateFlow(TimeOfDay.SUNSET)
    val timeOfDay: StateFlow<TimeOfDay> = _timeOfDay.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.CHASE)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isBusyAction = MutableStateFlow(false)
    val isBusyAction: StateFlow<Boolean> = _isBusyAction.asStateFlow()

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = false
        }
    }

    val profileState: StateFlow<UiState<UserProfile>> = if (repository == null) {
        _localProfile.map { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(_localProfile.value))
    } else {
        repository.observeUserProfile()
            .map<UserProfile?, UiState<UserProfile>> { profile ->
                if (profile != null) UiState.Success(profile) else UiState.Loading
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error(fsError?.message ?: error.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    val myRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> = if (repository == null) {
        MutableStateFlow(UiState.Success(emptyList()))
    } else {
        repository.observeMyRooms()
            .map<List<MultiplayerRoom>, UiState<List<MultiplayerRoom>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error(fsError?.message ?: error.message ?: "Failed to load rooms"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    val activeRoom: StateFlow<MultiplayerRoom?> = _activeRoomCode
        .flatMapLatest { code ->
            if (repository == null || code.isNullOrBlank()) flowOf(null)
            else repository.observeRoom(code).catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val roomPlayers: StateFlow<List<RoomPlayer>> = _activeRoomCode
        .flatMapLatest { code ->
            if (repository == null || code.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomPlayers(code).catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomMessages: StateFlow<List<RoomMessage>> = _activeRoomCode
        .flatMapLatest { code ->
            if (repository == null || code.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomMessages(code).catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var lastTelemetrySentMs = 0L

    init {
        checkInitialConnectivity()
        try {
            connectivityManager?.registerNetworkCallback(
                NetworkRequest.Builder().build(),
                networkCallback
            )
        } catch (_: Exception) {
            // Safe fallback on restricted environments
        }

        if (repository != null) {
            viewModelScope.launch {
                repository.ensureProfileExists()
            }
        }
        loadRouteOsm(_selectedRoute.value)
    }

    private fun checkInitialConnectivity() {
        val active = connectivityManager?.activeNetwork
        val caps = active?.let { connectivityManager?.getNetworkCapabilities(it) }
        _isOnline.value = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ?: true
    }

    fun uid(): String = currentUserId

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectRoute(route: BangladeshRoute, mission: PassengerMission? = null) {
        _selectedRoute.value = route
        _activeMission.value = mission
        loadRouteOsm(route)
    }

    fun clearMission() {
        _activeMission.value = null
    }

    fun loadRouteOsm(route: BangladeshRoute) {
        viewModelScope.launch {
            _osmLoading.value = true
            val chunk = osmRepository.loadRouteChunk(route)
            _osmChunk.value = chunk
            _osmLoading.value = false
        }
    }

    fun cycleWeather() {
        val entries = WeatherType.entries
        _weather.value = entries[(_weather.value.ordinal + 1) % entries.size]
    }

    fun setWeather(w: WeatherType) {
        _weather.value = w
    }

    fun cycleTimeOfDay() {
        val entries = TimeOfDay.entries
        _timeOfDay.value = entries[(_timeOfDay.value.ordinal + 1) % entries.size]
    }

    fun setTimeOfDay(t: TimeOfDay) {
        _timeOfDay.value = t
    }

    fun toggleCameraMode() {
        _cameraMode.value = if (_cameraMode.value == CameraMode.CHASE) CameraMode.COCKPIT else CameraMode.CHASE
    }

    fun currentProfile(): UserProfile =
        (profileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)

    fun updateLanguage(code: String) {
        if (repository == null) {
            _localProfile.value = _localProfile.value.copy(languageCode = code)
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfileFields(mapOf("languageCode" to code))
            if (res.isFailure) {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save language"
            }
        }
    }

    fun updateGraphicsQuality(quality: GraphicsQuality) {
        if (repository == null) {
            _localProfile.value = _localProfile.value.copy(graphicsQuality = quality.name)
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfileFields(mapOf("graphicsQuality" to quality.name))
            if (res.isFailure) {
                _toastMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save graphics"
            }
        }
    }

    fun updateDisplayName(name: String) {
        val clean = name.trim().take(36)
        if (clean.isEmpty()) return
        if (repository == null) {
            _localProfile.value = _localProfile.value.copy(displayName = clean)
            _toastMessage.value = "Driver name updated"
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfileFields(mapOf("displayName" to clean))
            _toastMessage.value = if (res.isSuccess) "Driver name updated" else "Update failed"
        }
    }

    fun updateLiveryColor(hex: String) {
        if (repository == null) {
            _localProfile.value = _localProfile.value.copy(liveryColorHex = hex)
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfileFields(mapOf("liveryColorHex" to hex))
            if (res.isFailure) {
                _toastMessage.value = "Could not save livery color"
            }
        }
    }

    fun buyOrEquipBus(busId: String, priceBdt: Long) {
        val profile = currentProfile()
        if (repository == null) {
            if (profile.ownedBusIds.contains(busId)) {
                _localProfile.value = profile.copy(selectedBusId = busId)
                _toastMessage.value = "Bus equipped!"
            } else if (profile.balanceBdt >= priceBdt) {
                _localProfile.value = profile.copy(
                    balanceBdt = profile.balanceBdt - priceBdt,
                    ownedBusIds = (profile.ownedBusIds + busId).distinct(),
                    selectedBusId = busId
                )
                _toastMessage.value = "New R8 bus unlocked & equipped!"
            } else {
                _toastMessage.value = "Insufficient BDT balance"
            }
            return
        }
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repository.purchaseBus(profile, busId, priceBdt)
            _isBusyAction.value = false
            _toastMessage.value = when {
                res.isSuccess && profile.ownedBusIds.contains(busId) -> "Bus equipped!"
                res.isSuccess -> "New R8 bus unlocked & equipped!"
                else -> res.exceptionOrNull()?.localizedMessage ?: "Purchase failed"
            }
        }
    }

    fun completeTripReward(distanceKm: Double, fareBdt: Long, xpEarned: Long) {
        val profile = currentProfile()
        if (repository == null) {
            val newXp = profile.xp + xpEarned
            _localProfile.value = profile.copy(
                balanceBdt = profile.balanceBdt + fareBdt,
                xp = newXp,
                level = (1L + newXp / 500L).coerceAtMost(999L),
                completedMissions = profile.completedMissions + 1L,
                distanceKm = profile.distanceKm + distanceKm
            )
            return
        }
        viewModelScope.launch {
            val res = repository.recordMissionComplete(profile, fareBdt, xpEarned, distanceKm)
            if (res.isFailure) {
                _toastMessage.value = "Reward sync queued offline"
            }
        }
    }

    // ---------------- Multiplayer ----------------

    fun createPrivateRoom(roomName: String) {
        val repo = repository ?: run {
            _toastMessage.value = "Multiplayer requires app/google-services.json in the APK."
            return
        }
        val profile = currentProfile()
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repo.createRoom(roomName, _selectedRoute.value.id, profile)
            _isBusyAction.value = false
            res.onSuccess { code ->
                _activeRoomCode.value = code
                _toastMessage.value = "Room $code created!"
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to create room"
            }
        }
    }

    fun joinPrivateRoom(roomCode: String) {
        val repo = repository ?: run {
            _toastMessage.value = "Multiplayer requires app/google-services.json in the APK."
            return
        }
        val profile = currentProfile()
        viewModelScope.launch {
            _isBusyAction.value = true
            val res = repo.joinRoom(roomCode, profile)
            _isBusyAction.value = false
            res.onSuccess { code ->
                _activeRoomCode.value = code
                _toastMessage.value = "Joined room $code"
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not join room"
            }
        }
    }

    fun openExistingRoom(roomCode: String) {
        _activeRoomCode.value = roomCode
    }

    fun leaveActiveRoom() {
        val repo = repository ?: return
        val code = _activeRoomCode.value ?: return
        viewModelScope.launch {
            _isBusyAction.value = true
            repo.leaveRoom(code)
            _activeRoomCode.value = null
            _isBusyAction.value = false
            _toastMessage.value = "Left room $code"
        }
    }

    fun toggleReadyState() {
        val repo = repository ?: return
        val code = _activeRoomCode.value ?: return
        val profile = currentProfile()
        val me = roomPlayers.value.firstOrNull { it.userId == currentUserId }
        val next = if (me?.readyState == "READY") "WAITING" else "READY"
        viewModelScope.launch {
            repo.updateMyPlayerState(
                roomCode = code,
                displayName = profile.displayName,
                busId = profile.selectedBusId,
                liveryColorHex = profile.liveryColorHex,
                readyState = next,
                worldX = me?.worldX ?: 0.0,
                worldZ = me?.worldZ ?: 0.0,
                headingDeg = me?.headingDeg ?: 0.0,
                speedKmh = me?.speedKmh ?: 0.0,
                turnSignal = me?.turnSignal ?: "OFF",
                headlightsOn = me?.headlightsOn ?: true
            )
        }
    }

    fun startConvoy() {
        val repo = repository ?: return
        val code = _activeRoomCode.value ?: return
        viewModelScope.launch {
            repo.updateRoomStatus(code, "DRIVING")
        }
    }

    fun sendChatMessage(text: String) {
        val repo = repository ?: return
        val code = _activeRoomCode.value ?: return
        val profile = currentProfile()
        viewModelScope.launch {
            val res = repo.sendMessage(code, profile.displayName, text)
            if (res.isFailure) {
                _toastMessage.value = "Message failed to send"
            }
        }
    }

    /**
     * Throttled live telemetry emitter (~2Hz) so Firestore writes stay fast and quota-friendly.
     */
    fun pushLiveTelemetry(
        worldX: Double,
        worldZ: Double,
        headingDeg: Double,
        speedKmh: Double,
        turnSignal: String,
        headlightsOn: Boolean
    ) {
        val repo = repository ?: return
        val code = _activeRoomCode.value ?: return
        val now = System.currentTimeMillis()
        if (now - lastTelemetrySentMs < 500L) return
        lastTelemetrySentMs = now
        val profile = currentProfile()
        viewModelScope.launch {
            repo.updateMyPlayerState(
                roomCode = code,
                displayName = profile.displayName,
                busId = profile.selectedBusId,
                liveryColorHex = profile.liveryColorHex,
                readyState = "DRIVING",
                worldX = worldX,
                worldZ = worldZ,
                headingDeg = headingDeg,
                speedKmh = speedKmh,
                turnSignal = turnSignal,
                headlightsOn = headlightsOn
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
            // Ignore
        }
    }
}
