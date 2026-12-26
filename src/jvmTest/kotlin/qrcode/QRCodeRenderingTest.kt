package qrcode

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import qrcode.color.Colors
import qrcode.color.DefaultColorFunction
import qrcode.color.QRCodeColorFunction
import qrcode.render.QRCodeGraphics
import java.awt.image.BufferedImage

class QRCodeRenderingTest : FunSpec(
    {
        test("renders the same pixels into a supplied canvas with a custom background") {
            val underTest = QRCode(
                data = "render on another canvas",
                squareSize = 8,
                colorFn = DefaultColorFunction(background = Colors.RED),
            )
            val expected = underTest.render().nativeImage() as BufferedImage
            val expectedPixels = expected.pixels()
            val suppliedCanvas = QRCodeGraphics(underTest.canvasSize, underTest.canvasSize)

            val actual = underTest.render(suppliedCanvas).nativeImage() as BufferedImage

            actual.pixels() shouldContainExactly expectedPixels
            actual.getRGB(underTest.squareSize + 4, underTest.squareSize + 4) shouldBe Colors.RED
        }

        test("redraws all modules after resizing") {
            val underTest = QRCode(
                data = "render after resize",
                squareSize = 8,
                colorFn = DefaultColorFunction(background = Colors.RED),
            )
            val original = underTest.render().nativeImage() as BufferedImage
            val originalPixels = original.pixels()
            val newCanvasSize = underTest.canvasSize + 16

            val resizedImage = underTest.resize(newCanvasSize).render().nativeImage() as BufferedImage

            List(original.width * original.height) { index ->
                resizedImage.getRGB(index % original.width, index / original.width)
            } shouldContainExactly originalPixels
            resizedImage.getRGB(newCanvasSize - 1, newCanvasSize - 1) shouldBe Colors.RED
        }

        test("selects the background using the supplied canvas without altering the internal canvas") {
            var expectedCanvas: QRCodeGraphics? = null
            val color = object : QRCodeColorFunction {
                override fun fg(row: Int, col: Int, qrCode: QRCode, qrCodeGraphics: QRCodeGraphics) = Colors.BLACK
                override fun bg(row: Int, col: Int, qrCode: QRCode, qrCodeGraphics: QRCodeGraphics) =
                    if (qrCodeGraphics === expectedCanvas) Colors.RED else Colors.BLUE
            }
            val qrCode = QRCode("canvas identity", canvasSize = 240, squareSize = 8, colorFn = color)
            val external = QRCodeGraphics(240, 240)
            expectedCanvas = external

            val image = qrCode.render(external).nativeImage() as BufferedImage

            image.getRGB(239, 239) shouldBe Colors.RED
            qrCode.graphics.changed() shouldBe false
        }
    },
)

private fun BufferedImage.pixels(): List<Int> =
    List(width * height) { index ->
        getRGB(index % width, index / width)
    }