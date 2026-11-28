package com.teslaflyingsim.app.gl

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import android.opengl.GLES30
import com.teslaflyingsim.app.model.WORLD_HALF_SIZE
import com.teslaflyingsim.app.model.getTerrainHeight

/**
 * Interleaved vertex format: [x, y, z, nx, ny, nz, r, g, b] (9 floats per vertex).
 */
class GlMesh(
    private val vertexBuffer: FloatBuffer,
    val vertexCount: Int,
) {
    var vboId: Int = 0
        private set

    fun uploadToGpu() {
        if (vboId != 0) return
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        vertexBuffer.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(
            GLES30.GL_ARRAY_BUFFER,
            vertexBuffer.capacity() * 4,
            vertexBuffer,
            GLES30.GL_STATIC_DRAW,
        )
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(16384)

    fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(r); data.add(g); data.add(b)
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = hypot(hypot(nx.toDouble(), ny.toDouble()), nz.toDouble()).toFloat().coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float,
    ) {
        addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b)
        addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (-Z) & Back (+Z)
        addQuad(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, r, g, b)
        addQuad(x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, r, g, b)
        // Left (-X) & Right (+X)
        addQuad(x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, r, g, b)
        addQuad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, r, g, b)
        // Top (+Y) & Bottom (-Y)
        addQuad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b)
        addQuad(x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b)
    }

    fun addCylinderX(
        cx: Float, cy: Float, cz: Float,
        radius: Float, width: Float, segments: Int,
        r: Float, g: Float, b: Float,
    ) {
        val hx = width * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val y0 = cy + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val y1 = cy + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            addQuad(cx - hx, y0, z0, cx + hx, y0, z0, cx + hx, y1, z1, cx - hx, y1, z1, r, g, b)
            addTri(cx - hx, cy, cz, cx - hx, y0, z0, cx - hx, y1, z1, r * 0.9f, g * 0.9f, b * 0.9f)
            addTri(cx + hx, cy, cz, cx + hx, y1, z1, cx + hx, y0, z0, r * 0.9f, g * 0.9f, b * 0.9f)
        }
    }

    fun build(): GlMesh {
        val arr = FloatArray(data.size)
        for (i in data.indices) arr[i] = data[i]
        val bb = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(arr)
        fb.position(0)
        return GlMesh(fb, arr.size / 9)
    }

    companion object {
        fun buildOpenWorldTerrain(): GlMesh {
            val mb = MeshBuilder()
            val grid = 110
            val step = (WORLD_HALF_SIZE * 2f) / grid
            val start = -WORLD_HALF_SIZE

            for (iz in 0 until grid) {
                for (ix in 0 until grid) {
                    val x0 = start + ix * step
                    val z0 = start + iz * step
                    val x1 = x0 + step
                    val z1 = z0 + step
                    val mx = (x0 + x1) * 0.5f
                    val mz = (z0 + z1) * 0.5f

                    val y00 = getTerrainHeight(x0, z0)
                    val y10 = getTerrainHeight(x1, z0)
                    val y11 = getTerrainHeight(x1, z1)
                    val y01 = getTerrainHeight(x0, z1)
                    val avgY = (y00 + y10 + y11 + y01) * 0.25f

                    val dist = hypot(mx.toDouble(), mz.toDouble()).toFloat()
                    val onHighway = abs(mx) < 16f || abs(mz) < 16f
                    val onRingRoad = abs(dist - 310f) < 15f
                    val onAirport = mx in -920f..-440f && mz in -605f..-515f
                    val onRace = hypot((mx + 520f).toDouble(), (mz - 360f).toDouble()) in 122.0..158.0

                    val (r, g, b) = when {
                        onHighway || onRingRoad || onAirport || onRace -> Triple(0.17f, 0.19f, 0.23f)
                        avgY < -0.8f -> Triple(0.05f, 0.36f, 0.58f) // Ocean bay
                        avgY > 22f -> Triple(0.55f, 0.58f, 0.63f)  // Alpine rock
                        dist < 285f -> Triple(0.24f, 0.28f, 0.33f) // Urban concrete
                        else -> Triple(0.18f, 0.44f, 0.24f)        // Green countryside
                    }

                    mb.addQuad(
                        x0, y00, z0,
                        x0, y01, z1,
                        x1, y11, z1,
                        x1, y10, z0,
                        r, g, b,
                    )
                }
            }
            return mb.build()
        }

        fun buildCityAndLandmarks(): GlMesh {
            val mb = MeshBuilder()
            // Downtown Skyscrapers with rooftop pads
            val towers = listOf(
                Triple(-75f, -80f, 52f),
                Triple(75f, -80f, 64f),
                Triple(-75f, 90f, 44f),
                Triple(75f, 90f, 56f),
                Triple(235f, 25f, 48f),
            )
            for ((bx, bz, bh) in towers) {
                mb.addBox(bx, bh * 0.5f, bz, 36f, bh, 36f, 0.19f, 0.27f, 0.38f)
                // Glass spire & rooftop pad trim
                mb.addBox(bx, bh + 0.25f, bz, 28f, 0.5f, 28f, 0.22f, 0.74f, 0.97f)
            }

            // Supercar Store (glass showroom)
            mb.addBox(117f, 7f, -55f, 34f, 14f, 34f, 0.28f, 0.42f, 0.56f)
            // Luxury Villa
            mb.addBox(430f, 6f, 360f, 36f, 12f, 36f, 0.88f, 0.86f, 0.82f)
            // Rocket Launch Pad & Orbital Rocket
            mb.addBox(540f, 19f, -520f, 22f, 38f, 22f, 0.45f, 0.48f, 0.53f)
            mb.addBox(540f, 26f, -520f, 7f, 44f, 7f, 0.94f, 0.95f, 0.98f)
            // Airport Control Tower & Hangar
            mb.addBox(-740f, 22f, -640f, 14f, 44f, 14f, 0.72f, 0.76f, 0.82f)
            mb.addBox(-620f, 9f, -645f, 55f, 18f, 36f, 0.35f, 0.40f, 0.48f)
            // Runway white markings
            for (rx in -860..(-480) step 42) {
                mb.addBox(rx.toFloat(), 0.08f, -560f, 20f, 0.12f, 3.2f, 0.95f, 0.96f, 0.98f)
            }
            // Highway dashed lane lines
            for (i in -1200..1200 step 40) {
                mb.addBox(0f, 0.07f, i.toFloat(), 0.8f, 0.1f, 16f, 0.96f, 0.82f, 0.22f)
                mb.addBox(i.toFloat(), 0.07f, 0f, 16f, 0.1f, 0.8f, 0.96f, 0.82f, 0.22f)
            }
            // Riverbed Steel Arch Bridge
            mb.addBox(-290f, 1.5f, 430f, 95f, 2.2f, 26f, 0.42f, 0.45f, 0.50f)
            // EV Supercharger glowing kiosks at charger locations
            val chargers = listOf(
                Pair(-170f, -155f), Pair(-22f, 380f), Pair(-680f, -560f),
                Pair(4.5f, 45f), Pair(-140f, 155f), Pair(165f, 170f),
                Pair(-460f, 220f), Pair(115f, -55f), Pair(-520f, 360f), Pair(430f, 360f),
            )
            for ((cx, cz) in chargers) {
                mb.addBox(cx + 12f, 1.6f, cz, 1.4f, 3.2f, 0.9f, 0.95f, 0.18f, 0.22f)
                mb.addBox(cx + 12f, 3.3f, cz, 1.5f, 0.5f, 1.0f, 0.22f, 0.82f, 0.98f)
            }

            // Bus Terminal (-170, -155) canopy bays
            mb.addBox(-170f, 5.2f, -172f, 28f, 0.6f, 12f, 0.24f, 0.55f, 0.85f)
            mb.addBox(-182f, 2.6f, -172f, 0.8f, 5.2f, 0.8f, 0.72f, 0.76f, 0.82f)
            mb.addBox(-158f, 2.6f, -172f, 0.8f, 5.2f, 0.8f, 0.72f, 0.76f, 0.82f)

            // Rest Area (-22, 380) pavilion
            mb.addBox(-38f, 3.2f, 380f, 14f, 6.4f, 12f, 0.62f, 0.48f, 0.36f)

            // Driving School (-340, -60) slalom cones
            for (k in 0 until 6) {
                mb.addBox(-340f, 0.55f, -125f + k * 24f, 0.7f, 1.1f, 0.7f, 0.98f, 0.45f, 0.08f)
            }

            // Parking Area (-140, -75) marked EV stalls
            for (s in -2..2) {
                mb.addBox(-140f + s * 6.5f, 0.06f, -75f, 0.3f, 0.08f, 7.5f, 0.92f, 0.94f, 0.98f)
            }

            // School (200, -135) campus building
            mb.addBox(218f, 6.5f, -135f, 22f, 13f, 32f, 0.78f, 0.36f, 0.28f)

            // Auto Repair Shop (-140, 155) service bay
            mb.addBox(-156f, 4.5f, 155f, 18f, 9f, 24f, 0.28f, 0.34f, 0.42f)

            // Gas Stations 1 & 2 canopies
            mb.addBox(182f, 5.5f, 170f, 16f, 0.7f, 16f, 0.14f, 0.72f, 0.56f)
            mb.addBox(-476f, 5.5f, 220f, 16f, 0.7f, 16f, 0.14f, 0.72f, 0.56f)

            // Ocean Park (620, 420) coastal boardwalk & pier
            mb.addBox(645f, 1.2f, 420f, 46f, 0.8f, 14f, 0.58f, 0.42f, 0.28f)

            // Racing Track (-520, 360) start gantry & grandstand
            mb.addBox(-390f, 7.5f, 360f, 3.5f, 1.5f, 26f, 0.92f, 0.16f, 0.20f)
            mb.addBox(-368f, 5.0f, 360f, 14f, 10f, 48f, 0.22f, 0.28f, 0.36f)

            // Playground (-130, 280) aerial stunt pillars
            mb.addBox(-130f, 7f, 304f, 2.2f, 14f, 2.2f, 0.98f, 0.75f, 0.12f)
            mb.addBox(-114f, 7f, 304f, 2.2f, 14f, 2.2f, 0.98f, 0.75f, 0.12f)
            mb.addBox(-122f, 14f, 304f, 18f, 2.0f, 2.2f, 0.22f, 0.74f, 0.97f)

            return mb.build()
        }

        fun buildTeslaBodyShell(): GlMesh {
            val mb = MeshBuilder()
            // Lower front splitter & tapered electric nose (-Z is front)
            mb.addBox(0f, 0.34f, -2.08f, 1.62f, 0.28f, 0.72f, 1f, 1f, 1f)
            // Sloped hood deck
            mb.addBox(0f, 0.58f, -1.52f, 1.74f, 0.26f, 1.18f, 1f, 1f, 1f)
            // Main sculpted waist / doors
            mb.addBox(0f, 0.52f, 0.05f, 1.84f, 0.54f, 2.55f, 1f, 1f, 1f)
            // Rear haunches & fastback trunk deck (+Z is rear)
            mb.addBox(0f, 0.62f, 1.68f, 1.78f, 0.52f, 1.18f, 1f, 1f, 1f)
            // Sleek A/B/C pillar roof rails
            mb.addBox(-0.70f, 1.04f, 0.15f, 0.09f, 0.44f, 1.92f, 1f, 1f, 1f)
            mb.addBox(0.70f, 1.04f, 0.15f, 0.09f, 0.44f, 1.92f, 1f, 1f, 1f)
            // Side aero mirrors
            mb.addBox(-0.98f, 0.88f, -0.78f, 0.18f, 0.08f, 0.14f, 1f, 1f, 1f)
            mb.addBox(0.98f, 0.88f, -0.78f, 0.18f, 0.08f, 0.14f, 1f, 1f, 1f)
            return mb.build()
        }

        fun buildTeslaWhiteGlassCanopy(): GlMesh {
            val mb = MeshBuilder()
            // Panoramic fastback greenhouse (drawn with genuine transparent white glass tint)
            mb.addBox(0f, 1.06f, 0.12f, 1.38f, 0.40f, 2.08f, 0.96f, 0.98f, 1.0f)
            return mb.build()
        }

        fun buildTeslaInteriorTrim(): GlMesh {
            val mb = MeshBuilder()
            // Dashboard & landscape touchscreen
            mb.addBox(0f, 0.74f, -0.66f, 1.32f, 0.22f, 0.36f, 0.20f, 0.23f, 0.28f)
            mb.addBox(0f, 0.82f, -0.45f, 0.36f, 0.22f, 0.04f, 0.12f, 0.65f, 0.95f)
            // Front sport seats & yoke wheel
            mb.addBox(-0.34f, 0.74f, 0.18f, 0.42f, 0.56f, 0.18f, 0.24f, 0.27f, 0.33f)
            mb.addBox(0.34f, 0.74f, 0.18f, 0.42f, 0.56f, 0.18f, 0.24f, 0.27f, 0.33f)
            mb.addBox(-0.34f, 0.82f, -0.42f, 0.26f, 0.16f, 0.05f, 0.12f, 0.14f, 0.18f)
            // Lower aero splitter & rear diffuser
            mb.addBox(0f, 0.22f, -2.42f, 1.48f, 0.05f, 0.22f, 0.08f, 0.09f, 0.12f)
            mb.addBox(0f, 0.28f, 2.28f, 1.52f, 0.14f, 0.18f, 0.08f, 0.09f, 0.12f)
            return mb.build()
        }

        fun buildTeslaFrontHeadlights(): GlMesh {
            val mb = MeshBuilder()
            for (sx in listOf(-1f, 1f)) {
                // Swept matrix LED headlight bar & lower fog blade
                mb.addBox(sx * 0.64f, 0.64f, -2.28f, 0.38f, 0.075f, 0.18f, 0.95f, 0.98f, 1f)
                mb.addBox(sx * 0.64f, 0.36f, -2.42f, 0.22f, 0.038f, 0.08f, 0.92f, 0.97f, 1f)
            }
            return mb.build()
        }

        fun buildTeslaRearTaillights(): GlMesh {
            val mb = MeshBuilder()
            for (sx in listOf(-1f, 1f)) {
                // Outer C-shaped red LED bars & lower bumper brake strips
                mb.addBox(sx * 0.66f, 0.76f, 2.29f, 0.36f, 0.11f, 0.08f, 1f, 0.14f, 0.14f)
                mb.addBox(sx * 0.64f, 0.40f, 2.29f, 0.24f, 0.036f, 0.06f, 1f, 0.14f, 0.14f)
            }
            // Full-width center trunk lightbar + CHMSL
            mb.addBox(0f, 0.80f, 2.29f, 0.78f, 0.034f, 0.06f, 1f, 0.14f, 0.14f)
            mb.addBox(0f, 0.93f, 2.15f, 0.54f, 0.034f, 0.06f, 1f, 0.12f, 0.12f)
            return mb.build()
        }

        fun buildWheelMesh(): GlMesh {
            val mb = MeshBuilder()
            // Tire
            mb.addCylinderX(0f, 0f, 0f, 0.36f, 0.26f, 18, 0.10f, 0.11f, 0.13f)
            // Alloy rim spokes
            mb.addCylinderX(0f, 0f, 0f, 0.24f, 0.275f, 12, 0.72f, 0.76f, 0.82f)
            return mb.build()
        }

        fun buildWingMesh(sideSign: Float): GlMesh {
            val mb = MeshBuilder()
            // Swept aero wing extending outward from chassis
            mb.addBox(sideSign * 1.45f, 0f, 0.05f, 2.55f, 0.055f, 0.82f, 0.18f, 0.24f, 0.34f)
            // Wingtip stabilizer & thruster pod
            mb.addBox(sideSign * 2.68f, 0.08f, 0.14f, 0.12f, 0.22f, 0.92f, 0.22f, 0.74f, 0.97f)
            return mb.build()
        }

        fun buildUnitBox(): GlMesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
            return mb.build()
        }
    }
}
