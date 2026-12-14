package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BangladeshCatalog
import com.example.data.model.BangladeshRoute
import com.example.data.model.UserProfile
import com.example.data.model.tr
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
fun HomeScreen(
    viewModel: GameViewModel,
    profile: UserProfile,
    onStartDrive: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenGarage: () -> Unit
) {
    val lang = profile.languageCode
    val selectedRoute by viewModel.selectedRoute.collectAsStateWithLifecycle()
    val osmChunk by viewModel.osmChunk.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val activeBus = remember(profile.selectedBusId) { BangladeshCatalog.getBus(profile.selectedBusId) }
    var showAllDistricts by remember { mutableStateOf(false) }

    val unlockedDistrictCount = remember { BangladeshCatalog.districtRegistry.count { it.isPilotUnlocked } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(NavyDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1797228364458),
                        contentDescription = "R8 Bangladesh Bus Simulator highway",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        NavyVoid.copy(alpha = 0.35f),
                                        NavyVoid.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyVoid.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, (if (isOnline) EmeraldReady else SignalAmber).copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (isOnline) EmeraldReady else SignalAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isOnline) "ONLINE" else "OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOnline) EmeraldReady else SignalAmber
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "R8 BANGLADESH BUS SIMULATOR",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = tr(lang, "Developer: RAFI HASAN", "ডেভেলপার: RAFI HASAN"),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onStartDrive,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = NavyVoid),
                                modifier = Modifier.testTag("home_drive_now_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Drive Now", "এখনই চালান"))
                            }
                            Surface(
                                onClick = onOpenMultiplayer,
                                shape = RoundedCornerShape(12.dp),
                                color = ElectricBlue.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.height(40.dp).testTag("home_convoy_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Groups, null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr(lang, "Convoy", "কনভয়"), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Economy & Driver Telemetry Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChip(
                    label = tr(lang, "BALANCE", "ব্যালেন্স"),
                    value = "৳${profile.balanceBdt}",
                    accent = CyanPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = tr(lang, "LEVEL", "লেভেল"),
                    value = "LV ${profile.level}",
                    accent = SignalAmber,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = tr(lang, "DIST", "দূরত্ব"),
                    value = "${String.format("%.1f", profile.distanceKm)} km",
                    accent = EmeraldReady,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Bus Preview
        item {
            Card(
                onClick = onOpenGarage,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricBlue.copy(alpha = 0.22f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.DirectionsBus, null, tint = CyanPrimary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (lang == "bn") activeBus.nameBn else activeBus.nameEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${activeBus.horsepower} HP • ${activeBus.topSpeedKmh} km/h • ${activeBus.seats} seats",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Text(
                        text = tr(lang, "GARAGE ›", "গ্যারেজ ›"),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary
                    )
                }
            }
        }

        // Pilot Bangladesh Routes Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Bangladesh Pilot Routes", "বাংলাদেশ পাইলট রুট"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (osmChunk?.isLiveOsm == true) "LIVE OSM" else "PILOT OSM",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (osmChunk?.isLiveOsm == true) EmeraldReady else CyanPrimary
                )
            }
        }

        // Horizontal route cards
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(BangladeshCatalog.pilotRoutes) { route ->
                    RouteSelectCard(
                        route = route,
                        selected = route.id == selectedRoute.id,
                        lang = lang,
                        onSelect = { viewModel.selectRoute(route) }
                    )
                }
            }
        }

        // 64-District Architecture Explorer
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Map, null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = tr(lang, "64-District Expansion Map", "৬৪ জেলা সম্প্রসারণ ম্যাপ"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "$unlockedDistrictCount / 64 districts active in pilot",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Surface(
                            onClick = { showAllDistricts = !showAllDistricts },
                            shape = RoundedCornerShape(8.dp),
                            color = ElectricBlue.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = if (showAllDistricts) tr(lang, "Hide", "লুকান") else tr(lang, "View All", "সব দেখুন"),
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (showAllDistricts) {
                        Spacer(Modifier.height(10.dp))
                        val grouped = remember { BangladeshCatalog.districtRegistry.groupBy { it.division } }
                        grouped.forEach { (division, list) ->
                            Text(
                                text = "$division (${list.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPrimary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                            Text(
                                text = list.joinToString(" • ") { if (it.isPilotUnlocked) "● ${it.name}" else it.name },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "© OpenStreetMap contributors • Overpass Road Streaming",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(Modifier.height(2.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RouteSelectCard(
    route: BangladeshRoute,
    selected: Boolean,
    lang: String,
    onSelect: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) ElectricBlue.copy(alpha = 0.24f) else NavyCard,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) CyanPrimary else NavyVoid),
        modifier = Modifier.width(210.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CyanPrimary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = route.highwayCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Icon(Icons.Default.Route, null, tint = if (selected) CyanPrimary else TextSecondary, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (lang == "bn") route.nameBn else route.nameEn,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = "${route.startStop} → ${route.endStop}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${route.distanceKm} km • ${route.difficulty}",
                style = MaterialTheme.typography.labelSmall,
                color = CyanPrimary
            )
        }
    }
}
