package dz.kreno.scanner

import android.nfc.Tag
import android.nfc.tech.IsoDep
import net.sf.scuba.smartcards.CardService
import org.jmrtd.BACKey
import org.jmrtd.PassportService
import org.jmrtd.lds.icao.DG1File
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

object NfcReaderHelper {
    private val win1256: Charset = Charset.forName("Windows-1256")
    private val iso88596: Charset = Charset.forName("ISO-8859-6")

    /**
     * Decodes DG11 text bytes:
     * 1. Strict UTF-8 (standard ICAO 9303)
     * 2. ISO-8859-6 (official ISO Arabic smartcard charset used by Algerian CNIBE)
     * 3. Windows-1256 fallback only if CP1256-exclusive bytes (0x80..0x9F) are present.
     */
    private fun decodeSmartArabic(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString().trim()
        } catch (_: Exception) {
            val hasCp1256OnlyBytes = bytes.any { b ->
                val u = b.toInt() and 0xFF
                u in 0x80..0x9F || u in 0xDB..0xDF
            }
            val cs = if (hasCp1256OnlyBytes) win1256 else iso88596
            String(bytes, cs).trim()
        }
    }

    /**
     * Minimal BER-TLV parser for ICAO 9303 DG11 (tag 0x6B):
     * - 0x5F0E: Full name of holder
     * - 0x5F10: Personal number (18-digit NIN)
     * - 0x5F11: Place of birth
     * - 0x5F42: Permanent address
     */
    private fun parseDg11RawTlv(data: ByteArray): Map<Int, MutableList<ByteArray>> {
        val result = mutableMapOf<Int, MutableList<ByteArray>>()
        var i = 0

        fun readLength(): Int {
            if (i >= data.size) return 0
            val first = data[i++].toInt() and 0xFF
            if (first < 0x80) return first
            val numBytes = first and 0x7F
            var len = 0
            repeat(numBytes) {
                if (i < data.size) {
                    len = (len shl 8) or (data[i++].toInt() and 0xFF)
                }
            }
            return len
        }

        fun readTag(): Int {
            if (i >= data.size) return 0
            var tag = data[i++].toInt() and 0xFF
            if ((tag and 0x1F) == 0x1F && i < data.size) {
                tag = (tag shl 8) or (data[i++].toInt() and 0xFF)
            }
            return tag
        }

        // Unwrap outer 0x6B container if present
        if (i < data.size && (data[i].toInt() and 0xFF) == 0x6B) {
            readTag()
            readLength()
        }

        while (i < data.size) {
            val tag = readTag()
            if (tag == 0) break
            val len = readLength()
            if (len < 0 || i + len > data.size) break
            val value = data.copyOfRange(i, i + len)
            i += len
            result.getOrPut(tag) { mutableListOf() }.add(value)
        }
        return result
    }

    private fun readAllBytes(stream: java.io.InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (true) {
            val n = stream.read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun cleanSeparators(raw: String): String {
        return raw.replace("<", ", ")
            .replace(Regex(",\\s*,+"), ", ")
            .trim(' ', ',')
    }

    fun readCnibeTag(tag: Tag, mrzKey: MrzBacKey): Result<ScannedCandidate> {
        return try {
            val isoDep = IsoDep.get(tag)
                ?: return Result.failure(Exception("Carte non compatible IsoDep / NFC"))
            isoDep.timeout = 8000

            val cardService = CardService.getInstance(isoDep)
            cardService.open()

            val passportService = PassportService(
                cardService,
                PassportService.NORMAL_MAX_TRANCEIVE_LENGTH,
                PassportService.DEFAULT_MAX_BLOCKSIZE,
                false,
                false,
            )
            passportService.open()
            passportService.sendSelectApplet(false)

            val bacKey = BACKey(mrzKey.documentNumber, mrzKey.birthDateYYMMDD, mrzKey.expiryDateYYMMDD)
            passportService.doBAC(bacKey)

            @Suppress("DEPRECATION")
            val dg1Stream = passportService.getInputStream(PassportService.EF_DG1)
            val dg1 = DG1File(dg1Stream)
            val mrz = dg1.mrzInfo

            val firstName = mrz.secondaryIdentifier?.replace("<", " ")?.trim().orEmpty()
            val lastName = mrz.primaryIdentifier?.replace("<", " ")?.trim().orEmpty()
            var nin = mrz.personalNumber?.replace("<", "")?.trim()?.ifEmpty { null }
                ?: mrz.documentNumber?.replace("<", "")?.trim().orEmpty()
            val rawBirth = mrz.dateOfBirth.orEmpty()
            val birthDate = if (rawBirth.length == 6) MrzHelper.yyMmDdToIso(rawBirth, isBirthDate = true) else rawBirth
            val genderStr = mrz.gender?.toString().orEmpty()
            val gender = if (genderStr.startsWith("F", ignoreCase = true)) "Femme" else "Homme"

            // Read raw DG11 bytes and decode with UTF-8 -> Windows-1256 fallback for Algerian Arabic text
            var birthPlace = ""
            var address = ""
            runCatching {
                @Suppress("DEPRECATION")
                val dg11Stream = passportService.getInputStream(PassportService.EF_DG11)
                val rawDg11 = readAllBytes(dg11Stream)
                val tlv = parseDg11RawTlv(rawDg11)

                val dg11Nin = tlv[0x5F10]?.firstOrNull()?.let { decodeSmartArabic(it) }
                    ?.replace("<", "")?.trim().orEmpty()
                if (dg11Nin.length > nin.length) {
                    nin = dg11Nin
                }

                birthPlace = tlv[0x5F11]
                    ?.map { cleanSeparators(decodeSmartArabic(it)) }
                    ?.filter { it.isNotBlank() }
                    ?.joinToString(", ")
                    .orEmpty()

                address = tlv[0x5F42]
                    ?.map { cleanSeparators(decodeSmartArabic(it)) }
                    ?.filter { it.isNotBlank() }
                    ?.joinToString(", ")
                    .orEmpty()
            }

            runCatching { passportService.close() }
            runCatching { cardService.close() }

            Result.success(
                ScannedCandidate(
                    nin = nin,
                    firstName = firstName,
                    lastName = lastName,
                    birthDate = birthDate,
                    gender = gender,
                    birthPlace = birthPlace,
                    address = address,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
