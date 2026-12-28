package qrcode.internals

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class QRDataTest : FunSpec(
    {
        context("QR8BitByte") {
            test("encodes ASCII as its byte value") {
                val underTest = QR8BitByte("A")
                val buffer = BitBuffer()

                underTest.length() shouldBe 1
                underTest.write(buffer)

                buffer.toString() shouldBe "01000001"
                buffer.lengthInBits shouldBe 8
            }

            test("encodes non-ASCII characters as UTF-8 byte sequences") {
                val underTest = QR8BitByte("\u00e9") // "é" -> 0xC3 0xA9 in UTF-8
                val buffer = BitBuffer()

                underTest.length() shouldBe 2
                underTest.write(buffer)

                buffer.toString() shouldBe "11000011" + "10101001"
                buffer.lengthInBits shouldBe 16
            }
        }

        context("QRAlphaNum") {
            test("encodes characters using the QR alphanumeric table") {
                val underTest = QRAlphaNum("AC-42")
                val buffer = BitBuffer()

                underTest.length() shouldBe 5
                underTest.write(buffer)

                // "AC" -> 10*45 + 12 = 462 in 11 bits
                // "-4" -> 41*45 + 4 = 1849 in 11 bits
                // "2"  -> 2 in 6 bits
                buffer.toString() shouldBe "00111001110" + "11100111001" + "000010"
                buffer.lengthInBits shouldBe 28
            }

            test("rejects characters outside the alphanumeric set") {
                val error = runCatching { QRAlphaNum("invalid").write(BitBuffer()) }.exceptionOrNull()
                (error is IllegalArgumentException) shouldBe true
            }
        }

        context("getLengthInBits") {
            test("returns the character-count-indicator size per QR spec") {
                val expectations =
                    mapOf(
                        QRNumber("1") to mapOf(1 to 10, 9 to 10, 10 to 12, 26 to 12, 27 to 14, 40 to 14),
                        QRAlphaNum("1") to mapOf(1 to 9, 9 to 9, 10 to 11, 26 to 11, 27 to 13, 40 to 13),
                        QR8BitByte("1") to mapOf(1 to 8, 9 to 8, 10 to 16, 26 to 16, 27 to 16, 40 to 16),
                    )

                expectations.forEach { (data, byType) ->
                    byType.forEach { (type, expectedBits) ->
                        data.getLengthInBits(type) shouldBe expectedBits
                    }
                }
            }

            test("rejects types outside 1..40") {
                (runCatching { QRNumber("1").getLengthInBits(0) }.exceptionOrNull() is IllegalArgumentException) shouldBe true
                (runCatching { QRNumber("1").getLengthInBits(41) }.exceptionOrNull() is IllegalArgumentException) shouldBe true
            }
        }
    },
)
