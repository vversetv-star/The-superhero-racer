package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Mesh(vertices: FloatArray, indices: ShortArray) {
    val vertexBuffer: FloatBuffer
    val indexBuffer: ShortBuffer
    val indexCount: Int = indices.size

    // Stride: pos(3) + normal(3) + uv(2) = 8 floats = 32 bytes
    private val stride = 32

    init {
        vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vertexBuffer.position(0)

        indexBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(indices)
        indexBuffer.position(0)
    }

    fun bind(aPos: Int, aNormal: Int, aUv: Int) {
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(6)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)
    }

    fun unbind(aPos: Int, aNormal: Int, aUv: Int) {
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glDisableVertexAttribArray(aUv)
    }

    fun bindPositionOnly(aPos: Int) {
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
    }
}

object MeshFactory {

    fun unitCube(): Mesh {
        val h = 0.5f
        val v = floatArrayOf(
            // Front (+Z)
            -h, -h,  h,  0f, 0f, 1f,  0f, 1f,
             h, -h,  h,  0f, 0f, 1f,  1f, 1f,
             h,  h,  h,  0f, 0f, 1f,  1f, 0f,
            -h,  h,  h,  0f, 0f, 1f,  0f, 0f,
            // Back (-Z)
             h, -h, -h,  0f, 0f, -1f, 0f, 1f,
            -h, -h, -h,  0f, 0f, -1f, 1f, 1f,
            -h,  h, -h,  0f, 0f, -1f, 1f, 0f,
             h,  h, -h,  0f, 0f, -1f, 0f, 0f,
            // Right (+X)
             h, -h,  h,  1f, 0f, 0f,  0f, 1f,
             h, -h, -h,  1f, 0f, 0f,  1f, 1f,
             h,  h, -h,  1f, 0f, 0f,  1f, 0f,
             h,  h,  h,  1f, 0f, 0f,  0f, 0f,
            // Left (-X)
            -h, -h, -h, -1f, 0f, 0f,  0f, 1f,
            -h, -h,  h, -1f, 0f, 0f,  1f, 1f,
            -h,  h,  h, -1f, 0f, 0f,  1f, 0f,
            -h,  h, -h, -1f, 0f, 0f,  0f, 0f,
            // Top (+Y)
            -h,  h,  h,  0f, 1f, 0f,  0f, 1f,
             h,  h,  h,  0f, 1f, 0f,  1f, 1f,
             h,  h, -h,  0f, 1f, 0f,  1f, 0f,
            -h,  h, -h,  0f, 1f, 0f,  0f, 0f,
            // Bottom (-Y)
            -h, -h, -h,  0f, -1f, 0f, 0f, 1f,
             h, -h, -h,  0f, -1f, 0f, 1f, 1f,
             h, -h,  h,  0f, -1f, 0f, 1f, 0f,
            -h, -h,  h,  0f, -1f, 0f, 0f, 0f,
        )
        val idx = ShortArray(36)
        for (f in 0 until 6) {
            val base = f * 4
            val o = f * 6
            idx[o] = base.toShort()
            idx[o + 1] = (base + 1).toShort()
            idx[o + 2] = (base + 2).toShort()
            idx[o + 3] = base.toShort()
            idx[o + 4] = (base + 2).toShort()
            idx[o + 5] = (base + 3).toShort()
        }
        return Mesh(v, idx)
    }

    /** Tapered box useful for athletic torso, thighs, armored boots, hoods, car cabins */
    fun taperedBox(topScaleX: Float, topScaleZ: Float, botScaleX: Float, botScaleZ: Float): Mesh {
        val h = 0.5f
        val tx = h * topScaleX; val tz = h * topScaleZ
        val bx = h * botScaleX; val bz = h * botScaleZ

        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()

        fun addQuad(
            ax: Float, ay: Float, az: Float,
            bxp: Float, byp: Float, bzp: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float,
        ) {
            val ux = bxp - ax; val uy = byp - ay; val uz = bzp - az
            val vx = dx - ax; val vy = dy - ay; val vz = dz - az
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            val base = (vList.size / 8).toShort()
            vList.addAll(listOf(ax, ay, az, nx, ny, nz, 0f, 1f))
            vList.addAll(listOf(bxp, byp, bzp, nx, ny, nz, 1f, 1f))
            vList.addAll(listOf(cx, cy, cz, nx, ny, nz, 1f, 0f))
            vList.addAll(listOf(dx, dy, dz, nx, ny, nz, 0f, 0f))
            iList.addAll(listOf(base, (base + 1).toShort(), (base + 2).toShort(), base, (base + 2).toShort(), (base + 3).toShort()))
        }

        addQuad(-bx, -h,  bz,  bx, -h,  bz,  tx,  h,  tz, -tx,  h,  tz) // Front
        addQuad( bx, -h, -bz, -bx, -h, -bz, -tx,  h, -tz,  tx,  h, -tz) // Back
        addQuad( bx, -h,  bz,  bx, -h, -bz,  tx,  h, -tz,  tx,  h,  tz) // Right
        addQuad(-bx, -h, -bz, -bx, -h,  bz, -tx,  h,  tz, -tx,  h, -tz) // Left
        addQuad(-tx,  h,  tz,  tx,  h,  tz,  tx,  h, -tz, -tx,  h, -tz) // Top
        addQuad(-bx, -h, -bz,  bx, -h, -bz,  bx, -h,  bz, -bx, -h,  bz) // Bottom
        return Mesh(vList.toFloatArray(), iList.toShortArray())
    }

    /** Plane on XZ lying at y=0 */
    fun planeXZ(): Mesh {
        val h = 0.5f
        val v = floatArrayOf(
            -h, 0f,  h,  0f, 1f, 0f,  0f, 1f,
             h, 0f,  h,  0f, 1f, 0f,  1f, 1f,
             h, 0f, -h,  0f, 1f, 0f,  1f, 0f,
            -h, 0f, -h,  0f, 1f, 0f,  0f, 0f,
        )
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)
        return Mesh(v, idx)
    }

    /** Smooth sphere for helmets, shoulders, sky dome, reactor core, shields */
    fun sphere(rings: Int = 14, sectors: Int = 20): Mesh {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()
        for (r in 0..rings) {
            val phi = Math.PI * r / rings
            val y = cos(phi).toFloat() * 0.5f
            val rad = sin(phi).toFloat() * 0.5f
            val v = r.toFloat() / rings
            for (s in 0..sectors) {
                val theta = 2.0 * Math.PI * s / sectors
                val x = cos(theta).toFloat() * rad
                val z = sin(theta).toFloat() * rad
                val u = s.toFloat() / sectors
                val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
                vList.addAll(listOf(x, y, z, x / len, y / len, z / len, u, v))
            }
        }
        val stride = sectors + 1
        for (r in 0 until rings) {
            for (s in 0 until sectors) {
                val a = (r * stride + s).toShort()
                val b = ((r + 1) * stride + s).toShort()
                val c = ((r + 1) * stride + s + 1).toShort()
                val d = (r * stride + s + 1).toShort()
                iList.addAll(listOf(a, b, d, d, b, c))
            }
        }
        return Mesh(vList.toFloatArray(), iList.toShortArray())
    }

    /** Tapered cylinder along Y axis (limbs, exhausts, poles, tree trunks, wheels rotated) */
    fun cylinder(topRadius: Float = 0.5f, bottomRadius: Float = 0.5f, sectors: Int = 14): Mesh {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()
        val halfH = 0.5f

        for (i in 0..sectors) {
            val theta = 2.0 * Math.PI * i / sectors
            val cx = cos(theta).toFloat()
            val sz = sin(theta).toFloat()
            val u = i.toFloat() / sectors
            vList.addAll(listOf(cx * topRadius, halfH, sz * topRadius, cx, 0.15f, sz, u, 0f))
            vList.addAll(listOf(cx * bottomRadius, -halfH, sz * bottomRadius, cx, 0.15f, sz, u, 1f))
        }
        for (i in 0 until sectors) {
            val a = (i * 2).toShort()
            val b = (a + 1).toShort()
            val c = (a + 2).toShort()
            val d = (a + 3).toShort()
            iList.addAll(listOf(a, b, c, c, b, d))
        }

        // Top cap
        val topCenter = (vList.size / 8).toShort()
        vList.addAll(listOf(0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        for (i in 0..sectors) {
            val theta = 2.0 * Math.PI * i / sectors
            val cx = cos(theta).toFloat()
            val sz = sin(theta).toFloat()
            vList.addAll(listOf(cx * topRadius, halfH, sz * topRadius, 0f, 1f, 0f, cx * 0.5f + 0.5f, sz * 0.5f + 0.5f))
        }
        for (i in 0 until sectors) {
            iList.addAll(listOf(topCenter, (topCenter + i + 2).toShort(), (topCenter + i + 1).toShort()))
        }

        // Bottom cap
        val botCenter = (vList.size / 8).toShort()
        vList.addAll(listOf(0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f))
        for (i in 0..sectors) {
            val theta = 2.0 * Math.PI * i / sectors
            val cx = cos(theta).toFloat()
            val sz = sin(theta).toFloat()
            vList.addAll(listOf(cx * bottomRadius, -halfH, sz * bottomRadius, 0f, -1f, 0f, cx * 0.5f + 0.5f, sz * 0.5f + 0.5f))
        }
        for (i in 0 until sectors) {
            iList.addAll(listOf(botCenter, (botCenter + i + 1).toShort(), (botCenter + i + 2).toShort()))
        }

        return Mesh(vList.toFloatArray(), iList.toShortArray())
    }

    /** Torus ring for steering wheel, racing checkpoints, energy wave shockwave, wheel rims */
    fun torus(majorRadius: Float = 0.5f, minorRadius: Float = 0.1f, majorSegs: Int = 24, minorSegs: Int = 10): Mesh {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()
        for (i in 0..majorSegs) {
            val u = 2.0 * Math.PI * i / majorSegs
            val cu = cos(u).toFloat()
            val su = sin(u).toFloat()
            for (j in 0..minorSegs) {
                val v = 2.0 * Math.PI * j / minorSegs
                val cv = cos(v).toFloat()
                val sv = sin(v).toFloat()
                val x = (majorRadius + minorRadius * cv) * cu
                val y = minorRadius * sv
                val z = (majorRadius + minorRadius * cv) * su
                val nx = cv * cu
                val ny = sv
                val nz = cv * su
                vList.addAll(listOf(x, y, z, nx, ny, nz, i.toFloat() / majorSegs, j.toFloat() / minorSegs))
            }
        }
        val stride = minorSegs + 1
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                iList.addAll(listOf(a, b, d, d, b, c))
            }
        }
        return Mesh(vList.toFloatArray(), iList.toShortArray())
    }

    /** Faceted diamond/octahedron for JNSP Master Hero blue glowing chest reactor core & evidence markers */
    fun diamond(): Mesh {
        val top = floatArrayOf(0f, 0.5f, 0f)
        val bot = floatArrayOf(0f, -0.5f, 0f)
        val ring = arrayOf(
            floatArrayOf(0.5f, 0f, 0f),
            floatArrayOf(0f, 0f, 0.5f),
            floatArrayOf(-0.5f, 0f, 0f),
            floatArrayOf(0f, 0f, -0.5f),
        )
        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()
        fun addTri(a: FloatArray, b: FloatArray, c: FloatArray) {
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            val base = (vList.size / 8).toShort()
            vList.addAll(listOf(a[0], a[1], a[2], nx, ny, nz, 0.5f, 0f))
            vList.addAll(listOf(b[0], b[1], b[2], nx, ny, nz, 0f, 1f))
            vList.addAll(listOf(c[0], c[1], c[2], nx, ny, nz, 1f, 1f))
            iList.addAll(listOf(base, (base + 1).toShort(), (base + 2).toShort()))
        }
        for (i in 0 until 4) {
            val next = (i + 1) % 4
            addTri(top, ring[next], ring[i])
            addTri(bot, ring[i], ring[next])
        }
        return Mesh(vList.toFloatArray(), iList.toShortArray())
    }

    /** Mountain / pine tree cone */
    fun cone(sectors: Int = 14): Mesh = cylinder(topRadius = 0.02f, bottomRadius = 0.5f, sectors = sectors)
}

/** Holds all shared procedural meshes created once on the GL thread */
class SharedMeshes {
    lateinit var cube: Mesh
    lateinit var torso: Mesh
    lateinit var limb: Mesh
    lateinit var forearm: Mesh
    lateinit var plane: Mesh
    lateinit var sphere: Mesh
    lateinit var cylinder: Mesh
    lateinit var tire: Mesh
    lateinit var steeringWheel: Mesh
    lateinit var ring: Mesh
    lateinit var diamond: Mesh
    lateinit var cone: Mesh
    lateinit var hoodSlope: Mesh
    lateinit var roofCabin: Mesh

    fun init() {
        cube = MeshFactory.unitCube()
        torso = MeshFactory.taperedBox(1.18f, 1.05f, 0.78f, 0.80f)
        limb = MeshFactory.cylinder(topRadius = 0.5f, bottomRadius = 0.36f, sectors = 12)
        forearm = MeshFactory.cylinder(topRadius = 0.44f, bottomRadius = 0.30f, sectors = 10)
        plane = MeshFactory.planeXZ()
        sphere = MeshFactory.sphere(12, 16)
        cylinder = MeshFactory.cylinder(0.5f, 0.5f, 14)
        tire = MeshFactory.torus(0.36f, 0.14f, 20, 10)
        steeringWheel = MeshFactory.torus(0.45f, 0.055f, 22, 8)
        ring = MeshFactory.torus(0.5f, 0.045f, 28, 8)
        diamond = MeshFactory.diamond()
        cone = MeshFactory.cone(12)
        hoodSlope = MeshFactory.taperedBox(0.92f, 0.84f, 1.0f, 1.0f)
        roofCabin = MeshFactory.taperedBox(0.76f, 0.62f, 0.98f, 0.98f)
    }
}
