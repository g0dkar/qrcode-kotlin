package qrcode.shape

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import qrcode.QRCode
import qrcode.color.Colors
import qrcode.color.DefaultColorFunction
import qrcode.internals.QRCodeRegion
import qrcode.internals.QRCodeSquare
import qrcode.internals.QRCodeSquareInfo
import qrcode.internals.QRCodeSquareType.POSITION_PROBE
import qrcode.render.QRCodeGraphics

private data class Rect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val color: Int,
)

private class RecordingShapeFunction(
    squareSize: Int,
    innerSpace: Int = 0,
) : DefaultShapeFunction(squareSize, innerSpace) {
    val rects = mutableListOf<Rect>()

    override fun fillRect(x: Int, y: Int, width: Int, height: Int, color: Int, canvas: QRCodeGraphics) {
        rects += Rect(x, y, width, height, color)
    }
}

class DefaultShapeFunctionTest : FunSpec(
    {
        val qrCode = QRCode("1234567890", squareSize = 8)
        val colorFn = DefaultColorFunction(Colors.BLACK, Colors.WHITE)

        fun darkSquare() = QRCodeSquare(dark = true, row = 0, col = 0, moduleSize = 21)

        fun lightSquare() = QRCodeSquare(dark = false, row = 1, col = 1, moduleSize = 21)

        context("renderSquare") {
            test("draws a dark square with the foreground color, inset by innerSpacing") {
                val underTest = RecordingShapeFunction(squareSize = 10, innerSpace = 1)

                underTest.renderSquare(100, 200, colorFn, darkSquare(), qrCode.graphics, qrCode)

                underTest.rects shouldContainExactly listOf(Rect(101, 201, 8, 8, Colors.BLACK))
            }

            test("draws a light square with the background color") {
                val underTest = RecordingShapeFunction(squareSize = 10, innerSpace = 0)

                underTest.renderSquare(0, 0, colorFn, lightSquare(), qrCode.graphics, qrCode)

                underTest.rects shouldContainExactly listOf(Rect(0, 0, 10, 10, Colors.WHITE))
            }

            test("innerSpace larger than half the square size is coerced") {
                val underTest = RecordingShapeFunction(squareSize = 10, innerSpace = 100)

                underTest.renderSquare(0, 0, colorFn, darkSquare(), qrCode.graphics, qrCode)

                underTest.rects shouldContainExactly listOf(Rect(5, 5, 0, 0, Colors.BLACK))
            }

            test("negative innerSpace is coerced to a full square") {
                val underTest = RecordingShapeFunction(squareSize = 10, innerSpace = -5)

                underTest.renderSquare(0, 0, colorFn, darkSquare(), qrCode.graphics, qrCode)

                underTest.rects shouldContainExactly listOf(Rect(0, 0, 10, 10, Colors.BLACK))
            }
        }

        context("resize") {
            test("scales squareSize and innerSpacing proportionally") {
                val underTest = RecordingShapeFunction(squareSize = 8, innerSpace = 1)

                underTest.resize(16)

                underTest.squareSize shouldBe 16
                underTest.renderSquare(0, 0, colorFn, darkSquare(), qrCode.graphics, qrCode)
                underTest.rects shouldContainExactly listOf(Rect(2, 2, 12, 12, Colors.BLACK))
            }

            test("keeps innerSpacing non-negative when shrinking") {
                val underTest = RecordingShapeFunction(squareSize = 8, innerSpace = 1)

                underTest.resize(2)

                underTest.squareSize shouldBe 2
                underTest.renderSquare(0, 0, colorFn, darkSquare(), qrCode.graphics, qrCode)
                underTest.rects shouldContainExactly listOf(Rect(0, 0, 2, 2, Colors.BLACK))
            }
        }

        context("renderControlSquare") {
            test("position probes draw a background, an outline and an inner square") {
                val underTest = RecordingShapeFunction(squareSize = 10, innerSpace = 1)
                val probe = QRCodeSquare(
                    dark = false,
                    row = 0,
                    col = 0,
                    moduleSize = 21,
                    squareInfo = QRCodeSquareInfo(POSITION_PROBE, QRCodeRegion.UNKNOWN),
                    rowSize = 7,
                    colSize = 7,
                )

                underTest.renderControlSquare(0, 0, colorFn, probe, qrCode.graphics, qrCode)

                // The background is painted directly on the canvas; the outline goes through
                // drawRect(); only the inner 3x3-module square goes through fillRect():
                // starts at (squareSize*2, squareSize*2) = (20, 20) and is 7*10 - 4*10 = 30 wide.
                underTest.rects shouldContainExactly listOf(Rect(20, 20, 30, 30, Colors.BLACK))
            }

            test("other control squares draw a 5x5 pattern of small squares") {
                val underTest = RecordingShapeFunction(squareSize = 10, innerSpace = 0)
                val adjust = QRCodeSquare(
                    dark = false,
                    row = 0,
                    col = 0,
                    moduleSize = 21,
                    squareInfo = QRCodeSquareInfo(
                        qrcode.internals.QRCodeSquareType.POSITION_ADJUST,
                        QRCodeRegion.UNKNOWN,
                    ),
                    rowSize = 5,
                    colSize = 5,
                )

                underTest.renderControlSquare(0, 0, colorFn, adjust, qrCode.graphics, qrCode)

                // 5 rows: 5 + 2 + 3 + 2 + 5 squares (lines with skip 1, 4, 2, 4, 1)
                underTest.rects.size shouldBe 17
                underTest.rects.first() shouldBe Rect(0, 0, 10, 10, Colors.BLACK)
                underTest.rects.last() shouldBe Rect(40, 40, 10, 10, Colors.BLACK)
            }
        }
    },
)
