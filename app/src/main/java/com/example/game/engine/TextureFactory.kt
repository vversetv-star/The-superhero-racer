package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

class TextureFactory {
    var roadAsphalt = 0
    var highwayAsphalt = 0
    var sidewalk = 0
    var skyscraperBlue = 0
    var skyscraperWarm = 0
    var apartment = 0
    var grass = 0
    var sand = 0
    var desert = 0
    var showroomFloor = 0
    var armorCarbon = 0

    fun init() {
        roadAsphalt = upload(buildRoadBitmap(isHighway = false))
        highwayAsphalt = upload(buildRoadBitmap(isHighway = true))
        sidewalk = upload(buildSidewalkBitmap())
        skyscraperBlue = upload(buildSkyscraperBitmap(warmTint = false))
        skyscraperWarm = upload(buildSkyscraperBitmap(warmTint = true))
        apartment = upload(buildApartmentBitmap())
        grass = upload(buildTerrainBitmap(Color.rgb(52, 86, 46), Color.rgb(68, 108, 56), Color.rgb(38, 66, 35)))
        sand = upload(buildTerrainBitmap(Color.rgb(212, 188, 138), Color.rgb(228, 206, 158), Color.rgb(188, 162, 114)))
        desert = upload(buildTerrainBitmap(Color.rgb(184, 128, 82), Color.rgb(206, 148, 96), Color.rgb(154, 100, 62)))
        showroomFloor = upload(buildShowroomBitmap())
        armorCarbon = upload(buildCarbonBitmap())
    }

    private fun upload(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return id
    }

    private fun buildRoadBitmap(isHighway: Boolean): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(42, 45, 50))
        val p = Paint()
        val rng = Random(if (isHighway) 11 else 23)
        for (i in 0 until 2600) {
            val g = 34 + rng.nextInt(26)
            p.color = Color.rgb(g, g + 1, g + 3)
            c.drawRect(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * size + 2f, rng.nextFloat() * size + 2f, p)
        }
        // Subtle tire wear tracks
        p.color = Color.argb(38, 20, 22, 26)
        c.drawRect(44f, 0f, 84f, size.toFloat(), p)
        c.drawRect(172f, 0f, 212f, size.toFloat(), p)

        // Outer solid edge lines
        p.color = Color.rgb(225, 228, 232)
        c.drawRect(10f, 0f, 16f, size.toFloat(), p)
        c.drawRect(size - 16f, 0f, size - 10f, size.toFloat(), p)

        // Center double yellow / dashed white lane markings
        p.color = if (isHighway) Color.rgb(240, 194, 58) else Color.rgb(235, 200, 72)
        c.drawRect(122f, 0f, 126f, size.toFloat(), p)
        c.drawRect(130f, 0f, 134f, size.toFloat(), p)

        p.color = Color.rgb(232, 236, 240)
        for (y in 12 until size step 64) {
            c.drawRect(66f, y.toFloat(), 71f, (y + 34).toFloat(), p)
            c.drawRect(185f, y.toFloat(), 190f, (y + 34).toFloat(), p)
        }
        return bmp
    }

    private fun buildSidewalkBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(128, 132, 138))
        val p = Paint()
        p.color = Color.rgb(98, 102, 108)
        p.strokeWidth = 2f
        for (i in 0..size step 32) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), p)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
        }
        return bmp
    }

    private fun buildSkyscraperBitmap(warmTint: Boolean): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = if (warmTint) Color.rgb(52, 56, 66) else Color.rgb(34, 44, 58)
        c.drawColor(bg)
        val p = Paint()
        val rng = Random(if (warmTint) 77 else 42)
        val cols = 6
        val rows = 10
        val cw = size / cols
        val rh = size / rows
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val x = col * cw + 5
                val y = r * rh + 5
                val w = cw - 10
                val h = rh - 8
                val lit = rng.nextFloat() < 0.42f
                val alpha = if (lit) 235 else 0
                val shader = if (warmTint) {
                    LinearGradient(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(),
                        Color.argb(alpha, 232, 200, 148), Color.argb(alpha, 140, 165, 196), Shader.TileMode.CLAMP)
                } else {
                    LinearGradient(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(),
                        Color.argb(alpha, 148, 210, 245), Color.argb(alpha, 72, 118, 168), Shader.TileMode.CLAMP)
                }
                if (lit) {
                    p.shader = shader
                } else {
                    p.shader = null
                    val shade = 52 + rng.nextInt(32)
                    p.color = Color.argb(0, shade, shade + 14, shade + 30)
                }
                // Fill base window RGB with alpha encoding emissive night-lit state
                val baseColor = if (lit) {
                    if (warmTint) Color.argb(230, 235, 208, 155) else Color.argb(225, 168, 224, 250)
                } else {
                    val s = 68 + rng.nextInt(38)
                    Color.argb(0, s, s + 18, s + 36)
                }
                p.shader = null
                p.color = baseColor
                c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), p)
                // Dark mullion stripe
                p.color = Color.argb(255, 26, 30, 38)
                c.drawRect(x.toFloat(), (y + h - 2).toFloat(), (x + w).toFloat(), (y + h).toFloat(), p)
            }
            // Floor slab spandrel
            p.color = Color.rgb(38, 42, 50)
            c.drawRect(0f, (r * rh).toFloat(), size.toFloat(), (r * rh + 3).toFloat(), p)
        }
        return bmp
    }

    private fun buildApartmentBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(154, 146, 138))
        val p = Paint()
        val rng = Random(99)
        for (r in 0 until 6) {
            for (col in 0 until 4) {
                val x = col * 64 + 12
                val y = r * 42 + 8
                val lit = rng.nextFloat() < 0.38f
                p.color = if (lit) Color.argb(220, 250, 218, 156) else Color.argb(0, 62, 72, 84)
                c.drawRect(x.toFloat(), y.toFloat(), (x + 40).toFloat(), (y + 24).toFloat(), p)
                // Balcony railing
                p.color = Color.rgb(74, 78, 84)
                c.drawRect((x - 4).toFloat(), (y + 22).toFloat(), (x + 44).toFloat(), (y + 29).toFloat(), p)
            }
        }
        return bmp
    }

    private fun buildTerrainBitmap(c1: Int, c2: Int, c3: Int): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(c1)
        val p = Paint()
        val rng = Random(c1)
        for (i in 0 until 1400) {
            p.color = if (i % 2 == 0) c2 else c3
            p.alpha = 90
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val s = 4f + rng.nextFloat() * 14f
            c.drawCircle(x, y, s, p)
        }
        return bmp
    }

    private fun buildShowroomBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(22, 26, 36))
        val p = Paint()
        p.color = Color.rgb(42, 52, 70)
        p.strokeWidth = 3f
        for (i in 0..size step 64) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), p)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
        }
        return bmp
    }

    private fun buildCarbonBitmap(): Bitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(34, 38, 44))
        val p = Paint()
        p.color = Color.rgb(52, 56, 66)
        for (y in 0 until size step 8) {
            for (x in 0 until size step 8) {
                if ((x + y) / 8 % 2 == 0) {
                    c.drawRect(x.toFloat(), y.toFloat(), (x + 6).toFloat(), (y + 6).toFloat(), p)
                }
            }
        }
        return bmp
    }
}
