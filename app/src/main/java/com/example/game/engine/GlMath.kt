package com.example.game.engine

import android.opengl.Matrix
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx; y = ny; z = nz; return this
    }
    fun copyFrom(o: Vec3): Vec3 {
        x = o.x; y = o.y; z = o.z; return this
    }
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthXZ(): Float = sqrt(x * x + z * z)
    fun distanceTo(o: Vec3): Float {
        val dx = x - o.x; val dy = y - o.y; val dz = z - o.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
    fun distanceXZ(ox: Float, oz: Float): Float {
        val dx = x - ox; val dz = z - oz
        return sqrt(dx * dx + dz * dz)
    }
    fun normalized(): Vec3 {
        val l = length()
        return if (l > 1e-5f) Vec3(x / l, y / l, z / l) else Vec3(0f, 0f, 1f)
    }
}

class MatrixStack(maxDepth: Int = 24) {
    private val stack = Array(maxDepth) { FloatArray(16) }
    private var top = 0
    val temp = FloatArray(16)

    init {
        Matrix.setIdentityM(stack[0], 0)
    }

    fun reset() {
        top = 0
        Matrix.setIdentityM(stack[0], 0)
    }

    fun push() {
        if (top + 1 >= stack.size) return
        System.arraycopy(stack[top], 0, stack[top + 1], 0, 16)
        top++
    }

    fun pop() {
        if (top > 0) top--
    }

    fun current(): FloatArray = stack[top]

    fun translate(x: Float, y: Float, z: Float) {
        Matrix.translateM(stack[top], 0, x, y, z)
    }

    fun rotate(angleDeg: Float, x: Float, y: Float, z: Float) {
        if (abs(angleDeg) > 1e-4f) {
            Matrix.rotateM(stack[top], 0, angleDeg, x, y, z)
        }
    }

    fun scale(x: Float, y: Float, z: Float) {
        Matrix.scaleM(stack[top], 0, x, y, z)
    }
}

object GlMath {
    const val DEG2RAD = (Math.PI / 180.0).toFloat()
    const val RAD2DEG = (180.0 / Math.PI).toFloat()

    fun clamp(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * clamp(t, 0f, 1f)

    fun lerpUnclamped(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun normalizeAngleRad(angle: Float): Float {
        var a = angle
        while (a > Math.PI.toFloat()) a -= (2.0 * Math.PI).toFloat()
        while (a < -Math.PI.toFloat()) a += (2.0 * Math.PI).toFloat()
        return a
    }

    fun lerpAngleRad(from: Float, to: Float, t: Float): Float {
        val diff = normalizeAngleRad(to - from)
        return from + diff * clamp(t, 0f, 1f)
    }

    fun damp(current: Float, target: Float, lambda: Float, dt: Float): Float {
        return lerp(current, target, 1f - kotlin.math.exp(-lambda * dt))
    }

    fun dampAngleRad(current: Float, target: Float, lambda: Float, dt: Float): Float {
        return lerpAngleRad(current, target, 1f - kotlin.math.exp(-lambda * dt))
    }

    fun yawFromVector(dx: Float, dz: Float): Float = atan2(dx, dz)

    fun sinF(rad: Float): Float = sin(rad.toDouble()).toFloat()
    fun cosF(rad: Float): Float = cos(rad.toDouble()).toFloat()

    fun argbToRgba(argb: Int, out: FloatArray, alphaOverride: Float = -1f) {
        out[0] = ((argb shr 16) and 0xFF) / 255f
        out[1] = ((argb shr 8) and 0xFF) / 255f
        out[2] = (argb and 0xFF) / 255f
        out[3] = if (alphaOverride >= 0f) alphaOverride else ((argb ushr 24) and 0xFF) / 255f
    }

    fun rgb(r: Float, g: Float, b: Float, a: Float = 1f, out: FloatArray): FloatArray {
        out[0] = r; out[1] = g; out[2] = b; out[3] = a
        return out
    }
}
