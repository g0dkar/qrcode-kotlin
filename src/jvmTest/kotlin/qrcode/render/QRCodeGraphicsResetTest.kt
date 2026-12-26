package qrcode.render

import io.kotest.core.spec.style.FunSpec

class QRCodeGraphicsResetTest : FunSpec({
    test("reset clears all drawing operations") { verifyGraphicsReset() }
})