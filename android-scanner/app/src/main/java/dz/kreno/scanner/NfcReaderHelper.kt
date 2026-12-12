package dz.kreno.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.util.Base64
import android.util.Log
import com.gemalto.jp2.JP2Decoder
import net.sf.scuba.smartcards.CardService
import net.sf.scuba.smartcards.CommandAPDU
import net.sf.scuba.smartcards.ResponseAPDU
import org.jmrtd.BACKey
import org.jmrtd.PACEKeySpec
import org.jmrtd.PassportService
import org.jmrtd.lds.CardAccessFile
import org.jmrtd.lds.PACEInfo
import org.jmrtd.lds.icao.DG11File
import org.jmrtd.lds.icao.DG1File
import org.jmrtd.lds.icao.DG2File
import org.jmrtd.protocol.SecureMessagingWrapper
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

object NfcReaderHelper {
    private val win1256: Charset = Charset.forName("Windows-1256")
    private val iso88596: Charset = Charset.forName("ISO-8859-6")

    private val arabicCharRegex = Regex("[\\u0600-\\u06FF]")

    /**
     * Decodes DG11 / ISO-18013 text bytes without ever producing U+FFFD replacement glyphs:
     * 1. UTF-16BE / UTF-16LE (BOM or Arabic 0x06 high-byte pairs)
     * 2. Strict UTF-8 (standard ICAO 9303)
     * 3. Windows-1256 vs ISO-8859-6 smart selection based on valid Arabic byte ranges & zero U+FFFD.
     */
    private fun decodeSmartArabic(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""

        // 1. UTF-16 BOM check
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 0xFE && b1 == 0xFF) {
                return sanitizeDecoded(String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE))
            }
            if (b0 == 0xFF && b1 == 0xFE) {
                return sanitizeDecoded(String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE))
            }
            // Heuristic: UTF-16BE without BOM (even length with 0x06 Arabic high bytes)
            if (bytes.size % 2 == 0) {
                var utf16BeArabicPairs = 0
                var i = 0
                while (i + 1 < bytes.size) {
                    val hi = bytes[i].toInt() and 0xFF
                    if (hi == 0x06) utf16BeArabicPairs++
                    i += 2
                }
                if (utf16BeArabicPairs >= 2) {
                    return sanitizeDecoded(String(bytes, Charsets.UTF_16BE))
                }
            }
        }

        // 2. Strict UTF-8 (rejects invalid sequences instead of inserting U+FFFD)
        val utf8 = runCatching {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        }.getOrNull()
        if (utf8 != null && !utf8.contains('\uFFFD')) {
            return sanitizeDecoded(utf8)
        }

        // 3. Single-byte Arabic smartcard encodings: ISO-8859-6 vs Windows-1256 (CP1256)
        // In ISO-8859-6, 0x80..0x9F, 0xDB..0xDF, 0xF3..0xFF are unassigned (produce U+FFFD),
        // and 0xEB..0xF2 are harakat diacritics (whereas in CP1256 0xDD..0xDF & 0xEC..0xED are common letters ف ق ك ى ي).
        val isoDecoded = String(bytes, iso88596)
        val winDecoded = String(bytes, win1256)
        val hasCp1256Indicators = bytes.any { b ->
            val u = b.toInt() and 0xFF
            u in 0x80..0x9F || u in 0xDB..0xDF || u in 0xEB..0xFF
        }
        val chosen = if (isoDecoded.contains('\uFFFD') || hasCp1256Indicators) winDecoded else isoDecoded
        return sanitizeDecoded(chosen)
    }

    private fun sanitizeDecoded(raw: String): String {
        return raw
            .replace("\uFFFD", "")
            .replace(Regex("[\\u0000-\\u001F]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Recursively collects all primitive BER-TLV tag -> byte values inside constructed containers
     * (handles 0x6B, 0x75, 0x61, 0x62, 0x7F61, 0xA0, etc.).
     */
    private fun extractImageDataUrlFromRaw(rawBytes: ByteArray, trace: MutableList<String>): String {
        if (rawBytes.isEmpty()) {
            trace.add("IMG=EMPTY")
            return ""
        }
        // 1. Try JMRTD DG2File (standard ICAO 9303 face container)
        val dg2ImgBytes = runCatching {
            val dg2 = DG2File(ByteArrayInputStream(rawBytes))
            val faceInfo = dg2.faceInfos.firstOrNull()?.faceImageInfos?.firstOrNull()
            faceInfo?.imageInputStream?.let { readAllBytes(it) }
        }.onFailure { e ->
            trace.add("DG2FileErr=${e.javaClass.simpleName}")
        }.getOrNull()

        val candidateBytes = if (dg2ImgBytes != null && dg2ImgBytes.isNotEmpty()) {
            trace.add("DG2Img=${dg2ImgBytes.size}B")
            dg2ImgBytes
        } else {
            val sliced = findImageSlice(rawBytes)
            trace.add("Slice=${sliced?.size ?: 0}B")
            sliced ?: rawBytes
        }

        val hdrHex = candidateBytes.take(8).joinToString("") { "%02X".format(it) }
        trace.add("Hdr=$hdrHex")

        var bitmap: Bitmap? = BitmapFactory.decodeByteArray(candidateBytes, 0, candidateBytes.size)
        if (bitmap == null) {
            bitmap = runCatching { JP2Decoder(candidateBytes).decode() }
                .onFailure { e -> trace.add("JP2Err=${e.javaClass.simpleName}:${e.message?.take(25)}") }
                .getOrNull()
        }
        if (bitmap == null) {
            trace.add("Bmp=NULL")
            return ""
        }

        val maxSide = 260
        val ratio = minOf(maxSide.toFloat() / bitmap.width, maxSide.toFloat() / bitmap.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun findImageSlice(data: ByteArray): ByteArray? {
        for (i in 0 until data.size - 6) {
            // JPEG: FF D8 FF
            if ((data[i].toInt() and 0xFF) == 0xFF &&
                (data[i + 1].toInt() and 0xFF) == 0xD8 &&
                (data[i + 2].toInt() and 0xFF) == 0xFF
            ) {
                return data.copyOfRange(i, data.size)
            }
            // JP2 box: 00 00 00 0C 6A 50
            if (data[i] == 0.toByte() && data[i + 1] == 0.toByte() && data[i + 2] == 0.toByte() &&
                data[i + 3] == 0x0C.toByte() && data[i + 4] == 0x6A.toByte() && data[i + 5] == 0x50.toByte()
            ) {
                return data.copyOfRange(i, data.size)
            }
            // J2K codestream: FF 4F FF 51
            if ((data[i].toInt() and 0xFF) == 0xFF &&
                (data[i + 1].toInt() and 0xFF) == 0x4F &&
                (data[i + 2].toInt() and 0xFF) == 0xFF &&
                (data[i + 3].toInt() and 0xFF) == 0x51
            ) {
                return data.copyOfRange(i, data.size)
            }
        }
        return null
    }

    private fun collectNestedTlv(data: ByteArray, depth: Int = 0): Map<Int, MutableList<ByteArray>> {
        val result = mutableMapOf<Int, MutableList<ByteArray>>()
        if (depth > 4 || data.isEmpty()) return result
        var i = 0

        fun readLength(): Int {
            if (i >= data.size) return -1
            val first = data[i++].toInt() and 0xFF
            if (first == 0x80) return -1
            if (first < 0x80) return first
            val numBytes = first and 0x7F
            if (numBytes > 3 || i + numBytes > data.size) return -1
            var len = 0
            repeat(numBytes) {
                len = (len shl 8) or (data[i++].toInt() and 0xFF)
            }
            return len
        }

        fun readTag(): Pair<Int, Boolean> {
            if (i >= data.size) return 0 to false
            val firstByte = data[i++].toInt() and 0xFF
            if (firstByte == 0x00 || firstByte == 0xFF) return 0 to false
            val isConstructed = (firstByte and 0x20) != 0
            var tag = firstByte
            if ((firstByte and 0x1F) == 0x1F) {
                while (i < data.size) {
                    val next = data[i++].toInt() and 0xFF
                    tag = (tag shl 8) or next
                    if ((next and 0x80) == 0) break
                }
            }
            return tag to isConstructed
        }

        while (i < data.size) {
            val (tag, isConstructed) = readTag()
            if (tag == 0) continue
            val len = readLength()
            if (len < 0 || i + len > data.size) break
            val value = data.copyOfRange(i, i + len)
            i += len
            if (isConstructed) {
                val nested = collectNestedTlv(value, depth + 1)
                nested.forEach { (k, list) ->
                    result.getOrPut(k) { mutableListOf() }.addAll(list)
                }
            } else {
                result.getOrPut(tag) { mutableListOf() }.add(value)
            }
        }
        return result
    }

    private val nin18Regex = Regex("[12]\\d{17}")

    private fun extract18DigitNin(tlv: Map<Int, MutableList<ByteArray>>): String {
        for (tag in listOf(0x5F10, 0x5F03, 0x82, 0x83, 0x86)) {
            tlv[tag]?.forEach { bytes ->
                val text = decodeSmartArabic(bytes).replace("<", "").trim()
                nin18Regex.find(text)?.let { return it.value }
            }
        }
        tlv.values.flatten().forEach { bytes ->
            val text = decodeSmartArabic(bytes).replace("<", "").trim()
            nin18Regex.find(text)?.let { return it.value }
        }
        return ""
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
            .replace(";", ", ")
            .replace(Regex(",\\s*,+"), ", ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', ',')
    }

    private fun bcd4ToIsoDate(bytes: ByteArray, offset: Int): String {
        if (offset + 4 > bytes.size) return ""
        val sb = StringBuilder(8)
        for (k in 0 until 4) {
            val b = bytes[offset + k].toInt() and 0xFF
            sb.append((b shr 4) and 0x0F)
            sb.append(b and 0x0F)
        }
        return parseIsoDateFlexible(sb.toString())
    }

    private fun parseIso18013Demographic5F1F(bytes: ByteArray): Map<String, String> {
        val out = mutableMapOf<String, String>()
        var i = 0
        fun readLenStr(): String? {
            if (i >= bytes.size) return null
            val len = bytes[i++].toInt() and 0xFF
            if (len == 0) return ""
            if (i + len > bytes.size) return null
            val s = decodeSmartArabic(bytes.copyOfRange(i, i + len))
            i += len
            return s
        }

        // ISO/IEC 18013-2 0x5F1F layout:
        // [len][familyName] [len][givenNames] [4B BCD dob] [4B BCD issueDate] [4B BCD expiryDate]
        // [3B country] [len][issuingAuthority] [len][licenseNumber]
        val familyName = readLenStr() ?: return out
        val givenNames = readLenStr() ?: return out
        if (i + 15 > bytes.size) return out
        val dob = bcd4ToIsoDate(bytes, i); i += 4
        val issueDate = bcd4ToIsoDate(bytes, i); i += 4
        val expiryDate = bcd4ToIsoDate(bytes, i); i += 4
        val country = String(bytes.copyOfRange(i, i + 3), Charsets.US_ASCII).trim(); i += 3
        val authority = readLenStr().orEmpty()
        val licenseNum = readLenStr().orEmpty()

        // Sanity check: country should be 3 uppercase letters (e.g. DZA)
        if (country.length == 3 && country.all { it in 'A'..'Z' }) {
            out["lastName"] = familyName
            out["firstName"] = givenNames
            out["birthDate"] = dob
            out["issueDate"] = issueDate
            out["expiryDate"] = expiryDate
            out["country"] = country
            out["issuingAuthority"] = authority
            out["licenseNumber"] = licenseNum
        }
        return out
    }

    private fun parseIsoDateFlexible(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 8 && (digits.startsWith("19") || digits.startsWith("20")) ->
                "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 8)}"
            digits.length == 8 ->
                "${digits.substring(4, 8)}-${digits.substring(2, 4)}-${digits.substring(0, 2)}"
            digits.length == 6 -> MrzHelper.yyMmDdToIso(digits, isBirthDate = false)
            else -> ""
        }
    }

    private fun normalizeLicenseCategory(raw: String): String {
        val up = raw.uppercase().replace(" ", "").trim()
        return when (up) {
            "A1", "A", "B", "BE", "C1", "C1E", "C", "CE", "D", "DE", "F" -> up
            "A2" -> "A"
            "C2" -> "C"
            "E" -> "BE"
            else -> up
        }
    }

    private fun parseFlatTlv(data: ByteArray): Map<Int, MutableList<ByteArray>> {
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

    private fun selectIso18013Applet(cardService: CardService): String? {
        val aids = listOf(
            "EDL-01" to byteArrayOf(0xA0.toByte(), 0x00, 0x00, 0x04, 0x56, 0x45, 0x44, 0x4C, 0x2D, 0x30, 0x31),
            "ISO18013" to byteArrayOf(0xA0.toByte(), 0x00, 0x00, 0x02, 0x48, 0x02, 0x00),
            "ISO18013-01" to byteArrayOf(0xA0.toByte(), 0x00, 0x00, 0x02, 0x48, 0x01, 0x00),
        )
        for ((name, aid) in aids) {
            val resp = runCatching {
                cardService.transmit(CommandAPDU(0x00, 0xA4, 0x04, 0x0C, aid))
            }.getOrNull()
            if (resp != null && resp.sw == 0x9000) return name
        }
        return null
    }

    private fun transmitWrapped(
        cardService: CardService,
        wrapper: SecureMessagingWrapper?,
        apdu: CommandAPDU,
    ): ResponseAPDU {
        if (wrapper == null) return cardService.transmit(apdu)
        val wrapped = wrapper.wrap(apdu)
        val rawResp = cardService.transmit(wrapped)
        return wrapper.unwrap(rawResp)
    }

    private fun readEfSecure(
        cardService: CardService,
        wrapper: SecureMessagingWrapper?,
        fid: Short,
    ): Result<ByteArray> {
        return runCatching {
            val fidBytes = byteArrayOf(
                ((fid.toInt() shr 8) and 0xFF).toByte(),
                (fid.toInt() and 0xFF).toByte(),
            )
            val selResp = transmitWrapped(
                cardService,
                wrapper,
                CommandAPDU(0x00, 0xA4, 0x02, 0x0C, fidBytes),
            )
            if (selResp.sw != 0x9000) {
                throw Exception("SELECT ${"%04X".format(fid.toInt() and 0xFFFF)} SW=${"%04X".format(selResp.sw)}")
            }

            // Read first 4 bytes to determine BER-TLV total length
            val hdrResp = transmitWrapped(
                cardService,
                wrapper,
                CommandAPDU(0x00, 0xB0, 0x00, 0x00, 4),
            )
            if (hdrResp.sw != 0x9000 && hdrResp.sw != 0x6282) {
                throw Exception("READ HDR SW=${"%04X".format(hdrResp.sw)}")
            }
            val hdr = hdrResp.data
            if (hdr.size < 2) return@runCatching hdr

            var idx = 1
            if ((hdr[0].toInt() and 0x1F) == 0x1F && hdr.size > 2) idx = 2
            val lenByte = hdr[idx].toInt() and 0xFF
            val totalLen = when {
                lenByte < 0x80 -> idx + 1 + lenByte
                lenByte == 0x81 && hdr.size > idx + 1 -> idx + 2 + (hdr[idx + 1].toInt() and 0xFF)
                lenByte == 0x82 && hdr.size > idx + 2 -> idx + 3 + (((hdr[idx + 1].toInt() and 0xFF) shl 8) or (hdr[idx + 2].toInt() and 0xFF))
                else -> 1024
            }

            val out = ByteArrayOutputStream()
            out.write(hdr)
            var offset = hdr.size
            while (offset < totalLen) {
                val chunk = minOf(120, totalLen - offset)
                val p1 = (offset shr 8) and 0x7F
                val p2 = offset and 0xFF
                val r = transmitWrapped(
                    cardService,
                    wrapper,
                    CommandAPDU(0x00, 0xB0, p1, p2, chunk),
                )
                if (r.data.isNotEmpty()) {
                    out.write(r.data)
                    offset += r.data.size
                }
                if (r.sw == 0x6282 || r.sw == 0x6B00 || r.data.isEmpty()) break
                if (r.sw != 0x9000) break
            }
            out.toByteArray()
        }
    }

    private fun tryReadEf(
        passportService: PassportService,
        cardService: CardService,
        useDirectSecure: Boolean,
        fid: Short,
    ): Result<ByteArray> {
        if (useDirectSecure) {
            return readEfSecure(cardService, passportService.wrapper, fid)
        }
        return runCatching {
            @Suppress("DEPRECATION")
            val stream = passportService.getInputStream(fid)
            readAllBytes(stream)
        }
    }

    fun readCnibeTag(tag: Tag, mrzKey: MrzBacKey): Result<ScannedCandidate> =
        readCardTag(tag, mrzKey, mrzKey.cardType)

    fun readCardTag(
        tag: Tag,
        mrzKey: MrzBacKey,
        expectedCardType: String = mrzKey.cardType,
    ): Result<ScannedCandidate> {
        val trace = mutableListOf<String>()
        return try {
            val isoDep = IsoDep.get(tag)
                ?: return Result.failure(Exception("Carte non compatible IsoDep / NFC"))
            isoDep.timeout = 12000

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

            var selectedApplet: String? = null
            if (expectedCardType == "driving_license") {
                selectedApplet = selectIso18013Applet(cardService)
            }
            if (selectedApplet == null) {
                val icaoOk = runCatching {
                    passportService.sendSelectApplet(false)
                    true
                }.getOrDefault(false)
                if (icaoOk) selectedApplet = "ICAO"
            }
            if (selectedApplet == null && expectedCardType != "driving_license") {
                selectedApplet = selectIso18013Applet(cardService)
            }
            trace.add("AID=${selectedApplet ?: "NONE"}")

            if (selectedApplet == null) {
                runCatching { passportService.close() }
                runCatching { cardService.close() }
                return Result.failure(Exception("Application NFC de la carte introuvable"))
            }

            val bacKey = BACKey(mrzKey.documentNumber, mrzKey.birthDateYYMMDD, mrzKey.expiryDateYYMMDD)

            // Try PACE first on ICAO cards if EF.CardAccess (0x011C) is present; skip on ISO 18013-2 driving licenses (use BAC directly)
            var paceSucceeded = false
            var paceErr: Throwable? = null
            if (selectedApplet == "ICAO") {
                paceErr = runCatching {
                    @Suppress("DEPRECATION")
                    val cardAccessStream = passportService.getInputStream(PassportService.EF_CARD_ACCESS)
                    val cardAccess = CardAccessFile(cardAccessStream)
                    val paceInfo = cardAccess.securityInfos.filterIsInstance<PACEInfo>().firstOrNull()
                    if (paceInfo != null) {
                        val paceKey = PACEKeySpec.createMRZKey(bacKey)
                        passportService.doPACE(
                            paceKey,
                            paceInfo.objectIdentifier,
                            PACEInfo.toParameterSpec(paceInfo.parameterId),
                            null,
                        )
                        paceSucceeded = true
                    }
                }.exceptionOrNull()
            }
            trace.add("PACE=${if (selectedApplet != "ICAO") "SKIP" else if (paceSucceeded) "OK" else (paceErr?.javaClass?.simpleName ?: "NO_INFO")}")

            if (!paceSucceeded) {
                val bacRes = runCatching { passportService.doBAC(bacKey) }
                if (bacRes.isFailure) {
                    val e = bacRes.exceptionOrNull()!!
                    trace.add("BAC=ERR(${e.message})")
                    Log.w("KrenoNfc", trace.joinToString(" | "))
                    runCatching { passportService.close() }
                    runCatching { cardService.close() }
                    return Result.failure(Exception("BAC échoué (${trace.joinToString(" | ")})"))
                }
                trace.add("BAC=OK")
            } else {
                runCatching { passportService.sendSelectApplet(true) }
            }

            // Try ISO 18013-2 EF.DG1 (0x0001) and ICAO EF.DG1 (0x0101)
            // Note: When we selected an ISO 18013 AID directly on cardService, JMRTD's PassportService
            // keeps isAppletSelected=false and routes getInputStream() to rootFileSystem (unencrypted!).
            // Using readEfSecure() with passportService.wrapper ensures Secure Messaging is applied.
            val useDirectSecure = selectedApplet != "ICAO"
            val dg1Fids = if (useDirectSecure) {
                listOf(0x0001.toShort() to "0001")
            } else {
                listOf(PassportService.EF_DG1 to "0101")
            }
            var rawDg1: ByteArray? = null
            var dg1Source = ""
            for ((fid, label) in dg1Fids) {
                val r = tryReadEf(passportService, cardService, useDirectSecure, fid)
                if (r.isSuccess && r.getOrNull()?.isNotEmpty() == true) {
                    rawDg1 = r.getOrThrow()
                    dg1Source = label
                    trace.add("DG1($label)=OK(${rawDg1.size}B)")
                    break
                } else {
                    trace.add("DG1($label)=ERR(${r.exceptionOrNull()?.message?.take(60)})")
                }
            }

            if (rawDg1 == null) {
                // Probe EF.COM (011E / 001E) for diagnostics
                val com1 = tryReadEf(passportService, cardService, useDirectSecure, PassportService.EF_COM)
                val com2 = tryReadEf(passportService, cardService, useDirectSecure, 0x001E.toShort())
                trace.add("COM(011E)=${if (com1.isSuccess) "OK(${com1.getOrNull()?.size}B)" else "ERR"}")
                trace.add("COM(001E)=${if (com2.isSuccess) "OK(${com2.getOrNull()?.size}B)" else "ERR"}")
                val msg = trace.joinToString(" | ")
                Log.w("KrenoNfc", msg)
                runCatching { passportService.close() }
                runCatching { cardService.close() }
                return Result.failure(Exception("Lecture DG1 refusée [$msg]"))
            }

            var firstName = mrzKey.firstName
            var lastName = mrzKey.lastName
            var firstNameAr = ""
            var lastNameAr = ""
            var nin = if (mrzKey.optionalNin.length >= 14) mrzKey.optionalNin else ""
            var birthDate = MrzHelper.yyMmDdToIso(mrzKey.birthDateYYMMDD, isBirthDate = true)
            var gender = mrzKey.gender.ifEmpty { "Homme" }
            var licenseNumber = mrzKey.documentNumber
            var issuingAuthority = ""
            val heldLicenses = mutableListOf<HeldLicenseDraft>()

            var defaultIssueDate = ""
            var defaultExpiryDate = MrzHelper.yyMmDdToIso(mrzKey.expiryDateYYMMDD, isBirthDate = false)

            val isIso18013Dg1 = rawDg1.isNotEmpty() && (rawDg1[0].toInt() and 0xFF) == 0x61
            if (isIso18013Dg1) {
                val outer = parseFlatTlv(rawDg1)
                val dg1InnerBytes = outer[0x61]?.firstOrNull() ?: rawDg1
                val dg1Fields = parseFlatTlv(dg1InnerBytes)

                // 1. Mandatory demographic data (0x5F1F): packed binary ISO 18013-2 format
                val demoBytes = dg1Fields[0x5F1F]?.firstOrNull()
                if (demoBytes != null && demoBytes.isNotEmpty()) {
                    val packed = parseIso18013Demographic5F1F(demoBytes)
                    if (packed.isNotEmpty()) {
                        packed["firstName"]?.takeIf { it.isNotBlank() }?.let { v ->
                            if (arabicCharRegex.containsMatchIn(v)) firstNameAr = v else firstName = v
                        }
                        packed["lastName"]?.takeIf { it.isNotBlank() }?.let { v ->
                            if (arabicCharRegex.containsMatchIn(v)) lastNameAr = v else lastName = v
                        }
                        packed["birthDate"]?.takeIf { it.isNotBlank() }?.let { birthDate = it }
                        packed["issueDate"]?.takeIf { it.isNotBlank() }?.let { defaultIssueDate = it }
                        packed["expiryDate"]?.takeIf { it.isNotBlank() }?.let { defaultExpiryDate = it }
                        packed["issuingAuthority"]?.takeIf { it.isNotBlank() }?.let { issuingAuthority = it }
                        packed["licenseNumber"]?.takeIf { it.isNotBlank() }?.let { licenseNumber = it }
                    } else {
                        // Fallback if card uses nested TLVs inside 0x5F1F
                        val subTlv = runCatching { parseFlatTlv(demoBytes) }.getOrNull().orEmpty()
                        subTlv[0x5F04]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { v ->
                            if (arabicCharRegex.containsMatchIn(v)) lastNameAr = v else lastName = v
                        }
                        subTlv[0x5F05]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { v ->
                            if (arabicCharRegex.containsMatchIn(v)) firstNameAr = v else firstName = v
                        }
                        subTlv[0x5F06]?.firstOrNull()?.let { parseIsoDateFlexible(decodeSmartArabic(it)) }?.takeIf { it.isNotBlank() }?.let { birthDate = it }
                        subTlv[0x5F0A]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { issuingAuthority = it }
                        subTlv[0x5F0E]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { licenseNumber = it }
                    }
                    // Check for 18-digit NIN anywhere inside DG1 nested TLVs
                    val dg1Nin = extract18DigitNin(dg1Fields)
                    if (dg1Nin.isNotBlank()) nin = dg1Nin
                }

                // 2. Categories of vehicles (0x7F63 -> repeating 0x87 semicolon-separated blocks)
                val catContainers = dg1Fields[0x7F63].orEmpty()
                for (container in catContainers) {
                    val catTlv = parseFlatTlv(container)
                    val entries87 = catTlv[0x87].orEmpty()
                    if (entries87.isNotEmpty()) {
                        for (entryBytes in entries87) {
                            val parts = decodeSmartArabic(entryBytes).split(";")
                            val catNorm = normalizeLicenseCategory(parts.getOrNull(0).orEmpty())
                            if (catNorm in setOf("A1", "A", "B", "BE", "C1", "C1E", "C", "CE", "D", "DE", "F")) {
                                val issueDate = parseIsoDateFlexible(parts.getOrNull(1).orEmpty()).ifBlank { defaultIssueDate }
                                val expDate = parseIsoDateFlexible(parts.getOrNull(2).orEmpty()).ifBlank { defaultExpiryDate }
                                heldLicenses.add(
                                    HeldLicenseDraft(
                                        category = catNorm,
                                        licenseNumber = licenseNumber,
                                        obtainedDate = issueDate,
                                        expiryDate = expDate,
                                        issuingAuthority = issuingAuthority,
                                    )
                                )
                            }
                        }
                    } else {
                        val catRaw = catTlv[0x80]?.firstOrNull()?.let { decodeSmartArabic(it) }
                            ?: catTlv[0x5F01]?.firstOrNull()?.let { decodeSmartArabic(it) }
                            ?: decodeSmartArabic(container).takeWhile { it.isLetterOrDigit() }
                        val catNorm = normalizeLicenseCategory(catRaw)
                        if (catNorm in setOf("A1", "A", "B", "BE", "C1", "C1E", "C", "CE", "D", "DE", "F")) {
                            val issueRaw = catTlv[0x81]?.firstOrNull()?.let { decodeSmartArabic(it) }
                                ?: catTlv[0x5F0B]?.firstOrNull()?.let { decodeSmartArabic(it) }
                                ?: ""
                            val expRaw = catTlv[0x82]?.firstOrNull()?.let { decodeSmartArabic(it) }
                                ?: catTlv[0x5F0C]?.firstOrNull()?.let { decodeSmartArabic(it) }
                                ?: ""
                            heldLicenses.add(
                                HeldLicenseDraft(
                                    category = catNorm,
                                    licenseNumber = licenseNumber,
                                    obtainedDate = parseIsoDateFlexible(issueRaw).ifBlank { defaultIssueDate },
                                    expiryDate = parseIsoDateFlexible(expRaw).ifBlank { defaultExpiryDate },
                                    issuingAuthority = issuingAuthority,
                                )
                            )
                        }
                    }
                }
            } else {
                val dg1 = DG1File(ByteArrayInputStream(rawDg1))
                val mrz = dg1.mrzInfo
                firstName = mrz.secondaryIdentifier?.replace("<", " ")?.trim().orEmpty().ifEmpty { firstName }
                lastName = mrz.primaryIdentifier?.replace("<", " ")?.trim().orEmpty().ifEmpty { lastName }
                val mrzPersonal = mrz.personalNumber?.replace("<", "")?.trim().orEmpty()
                val mrzNin18 = nin18Regex.find(mrzPersonal)?.value
                if (mrzNin18 != null) {
                    nin = mrzNin18
                } else if (mrzPersonal.length >= 14 && nin.isBlank()) {
                    nin = mrzPersonal
                }
                val rawBirth = mrz.dateOfBirth.orEmpty()
                if (rawBirth.length == 6) {
                    birthDate = MrzHelper.yyMmDdToIso(rawBirth, isBirthDate = true)
                }
                val genderStr = mrz.gender?.toString().orEmpty()
                if (genderStr.isNotBlank()) {
                    gender = if (genderStr.startsWith("F", ignoreCase = true)) "Femme" else "Homme"
                }
                val docNumFromMrz = mrz.documentNumber?.replace("<", "")?.trim().orEmpty()
                if (docNumFromMrz.isNotBlank()) {
                    licenseNumber = docNumFromMrz
                }
            }

            // Read optional holder info:
            // - ISO 18013-2 EF.DG2 (0x0002) & EF.DG3 (0x0003): gender (0x80), birthPlace (0x84 / 0x5F11), address (0x85 / 0x5F42), NIN (0x5F10 / 0x5F03 / 0x82 / 0x83)
            // - ICAO/ISO EF.DG11 (0x010B / 0x000B): NIN (0x5F10), birthPlace (0x5F11), address (0x5F42)
            var birthPlace = ""
            var address = ""
            val probeFids = if (useDirectSecure) {
                listOf(0x0002.toShort(), 0x000B.toShort(), 0x0003.toShort())
            } else {
                listOf(PassportService.EF_DG11, PassportService.EF_DG13)
            }

            fun cleanArabicOnly(s: String): String {
                return s.replace(Regex("[^\\u0600-\\u06FF\\s-]"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            }

            fun extractArabicChunks(rawText: String): List<String> {
                return rawText
                    .split(Regex("<<|<|,|،|;|\\/"))
                    .map { it.trim() }
                    .filter { arabicCharRegex.containsMatchIn(it) }
                    .map { cleanArabicOnly(it) }
                    .filter { it.isNotBlank() }
            }

            fun extractLatinChunks(rawText: String): List<String> {
                return rawText
                    .split(Regex("<<|<|,|،|;|\\/"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !arabicCharRegex.containsMatchIn(it) && it.any { ch -> ch in 'A'..'Z' || ch in 'a'..'z' } }
                    .map { it.uppercase().replace(Regex("\\s+"), " ").trim() }
            }

            val normLastLatin = lastName.uppercase().replace(Regex("\\s+"), " ").trim()
            val normFirstLatin = firstName.uppercase().replace(Regex("\\s+"), " ").trim()
            val unmatchedArabicChunks = mutableListOf<String>()

            for (fid in probeFids) {
                runCatching {
                    val fidHex = "%04X".format(fid.toInt() and 0xFFFF)
                    val efRes = tryReadEf(passportService, cardService, useDirectSecure, fid)
                    val raw = efRes.getOrNull()?.takeIf { it.isNotEmpty() }
                    if (raw == null) {
                        trace.add("EF($fidHex)=ERR(${efRes.exceptionOrNull()?.message?.take(30)})")
                        return@runCatching
                    }
                    val tlv = collectNestedTlv(raw)
                    val tagList = tlv.keys.joinToString(",") { "%X".format(it) }
                    trace.add("EF($fidHex)=OK(${raw.size}B tags=$tagList)")

                    // 1. Parse raw TLV with smart Arabic decoding FIRST (before JMRTD DG11File, which forces UTF-8 and produces U+FFFD on ISO-8859-6/CP1256)
                    val foundNin = extract18DigitNin(tlv)
                    if (foundNin.length == 18) {
                        nin = foundNin
                    } else if (nin.isBlank()) {
                        val fallbackNin = tlv[0x5F10]?.firstOrNull()?.let { decodeSmartArabic(it) }
                            ?.replace("<", "")?.trim().orEmpty()
                        if (fallbackNin.length >= 14) nin = fallbackNin
                    }

                    // 2a. Explicit Arabic Surname (0x5F04) / Given Name (0x5F05) tags
                    if (lastNameAr.isBlank()) {
                        tlv[0x5F04]?.forEach { b ->
                            val ar = extractArabicChunks(decodeSmartArabic(b)).firstOrNull().orEmpty()
                            if (ar.isNotBlank() && lastNameAr.isBlank()) lastNameAr = ar
                        }
                    }
                    if (firstNameAr.isBlank()) {
                        tlv[0x5F05]?.forEach { b ->
                            val ar = extractArabicChunks(decodeSmartArabic(b)).firstOrNull().orEmpty()
                            if (ar.isNotBlank() && firstNameAr.isBlank()) firstNameAr = ar
                        }
                    }

                    // 2b. Bilingual full/other name tags (0x5F0E, 0x5F0F) across ALL occurrences.
                    // Algerian CNIBE often stores bilingual pairs like "SAI<<ساعي" and "MERZAK<<مرزاق".
                    // Match Latin chunk against lastName/firstName to guarantee exact placement!
                    for (nameTag in listOf(0x5F0E, 0x5F0F)) {
                        for (entryBytes in tlv[nameTag].orEmpty()) {
                            val decoded = decodeSmartArabic(entryBytes)
                            val arChunks = extractArabicChunks(decoded)
                            if (arChunks.isEmpty()) continue
                            val latChunks = extractLatinChunks(decoded)

                            if (arChunks.size == 1 && latChunks.isNotEmpty()) {
                                val lat = latChunks.joinToString(" ")
                                val matchesLast = normLastLatin.isNotBlank() && (lat == normLastLatin || lat.contains(normLastLatin) || normLastLatin.contains(lat))
                                val matchesFirst = normFirstLatin.isNotBlank() && (lat == normFirstLatin || lat.contains(normFirstLatin) || normFirstLatin.contains(lat))
                                when {
                                    matchesLast && !matchesFirst && lastNameAr.isBlank() -> lastNameAr = arChunks[0]
                                    matchesFirst && !matchesLast && firstNameAr.isBlank() -> firstNameAr = arChunks[0]
                                    else -> unmatchedArabicChunks.add(arChunks[0])
                                }
                            } else {
                                unmatchedArabicChunks.addAll(arChunks)
                            }
                        }
                    }

                    // Fill any still-blank Arabic name slots from ordered unmatched Arabic chunks (ICAO order: Surname, then Given Name)
                    val distinctUnmatched = unmatchedArabicChunks
                        .filter { it != lastNameAr && it != firstNameAr }
                        .distinct()
                    if (lastNameAr.isBlank() && distinctUnmatched.isNotEmpty()) {
                        val firstChunk = distinctUnmatched[0]
                        if (distinctUnmatched.size >= 2) {
                            lastNameAr = firstChunk
                            if (firstNameAr.isBlank()) firstNameAr = distinctUnmatched[1]
                        } else {
                            val tokens = firstChunk.split(Regex("\\s+")).filter { it.isNotBlank() }
                            if (tokens.size >= 2 && firstNameAr.isBlank()) {
                                lastNameAr = tokens.first()
                                firstNameAr = tokens.drop(1).joinToString(" ")
                            } else {
                                lastNameAr = firstChunk
                            }
                        }
                    } else if (firstNameAr.isBlank() && distinctUnmatched.isNotEmpty()) {
                        firstNameAr = distinctUnmatched[0]
                    }

                    tlv[0x80]?.firstOrNull()?.let { gBytes ->
                        val gInt = gBytes.firstOrNull()?.toInt()
                        val gStr = decodeSmartArabic(gBytes).uppercase()
                        when {
                            gInt == 1 || gStr == "M" || gStr == "1" -> gender = "Homme"
                            gInt == 2 || gStr == "F" || gStr == "2" -> gender = "Femme"
                        }
                    }

                    if (birthPlace.isBlank()) {
                        for (bpTag in listOf(0x84, 0x5F11, 0x5F07, 0x5F08)) {
                            val candidateBp = tlv[bpTag]
                                ?.map { cleanSeparators(decodeSmartArabic(it)) }
                                ?.filter { it.isNotBlank() }
                                ?.joinToString(", ")
                                .orEmpty()
                            if (candidateBp.isNotBlank()) {
                                birthPlace = candidateBp
                                break
                            }
                        }
                    }

                    if (address.isBlank()) {
                        for (addrTag in listOf(0x85, 0x5F42, 0x5F09)) {
                            val candidateAddr = tlv[addrTag]
                                ?.map { cleanSeparators(decodeSmartArabic(it)) }
                                ?.filter { it.isNotBlank() }
                                ?.joinToString(", ")
                                .orEmpty()
                            if (candidateAddr.isNotBlank()) {
                                address = candidateAddr
                                break
                            }
                        }
                    }

                    // 2. Fallback to standard JMRTD DG11File ONLY for fields still blank and without U+FFFD
                    runCatching {
                        val dg11 = DG11File(ByteArrayInputStream(raw))
                        val jNin = dg11.personalNumber?.replace("<", "")?.trim().orEmpty()
                        if (nin.length != 18 && jNin.length == 18) nin = jNin
                        if (birthPlace.isBlank()) {
                            val jBp = dg11.placeOfBirth?.filter { it.isNotBlank() && !it.contains('\uFFFD') }?.joinToString(", ").orEmpty()
                            if (jBp.isNotBlank()) birthPlace = cleanSeparators(jBp)
                        }
                        if (address.isBlank()) {
                            val jAddr = dg11.permanentAddress?.filter { it.isNotBlank() && !it.contains('\uFFFD') }?.joinToString(", ").orEmpty()
                            if (jAddr.isNotBlank()) address = cleanSeparators(jAddr)
                        }
                    }
                }
            }

            // Read biometric face photo (ICAO EF.DG2 0x0102 or ISO 18013-2 EF.DG6 0x0006)
            var photoBase64 = ""
            val photoFids = if (useDirectSecure) {
                listOf(0x0006.toShort())
            } else {
                listOf(PassportService.EF_DG2)
            }
            for (pfid in photoFids) {
                val pfidHex = "%04X".format(pfid.toInt() and 0xFFFF)
                val photoRes = tryReadEf(passportService, cardService, useDirectSecure, pfid)
                val rawPhoto = photoRes.getOrNull()?.takeIf { it.isNotEmpty() }
                if (rawPhoto == null) {
                    trace.add("Photo($pfidHex)=ERR(${photoRes.exceptionOrNull()?.message?.take(30)})")
                    continue
                }
                trace.add("Photo($pfidHex)=${rawPhoto.size}B")
                val encoded = runCatching { extractImageDataUrlFromRaw(rawPhoto, trace) }.getOrDefault("")
                if (encoded.isNotBlank()) {
                    photoBase64 = encoded
                    break
                }
            }

            // If this was a driving license scan without explicit 0x7F63 category blocks,
            // pre-seed an entry with the license number & dates so the user only picks the category.
            if (expectedCardType == "driving_license" && heldLicenses.isEmpty() && licenseNumber.isNotBlank()) {
                heldLicenses.add(
                    HeldLicenseDraft(
                        category = "B",
                        licenseNumber = licenseNumber,
                        obtainedDate = defaultIssueDate,
                        expiryDate = defaultExpiryDate,
                        issuingAuthority = issuingAuthority,
                    )
                )
            }

            Log.w(
                "KrenoNfc",
                "Parsed ($selectedApplet): name=$firstName $lastName ar=$lastNameAr/$firstNameAr dob=$birthDate nin=$nin bp=$birthPlace photo=${photoBase64.length} | ${trace.joinToString(" | ")}"
            )

            runCatching { passportService.close() }
            runCatching { cardService.close() }

            Result.success(
                ScannedCandidate(
                    nin = nin,
                    firstName = firstName,
                    lastName = lastName,
                    firstNameAr = firstNameAr,
                    lastNameAr = lastNameAr,
                    birthDate = birthDate,
                    gender = gender,
                    birthPlace = birthPlace,
                    address = address,
                    cardType = expectedCardType,
                    heldLicenses = heldLicenses,
                    photoBase64 = photoBase64,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
