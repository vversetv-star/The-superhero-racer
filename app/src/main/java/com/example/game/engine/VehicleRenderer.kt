package com.example.game.engine

import com.example.game.model.VehicleCategory
import com.example.game.model.VehicleCustomization
import com.example.game.model.VehicleSpec

class VehicleRenderer(
    private val shaders: ShaderProgram,
    private val meshes: SharedMeshes,
) {
    private val ms = MatrixStack(16)
    private val colBuf = FloatArray(4)

    fun drawVehicle(
        spec: VehicleSpec,
        x: Float, y: Float, z: Float,
        yawRad: Float,
        wheelSpinDeg: Float,
        steerDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        customization: VehicleCustomization?,
        headlightsOn: Boolean,
        braking: Boolean,
        policeFlashTime: Float = 0f,
    ) {
        val paintArgb = customization?.colorArgb ?: spec.defaultColor
        val wheelStyle = customization?.wheelStyle ?: 0
        if (spec.isBike) {
            drawMotorcycle(spec, x, y, z, yawRad, wheelSpinDeg, steerDeg, pitchDeg, rollDeg, paintArgb, wheelStyle, headlightsOn, braking)
        } else {
            drawCar(spec, x, y, z, yawRad, wheelSpinDeg, steerDeg, pitchDeg, rollDeg, paintArgb, wheelStyle, headlightsOn, braking, policeFlashTime)
        }
    }

    private fun wheelRimColor(style: Int): Triple<Float, Float, Float> = when (style) {
        1 -> Triple(0.14f, 0.16f, 0.20f)
        2 -> Triple(0.88f, 0.68f, 0.22f)
        3 -> Triple(0.84f, 0.14f, 0.20f)
        else -> Triple(0.76f, 0.80f, 0.86f)
    }

    private fun drawCar(
        spec: VehicleSpec,
        x: Float, y: Float, z: Float,
        yawRad: Float,
        wheelSpinDeg: Float,
        steerDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        paintArgb: Int,
        wheelStyle: Int,
        headlightsOn: Boolean,
        braking: Boolean,
        policeFlashTime: Float,
    ) {
        ms.reset()
        ms.translate(x, y, z)
        ms.rotate(yawRad * GlMath.RAD2DEG, 0f, 1f, 0f)
        ms.rotate(pitchDeg, 1f, 0f, 0f)
        ms.rotate(rollDeg, 0f, 0f, 1f)

        val l = spec.length
        val w = spec.width
        val h = spec.height
        val clr = spec.clearance
        val wr = spec.wheelRadius

        GlMath.argbToRgba(paintArgb, colBuf, 1f)
        val pr = colBuf[0]; val pg = colBuf[1]; val pb = colBuf[2]

        val isSuvOrPickup = spec.category == VehicleCategory.LUXURY_SUV ||
            spec.category == VehicleCategory.OFFROAD ||
            spec.category == VehicleCategory.PICKUP
        val isSuper = spec.category == VehicleCategory.SUPERCAR || spec.category == VehicleCategory.RACING || spec.category == VehicleCategory.ELECTRIC

        // Lower chassis body
        val bodyH = if (isSuvOrPickup) h * 0.44f else h * 0.46f
        val bodyY = clr + bodyH * 0.5f
        ms.push()
        ms.translate(0f, bodyY, 0f)
        ms.scale(w, bodyH, l)
        shaders.drawLit(meshes.hoodSlope, ms.current(), pr, pg, pb, 1f, 96f, 0.92f, 0f, 0.34f, 0.85f, 0.92f, 1.0f)
        ms.pop()

        // Front bumper & splitter
        ms.push()
        ms.translate(0f, clr + 0.14f, l * 0.49f)
        ms.scale(w * 0.96f, 0.14f, 0.24f)
        shaders.drawLit(meshes.cube, ms.current(), 0.08f, 0.09f, 0.11f, 1f, 64f, 0.7f)
        ms.pop()

        // Front grille
        ms.push()
        ms.translate(0f, clr + bodyH * 0.38f, l * 0.48f)
        ms.scale(w * 0.56f, bodyH * 0.32f, 0.08f)
        shaders.drawLit(meshes.cube, ms.current(), 0.05f, 0.06f, 0.07f, 1f, 48f, 0.5f)
        ms.pop()

        // Cabin greenhouse / roofline
        val cabH = if (isSuvOrPickup) h * 0.42f else h * 0.46f
        val cabLen = when {
            spec.category == VehicleCategory.PICKUP -> l * 0.44f
            isSuvOrPickup -> l * 0.68f
            isSuper -> l * 0.48f
            else -> l * 0.56f
        }
        val cabZ = when {
            spec.category == VehicleCategory.PICKUP -> l * 0.05f
            isSuvOrPickup -> -l * 0.08f
            else -> -l * 0.05f
        }
        val cabY = clr + bodyH + cabH * 0.45f
        ms.push()
        ms.translate(0f, cabY, cabZ)
        ms.scale(w * 0.86f, cabH, cabLen)
        shaders.drawLit(meshes.roofCabin, ms.current(), 0.07f, 0.10f, 0.15f, 1f, 120f, 1.0f, 0f, 0.48f, 0.65f, 0.84f, 1.0f)
        ms.pop()

        // Painted roof cap
        ms.push()
        ms.translate(0f, cabY + cabH * 0.47f, cabZ - 0.05f)
        ms.scale(w * 0.66f, 0.07f, cabLen * 0.62f)
        shaders.drawLit(meshes.cube, ms.current(), pr, pg, pb, 1f, 96f, 0.9f)
        ms.pop()

        // Side mirrors
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * (w * 0.52f), clr + bodyH + 0.14f, cabZ + cabLen * 0.30f)
            ms.scale(0.18f, 0.09f, 0.13f)
            shaders.drawLit(meshes.cube, ms.current(), pr, pg, pb, 1f, 84f, 0.85f)
            ms.pop()
        }

        // Rear GT wing / spoiler for supercars & racing cars
        if (spec.category == VehicleCategory.SUPERCAR || spec.category == VehicleCategory.RACING || spec.category == VehicleCategory.SPORTS) {
            val wingY = clr + bodyH + (if (spec.category == VehicleCategory.RACING) 0.32f else 0.18f)
            ms.push()
            ms.translate(0f, wingY, -l * 0.45f)
            ms.scale(w * 0.92f, 0.055f, 0.28f)
            shaders.drawLit(meshes.cube, ms.current(), 0.08f, 0.09f, 0.12f, 1f, 84f, 0.85f)
            ms.pop()
            for (side in listOf(-1f, 1f)) {
                ms.push()
                ms.translate(side * w * 0.30f, clr + bodyH + 0.08f, -l * 0.45f)
                ms.scale(0.05f, 0.24f, 0.18f)
                shaders.drawLit(meshes.cube, ms.current(), 0.10f, 0.11f, 0.14f, 1f, 70f, 0.7f)
                ms.pop()
            }
        }

        // Police flashing roof lightbar
        if (spec.category == VehicleCategory.POLICE) {
            val redOn = ((policeFlashTime * 6f).toInt() % 2 == 0)
            ms.push()
            ms.translate(-0.26f, cabY + cabH * 0.56f, cabZ)
            ms.scale(0.42f, 0.11f, 0.22f)
            shaders.drawLit(meshes.cube, ms.current(), 1.0f, 0.1f, 0.15f, 1f, 90f, 1f, if (redOn) 2.2f else 0.2f)
            ms.pop()
            ms.push()
            ms.translate(0.26f, cabY + cabH * 0.56f, cabZ)
            ms.scale(0.42f, 0.11f, 0.22f)
            shaders.drawLit(meshes.cube, ms.current(), 0.08f, 0.48f, 1.0f, 1f, 90f, 1f, if (!redOn) 2.2f else 0.2f)
            ms.pop()
        }

        // Headlights (LED blades)
        val hlGlow = if (headlightsOn) 2.0f else 0.35f
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * w * 0.34f, clr + bodyH * 0.62f, l * 0.485f)
            ms.scale(w * 0.22f, 0.11f, 0.08f)
            shaders.drawLit(meshes.cube, ms.current(), 0.92f, 0.97f, 1.0f, 1f, 96f, 1f, hlGlow)
            ms.pop()
        }

        // Tail lights (brighter when braking)
        val tlGlow = if (braking) 2.4f else if (headlightsOn) 1.3f else 0.45f
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * w * 0.33f, clr + bodyH * 0.66f, -l * 0.488f)
            ms.scale(w * 0.24f, 0.10f, 0.08f)
            shaders.drawLit(meshes.cube, ms.current(), 1.0f, 0.08f, 0.12f, 1f, 96f, 1f, tlGlow)
            ms.pop()
        }

        // Rear dual exhaust tips
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * w * 0.22f, clr + 0.12f, -l * 0.49f)
            ms.rotate(90f, 1f, 0f, 0f)
            ms.scale(0.11f, 0.18f, 0.11f)
            shaders.drawLit(meshes.cylinder, ms.current(), 0.68f, 0.72f, 0.78f, 1f, 96f, 0.95f)
            ms.pop()
        }

        // 4 Rotating, Steerable 3D Wheels + Rims + Brake Calipers
        val (rimR, rimG, rimB) = wheelRimColor(wheelStyle)
        val zFront = l * 0.31f
        val zRear = -l * 0.31f
        val xWheel = w * 0.48f
        val wheelCoords = arrayOf(
            floatArrayOf(-xWheel, zFront, 1f),
            floatArrayOf( xWheel, zFront, 1f),
            floatArrayOf(-xWheel, zRear, 0f),
            floatArrayOf( xWheel, zRear, 0f),
        )
        for (wc in wheelCoords) {
            ms.push()
            ms.translate(wc[0], wr, wc[1])
            if (wc[2] > 0.5f) ms.rotate(steerDeg, 0f, 1f, 0f)
            ms.rotate(90f, 0f, 0f, 1f)
            ms.rotate(wheelSpinDeg, 0f, 1f, 0f)

            // Rubber Tire
            ms.push()
            ms.scale(wr * 2.0f, 0.95f, wr * 2.0f)
            shaders.drawLit(meshes.tire, ms.current(), 0.08f, 0.09f, 0.10f, 1f, 16f, 0.18f)
            ms.pop()

            // Alloy Rim Hub
            ms.push()
            ms.scale(wr * 1.18f, 0.24f, wr * 1.18f)
            shaders.drawLit(meshes.cylinder, ms.current(), rimR, rimG, rimB, 1f, 96f, 0.92f)
            ms.pop()

            // 3 Spoke bars for visible wheel rotation
            for (sp in 0 until 3) {
                ms.push()
                ms.rotate(sp * 60f, 0f, 1f, 0f)
                ms.scale(wr * 1.25f, 0.27f, 0.055f)
                shaders.drawLit(meshes.cube, ms.current(), rimR * 1.05f, rimG * 1.05f, rimB * 1.05f, 1f, 100f, 0.95f)
                ms.pop()
            }
            ms.pop()
        }
    }

    private fun drawMotorcycle(
        spec: VehicleSpec,
        x: Float, y: Float, z: Float,
        yawRad: Float,
        wheelSpinDeg: Float,
        steerDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        paintArgb: Int,
        wheelStyle: Int,
        headlightsOn: Boolean,
        braking: Boolean,
    ) {
        ms.reset()
        ms.translate(x, y, z)
        ms.rotate(yawRad * GlMath.RAD2DEG, 0f, 1f, 0f)
        ms.rotate(rollDeg * 1.9f, 0f, 0f, 1f) // dynamic motorcycle lean into corners!
        ms.rotate(pitchDeg, 1f, 0f, 0f)

        GlMath.argbToRgba(paintArgb, colBuf, 1f)
        val pr = colBuf[0]; val pg = colBuf[1]; val pb = colBuf[2]
        val (rimR, rimG, rimB) = wheelRimColor(wheelStyle)
        val wr = spec.wheelRadius
        val zFront = spec.length * 0.36f
        val zRear = -spec.length * 0.34f

        // Rear & Front wheels
        for (pair in listOf(zFront to true, zRear to false)) {
            ms.push()
            ms.translate(0f, wr, pair.first)
            if (pair.second) ms.rotate(steerDeg, 0f, 1f, 0f)
            ms.rotate(90f, 0f, 0f, 1f)
            ms.rotate(wheelSpinDeg, 0f, 1f, 0f)
            ms.push()
            ms.scale(wr * 2.0f, 0.65f, wr * 2.0f)
            shaders.drawLit(meshes.tire, ms.current(), 0.08f, 0.09f, 0.10f, 1f, 16f, 0.18f)
            ms.pop()
            ms.push()
            ms.scale(wr * 1.25f, 0.16f, wr * 1.25f)
            shaders.drawLit(meshes.cylinder, ms.current(), rimR, rimG, rimB, 1f, 96f, 0.92f)
            ms.pop()
            ms.pop()
        }

        // Engine block / metallic frame
        ms.push()
        ms.translate(0f, wr + 0.24f, 0.0f)
        ms.scale(0.32f, 0.40f, 0.86f)
        shaders.drawLit(meshes.cube, ms.current(), 0.14f, 0.16f, 0.20f, 1f, 70f, 0.8f)
        ms.pop()

        // Sculpted fuel tank & fairing
        ms.push()
        ms.translate(0f, wr + 0.50f, 0.18f)
        ms.scale(0.38f, 0.30f, 0.72f)
        shaders.drawLit(meshes.sphere, ms.current(), pr, pg, pb, 1f, 98f, 0.95f, 0f, 0.35f)
        ms.pop()

        // Tail fairing & seat
        ms.push()
        ms.translate(0f, wr + 0.46f, -0.34f)
        ms.rotate(-12f, 1f, 0f, 0f)
        ms.scale(0.28f, 0.16f, 0.68f)
        shaders.drawLit(meshes.cube, ms.current(), 0.09f, 0.10f, 0.12f, 1f, 24f, 0.25f)
        ms.pop()

        // Front suspension forks
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * 0.10f, wr + 0.34f, zFront - 0.12f)
            ms.rotate(steerDeg * 0.5f, 0f, 1f, 0f)
            ms.rotate(-24f, 1f, 0f, 0f)
            ms.scale(0.055f, 0.74f, 0.055f)
            shaders.drawLit(meshes.cylinder, ms.current(), 0.78f, 0.68f, 0.28f, 1f, 96f, 0.95f)
            ms.pop()
        }

        // Handlebars
        ms.push()
        ms.translate(0f, wr + 0.66f, zFront - 0.26f)
        ms.rotate(steerDeg * 0.8f, 0f, 1f, 0f)
        ms.rotate(90f, 0f, 0f, 1f)
        ms.scale(0.045f, 0.76f, 0.045f)
        shaders.drawLit(meshes.cylinder, ms.current(), 0.18f, 0.20f, 0.24f, 1f, 80f, 0.85f)
        ms.pop()

        // Headlight & Tail light
        ms.push()
        ms.translate(0f, wr + 0.56f, zFront - 0.02f)
        ms.scale(0.22f, 0.14f, 0.12f)
        shaders.drawLit(meshes.sphere, ms.current(), 0.94f, 0.98f, 1f, 1f, 96f, 1f, if (headlightsOn) 2.2f else 0.5f)
        ms.pop()
        ms.push()
        ms.translate(0f, wr + 0.54f, zRear - 0.05f)
        ms.scale(0.18f, 0.07f, 0.08f)
        shaders.drawLit(meshes.cube, ms.current(), 1f, 0.1f, 0.15f, 1f, 96f, 1f, if (braking) 2.4f else 1.1f)
        ms.pop()

        // Dual exhaust pipes
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * 0.19f, wr + 0.16f, -0.45f)
            ms.rotate(82f, 1f, 0f, 0f)
            ms.scale(0.085f, 0.66f, 0.085f)
            shaders.drawLit(meshes.cylinder, ms.current(), 0.65f, 0.68f, 0.74f, 1f, 96f, 0.95f)
            ms.pop()
        }
    }

    /**
     * REAL 3D FIRST-PERSON VEHICLE COCKPIT INTERIOR
     * Rendered relative to the car's world transform so the player sees the dashboard,
     * rotating steering wheel, digital RPM/speed cluster, center console, gear shifter,
     * A-pillars, mirrors, and hood right over the live 3D city ahead!
     */
    fun drawCockpitInterior(
        spec: VehicleSpec,
        x: Float, y: Float, z: Float,
        yawRad: Float,
        pitchDeg: Float,
        rollDeg: Float,
        steerDeg: Float,
        speedRatio: Float,
        paintArgb: Int,
        headlightsOn: Boolean,
    ) {
        ms.reset()
        ms.translate(x, y, z)
        ms.rotate(yawRad * GlMath.RAD2DEG, 0f, 1f, 0f)
        ms.rotate(pitchDeg, 1f, 0f, 0f)
        ms.rotate(rollDeg, 0f, 0f, 1f)

        GlMath.argbToRgba(paintArgb, colBuf, 1f)
        val pr = colBuf[0]; val pg = colBuf[1]; val pb = colBuf[2]

        val driverX = 0.36f // left-hand drive offset (facing +Z, left is +X)
        val dashY = spec.clearance + 0.56f
        val dashZ = 0.88f

        // Visible sculpted outer hood ahead of the windshield
        ms.push()
        ms.translate(0f, spec.clearance + 0.44f, spec.length * 0.34f)
        ms.scale(spec.width * 0.88f, 0.16f, spec.length * 0.42f)
        shaders.drawLit(meshes.hoodSlope, ms.current(), pr, pg, pb, 1f, 98f, 0.94f, 0f, 0.3f)
        ms.pop()

        // Main dashboard deck
        ms.push()
        ms.translate(0f, dashY, dashZ)
        ms.scale(spec.width * 0.84f, 0.24f, 0.46f)
        shaders.drawLit(meshes.cube, ms.current(), 0.08f, 0.09f, 0.11f, 1f, 22f, 0.25f)
        ms.pop()

        // Ambient LED cyan/crimson strip running across dashboard
        ms.push()
        ms.translate(0f, dashY + 0.08f, dashZ - 0.23f)
        ms.scale(spec.width * 0.78f, 0.018f, 0.02f)
        shaders.drawLit(meshes.cube, ms.current(), 0.0f, 0.82f, 1.0f, 1f, 90f, 1f, if (headlightsOn) 1.6f else 0.7f)
        ms.pop()

        // Center console + infotainment display + gear shifter
        ms.push()
        ms.translate(0f, dashY - 0.24f, dashZ - 0.52f)
        ms.scale(0.32f, 0.34f, 1.05f)
        shaders.drawLit(meshes.cube, ms.current(), 0.10f, 0.11f, 0.14f, 1f, 40f, 0.4f)
        ms.pop()

        // Infotainment screen
        ms.push()
        ms.translate(0f, dashY + 0.02f, dashZ - 0.24f)
        ms.rotate(-12f, 1f, 0f, 0f)
        ms.scale(0.28f, 0.15f, 0.025f)
        shaders.drawLit(meshes.cube, ms.current(), 0.04f, 0.32f, 0.48f, 1f, 90f, 0.9f, 0.95f)
        ms.pop()

        // Gear selector knob
        ms.push()
        ms.translate(0f, dashY - 0.04f, dashZ - 0.48f)
        ms.scale(0.055f, 0.18f, 0.055f)
        shaders.drawLit(meshes.cylinder, ms.current(), 0.76f, 0.78f, 0.84f, 1f, 96f, 0.9f)
        ms.pop()

        // Digital instrument cluster hood & glowing live RPM bar
        ms.push()
        ms.translate(driverX, dashY + 0.13f, dashZ - 0.18f)
        ms.scale(0.36f, 0.12f, 0.14f)
        shaders.drawLit(meshes.cube, ms.current(), 0.05f, 0.06f, 0.08f, 1f, 36f, 0.3f)
        ms.pop()

        // Segmented glowing RPM bars reflecting real speed
        val activeSegs = (speedRatio.coerceIn(0f, 1f) * 8f).toInt().coerceAtLeast(1)
        for (i in 0 until 8) {
            val isOn = i < activeSegs
            val bx = driverX + 0.11f - i * 0.032f
            val r = if (i > 5) 1.0f else 0.05f
            val g = if (i > 5) 0.18f else 0.86f
            val b = if (i > 5) 0.18f else 1.0f
            ms.push()
            ms.translate(bx, dashY + 0.13f, dashZ - 0.255f)
            ms.scale(0.022f, 0.035f + (if (i > 5) 0.015f else 0f), 0.012f)
            shaders.drawLit(meshes.cube, ms.current(), r, g, b, 1f, 80f, 0.9f, if (isOn) 1.8f else 0.08f)
            ms.pop()
        }

        // Steering column + Rotating 3D Steering Wheel
        ms.push()
        ms.translate(driverX, dashY + 0.02f, dashZ - 0.38f)
        ms.rotate(18f, 1f, 0f, 0f)
        ms.rotate(-steerDeg * 2.2f, 0f, 0f, 1f) // counter-intuitive visual turn matched to car steer

        ms.push()
        ms.rotate(90f, 1f, 0f, 0f)
        ms.scale(0.32f, 0.32f, 0.32f)
        shaders.drawLit(meshes.steeringWheel, ms.current(), 0.10f, 0.11f, 0.13f, 1f, 44f, 0.52f)
        ms.pop()

        // Steering center hub with JNSP cyan badge
        ms.push()
        ms.scale(0.095f, 0.095f, 0.045f)
        shaders.drawLit(meshes.sphere, ms.current(), 0.12f, 0.14f, 0.18f, 1f, 68f, 0.78f)
        ms.pop()
        ms.push()
        ms.translate(0f, 0f, -0.024f)
        ms.scale(0.038f, 0.048f, 0.012f)
        shaders.drawLit(meshes.diamond, ms.current(), 0.0f, 0.85f, 1.0f, 1f, 90f, 1f, 1.3f)
        ms.pop()
        // Steering wheel spokes
        for (sp in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(sp * 0.08f, -0.01f, 0f)
            ms.scale(0.14f, 0.032f, 0.022f)
            shaders.drawLit(meshes.cube, ms.current(), 0.65f, 0.68f, 0.74f, 1f, 90f, 0.9f)
            ms.pop()
        }
        ms.push()
        ms.translate(0f, -0.08f, 0f)
        ms.scale(0.036f, 0.14f, 0.022f)
        shaders.drawLit(meshes.cube, ms.current(), 0.65f, 0.68f, 0.74f, 1f, 90f, 0.9f)
        ms.pop()
        // Top racing center marker stripe
        ms.push()
        ms.translate(0f, 0.145f, 0f)
        ms.scale(0.022f, 0.038f, 0.036f)
        shaders.drawLit(meshes.cube, ms.current(), 0.95f, 0.14f, 0.22f, 1f, 60f, 0.6f, 0.4f)
        ms.pop()
        ms.pop()

        // Windshield A-pillars framing the real 3D world outside
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * (spec.width * 0.41f), dashY + 0.34f, dashZ - 0.10f)
            ms.rotate(26f, 1f, 0f, 0f)
            ms.rotate(side * -14f, 0f, 0f, 1f)
            ms.scale(0.075f, 0.62f, 0.085f)
            shaders.drawLit(meshes.cube, ms.current(), 0.09f, 0.10f, 0.12f, 1f, 20f, 0.2f)
            ms.pop()
        }

        // Top windshield header bar + rear-view mirror
        ms.push()
        ms.translate(0f, dashY + 0.56f, dashZ - 0.26f)
        ms.scale(spec.width * 0.74f, 0.06f, 0.10f)
        shaders.drawLit(meshes.cube, ms.current(), 0.08f, 0.09f, 0.11f, 1f, 20f, 0.2f)
        ms.pop()
        ms.push()
        ms.translate(0f, dashY + 0.48f, dashZ - 0.24f)
        ms.scale(0.22f, 0.065f, 0.03f)
        shaders.drawLit(meshes.cube, ms.current(), 0.18f, 0.24f, 0.32f, 1f, 100f, 0.95f)
        ms.pop()

        // Door panels on left and right
        for (side in listOf(-1f, 1f)) {
            ms.push()
            ms.translate(side * (spec.width * 0.44f), dashY - 0.08f, dashZ - 0.46f)
            ms.scale(0.08f, 0.36f, 0.96f)
            shaders.drawLit(meshes.cube, ms.current(), 0.10f, 0.11f, 0.14f, 1f, 24f, 0.25f)
            ms.pop()
        }
    }
}
