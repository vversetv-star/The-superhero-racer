package com.example.game.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import kotlin.math.abs

class GameGLSurfaceView(
    context: Context,
    val renderer: WorldRenderer,
    private val sim: GameSimulation,
) : GLSurfaceView(context) {

    private var lastX = 0f
    private var lastY = 0f
    private var dragging = false
    private var pinchStartDist = 0f

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser { egl, display ->
            val preferred = listOf(
                intArrayOf(
                    javax.microedition.khronos.egl.EGL10.EGL_RENDERABLE_TYPE, 4,
                    javax.microedition.khronos.egl.EGL10.EGL_RED_SIZE, 8,
                    javax.microedition.khronos.egl.EGL10.EGL_GREEN_SIZE, 8,
                    javax.microedition.khronos.egl.EGL10.EGL_BLUE_SIZE, 8,
                    javax.microedition.khronos.egl.EGL10.EGL_ALPHA_SIZE, 8,
                    javax.microedition.khronos.egl.EGL10.EGL_DEPTH_SIZE, 16,
                    javax.microedition.khronos.egl.EGL10.EGL_NONE,
                ),
                intArrayOf(
                    javax.microedition.khronos.egl.EGL10.EGL_RENDERABLE_TYPE, 4,
                    javax.microedition.khronos.egl.EGL10.EGL_RED_SIZE, 5,
                    javax.microedition.khronos.egl.EGL10.EGL_GREEN_SIZE, 6,
                    javax.microedition.khronos.egl.EGL10.EGL_BLUE_SIZE, 5,
                    javax.microedition.khronos.egl.EGL10.EGL_DEPTH_SIZE, 16,
                    javax.microedition.khronos.egl.EGL10.EGL_NONE,
                ),
                intArrayOf(
                    javax.microedition.khronos.egl.EGL10.EGL_RENDERABLE_TYPE, 4,
                    javax.microedition.khronos.egl.EGL10.EGL_NONE,
                ),
            )
            val configs = arrayOfNulls<javax.microedition.khronos.egl.EGLConfig>(1)
            val numConfig = IntArray(1)
            for (spec in preferred) {
                if (egl.eglChooseConfig(display, spec, configs, 1, numConfig) && numConfig[0] > 0 && configs[0] != null) {
                    return@setEGLConfigChooser configs[0]
                }
            }
            throw IllegalStateException("No compatible OpenGL ES 2.0 EGLConfig found")
        }
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.pointerCount == 2) {
            val dx = event.getX(0) - event.getX(1)
            val dy = event.getY(0) - event.getY(1)
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            when (event.actionMasked) {
                MotionEvent.ACTION_POINTER_DOWN -> pinchStartDist = dist
                MotionEvent.ACTION_MOVE -> {
                    if (pinchStartDist > 10f) {
                        val ratio = dist / pinchStartDist
                        renderer.showroomZoom = (renderer.showroomZoom * ratio).coerceIn(0.65f, 1.85f)
                        pinchStartDist = dist
                    }
                }
            }
            return true
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                dragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    lastX = event.x
                    lastY = event.y
                    if (abs(dx) < 220f && abs(dy) < 220f) {
                        when (renderer.renderMode) {
                            com.example.game.model.RenderMode.HERO_SHOWROOM,
                            com.example.game.model.RenderMode.VEHICLE_SHOWROOM -> {
                                renderer.showroomAutoRotate = false
                                renderer.showroomYawDeg += dx * 0.45f
                            }
                            com.example.game.model.RenderMode.WORLD_PLAY -> {
                                sim.input.camDeltaYaw -= dx * 0.0055f
                                sim.input.camDeltaPitch = sim.input.camDeltaPitch + dy * 0.0035f
                            }
                            else -> Unit
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
