package com.example.game.engine

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class BuildingKind {
    SKYSCRAPER_BLUE,
    SKYSCRAPER_WARM,
    APARTMENT,
    JNSP_HQ,
    MALL,
    POLICE,
    HOSPITAL,
    GARAGE,
    MOUNTAIN_PEAK,
    BRIDGE_PILLAR,
}

data class WorldBuilding(
    val x: Float,
    val y: Float,
    val z: Float,
    val w: Float,
    val h: Float,
    val d: Float,
    val kind: BuildingKind,
    val accentArgb: Int = 0xFF334455.toInt(),
    val collides: Boolean = true,
) {
    val halfW: Float get() = w * 0.5f
    val halfD: Float get() = d * 0.5f
    val topY: Float get() = y + h
}

data class WorldRoad(
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val isHighway: Boolean = false,
    val y: Float = 0.04f,
    val rotateY: Float = 0f,
    val texScaleX: Float = 1f,
    val texScaleY: Float = 1f,
)

data class WorldTree(
    val x: Float,
    val z: Float,
    val scale: Float,
    val isPine: Boolean,
)

data class WorldLamp(val x: Float, val z: Float, val rotY: Float)

data class WorldRamp(val x: Float, val z: Float, val w: Float, val h: Float, val d: Float, val yawDeg: Float)

data class WorldData(
    val buildings: List<WorldBuilding>,
    val roads: List<WorldRoad>,
    val trees: List<WorldTree>,
    val lamps: List<WorldLamp>,
    val ramps: List<WorldRamp>,
    val webAnchors: List<Vec3>,
)

object WorldBuilder {

    fun build(): WorldData {
        val buildings = ArrayList<WorldBuilding>()
        val roads = ArrayList<WorldRoad>()
        val trees = ArrayList<WorldTree>()
        val lamps = ArrayList<WorldLamp>()
        val ramps = ArrayList<WorldRamp>()
        val webAnchors = ArrayList<Vec3>()

        // === 1. INTERCONNECTED ROAD & HIGHWAY NETWORK ===
        // Main North-South Avenue (x = 0)
        roads.add(WorldRoad(0f, 10f, 15f, 225f, isHighway = false, texScaleX = 1f, texScaleY = 12f))
        // East-West Central Boulevard (z = 0)
        roads.add(WorldRoad(0f, 0f, 200f, 15f, isHighway = false, rotateY = 90f, texScaleX = 1f, texScaleY = 11f))
        // Inner Ring Roads
        roads.add(WorldRoad(0f, 48f, 165f, 13f, isHighway = false, rotateY = 90f, texScaleX = 1f, texScaleY = 9f))
        roads.add(WorldRoad(0f, -48f, 165f, 13f, isHighway = false, rotateY = 90f, texScaleX = 1f, texScaleY = 9f))
        roads.add(WorldRoad(58f, 0f, 13f, 225f, isHighway = false, texScaleX = 1f, texScaleY = 12f))
        roads.add(WorldRoad(-58f, 0f, 13f, 225f, isHighway = false, texScaleX = 1f, texScaleY = 12f))

        // South Multi-Lane High-Speed Highway Loop
        roads.add(WorldRoad(0f, 114f, 250f, 20f, isHighway = true, rotateY = 90f, texScaleX = 1f, texScaleY = 14f))
        roads.add(WorldRoad(-118f, 52f, 16f, 136f, isHighway = true, texScaleX = 1f, texScaleY = 7f))

        // Harbor Bridge connecting Downtown to Sunset Beach across the River
        roads.add(WorldRoad(118f, -12f, 130f, 15f, isHighway = true, y = 0.28f, rotateY = 90f, texScaleX = 1f, texScaleY = 8f))
        // Beach coastal scenic strip
        roads.add(WorldRoad(154f, 0f, 12f, 110f, isHighway = false, texScaleX = 1f, texScaleY = 6f))

        // Mountain climbing winding road north
        roads.add(WorldRoad(-12f, -122f, 12f, 92f, isHighway = false, y = 0.14f, rotateY = 14f, texScaleX = 1f, texScaleY = 5f))
        roads.add(WorldRoad(-14f, -168f, 64f, 12f, isHighway = false, y = 0.18f, rotateY = 90f, texScaleX = 1f, texScaleY = 3.5f))

        // Desert Redrock off-road rally tracks
        roads.add(WorldRoad(-112f, -110f, 11f, 88f, isHighway = false, y = 0.08f, rotateY = -22f, texScaleX = 1f, texScaleY = 5f))
        roads.add(WorldRoad(-134f, -148f, 82f, 11f, isHighway = false, y = 0.08f, rotateY = 90f, texScaleX = 1f, texScaleY = 5f))

        // === 2. SIGNATURE LANDMARKS & DOWNTOWN SKYSCRAPERS ===
        // JNSP TOWER HQ (centerpiece skyscraper with cyan reactor halo)
        buildings.add(WorldBuilding(0f, 0f, -24f, 16f, 66f, 16f, BuildingKind.JNSP_HQ, 0xFF00D4FF.toInt()))
        // Surrounding glass skyscraper clusters
        val towers = listOf(
            Triple(-26f, -26f, 44f), Triple(26f, -26f, 52f),
            Triple(-28f, 24f, 34f),  Triple(28f, 24f, 40f),
            Triple(36f, -72f, 48f),  Triple(-36f, -72f, 42f),
            Triple(34f, 76f, 32f),   Triple(-34f, 76f, 38f),
            Triple(82f, 72f, 28f),   Triple(-86f, 72f, 30f),
            Triple(-86f, -76f, 24f), Triple(86f, -76f, 26f),
            Triple(28f, -108f, 36f),
        )
        towers.forEachIndexed { idx, (tx, tz, th) ->
            val kind = if (idx % 3 == 0) BuildingKind.SKYSCRAPER_WARM
            else if (idx % 3 == 1) BuildingKind.SKYSCRAPER_BLUE
            else BuildingKind.APARTMENT
            val w = 13f + (idx % 3) * 3f
            val d = 13f + ((idx + 1) % 3) * 3f
            buildings.add(WorldBuilding(tx, 0f, tz, w, th, d, kind))
            webAnchors.add(Vec3(tx, th * 0.78f, tz))
        }

        // Skyline Mall, Metro Police HQ, City General Hospital, Central Showroom Garage
        buildings.add(WorldBuilding(46f, 0f, -26f, 16f, 18f, 18f, BuildingKind.MALL, 0xFFFF7A45.toInt()))
        buildings.add(WorldBuilding(-78f, 0f, 24f, 18f, 18f, 16f, BuildingKind.POLICE, 0xFF3388FF.toInt()))
        buildings.add(WorldBuilding(-78f, 0f, -28f, 18f, 24f, 16f, BuildingKind.HOSPITAL, 0xFF2CE58B.toInt()))
        buildings.add(WorldBuilding(-26f, 0f, 78f, 16f, 11f, 16f, BuildingKind.GARAGE, 0xFFFFC145.toInt()))

        // Midtown Apartment Blocks
        val apts = listOf(
            -98f to 22f, -98f to -22f, 80f to 24f, 80f to -30f, -32f to 142f, 32f to 142f,
            -84f to 142f, 84f to 142f,
        )
        apts.forEachIndexed { i, (ax, az) ->
            buildings.add(WorldBuilding(ax, 0f, az, 14f, 16f + (i % 3) * 7f, 12f, BuildingKind.APARTMENT))
            webAnchors.add(Vec3(ax, 15f, az))
        }

        // Bridge pillars in water
        for (px in listOf(96f, 118f, 140f)) {
            buildings.add(WorldBuilding(px, -4f, -4f, 3f, 5f, 2.6f, BuildingKind.BRIDGE_PILLAR, collides = false))
            buildings.add(WorldBuilding(px, -4f, -20f, 3f, 5f, 2.6f, BuildingKind.BRIDGE_PILLAR, collides = false))
        }

        // Alpine Mountain Peaks surrounding north region
        val peaks = listOf(
            Triple(-52f, -196f, 54f), Triple(18f, -208f, 68f), Triple(72f, -192f, 48f),
            Triple(-98f, -198f, 44f), Triple(-44f, -158f, 26f), Triple(36f, -172f, 32f),
        )
        for ((mx, mz, mh) in peaks) {
            buildings.add(WorldBuilding(mx, 0f, mz, mh * 1.15f, mh, mh * 1.15f, BuildingKind.MOUNTAIN_PEAK, collides = false))
        }

        // Redrock Desert canyon formations
        val rocks = listOf(
            Triple(-162f, -124f, 20f), Triple(-158f, -168f, 28f), Triple(-112f, -178f, 24f),
        )
        for ((rx, rz, rh) in rocks) {
            buildings.add(WorldBuilding(rx, 0f, rz, rh * 1.2f, rh, rh * 0.9f, BuildingKind.MOUNTAIN_PEAK, 0xFFB86B43.toInt(), collides = false))
        }

        // Stunt Ramps on Highway & Desert Track
        ramps.add(WorldRamp(28f, 114f, 7f, 2.4f, 10f, 90f))
        ramps.add(WorldRamp(-128f, -148f, 6f, 2.6f, 9f, 90f))

        // === 3. STREETLIGHTS ALONG MAIN ROADS ===
        for (z in -90..100 step 28) {
            lamps.add(WorldLamp(9.2f, z.toFloat(), 180f))
            lamps.add(WorldLamp(-9.2f, z.toFloat(), 0f))
        }
        for (x in -90..90 step 32) {
            if (kotlin.math.abs(x) > 12) {
                lamps.add(WorldLamp(x.toFloat(), 102.5f, 90f))
                lamps.add(WorldLamp(x.toFloat(), 125.5f, -90f))
            }
        }

        // === 4. FOREST, PARK & BEACH TREES ===
        val rng = Random(2026)
        // Emerald Forest (Northeast)
        for (i in 0 until 72) {
            val tx = 74f + rng.nextFloat() * 110f
            val tz = -188f + rng.nextFloat() * 120f
            if (tx in 92f..140f && tz > -26f) continue
            trees.add(WorldTree(tx, tz, 0.85f + rng.nextFloat() * 0.85f, isPine = true))
        }
        // Alpine foothill pines
        for (i in 0 until 44) {
            val tx = -75f + rng.nextFloat() * 140f
            val tz = -195f + rng.nextFloat() * 95f
            if (kotlin.math.abs(tx + 12f) < 12f) continue
            trees.add(WorldTree(tx, tz, 0.9f + rng.nextFloat() * 0.7f, isPine = true))
        }
        // City boulevard deciduous trees
        for (z in -80..80 step 26) {
            if (kotlin.math.abs(z) < 14 || kotlin.math.abs(z - 48) < 12 || kotlin.math.abs(z + 48) < 12) continue
            trees.add(WorldTree(11f, z.toFloat(), 0.75f, isPine = false))
            trees.add(WorldTree(-11f, z.toFloat(), 0.75f, isPine = false))
        }
        // Central park trees near beach
        for (i in 0 until 22) {
            val angle = i * 0.35f
            val tx = 166f + cos(angle) * (10f + rng.nextFloat() * 18f)
            val tz = -40f + sin(angle) * 58f
            trees.add(WorldTree(tx, tz, 0.8f + rng.nextFloat() * 0.4f, isPine = false))
        }

        // Also register JNSP HQ top anchor
        webAnchors.add(Vec3(0f, 52f, -24f))

        return WorldData(buildings, roads, trees, lamps, ramps, webAnchors)
    }
}
