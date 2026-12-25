package com.example.game.engine

import com.example.game.model.HeroType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class HeroAnimState(
    var animTime: Float = 0f,
    var speedNorm: Float = 0f,       // 0 idle, 0.5 walk, 1.0 run, 1.4 sprint
    var isAirborne: Boolean = false,
    var isFlying: Boolean = false,
    var isWebSwinging: Boolean = false,
    var isRidingBike: Boolean = false,
    var isAttacking: Boolean = false,
    var attackProgress: Float = 0f,  // 0..1
    var isPowerCasting: Boolean = false,
    var powerProgress: Float = 0f,
    var isShieldActive: Boolean = false,
    var isStealth: Boolean = false,
    var steerAngle: Float = 0f,
    var velocityY: Float = 0f,
    var capeTrail: Float = 0f,
)

class HeroRenderer(
    private val shaders: ShaderProgram,
    private val meshes: SharedMeshes,
    private val textures: TextureFactory,
) {
    private val ms = MatrixStack(18)

    fun drawHero(
        heroType: HeroType,
        x: Float, y: Float, z: Float,
        yawRad: Float,
        anim: HeroAnimState,
        scale: Float = 1f,
    ) {
        ms.reset()
        ms.translate(x, y, z)
        ms.rotate(yawRad * GlMath.RAD2DEG, 0f, 1f, 0f)
        if (scale != 1f) ms.scale(scale, scale, scale)

        val t = anim.animTime
        val runAmp = anim.speedNorm.coerceIn(0f, 1.5f)
        val stride = sin(t * if (runAmp > 0.8f) 11f else 7.5f) * runAmp
        val oppStride = -stride
        val bob = if (anim.isFlying || anim.isRidingBike) 0f else abs(cos(t * if (runAmp > 0.8f) 11f else 7.5f)) * 0.055f * runAmp
        val breath = sin(t * 2.2f) * 0.014f

        // Palette per superhero
        val suitR: Float; val suitG: Float; val suitB: Float
        val accentR: Float; val accentG: Float; val accentB: Float
        val eyeR: Float; val eyeG: Float; val eyeB: Float
        val emblemR: Float; val emblemG: Float; val emblemB: Float
        when (heroType) {
            HeroType.JNSP_MASTER -> {
                suitR = 0.09f; suitG = 0.10f; suitB = 0.13f
                accentR = 0.62f; accentG = 0.07f; accentB = 0.12f
                eyeR = 1.0f; eyeG = 0.12f; eyeB = 0.16f
                emblemR = 0.05f; emblemG = 0.85f; emblemB = 1.0f
            }
            HeroType.SPIDER_STRIKER -> {
                suitR = 0.68f; suitG = 0.08f; suitB = 0.12f
                accentR = 0.10f; accentG = 0.12f; accentB = 0.16f
                eyeR = 0.96f; eyeG = 0.98f; eyeB = 1.0f
                emblemR = 0.08f; emblemG = 0.08f; emblemB = 0.10f
            }
            HeroType.DARK_DETECTIVE -> {
                suitR = 0.11f; suitG = 0.12f; suitB = 0.15f
                accentR = 0.22f; accentG = 0.24f; accentB = 0.29f
                eyeR = 0.82f; eyeG = 0.92f; eyeB = 1.0f
                emblemR = 0.72f; emblemG = 0.58f; emblemB = 0.22f
            }
            HeroType.BLADE_HUNTER -> {
                suitR = 0.10f; suitG = 0.10f; suitB = 0.12f
                accentR = 0.34f; accentG = 0.10f; accentB = 0.16f
                eyeR = 0.92f; eyeG = 0.22f; eyeB = 0.28f
                emblemR = 0.0f; emblemG = 0.88f; emblemB = 0.76f
            }
        }

        val stealthAlpha = if (anim.isStealth) 0.48f else 1f
        val rimR = if (heroType == HeroType.JNSP_MASTER) 0.1f else 0.35f
        val rimG = if (heroType == HeroType.JNSP_MASTER) 0.76f else 0.65f
        val rimB = 1.0f

        // Whole body lean for sprint, flight, web swing, or bike riding
        if (anim.isFlying) {
            ms.translate(0f, 1.05f, 0f)
            ms.rotate(66f * runAmp.coerceAtLeast(0.4f).coerceAtMost(1.1f), 1f, 0f, 0f)
            ms.translate(0f, -1.05f, 0f)
        } else if (anim.isWebSwinging) {
            ms.translate(0f, 1.1f, 0f)
            ms.rotate(28f, 1f, 0f, 0f)
            ms.translate(0f, -1.1f, 0f)
        } else if (anim.isRidingBike) {
            ms.translate(0f, 0.52f, -0.10f)
            ms.rotate(28f, 1f, 0f, 0f)
            ms.translate(0f, -0.92f, 0f)
        } else if (runAmp > 0.2f) {
            ms.rotate(runAmp * 9f, 1f, 0f, 0f)
        }

        val hipY = 0.98f + bob
        val useCarbon = if (heroType == HeroType.JNSP_MASTER || heroType == HeroType.DARK_DETECTIVE) textures.armorCarbon else 0

        // --- PELVIS / WAIST ---
        ms.push()
        ms.translate(0f, hipY, 0f)
        ms.scale(0.36f, 0.18f, 0.22f)
        shaders.drawLit(meshes.cube, ms.current(), suitR, suitG, suitB, stealthAlpha, 38f, 0.5f, 0f, 0.25f, rimR, rimG, rimB, useCarbon, 2f, 2f)
        ms.pop()

        // Tactical utility belt (Detective & JNSP & Hunter)
        ms.push()
        ms.translate(0f, hipY + 0.08f, 0f)
        ms.scale(0.39f, 0.075f, 0.245f)
        val beltR = if (heroType == HeroType.DARK_DETECTIVE) 0.78f else accentR
        val beltG = if (heroType == HeroType.DARK_DETECTIVE) 0.62f else accentG
        val beltB = if (heroType == HeroType.DARK_DETECTIVE) 0.20f else accentB
        shaders.drawLit(meshes.cube, ms.current(), beltR, beltG, beltB, stealthAlpha, 64f, 0.75f, 0f, 0.2f, rimR, rimG, rimB)
        ms.pop()

        // --- UPPER TORSO ---
        ms.push()
        ms.translate(0f, hipY + 0.36f + breath, 0f)

        // Athletic V-taper armored chest
        ms.push()
        ms.scale(0.42f, 0.52f, 0.25f)
        shaders.drawLit(meshes.torso, ms.current(), suitR, suitG, suitB, stealthAlpha, 48f, 0.65f, 0f, 0.32f, rimR, rimG, rimB, useCarbon, 2f, 2f)
        ms.pop()

        // Chest armor plates (deep red for JNSP Master, dark steel for Detective)
        ms.push()
        ms.translate(0f, 0.06f, 0.08f)
        ms.scale(0.40f, 0.26f, 0.16f)
        shaders.drawLit(meshes.torso, ms.current(), accentR, accentG, accentB, stealthAlpha, 60f, 0.78f, 0f, 0.35f, rimR, rimG, rimB)
        ms.pop()

        // Abdominal armor ridges
        for (ab in 0 until 2) {
            ms.push()
            ms.translate(0f, -0.10f - ab * 0.09f, 0.11f)
            ms.scale(0.24f - ab * 0.03f, 0.065f, 0.06f)
            shaders.drawLit(meshes.cube, ms.current(), accentR * 0.85f, accentG * 0.85f, accentB * 0.85f, stealthAlpha, 48f, 0.55f)
            ms.pop()
        }

        // Signature Chest Emblem
        if (heroType == HeroType.JNSP_MASTER) {
            // Glowing cyan-blue diamond reactor core + metallic bezel
            ms.push()
            ms.translate(0f, 0.08f, 0.175f)
            ms.scale(0.145f, 0.175f, 0.06f)
            shaders.drawLit(meshes.diamond, ms.current(), 0.06f, 0.08f, 0.12f, 1f, 80f, 0.9f)
            ms.pop()

            val corePulse = 0.85f + 0.15f * sin(t * 4.5f)
            ms.push()
            ms.translate(0f, 0.08f, 0.195f)
            ms.scale(0.10f * corePulse, 0.13f * corePulse, 0.05f)
            shaders.drawLit(meshes.diamond, ms.current(), emblemR, emblemG, emblemB, 1f, 90f, 1.0f, 1.4f, 0.9f, 0.2f, 0.9f, 1.0f)
            ms.pop()
        } else if (heroType == HeroType.SPIDER_STRIKER) {
            // Stylized spider emblem
            ms.push()
            ms.translate(0f, 0.07f, 0.175f)
            ms.scale(0.06f, 0.12f, 0.04f)
            shaders.drawLit(meshes.sphere, ms.current(), 0.05f, 0.05f, 0.07f, 1f, 64f, 0.8f)
            ms.pop()
            for (side in listOf(-1f, 1f)) {
                for (leg in 0 until 2) {
                    ms.push()
                    ms.translate(side * 0.08f, 0.07f + (if (leg == 0) 0.03f else -0.03f), 0.17f)
                    ms.rotate(side * (if (leg == 0) -35f else 35f), 0f, 0f, 1f)
                    ms.scale(0.12f, 0.018f, 0.025f)
                    shaders.drawLit(meshes.cube, ms.current(), 0.06f, 0.06f, 0.08f, 1f, 64f, 0.8f)
                    ms.pop()
                }
            }
        } else {
            // Crest plate for Detective / Hunter
            ms.push()
            ms.translate(0f, 0.08f, 0.175f)
            ms.scale(0.22f, 0.065f, 0.04f)
            shaders.drawLit(meshes.diamond, ms.current(), emblemR, emblemG, emblemB, 1f, 80f, 0.9f, if (heroType == HeroType.BLADE_HUNTER) 0.6f else 0.1f)
            ms.pop()
        }

        // Back thruster pack for JNSP Master Hero
        if (heroType == HeroType.JNSP_MASTER) {
            for (side in listOf(-1f, 1f)) {
                ms.push()
                ms.translate(side * 0.12f, 0.02f, -0.155f)
                ms.scale(0.09f, 0.24f, 0.08f)
                shaders.drawLit(meshes.cube, ms.current(), 0.16f, 0.18f, 0.22f, 1f, 70f, 0.85f)
                ms.pop()
                // Glowing blue thruster vent
                val thrustGlow = if (anim.isFlying) 1.8f else 0.45f
                ms.push()
                ms.translate(side * 0.12f, -0.11f, -0.155f)
                ms.scale(0.055f, 0.055f, 0.055f)
                shaders.drawLit(meshes.sphere, ms.current(), 0.1f, 0.85f, 1.0f, 1f, 64f, 0.9f, thrustGlow)
                ms.pop()
            }
        }

        // Dynamic flowing CAPE for Dark Detective (multi-segment physics animation)
        if (heroType == HeroType.DARK_DETECTIVE) {
            val baseAngle = 14f + runAmp * 26f + anim.capeTrail * 28f + (if (anim.isAirborne) 22f else 0f)
            val flutter = sin(t * (3.5f + runAmp * 6f)) * (4f + runAmp * 6f)
            ms.push()
            ms.translate(0f, 0.22f, -0.14f)
            for (seg in 0 until 4) {
                ms.rotate((if (seg == 0) baseAngle else 6f) + flutter * (0.25f * seg), 1f, 0f, 0f)
                ms.translate(0f, -0.18f, 0f)
                ms.push()
                val w = 0.50f + seg * 0.10f
                ms.scale(w, 0.38f, 0.035f)
                shaders.drawLit(meshes.cube, ms.current(), 0.07f, 0.08f, 0.11f, stealthAlpha, 18f, 0.22f, 0f, 0.35f, 0.3f, 0.5f, 0.85f)
                ms.pop()
                ms.translate(0f, -0.14f, 0f)
            }
            ms.pop()
        }

        // Long tactical coat tails for Blade Hunter
        if (heroType == HeroType.BLADE_HUNTER) {
            val coatSwing = 12f + runAmp * 24f + sin(t * 5f) * (3f + runAmp * 5f)
            for (side in listOf(-1f, 1f)) {
                ms.push()
                ms.translate(side * 0.14f, -0.22f, -0.11f)
                ms.rotate(coatSwing, 1f, 0f, 0f)
                ms.rotate(side * 6f, 0f, 0f, 1f)
                ms.translate(0f, -0.32f, 0f)
                ms.scale(0.22f, 0.66f, 0.045f)
                shaders.drawLit(meshes.cube, ms.current(), 0.08f, 0.08f, 0.10f, stealthAlpha, 28f, 0.42f, 0f, 0.28f, 0.85f, 0.18f, 0.25f)
                ms.pop()
            }
            // High collar
            ms.push()
            ms.translate(0f, 0.28f, -0.06f)
            ms.scale(0.26f, 0.14f, 0.18f)
            shaders.drawLit(meshes.cube, ms.current(), 0.12f, 0.12f, 0.15f, stealthAlpha, 30f, 0.45f)
            ms.pop()
        }

        // --- NECK & FULLY SEALED HELMET/HEAD ---
        ms.push()
        ms.translate(0f, 0.30f, 0f)
        ms.push()
        ms.scale(0.13f, 0.12f, 0.13f)
        shaders.drawLit(meshes.cylinder, ms.current(), suitR, suitG, suitB, stealthAlpha)
        ms.pop()

        ms.translate(0f, 0.17f, 0.01f)
        if (heroType == HeroType.BLADE_HUNTER) {
            // Stylized tactical head + dark protective visor eyewear
            ms.push()
            ms.scale(0.22f, 0.26f, 0.24f)
            shaders.drawLit(meshes.sphere, ms.current(), 0.20f, 0.15f, 0.13f, stealthAlpha, 18f, 0.2f)
            ms.pop()
            // Short dark hair crest
            ms.push()
            ms.translate(0f, 0.09f, -0.02f)
            ms.scale(0.23f, 0.11f, 0.25f)
            shaders.drawLit(meshes.sphere, ms.current(), 0.06f, 0.06f, 0.08f, stealthAlpha, 18f, 0.25f)
            ms.pop()
            // Dark protective tactical eyewear
            ms.push()
            ms.translate(0f, 0.02f, 0.105f)
            ms.scale(0.19f, 0.055f, 0.05f)
            shaders.drawLit(meshes.cube, ms.current(), 0.04f, 0.05f, 0.08f, 1f, 110f, 1.0f, 0.12f)
            ms.pop()
            // Subtle crimson visor slit glint
            ms.push()
            ms.translate(0f, 0.02f, 0.128f)
            ms.scale(0.16f, 0.014f, 0.02f)
            shaders.drawLit(meshes.cube, ms.current(), eyeR, eyeG, eyeB, 1f, 90f, 1f, 0.9f)
            ms.pop()
        } else {
            // COMPLETELY ENCLOSED HELMET / MASK (Zero exposed human face)
            ms.push()
            ms.scale(0.235f, 0.285f, 0.255f)
            shaders.drawLit(meshes.sphere, ms.current(), suitR, suitG, suitB, stealthAlpha, 72f, 0.85f, 0f, 0.35f, rimR, rimG, rimB, useCarbon, 2f, 2f)
            ms.pop()

            // Helmet faceplate armor contour
            ms.push()
            ms.translate(0f, -0.02f, 0.08f)
            ms.scale(0.18f, 0.19f, 0.14f)
            val faceR = if (heroType == HeroType.JNSP_MASTER) 0.07f else accentR * 0.9f
            val faceG = if (heroType == HeroType.JNSP_MASTER) 0.07f else accentG * 0.9f
            val faceB = if (heroType == HeroType.JNSP_MASTER) 0.09f else accentB * 0.9f
            shaders.drawLit(meshes.torso, ms.current(), faceR, faceG, faceB, stealthAlpha, 78f, 0.88f)
            ms.pop()

            // Red armored crown ridge on JNSP Master Hero
            if (heroType == HeroType.JNSP_MASTER) {
                ms.push()
                ms.translate(0f, 0.11f, -0.01f)
                ms.scale(0.06f, 0.10f, 0.25f)
                shaders.drawLit(meshes.cube, ms.current(), accentR, accentG, accentB, 1f, 76f, 0.85f)
                ms.pop()
                ms.push()
                ms.translate(0f, -0.09f, 0.115f)
                ms.scale(0.12f, 0.045f, 0.06f)
                shaders.drawLit(meshes.cube, ms.current(), accentR, accentG, accentB, 1f, 76f, 0.85f)
                ms.pop()
            }

            // Pointed cowl ears for Dark Detective
            if (heroType == HeroType.DARK_DETECTIVE) {
                for (side in listOf(-1f, 1f)) {
                    ms.push()
                    ms.translate(side * 0.085f, 0.19f, -0.01f)
                    ms.rotate(side * -10f, 0f, 0f, 1f)
                    ms.scale(0.045f, 0.15f, 0.055f)
                    shaders.drawLit(meshes.cone, ms.current(), suitR, suitG, suitB, stealthAlpha, 68f, 0.8f)
                    ms.pop()
                }
            }

            // Glowing Eyes / Expressive Lenses
            for (side in listOf(-1f, 1f)) {
                ms.push()
                ms.translate(side * 0.055f, 0.025f, 0.128f)
                ms.rotate(side * (if (heroType == HeroType.SPIDER_STRIKER) 24f else 14f), 0f, 0f, 1f)
                val ew = if (heroType == HeroType.SPIDER_STRIKER) 0.072f else 0.062f
                val eh = if (heroType == HeroType.SPIDER_STRIKER) 0.036f else 0.020f
                ms.scale(ew, eh, 0.035f)
                shaders.drawLit(meshes.diamond, ms.current(), eyeR, eyeG, eyeB, 1f, 96f, 1.0f, 1.6f)
                ms.pop()
            }
        }
        ms.pop() // end head

        // --- SHOULDERS, ARMS, GLOVES ---
        for (side in listOf(-1f, 1f)) {
            val isRight = side < 0f // character faces +Z; right hand is -X
            var armSwingX = (if (isRight) oppStride else stride) * 32f
            var armRaiseZ = side * 9f
            var elbowBend = -18f - abs(stride) * 20f

            if (anim.isFlying) {
                armSwingX = -15f
                armRaiseZ = side * 22f
                elbowBend = -10f
            } else if (anim.isWebSwinging && isRight) {
                armSwingX = -135f
                elbowBend = -15f
            } else if (anim.isRidingBike) {
                armSwingX = -58f
                armRaiseZ = side * (16f + anim.steerAngle * 10f)
                elbowBend = -24f
            } else if (anim.isAttacking && isRight) {
                val p = anim.attackProgress
                armSwingX = -40f - sin(p * Math.PI.toFloat()) * 90f
                armRaiseZ = side * (15f + p * 35f)
                elbowBend = -30f
            } else if (anim.isPowerCasting) {
                armSwingX = -95f
                armRaiseZ = side * 14f
                elbowBend = -12f
            }

            ms.push()
            ms.translate(side * 0.275f, 0.19f, 0f)

            // Armored shoulder pauldron
            ms.push()
            val pauldronScale = if (heroType == HeroType.JNSP_MASTER || heroType == HeroType.DARK_DETECTIVE) 0.165f else 0.135f
            ms.scale(pauldronScale, pauldronScale * 0.9f, pauldronScale)
            shaders.drawLit(meshes.sphere, ms.current(), accentR, accentG, accentB, stealthAlpha, 68f, 0.85f, 0f, 0.35f, rimR, rimG, rimB)
            ms.pop()

            ms.rotate(armSwingX, 1f, 0f, 0f)
            ms.rotate(armRaiseZ, 0f, 0f, 1f)

            // Upper arm
            ms.translate(0f, -0.155f, 0f)
            ms.push()
            ms.scale(0.125f, 0.30f, 0.125f)
            shaders.drawLit(meshes.limb, ms.current(), suitR, suitG, suitB, stealthAlpha, 36f, 0.45f)
            ms.pop()

            // Elbow & forearm
            ms.translate(0f, -0.155f, 0f)
            ms.rotate(elbowBend, 1f, 0f, 0f)
            ms.translate(0f, -0.14f, 0f)
            ms.push()
            ms.scale(0.112f, 0.29f, 0.112f)
            shaders.drawLit(meshes.forearm, ms.current(), accentR, accentG, accentB, stealthAlpha, 60f, 0.72f)
            ms.pop()

            // Armored glove / fist
            ms.translate(0f, -0.165f, 0f)
            ms.push()
            ms.scale(0.095f, 0.105f, 0.11f)
            shaders.drawLit(meshes.sphere, ms.current(), suitR * 0.9f, suitG * 0.9f, suitB * 0.9f, stealthAlpha, 72f, 0.85f)
            ms.pop()

            // Blade Hunter's plasma katana in right hand when attacking
            if (heroType == HeroType.BLADE_HUNTER && isRight && (anim.isAttacking || anim.isPowerCasting)) {
                ms.push()
                ms.translate(0f, -0.02f, 0.45f)
                ms.rotate(90f, 1f, 0f, 0f)
                // Hilt
                ms.push()
                ms.translate(0f, -0.45f, 0f)
                ms.scale(0.032f, 0.24f, 0.032f)
                shaders.drawLit(meshes.cylinder, ms.current(), 0.2f, 0.22f, 0.26f, 1f, 64f, 0.8f)
                ms.pop()
                // Glowing blade
                ms.push()
                ms.translate(0f, 0.12f, 0f)
                ms.scale(0.026f, 0.96f, 0.075f)
                shaders.drawLit(meshes.cube, ms.current(), 0.08f, 0.94f, 0.86f, 1f, 96f, 1.0f, 1.4f)
                ms.pop()
                ms.pop()
            }

            // JNSP Master Hero palm energy glow when casting
            if (heroType == HeroType.JNSP_MASTER && anim.isPowerCasting) {
                ms.push()
                ms.scale(0.14f, 0.14f, 0.14f)
                shaders.drawLit(meshes.sphere, ms.current(), 0.1f, 0.88f, 1.0f, 0.9f, 90f, 1f, 1.9f)
                ms.pop()
            }

            ms.pop() // end arm
        }

        // Blade Hunter katana sheathed on back when idle
        if (heroType == HeroType.BLADE_HUNTER && !anim.isAttacking && !anim.isPowerCasting) {
            ms.push()
            ms.translate(0.02f, 0.06f, -0.17f)
            ms.rotate(32f, 0f, 0f, 1f)
            ms.push()
            ms.scale(0.042f, 0.96f, 0.036f)
            shaders.drawLit(meshes.cube, ms.current(), 0.15f, 0.16f, 0.20f, stealthAlpha, 72f, 0.85f)
            ms.pop()
            ms.push()
            ms.translate(0f, 0.50f, 0f)
            ms.scale(0.03f, 0.20f, 0.03f)
            shaders.drawLit(meshes.cylinder, ms.current(), 0.85f, 0.16f, 0.22f, stealthAlpha, 64f, 0.7f)
            ms.pop()
            ms.pop()
        }

        ms.pop() // end upper torso

        // --- LEGS & ARMORED BOOTS ---
        for (side in listOf(-1f, 1f)) {
            val isRight = side < 0f
            var hipSwing = (if (isRight) stride else oppStride) * 38f
            var kneeBend = (if (isRight) stride else oppStride).coerceAtLeast(0f) * 38f

            if (anim.isFlying) {
                hipSwing = 6f
                kneeBend = 14f
            } else if (anim.isWebSwinging) {
                hipSwing = if (isRight) -35f else -65f
                kneeBend = if (isRight) 35f else 75f
            } else if (anim.isRidingBike) {
                hipSwing = -72f
                kneeBend = 86f
            } else if (anim.isAirborne) {
                hipSwing = if (isRight) -24f else 18f
                kneeBend = 32f
            }

            ms.push()
            ms.translate(side * 0.115f, hipY - 0.04f, 0f)
            ms.rotate(hipSwing, 1f, 0f, 0f)

            // Thigh
            ms.translate(0f, -0.22f, 0f)
            ms.push()
            ms.scale(0.165f, 0.44f, 0.175f)
            shaders.drawLit(meshes.limb, ms.current(), suitR, suitG, suitB, stealthAlpha, 38f, 0.48f, 0f, 0.22f, rimR, rimG, rimB, useCarbon, 1.5f, 1.5f)
            ms.pop()

            // Knee guard
            ms.translate(0f, -0.22f, 0f)
            ms.rotate(kneeBend, 1f, 0f, 0f)
            ms.push()
            ms.translate(0f, 0f, 0.075f)
            ms.scale(0.095f, 0.095f, 0.06f)
            shaders.drawLit(meshes.sphere, ms.current(), accentR, accentG, accentB, stealthAlpha, 72f, 0.85f)
            ms.pop()

            // Shin / Armored Boot
            ms.translate(0f, -0.21f, 0f)
            ms.push()
            ms.scale(0.145f, 0.42f, 0.155f)
            shaders.drawLit(meshes.forearm, ms.current(), accentR, accentG, accentB, stealthAlpha, 60f, 0.72f)
            ms.pop()

            // Foot / Boot sole
            ms.translate(0f, -0.21f, 0.055f)
            ms.push()
            ms.scale(0.125f, 0.095f, 0.245f)
            shaders.drawLit(meshes.cube, ms.current(), suitR * 0.85f, suitG * 0.85f, suitB * 0.85f, stealthAlpha, 52f, 0.65f)
            ms.pop()

            ms.pop()
        }

        // Translucent glowing Energy Shield dome
        if (anim.isShieldActive) {
            ms.push()
            ms.translate(0f, 1.05f, 0f)
            val pulse = 2.35f + sin(t * 7f) * 0.06f
            ms.scale(pulse, pulse * 1.08f, pulse)
            shaders.beginFx()
            shaders.drawFxMesh(meshes.sphere, ms.current(), 0.05f, 0.82f, 1.0f, 0.24f)
            ms.pop()
        }
    }

    /** Human-like 3D NPC pedestrian with varied realistic clothing palettes */
    fun drawNpc(x: Float, y: Float, z: Float, yawRad: Float, walkPhase: Float, shirtArgb: Int, pantsArgb: Int) {
        ms.reset()
        ms.translate(x, y, z)
        ms.rotate(yawRad * GlMath.RAD2DEG, 0f, 1f, 0f)
        val stride = sin(walkPhase) * 24f

        // Torso
        ms.push()
        ms.translate(0f, 1.24f, 0f)
        ms.scale(0.36f, 0.50f, 0.22f)
        shaders.drawLitArgb(meshes.torso, ms.current(), shirtArgb, 1f, 16f, 0.12f, 0f, 0.06f)
        ms.pop()

        // Head
        ms.push()
        ms.translate(0f, 1.66f, 0f)
        ms.scale(0.22f, 0.25f, 0.23f)
        shaders.drawLit(meshes.sphere, ms.current(), 0.78f, 0.60f, 0.48f, 1f, 12f, 0.12f, 0f, 0.05f)
        ms.pop()

        // Legs
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * 0.10f, 0.96f, 0f)
            ms.rotate(side * stride, 1f, 0f, 0f)
            ms.translate(0f, -0.44f, 0f)
            ms.scale(0.135f, 0.88f, 0.14f)
            shaders.drawLitArgb(meshes.limb, ms.current(), pantsArgb, 1f, 12f, 0.08f, 0f, 0.04f)
            ms.pop()
        }

        // Arms
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * 0.23f, 1.42f, 0f)
            ms.rotate(-side * stride * 0.8f, 1f, 0f, 0f)
            ms.translate(0f, -0.26f, 0f)
            ms.scale(0.095f, 0.52f, 0.095f)
            shaders.drawLitArgb(meshes.limb, ms.current(), shirtArgb, 1f, 12f, 0.08f, 0f, 0.04f)
            ms.pop()
        }
    }

    /** Hostile rogue sentinel drone / armored enforcer for missions */
    fun drawEnemyDrone(x: Float, y: Float, z: Float, time: Float, isHumanoid: Boolean) {
        ms.reset()
        ms.translate(x, y, z)
        if (isHumanoid) {
            ms.rotate(sin(time * 2f) * 10f, 0f, 1f, 0f)
            // Armored enforcer torso
            ms.push()
            ms.translate(0f, 1.32f, 0f)
            ms.scale(0.42f, 0.56f, 0.26f)
            shaders.drawLit(meshes.torso, ms.current(), 0.18f, 0.12f, 0.16f, 1f, 64f, 0.8f, 0f, 0.45f, 1f, 0.2f, 0.15f)
            ms.pop()
            // Glowing visor eye
            ms.push()
            ms.translate(0f, 1.72f, 0f)
            ms.scale(0.24f, 0.27f, 0.25f)
            shaders.drawLit(meshes.sphere, ms.current(), 0.12f, 0.12f, 0.14f, 1f, 72f, 0.85f)
            ms.pop()
            ms.push()
            ms.translate(0f, 1.73f, 0.13f)
            ms.scale(0.16f, 0.045f, 0.04f)
            shaders.drawLit(meshes.cube, ms.current(), 1.0f, 0.22f, 0.08f, 1f, 90f, 1f, 1.8f)
            ms.pop()
            // Legs
            for (side in listOf(-1f, 1f)) {
                ms.push()
                ms.translate(side * 0.12f, 0.50f, 0f)
                ms.scale(0.15f, 0.96f, 0.16f)
                shaders.drawLit(meshes.limb, ms.current(), 0.14f, 0.14f, 0.17f, 1f, 52f, 0.65f)
                ms.pop()
            }
        } else {
            // Hovering tactical combat drone
            val hover = sin(time * 3.8f + x) * 0.24f
            ms.translate(0f, 1.9f + hover, 0f)
            ms.rotate(time * 65f, 0f, 1f, 0f)
            ms.push()
            ms.scale(0.75f, 0.36f, 0.75f)
            shaders.drawLit(meshes.sphere, ms.current(), 0.16f, 0.18f, 0.22f, 1f, 80f, 0.9f, 0f, 0.5f, 1f, 0.2f, 0.1f)
            ms.pop()
            // Glowing menacing eye core
            ms.push()
            ms.translate(0f, 0f, 0.36f)
            ms.scale(0.22f, 0.14f, 0.12f)
            shaders.drawLit(meshes.sphere, ms.current(), 1.0f, 0.18f, 0.08f, 1f, 96f, 1f, 2.0f)
            ms.pop()
            // Spinning rotor ring
            ms.push()
            ms.scale(1.18f, 0.16f, 1.18f)
            shaders.drawLit(meshes.ring, ms.current(), 0.95f, 0.22f, 0.12f, 1f, 80f, 0.8f, 0.8f)
            ms.pop()
        }
    }

    /** Towering 3D Shadow Warrior main boss with horned obsidian armor, glowing eyes, flowing cape, and dual shadow blades */
    fun drawShadowWarriorBoss(x: Float, y: Float, z: Float, yawRad: Float, time: Float, hpRatio: Float) {
        ms.reset()
        ms.translate(x, y, z)
        ms.rotate(yawRad * GlMath.RAD2DEG, 0f, 1f, 0f)
        val scale = 1.62f
        ms.scale(scale, scale, scale)

        val pulse = 0.85f + sin(time * 5.2f) * 0.25f

        // Ground shadow aura ring
        ms.push()
        ms.translate(0f, 0.08f, 0f)
        ms.rotate(time * 36f, 0f, 1f, 0f)
        ms.scale(1.8f * pulse, 0.24f, 1.8f * pulse)
        shaders.drawLit(meshes.ring, ms.current(), 0.72f, 0.14f, 0.98f, 0.9f, 96f, 1f, 1.5f)
        ms.pop()

        // Armored Legs
        for (side in listOf(-1f, 1f)) {
            val stride = sin(time * 4f) * 16f * side
            ms.push()
            ms.translate(side * 0.16f, 0.92f, 0f)
            ms.rotate(stride, 1f, 0f, 0f)
            ms.translate(0f, -0.44f, 0f)
            ms.scale(0.19f, 0.92f, 0.21f)
            shaders.drawLit(meshes.limb, ms.current(), 0.07f, 0.06f, 0.11f, 1f, 82f, 0.9f, 0f, 0.65f, 0.72f, 0.18f, 0.98f)
            ms.pop()
        }

        // Broad Obsidian Armored Torso + Glowing Rift Core
        ms.push()
        ms.translate(0f, 1.32f, 0f)
        ms.scale(0.54f, 0.64f, 0.34f)
        shaders.drawLit(meshes.torso, ms.current(), 0.08f, 0.06f, 0.13f, 1f, 86f, 0.92f, 0f, 0.72f, 0.85f, 0.15f, 0.95f)
        ms.pop()

        // Shadow chest rift emblem
        ms.push()
        ms.translate(0f, 1.40f, 0.21f)
        ms.scale(0.18f, 0.22f, 0.06f)
        val coreR = if (hpRatio < 0.35f) 1.0f else 0.74f
        val coreG = if (hpRatio < 0.35f) 0.16f else 0.12f
        shaders.drawLit(meshes.diamond, ms.current(), coreR, coreG, 0.98f, 1f, 96f, 1f, 2.1f * pulse)
        ms.pop()

        // Spiked Pauldrons
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * 0.42f, 1.56f, 0f)
            ms.rotate(side * -24f, 0f, 0f, 1f)
            ms.scale(0.28f, 0.22f, 0.28f)
            shaders.drawLit(meshes.sphere, ms.current(), 0.11f, 0.07f, 0.16f, 1f, 86f, 0.92f)
            ms.pop()
            ms.push()
            ms.translate(side * 0.50f, 1.72f, 0f)
            ms.rotate(side * -32f, 0f, 0f, 1f)
            ms.scale(0.08f, 0.26f, 0.08f)
            shaders.drawLit(meshes.cone, ms.current(), 0.88f, 0.16f, 0.98f, 1f, 90f, 0.9f, 0.9f)
            ms.pop()
        }

        // Horned Shadow Helmet & Glowing Eyes
        ms.push()
        ms.translate(0f, 1.84f, 0.01f)
        ms.push()
        ms.scale(0.26f, 0.31f, 0.28f)
        shaders.drawLit(meshes.sphere, ms.current(), 0.06f, 0.05f, 0.10f, 1f, 88f, 0.94f)
        ms.pop()
        for (side in listOf(-1f, 1f)) {
            // Swept boss horns
            ms.push()
            ms.translate(side * 0.14f, 0.22f, -0.04f)
            ms.rotate(side * -28f, 0f, 0f, 1f)
            ms.rotate(-18f, 1f, 0f, 0f)
            ms.scale(0.06f, 0.28f, 0.07f)
            shaders.drawLit(meshes.cone, ms.current(), 0.16f, 0.06f, 0.22f, 1f, 80f, 0.85f)
            ms.pop()
            // Glowing crimson-violet eyes
            ms.push()
            ms.translate(side * 0.065f, 0.03f, 0.14f)
            ms.rotate(side * 16f, 0f, 0f, 1f)
            ms.scale(0.072f, 0.025f, 0.04f)
            shaders.drawLit(meshes.diamond, ms.current(), 1.0f, 0.16f, 0.42f, 1f, 96f, 1f, 2.2f)
            ms.pop()
        }
        ms.pop()

        // Flowing Shadow Cape
        val capeWave = sin(time * 3.6f) * 8f
        ms.push()
        ms.translate(0f, 1.54f, -0.18f)
        ms.rotate(22f + capeWave, 1f, 0f, 0f)
        ms.translate(0f, -0.66f, 0f)
        ms.scale(0.68f, 1.32f, 0.05f)
        shaders.drawLit(meshes.cube, ms.current(), 0.10f, 0.04f, 0.16f, 0.92f, 24f, 0.35f, 0.2f)
        ms.pop()

        // Dual Arms wielding glowing Shadow Plasma Blades
        for (side in listOf(-1f, 1f)) {
            val swing = sin(time * 3.2f) * 24f * side
            ms.push()
            ms.translate(side * 0.44f, 1.46f, 0.02f)
            ms.rotate(-22f + swing, 1f, 0f, 0f)
            ms.rotate(side * 14f, 0f, 0f, 1f)
            ms.push()
            ms.translate(0f, -0.32f, 0f)
            ms.scale(0.14f, 0.62f, 0.15f)
            shaders.drawLit(meshes.limb, ms.current(), 0.09f, 0.07f, 0.14f, 1f, 76f, 0.88f)
            ms.pop()
            // Shadow Blade
            ms.push()
            ms.translate(0f, -0.62f, 0.42f)
            ms.rotate(86f, 1f, 0f, 0f)
            ms.scale(0.06f, 0.95f, 0.11f)
            shaders.drawLit(meshes.cube, ms.current(), 0.86f, 0.14f, 0.98f, 0.95f, 96f, 1f, 1.9f)
            ms.pop()
            ms.pop()
        }
    }
}
