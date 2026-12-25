package com.example.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.model.GameCatalog
import com.example.game.model.HudSnapshot
import com.example.ui.theme.HeroCrimson
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.ShieldGold
import kotlin.math.cos
import kotlin.math.sin

private const val WORLD_SPAN = 400f // maps -200..+200

@Composable
fun MiniMapRadar(
    hud: HudSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(106.dp)
            .clip(CircleShape)
            .background(ObsidianGlass)
            .border(1.5.dp, ReactorCyan.copy(alpha = 0.65f), CircleShape)
            .testTag("hud_minimap")
            .semantics { contentDescription = "Open world map" }
            .clickable(onClick = onClick),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val scale = w / 190f // local zoom around player

            fun toScreen(wx: Float, wz: Float): Offset {
                return Offset(cx + (wx - hud.playerX) * scale, cy + (wz - hud.playerZ) * scale)
            }

            // River band
            val rLeft = toScreen(88f, 0f).x
            val rRight = toScreen(152f, 0f).x
            drawRect(Color(0x55196AA6), topLeft = Offset(rLeft, 0f), size = Size((rRight - rLeft).coerceAtLeast(0f), h))

            // Roads grid
            val roadCol = Color(0x995B6578)
            for (rx in listOf(-118f, -58f, 0f, 58f, 154f)) {
                val sx = toScreen(rx, 0f).x
                drawLine(roadCol, Offset(sx, 0f), Offset(sx, h), strokeWidth = 5f)
            }
            for (rz in listOf(-168f, -48f, 0f, 48f, 114f)) {
                val sy = toScreen(0f, rz).y
                drawLine(roadCol, Offset(0f, sy), Offset(w, sy), strokeWidth = 5f)
            }

            // Vehicle blips
            hud.vehicleMarkers.forEach { (vx, vz, isBike) ->
                val p = toScreen(vx, vz)
                drawCircle(if (isBike) ShieldGold else Color(0xFF9FB8D4), radius = 3.5.dp.toPx(), center = p)
            }

            // Enemies
            hud.enemyMarkers.forEach { (ex, ez) ->
                val p = toScreen(ex, ez)
                drawCircle(HeroCrimson, radius = 4.dp.toPx(), center = p)
            }

            // Shadow Warrior Boss Marker
            hud.bossMarker?.let { (bx, bz) ->
                val bp = toScreen(bx, bz)
                drawCircle(Color(0xFFAE38FA), radius = 7.dp.toPx(), center = bp)
                drawCircle(Color.White, radius = 3.dp.toPx(), center = bp)
            }

            // Active Mission Target
            if (hud.activeMissionTargetX != null && hud.activeMissionTargetZ != null) {
                val mp = toScreen(hud.activeMissionTargetX, hud.activeMissionTargetZ)
                drawCircle(ReactorCyan, radius = 5.5.dp.toPx(), center = mp)
            }

            // Custom Waypoint
            if (hud.customWaypointX != null && hud.customWaypointZ != null) {
                val wp = toScreen(hud.customWaypointX, hud.customWaypointZ)
                drawCircle(ShieldGold, radius = 4.5.dp.toPx(), center = wp)
            }

            // Player directional chevron at center
            val deg = -hud.playerYaw * (180f / Math.PI.toFloat()) + 180f
            rotate(deg, pivot = Offset(cx, cy)) {
                val path = Path().apply {
                    moveTo(cx, cy - 8.dp.toPx())
                    lineTo(cx - 5.5.dp.toPx(), cy + 6.dp.toPx())
                    lineTo(cx, cy + 3.dp.toPx())
                    lineTo(cx + 5.5.dp.toPx(), cy + 6.dp.toPx())
                    close()
                }
                drawPath(path, Color.White)
            }
        }
    }
}

@Composable
fun InteractiveWorldMapCanvas(
    hud: HudSnapshot,
    selectedPoiX: Float?,
    selectedPoiZ: Float?,
    onTapWorld: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0C1520))
            .border(1.dp, ReactorCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val wx = (offset.x / size.width - 0.5f) * WORLD_SPAN
                    val wz = (offset.y / size.height - 0.5f) * WORLD_SPAN
                    onTapWorld(wx, wz)
                }
            },
    ) {
        val w = size.width
        val h = size.height
        fun mapPos(wx: Float, wz: Float): Offset =
            Offset((wx / WORLD_SPAN + 0.5f) * w, (wz / WORLD_SPAN + 0.5f) * h)

        // Biome zones
        drawRect(Color(0xFF1A2C1D), topLeft = mapPos(-200f, -200f), size = Size(w, h * 0.48f)) // Forest / Alpine
        drawRect(Color(0xFF3F2B1D), topLeft = mapPos(-200f, -200f), size = Size(w * 0.34f, h * 0.34f)) // Desert
        drawRect(Color(0xFF202530), topLeft = mapPos(-110f, -90f), size = Size(w * 0.50f, h * 0.62f)) // City
        drawRect(Color(0xFF5A4E33), topLeft = mapPos(145f, -150f), size = Size(w * 0.14f, h * 0.78f)) // Beach
        drawRect(Color(0xFF123B5B), topLeft = mapPos(92f, -200f), size = Size(w * 0.15f, h)) // River
        drawRect(Color(0xFF0E3252), topLeft = mapPos(178f, -200f), size = Size(w * 0.25f, h)) // Ocean

        // Road Network
        val roadColor = Color(0xCC6B7586)
        val hwyColor = Color(0xEE8B96A8)
        for (x in listOf(-58f, 0f, 58f, 154f)) {
            drawLine(roadColor, mapPos(x, -95f), mapPos(x, 120f), strokeWidth = 5f)
        }
        drawLine(hwyColor, mapPos(-118f, -45f), mapPos(-118f, 118f), strokeWidth = 7f)
        for (z in listOf(-48f, 0f, 48f)) {
            drawLine(roadColor, mapPos(-95f, z), mapPos(92f, z), strokeWidth = 5f)
        }
        drawLine(hwyColor, mapPos(-125f, 114f), mapPos(125f, 114f), strokeWidth = 8f)
        drawLine(hwyColor, mapPos(58f, -12f), mapPos(165f, -12f), strokeWidth = 6f) // Bridge

        // POIs
        GameCatalog.mapPois.forEach { poi ->
            val p = mapPos(poi.x, poi.z)
            drawCircle(Color(poi.colorHex), radius = 7.dp.toPx(), center = p)
            drawCircle(Color.White, radius = 2.5.dp.toPx(), center = p)
        }

        // Mission target pulse
        if (hud.activeMissionTargetX != null && hud.activeMissionTargetZ != null) {
            val mp = mapPos(hud.activeMissionTargetX, hud.activeMissionTargetZ)
            drawCircle(ReactorCyan.copy(alpha = 0.45f), radius = 14.dp.toPx(), center = mp)
            drawCircle(ReactorCyan, radius = 6.dp.toPx(), center = mp)
        }

        // Selected Waypoint
        val wpX = selectedPoiX ?: hud.customWaypointX
        val wpZ = selectedPoiZ ?: hud.customWaypointZ
        if (wpX != null && wpZ != null) {
            val wp = mapPos(wpX, wpZ)
            drawCircle(ShieldGold.copy(alpha = 0.35f), radius = 13.dp.toPx(), center = wp)
            drawCircle(ShieldGold, radius = 5.dp.toPx(), center = wp)
        }

        // Player arrow
        val pp = mapPos(hud.playerX, hud.playerZ)
        val dx = sin(hud.playerYaw) * 10.dp.toPx()
        val dz = cos(hud.playerYaw) * 10.dp.toPx()
        drawCircle(HeroCrimson, radius = 7.dp.toPx(), center = pp)
        drawLine(Color.White, pp, Offset(pp.x + dx, pp.y + dz), strokeWidth = 4f)
    }
}
