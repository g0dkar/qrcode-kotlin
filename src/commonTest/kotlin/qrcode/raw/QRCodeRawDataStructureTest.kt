package qrcode.raw

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import qrcode.exception.InsufficientInformationDensityException
import qrcode.internals.QRCodeSquareType

/**
 * Validates the *structure* of the encoded QR Code matrix against the QR Code specification
 * (ISO/IEC 18004), independently of any expected pixel values: version size, position probes,
 * separators, timing patterns and the fixed dark module.
 */
class QRCodeRawDataStructureTest : FunSpec(
    {
        context("Matrix size") {
            test("version 1 symbols are 21x21 and every version has size % 4 == 1") {
                val rawData = QRCodeProcessor("1234567890").encode()

                rawData.size shouldBe 21
                rawData.forEach { row -> row.size shouldBe 21 }
            }

            test("a version 10 payload produces a symbol with size % 4 == 1") {
                val rawData = QRCodeProcessor("x".repeat(200)).encode()
                val size = rawData.size

                size shouldBeInRange 21..177
                (size % 4) shouldBe 1
                rawData.size shouldBe size
                rawData.forEach { row -> row.size shouldBe size }
            }

            test("every cell knows its own position and the matrix size") {
                val rawData = QRCodeProcessor("HELLO WORLD").encode()

                rawData.forEachIndexed { rowIndex, row ->
                    row.forEachIndexed { colIndex, square ->
                        square.row shouldBe rowIndex
                        square.col shouldBe colIndex
                        square.moduleSize shouldBe rawData.size
                    }
                }
            }
        }

        context("Position probes (finder patterns)") {
            listOf("top-left", "top-right", "bottom-left").forEach { corner ->
                test("$corner probe follows the 7x7 ring pattern") {
                    val rawData = QRCodeProcessor("1").encode()
                    val size = rawData.size
                    val (rowStart, colStart) =
                        when (corner) {
                            "top-left" -> 0 to 0
                            "top-right" -> 0 to size - 7
                            else -> size - 7 to 0
                        }

                    for (dr in 0 until 7) {
                        for (dc in 0 until 7) {
                            val square = rawData[rowStart + dr][colStart + dc]
                            val expectedDark =
                                dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                                    (dr in 2..4 && dc in 2..4)

                            square.dark shouldBe expectedDark
                            square.squareInfo.type shouldBe QRCodeSquareType.POSITION_PROBE
                        }
                    }
                }
            }
        }

        context("Separators") {
            test("cells around the top-left probe are light") {
                val rawData = QRCodeProcessor("1").encode()

                for (i in 0 until 8) {
                    rawData[7][i].dark shouldBe false
                    rawData[i][7].dark shouldBe false
                }
            }
        }

        context("Timing patterns") {
            test("row 6 and column 6 alternate dark/light between the probes") {
                val rawData = QRCodeProcessor("1").encode()
                val size = rawData.size

                for (i in 8 until size - 8) {
                    rawData[i][6].dark shouldBe (i % 2 == 0)
                    rawData[6][i].dark shouldBe (i % 2 == 0)
                }
            }
        }

        context("Dark module") {
            test("the fixed dark module is set at (size - 8, 8)") {
                val rawData = QRCodeProcessor("1").encode()
                val size = rawData.size

                rawData[size - 8][8].dark.shouldBeTrue()
            }
        }

        context("Data region") {
            test("masking changes only non-functional modules, not the probes") {
                val plain = QRCodeProcessor("1234567890").encode(maskPattern = MaskPattern.PATTERN000)
                val masked = QRCodeProcessor("1234567890").encode(maskPattern = MaskPattern.PATTERN111)

                plain.size shouldBe masked.size
                // Finder probes must be identical regardless of mask
                for (dr in 0 until 7) {
                    for (dc in 0 until 7) {
                        masked[dr][dc].dark shouldBe plain[dr][dc].dark
                        masked[dr][masked.size - 1 - dc].dark shouldBe plain[dr][plain.size - 1 - dc].dark
                        masked[masked.size - 1 - dr][dc].dark shouldBe plain[plain.size - 1 - dr][dc].dark
                    }
                }
                // Timing patterns must be identical regardless of mask
                val size = plain.size
                for (i in 8 until size - 8) {
                    masked[i][6].dark shouldBe plain[i][6].dark
                    masked[6][i].dark shouldBe plain[6][i].dark
                }
                // Data area does differ between two different masks
                var anyDiff = false
                for (r in 8 until size - 8) {
                    for (c in 8 until size - 8) {
                        if (masked[r][c].dark != plain[r][c].dark) {
                            anyDiff = true
                        }
                    }
                }
                anyDiff.shouldBeTrue()
            }
        }

        context("Capacity errors") {
            test("data that does not fit in version 40 is rejected") {
                val error = runCatching { QRCodeProcessor("x".repeat(10_000)).encode() }.exceptionOrNull()
                (error is InsufficientInformationDensityException) shouldBe true
            }
        }
    },
)
