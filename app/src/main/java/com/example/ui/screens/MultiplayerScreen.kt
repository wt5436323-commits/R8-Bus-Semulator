package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BangladeshCatalog
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.tr
import com.example.ui.game.parseHexColor
import com.example.ui.theme.BrakeCrimson
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameViewModel

@Composable
fun MultiplayerScreen(
    viewModel: GameViewModel,
    profile: UserProfile,
    onEnterConvoyDrive: () -> Unit
) {
    val lang = profile.languageCode
    val activeRoomCode by viewModel.activeRoomCode.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val roomPlayers by viewModel.roomPlayers.collectAsStateWithLifecycle()
    val roomMessages by viewModel.roomMessages.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusyAction.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    var roomNameInput by remember { mutableStateOf("Dhaka Friends Convoy") }
    var joinCodeInput by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }

    if (activeRoomCode != null && activeRoom != null) {
        val room = activeRoom!!
        val isHost = room.hostId == viewModel.uid()
        val me = roomPlayers.firstOrNull { it.userId == viewModel.uid() }
        val route = BangladeshCatalog.getRoute(room.routeId)

        LazyColumn(
            modifier = Modifier.fillMaxSize().background(NavyDeep),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(room.roomName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                Text(
                                    text = "${if (lang == "bn") route.nameBn else route.nameEn} • ${room.status}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.leaveActiveRoom() },
                                modifier = Modifier.testTag("leave_room_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, "Leave Room", tint = BrakeCrimson)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = { clipboard.setText(AnnotatedString(room.roomCode)) },
                            shape = RoundedCornerShape(12.dp),
                            color = NavyVoid,
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tr(lang, "INVITE ROOM CODE", "রুম কোড"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(room.roomCode, style = MaterialTheme.typography.headlineMedium, color = CyanPrimary, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Default.ContentCopy, "Copy code", tint = CyanPrimary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.toggleReadyState() },
                                border = BorderStroke(1.dp, EmeraldReady),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp).testTag("toggle_ready_button")
                            ) {
                                Text(
                                    text = if (me?.readyState == "READY") tr(lang, "Ready ✓", "প্রস্তুত ✓") else tr(lang, "Set Ready", "প্রস্তুত হোন"),
                                    color = EmeraldReady
                                )
                            }
                            Button(
                                onClick = {
                                    if (isHost) viewModel.startConvoy()
                                    viewModel.selectRoute(route)
                                    onEnterConvoyDrive()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = NavyVoid),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp).testTag("start_convoy_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isHost) tr(lang, "Start Drive", "শুরু করুন") else tr(lang, "Join Road", "যোগ দিন"))
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = tr(lang, "Drivers in Room (${roomPlayers.size}/${room.maxPlayers})", "রুমের ড্রাইভাররা (${roomPlayers.size}/${room.maxPlayers})"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            items(roomPlayers, key = { it.userId }) { player ->
                val badgeColor = parseHexColor(player.liveryColorHex, CyanPrimary)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(14.dp).background(badgeColor, CircleShape))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(player.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${BangladeshCatalog.getBus(player.busId).nameEn} • ${player.speedKmh.toInt()} km/h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when (player.readyState) {
                                "READY" -> EmeraldReady.copy(alpha = 0.2f)
                                "DRIVING" -> CyanPrimary.copy(alpha = 0.2f)
                                else -> SignalAmber.copy(alpha = 0.2f)
                            }
                        ) {
                            Text(
                                text = player.readyState,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (player.readyState) {
                                    "READY" -> EmeraldReady
                                    "DRIVING" -> CyanPrimary
                                    else -> SignalAmber
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = tr(lang, "Convoy Chat", "কনভয় চ্যাট"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (roomMessages.isEmpty()) {
                            Text(
                                text = tr(lang, "No messages yet. Say hello to your convoy!", "এখনো কোনো মেসেজ নেই। বন্ধুদের হ্যালো বলুন!"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            roomMessages.takeLast(8).forEach { msg ->
                                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                                    Text("${msg.senderName}: ", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it.take(200) },
                                placeholder = { Text(tr(lang, "Send message...", "মেসেজ লিখুন...")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("room_chat_input")
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (chatInput.isNotBlank()) {
                                        viewModel.sendChatMessage(chatInput)
                                        chatInput = ""
                                    }
                                },
                                modifier = Modifier.size(48.dp).background(CyanPrimary, CircleShape).testTag("room_chat_send")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = NavyVoid)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Room Entry / Create / Join View
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(NavyDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = tr(lang, "Private Multiplayer", "প্রাইভেট মাল্টিপ্লেয়ার"),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = tr(
                    lang,
                    "Create a private convoy room or enter a friend's room code. Powered by live Cloud Firestore sync — zero fake bots.",
                    "প্রাইভেট কনভয় রুম তৈরি করুন অথবা বন্ধুর রুম কোড দিয়ে যোগ দিন।"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(lang, "Create Private Room", "নতুন রুম তৈরি করুন"), style = MaterialTheme.typography.titleMedium, color = CyanPrimary)
                    OutlinedTextField(
                        value = roomNameInput,
                        onValueChange = { roomNameInput = it.take(36) },
                        label = { Text(tr(lang, "Room Name", "রুমের নাম")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_room_name_input")
                    )
                    Button(
                        onClick = { viewModel.createPrivateRoom(roomNameInput) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = NavyVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_room_button")
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Create Convoy Room", "কনভয় রুম তৈরি করুন"))
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(lang, "Join With Room Code", "রুম কোড দিয়ে যোগ দিন"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it.uppercase().take(12) },
                        label = { Text("e.g. R8ABCD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("join_room_code_input")
                    )
                    OutlinedButton(
                        onClick = { viewModel.joinPrivateRoom(joinCodeInput) },
                        enabled = !isBusy && joinCodeInput.length >= 4,
                        border = BorderStroke(1.dp, CyanPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("join_room_button")
                    ) {
                        Icon(Icons.Default.Groups, null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Join Private Room", "রুমে যোগ দিন"), color = CyanPrimary)
                    }
                }
            }
        }

        if (myRoomsState is UiState.Success) {
            val rooms = (myRoomsState as UiState.Success).data
            if (rooms.isNotEmpty()) {
                item {
                    Text(tr(lang, "Your Active Rooms", "আপনার সক্রিয় রুম"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                items(rooms, key = { it.roomCode }) { room ->
                    Surface(
                        onClick = { viewModel.openExistingRoom(room.roomCode) },
                        shape = RoundedCornerShape(14.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${room.roomCode} • ${room.memberUids.size}/${room.maxPlayers} drivers", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Text(tr(lang, "OPEN ›", "খুলুন ›"), style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                        }
                    }
                }
            }
        }
    }
}
