package qrcode.internals

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class BitBufferTest : FunSpec(
    {
        context("Empty buffer") {
            test("has no bits and an initial 32-int buffer") {
                val underTest = BitBuffer()

                underTest.lengthInBits shouldBe 0
                underTest.toString() shouldBe ""
                underTest.buffer.asList() shouldContainExactly MutableList(32) { 0 }
            }
        }

        context("put(num, length)") {
            test("writes bits MSB-first") {
                val underTest = BitBuffer()

                underTest.put(0b101, 3)

                underTest.toString() shouldBe "101"
                underTest.lengthInBits shouldBe 3
            }

            test("packs consecutive values into the same byte") {
                val underTest = BitBuffer()

                underTest.put(0b1010, 4)
                underTest.put(0b0110, 4)

                underTest.toString() shouldBe "10100110"
                underTest.buffer[0] shouldBe 0b10100110
                underTest.lengthInBits shouldBe 8
            }

            test("ignores bits above the requested length") {
                val underTest = BitBuffer()

                underTest.put(0xFF, 4)

                underTest.toString() shouldBe "1111"
                underTest.buffer[0] shouldBe 0b11110000
            }

            test("a full byte holds 255 (0xFF)") {
                val underTest = BitBuffer()

                underTest.put(255, 8)

                underTest.buffer[0] shouldBe 255
            }

            test("grows the buffer when more than 256 bits are written") {
                val underTest = BitBuffer()

                repeat(32) { underTest.put(255, 8) }
                underTest.lengthInBits shouldBe 256
                underTest.buffer.size shouldBe 32

                underTest.put(true)
                underTest.lengthInBits shouldBe 257
                // buffer grows in increments of 32 ints (256 bits)
                underTest.buffer.size shouldBe 64
                underTest.buffer[32] shouldBe 0x80
            }
        }

        context("put(bit)") {
            test("sets single bits in order") {
                val underTest = BitBuffer()

                underTest.put(true)
                underTest.put(false)
                underTest.put(true)
                underTest.put(true)

                underTest.toString() shouldBe "1011"
                underTest.buffer[0] shouldBe 0b10110000
            }

            test("bit at index 32 lands in the second byte") {
                val underTest = BitBuffer()

                repeat(32) { underTest.put(false) }
                underTest.put(true)

                underTest.toString() shouldBe "0".repeat(32) + "1"
                underTest.buffer[4] shouldBe 0x80
            }
        }
    },
)
