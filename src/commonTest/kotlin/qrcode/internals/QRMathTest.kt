package qrcode.internals

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class QRMathTest : FunSpec(
    {
        context("GF(256) tables") {
            test("gexp covers the standard QR field generator") {
                QRMath.gexp(0) shouldBe 1
                QRMath.gexp(1) shouldBe 2
                QRMath.gexp(7) shouldBe 128
                // alpha^8 = x^4 + x^3 + x^2 + 1 (the QR primitive polynomial 0x11D)
                QRMath.gexp(8) shouldBe 29
            }

            test("glog and gexp are inverse for all non-zero field elements") {
                for (i in 0..254) {
                    QRMath.glog(QRMath.gexp(i)) shouldBe i
                }
            }

            test("gexp normalizes negative and out-of-range exponents") {
                QRMath.gexp(-1) shouldBe QRMath.gexp(254)
                QRMath.gexp(255 + 1) shouldBe QRMath.gexp(1)
                QRMath.gexp(-255) shouldBe QRMath.gexp(0)
            }
        }

        // NOTE: despite its name, rectsIntersect returns `true` when the rectangles are
        // DISJOINT (i.e. it computes the negation of intersection). QRCodeBuilder relies on
        // this by negating the result (`cell.rendered = !QRMath.rectsIntersect(...)`).
        context("rectsIntersect (returns true when rectangles are DISJOINT)") {
            test("overlapping rectangles are not disjoint") {
                QRMath.rectsIntersect(0, 0, 10, 10, 5, 5, 10, 10) shouldBe false
            }

            test("contained rectangle is not disjoint") {
                QRMath.rectsIntersect(0, 0, 100, 100, 10, 10, 5, 5) shouldBe false
            }

            test("side-by-side rectangles with a gap are disjoint") {
                QRMath.rectsIntersect(0, 0, 10, 10, 20, 0, 10, 10) shouldBe true
            }

            test("separated along one axis is disjoint") {
                QRMath.rectsIntersect(0, 0, 10, 10, 0, 50, 10, 10) shouldBe true
            }

            test("rectangles sharing only an edge are treated as overlapping") {
                QRMath.rectsIntersect(0, 0, 10, 10, 10, 0, 10, 10) shouldBe false
                QRMath.rectsIntersect(0, 0, 10, 10, 0, 10, 10, 10) shouldBe false
            }
        }
    },
)
