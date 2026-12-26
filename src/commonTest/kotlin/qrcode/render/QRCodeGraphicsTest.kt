package qrcode.render

import io.kotest.matchers.shouldBe
import qrcode.color.Colors
import kotlin.test.assertContentEquals

internal fun verifyGraphicsReset() {
    val operations: List<(QRCodeGraphics) -> Unit> = listOf(
        { it.drawRect(1, 1, 8, 8, Colors.BLACK, 1.0) },
        { it.fillRect(1, 1, 8, 8, Colors.BLACK) },
        { it.fill(Colors.BLACK) },
        { it.drawRoundRect(1, 1, 8, 8, 2, Colors.BLACK, 1.0) },
        { it.fillRoundRect(1, 1, 8, 8, 2, Colors.BLACK) },
        { it.drawEllipse(1, 1, 8, 8, Colors.BLACK, 1.0) },
        { it.fillEllipse(1, 1, 8, 8, Colors.BLACK) },
        { it.drawImage(QRCodeGraphics(2, 2).also { image -> image.fill(Colors.BLACK) }.getBytes(), 0, 0) },
    )

    operations.forEach { draw ->
        val graphics = QRCodeGraphics(10, 10)
        draw(graphics)
        graphics.changed() shouldBe true
        graphics.reset()
        graphics.changed() shouldBe false

        val fresh = QRCodeGraphics(10, 10)
        fresh.fillRect(0, 0, 3, 3, Colors.WHITE)
        graphics.fillRect(0, 0, 3, 3, Colors.WHITE)
        graphics.changed() shouldBe true
        assertContentEquals(fresh.getBytes(), graphics.getBytes())
    }
}