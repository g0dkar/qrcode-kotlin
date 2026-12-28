package qrcode.color

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import qrcode.QRCode

class LinearGradientColorFunctionTest : FunSpec(
    {
        // "1234567890" always encodes into a version 1 (21x21) QR Code with the default ECL.
        val qrCode = QRCode("1234567890", squareSize = 8)
        val symbolSize = qrCode.rawData.size

        context("Vertical gradient") {
            test("starts with the start color at the top") {
                val underTest = LinearGradientColorFunction(Colors.BLACK, Colors.WHITE)

                underTest.fg(0, 0, qrCode, qrCode.graphics) shouldBe Colors.rgba(0, 0, 0, 255)
            }

            test("interpolates linearly towards the end color") {
                val underTest = LinearGradientColorFunction(Colors.BLACK, Colors.WHITE)

                // pct = row / 21; round(255 * row / 21)
                underTest.fg(10, 0, qrCode, qrCode.graphics) shouldBe Colors.rgba(121, 121, 121, 255)
                underTest.fg(symbolSize - 1, 0, qrCode, qrCode.graphics) shouldBe Colors.rgba(243, 243, 243, 255)
            }

            test("ignores the column when vertical (default)") {
                val underTest = LinearGradientColorFunction(Colors.BLACK, Colors.WHITE)

                underTest.fg(5, 3, qrCode, qrCode.graphics) shouldBe underTest.fg(5, 17, qrCode, qrCode.graphics)
            }
        }

        context("Horizontal gradient") {
            test("uses columns when vertical = false") {
                val underTest = LinearGradientColorFunction(Colors.BLACK, Colors.WHITE, vertical = false)

                underTest.fg(0, 0, qrCode, qrCode.graphics) shouldBe Colors.rgba(0, 0, 0, 255)
                underTest.fg(7, symbolSize - 1, qrCode, qrCode.graphics) shouldBe Colors.rgba(243, 243, 243, 255)
            }

            test("ignores the row when vertical = false") {
                val underTest = LinearGradientColorFunction(Colors.BLACK, Colors.WHITE, vertical = false)

                underTest.fg(3, 5, qrCode, qrCode.graphics) shouldBe underTest.fg(19, 5, qrCode, qrCode.graphics)
            }
        }

        context("Reversed gradient and background") {
            test("white-to-black gradient inverts the values") {
                val underTest = LinearGradientColorFunction(Colors.WHITE, Colors.BLACK)

                underTest.fg(0, 0, qrCode, qrCode.graphics) shouldBe Colors.rgba(255, 255, 255, 255)
                underTest.fg(10, 0, qrCode, qrCode.graphics) shouldBe Colors.rgba(134, 134, 134, 255)
            }

            test("background color is always returned unchanged") {
                val underTest = LinearGradientColorFunction(Colors.BLACK, Colors.WHITE, backgroundColor = Colors.RED)

                underTest.bg(0, 0, qrCode, qrCode.graphics) shouldBe Colors.RED
                underTest.bg(20, 20, qrCode, qrCode.graphics) shouldBe Colors.RED
            }
        }
    },
)
