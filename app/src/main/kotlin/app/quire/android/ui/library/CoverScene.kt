package app.quire.android.ui.library

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

/**
 * The seven small scenes a drawn cover can carry.
 *
 * Seven scenes over six colours is forty-two covers, so two books side by side are
 * rarely alike, and one book is always the same book: the choice comes from its id,
 * exactly as its colour does. Everything sits in the lower half, because the upper
 * half belongs to the title.
 */
enum class CoverScene {
    SUN, ARCHES, WAVES, WINDOW, MOON, SHEETS, HILLS;

    companion object {
        fun of(bookId: String): CoverScene {
            val unsigned = bookId.hashCode().toLong() and 0xFFFFFFFFL
            // Divided by the number of colours first. Taking both remainders from the
            // same number would tie them together and cost most of the forty-two.
            return entries[((unsigned / CoverGradient.size) % entries.size).toInt()]
        }
    }
}

/** Draws [scene] behind the content, in the cover's own proportions. */
fun Modifier.coverScene(scene: CoverScene, accent: Color, strength: Float = 1f): Modifier =
    drawBehind { drawScene(scene, accent, strength) }

/**
 * One scene, on a grid 68 units wide and 100 high.
 *
 * Anchored to the foot and scaled by width alone, so the sun is round on a share card
 * that is much taller than a cover.
 */
fun DrawScope.drawScene(scene: CoverScene, accent: Color, strength: Float = 1f) {
    val k = size.width / GRID_WIDTH
    val top = size.height / k - GRID_HEIGHT
    scale(k, pivot = Offset.Zero) {
        fun ink(alpha: Float) = accent.copy(alpha = alpha * strength)
        fun white(alpha: Float) = Color.White.copy(alpha = alpha * strength)
        fun path(build: Path.() -> Unit) = Path().apply(build).apply { translate(Offset(0f, top)) }

        when (scene) {
            CoverScene.SUN -> {
                drawCircle(ink(1f), 12f, Offset(47f, top + 60f))
                drawPath(path {
                    moveTo(0f, 80f); cubicTo(18f, 66f, 36f, 72f, 68f, 62f)
                    lineTo(68f, 100f); lineTo(0f, 100f); close()
                }, white(0.18f))
                drawPath(path {
                    moveTo(0f, 91f); cubicTo(22f, 78f, 46f, 90f, 68f, 80f)
                    lineTo(68f, 100f); lineTo(0f, 100f); close()
                }, ink(0.55f))
            }

            CoverScene.ARCHES -> listOf(42f to 0.30f, 32f to 0.50f, 22f to 0.75f, 12f to 1f)
                .forEach { (radius, alpha) ->
                    drawArc(
                        color = ink(alpha), startAngle = 180f, sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(34f - radius, top + 100f - radius),
                        size = Size(radius * 2, radius * 2), style = Stroke(5f),
                    )
                }

            CoverScene.WAVES -> {
                drawCircle(ink(1f), 6f, Offset(50f, top + 58f))
                listOf(70f to 0.95f, 78f to 0.70f, 86f to 0.50f, 94f to 0.35f)
                    .forEach { (y, alpha) ->
                        drawPath(
                            path {
                                moveTo(0f, y - 2f)
                                cubicTo(9f, y - 7f, 20f, y - 7f, 30f, y)
                                cubicTo(41f, y + 7f, 55f, y + 7f, 68f, y + 1f)
                            },
                            ink(alpha), style = Stroke(2.4f),
                        )
                    }
            }

            CoverScene.WINDOW -> listOf(
                Triple(0, 0, 1f), Triple(1, 0, 0.55f), Triple(0, 1, 0.40f),
                Triple(1, 1, 1f), Triple(0, 2, 0.70f), Triple(1, 2, 0.30f),
            ).forEach { (column, line, alpha) ->
                drawRoundRect(
                    ink(alpha),
                    topLeft = Offset(13f + column * 22f, top + 56f + line * 14.5f),
                    size = Size(20f, 12.5f), cornerRadius = CornerRadius(2f),
                )
            }

            CoverScene.MOON -> {
                drawPath(path {
                    moveTo(50f, 50f)
                    cubicTo(37f, 52f, 31f, 66f, 38f, 76f)
                    cubicTo(43f, 83f, 54f, 83f, 60f, 74f)
                    cubicTo(47f, 74f, 40f, 61f, 50f, 50f)
                    close()
                }, ink(1f))
                listOf(
                    Triple(14f, 58f, 1.6f), Triple(22f, 72f, 1.1f), Triple(12f, 86f, 1.3f),
                    Triple(54f, 92f, 1.4f), Triple(34f, 94f, 1f),
                ).forEach { (x, y, r) -> drawCircle(ink(0.9f), r, Offset(x, top + y)) }
            }

            CoverScene.SHEETS -> listOf(94f to 0.35f, 85f to 0.50f, 76f to 0.70f, 67f to 1f)
                .forEachIndexed { i, (y, alpha) ->
                    drawPath(
                        path {
                            moveTo(8f + i * 2, y - 5f)
                            quadraticTo(22f + i, y - 13f, 34f, y)
                            quadraticTo(46f - i, y - 13f, 60f - i * 2, y - 5f)
                        },
                        ink(alpha), style = Stroke(3f, cap = StrokeCap.Round),
                    )
                }

            CoverScene.HILLS -> {
                drawPath(path {
                    moveTo(0f, 74f); cubicTo(16f, 56f, 30f, 58f, 44f, 74f)
                    cubicTo(52f, 82f, 62f, 70f, 68f, 66f)
                    lineTo(68f, 100f); lineTo(0f, 100f); close()
                }, ink(0.35f))
                drawPath(path {
                    moveTo(0f, 86f); cubicTo(20f, 70f, 40f, 76f, 68f, 84f)
                    lineTo(68f, 100f); lineTo(0f, 100f); close()
                }, ink(0.70f))
                drawCircle(ink(1f), 5f, Offset(52f, top + 54f))
            }
        }
    }
}

private const val GRID_WIDTH = 68f
private const val GRID_HEIGHT = 100f
