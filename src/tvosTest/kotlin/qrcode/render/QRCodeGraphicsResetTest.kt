package qrcode.render

import kotlin.test.Test

class QRCodeGraphicsResetTest {
    @Test
    fun resetClearsAllDrawingOperations() = verifyGraphicsReset()
}