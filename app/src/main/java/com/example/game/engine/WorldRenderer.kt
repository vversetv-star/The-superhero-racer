package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.HeroType
import com.example.game.model.RealmType
import com.example.game.model.RenderMode
import com.example.game.model.TimePreset
import com.example.game.model.VehicleCustomization
import com.example.game.model.WeatherType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class WorldRenderer(
    private val sim: GameSimulation,
) : GLSurfaceView.Renderer {

    private val shaders = ShaderProgram()
    private val meshes = SharedMeshes()
    private val textures = TextureFactory()
    private lateinit var heroRenderer: HeroRenderer
    private lateinit var vehicleRenderer: VehicleRenderer
    private val ms = MatrixStack(12)

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private var aspect = 16f / 9f

    private var lastFrameNs = 0L
    private var totalTime = 0f
    private var smoothDt = 0.016f
    @Volatile private var glReady = false

    // Rain particle buffer (x,y,z pairs)
    private val maxRain = 220
    private val rainCoords = FloatArray(maxRain * 3)
    private val rainLineFloats = FloatArray(maxRain * 6)
    private val rainBuffer: FloatBuffer = ByteBuffer.allocateDirect(rainLineFloats.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val webLineBuffer: FloatBuffer = ByteBuffer.allocateDirect(6 * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    // Showroom interactive orbit state (volatile for safe UI->GL updates)
    @Volatile var renderMode: RenderMode = RenderMode.MENU_CINEMATIC
    @Volatile var showroomHeroType: HeroType = HeroType.JNSP_MASTER
    @Volatile var showroomVehicleId: String = "apex_gt"
    @Volatile var showroomVehicleCustom: VehicleCustomization? = null
    @Volatile var showroomYawDeg: Float = 26f
    @Volatile var showroomZoom: Float = 1.0f
    @Volatile var showroomAutoRotate: Boolean = true

    init {
        val rng = java.util.Random(7)
        for (i in 0 until maxRain) {
            rainCoords[i * 3] = (rng.nextFloat() - 0.5f) * 54f
            rainCoords[i * 3 + 1] = rng.nextFloat() * 26f
            rainCoords[i * 3 + 2] = (rng.nextFloat() - 0.5f) * 54f
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(0.04f, 0.05f, 0.09f, 1f)

        shaders.init()
        meshes.init()
        textures.init()
        heroRenderer = HeroRenderer(shaders, meshes, textures)
        vehicleRenderer = VehicleRenderer(shaders, meshes)
        lastFrameNs = System.nanoTime()
        glReady = true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = if (height > 0) width.toFloat() / height.toFloat() else 16f / 9f
        Matrix.perspectiveM(projMatrix, 0, 58f, aspect, 0.25f, 520f)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!glReady) return
        val now = System.nanoTime()
        val rawDt = ((now - lastFrameNs) / 1e9f).coerceIn(0.004f, 0.045f)
        smoothDt = smoothDt * 0.72f + rawDt * 0.28f
        val dt = smoothDt
        lastFrameNs = now
        totalTime += dt

        when (renderMode) {
            RenderMode.HERO_SHOWROOM -> drawHeroShowroom(dt)
            RenderMode.VEHICLE_SHOWROOM -> drawVehicleShowroom(dt)
            RenderMode.MENU_CINEMATIC -> drawWorldScene(dt, cinematicMenu = true)
            RenderMode.WORLD_PLAY -> drawWorldScene(dt, cinematicMenu = false)
        }
    }

    private fun drawHeroShowroom(dt: Float) {
        if (showroomAutoRotate) showroomYawDeg += dt * 20f
        GLES20.glClearColor(0.035f, 0.042f, 0.07f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val dist = 3.6f / showroomZoom.coerceIn(0.65f, 1.85f)
        val camY = 1.45f
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.1f, 120f)
        Matrix.setLookAtM(viewMatrix, 0, 0f, camY, dist, 0f, 1.05f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        shaders.setViewProjection(vpMatrix)

        // Subtle atmospheric backdrop dome
        ms.reset()
        ms.scale(60f, 60f, 60f)
        shaders.beginSky(
            ms.current(),
            0.03f, 0.05f, 0.11f,
            0.09f, 0.14f, 0.24f,
            0.3f, 0.5f, 0.7f,
            0.0f, 0.72f, 1.0f,
            0.9f, totalTime,
        )
        shaders.drawSkyMesh(meshes.sphere)

        shaders.beginLit(
            0.45f, 0.72f, 0.65f,
            1.1f, 1.1f, 1.15f,
            0.34f, 0.44f, 0.62f,
            0.14f, 0.14f, 0.20f,
            0f, camY, dist,
            0.05f, 0.07f, 0.12f,
            14f, 45f,
            0.5f, 0f, totalTime,
        )

        // Showroom floor & glowing pedestal ring
        ms.reset()
        ms.scale(26f, 1f, 26f)
        shaders.drawLit(meshes.plane, ms.current(), 0.7f, 0.75f, 0.85f, 1f, 48f, 0.55f, 0f, 0.1f, 0f, 0.8f, 1f, textures.showroomFloor, 8f, 8f)

        ms.reset()
        ms.translate(0f, 0.09f, 0f)
        ms.scale(2.5f, 0.18f, 2.5f)
        shaders.drawLit(meshes.cylinder, ms.current(), 0.09f, 0.11f, 0.16f, 1f, 80f, 0.9f)

        ms.reset()
        ms.translate(0f, 0.19f, 0f)
        ms.scale(2.45f, 0.25f, 2.45f)
        val ringR = if (showroomHeroType == HeroType.BLADE_HUNTER) 0.92f else 0.0f
        val ringG = if (showroomHeroType == HeroType.BLADE_HUNTER) 0.18f else 0.84f
        val ringB = if (showroomHeroType == HeroType.BLADE_HUNTER) 0.26f else 1.0f
        shaders.drawLit(meshes.ring, ms.current(), ringR, ringG, ringB, 1f, 90f, 1f, 1.5f)

        val anim = HeroAnimState(animTime = totalTime, speedNorm = 0f)
        heroRenderer.drawHero(showroomHeroType, 0f, 0.18f, 0f, showroomYawDeg * GlMath.DEG2RAD, anim, 1.02f)
    }

    private fun drawVehicleShowroom(dt: Float) {
        if (showroomAutoRotate) showroomYawDeg += dt * 16f
        GLES20.glClearColor(0.03f, 0.036f, 0.06f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val spec = GameCatalog.findVehicle(showroomVehicleId)
        val baseDist = if (spec.isBike) 3.7f else 5.6f
        val dist = baseDist / showroomZoom.coerceIn(0.65f, 1.8f)
        val camY = if (spec.isBike) 1.55f else 1.95f
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.1f, 120f)
        Matrix.setLookAtM(viewMatrix, 0, 0f, camY, dist, 0f, 0.72f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        shaders.setViewProjection(vpMatrix)

        ms.reset()
        ms.scale(60f, 60f, 60f)
        shaders.beginSky(
            ms.current(),
            0.03f, 0.04f, 0.09f,
            0.10f, 0.14f, 0.22f,
            0.4f, 0.6f, 0.5f,
            1.0f, 0.85f, 0.6f,
            0.85f, totalTime,
        )
        shaders.drawSkyMesh(meshes.sphere)

        shaders.beginLit(
            0.42f, 0.80f, 0.55f,
            1.2f, 1.15f, 1.08f,
            0.38f, 0.44f, 0.56f,
            0.16f, 0.16f, 0.22f,
            0f, camY, dist,
            0.05f, 0.06f, 0.10f,
            16f, 55f,
            0.65f, 0f, totalTime,
        )

        ms.reset()
        ms.scale(34f, 1f, 34f)
        shaders.drawLit(meshes.plane, ms.current(), 0.75f, 0.78f, 0.86f, 1f, 64f, 0.65f, 0f, 0.1f, 0.2f, 0.7f, 1f, textures.showroomFloor, 10f, 10f)

        val padScale = if (spec.isBike) 3.4f else 6.4f
        ms.reset()
        ms.translate(0f, 0.07f, 0f)
        ms.scale(padScale, 0.14f, padScale)
        shaders.drawLit(meshes.cylinder, ms.current(), 0.10f, 0.12f, 0.16f, 1f, 88f, 0.9f)

        ms.reset()
        ms.translate(0f, 0.15f, 0f)
        ms.scale(padScale * 0.98f, 0.20f, padScale * 0.98f)
        shaders.drawLit(meshes.ring, ms.current(), 1.0f, 0.76f, 0.22f, 1f, 96f, 1f, 1.4f)

        vehicleRenderer.drawVehicle(
            spec = spec,
            x = 0f, y = 0.14f, z = 0f,
            yawRad = showroomYawDeg * GlMath.DEG2RAD,
            wheelSpinDeg = 0f,
            steerDeg = 12f,
            pitchDeg = 0f,
            rollDeg = 0f,
            customization = showroomVehicleCustom,
            headlightsOn = true,
            braking = false,
            policeFlashTime = totalTime,
        )
    }

    private fun drawWorldScene(dt: Float, cinematicMenu: Boolean) {
        if (!cinematicMenu) {
            sim.step(dt)
        } else {
            sim.stepMenuIdle(dt)
        }

        val graphics = sim.graphicsQuality
        val weather = sim.weatherType
        val hour = sim.currentHour

        // Dynamic Day-Night lighting curve
        val sunAngle = ((hour - 6f) / 12f) * Math.PI.toFloat()
        val sunElev = sin(sunAngle)
        val sunX = cos(sunAngle) * 0.78f
        val sunY = if (sunElev > 0.05f) sunElev else 0.35f // moon above horizon at night
        val sunZ = 0.45f
        val nightFactor = GlMath.clamp((-sunElev + 0.18f) * 2.2f, 0f, 1f)
        val sunsetFactor = GlMath.clamp(1f - abs(sunElev - 0.12f) * 4.5f, 0f, 1f) * (1f - nightFactor * 0.7f)

        val isFoggy = weather == WeatherType.FOG
        val isRain = weather == WeatherType.RAIN
        val isCloudy = weather == WeatherType.CLOUDY || isRain

        val realm = sim.activeRealm
        val isDarkWorld = realm == RealmType.DARK_WORLD
        val isPowerIsland = realm == RealmType.POWER_ISLAND

        val topR = when {
            isDarkWorld -> 0.14f
            isPowerIsland -> 0.08f
            else -> GlMath.lerp(GlMath.lerp(0.18f, 0.04f, nightFactor), 0.30f, sunsetFactor) * (if (isCloudy) 0.72f else 1f)
        }
        val topG = when {
            isDarkWorld -> 0.03f
            isPowerIsland -> 0.44f
            else -> GlMath.lerp(GlMath.lerp(0.46f, 0.06f, nightFactor), 0.24f, sunsetFactor) * (if (isCloudy) 0.76f else 1f)
        }
        val topB = when {
            isDarkWorld -> 0.22f
            isPowerIsland -> 0.62f
            else -> GlMath.lerp(GlMath.lerp(0.84f, 0.16f, nightFactor), 0.44f, sunsetFactor) * (if (isCloudy) 0.80f else 1f)
        }

        val horR = when {
            isDarkWorld -> 0.30f
            isPowerIsland -> 0.42f
            else -> GlMath.lerp(GlMath.lerp(0.66f, 0.08f, nightFactor), 0.92f, sunsetFactor) * (if (isCloudy) 0.72f else 1f)
        }
        val horG = when {
            isDarkWorld -> 0.08f
            isPowerIsland -> 0.84f
            else -> GlMath.lerp(GlMath.lerp(0.78f, 0.11f, nightFactor), 0.46f, sunsetFactor) * (if (isCloudy) 0.74f else 1f)
        }
        val horB = when {
            isDarkWorld -> 0.34f
            isPowerIsland -> 0.76f
            else -> GlMath.lerp(GlMath.lerp(0.92f, 0.20f, nightFactor), 0.36f, sunsetFactor) * (if (isCloudy) 0.78f else 1f)
        }

        val lightR = if (isDarkWorld) 0.92f else GlMath.lerp(1.05f, 0.38f, nightFactor) + sunsetFactor * 0.32f
        val lightG = if (isDarkWorld) 0.45f else GlMath.lerp(1.00f, 0.48f, nightFactor) - sunsetFactor * 0.08f
        val lightB = if (isDarkWorld) 0.96f else GlMath.lerp(0.92f, 0.72f, nightFactor) - sunsetFactor * 0.24f

        val ambSkyR = if (isDarkWorld) 0.30f else GlMath.lerp(0.48f, 0.18f, nightFactor)
        val ambSkyG = if (isDarkWorld) 0.16f else GlMath.lerp(0.56f, 0.24f, nightFactor)
        val ambSkyB = if (isDarkWorld) 0.42f else GlMath.lerp(0.68f, 0.38f, nightFactor)

        val fogStart = if (isFoggy || isDarkWorld) 38f else graphics.drawDistance * 0.36f
        val fogEnd = if (isFoggy) 155f else if (isDarkWorld) 210f else graphics.drawDistance

        // Camera setup
        val camPos = Vec3()
        val camTarget = Vec3()
        if (cinematicMenu) {
            val orbit = totalTime * 0.18f
            camPos.set(sim.playerPos.x + sin(orbit) * 4.6f, 2.0f, sim.playerPos.z + cos(orbit) * 4.6f)
            camTarget.set(sim.playerPos.x, 1.35f, sim.playerPos.z)
        } else {
            camPos.copyFrom(sim.cameraPos)
            camTarget.copyFrom(sim.cameraTarget)
        }

        val fov = if (!cinematicMenu && sim.inVehicle && sim.cockpitCamera) 72f else if (sim.isFlying) 64f else 58f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.20f, graphics.drawDistance + 120f)
        Matrix.setLookAtM(viewMatrix, 0, camPos.x, camPos.y, camPos.z, camTarget.x, camTarget.y, camTarget.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        shaders.setViewProjection(vpMatrix)

        GLES20.glClearColor(horR, horG, horB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Sky Dome centered on camera
        ms.reset()
        ms.translate(camPos.x, camPos.y, camPos.z)
        ms.scale(420f, 420f, 420f)
        shaders.beginSky(
            ms.current(),
            topR, topG, topB,
            horR, horG, horB,
            sunX, sunY, sunZ,
            if (nightFactor > 0.6f) 0.72f else 1.0f,
            if (nightFactor > 0.6f) 0.82f else 0.90f,
            if (nightFactor > 0.6f) 1.0f else 0.65f,
            nightFactor, totalTime,
        )
        shaders.drawSkyMesh(meshes.sphere)

        // 2. Lit World Pass
        val detectiveVal = if (!cinematicMenu && sim.detectiveVision) 0.82f else 0f
        shaders.beginLit(
            sunX, sunY, sunZ,
            lightR, lightG, lightB,
            ambSkyR, ambSkyG, ambSkyB,
            0.18f, 0.19f, 0.22f,
            camPos.x, camPos.y, camPos.z,
            horR, horG, horB,
            fogStart, fogEnd,
            nightFactor, detectiveVal, totalTime,
        )

        drawTerrainAndWater()
        drawRoadsAndRamps(graphics.drawDistance, camPos)
        drawBuildings(graphics.drawDistance, camPos, nightFactor)
        drawTrees(graphics.drawDistance, graphics.treeDensity, camPos)
        drawStreetLamps(graphics.drawDistance, camPos, nightFactor)

        // NPC Pedestrians (tight squared-distance culling)
        val npcMaxSq = (graphics.drawDistance * 0.42f) * (graphics.drawDistance * 0.42f)
        for (i in 0 until sim.npcs.size.coerceAtMost(graphics.npcCount)) {
            val npc = sim.npcs[i]
            val dx = npc.pos.x - camPos.x
            val dz = npc.pos.z - camPos.z
            if (dx * dx + dz * dz > npcMaxSq) continue
            heroRenderer.drawNpc(npc.pos.x, 0f, npc.pos.z, npc.yaw, npc.walkPhase, npc.shirtArgb, npc.pantsArgb)
        }

        // Parked Player Vehicles & AI Traffic Vehicles
        val vehMaxSq = (graphics.drawDistance * 0.65f) * (graphics.drawDistance * 0.65f)
        val headlightsOn = nightFactor > 0.25f || isFoggy || isRain
        for (v in sim.vehicles) {
            val dx = v.pos.x - camPos.x
            val dz = v.pos.z - camPos.z
            if (dx * dx + dz * dz > vehMaxSq) continue
            // Hide car exterior when player is inside in cockpit camera
            if (!cinematicMenu && sim.activeVehicle === v && sim.cockpitCamera && !v.spec.isBike) continue
            vehicleRenderer.drawVehicle(
                spec = v.spec,
                x = v.pos.x, y = v.pos.y, z = v.pos.z,
                yawRad = v.yaw,
                wheelSpinDeg = v.wheelSpinDeg,
                steerDeg = v.steerAngle * GlMath.RAD2DEG,
                pitchDeg = v.pitchDeg,
                rollDeg = v.rollDeg,
                customization = sim.getCustomization(v.spec.id),
                headlightsOn = headlightsOn || sim.activeVehicle === v,
                braking = v.braking,
                policeFlashTime = totalTime,
            )
        }

        // Mission Enemies (Drones, Armored Enforcers & Shadow Warrior Boss)
        for (e in sim.enemies) {
            if (!e.alive) continue
            if (e.isBoss) {
                heroRenderer.drawShadowWarriorBoss(
                    x = e.pos.x, y = e.pos.y, z = e.pos.z,
                    yawRad = e.yaw, time = totalTime,
                    hpRatio = (e.hp / e.maxHp).coerceIn(0f, 1f),
                )
            } else {
                heroRenderer.drawEnemyDrone(e.pos.x, e.pos.y, e.pos.z, totalTime, e.isHumanoid)
            }
        }

        // Player Character (hidden only inside enclosed car cockpit)
        val activeCar = sim.activeVehicle
        val showHero = cinematicMenu || activeCar == null || activeCar.spec.isBike
        if (showHero) {
            heroRenderer.drawHero(
                heroType = sim.selectedHero,
                x = sim.playerPos.x,
                y = sim.playerPos.y,
                z = sim.playerPos.z,
                yawRad = sim.playerYaw,
                anim = sim.heroAnim,
            )
        }

        // Real 3D Cockpit Interior overlay when driving in first-person
        if (!cinematicMenu && activeCar != null && sim.cockpitCamera && !activeCar.spec.isBike) {
            shaders.beginLit(
                sunX, sunY, sunZ,
                lightR, lightG, lightB,
                ambSkyR * 1.15f, ambSkyG * 1.15f, ambSkyB * 1.15f,
                0.24f, 0.25f, 0.28f,
                camPos.x, camPos.y, camPos.z,
                horR, horG, horB,
                fogStart, fogEnd,
                nightFactor, detectiveVal, totalTime,
            )
            vehicleRenderer.drawCockpitInterior(
                spec = activeCar.spec,
                x = activeCar.pos.x, y = activeCar.pos.y, z = activeCar.pos.z,
                yawRad = activeCar.yaw,
                pitchDeg = activeCar.pitchDeg,
                rollDeg = activeCar.rollDeg,
                steerDeg = activeCar.steerAngle * GlMath.RAD2DEG,
                speedRatio = (abs(activeCar.speed) / activeCar.spec.maxSpeed).coerceIn(0f, 1f),
                paintArgb = sim.getCustomization(activeCar.spec.id)?.colorArgb ?: activeCar.spec.defaultColor,
                headlightsOn = headlightsOn,
            )
        }

        // FX Pass: Web line, Energy blasts, Energy waves, Mission Checkpoints, Rain
        drawFxPass(camPos, graphics.rainCount, isRain)
    }

    private fun drawTerrainAndWater() {
        // City concrete base slab
        ms.reset()
        ms.translate(0f, -0.02f, 20f)
        ms.scale(220f, 1f, 240f)
        shaders.drawLit(meshes.plane, ms.current(), 0.72f, 0.74f, 0.78f, 1f, 10f, 0.1f, 0f, 0f, 0f, 0f, 0f, textures.sidewalk, 28f, 30f)

        // Grass / Forest / Foothills base
        ms.reset()
        ms.translate(20f, -0.06f, -110f)
        ms.scale(420f, 1f, 260f)
        shaders.drawLit(meshes.plane, ms.current(), 0.90f, 0.96f, 0.88f, 1f, 8f, 0.08f, 0f, 0f, 0f, 0f, 0f, textures.grass, 32f, 24f)

        // South outer grass plain
        ms.reset()
        ms.translate(-40f, -0.06f, 160f)
        ms.scale(480f, 1f, 180f)
        shaders.drawLit(meshes.plane, ms.current(), 0.88f, 0.94f, 0.84f, 1f, 8f, 0.08f, 0f, 0f, 0f, 0f, 0f, textures.grass, 36f, 16f)

        // Desert Redrock region (Northwest)
        ms.reset()
        ms.translate(-140f, -0.03f, -140f)
        ms.scale(150f, 1f, 150f)
        shaders.drawLit(meshes.plane, ms.current(), 1f, 0.94f, 0.88f, 1f, 12f, 0.12f, 0f, 0f, 0f, 0f, 0f, textures.desert, 16f, 16f)

        // Golden Beach coastline (East)
        ms.reset()
        ms.translate(166f, -0.01f, 0f)
        ms.scale(68f, 1f, 260f)
        shaders.drawLit(meshes.plane, ms.current(), 1f, 0.96f, 0.88f, 1f, 14f, 0.15f, 0f, 0f, 0f, 0f, 0f, textures.sand, 8f, 28f)

        // Reflective Animated River & Ocean Water
        ms.reset()
        ms.translate(120f, -0.18f, 0f)
        ms.scale(64f, 1f, 340f)
        shaders.drawLit(meshes.plane, ms.current(), 0.10f, 0.42f, 0.68f, 0.92f, 90f, 0.92f, 0.05f, 0.35f, 0.5f, 0.85f, 1f, 0, 1f, 1f, 2f)

        ms.reset()
        ms.translate(280f, -0.18f, 0f)
        ms.scale(190f, 1f, 440f)
        shaders.drawLit(meshes.plane, ms.current(), 0.08f, 0.34f, 0.60f, 0.95f, 96f, 0.95f, 0.04f, 0.38f, 0.45f, 0.82f, 1f, 0, 1f, 1f, 2f)
    }

    private fun drawRoadsAndRamps(drawDist: Float, camPos: Vec3) {
        val maxSq = (drawDist + 130f) * (drawDist + 130f)
        for (r in sim.world.roads) {
            val dx = r.x - camPos.x
            val dz = r.z - camPos.z
            if (dx * dx + dz * dz > maxSq) continue
            ms.reset()
            ms.translate(r.x, r.y, r.z)
            if (r.rotateY != 0f) ms.rotate(r.rotateY, 0f, 1f, 0f)
            val width = if (r.rotateY == 90f) r.d else r.w
            val length = if (r.rotateY == 90f) r.w else r.d
            ms.scale(width, 1f, length)
            val tex = if (r.isHighway) textures.highwayAsphalt else textures.roadAsphalt
            shaders.drawLit(meshes.plane, ms.current(), 0.96f, 0.96f, 0.98f, 1f, 28f, 0.32f, 0f, 0.04f, 0.5f, 0.6f, 0.7f, tex, r.texScaleX, r.texScaleY)
        }

        // Stunt Ramps
        for (ramp in sim.world.ramps) {
            ms.reset()
            ms.translate(ramp.x, ramp.h * 0.25f, ramp.z)
            ms.rotate(ramp.yawDeg, 0f, 1f, 0f)
            ms.rotate(-14f, 1f, 0f, 0f)
            ms.scale(ramp.w, 0.4f, ramp.d)
            shaders.drawLit(meshes.cube, ms.current(), 0.94f, 0.62f, 0.14f, 1f, 40f, 0.45f, 0.08f)
        }
    }

    private fun drawBuildings(drawDist: Float, camPos: Vec3, nightFactor: Float) {
        for (b in sim.world.buildings) {
            val dx = b.x - camPos.x
            val dz = b.z - camPos.z
            if (dx * dx + dz * dz > (drawDist + 60f) * (drawDist + 60f)) continue

            ms.reset()
            if (b.kind == BuildingKind.MOUNTAIN_PEAK) {
                ms.translate(b.x, b.y + b.h * 0.48f, b.z)
                ms.scale(b.w, b.h, b.d)
                val r = if (b.accentArgb == 0xFFB86B43.toInt()) 0.70f else 0.36f
                val g = if (b.accentArgb == 0xFFB86B43.toInt()) 0.42f else 0.40f
                val bl = if (b.accentArgb == 0xFFB86B43.toInt()) 0.28f else 0.44f
                shaders.drawLit(meshes.cone, ms.current(), r, g, bl, 1f, 10f, 0.08f)
                // Snow cap on tall alpine peaks
                if (b.h > 42f && b.accentArgb != 0xFFB86B43.toInt()) {
                    ms.reset()
                    ms.translate(b.x, b.y + b.h * 0.84f, b.z)
                    ms.scale(b.w * 0.30f, b.h * 0.26f, b.d * 0.30f)
                    shaders.drawLit(meshes.cone, ms.current(), 0.92f, 0.95f, 0.99f, 1f, 16f, 0.2f)
                }
                continue
            }

            if (b.kind == BuildingKind.BRIDGE_PILLAR) {
                ms.translate(b.x, b.y + b.h * 0.5f, b.z)
                ms.scale(b.w, b.h, b.d)
                shaders.drawLit(meshes.cube, ms.current(), 0.54f, 0.56f, 0.60f, 1f, 18f, 0.2f)
                continue
            }

            val tex = when (b.kind) {
                BuildingKind.SKYSCRAPER_WARM, BuildingKind.MALL -> textures.skyscraperWarm
                BuildingKind.APARTMENT -> textures.apartment
                else -> textures.skyscraperBlue
            }
            val repX = (b.w / 10f).coerceAtLeast(1f)
            val repY = (b.h / 18f).coerceAtLeast(1f)
            ms.translate(b.x, b.y + b.h * 0.5f, b.z)
            ms.scale(b.w, b.h, b.d)
            shaders.drawLit(meshes.cube, ms.current(), 0.92f, 0.94f, 0.98f, 1f, 52f, 0.58f, 0f, 0.14f, 0.45f, 0.72f, 1f, tex, repX, repY, 1f)

            // Signature rooftop beacon & trim on key landmark buildings
            if (b.kind == BuildingKind.JNSP_HQ || b.kind == BuildingKind.POLICE || b.kind == BuildingKind.HOSPITAL || b.kind == BuildingKind.GARAGE || b.kind == BuildingKind.MALL) {
                ms.reset()
                ms.translate(b.x, b.topY + 0.45f, b.z)
                ms.scale(b.w + 0.5f, 0.8f, b.d + 0.5f)
                shaders.drawLitArgb(meshes.cube, ms.current(), b.accentArgb, 1f, 80f, 0.9f, 0.55f + nightFactor * 0.9f)

                if (b.kind == BuildingKind.JNSP_HQ) {
                    // Iconic JNSP reactor spire + floating glowing cyan halo
                    ms.reset()
                    ms.translate(b.x, b.topY + 5.5f, b.z)
                    ms.scale(1.6f, 11f, 1.6f)
                    shaders.drawLit(meshes.cylinder, ms.current(), 0.12f, 0.14f, 0.18f, 1f, 80f, 0.9f)

                    ms.reset()
                    ms.translate(b.x, b.topY + 11f, b.z)
                    ms.rotate(totalTime * 32f, 0f, 1f, 0f)
                    ms.scale(4.8f, 4.8f, 4.8f)
                    shaders.drawLit(meshes.diamond, ms.current(), 0.0f, 0.86f, 1.0f, 1f, 96f, 1f, 1.8f)
                }
            }
        }
    }

    private fun drawTrees(drawDist: Float, density: Int, camPos: Vec3) {
        val step = when (density) {
            1 -> 4
            2 -> 2
            else -> 1
        }
        val distSqMax = (drawDist * 0.62f) * (drawDist * 0.62f)
        val trunkSqMax = 75f * 75f
        for (i in sim.world.trees.indices step step) {
            val tr = sim.world.trees[i]
            val dx = tr.x - camPos.x
            val dz = tr.z - camPos.z
            val dSq = dx * dx + dz * dz
            if (dSq > distSqMax) continue
            val sway = sin(totalTime * 1.4f + tr.x * 0.25f) * 2.5f

            // Skip small trunk mesh for distant trees (LOD optimization)
            if (dSq < trunkSqMax) {
                ms.reset()
                ms.translate(tr.x, 1.8f * tr.scale, tr.z)
                ms.scale(0.65f * tr.scale, 3.6f * tr.scale, 0.65f * tr.scale)
                shaders.drawLit(meshes.cylinder, ms.current(), 0.32f, 0.22f, 0.14f, 1f, 8f, 0.05f, 0f, 0f)
            }

            // Foliage with subtle wind sway
            ms.reset()
            ms.translate(tr.x, (if (tr.isPine) 4.6f else 4.4f) * tr.scale, tr.z)
            ms.rotate(sway, 0f, 0f, 1f)
            if (tr.isPine) {
                ms.scale(3.6f * tr.scale, 5.4f * tr.scale, 3.6f * tr.scale)
                shaders.drawLit(meshes.cone, ms.current(), 0.14f, 0.36f, 0.18f, 1f, 10f, 0.08f, 0f, 0f)
            } else {
                ms.scale(3.4f * tr.scale, 3.0f * tr.scale, 3.4f * tr.scale)
                shaders.drawLit(meshes.sphere, ms.current(), 0.20f, 0.48f, 0.20f, 1f, 10f, 0.08f, 0f, 0f)
            }
        }
    }

    private fun drawStreetLamps(drawDist: Float, camPos: Vec3, nightFactor: Float) {
        val distSqMax = (drawDist * 0.48f) * (drawDist * 0.48f)
        for (l in sim.world.lamps) {
            val dx = l.x - camPos.x
            val dz = l.z - camPos.z
            if (dx * dx + dz * dz > distSqMax) continue

            ms.reset()
            ms.translate(l.x, 3.8f, l.z)
            ms.scale(0.18f, 7.6f, 0.18f)
            shaders.drawLit(meshes.cylinder, ms.current(), 0.22f, 0.25f, 0.29f, 1f, 40f, 0.45f)

            ms.reset()
            ms.translate(l.x, 7.6f, l.z)
            ms.scale(0.75f, 0.22f, 0.75f)
            shaders.drawLit(meshes.sphere, ms.current(), 1.0f, 0.92f, 0.70f, 1f, 80f, 0.9f, 0.35f + nightFactor * 1.9f)
        }
    }

    private fun drawFxPass(camPos: Vec3, rainCount: Int, isRain: Boolean) {
        shaders.beginFx()

        // Active Energy Blast projectiles
        for (p in sim.projectiles) {
            ms.reset()
            ms.translate(p.pos.x, p.pos.y, p.pos.z)
            val s = p.radius * 2.2f
            ms.scale(s, s, s)
            shaders.drawFxMesh(meshes.sphere, ms.current(), p.r, p.g, p.b, 0.95f)
        }

        // Expanding Blue Energy Wave rings
        for (w in sim.waves) {
            ms.reset()
            ms.translate(w.x, w.y, w.z)
            ms.scale(w.radius * 2f, 1.2f, w.radius * 2f)
            shaders.drawFxMesh(meshes.ring, ms.current(), w.r, w.g, w.b, w.alpha)
        }

        // Visible 3D Web-Swing / Grapple Line
        if (sim.isWebSwinging) {
            webLineBuffer.position(0)
            webLineBuffer.put(sim.playerPos.x)
            webLineBuffer.put(sim.playerPos.y + 1.45f)
            webLineBuffer.put(sim.playerPos.z)
            webLineBuffer.put(sim.webAnchor.x)
            webLineBuffer.put(sim.webAnchor.y)
            webLineBuffer.put(sim.webAnchor.z)
            shaders.drawFxLines(webLineBuffer, 2, 5.5f, 0.92f, 0.96f, 1.0f, 0.95f)
        }

        // Active Mission Checkpoint / Beacon
        val target = sim.currentMissionTarget()
        if (target != null) {
            val pulse = 1f + sin(totalTime * 5f) * 0.12f
            ms.reset()
            ms.translate(target.x, 1.2f, target.z)
            ms.rotate(totalTime * 45f, 0f, 1f, 0f)
            ms.scale(5.2f * pulse, 2.2f, 5.2f * pulse)
            shaders.drawFxMesh(meshes.ring, ms.current(), 0.0f, 0.88f, 1.0f, 0.82f)

            ms.reset()
            ms.translate(target.x, 18f, target.z)
            ms.scale(0.8f, 36f, 0.8f)
            shaders.drawFxMesh(meshes.cylinder, ms.current(), 0.0f, 0.86f, 1.0f, 0.28f)
        }

        // Custom World Map Waypoint Beacon
        val cwX = sim.customWaypointX
        val cwZ = sim.customWaypointZ
        if (cwX != null && cwZ != null) {
            ms.reset()
            ms.translate(cwX, 16f, cwZ)
            ms.scale(0.65f, 32f, 0.65f)
            shaders.drawFxMesh(meshes.cylinder, ms.current(), 1.0f, 0.78f, 0.18f, 0.34f)
        }

        // Weather Rain Streaks
        if (isRain && rainCount > 0) {
            val count = rainCount.coerceAtMost(maxRain)
            for (i in 0 until count) {
                val base = i * 3
                rainCoords[base + 1] -= 0.85f
                if (rainCoords[base + 1] < 0f) rainCoords[base + 1] = 24f
                val rx = camPos.x + rainCoords[base]
                val ry = rainCoords[base + 1]
                val rz = camPos.z + rainCoords[base + 2]
                val o = i * 6
                rainLineFloats[o] = rx
                rainLineFloats[o + 1] = ry
                rainLineFloats[o + 2] = rz
                rainLineFloats[o + 3] = rx - 0.12f
                rainLineFloats[o + 4] = ry - 1.25f
                rainLineFloats[o + 5] = rz - 0.08f
            }
            rainBuffer.position(0)
            rainBuffer.put(rainLineFloats, 0, count * 6)
            shaders.drawFxLines(rainBuffer, count * 2, 2.0f, 0.72f, 0.84f, 0.98f, 0.45f)
        }
    }
}
