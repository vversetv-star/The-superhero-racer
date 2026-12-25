package com.example.game.engine

import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log

class ShaderProgram {

    private var litProgram = 0
    private var skyProgram = 0
    private var fxProgram = 0

    // Lit shader handles
    private var uMvp = 0
    private var uModel = 0
    private var uColor = 0
    private var uUseTex = 0
    private var uTex = 0
    private var uTexScale = 0
    private var uLightDir = 0
    private var uLightColor = 0
    private var uAmbientSky = 0
    private var uAmbientGround = 0
    private var uCameraPos = 0
    private var uFogColor = 0
    private var uFogRange = 0
    private var uSpecPower = 0
    private var uSpecStrength = 0
    private var uEmissive = 0
    private var uRimStrength = 0
    private var uRimColor = 0
    private var uNightFactor = 0
    private var uWindowMode = 0
    private var uDetectiveMode = 0
    private var uTime = 0

    private var aPos = 0
    private var aNormal = 0
    private var aUv = 0

    // Sky shader handles
    private var skyUMvp = 0
    private var skyUTop = 0
    private var skyUHorizon = 0
    private var skyUSunDir = 0
    private var skyUSunColor = 0
    private var skyUNight = 0
    private var skyUTime = 0
    private var skyAPos = 0

    // FX shader handles
    private var fxUMvp = 0
    private var fxUColor = 0
    private var fxAPos = 0

    private val mvpMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val colorBuf = FloatArray(4)
    private var lastBoundTexId = -1
    private var lastUseTex = -1f

    fun init() {
        litProgram = buildProgram(LIT_VERT, LIT_FRAG)
        skyProgram = buildProgram(SKY_VERT, SKY_FRAG)
        fxProgram = buildProgram(FX_VERT, FX_FRAG)

        uMvp = GLES20.glGetUniformLocation(litProgram, "uMvp")
        uModel = GLES20.glGetUniformLocation(litProgram, "uModel")
        uColor = GLES20.glGetUniformLocation(litProgram, "uColor")
        uUseTex = GLES20.glGetUniformLocation(litProgram, "uUseTex")
        uTex = GLES20.glGetUniformLocation(litProgram, "uTex")
        uTexScale = GLES20.glGetUniformLocation(litProgram, "uTexScale")
        uLightDir = GLES20.glGetUniformLocation(litProgram, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(litProgram, "uLightColor")
        uAmbientSky = GLES20.glGetUniformLocation(litProgram, "uAmbientSky")
        uAmbientGround = GLES20.glGetUniformLocation(litProgram, "uAmbientGround")
        uCameraPos = GLES20.glGetUniformLocation(litProgram, "uCameraPos")
        uFogColor = GLES20.glGetUniformLocation(litProgram, "uFogColor")
        uFogRange = GLES20.glGetUniformLocation(litProgram, "uFogRange")
        uSpecPower = GLES20.glGetUniformLocation(litProgram, "uSpecPower")
        uSpecStrength = GLES20.glGetUniformLocation(litProgram, "uSpecStrength")
        uEmissive = GLES20.glGetUniformLocation(litProgram, "uEmissive")
        uRimStrength = GLES20.glGetUniformLocation(litProgram, "uRimStrength")
        uRimColor = GLES20.glGetUniformLocation(litProgram, "uRimColor")
        uNightFactor = GLES20.glGetUniformLocation(litProgram, "uNightFactor")
        uWindowMode = GLES20.glGetUniformLocation(litProgram, "uWindowMode")
        uDetectiveMode = GLES20.glGetUniformLocation(litProgram, "uDetectiveMode")
        uTime = GLES20.glGetUniformLocation(litProgram, "uTime")
        aPos = GLES20.glGetAttribLocation(litProgram, "aPos")
        aNormal = GLES20.glGetAttribLocation(litProgram, "aNormal")
        aUv = GLES20.glGetAttribLocation(litProgram, "aUv")

        skyUMvp = GLES20.glGetUniformLocation(skyProgram, "uMvp")
        skyUTop = GLES20.glGetUniformLocation(skyProgram, "uTopColor")
        skyUHorizon = GLES20.glGetUniformLocation(skyProgram, "uHorizonColor")
        skyUSunDir = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        skyUSunColor = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        skyUNight = GLES20.glGetUniformLocation(skyProgram, "uNight")
        skyUTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        skyAPos = GLES20.glGetAttribLocation(skyProgram, "aPos")

        fxUMvp = GLES20.glGetUniformLocation(fxProgram, "uMvp")
        fxUColor = GLES20.glGetUniformLocation(fxProgram, "uColor")
        fxAPos = GLES20.glGetAttribLocation(fxProgram, "aPos")
    }

    fun setViewProjection(vp: FloatArray) {
        System.arraycopy(vp, 0, vpMatrix, 0, 16)
    }

    fun beginSky(
        skyModel: FloatArray,
        topR: Float, topG: Float, topB: Float,
        horR: Float, horG: Float, horB: Float,
        sunDx: Float, sunDy: Float, sunDz: Float,
        sunR: Float, sunG: Float, sunB: Float,
        nightFactor: Float,
        time: Float,
    ) {
        GLES20.glUseProgram(skyProgram)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, skyModel, 0)
        GLES20.glUniformMatrix4fv(skyUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(skyUTop, topR, topG, topB)
        GLES20.glUniform3f(skyUHorizon, horR, horG, horB)
        GLES20.glUniform3f(skyUSunDir, sunDx, sunDy, sunDz)
        GLES20.glUniform3f(skyUSunColor, sunR, sunG, sunB)
        GLES20.glUniform1f(skyUNight, nightFactor)
        GLES20.glUniform1f(skyUTime, time)
    }

    fun drawSkyMesh(mesh: Mesh) {
        GLES20.glDepthMask(false)
        mesh.bindPositionOnly(skyAPos)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(skyAPos)
        GLES20.glDepthMask(true)
    }

    fun beginLit(
        lightDx: Float, lightDy: Float, lightDz: Float,
        lightR: Float, lightG: Float, lightB: Float,
        ambSkyR: Float, ambSkyG: Float, ambSkyB: Float,
        ambGndR: Float, ambGndG: Float, ambGndB: Float,
        camX: Float, camY: Float, camZ: Float,
        fogR: Float, fogG: Float, fogB: Float,
        fogStart: Float, fogEnd: Float,
        nightFactor: Float,
        detectiveMode: Float,
        time: Float,
    ) {
        GLES20.glUseProgram(litProgram)
        GLES20.glUniform3f(uLightDir, lightDx, lightDy, lightDz)
        GLES20.glUniform3f(uLightColor, lightR, lightG, lightB)
        GLES20.glUniform3f(uAmbientSky, ambSkyR, ambSkyG, ambSkyB)
        GLES20.glUniform3f(uAmbientGround, ambGndR, ambGndG, ambGndB)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform2f(uFogRange, fogStart, fogEnd)
        GLES20.glUniform1f(uNightFactor, nightFactor)
        GLES20.glUniform1f(uDetectiveMode, detectiveMode)
        GLES20.glUniform1f(uTime, time)
        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform3f(uRimColor, 0.2f, 0.72f, 1.0f)
        GLES20.glUniform1f(uRimStrength, 0f)
        GLES20.glUniform1f(uWindowMode, 0f)
        GLES20.glUniform1f(uEmissive, 0f)
        lastBoundTexId = -1
        lastUseTex = -1f
    }

    fun drawLit(
        mesh: Mesh,
        model: FloatArray,
        r: Float, g: Float, b: Float, a: Float = 1f,
        specPower: Float = 24f,
        specStrength: Float = 0.28f,
        emissive: Float = 0f,
        rimStrength: Float = 0.08f,
        rimR: Float = 0.35f, rimG: Float = 0.78f, rimB: Float = 1.0f,
        texId: Int = 0,
        texScaleX: Float = 1f,
        texScaleY: Float = 1f,
        windowMode: Float = 0f,
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform4f(uColor, r, g, b, a)
        GLES20.glUniform1f(uSpecPower, specPower)
        GLES20.glUniform1f(uSpecStrength, specStrength)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uRimStrength, rimStrength)
        GLES20.glUniform3f(uRimColor, rimR, rimG, rimB)
        GLES20.glUniform1f(uWindowMode, windowMode)
        GLES20.glUniform2f(uTexScale, texScaleX, texScaleY)

        if (texId != 0) {
            if (lastUseTex != 1f) {
                GLES20.glUniform1f(uUseTex, 1f)
                lastUseTex = 1f
            }
            if (lastBoundTexId != texId) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                lastBoundTexId = texId
            }
        } else {
            if (lastUseTex != 0f) {
                GLES20.glUniform1f(uUseTex, 0f)
                lastUseTex = 0f
            }
        }

        mesh.bind(aPos, aNormal, aUv)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        mesh.unbind(aPos, aNormal, aUv)
    }

    fun drawLitArgb(
        mesh: Mesh,
        model: FloatArray,
        argb: Int,
        alpha: Float = 1f,
        specPower: Float = 36f,
        specStrength: Float = 0.45f,
        emissive: Float = 0f,
        rimStrength: Float = 0.14f,
        texId: Int = 0,
        texScaleX: Float = 1f,
        texScaleY: Float = 1f,
        windowMode: Float = 0f,
    ) {
        GlMath.argbToRgba(argb, colorBuf, alpha)
        drawLit(
            mesh, model,
            colorBuf[0], colorBuf[1], colorBuf[2], colorBuf[3],
            specPower, specStrength, emissive, rimStrength,
            0.3f, 0.78f, 1.0f,
            texId, texScaleX, texScaleY, windowMode,
        )
    }

    fun beginFx() {
        GLES20.glUseProgram(fxProgram)
    }

    fun drawFxMesh(mesh: Mesh, model: FloatArray, r: Float, g: Float, b: Float, a: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(fxUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(fxUColor, r, g, b, a)
        mesh.bindPositionOnly(fxAPos)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(fxAPos)
    }

    fun drawFxLines(buffer: java.nio.FloatBuffer, vertexCount: Int, lineWidth: Float, r: Float, g: Float, b: Float, a: Float) {
        GLES20.glLineWidth(lineWidth)
        GLES20.glUniformMatrix4fv(fxUMvp, 1, false, vpMatrix, 0)
        GLES20.glUniform4f(fxUColor, r, g, b, a)
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(fxAPos)
        GLES20.glVertexAttribPointer(fxAPos, 3, GLES20.GL_FLOAT, false, 12, buffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, vertexCount)
        GLES20.glDisableVertexAttribArray(fxAPos)
    }

    private fun buildProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Link failed: ${GLES20.glGetProgramInfoLog(prog)}")
        }
        return prog
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        private const val LIT_VERT = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNormal = normalize((uModel * vec4(aNormal, 0.0)).xyz);
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val LIT_FRAG = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uUseTex;
            uniform sampler2D uTex;
            uniform vec2 uTexScale;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientSky;
            uniform vec3 uAmbientGround;
            uniform vec3 uCameraPos;
            uniform vec3 uFogColor;
            uniform vec2 uFogRange;
            uniform float uSpecPower;
            uniform float uSpecStrength;
            uniform float uEmissive;
            uniform float uRimStrength;
            uniform vec3 uRimColor;
            uniform float uNightFactor;
            uniform float uWindowMode;
            uniform float uDetectiveMode;
            uniform float uTime;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uLightDir);
                vec4 base = uColor;
                vec2 uv = vUv * uTexScale;
                float windowGlow = 0.0;
                if (uUseTex > 0.5) {
                    vec4 texCol = texture2D(uTex, uv);
                    base.rgb *= texCol.rgb;
                    if (uWindowMode > 0.5) {
                        float cellBright = max(texCol.r, max(texCol.g, texCol.b));
                        float flicker = 0.92 + 0.08 * sin(uTime * 1.4 + floor(uv.x * 4.0) * 3.1 + floor(uv.y * 6.0) * 5.7);
                        windowGlow = smoothstep(0.45, 0.85, texCol.a) * uNightFactor * 0.95 * flicker;
                        if (cellBright > 0.55) {
                            base.rgb = mix(base.rgb, texCol.rgb * (1.2 + uNightFactor * 0.7), texCol.a);
                        }
                    }
                }
                float ndl = max(dot(N, L), 0.0);
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.001), max(uSpecPower, 2.0)) * uSpecStrength;
                float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.001), 3.0);
                vec3 lit = base.rgb * (ambient + uLightColor * ndl) + uLightColor * spec;
                lit += uRimColor * fresnel * uRimStrength;
                lit += base.rgb * uEmissive;
                lit += vec3(1.0, 0.86, 0.62) * windowGlow;

                if (uWindowMode > 1.5) {
                    // Water shimmer reflection mode
                    float ripple = sin(vWorldPos.x * 0.35 + uTime * 2.2) * cos(vWorldPos.z * 0.3 + uTime * 1.8);
                    float waterSpec = pow(max(dot(normalize(N + vec3(ripple * 0.08, 0.0, ripple * 0.08)), H), 0.001), 48.0);
                    lit = mix(lit, vec3(0.08, 0.38, 0.62), 0.25) + uLightColor * waterSpec * 0.9 + uAmbientSky * fresnel * 0.6;
                }

                if (uDetectiveMode > 0.5) {
                    float lum = dot(lit, vec3(0.299, 0.587, 0.114));
                    vec3 dv = vec3(lum * 0.15, lum * 0.55, lum * 0.95);
                    if (uEmissive > 0.2) {
                        dv = mix(dv, vec3(1.0, 0.38, 0.12), 0.85);
                    }
                    lit = mix(lit, dv + vec3(0.0, 0.12, 0.22) * fresnel, uDetectiveMode);
                }

                float dist = length(uCameraPos - vWorldPos);
                float fogF = clamp((dist - uFogRange.x) / max(uFogRange.y - uFogRange.x, 1.0), 0.0, 1.0);
                vec3 finalRgb = mix(lit, uFogColor, fogF * fogF);
                gl_FragColor = vec4(finalRgb, base.a);
            }
        """

        private const val SKY_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            varying vec3 vDir;
            void main() {
                vDir = normalize(aPos);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val SKY_FRAG = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uNight;
            uniform float uTime;
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                float h = clamp(d.y * 0.85 + 0.15, 0.0, 1.0);
                vec3 col = mix(uHorizonColor, uTopColor, pow(max(h, 0.001), 0.72));
                float sunDot = max(dot(d, normalize(uSunDir)), 0.001);
                float halo = pow(sunDot, 12.0) * 0.45 * (1.0 - uNight * 0.65);
                float disc = smoothstep(0.996, 0.9992, sunDot);
                col += uSunColor * (halo + disc * 1.4);

                // Subtle moving cloud wisps
                float cloud = sin(d.x * 7.0 + uTime * 0.04) * cos(d.z * 6.0 - uTime * 0.03) * 0.5 + 0.5;
                float cloudMask = smoothstep(0.05, 0.35, d.y) * smoothstep(0.92, 0.4, d.y) * smoothstep(0.55, 0.88, cloud);
                col = mix(col, mix(vec3(0.88, 0.90, 0.95), uHorizonColor * 1.15, 0.4), cloudMask * (0.28 - uNight * 0.18));

                // Stars at night
                if (uNight > 0.15 && d.y > 0.05) {
                    vec2 st = floor(d.xz / (d.y + 0.35) * 95.0);
                    float star = fract(sin(dot(st, vec2(12.9898, 78.233))) * 43758.5453);
                    if (star > 0.994) {
                        col += vec3(0.85, 0.92, 1.0) * uNight * (0.55 + 0.45 * sin(uTime * 3.0 + star * 90.0));
                    }
                }
                gl_FragColor = vec4(col, 1.0);
            }
        """

        private const val FX_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FX_FRAG = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """
    }
}
