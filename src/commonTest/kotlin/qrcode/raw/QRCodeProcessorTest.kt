package qrcode.raw

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import qrcode.exception.InsufficientInformationDensityException
import qrcode.render.QRCodeGraphics
import kotlin.test.assertFailsWith

class QRCodeProcessorTest : FunSpec(
    {
        test("selects a fitting version beyond the old low correction limit") {
            QRCodeProcessor.infoDensityForDataAndECL("a".repeat(859), ErrorCorrectionLevel.LOW) shouldBe 21
        }

        test("accounts for encoded bytes and an explicitly selected mode") {
            QRCodeProcessor.infoDensityForDataAndECL("é".repeat(9), ErrorCorrectionLevel.LOW) shouldBe 2
            QRCodeProcessor.infoDensityForDataAndECL(
                "1234567890123456789012345",
                ErrorCorrectionLevel.LOW,
                QRCodeDataType.NUMBERS,
            ) shouldBe 1
            QRCodeProcessor.infoDensityForDataAndECL(
                "1234567890123456789012345",
                ErrorCorrectionLevel.LOW,
                QRCodeDataType.DEFAULT,
            ) shouldBe 2
            QRCodeProcessor(
                "1234567890123456789012345",
                ErrorCorrectionLevel.LOW,
                QRCodeDataType.DEFAULT,
            ).encode().size shouldBe 25
        }

        test("handles version boundaries and character count field changes") {
            listOf(17 to 1, 18 to 2, 230 to 9, 231 to 10, 1367 to 26, 1368 to 27).forEach { (length, expected) ->
                QRCodeProcessor.infoDensityForDataAndECL("a".repeat(length), ErrorCorrectionLevel.LOW) shouldBe expected
            }
        }

        test("matches version one capacities across modes and error correction levels") {
            val limits = listOf(
                ErrorCorrectionLevel.LOW to listOf(41, 25, 17),
                ErrorCorrectionLevel.MEDIUM to listOf(34, 20, 14),
                ErrorCorrectionLevel.HIGH to listOf(27, 16, 11),
                ErrorCorrectionLevel.VERY_HIGH to listOf(17, 10, 7),
            )
            val modes = listOf(QRCodeDataType.NUMBERS to "1", QRCodeDataType.UPPER_ALPHA_NUM to "A", QRCodeDataType.DEFAULT to "a")

            limits.forEach { (level, capacities) ->
                modes.zip(capacities).forEach { (mode, capacity) ->
                    val (dataType, character) = mode
                    QRCodeProcessor(character.repeat(capacity), level, dataType).encode().size shouldBe 21
                    QRCodeProcessor(character.repeat(capacity + 1), level, dataType).encode().size shouldBe 25
                }
            }
        }

        test("selects larger or equal versions as error correction increases") {
            val versions = ErrorCorrectionLevel.entries.map { level ->
                QRCodeProcessor.infoDensityForDataAndECL("1234567890".repeat(10), level)
            }

            versions shouldBe versions.sorted()
        }

        test("uses version 40 capacity and rejects data that exceeds it") {
            QRCodeProcessor.infoDensityForDataAndECL("a".repeat(2_953), ErrorCorrectionLevel.LOW) shouldBe 40
            QRCodeProcessor("a".repeat(2_953), ErrorCorrectionLevel.LOW).encode().size shouldBe 177

            assertFailsWith<InsufficientInformationDensityException> {
                QRCodeProcessor.infoDensityForDataAndECL("a".repeat(2_954), ErrorCorrectionLevel.LOW)
            }
            assertFailsWith<InsufficientInformationDensityException> {
                QRCodeProcessor("a".repeat(256), ErrorCorrectionLevel.LOW).encode(1)
            }
        }

        test("redraws all raw cells after an interrupted render") {
            val processor = QRCodeProcessor("interrupted")
            val raw = processor.encode()
            val canvas = QRCodeGraphics(raw.size, raw.size)
            var count = 0

            assertFailsWith<IllegalStateException> {
                processor.renderShaded(1, raw, canvas) { _, _, _, _ ->
                    if (++count == 10) error("interrupted")
                }
            }
            count = 0
            processor.renderShaded(1, raw, canvas) { _, _, _, _ -> count++ }
            count shouldBe raw.size * raw.size
        }
    },
)
