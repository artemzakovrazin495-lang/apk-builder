package com.example.seal

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class SealGLView(ctx: Context) : GLSurfaceView(ctx) {
    var onTap: (() -> Unit)? = null
    private val renderer = SealRenderer()
    private var lastX = 0f
    private var downX = 0f
    private var downY = 0f
    private var moved = false

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.action) {
            MotionEvent.ACTION_DOWN -> { lastX = e.x; downX = e.x; downY = e.y; moved = false }
            MotionEvent.ACTION_MOVE -> {
                renderer.yaw += (e.x - lastX) * 0.3f
                lastX = e.x
                if (abs(e.x - downX) > 20 || abs(e.y - downY) > 20) moved = true
            }
            MotionEvent.ACTION_UP -> if (!moved) onTap?.invoke()
        }
        return true
    }
}

class Mesh(verts: FloatArray, idx: ShortArray) {
    val vb: FloatBuffer = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(verts); position(0) }
    val ib: ShortBuffer = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(idx); position(0) }
    val count = idx.size

    companion object {
        fun cube(): Mesh {
            val faces = arrayOf(
                floatArrayOf(0f, 0f, 1f, 1f, 0f, 0f, 0f, 1f, 0f),
                floatArrayOf(0f, 0f, -1f, -1f, 0f, 0f, 0f, 1f, 0f),
                floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f),
                floatArrayOf(-1f, 0f, 0f, 0f, 0f, 1f, 0f, 1f, 0f),
                floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, -1f),
                floatArrayOf(0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
            )
            val v = ArrayList<Float>()
            val ix = ArrayList<Short>()
            val sg = arrayOf(floatArrayOf(-1f, -1f), floatArrayOf(1f, -1f), floatArrayOf(1f, 1f), floatArrayOf(-1f, 1f))
            for ((fi, f) in faces.withIndex()) {
                for (s in sg) {
                    for (k in 0..2) v.add(f[k] + s[0] * f[3 + k] + s[1] * f[6 + k])
                    v.add(f[0]); v.add(f[1]); v.add(f[2])
                }
                val o = fi * 4
                for (i in intArrayOf(0, 1, 2, 0, 2, 3)) ix.add((o + i).toShort())
            }
            return Mesh(v.toFloatArray(), ix.toShortArray())
        }

        fun sphere(stacks: Int = 14, slices: Int = 20): Mesh {
            val v = ArrayList<Float>()
            val ix = ArrayList<Short>()
            for (i in 0..stacks) {
                val phi = PI.toFloat() * i / stacks
                for (j in 0..slices) {
                    val th = 2f * PI.toFloat() * j / slices
                    val x = sin(phi) * cos(th); val y = cos(phi); val z = sin(phi) * sin(th)
                    v.add(x); v.add(y); v.add(z); v.add(x); v.add(y); v.add(z)
                }
            }
            for (i in 0 until stacks) for (j in 0 until slices) {
                val a = i * (slices + 1) + j
                val b = a + slices + 1
                ix.add(a.toShort()); ix.add(b.toShort()); ix.add((a + 1).toShort())
                ix.add((a + 1).toShort()); ix.add(b.toShort()); ix.add((b + 1).toShort())
            }
            return Mesh(v.toFloatArray(), ix.toShortArray())
        }
    }
}

class SealRenderer : GLSurfaceView.Renderer {
    @Volatile var yaw = 0f
    private var prog = 0
    private var aPos = 0; private var aNorm = 0
    private var uMVP = 0; private var uModel = 0; private var uColor = 0; private var uLight = 0; private var uTint = 0
    private lateinit var cube: Mesh
    private lateinit var sphere: Mesh
    private val proj = FloatArray(16); private val view = FloatArray(16); private val vp = FloatArray(16)
    private val mvp = FloatArray(16); private val tmp = FloatArray(16); private val grp = FloatArray(16)
    private val id = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    private val t0 = System.nanoTime()

    private val vs = """
        attribute vec3 aPos; attribute vec3 aNorm;
        uniform mat4 uMVP; uniform mat4 uModel; uniform vec4 uColor; uniform vec3 uLight; uniform vec3 uTint;
        varying vec4 vColor;
        void main() {
            vec3 n = normalize((uModel * vec4(aNorm, 0.0)).xyz);
            float d = max(dot(n, uLight), 0.0);
            float s = 0.45 + 0.65 * d;
            vColor = vec4(uColor.rgb * s * uTint, uColor.a);
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """.trimIndent()
    private val fs = """
        precision mediump float;
        varying vec4 vColor;
        void main() { gl_FragColor = vColor; }
    """.trimIndent()

    private fun shader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, shader(GLES20.GL_VERTEX_SHADER, vs))
        GLES20.glAttachShader(prog, shader(GLES20.GL_FRAGMENT_SHADER, fs))
        GLES20.glLinkProgram(prog)
        GLES20.glUseProgram(prog)
        aPos = GLES20.glGetAttribLocation(prog, "aPos"); aNorm = GLES20.glGetAttribLocation(prog, "aNorm")
        uMVP = GLES20.glGetUniformLocation(prog, "uMVP"); uModel = GLES20.glGetUniformLocation(prog, "uModel")
        uColor = GLES20.glGetUniformLocation(prog, "uColor"); uLight = GLES20.glGetUniformLocation(prog, "uLight")
        uTint = GLES20.glGetUniformLocation(prog, "uTint")
        GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNorm)
        cube = Mesh.cube(); sphere = Mesh.sphere()
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        Matrix.perspectiveM(proj, 0, 45f, w.toFloat() / h.toFloat(), 0.1f, 100f)
    }

    private fun rb(x: Float) = floatArrayOf(0.5f + 0.5f * sin(x), 0.5f + 0.5f * sin(x + 2.09f), 0.5f + 0.5f * sin(x + 4.19f))
    private fun dark(c: FloatArray, f: Float) = floatArrayOf(c[0] * f, c[1] * f, c[2] * f)
    private fun light(c: FloatArray) = floatArrayOf(c[0] * 0.4f + 0.6f, c[1] * 0.4f + 0.6f, c[2] * 0.4f + 0.6f)

    private fun part(mesh: Mesh, base: FloatArray, tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, c: FloatArray) {
        System.arraycopy(base, 0, tmp, 0, 16)
        Matrix.translateM(tmp, 0, tx, ty, tz)
        Matrix.scaleM(tmp, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, vp, 0, tmp, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, tmp, 0)
        GLES20.glUniform4f(uColor, c[0], c[1], c[2], 1f)
        mesh.vb.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, mesh.vb)
        mesh.vb.position(3)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, 24, mesh.vb)
        mesh.ib.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.count, GLES20.GL_UNSIGNED_SHORT, mesh.ib)
    }

    private val stageColors = arrayOf(
        floatArrayOf(0.62f, 0.68f, 0.75f), floatArrayOf(0.55f, 0.7f, 0.85f), floatArrayOf(0.35f, 0.8f, 0.85f),
        floatArrayOf(0.5f, 0.35f, 0.7f), floatArrayOf(0.95f, 0.8f, 0.25f), floatArrayOf(0.95f, 0.45f, 0.35f),
        floatArrayOf(0.4f, 0.4f, 0.95f), floatArrayOf(0.95f, 0.95f, 1f)
    )
    private val GOLD = floatArrayOf(1f, 0.85f, 0.1f)
    private val BLACK = floatArrayOf(0.05f, 0.05f, 0.07f)

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val t = (now - t0) / 1e9f
        val fl = Scene.flags
        val night = (fl and Fx.NIGHT) != 0
        val disco = (fl and Fx.DISCO) != 0
        val moon = (fl and Fx.MOON) != 0
        val stage = Scene.stage.coerceIn(0, 7)

        val bg = when {
            disco -> dark(rb(t * 2f), 0.7f)
            night -> floatArrayOf(0.04f, 0.05f, 0.16f)
            else -> floatArrayOf(0.55f, 0.8f, 1f)
        }
        GLES20.glClearColor(bg[0], bg[1], bg[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val tint = when {
            disco -> light(rb(t * 3f))
            night -> floatArrayOf(0.55f, 0.6f, 0.9f)
            else -> floatArrayOf(1f, 1f, 1f)
        }
        GLES20.glUniform3f(uLight, 0.36f, 0.81f, 0.45f)
        GLES20.glUniform3f(uTint, tint[0], tint[1], tint[2])

        val ang = (yaw + (if ((fl and Fx.SPIN) != 0) t * 25f else 0f)) * 0.0174533f
        Matrix.setLookAtM(view, 0, sin(ang) * 9f, 3f, cos(ang) * 9f, 0f, 0.4f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        // небо, вода, льдины
        part(sphere, id, 10f, 14f, -30f, 3f, 3f, 3f, if (night) floatArrayOf(0.9f, 0.9f, 1f) else floatArrayOf(1f, 0.95f, 0.3f))
        part(cube, id, 0f, -0.9f, 0f, 40f, 0.5f, 40f, floatArrayOf(0.1f, 0.45f, 0.8f))
        part(cube, id, 0f, -0.25f, 0f, 6f, 0.25f, 4.5f, floatArrayOf(0.88f, 0.96f, 1f))
        part(cube, id, -8f, 0.2f, -6f, 2f, 1f, 2f, floatArrayOf(0.8f, 0.93f, 1f))
        part(cube, id, 9f, 0f, -8f, 2.5f, 0.8f, 1.5f, floatArrayOf(0.8f, 0.93f, 1f))
        part(sphere, id, -11f, -0.3f, 1f, 2.5f, 1f, 2f, floatArrayOf(0.85f, 0.95f, 1f))
        part(sphere, id, 7f, -0.2f, 6f, 1.5f, 0.7f, 1.5f, floatArrayOf(0.85f, 0.95f, 1f))

        // анимации
        val dur = (if ((fl and Fx.TURBO) != 0) 0.4f else 0.65f) * (if (moon) 1.7f else 1f)
        val tj = (now - Scene.jumpStart) / 1e9f / dur
        val jumpH = if (tj in 0f..1f) 4f * tj * (1f - tj) * (if (moon) 4.5f else 2.4f) else 0f
        val sq = when {
            tj < 0.88f -> 0f
            tj < 1f -> (tj - 0.88f) / 0.12f
            tj < 1.25f -> 1f - (tj - 1f) / 0.25f
            else -> 0f
        }
        val ts = (now - Scene.slideStart) / 1e9f / 0.7f
        val gx = if (ts in 0f..1f) -10f * (1f - ts) * (1f - ts) else 0f

        // матрас
        val fat = (fl and Fx.FATMAT) != 0
        val mc = if ((fl and Fx.RAINBOW) != 0) rb(t * 2f) else Scene.matColor
        val mh = 0.25f * (1f - 0.35f * sq)
        val mw = if (fat) 2.7f else 1.9f
        val md = if (fat) 1.9f else 1.3f
        part(cube, id, gx, mh, 0f, mw, mh, md, mc)
        part(cube, id, gx, mh * 2f + 0.02f, 0f, mw * 0.95f, 0.03f, md * 0.92f, light(mc))
        part(cube, id, gx, mh * 2f + 0.03f, 0f, 0.08f, 0.03f, md * 0.92f, dark(mc, 0.7f))

        // тюлень
        var sc = 0.75f + 0.06f * stage
        if ((fl and Fx.GIANT) != 0) sc *= 1.7f
        if ((fl and Fx.TINY) != 0) sc *= 0.5f
        val bob = if (jumpH == 0f) 0.03f * (1f + sin(t * 3f)) else 0f
        Matrix.setIdentityM(grp, 0)
        Matrix.translateM(grp, 0, gx, mh * 2f + 0.05f + jumpH + bob, 0f)
        Matrix.rotateM(grp, 0, if (tj in 0f..1f) sin(tj * 6.28f) * 15f else 0f, 0f, 1f, 0f)
        Matrix.scaleM(grp, 0, sc * (1f + 0.15f * sq), sc * (1f - 0.2f * sq), sc)

        val sk = when (Scene.skin) {
            1 -> floatArrayOf(1f, 0.6f, 0.75f)
            2 -> floatArrayOf(0.4f, 0.8f, 0.4f)
            3 -> floatArrayOf(0.15f, 0.15f, 0.18f)
            4 -> floatArrayOf(1f, 0.82f, 0.2f)
            5 -> rb(t * 2f)
            6 -> floatArrayOf(0.3f, 0.5f, 1f)
            else -> stageColors[stage]
        }
        val of = Scene.outfit
        part(sphere, grp, 0f, 1f, 0f, 1f, 1f, 0.9f, sk)                         // тело
        part(sphere, grp, 0f, 0.9f, 0.62f, 0.72f, 0.78f, 0.4f, light(sk))        // пузо
        part(sphere, grp, 0f, 2.05f, 0.25f, 0.62f, 0.62f, 0.62f, sk)             // голова
        part(sphere, grp, -0.24f, 2.2f, 0.78f, 0.09f, 0.09f, 0.09f, BLACK)       // глаза
        part(sphere, grp, 0.24f, 2.2f, 0.78f, 0.09f, 0.09f, 0.09f, BLACK)
        part(sphere, grp, 0f, 2.02f, 0.85f, 0.14f, 0.1f, 0.1f, BLACK)            // нос
        part(sphere, grp, -1.05f, 0.7f, 0.3f, 0.22f, 0.5f, 0.35f, dark(sk, 0.85f)) // ласты
        part(sphere, grp, 1.05f, 0.7f, 0.3f, 0.22f, 0.5f, 0.35f, dark(sk, 0.85f))
        part(sphere, grp, -0.4f, 0.1f, 0.65f, 0.3f, 0.12f, 0.5f, dark(sk, 0.85f)) // задние ласты
        part(sphere, grp, 0.4f, 0.1f, 0.65f, 0.3f, 0.12f, 0.5f, dark(sk, 0.85f))
        if (stage >= 1) part(cube, grp, 0f, 1.2f, -0.95f, 0.5f, 0.6f, 0.25f, floatArrayOf(0.6f, 0.3f, 0.2f))   // рюкзак
        if (stage >= 3) part(cube, grp, 0f, 1.6f, 0.9f, 0.12f, 0.3f, 0.05f, floatArrayOf(0.85f, 0.1f, 0.1f))    // галстук
        if ((of and 16) != 0) part(cube, grp, 0f, 1f, -1f, 0.8f, 0.9f, 0.05f, floatArrayOf(0.85f, 0.1f, 0.15f)) // плащ
        if ((of and 8) != 0) part(cube, grp, 0f, 1.5f, 0.15f, 0.65f, 0.12f, 0.65f, floatArrayOf(0.2f, 0.4f, 0.9f)) // шарф
        if ((of and 2) != 0) part(cube, grp, 0f, 2.22f, 0.82f, 0.5f, 0.1f, 0.05f, BLACK)                          // очки
        if ((of and 1) != 0) {
            part(cube, grp, 0f, 2.72f, 0.25f, 0.5f, 0.12f, 0.5f, floatArrayOf(0.9f, 0.15f, 0.15f))
            part(cube, grp, 0f, 2.62f, 0.7f, 0.45f, 0.04f, 0.3f, floatArrayOf(0.7f, 0.1f, 0.1f))
        }
        if ((of and 4) != 0) {
            part(cube, grp, 0f, 2.78f, 0.25f, 0.45f, 0.1f, 0.45f, GOLD)
            for (x in floatArrayOf(-0.35f, 0f, 0.35f)) part(cube, grp, x, 3f, 0.25f, 0.08f, 0.12f, 0.08f, GOLD)
        }
        if (stage >= 4) part(sphere, grp, 0f, 3.35f + 0.05f * sin(t * 3f), 0.25f, 0.6f, 0.05f, 0.6f, GOLD) // нимб
        if (stage >= 5) {
            val n = stage - 4
            for (k in 0 until n) {
                val a = t * 2f + k * 6.283f / n
                part(sphere, grp, cos(a) * 1.9f, 1.6f + 0.3f * sin(t * 3f + k), sin(a) * 1.9f, 0.18f, 0.18f, 0.18f, rb(t * 2f + k))
            }
        }

        // монеты после продажи
        val dc = (now - Scene.saleStart) / 1e9f
        if (dc in 0f..1.6f) {
            for (k in 0 until 10) {
                val a = k * 0.628f
                val y = 1.5f + 6f * dc - 4.9f * dc * dc
                if (y > 0f) part(sphere, id, cos(a) * 2f * dc, y, sin(a) * 1.5f * dc, 0.22f, 0.22f, 0.06f, GOLD)
            }
        }
    }
}
