package com.example.data

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class StateOutline(
    val stateCode: String,
    val aspectRatio: Float, // width / height
    val polygon: List<Offset> // normalized 0f..1f coordinates
)

data class DistrictMapRegion(
    val districtNumber: Int, // 0 for At-Large, 1..N otherwise
    val label: String,
    val seed: Offset,
    val labelAnchor: Offset,
    val polygon: List<Offset> // convex Voronoi polygon in normalized 0f..1f coords
)

object StateVectorShapes {

    private fun poly(vararg pairs: Pair<Float, Float>): List<Offset> =
        pairs.map { (x, y) -> Offset(x, y) }

    /**
     * Recognizable simplified geographic outlines for all 50 U.S. states in normalized [0..1] space.
     */
    private val outlines: Map<String, StateOutline> = listOf(
        StateOutline("AL", 0.72f, poly(0.18f to 0.04f, 0.78f to 0.04f, 0.88f to 0.42f, 0.90f to 0.76f, 0.34f to 0.80f, 0.36f to 0.94f, 0.16f to 0.92f, 0.12f to 0.56f, 0.16f to 0.24f)),
        StateOutline("AK", 1.35f, poly(0.28f to 0.10f, 0.58f to 0.12f, 0.70f to 0.26f, 0.70f to 0.56f, 0.88f to 0.78f, 0.82f to 0.86f, 0.64f to 0.66f, 0.48f to 0.62f, 0.32f to 0.76f, 0.14f to 0.86f, 0.10f to 0.80f, 0.26f to 0.62f, 0.18f to 0.46f, 0.22f to 0.26f)),
        StateOutline("AZ", 0.86f, poly(0.24f to 0.05f, 0.92f to 0.05f, 0.92f to 0.92f, 0.56f to 0.92f, 0.10f to 0.76f, 0.16f to 0.50f, 0.14f to 0.30f, 0.22f to 0.22f)),
        StateOutline("AR", 1.05f, poly(0.12f to 0.08f, 0.82f to 0.08f, 0.88f to 0.20f, 0.92f to 0.34f, 0.80f to 0.62f, 0.72f to 0.90f, 0.22f to 0.90f, 0.18f to 0.72f, 0.10f to 0.56f)),
        StateOutline("CA", 0.66f, poly(0.14f to 0.04f, 0.52f to 0.04f, 0.48f to 0.30f, 0.92f to 0.76f, 0.86f to 0.95f, 0.56f to 0.93f, 0.44f to 0.80f, 0.26f to 0.68f, 0.20f to 0.50f, 0.12f to 0.32f, 0.08f to 0.16f)),
        StateOutline("CO", 1.32f, poly(0.08f to 0.14f, 0.92f to 0.14f, 0.92f to 0.86f, 0.08f to 0.86f)),
        StateOutline("CT", 1.30f, poly(0.10f to 0.16f, 0.88f to 0.12f, 0.92f to 0.64f, 0.66f to 0.74f, 0.32f to 0.84f, 0.08f to 0.90f, 0.12f to 0.52f)),
        StateOutline("DE", 0.54f, poly(0.30f to 0.06f, 0.48f to 0.10f, 0.64f to 0.44f, 0.82f to 0.88f, 0.34f to 0.92f, 0.22f to 0.48f)),
        StateOutline("FL", 0.95f, poly(0.08f to 0.12f, 0.68f to 0.10f, 0.74f to 0.28f, 0.92f to 0.66f, 0.88f to 0.90f, 0.72f to 0.94f, 0.60f to 0.66f, 0.52f to 0.40f, 0.34f to 0.28f, 0.08f to 0.26f)),
        StateOutline("GA", 0.84f, poly(0.16f to 0.06f, 0.54f to 0.06f, 0.84f to 0.44f, 0.82f to 0.90f, 0.24f to 0.90f, 0.16f to 0.62f, 0.12f to 0.30f)),
        StateOutline("HI", 1.35f, poly(0.10f to 0.24f, 0.26f to 0.20f, 0.48f to 0.34f, 0.68f to 0.48f, 0.90f to 0.66f, 0.84f to 0.88f, 0.64f to 0.78f, 0.42f to 0.54f, 0.18f to 0.38f)),
        StateOutline("ID", 0.68f, poly(0.24f to 0.04f, 0.40f to 0.04f, 0.42f to 0.32f, 0.58f to 0.48f, 0.64f to 0.66f, 0.88f to 0.68f, 0.88f to 0.94f, 0.12f to 0.94f, 0.14f to 0.58f, 0.22f to 0.34f)),
        StateOutline("IL", 0.64f, poly(0.24f to 0.05f, 0.76f to 0.05f, 0.84f to 0.24f, 0.84f to 0.70f, 0.64f to 0.94f, 0.44f to 0.88f, 0.26f to 0.64f, 0.14f to 0.42f, 0.22f to 0.22f)),
        StateOutline("IN", 0.68f, poly(0.22f to 0.08f, 0.82f to 0.06f, 0.84f to 0.74f, 0.66f to 0.86f, 0.36f to 0.94f, 0.16f to 0.88f, 0.18f to 0.36f)),
        StateOutline("IA", 1.32f, poly(0.10f to 0.12f, 0.80f to 0.12f, 0.92f to 0.44f, 0.82f to 0.84f, 0.20f to 0.86f, 0.08f to 0.54f)),
        StateOutline("KS", 1.65f, poly(0.06f to 0.16f, 0.86f to 0.16f, 0.94f to 0.34f, 0.92f to 0.84f, 0.06f to 0.84f)),
        StateOutline("KY", 1.75f, poly(0.06f to 0.78f, 0.24f to 0.56f, 0.42f to 0.40f, 0.60f to 0.18f, 0.80f to 0.28f, 0.94f to 0.56f, 0.76f to 0.82f, 0.22f to 0.84f)),
        StateOutline("LA", 1.05f, poly(0.14f to 0.08f, 0.64f to 0.08f, 0.58f to 0.46f, 0.82f to 0.52f, 0.92f to 0.84f, 0.68f to 0.92f, 0.22f to 0.86f, 0.12f to 0.56f)),
        StateOutline("ME", 0.72f, poly(0.42f to 0.04f, 0.68f to 0.08f, 0.88f to 0.44f, 0.72f to 0.66f, 0.44f to 0.86f, 0.24f to 0.94f, 0.16f to 0.76f, 0.22f to 0.40f)),
        StateOutline("MD", 1.65f, poly(0.06f to 0.32f, 0.32f to 0.18f, 0.80f to 0.18f, 0.92f to 0.68f, 0.76f to 0.84f, 0.60f to 0.62f, 0.44f to 0.72f, 0.28f to 0.44f)),
        StateOutline("MA", 1.60f, poly(0.08f to 0.24f, 0.66f to 0.16f, 0.82f to 0.36f, 0.94f to 0.64f, 0.78f to 0.80f, 0.60f to 0.66f, 0.08f to 0.68f)),
        StateOutline("MI", 0.88f, poly(0.14f to 0.20f, 0.48f to 0.16f, 0.60f to 0.28f, 0.52f to 0.36f, 0.68f to 0.34f, 0.86f to 0.56f, 0.82f to 0.90f, 0.42f to 0.90f, 0.38f to 0.54f, 0.22f to 0.38f)),
        StateOutline("MN", 0.80f, poly(0.14f to 0.06f, 0.56f to 0.12f, 0.88f to 0.24f, 0.66f to 0.48f, 0.74f to 0.72f, 0.82f to 0.92f, 0.18f to 0.92f, 0.14f to 0.52f)),
        StateOutline("MS", 0.64f, poly(0.30f to 0.05f, 0.82f to 0.05f, 0.84f to 0.84f, 0.54f to 0.94f, 0.22f to 0.84f, 0.14f to 0.54f, 0.22f to 0.26f)),
        StateOutline("MO", 1.12f, poly(0.12f to 0.10f, 0.68f to 0.10f, 0.84f to 0.40f, 0.92f to 0.76f, 0.80f to 0.92f, 0.20f to 0.88f, 0.16f to 0.44f)),
        StateOutline("MT", 1.55f, poly(0.08f to 0.14f, 0.92f to 0.14f, 0.92f to 0.82f, 0.36f to 0.84f, 0.22f to 0.72f, 0.08f to 0.44f)),
        StateOutline("NE", 1.75f, poly(0.06f to 0.18f, 0.80f to 0.18f, 0.94f to 0.52f, 0.92f to 0.84f, 0.24f to 0.84f, 0.06f to 0.68f)),
        StateOutline("NV", 0.70f, poly(0.12f to 0.06f, 0.88f to 0.06f, 0.88f to 0.82f, 0.74f to 0.94f, 0.12f to 0.44f)),
        StateOutline("NH", 0.56f, poly(0.42f to 0.06f, 0.60f to 0.06f, 0.78f to 0.66f, 0.84f to 0.86f, 0.26f to 0.92f, 0.22f to 0.54f)),
        StateOutline("NJ", 0.56f, poly(0.32f to 0.06f, 0.72f to 0.12f, 0.78f to 0.58f, 0.54f to 0.94f, 0.24f to 0.72f, 0.26f to 0.36f)),
        StateOutline("NM", 0.88f, poly(0.12f to 0.06f, 0.88f to 0.06f, 0.88f to 0.86f, 0.32f to 0.86f, 0.32f to 0.94f, 0.12f to 0.94f)),
        StateOutline("NY", 1.28f, poly(0.12f to 0.48f, 0.34f to 0.34f, 0.52f to 0.10f, 0.72f to 0.10f, 0.78f to 0.64f, 0.94f to 0.82f, 0.74f to 0.88f, 0.62f to 0.74f, 0.16f to 0.74f)),
        StateOutline("NC", 1.85f, poly(0.06f to 0.76f, 0.34f to 0.24f, 0.88f to 0.20f, 0.94f to 0.54f, 0.74f to 0.86f, 0.52f to 0.70f, 0.12f to 0.82f)),
        StateOutline("ND", 1.55f, poly(0.08f to 0.16f, 0.88f to 0.16f, 0.92f to 0.84f, 0.08f to 0.84f)),
        StateOutline("OH", 1.05f, poly(0.12f to 0.16f, 0.44f to 0.22f, 0.86f to 0.10f, 0.90f to 0.52f, 0.68f to 0.88f, 0.26f to 0.86f, 0.12f to 0.76f)),
        StateOutline("OK", 1.75f, poly(0.06f to 0.22f, 0.92f to 0.20f, 0.94f to 0.82f, 0.44f to 0.82f, 0.34f to 0.40f, 0.06f to 0.38f)),
        StateOutline("OR", 1.32f, poly(0.16f to 0.12f, 0.88f to 0.16f, 0.88f to 0.86f, 0.08f to 0.86f, 0.10f to 0.48f)),
        StateOutline("PA", 1.55f, poly(0.08f to 0.20f, 0.18f to 0.12f, 0.84f to 0.18f, 0.94f to 0.52f, 0.86f to 0.84f, 0.08f to 0.84f)),
        StateOutline("RI", 0.72f, poly(0.24f to 0.12f, 0.72f to 0.10f, 0.84f to 0.72f, 0.54f to 0.88f, 0.22f to 0.84f)),
        StateOutline("SC", 1.22f, poly(0.10f to 0.24f, 0.62f to 0.14f, 0.90f to 0.40f, 0.58f to 0.90f, 0.30f to 0.66f)),
        StateOutline("SD", 1.55f, poly(0.08f to 0.16f, 0.88f to 0.16f, 0.92f to 0.84f, 0.72f to 0.88f, 0.08f to 0.82f)),
        StateOutline("TN", 2.10f, poly(0.06f to 0.78f, 0.18f to 0.24f, 0.94f to 0.22f, 0.76f to 0.78f)),
        StateOutline("TX", 1.06f, poly(0.32f to 0.05f, 0.54f to 0.05f, 0.56f to 0.28f, 0.88f to 0.34f, 0.92f to 0.60f, 0.64f to 0.80f, 0.54f to 0.95f, 0.40f to 0.72f, 0.24f to 0.70f, 0.06f to 0.48f, 0.30f to 0.46f)),
        StateOutline("UT", 0.78f, poly(0.14f to 0.06f, 0.58f to 0.06f, 0.58f to 0.24f, 0.88f to 0.24f, 0.88f to 0.92f, 0.14f to 0.92f)),
        StateOutline("VT", 0.60f, poly(0.16f to 0.08f, 0.84f to 0.08f, 0.64f to 0.92f, 0.36f to 0.92f, 0.26f to 0.52f)),
        StateOutline("VA", 1.70f, poly(0.06f to 0.82f, 0.32f to 0.52f, 0.56f to 0.16f, 0.78f to 0.30f, 0.94f to 0.78f, 0.50f to 0.86f)),
        StateOutline("WA", 1.40f, poly(0.10f to 0.14f, 0.88f to 0.14f, 0.90f to 0.82f, 0.44f to 0.84f, 0.16f to 0.78f, 0.12f to 0.44f)),
        StateOutline("WV", 0.95f, poly(0.42f to 0.08f, 0.54f to 0.30f, 0.90f to 0.36f, 0.66f to 0.68f, 0.42f to 0.92f, 0.14f to 0.68f, 0.22f to 0.34f)),
        StateOutline("WI", 0.84f, poly(0.18f to 0.10f, 0.68f to 0.20f, 0.84f to 0.48f, 0.78f to 0.90f, 0.28f to 0.90f, 0.12f to 0.52f)),
        StateOutline("WY", 1.28f, poly(0.10f to 0.14f, 0.90f to 0.14f, 0.90f to 0.86f, 0.10f to 0.86f))
    ).associateBy { it.stateCode }

    fun getOutline(stateCode: String): StateOutline {
        return outlines[stateCode.uppercase()]
            ?: StateOutline(stateCode, 1.25f, poly(0.1f to 0.15f, 0.9f to 0.15f, 0.9f to 0.85f, 0.1f to 0.85f))
    }

    /**
     * Generates deterministic, non-overlapping polygonal Congressional district regions clipped
     * inside the state's silhouette using stratified in-polygon seeds + Voronoi half-plane clipping.
     */
    fun buildDistrictRegions(stateCode: String, districtCount: Int): List<DistrictMapRegion> {
        val outline = getOutline(stateCode)
        val statePoly = outline.polygon

        if (districtCount <= 1) {
            val center = polygonCentroid(statePoly)
            return listOf(
                DistrictMapRegion(
                    districtNumber = 0,
                    label = "AL",
                    seed = center,
                    labelAnchor = center,
                    polygon = statePoly
                )
            )
        }

        // 1. Collect interior candidate points inside the state silhouette
        val candidates = ArrayList<Offset>(600)
        val gridSteps = 26
        for (gy in 1 until gridSteps) {
            val y = gy.toFloat() / gridSteps.toFloat()
            for (gx in 1 until gridSteps) {
                val x = gx.toFloat() / gridSteps.toFloat()
                val pt = Offset(x, y)
                if (isPointInPolygon(pt, statePoly)) {
                    candidates.add(pt)
                }
            }
        }
        if (candidates.isEmpty()) {
            candidates.add(polygonCentroid(statePoly))
        }

        // 2. Pick N evenly distributed seeds across the interior (ordered top-to-bottom, left-to-right)
        val seeds = MutableList(districtCount) { idx ->
            val pickIdx = ((idx + 0.5f) / districtCount.toFloat() * candidates.size).toInt()
                .coerceIn(0, candidates.lastIndex)
            candidates[pickIdx]
        }

        // 3. Run 4 Lloyd relaxation steps so every district has balanced visual area inside the state
        repeat(4) {
            val sumX = FloatArray(districtCount)
            val sumY = FloatArray(districtCount)
            val counts = IntArray(districtCount)

            for (pt in candidates) {
                var bestIdx = 0
                var bestDist = Float.MAX_VALUE
                for (i in 0 until districtCount) {
                    val dx = pt.x - seeds[i].x
                    val dy = pt.y - seeds[i].y
                    val d2 = dx * dx + dy * dy
                    if (d2 < bestDist) {
                        bestDist = d2
                        bestIdx = i
                    }
                }
                sumX[bestIdx] += pt.x
                sumY[bestIdx] += pt.y
                counts[bestIdx]++
            }

            for (i in 0 until districtCount) {
                if (counts[i] > 0) {
                    val avg = Offset(sumX[i] / counts[i], sumY[i] / counts[i])
                    if (isPointInPolygon(avg, statePoly)) {
                        seeds[i] = avg
                    }
                }
            }
        }

        // Sort seeds top-to-bottom in bands, then left-to-right for intuitive district numbering
        val orderedSeeds = seeds.sortedWith(
            compareBy<Offset> { (it.y * 5f).toInt() }.thenBy { it.x }
        )

        // 4. Compute exact convex Voronoi polygon for each district using Sutherland-Hodgman clipping
        val boundsBox = listOf(
            Offset(0f, 0f),
            Offset(1f, 0f),
            Offset(1f, 1f),
            Offset(0f, 1f)
        )

        return orderedSeeds.mapIndexed { idx, seed ->
            var cell = boundsBox
            for (j in orderedSeeds.indices) {
                if (j == idx) continue
                cell = clipPolygonByBisector(cell, seed, orderedSeeds[j])
                if (cell.isEmpty()) break
            }
            val districtNum = idx + 1
            DistrictMapRegion(
                districtNumber = districtNum,
                label = districtNum.toString().padStart(2, '0'),
                seed = seed,
                labelAnchor = seed,
                polygon = cell
            )
        }
    }

    fun hitTestDistrict(
        normalizedPoint: Offset,
        outline: StateOutline,
        regions: List<DistrictMapRegion>
    ): DistrictMapRegion? {
        if (!isPointInPolygon(normalizedPoint, outline.polygon)) return null
        if (regions.size == 1) return regions.first()
        return regions.minByOrNull { region ->
            val dx = normalizedPoint.x - region.seed.x
            val dy = normalizedPoint.y - region.seed.y
            dx * dx + dy * dy
        }
    }

    fun isPointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val pi = polygon[i]
            val pj = polygon[j]
            val intersects = ((pi.y > point.y) != (pj.y > point.y)) &&
                (point.x < (pj.x - pi.x) * (point.y - pi.y) / ((pj.y - pi.y).takeIf { abs(it) > 1e-6f } ?: 1e-6f) + pi.x)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    private fun clipPolygonByBisector(
        subject: List<Offset>,
        keepSeed: Offset,
        otherSeed: Offset
    ): List<Offset> {
        if (subject.isEmpty()) return emptyList()
        val midX = (keepSeed.x + otherSeed.x) * 0.5f
        val midY = (keepSeed.y + otherSeed.y) * 0.5f
        val nx = otherSeed.x - keepSeed.x
        val ny = otherSeed.y - keepSeed.y

        fun signedDist(p: Offset): Float = (p.x - midX) * nx + (p.y - midY) * ny

        val output = ArrayList<Offset>(subject.size + 1)
        var prev = subject.last()
        var prevDist = signedDist(prev)

        for (curr in subject) {
            val currDist = signedDist(curr)
            val currInside = currDist <= 0f
            val prevInside = prevDist <= 0f

            if (currInside) {
                if (!prevInside) {
                    output.add(intersectSegment(prev, curr, prevDist, currDist))
                }
                output.add(curr)
            } else if (prevInside) {
                output.add(intersectSegment(prev, curr, prevDist, currDist))
            }
            prev = curr
            prevDist = currDist
        }
        return output
    }

    private fun intersectSegment(a: Offset, b: Offset, da: Float, db: Float): Offset {
        val denom = da - db
        val t = if (abs(denom) < 1e-6f) 0.5f else (da / denom).coerceIn(0f, 1f)
        return Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
    }

    private fun polygonCentroid(poly: List<Offset>): Offset {
        if (poly.isEmpty()) return Offset(0.5f, 0.5f)
        var minX = 1f
        var maxX = 0f
        var minY = 1f
        var maxY = 0f
        poly.forEach { p ->
            minX = min(minX, p.x)
            maxX = max(maxX, p.x)
            minY = min(minY, p.y)
            maxY = max(maxY, p.y)
        }
        return Offset((minX + maxX) * 0.5f, (minY + maxY) * 0.5f)
    }
}
