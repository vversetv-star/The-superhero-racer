package com.example.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.GraphicsQuality
import com.example.game.model.SaveData
import com.example.game.model.TimePreset
import com.example.game.model.WeatherType
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    saveData: SaveData,
    onGraphics: (GraphicsQuality) -> Unit,
    onTime: (TimePreset) -> Unit,
    onWeather: (WeatherType) -> Unit,
    onSound: (Boolean) -> Unit,
    onCameraDist: (Float) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.90f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianGlass) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = TextPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text("GAME SETTINGS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCard("GRAPHICS QUALITY", "Adjust draw distance, traffic density & rain particles") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        OptionChip(q.label, saveData.graphicsQuality == q, ReactorCyan, "gfx_${q.name.lowercase()}") {
                            onGraphics(q)
                        }
                    }
                }
            }

            SettingsCard("TIME OF DAY", "Choose sunrise, daytime, sunset, night lights or auto cycle") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimePreset.entries.forEach { t ->
                        OptionChip(t.label, saveData.timePreset == t, ShieldGold, "time_${t.name.lowercase()}") {
                            onTime(t)
                        }
                    }
                }
            }

            SettingsCard("WEATHER", "Toggle clear skies, clouds, atmospheric fog, or rain") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeatherType.entries.forEach { w ->
                        OptionChip(w.label, saveData.weatherType == w, ReactorCyan, "weather_${w.name.lowercase()}") {
                            onWeather(w)
                        }
                    }
                }
            }

            SettingsCard("CAMERA DISTANCE", "${saveData.cameraDistance.toInt()}m third-person follow distance") {
                Slider(
                    value = saveData.cameraDistance,
                    onValueChange = onCameraDist,
                    valueRange = 4.5f..13f,
                    colors = SliderDefaults.colors(thumbColor = ReactorCyan, activeTrackColor = ReactorCyan),
                )
            }

            SettingsCard("AUDIO EFFECTS", "Synthesized powers, web zip, collisions & chimes") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (saveData.soundEnabled) "Sound On" else "Muted", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Switch(
                        checked = saveData.soundEnabled,
                        onCheckedChange = onSound,
                        colors = SwitchDefaults.colors(checkedTrackColor = ReactorCyan),
                        modifier = Modifier.testTag("sound_toggle"),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "JNSP SUPERHERO WORLD  ·  DEVELOPED BY JNSP GAMES",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun SettingsCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianGlass)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = ReactorCyan)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        content()
    }
}

@Composable
private fun OptionChip(label: String, selected: Boolean, accent: Color, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent else Color.White.copy(alpha = 0.08f),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag),
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color(0xFF070A10) else TextPrimary)
        }
    }
}
