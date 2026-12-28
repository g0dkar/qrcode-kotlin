package qrcode

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import qrcode.color.Colors
import qrcode.color.DefaultColorFunction
import qrcode.internals.QRCodeSquare
import qrcode.internals.QRCodeSquareType.POSITION_ADJUST
import qrcode.internals.QRCodeSquareType.POSITION_PROBE
import qrcode.raw.ErrorCorrectionLevel
import qrcode.raw.MaskPattern
import java.awt.image.BufferedImage

/**
 * Pixel-exactness tests: verify that the rendered raster of a QR Code is a faithful, pixel-perfect
 * representation of the encoded module matrix.
 *
 * While [ZXingRoundTripTest] validates correctness indirectly (by decoding the rendered image back
 * with an independent decoder), these tests assert the direct contract required for deterministic
 * cross-platform QR output: with the default shape function (`innerSpace = 0`, so modules are
 * drawn as full squares) and anti-aliasing disabled, every data and timing module must occupy
 * exactly `squareSize * squareSize` pixels of exactly one color matching its dark/light bit, the
 * alignment patterns must be exact too, and the quiet zone must be untouched background.
 *
 * Position probes are the documented exception: [DefaultShapeFunction] draws their ring as a
 * stroke outline rather than filled modules, so they are checked for color purity (no blended
 * pixels) and for the solid 3x3 core instead of per-module uniformity.
 */
class QRCodeRasterExactnessTest : FunSpec(
    {
        val quietZoneModules = 4

        val payloads = mapOf(
            "ascii" to "Hello, World!",
            "numeric" to "1234567890",
            "alphanumeric" to "HELLO WORLD 42",
            "unicode" to "ol\u00e1, mundo! \u4f60\u597d",
        )

        fun renderExact(
            data: String,
            squareSize: Int,
            errorCorrectionLevel: ErrorCorrectionLevel,
            maskPattern: MaskPattern,
        ): Pair<BufferedImage, QRCode> {
            val modules = QRCode(
                data = data,
                errorCorrectionLevel = errorCorrectionLevel,
                maskPattern = maskPattern,
            ).rawData[0].size
            val margin = squareSize * quietZoneModules
            val underTest = QRCode(
                data = data,
                squareSize = squareSize,
                canvasSize = squareSize * modules + margin * 2,
                xOffset = margin,
                yOffset = margin,
                errorCorrectionLevel = errorCorrectionLevel,
                maskPattern = maskPattern,
                colorFn = DefaultColorFunction(Colors.BLACK, Colors.WHITE),
                graphicsFactory = AntiAliasingFreeGraphicsFactory,
            )

            return underTest.render().nativeImage() as BufferedImage to underTest
        }

        fun isControl(square: QRCodeSquare) =
            square.squareInfo.type == POSITION_PROBE || square.squareInfo.type == POSITION_ADJUST

        /** Asserts every pixel of every non-probe module matches the module matrix exactly. */
        fun assertModulesExact(image: BufferedImage, underTest: QRCode, skipAdjust: Boolean = false) {
            val cell = underTest.squareSize
            underTest.rawData.forEachIndexed { row, squares ->
                squares.forEachIndexed { col, square ->
                    val type = square.squareInfo.type
                    if (type == POSITION_PROBE || (skipAdjust && type == POSITION_ADJUST)) return@forEachIndexed
                    val expected = if (square.dark) Colors.BLACK else Colors.WHITE
                    val x0 = underTest.xOffset + col * cell
                    val y0 = underTest.yOffset + row * cell
                    for (dx in 0 until cell) {
                        for (dy in 0 until cell) {
                            image.getRGB(x0 + dx, y0 + dy) shouldBe expected
                        }
                    }
                }
            }
        }

        context("Data and timing modules render pixel-exactly") {
            payloads.forEach { (name, payload) ->
                test("$name payload at all ECL levels and module sizes") {
                    ErrorCorrectionLevel.entries.forEach { level ->
                        listOf(2, 4, 9).forEach { squareSize ->
                            val (image, underTest) = renderExact(
                                data = payload,
                                squareSize = squareSize,
                                errorCorrectionLevel = level,
                                maskPattern = MaskPattern.PATTERN000,
                            )
                            assertModulesExact(image, underTest, skipAdjust = true)
                        }
                    }
                }
            }
        }

        context("Alignment patterns render pixel-exactly") {
            test("version 2+ symbols render POSITION_ADJUST squares exactly") {
                // A payload long enough to require alignment patterns (version >= 2)
                val (image, underTest) = renderExact(
                    data = "ALIGNMENT PATTERN CHECK 1234567890",
                    squareSize = 4,
                    errorCorrectionLevel = ErrorCorrectionLevel.MEDIUM,
                    maskPattern = MaskPattern.PATTERN000,
                )
                (underTest.rawData.flatten().count { it.squareInfo.type == POSITION_ADJUST } > 0) shouldBe true
                assertModulesExact(image, underTest) // includes alignment squares
            }
        }

        context("Explicit mask patterns still render the exact matrix") {
            test("every mask renders pixel-exactly") {
                MaskPattern.entries.forEach { mask ->
                    val (image, underTest) = renderExact(
                        data = "mask exactness ${mask.name}",
                        squareSize = 4,
                        errorCorrectionLevel = ErrorCorrectionLevel.MEDIUM,
                        maskPattern = mask,
                    )
                    assertModulesExact(image, underTest)
                }
            }
        }

        context("Position probes stay color-pure with a solid core") {
            test("probes contain no blended pixels and a fully black 3x3 core") {
                listOf(2, 8).forEach { squareSize ->
                    val (image, underTest) = renderExact(
                        data = "probe geometry check",
                        squareSize = squareSize,
                        errorCorrectionLevel = ErrorCorrectionLevel.MEDIUM,
                        maskPattern = MaskPattern.PATTERN000,
                    )
                    val cell = underTest.squareSize
                    val probes = underTest.rawData.flatten()
                        .filter { it.squareInfo.type == POSITION_PROBE }
                        .map { it.parent ?: it }
                        .distinctBy { it.row to it.col }
                    // Three position probes: top-left, top-right, bottom-left
                    probes.size shouldBe 3

                    probes.forEach { probe ->
                        val startX = underTest.xOffset + probe.col * cell
                        val startY = underTest.yOffset + probe.row * cell
                        val probeSize = cell * probe.rowSize

                        // Color purity: no anti-aliased blends anywhere in the probe area.
                        for (dx in 0 until probeSize) {
                            for (dy in 0 until probeSize) {
                                val px = image.getRGB(startX + dx, startY + dy)
                                (px == Colors.BLACK || px == Colors.WHITE) shouldBe true
                            }
                        }

                        // The 3x3 core (modules 2..4 of the 7x7 probe) is solid black.
                        for (dx in 2 * cell until 5 * cell) {
                            for (dy in 2 * cell until 5 * cell) {
                                image.getRGB(startX + dx, startY + dy) shouldBe Colors.BLACK
                            }
                        }
                    }
                }
            }
        }

        context("The quiet zone is pure background") {
            test("all margins around the symbol are white") {
                listOf(2, 5, 12).forEach { squareSize ->
                    val (image, underTest) = renderExact(
                        data = "quiet zone check",
                        squareSize = squareSize,
                        errorCorrectionLevel = ErrorCorrectionLevel.MEDIUM,
                        maskPattern = MaskPattern.PATTERN000,
                    )
                    val margin = squareSize * quietZoneModules
                    for (i in 0 until margin) {
                        for (j in 0 until image.width) {
                            image.getRGB(j, i) shouldBe Colors.WHITE // top
                            image.getRGB(j, image.height - 1 - i) shouldBe Colors.WHITE // bottom
                            image.getRGB(i, j) shouldBe Colors.WHITE // left
                            image.getRGB(image.width - 1 - i, j) shouldBe Colors.WHITE // right
                        }
                    }
                }
            }
        }
    },
)
