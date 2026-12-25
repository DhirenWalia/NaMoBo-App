package com.example.engine.drawing

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Normalized point in [0f..1f] square template space. */
data class TracingPoint(val x: Float, val y: Float)

/** A multi-stroke faint outline template for a single drawing object. */
data class TracingTemplate(
    val key: String,
    val strokes: List<List<TracingPoint>>
)

/** Result of offline tracing accuracy scoring. */
data class TracingScore(
    val accuracyPercent: Int,
    val coveragePercent: Int,
    val precisionPercent: Int,
    val stars: Int,
    val hasDrawing: Boolean
)

/**
 * Offline guided-tracing template library covering all 40 drawing items
 * in the Pre-Prep to Class 3 Delhi CBSE pack (20 English + 20 Hindi).
 */
object TracingTemplates {

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float): List<TracingPoint> =
        listOf(TracingPoint(x1, y1), TracingPoint(x2, y2))

    private fun poly(vararg coords: Float): List<TracingPoint> {
        val pts = mutableListOf<TracingPoint>()
        var i = 0
        while (i + 1 < coords.size) {
            pts.add(TracingPoint(coords[i], coords[i + 1]))
            i += 2
        }
        return pts
    }

    private fun closedPoly(vararg coords: Float): List<TracingPoint> {
        val pts = poly(*coords).toMutableList()
        if (pts.isNotEmpty()) pts.add(pts.first())
        return pts
    }

    private fun rect(left: Float, top: Float, right: Float, bottom: Float): List<TracingPoint> =
        closedPoly(left, top, right, top, right, bottom, left, bottom)

    private fun ellipse(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        startDeg: Float = 0f,
        sweepDeg: Float = 360f,
        steps: Int = 36
    ): List<TracingPoint> {
        val pts = mutableListOf<TracingPoint>()
        val n = steps.coerceAtLeast(8)
        for (i in 0..n) {
            val deg = startDeg + sweepDeg * (i.toFloat() / n.toFloat())
            val rad = deg * (PI / 180.0)
            pts.add(TracingPoint(cx + rx * cos(rad).toFloat(), cy + ry * sin(rad).toFloat()))
        }
        return pts
    }

    private fun circle(cx: Float, cy: Float, r: Float, steps: Int = 36): List<TracingPoint> =
        ellipse(cx, cy, r, r, 0f, 360f, steps)

    private fun quad(
        x0: Float,
        y0: Float,
        cx: Float,
        cy: Float,
        x1: Float,
        y1: Float,
        steps: Int = 18
    ): List<TracingPoint> {
        val pts = mutableListOf<TracingPoint>()
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val inv = 1f - t
            val x = inv * inv * x0 + 2f * inv * t * cx + t * t * x1
            val y = inv * inv * y0 + 2f * inv * t * cy + t * t * y1
            pts.add(TracingPoint(x, y))
        }
        return pts
    }

    private fun buildHeart(): TracingTemplate = TracingTemplate(
        "heart",
        listOf(
            buildList {
                addAll(quad(0.50f, 0.34f, 0.28f, 0.08f, 0.16f, 0.36f, 16))
                addAll(quad(0.16f, 0.36f, 0.14f, 0.56f, 0.50f, 0.84f, 18))
                addAll(quad(0.50f, 0.84f, 0.86f, 0.56f, 0.84f, 0.36f, 18))
                addAll(quad(0.84f, 0.36f, 0.72f, 0.08f, 0.50f, 0.34f, 16))
            }
        )
    )

    private fun buildStar(): TracingTemplate {
        val cx = 0.50f
        val cy = 0.52f
        val outer = 0.36f
        val inner = 0.15f
        val pts = mutableListOf<TracingPoint>()
        for (i in 0..10) {
            val r = if (i % 2 == 0) outer else inner
            val deg = -90f + i * 36f
            val rad = deg * (PI / 180.0)
            pts.add(TracingPoint(cx + r * cos(rad).toFloat(), cy + r * sin(rad).toFloat()))
        }
        return TracingTemplate("star", listOf(pts))
    }

    private val templates: Map<String, TracingTemplate> = mapOf(
        // 1. Apple
        "apple" to TracingTemplate(
            "apple",
            listOf(
                buildList {
                    addAll(quad(0.50f, 0.30f, 0.22f, 0.22f, 0.20f, 0.52f, 16))
                    addAll(quad(0.20f, 0.52f, 0.20f, 0.84f, 0.50f, 0.82f, 16))
                    addAll(quad(0.50f, 0.82f, 0.80f, 0.84f, 0.80f, 0.52f, 16))
                    addAll(quad(0.80f, 0.52f, 0.78f, 0.22f, 0.50f, 0.30f, 16))
                },
                quad(0.50f, 0.30f, 0.50f, 0.18f, 0.55f, 0.12f, 10),
                buildList {
                    addAll(quad(0.52f, 0.21f, 0.66f, 0.11f, 0.74f, 0.21f, 12))
                    addAll(quad(0.74f, 0.21f, 0.62f, 0.27f, 0.52f, 0.21f, 12))
                }
            )
        ),
        // 2. Boat
        "boat" to TracingTemplate(
            "boat",
            listOf(
                closedPoly(0.14f, 0.60f, 0.86f, 0.60f, 0.72f, 0.80f, 0.28f, 0.80f),
                line(0.50f, 0.60f, 0.50f, 0.18f),
                closedPoly(0.50f, 0.20f, 0.80f, 0.54f, 0.50f, 0.54f),
                closedPoly(0.47f, 0.28f, 0.24f, 0.54f, 0.47f, 0.54f)
            )
        ),
        // 3. Book
        "book" to TracingTemplate(
            "book",
            listOf(
                closedPoly(0.14f, 0.28f, 0.50f, 0.34f, 0.50f, 0.80f, 0.14f, 0.74f),
                closedPoly(0.86f, 0.28f, 0.50f, 0.34f, 0.50f, 0.80f, 0.86f, 0.74f),
                line(0.22f, 0.42f, 0.42f, 0.45f),
                line(0.22f, 0.54f, 0.42f, 0.57f),
                line(0.58f, 0.45f, 0.78f, 0.42f),
                line(0.58f, 0.57f, 0.78f, 0.54f)
            )
        ),
        // 4. Candle
        "candle" to TracingTemplate(
            "candle",
            listOf(
                rect(0.36f, 0.40f, 0.64f, 0.86f),
                line(0.50f, 0.40f, 0.50f, 0.33f),
                buildList {
                    addAll(quad(0.50f, 0.33f, 0.37f, 0.24f, 0.50f, 0.12f, 12))
                    addAll(quad(0.50f, 0.12f, 0.63f, 0.24f, 0.50f, 0.33f, 12))
                },
                line(0.24f, 0.86f, 0.76f, 0.86f)
            )
        ),
        // 5. Carrot
        "carrot" to TracingTemplate(
            "carrot",
            listOf(
                buildList {
                    addAll(quad(0.34f, 0.34f, 0.50f, 0.26f, 0.66f, 0.34f, 12))
                    addAll(poly(0.66f, 0.34f, 0.50f, 0.88f, 0.34f, 0.34f))
                },
                quad(0.50f, 0.28f, 0.38f, 0.14f, 0.30f, 0.18f, 10),
                line(0.50f, 0.28f, 0.50f, 0.12f),
                quad(0.50f, 0.28f, 0.62f, 0.14f, 0.70f, 0.18f, 10),
                line(0.41f, 0.48f, 0.52f, 0.48f),
                line(0.46f, 0.62f, 0.56f, 0.62f)
            )
        ),
        // 6. Cat
        "cat" to TracingTemplate(
            "cat",
            listOf(
                circle(0.50f, 0.56f, 0.27f, 36),
                poly(0.28f, 0.40f, 0.26f, 0.18f, 0.42f, 0.31f),
                poly(0.72f, 0.40f, 0.74f, 0.18f, 0.58f, 0.31f),
                circle(0.40f, 0.51f, 0.03f, 10),
                circle(0.60f, 0.51f, 0.03f, 10),
                closedPoly(0.46f, 0.59f, 0.54f, 0.59f, 0.50f, 0.64f),
                line(0.16f, 0.58f, 0.35f, 0.60f),
                line(0.18f, 0.66f, 0.35f, 0.64f),
                line(0.84f, 0.58f, 0.65f, 0.60f),
                line(0.82f, 0.66f, 0.65f, 0.64f)
            )
        ),
        // 7. Cloud
        "cloud" to TracingTemplate(
            "cloud",
            listOf(
                buildList {
                    addAll(line(0.24f, 0.70f, 0.76f, 0.70f))
                    addAll(ellipse(0.74f, 0.56f, 0.14f, 0.14f, 90f, -190f, 14))
                    addAll(ellipse(0.54f, 0.42f, 0.19f, 0.18f, 15f, -180f, 16))
                    addAll(ellipse(0.30f, 0.54f, 0.15f, 0.16f, -35f, -195f, 14))
                }
            )
        ),
        // 8. Cup
        "cup" to TracingTemplate(
            "cup",
            listOf(
                closedPoly(0.24f, 0.36f, 0.68f, 0.36f, 0.62f, 0.76f, 0.30f, 0.76f),
                ellipse(0.66f, 0.53f, 0.14f, 0.13f, -80f, 175f, 16),
                line(0.16f, 0.80f, 0.78f, 0.80f),
                quad(0.36f, 0.28f, 0.32f, 0.20f, 0.38f, 0.14f, 10),
                quad(0.52f, 0.28f, 0.48f, 0.20f, 0.54f, 0.14f, 10)
            )
        ),
        // 9. Gift Box
        "gift box" to TracingTemplate(
            "gift box",
            listOf(
                rect(0.22f, 0.40f, 0.78f, 0.84f),
                rect(0.18f, 0.30f, 0.82f, 0.40f),
                line(0.50f, 0.30f, 0.50f, 0.84f),
                ellipse(0.39f, 0.23f, 0.11f, 0.08f, 0f, 360f, 18),
                ellipse(0.61f, 0.23f, 0.11f, 0.08f, 0f, 360f, 18)
            )
        ),
        // 10. Happy Face
        "happy face" to TracingTemplate(
            "happy face",
            listOf(
                circle(0.50f, 0.50f, 0.34f, 40),
                circle(0.37f, 0.42f, 0.045f, 12),
                circle(0.63f, 0.42f, 0.045f, 12),
                ellipse(0.50f, 0.54f, 0.18f, 0.14f, 18f, 144f, 20)
            )
        ),
        // 11. Hat
        "hat" to TracingTemplate(
            "hat",
            listOf(
                ellipse(0.50f, 0.68f, 0.36f, 0.10f, 0f, 360f, 32),
                closedPoly(0.28f, 0.66f, 0.32f, 0.24f, 0.68f, 0.24f, 0.72f, 0.66f),
                line(0.30f, 0.56f, 0.70f, 0.56f)
            )
        ),
        // 12. Heart
        "heart" to buildHeart(),
        // 13. House
        "house" to TracingTemplate(
            "house",
            listOf(
                closedPoly(0.50f, 0.16f, 0.16f, 0.46f, 0.84f, 0.46f),
                rect(0.24f, 0.46f, 0.76f, 0.84f),
                rect(0.43f, 0.60f, 0.57f, 0.84f),
                rect(0.30f, 0.54f, 0.39f, 0.63f),
                rect(0.61f, 0.54f, 0.70f, 0.63f)
            )
        ),
        // 14. Lamp (Diya)
        "lamp" to TracingTemplate(
            "lamp",
            listOf(
                buildList {
                    addAll(quad(0.18f, 0.58f, 0.50f, 0.48f, 0.82f, 0.58f, 18))
                    addAll(quad(0.82f, 0.58f, 0.68f, 0.82f, 0.50f, 0.82f, 14))
                    addAll(quad(0.50f, 0.82f, 0.32f, 0.82f, 0.18f, 0.58f, 14))
                },
                buildList {
                    addAll(quad(0.50f, 0.48f, 0.36f, 0.34f, 0.50f, 0.16f, 14))
                    addAll(quad(0.50f, 0.16f, 0.64f, 0.34f, 0.50f, 0.48f, 14))
                }
            )
        ),
        // 15. Leaf
        "leaf" to TracingTemplate(
            "leaf",
            listOf(
                buildList {
                    addAll(quad(0.22f, 0.76f, 0.20f, 0.28f, 0.78f, 0.20f, 18))
                    addAll(quad(0.78f, 0.20f, 0.76f, 0.72f, 0.22f, 0.76f, 18))
                },
                line(0.18f, 0.82f, 0.72f, 0.26f),
                line(0.38f, 0.62f, 0.35f, 0.44f),
                line(0.52f, 0.48f, 0.50f, 0.32f),
                line(0.40f, 0.60f, 0.58f, 0.62f)
            )
        ),
        // 16. Mango
        "mango" to TracingTemplate(
            "mango",
            listOf(
                buildList {
                    addAll(quad(0.56f, 0.22f, 0.24f, 0.22f, 0.24f, 0.56f, 16))
                    addAll(quad(0.24f, 0.56f, 0.24f, 0.84f, 0.48f, 0.84f, 16))
                    addAll(quad(0.48f, 0.84f, 0.74f, 0.82f, 0.76f, 0.50f, 16))
                    addAll(quad(0.76f, 0.50f, 0.78f, 0.26f, 0.56f, 0.22f, 14))
                },
                line(0.56f, 0.22f, 0.58f, 0.12f),
                buildList {
                    addAll(quad(0.58f, 0.18f, 0.72f, 0.10f, 0.80f, 0.20f, 10))
                    addAll(quad(0.80f, 0.20f, 0.68f, 0.25f, 0.58f, 0.18f, 10))
                }
            )
        ),
        // 17. Rainbow
        "rainbow" to TracingTemplate(
            "rainbow",
            listOf(
                ellipse(0.50f, 0.76f, 0.36f, 0.36f, 180f, 180f, 28),
                ellipse(0.50f, 0.76f, 0.27f, 0.27f, 180f, 180f, 24),
                ellipse(0.50f, 0.76f, 0.18f, 0.18f, 180f, 180f, 20),
                line(0.14f, 0.76f, 0.32f, 0.76f),
                line(0.68f, 0.76f, 0.86f, 0.76f)
            )
        ),
        // 18. Star
        "star" to buildStar(),
        // 19. Tree
        "tree" to TracingTemplate(
            "tree",
            listOf(
                rect(0.42f, 0.56f, 0.58f, 0.86f),
                circle(0.50f, 0.34f, 0.19f, 22),
                circle(0.35f, 0.44f, 0.15f, 18),
                circle(0.65f, 0.44f, 0.15f, 18)
            )
        ),
        // 20. Umbrella
        "umbrella" to TracingTemplate(
            "umbrella",
            listOf(
                ellipse(0.50f, 0.50f, 0.34f, 0.28f, 180f, 180f, 28),
                line(0.16f, 0.50f, 0.84f, 0.50f),
                poly(0.50f, 0.50f, 0.50f, 0.78f),
                ellipse(0.43f, 0.78f, 0.07f, 0.07f, 0f, 180f, 12),
                line(0.50f, 0.22f, 0.50f, 0.16f)
            )
        ),
        // 21. Ball
        "ball" to TracingTemplate(
            "ball",
            listOf(
                circle(0.50f, 0.50f, 0.34f, 40),
                ellipse(0.50f, 0.50f, 0.34f, 0.11f, 0f, 180f, 18),
                ellipse(0.50f, 0.50f, 0.13f, 0.34f, -90f, 180f, 18),
                circle(0.50f, 0.50f, 0.11f, 16)
            )
        ),
        // 22. Balloon
        "balloon" to TracingTemplate(
            "balloon",
            listOf(
                ellipse(0.50f, 0.38f, 0.24f, 0.27f, 0f, 360f, 36),
                closedPoly(0.46f, 0.65f, 0.54f, 0.65f, 0.50f, 0.70f),
                quad(0.50f, 0.70f, 0.42f, 0.80f, 0.54f, 0.88f, 16)
            )
        ),
        // 23. Banana
        "banana" to TracingTemplate(
            "banana",
            listOf(
                buildList {
                    addAll(quad(0.24f, 0.66f, 0.62f, 0.78f, 0.78f, 0.24f, 20))
                    addAll(quad(0.78f, 0.24f, 0.62f, 0.62f, 0.24f, 0.66f, 20))
                },
                line(0.78f, 0.24f, 0.82f, 0.16f)
            )
        ),
        // 24. Bird
        "bird" to TracingTemplate(
            "bird",
            listOf(
                ellipse(0.48f, 0.56f, 0.25f, 0.18f, 0f, 360f, 32),
                circle(0.68f, 0.40f, 0.13f, 22),
                poly(0.80f, 0.38f, 0.90f, 0.42f, 0.80f, 0.46f),
                poly(0.24f, 0.54f, 0.12f, 0.44f, 0.16f, 0.62f, 0.26f, 0.62f),
                quad(0.38f, 0.54f, 0.52f, 0.40f, 0.60f, 0.56f, 14),
                line(0.44f, 0.73f, 0.44f, 0.84f),
                line(0.56f, 0.73f, 0.56f, 0.84f)
            )
        ),
        // 25. Butterfly
        "butterfly" to TracingTemplate(
            "butterfly",
            listOf(
                ellipse(0.50f, 0.52f, 0.055f, 0.26f, 0f, 360f, 20),
                ellipse(0.30f, 0.38f, 0.17f, 0.14f, 0f, 360f, 24),
                ellipse(0.70f, 0.38f, 0.17f, 0.14f, 0f, 360f, 24),
                ellipse(0.32f, 0.64f, 0.14f, 0.12f, 0f, 360f, 22),
                ellipse(0.68f, 0.64f, 0.14f, 0.12f, 0f, 360f, 22),
                quad(0.48f, 0.27f, 0.42f, 0.16f, 0.36f, 0.14f, 10),
                quad(0.52f, 0.27f, 0.58f, 0.16f, 0.64f, 0.14f, 10)
            )
        ),
        // 26. Car
        "car" to TracingTemplate(
            "car",
            listOf(
                closedPoly(
                    0.14f, 0.66f, 0.14f, 0.48f, 0.28f, 0.46f, 0.38f, 0.30f,
                    0.66f, 0.30f, 0.76f, 0.46f, 0.86f, 0.48f, 0.86f, 0.66f
                ),
                circle(0.30f, 0.68f, 0.10f, 20),
                circle(0.70f, 0.68f, 0.10f, 20),
                line(0.32f, 0.46f, 0.72f, 0.46f),
                line(0.52f, 0.30f, 0.52f, 0.46f)
            )
        ),
        // 27. Clock
        "clock" to TracingTemplate(
            "clock",
            listOf(
                circle(0.50f, 0.50f, 0.34f, 40),
                circle(0.50f, 0.50f, 0.03f, 10),
                line(0.50f, 0.50f, 0.50f, 0.28f),
                line(0.50f, 0.50f, 0.68f, 0.50f),
                line(0.50f, 0.16f, 0.50f, 0.22f),
                line(0.50f, 0.78f, 0.50f, 0.84f),
                line(0.16f, 0.50f, 0.22f, 0.50f),
                line(0.78f, 0.50f, 0.84f, 0.50f)
            )
        ),
        // 28. Crown
        "crown" to TracingTemplate(
            "crown",
            listOf(
                closedPoly(
                    0.16f, 0.72f, 0.16f, 0.32f, 0.34f, 0.52f, 0.50f, 0.22f,
                    0.66f, 0.52f, 0.84f, 0.32f, 0.84f, 0.72f
                ),
                line(0.16f, 0.62f, 0.84f, 0.62f)
            )
        ),
        // 29. Fish
        "fish" to TracingTemplate(
            "fish",
            listOf(
                ellipse(0.46f, 0.50f, 0.28f, 0.18f, 0f, 360f, 34),
                closedPoly(0.72f, 0.50f, 0.88f, 0.34f, 0.88f, 0.66f),
                circle(0.32f, 0.45f, 0.035f, 10),
                ellipse(0.46f, 0.50f, 0.08f, 0.15f, -70f, 140f, 12)
            )
        ),
        // 30. Flower
        "flower" to TracingTemplate(
            "flower",
            listOf(
                circle(0.50f, 0.38f, 0.09f, 20),
                circle(0.50f, 0.22f, 0.09f, 18),
                circle(0.65f, 0.33f, 0.09f, 18),
                circle(0.60f, 0.50f, 0.09f, 18),
                circle(0.40f, 0.50f, 0.09f, 18),
                circle(0.35f, 0.33f, 0.09f, 18),
                line(0.50f, 0.56f, 0.50f, 0.86f),
                buildList {
                    addAll(quad(0.50f, 0.72f, 0.66f, 0.64f, 0.70f, 0.76f, 10))
                    addAll(quad(0.70f, 0.76f, 0.58f, 0.80f, 0.50f, 0.72f, 10))
                }
            )
        ),
        // 31. Ice Cream
        "ice cream" to TracingTemplate(
            "ice cream",
            listOf(
                closedPoly(0.34f, 0.48f, 0.66f, 0.48f, 0.50f, 0.88f),
                ellipse(0.50f, 0.40f, 0.20f, 0.19f, 165f, 210f, 24),
                circle(0.50f, 0.20f, 0.06f, 14)
            )
        ),
        // 32. Kite
        "kite" to TracingTemplate(
            "kite",
            listOf(
                closedPoly(0.50f, 0.14f, 0.76f, 0.44f, 0.50f, 0.72f, 0.24f, 0.44f),
                line(0.50f, 0.14f, 0.50f, 0.72f),
                line(0.24f, 0.44f, 0.76f, 0.44f),
                quad(0.50f, 0.72f, 0.40f, 0.82f, 0.56f, 0.88f, 14)
            )
        ),
        // 33. Ladder
        "ladder" to TracingTemplate(
            "ladder",
            listOf(
                line(0.34f, 0.14f, 0.34f, 0.86f),
                line(0.66f, 0.14f, 0.66f, 0.86f),
                line(0.34f, 0.26f, 0.66f, 0.26f),
                line(0.34f, 0.42f, 0.66f, 0.42f),
                line(0.34f, 0.58f, 0.66f, 0.58f),
                line(0.34f, 0.74f, 0.66f, 0.74f)
            )
        ),
        // 34. Moon
        "moon" to TracingTemplate(
            "moon",
            listOf(
                buildList {
                    addAll(ellipse(0.50f, 0.50f, 0.32f, 0.32f, -60f, -240f, 28))
                    addAll(ellipse(0.62f, 0.50f, 0.26f, 0.28f, 120f, -240f, 24))
                }
            )
        ),
        // 35. Orange
        "orange" to TracingTemplate(
            "orange",
            listOf(
                circle(0.50f, 0.54f, 0.30f, 38),
                line(0.50f, 0.24f, 0.50f, 0.15f),
                buildList {
                    addAll(quad(0.50f, 0.20f, 0.64f, 0.12f, 0.72f, 0.22f, 10))
                    addAll(quad(0.72f, 0.22f, 0.60f, 0.27f, 0.50f, 0.20f, 10))
                }
            )
        ),
        // 36. Pencil
        "pencil" to TracingTemplate(
            "pencil",
            listOf(
                closedPoly(0.24f, 0.68f, 0.66f, 0.26f, 0.78f, 0.38f, 0.36f, 0.80f),
                closedPoly(0.24f, 0.68f, 0.36f, 0.80f, 0.18f, 0.84f),
                line(0.60f, 0.32f, 0.72f, 0.44f),
                line(0.30f, 0.74f, 0.66f, 0.38f)
            )
        ),
        // 37. Rocket
        "rocket" to TracingTemplate(
            "rocket",
            listOf(
                buildList {
                    addAll(poly(0.38f, 0.72f, 0.38f, 0.36f))
                    addAll(quad(0.38f, 0.36f, 0.50f, 0.10f, 0.62f, 0.36f, 16))
                    addAll(poly(0.62f, 0.36f, 0.62f, 0.72f, 0.38f, 0.72f))
                },
                closedPoly(0.38f, 0.56f, 0.24f, 0.74f, 0.38f, 0.70f),
                closedPoly(0.62f, 0.56f, 0.76f, 0.74f, 0.62f, 0.70f),
                circle(0.50f, 0.46f, 0.065f, 16),
                poly(0.42f, 0.72f, 0.50f, 0.88f, 0.58f, 0.72f)
            )
        ),
        // 38. School Bus
        "school bus" to TracingTemplate(
            "school bus",
            listOf(
                rect(0.14f, 0.34f, 0.86f, 0.68f),
                circle(0.30f, 0.70f, 0.09f, 18),
                circle(0.70f, 0.70f, 0.09f, 18),
                rect(0.20f, 0.40f, 0.33f, 0.52f),
                rect(0.39f, 0.40f, 0.52f, 0.52f),
                rect(0.58f, 0.40f, 0.71f, 0.52f),
                rect(0.75f, 0.40f, 0.82f, 0.60f)
            )
        ),
        // 39. Sun
        "sun" to TracingTemplate(
            "sun",
            listOf(
                circle(0.50f, 0.50f, 0.20f, 32),
                line(0.50f, 0.14f, 0.50f, 0.24f),
                line(0.50f, 0.76f, 0.50f, 0.86f),
                line(0.14f, 0.50f, 0.24f, 0.50f),
                line(0.76f, 0.50f, 0.86f, 0.50f),
                line(0.24f, 0.24f, 0.31f, 0.31f),
                line(0.69f, 0.69f, 0.76f, 0.76f),
                line(0.76f, 0.24f, 0.69f, 0.31f),
                line(0.31f, 0.69f, 0.24f, 0.76f)
            )
        ),
        // 40. Water Glass
        "water glass" to TracingTemplate(
            "water glass",
            listOf(
                closedPoly(0.28f, 0.20f, 0.72f, 0.20f, 0.64f, 0.84f, 0.36f, 0.84f),
                line(0.32f, 0.46f, 0.68f, 0.46f)
            )
        )
    )

    val allKeys: Set<String> get() = templates.keys

    fun forAnswer(answer: String): TracingTemplate {
        val norm = answer.trim().lowercase()
        return templates[norm]
            ?: templates.entries.firstOrNull { norm.contains(it.key) || it.key.contains(norm) }?.value
            ?: templates["star"]!!
    }
}

/**
 * Pure-Kotlin offline tracing scorer.
 * Compares the child's strokes against the faint outline using both:
 *  - Coverage: how much of the outline was traced within a kid-friendly tolerance.
 *  - Precision: how closely strokes stay near the outline (prevents full-screen scribbling).
 *
 * Star thresholds:
 *  - >= 90% -> 5 stars
 *  - >= 75% -> 4 stars
 *  - >= 55% -> 3 stars
 *  - >= 35% -> 2 stars
 *  - < 35% (with drawing) -> 1 star
 */
object TracingScorer {

    fun starsForAccuracy(accuracyPercent: Int, hasDrawing: Boolean): Int {
        if (!hasDrawing) return 0
        return when {
            accuracyPercent >= 90 -> 5
            accuracyPercent >= 75 -> 4
            accuracyPercent >= 55 -> 3
            accuracyPercent >= 35 -> 2
            else -> 1
        }
    }

    /** Maps a normalized [0..1] template point into canvas pixel space preserving aspect ratio. */
    fun toCanvasCoords(
        point: TracingPoint,
        canvasWidth: Float,
        canvasHeight: Float,
        paddingFraction: Float = 0.08f
    ): Pair<Float, Float> {
        val side = min(canvasWidth, canvasHeight) * (1f - 2f * paddingFraction)
        val offsetX = (canvasWidth - side) * 0.5f
        val offsetY = (canvasHeight - side) * 0.5f
        return (offsetX + point.x * side) to (offsetY + point.y * side)
    }

    /** Uniformly resamples a polyline at fixed pixel spacing so fast swipes are scored fairly. */
    fun resamplePolyline(
        points: List<Pair<Float, Float>>,
        stepPx: Float
    ): List<Pair<Float, Float>> {
        if (points.isEmpty()) return emptyList()
        if (points.size == 1 || stepPx <= 0.1f) return points
        val out = mutableListOf<Pair<Float, Float>>()
        out.add(points.first())
        for (i in 1 until points.size) {
            val (x0, y0) = points[i - 1]
            val (x1, y1) = points[i]
            val segLen = hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat()
            if (segLen < 0.5f) continue
            val steps = (segLen / stepPx).toInt().coerceAtLeast(1)
            for (s in 1..steps) {
                val t = s.toFloat() / steps.toFloat()
                out.add((x0 + (x1 - x0) * t) to (y0 + (y1 - y0) * t))
            }
        }
        return out
    }

    fun score(
        template: TracingTemplate,
        userStrokes: List<List<Pair<Float, Float>>>,
        canvasWidth: Float,
        canvasHeight: Float
    ): TracingScore {
        if (canvasWidth <= 1f || canvasHeight <= 1f) {
            return TracingScore(0, 0, 0, 0, hasDrawing = false)
        }
        val minDim = min(canvasWidth, canvasHeight)
        val sampleStep = (minDim * 0.022f).coerceAtLeast(3f)
        val coverageTol = minDim * 0.068f
        val precisionTol = minDim * 0.078f

        val guidePts = mutableListOf<Pair<Float, Float>>()
        template.strokes.forEach { stroke ->
            val mapped = stroke.map { toCanvasCoords(it, canvasWidth, canvasHeight) }
            guidePts.addAll(resamplePolyline(mapped, sampleStep))
        }
        if (guidePts.isEmpty()) {
            return TracingScore(0, 0, 0, 0, hasDrawing = false)
        }

        val userPts = mutableListOf<Pair<Float, Float>>()
        var meaningfulStrokes = 0
        userStrokes.forEach { stroke ->
            if (stroke.size >= 2) {
                val len = stroke.zipWithNext().sumOf { (a, b) ->
                    hypot((b.first - a.first).toDouble(), (b.second - a.second).toDouble())
                }
                if (len >= minDim * 0.015) meaningfulStrokes++
            }
            userPts.addAll(resamplePolyline(stroke, sampleStep))
        }
        if (userPts.isEmpty()) {
            return TracingScore(0, 0, 0, 0, hasDrawing = false)
        }

        fun smoothScore(dist: Float, tol: Float): Double {
            if (dist >= tol) return 0.0
            val core = tol * 0.55f
            if (dist <= core) return 1.0
            return ((tol - dist) / (tol - core)).toDouble().coerceIn(0.0, 1.0)
        }

        var coverageSum = 0.0
        for ((gx, gy) in guidePts) {
            var best = 0.0
            for ((ux, uy) in userPts) {
                val d = hypot((gx - ux).toDouble(), (gy - uy).toDouble()).toFloat()
                if (d < coverageTol) {
                    val s = smoothScore(d, coverageTol)
                    if (s > best) best = s
                    if (best >= 1.0) break
                }
            }
            coverageSum += best
        }

        var precisionSum = 0.0
        for ((ux, uy) in userPts) {
            var best = 0.0
            for ((gx, gy) in guidePts) {
                val d = hypot((gx - ux).toDouble(), (gy - uy).toDouble()).toFloat()
                if (d < precisionTol) {
                    val s = smoothScore(d, precisionTol)
                    if (s > best) best = s
                    if (best >= 1.0) break
                }
            }
            precisionSum += best
        }

        val coverageRatio = (coverageSum / guidePts.size.toDouble()).coerceIn(0.0, 1.0)
        val precisionRatio = (precisionSum / userPts.size.toDouble()).coerceIn(0.0, 1.0)

        val coveragePct = (coverageRatio * 100.0).roundToInt().coerceIn(0, 100)
        val precisionPct = (precisionRatio * 100.0).roundToInt().coerceIn(0, 100)

        // Blend harmonic F1 (punishes single-line or scribble imbalance) with weighted coverage/precision
        val f1 = if (coverageRatio + precisionRatio > 0.0) {
            (2.0 * coverageRatio * precisionRatio) / (coverageRatio + precisionRatio)
        } else 0.0
        var blended = (f1 * 0.55) + ((coverageRatio * 0.60 + precisionRatio * 0.40) * 0.45)

        // Tiny accidental tap on top of a line should not earn inflated stars
        if (meaningfulStrokes == 0 || coverageRatio < 0.07) {
            blended = blended.coerceAtMost(0.28)
        }

        val combinedPct = (blended * 100.0).roundToInt().coerceIn(0, 100)
        val stars = starsForAccuracy(combinedPct, hasDrawing = true)
        return TracingScore(
            accuracyPercent = combinedPct,
            coveragePercent = coveragePct,
            precisionPercent = precisionPct,
            stars = stars,
            hasDrawing = true
        )
    }

    /** Utility for testing / generating an ideal stroke from the template. */
    fun idealStrokes(template: TracingTemplate, canvasWidth: Float, canvasHeight: Float): List<List<Pair<Float, Float>>> {
        val minDim = min(canvasWidth, canvasHeight)
        val step = (minDim * 0.02f).coerceAtLeast(2f)
        return template.strokes.map { s ->
            resamplePolyline(s.map { toCanvasCoords(it, canvasWidth, canvasHeight) }, step)
        }
    }

    /** Distance helper kept public for clarity if callers want nearest distance. */
    fun distance(a: Pair<Float, Float>, b: Pair<Float, Float>): Float {
        val dx = a.first - b.first
        val dy = a.second - b.second
        return sqrt(dx * dx + dy * dy)
    }
}
