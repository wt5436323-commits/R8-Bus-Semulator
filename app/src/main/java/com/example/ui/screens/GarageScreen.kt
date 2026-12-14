package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.BangladeshCatalog
import com.example.data.model.BusSpec
import com.example.data.model.UserProfile
import com.example.data.model.tr
import com.example.ui.game.parseHexColor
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
fun GarageScreen(
    viewModel: GameViewModel,
    profile: UserProfile
) {
    val lang = profile.languageCode
    val isBusy by viewModel.isBusyAction.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(NavyDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bus_garage_banner_1797228364511),
                        contentDescription = "R8 bus garage showroom",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Transparent, NavyVoid.copy(alpha = 0.9f)))
                        )
                    )
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = tr(lang, "R8 Bus Garage", "R8 বাস গ্যারেজ"),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = tr(lang, "Unlock & customize intercity coaches", "নতুন কোচ আনলক ও কাস্টমাইজ করুন"),
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyVoid.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "৳${profile.balanceBdt}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyanPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Livery Color Customizer
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr(lang, "Coach Livery Accent", "বাসের লিভারি রঙ"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BangladeshCatalog.liveryPalette.forEach { (hex, _) ->
                            val selected = profile.liveryColorHex.equals(hex, ignoreCase = true)
                            val c = parseHexColor(hex, CyanPrimary)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else NavyVoid,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.updateLiveryColor(hex) }
                            )
                        }
                    }
                }
            }
        }

        items(BangladeshCatalog.buses, key = { it.id }) { bus ->
            val owned = profile.ownedBusIds.contains(bus.id)
            val equipped = profile.selectedBusId == bus.id
            BusCatalogCard(
                bus = bus,
                owned = owned,
                equipped = equipped,
                canAfford = profile.balanceBdt >= bus.priceBdt,
                enabled = !isBusy,
                lang = lang,
                onAction = { viewModel.buyOrEquipBus(bus.id, bus.priceBdt) }
            )
        }
    }
}

@Composable
private fun BusCatalogCard(
    bus: BusSpec,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    enabled: Boolean,
    lang: String,
    onAction: () -> Unit
) {
    val accent = parseHexColor(bus.defaultAccentHex, CyanPrimary)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(if (equipped) 1.5.dp else 1.dp, if (equipped) CyanPrimary else NavyVoid),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.DirectionsBus, null, tint = accent)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (lang == "bn") bus.nameBn else bus.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${bus.operatorTag} • ${bus.seats} seats",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                if (equipped) {
                    Icon(Icons.Default.CheckCircle, "Equipped", tint = EmeraldReady)
                }
            }

            Spacer(Modifier.height(10.dp))
            StatBar(label = tr(lang, "Power", "ইঞ্জিন"), value = "${bus.horsepower} HP", progress = bus.horsepower / 500f, color = CyanPrimary)
            Spacer(Modifier.height(5.dp))
            StatBar(label = tr(lang, "Speed", "গতি"), value = "${bus.topSpeedKmh} km/h", progress = bus.topSpeedKmh / 135f, color = ElectricBlue)
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onAction,
                enabled = enabled && (equipped || owned || canAfford),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        equipped -> EmeraldReady.copy(alpha = 0.2f)
                        owned -> ElectricBlue
                        else -> CyanPrimary
                    },
                    contentColor = when {
                        equipped -> EmeraldReady
                        owned -> TextPrimary
                        else -> NavyVoid
                    }
                ),
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("bus_action_${bus.id}")
            ) {
                Text(
                    text = when {
                        equipped -> tr(lang, "Equipped", "সক্রিয় বাস")
                        owned -> tr(lang, "Select Bus", "নির্বাচন করুন")
                        else -> tr(lang, "Unlock for ৳${bus.priceBdt}", "আনলক করুন ৳${bus.priceBdt}")
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: String, progress: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(58.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(6.dp),
            color = color,
            trackColor = NavyVoid
        )
        Spacer(Modifier.width(8.dp))
        Text(text = value, style = MaterialTheme.typography.labelSmall, color = SignalAmber, modifier = Modifier.width(64.dp))
    }
}
