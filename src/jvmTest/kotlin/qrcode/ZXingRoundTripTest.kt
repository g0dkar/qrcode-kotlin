package qrcode

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.client.j2se.BufferedImageLuminanceSource
import com.google.zxing.common.HybridBinarizer
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import qrcode.color.Colors
import qrcode.color.DefaultColorFunction
import qrcode.raw.ErrorCorrectionLevel
import qrcode.raw.MaskPattern
import java.awt.image.BufferedImage

/**
 * Round-trip tests: render a QR Code with this library and decode it back with ZXing,
 * an independent and widely-used QR Code implementation. This validates the encoder
 * (data encoding, error correction, masking) end-to-end against a reference decoder.
 *
 * Renders use anti-aliasing-free graphics (see [AntiAliasingFreeGraphicsFactory]) so that the
 * rasterized pixels faithfully represent the module matrix at any module size.
 *
 * ZXing is a test-only dependency and never touches production code.
 */
class ZXingRoundTripTest : FunSpec(
    {
        val decodeHints = mapOf(DecodeHintType.CHARACTER_SET to "UTF-8")
        val quietZoneModules = 4

        fun decode(image: BufferedImage): String {
            val luminanceSource = BufferedImageLuminanceSource(image)
            val bitmap = BinaryBitmap(HybridBinarizer(luminanceSource))
            return MultiFormatReader().decode(bitmap, decodeHints).text
        }

        fun render(
            data: String,
            squareSize: Int = 8,
            errorCorrectionLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.MEDIUM,
            maskPattern: MaskPattern = MaskPattern.PATTERN000,
        ): BufferedImage {
            val modules = QRCode(
                data = data,
                errorCorrectionLevel = errorCorrectionLevel,
                maskPattern = maskPattern,
            ).rawData.size
            val margin = squareSize * quietZoneModules
            val underTest = QRCode(
                data = data,
                squareSize = squareSize,
                canvasSize = squareSize * modules + margin * 2,
                xOffset = margin,
                yOffset = margin,
                colorFn = DefaultColorFunction(Colors.BLACK, Colors.WHITE),
                errorCorrectionLevel = errorCorrectionLevel,
                maskPattern = maskPattern,
                graphicsFactory = AntiAliasingFreeGraphicsFactory,
            )

            return underTest.render().nativeImage() as BufferedImage
        }

        context("Payloads") {
            listOf(
                "Hello, World!",
                "https://github.com/g0dkar/qrcode-kotlin",
                "1234567890",
                "HELLO WORLD WITH UPPERCASE AND DIGITS 42",
                "Unicode: ol\u00e1, mundo! \ud83c\udf0d - caf\u00e9",
                "Mixed 123 unicode: \u4f60\u597d,世界! \u00f0\u0178\u201a\u2122",
            ).forEach { payload ->
                test("encodes and decodes back: ${payload.take(30)}") {
                    decode(render(payload)) shouldBe payload
                }
            }
        }

        context("Long payload") {
            test("round-trips 500 characters") {
                val payload = (1..500).joinToString("") { (it % 10 + 48).toString() }

                decode(render(payload)) shouldBe payload
            }
        }

        context("Error correction levels") {
            ErrorCorrectionLevel.entries.forEach { level ->
                test("round-trips with ECL ${level.name}") {
                    decode(render("Round trip at ${level.name} level", errorCorrectionLevel = level)) shouldBe
                        "Round trip at ${level.name} level"
                }
            }
        }

        context("Mask patterns") {
            MaskPattern.entries.forEach { mask ->
                test("round-trips with ${mask.name}") {
                    decode(render("mask ${mask.name}", maskPattern = mask)) shouldBe "mask ${mask.name}"
                }
            }
        }

        context("Square sizes") {
            listOf(2, 3, 5, 12).forEach { squareSize ->
                test("round-trips with ${squareSize}px modules") {
                    decode(render("square size $squareSize", squareSize = squareSize)) shouldBe
                        "square size $squareSize"
                }
            }
        }
    },
)
