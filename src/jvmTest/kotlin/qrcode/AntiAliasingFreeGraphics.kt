package qrcode

import qrcode.render.QRCodeGraphics
import qrcode.render.QRCodeGraphicsFactory
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.RenderingHints.KEY_ANTIALIASING
import java.awt.RenderingHints.VALUE_ANTIALIAS_OFF

/**
 * A [QRCodeGraphics] that disables anti-aliasing on every drawing operation.
 *
 * The JVM production backend deliberately enables anti-aliasing so that styled form-factors
 * (such as rounded-corner squares) look good. Tests, however, should focus on exactness rather
 * than looks: with anti-aliasing enabled, module edges get blended with the background, and at
 * very small module sizes (e.g. 2px) even the finder-probe outlines become mostly mid-grey,
 * which breaks strict consumers like ZXing's HybridBinarizer.
 *
 * Rendering anti-aliasing-free makes the rasterized pixels faithfully represent the module
 * matrix at any module size, which is what pixel-exactness and round-trip tests need.
 *
 * Note: this mirrors the body of the superclass `draw` method with `VALUE_ANTIALIAS_OFF`;
 * keep it in sync if the production rendering changes.
 */
internal class NoAntiAliasingGraphics(width: Int, height: Int) : QRCodeGraphics(width, height) {
    override fun draw(color: Int, strokeThickness: Double?, action: (Graphics2D) -> Unit) {
        val graphics = createGraphics()
        val awtColor = Color(color, true)
        graphics.color = awtColor
        graphics.background = awtColor
        graphics.paint = awtColor
        if (strokeThickness != null && strokeThickness > 0) {
            graphics.stroke = BasicStroke(strokeThickness.toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        }
        graphics.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_OFF)
        action(graphics)
        graphics.dispose()
    }
}

/** A [QRCodeGraphicsFactory] that creates [NoAntiAliasingGraphics] instances. */
internal object AntiAliasingFreeGraphicsFactory : QRCodeGraphicsFactory() {
    override fun newGraphics(width: Int, height: Int): QRCodeGraphics = NoAntiAliasingGraphics(width, height)
}
