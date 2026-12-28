package com.example.gpu

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import com.example.data.GpuLiveStats
import com.example.data.GpuLoadTier
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Random
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Real OpenGL ES 2.0/3.0 GPU stress renderer.
 * Pass 1: Volumetric cyber-reactor raymarch shader (scales fragment ALU + overdraw).
 * Pass 2: Additive 3D orbiting particle vortex (scales vertex throughput + fill rate).
 */
class GpuStressRenderer(
    private val onStatsUpdate: (GpuLiveStats) -> Unit,
    private val onGpuInfoDetected: (renderer: String, vendor: String, version: String) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var targetTier: GpuLoadTier = GpuLoadTier.BOOST
    @Volatile var isRunningStress: Boolean = false
    @Volatile var targetDurationSec: Int = 30

    private var shaderProgram = 0
    private var particleProgram = 0
    private var quadBuffer: FloatBuffer
    private var particleBuffer: FloatBuffer
    private val maxParticles = 12000

    private var viewportWidth = 1f
    private var viewportHeight = 1f
    private var startTimeNs = System.nanoTime()
    private var lastFrameNs = 0L
    private var lastStatsPushNs = 0L

    private var gpuRenderer = ""
    private var gpuVendor = ""
    private var gpuVersion = ""

    // Uniform/Attrib locations — reactor pass
    private var rPosLoc = -1
    private var rTimeLoc = -1
    private var rResLoc = -1
    private var rStepsLoc = -1
    private var rPassLoc = -1
    private var rIntensityLoc = -1

    // Uniform/Attrib locations — particle pass
    private var pSeedLoc = -1
    private var pTimeLoc = -1
    private var pAspectLoc = -1
    private var pIntensityLoc = -1

    // Live frame tracking (accessed on GL thread only)
    private var wasRunning = false
    private var stressStartNs = 0L
    private val frameTimesMs = ArrayList<Float>(4096)
    private val recentHistory = ArrayDeque<Float>(64)
    private var smoothedFps = 0f
    private var frameDrops = 0
    private var minFps = Float.MAX_VALUE
    private var maxFps = 0f

    init {
        val quadVertices = floatArrayOf(
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            -1f, 1f,
            1f, -1f,
            1f, 1f,
        )
        quadBuffer = ByteBuffer.allocateDirect(quadVertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(quadVertices)
                position(0)
            }

        val rnd = Random(42026L)
        val pData = FloatArray(maxParticles * 4)
        for (i in 0 until maxParticles) {
            val base = i * 4
            pData[base] = rnd.nextFloat() * 6.28318f       // angle
            pData[base + 1] = 0.16f + rnd.nextFloat() * 1.15f // radius
            pData[base + 2] = 0.35f + rnd.nextFloat() * 1.85f // speed
            pData[base + 3] = rnd.nextFloat()                 // color/phase seed
        }
        particleBuffer = ByteBuffer.allocateDirect(pData.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(pData)
                position(0)
            }
    }

    fun resetMetrics() {
        frameTimesMs.clear()
        recentHistory.clear()
        smoothedFps = 0f
        frameDrops = 0
        minFps = Float.MAX_VALUE
        maxFps = 0f
        stressStartNs = System.nanoTime()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.024f, 0.035f, 0.059f, 1f)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)

        gpuRenderer = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty()
        gpuVendor = GLES20.glGetString(GLES20.GL_VENDOR).orEmpty()
        gpuVersion = GLES20.glGetString(GLES20.GL_VERSION).orEmpty()
        onGpuInfoDetected(gpuRenderer, gpuVendor, gpuVersion)

        shaderProgram = buildProgram(REACTOR_VERT, REACTOR_FRAG)
        rPosLoc = GLES20.glGetAttribLocation(shaderProgram, "aPos")
        rTimeLoc = GLES20.glGetUniformLocation(shaderProgram, "uTime")
        rResLoc = GLES20.glGetUniformLocation(shaderProgram, "uRes")
        rStepsLoc = GLES20.glGetUniformLocation(shaderProgram, "uSteps")
        rPassLoc = GLES20.glGetUniformLocation(shaderProgram, "uPass")
        rIntensityLoc = GLES20.glGetUniformLocation(shaderProgram, "uIntensity")

        particleProgram = buildProgram(PARTICLE_VERT, PARTICLE_FRAG)
        pSeedLoc = GLES20.glGetAttribLocation(particleProgram, "aSeed")
        pTimeLoc = GLES20.glGetUniformLocation(particleProgram, "uTime")
        pAspectLoc = GLES20.glGetUniformLocation(particleProgram, "uAspect")
        pIntensityLoc = GLES20.glGetUniformLocation(particleProgram, "uIntensity")

        startTimeNs = System.nanoTime()
        lastFrameNs = startTimeNs
        lastStatsPushNs = startTimeNs
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportWidth = width.coerceAtLeast(1).toFloat()
        viewportHeight = height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val deltaNs = (nowNs - lastFrameNs).coerceAtLeast(1L)
        lastFrameNs = nowNs
        val frameMs = deltaNs / 1_000_000f
        val instantFps = (1000f / frameMs).coerceIn(1f, 240f)
        smoothedFps = if (smoothedFps == 0f) instantFps else smoothedFps * 0.82f + instantFps * 0.18f

        val running = isRunningStress
        if (running && !wasRunning) {
            resetMetrics()
        }
        wasRunning = running

        val tier = targetTier
        val activeSteps = if (running) tier.raymarchSteps else 10
        val activePasses = if (running) tier.overdrawPasses else 1
        val activeParticles = if (running) tier.particleCount.coerceAtMost(maxParticles) else 700
        val elapsedSec = (nowNs - startTimeNs) / 1_000_000_000f
        val intensity = if (running) 1.0f else 0.45f

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        // Pass 1: Volumetric cyber reactor shader (supports overdraw passes for GPU stress)
        if (shaderProgram != 0) {
            GLES20.glUseProgram(shaderProgram)
            GLES20.glUniform1f(rTimeLoc, elapsedSec)
            GLES20.glUniform2f(rResLoc, viewportWidth, viewportHeight)
            GLES20.glUniform1i(rStepsLoc, activeSteps)
            GLES20.glUniform1f(rIntensityLoc, intensity)

            GLES20.glEnableVertexAttribArray(rPosLoc)
            quadBuffer.position(0)
            GLES20.glVertexAttribPointer(rPosLoc, 2, GLES20.GL_FLOAT, false, 0, quadBuffer)

            for (pass in 0 until activePasses) {
                if (pass == 0) {
                    GLES20.glDisable(GLES20.GL_BLEND)
                } else {
                    GLES20.glEnable(GLES20.GL_BLEND)
                    GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE)
                }
                GLES20.glUniform1f(rPassLoc, pass.toFloat())
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
            }
            GLES20.glDisableVertexAttribArray(rPosLoc)
        }

        // Pass 2: Additive 3D particle vortex
        if (particleProgram != 0 && activeParticles > 0) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            GLES20.glUseProgram(particleProgram)
            GLES20.glUniform1f(pTimeLoc, elapsedSec)
            GLES20.glUniform1f(pAspectLoc, viewportWidth / viewportHeight)
            GLES20.glUniform1f(pIntensityLoc, intensity)

            GLES20.glEnableVertexAttribArray(pSeedLoc)
            particleBuffer.position(0)
            GLES20.glVertexAttribPointer(pSeedLoc, 4, GLES20.GL_FLOAT, false, 16, particleBuffer)
            GLES20.glDrawArrays(GLES20.GL_POINTS, 0, activeParticles)
            GLES20.glDisableVertexAttribArray(pSeedLoc)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        if (running && frameMs < 500f) {
            frameTimesMs.add(frameMs)
            if (frameTimesMs.size > 1 && frameMs > 34f) {
                frameDrops++
            }
            if (instantFps < minFps) minFps = instantFps
            if (instantFps > maxFps) maxFps = instantFps
        }

        if (nowNs - lastStatsPushNs >= 140_000_000L) {
            lastStatsPushNs = nowNs
            if (recentHistory.size >= 48) recentHistory.removeFirst()
            recentHistory.addLast(smoothedFps)

            val stats = if (running && frameTimesMs.isNotEmpty()) {
                val avgFrameMs = frameTimesMs.sum() / frameTimesMs.size
                val avgFps = (1000f / avgFrameMs).coerceIn(1f, 240f)
                val sortedDesc = frameTimesMs.sortedDescending()
                val onePctIndex = ((sortedDesc.size * 0.01f).toInt()).coerceIn(0, sortedDesc.lastIndex)
                val onePctFrameMs = sortedDesc[onePctIndex].coerceAtLeast(1f)
                val onePctLow = (1000f / onePctFrameMs).coerceIn(1f, avgFps)
                val variance = frameTimesMs.map { (it - avgFrameMs) * (it - avgFrameMs) }.average().toFloat()
                val stdDev = sqrt(variance)
                val stability = (100f - (stdDev / avgFrameMs.coerceAtLeast(1f)) * 100f).coerceIn(5f, 100f)
                val score = ((avgFps * 18f + onePctLow * 10f) * tier.scoreWeight * (0.6f + 0.4f * (stability / 100f))).roundToInt()

                GpuLiveStats(
                    fps = smoothedFps,
                    avgFps = avgFps,
                    onePercentLowFps = onePctLow,
                    minFps = if (minFps == Float.MAX_VALUE) instantFps else minFps,
                    maxFps = maxFps,
                    frameTimeMs = frameMs,
                    frameDrops = frameDrops,
                    stabilityPercent = stability,
                    gpuScore = score,
                    elapsedSec = ((nowNs - stressStartNs) / 1_000_000_000f).coerceAtLeast(0f),
                    totalFrames = frameTimesMs.size,
                    fpsHistory = recentHistory.toList(),
                    gpuRenderer = gpuRenderer,
                    gpuVendor = gpuVendor,
                    gpuVersion = gpuVersion,
                )
            } else {
                GpuLiveStats(
                    fps = smoothedFps,
                    avgFps = smoothedFps,
                    onePercentLowFps = smoothedFps,
                    minFps = smoothedFps,
                    maxFps = smoothedFps,
                    frameTimeMs = frameMs,
                    frameDrops = 0,
                    stabilityPercent = 100f,
                    gpuScore = 0,
                    elapsedSec = 0f,
                    totalFrames = 0,
                    fpsHistory = recentHistory.toList(),
                    gpuRenderer = gpuRenderer,
                    gpuVendor = gpuVendor,
                    gpuVersion = gpuVersion,
                )
            }
            onStatsUpdate(stats)
        }
    }

    private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        if (vShader == 0 || fShader == 0) return 0
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vShader)
        GLES20.glAttachShader(program, fShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vShader)
        GLES20.glDeleteShader(fShader)
        if (linkStatus[0] == 0) {
            GLES20.glDeleteProgram(program)
            return 0
        }
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val REACTOR_VERT = """
            attribute vec2 aPos;
            varying vec2 vUv;
            void main() {
                vUv = aPos;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        private const val REACTOR_FRAG = """
            precision highp float;
            varying vec2 vUv;
            uniform float uTime;
            uniform vec2 uRes;
            uniform int uSteps;
            uniform float uPass;
            uniform float uIntensity;

            mat2 rot(float a) {
                float s = sin(a), c = cos(a);
                return mat2(c, -s, s, c);
            }

            float mapCore(vec3 p, float t) {
                p.xy *= rot(t * 0.45 + p.z * 0.12);
                p.xz *= rot(t * 0.28);
                vec3 q = abs(p) - vec3(0.55, 0.55, 0.55);
                float box = length(max(q, 0.0)) + min(max(q.x, max(q.y, q.z)), 0.0) - 0.08;
                float ring = length(vec2(length(p.xy) - 1.25, p.z)) - 0.12;
                float wave = sin(p.x * 3.8 + t * 2.0) * sin(p.y * 3.8 - t * 1.4) * sin(p.z * 3.8 + t * 1.7) * 0.11;
                float tunnel = 2.6 - length(p.xy);
                return min(min(box + wave, ring), tunnel);
            }

            void main() {
                vec2 uv = (vUv * uRes) / min(uRes.x, uRes.y);
                float t = uTime + uPass * 0.27;
                vec3 ro = vec3(sin(t * 0.3) * 0.25, cos(t * 0.22) * 0.25, -3.2);
                vec3 rd = normalize(vec3(uv, 1.45));

                float dist = 0.0;
                vec3 glow = vec3(0.0);
                float passScale = (uPass < 0.5) ? 1.0 : 0.28;

                for (int i = 0; i < 64; i++) {
                    if (i >= uSteps) break;
                    vec3 p = ro + rd * dist;
                    float d = mapCore(p, t);
                    float energy = 0.024 / (0.045 + abs(d) * 1.6);
                    float mixFactor = 0.5 + 0.5 * sin(t * 1.1 + dist * 0.75 + uPass);
                    vec3 colCyan = vec3(0.0, 0.89, 1.0);
                    vec3 colLime = vec3(0.46, 1.0, 0.02);
                    vec3 colTint = mix(colCyan, colLime, mixFactor * 0.55);
                    glow += colTint * energy * 0.14;
                    dist += max(abs(d) * 0.72, 0.09);
                    if (dist > 9.5) break;
                }

                // Subtle horizon grid vignette
                vec3 bg = vec3(0.02, 0.032, 0.055);
                float radial = 1.0 - smoothstep(0.25, 1.65, length(uv));
                vec3 color = glow * (0.65 + 0.75 * uIntensity) * passScale;
                if (uPass < 0.5) {
                    color += bg + vec3(0.0, 0.09, 0.14) * radial * 0.35;
                }
                gl_FragColor = vec4(color, 1.0);
            }
        """

        private const val PARTICLE_VERT = """
            attribute vec4 aSeed;
            uniform float uTime;
            uniform float uAspect;
            uniform float uIntensity;
            varying float vColorMix;
            varying float vAlpha;

            void main() {
                float angle = aSeed.x + uTime * aSeed.z * (0.65 + 0.35 * uIntensity);
                float z = mod(aSeed.w * 4.0 + uTime * aSeed.z * 0.65, 4.0) - 2.0;
                float radius = aSeed.y * (0.65 + 0.25 * sin(uTime + aSeed.x));
                vec2 pos = vec2(cos(angle) * radius, sin(angle) * radius);
                float perspective = 1.0 / (2.4 - z * 0.65);
                gl_Position = vec4(pos.x * perspective / uAspect, pos.y * perspective, 0.0, 1.0);
                gl_PointSize = clamp((3.0 + aSeed.w * 5.0) * perspective, 1.5, 9.0);
                vColorMix = aSeed.w;
                vAlpha = clamp((z + 2.0) * 0.32 * uIntensity, 0.08, 0.85);
            }
        """

        private const val PARTICLE_FRAG = """
            precision mediump float;
            varying float vColorMix;
            varying float vAlpha;
            void main() {
                vec2 c = gl_PointCoord - vec2(0.5);
                float d = dot(c, c);
                if (d > 0.25) discard;
                float soft = (0.25 - d) * 4.0;
                vec3 cyan = vec3(0.0, 0.90, 1.0);
                vec3 lime = vec3(0.46, 1.0, 0.02);
                vec3 col = mix(cyan, lime, step(0.62, vColorMix));
                gl_FragColor = vec4(col, soft * vAlpha);
            }
        """
    }
}
