package qrcode.color

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ColorsTest : FunSpec(
    {
        context("css") {
            test("parses lowercase hex colors and forces full opacity") {
                Colors.css("#cc0000") shouldBe 0xFFCC0000.toInt()
            }

            test("parses uppercase hex colors") {
                Colors.css("#CC0000") shouldBe 0xFFCC0000.toInt()
            }

            test("matches the built-in constants") {
                Colors.css("#000000") shouldBe Colors.BLACK
                Colors.css("#FFFFFF") shouldBe Colors.WHITE
            }
        }

        context("rgba") {
            test("builds a color from components, opaque by default") {
                Colors.rgba(0x12, 0x34, 0x56) shouldBe 0xFF123456.toInt()
                Colors.rgba(0x12, 0x34, 0x56, 0x78) shouldBe 0x78123456.toInt()
            }

            test("coerces out-of-range components into 0..255") {
                Colors.rgba(-5, 300, 2, 300) shouldBe Colors.rgba(0, 255, 2, 255)
            }
        }

        context("getRGBA / getRGBAPercentages") {
            test("extracts components back in RGBA order") {
                Colors.getRGBA(Colors.rgba(0x12, 0x34, 0x56, 0x78)).toList() shouldBe
                    listOf(0x12, 0x34, 0x56, 0x78)
                Colors.getRGBA(Colors.WHITE).toList() shouldBe listOf(255, 255, 255, 255)
                Colors.getRGBA(Colors.BLACK).toList() shouldBe listOf(0, 0, 0, 255)
            }

            test("computes percentages against 255 by default") {
                Colors.getRGBAPercentages(Colors.RED).toList() shouldBe listOf(1.0, 0.0, 0.0, 1.0)
            }

            test("computes percentages against a custom maximum") {
                Colors.getRGBAPercentages(Colors.RED, 510.0).toList() shouldBe listOf(0.5, 0.0, 0.0, 0.5)
            }
        }

        context("withAlpha") {
            test("replaces the alpha channel, keeping RGB intact") {
                Colors.withAlpha(Colors.rgba(0x12, 0x34, 0x56), 128) shouldBe 0x80123456.toInt()
            }

            test("coerces alpha into 0..255") {
                Colors.withAlpha(Colors.RED, 300) shouldBe Colors.RED
                Colors.withAlpha(Colors.RED, -1) shouldBe 0x00FF0000
            }
        }
    },
)
