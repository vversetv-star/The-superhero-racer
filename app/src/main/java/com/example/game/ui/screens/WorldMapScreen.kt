package com.example.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.GameCatalog
import com.example.game.model.HudSnapshot
import com.example.game.model.RealmType
import com.example.game.ui.components.InteractiveWorldMapCanvas
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WorldMapScreen(
    hud: HudSnapshot,
    onSetWaypoint: (Float, Float) -> Unit,
    onFastTravel: (Float, Float) -> Unit,
    onTravelRealm: (RealmType) -> Unit = { onFastTravel(it.spawnX, it.spawnZ) },
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedName by remember { mutableStateOf("Tap map or select a district") }
    var targetX by remember { mutableStateOf<Float?>(hud.customWaypointX) }
    var targetZ by remember { mutableStateOf<Float?>(hud.customWaypointZ) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.90f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianGlass) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("map_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = TextPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("JNSP UNIVERSE MAP", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Realm: ${hud.realm.displayName} · ${hud.districtName}", style = MaterialTheme.typography.labelSmall, color = Color(hud.realm.accentHex))
            }
        }

        // Three Core Realms Quick-Portal Row
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RealmType.entries.forEach { realm ->
                val active = realm == hud.realm
                val accent = Color(realm.accentHex)
                Surface(
                    onClick = { onTravelRealm(realm) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) accent.copy(alpha = 0.24f) else ObsidianGlass,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.2.dp, accent.copy(alpha = if (active) 1f else 0.5f), RoundedCornerShape(12.dp))
                        .testTag("realm_${realm.name.lowercase()}_btn"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(realm.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
            }
        }

        InteractiveWorldMapCanvas(
            hud = hud,
            selectedPoiX = targetX,
            selectedPoiZ = targetZ,
            onTapWorld = { wx, wz ->
                targetX = wx
                targetZ = wz
                selectedName = "Custom Pin (${wx.toInt()}m, ${wz.toInt()}m)"
                onSetWaypoint(wx, wz)
            },
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .weight(1f, fill = false)
                .aspectRatio(1f),
        )

        // Discoverable POI Chips
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GameCatalog.mapPois.forEach { poi ->
                Surface(
                    onClick = {
                        targetX = poi.x
                        targetZ = poi.z
                        selectedName = "${poi.name} · ${poi.category}"
                        onSetWaypoint(poi.x, poi.z)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianGlass,
                    modifier = Modifier
                        .height(48.dp)
                        .border(1.dp, Color(poi.colorHex).copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = Color(poi.colorHex))
                        Text(poi.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
            }
        }

        // Waypoint & Fast Travel Bar
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianGlass)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(selectedName, style = MaterialTheme.typography.titleMedium, color = ShieldGold)
            Text(
                "Regions: Downtown Core, Midtown, Harbor & Beach, Alpine Pass, Emerald Forest, Redrock Desert & Expressway",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { if (targetX != null && targetZ != null) onSetWaypoint(targetX!!, targetZ!!) },
                    enabled = targetX != null && targetZ != null,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F2D42), contentColor = ReactorCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("SET WAYPOINT", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = { if (targetX != null && targetZ != null) onFastTravel(targetX!!, targetZ!!) },
                    enabled = targetX != null && targetZ != null,
                    colors = ButtonDefaults.buttonColors(containerColor = HeroCrimson, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("fast_travel_btn"),
                ) {
                    Text("FAST TRAVEL", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
