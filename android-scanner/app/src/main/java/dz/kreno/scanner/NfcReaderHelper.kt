package dz.kreno.scanner

import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.util.Log
import net.sf.scuba.smartcards.CardService
import net.sf.scuba.smartcards.CommandAPDU
import net.sf.scuba.smartcards.ResponseAPDU
import org.jmrtd.BACKey
import org.jmrtd.PACEKeySpec
import org.jmrtd.PassportService
import org.jmrtd.lds.CardAccessFile
import org.jmrtd.lds.PACEInfo
import org.jmrtd.lds.icao.DG1File
import org.jmrtd.protocol.SecureMessagingWrapper
import java.io.ByteArrayInputStream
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
                val chunk = minOf(200, totalLen - offset)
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

            // Try PACE first if EF.CardAccess (0x011C) is present; otherwise use BAC
            var paceSucceeded = false
            val paceErr = runCatching {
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
            trace.add("PACE=${if (paceSucceeded) "OK" else (paceErr?.javaClass?.simpleName ?: "NO_INFO")}")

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
                listOf(0x0001.toShort() to "0001", PassportService.EF_DG1 to "0101")
            } else {
                listOf(PassportService.EF_DG1 to "0101", 0x0001.toShort() to "0001")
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
            var nin = mrzKey.optionalNin.ifEmpty { mrzKey.documentNumber }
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
                        packed["firstName"]?.takeIf { it.isNotBlank() }?.let { firstName = it }
                        packed["lastName"]?.takeIf { it.isNotBlank() }?.let { lastName = it }
                        packed["birthDate"]?.takeIf { it.isNotBlank() }?.let { birthDate = it }
                        packed["issueDate"]?.takeIf { it.isNotBlank() }?.let { defaultIssueDate = it }
                        packed["expiryDate"]?.takeIf { it.isNotBlank() }?.let { defaultExpiryDate = it }
                        packed["issuingAuthority"]?.takeIf { it.isNotBlank() }?.let { issuingAuthority = it }
                        packed["licenseNumber"]?.takeIf { it.isNotBlank() }?.let { licenseNumber = it }
                    } else {
                        // Fallback if card uses nested TLVs inside 0x5F1F
                        val subTlv = runCatching { parseFlatTlv(demoBytes) }.getOrNull().orEmpty()
                        subTlv[0x5F04]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { lastName = it }
                        subTlv[0x5F05]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { firstName = it }
                        subTlv[0x5F06]?.firstOrNull()?.let { parseIsoDateFlexible(decodeSmartArabic(it)) }?.takeIf { it.isNotBlank() }?.let { birthDate = it }
                        subTlv[0x5F0A]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { issuingAuthority = it }
                        subTlv[0x5F0E]?.firstOrNull()?.let { decodeSmartArabic(it) }?.takeIf { it.isNotBlank() }?.let { licenseNumber = it }
                    }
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
                nin = mrz.personalNumber?.replace("<", "")?.trim()?.ifEmpty { null }
                    ?: mrz.documentNumber?.replace("<", "")?.trim().orEmpty().ifEmpty { nin }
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
            // - ISO 18013-2 EF.DG2 (0x0002, tag 0x6B): gender (0x80), birthPlace (0x84), address (0x85)
            // - ICAO/ISO EF.DG11 (0x010B / 0x000B, tag 0x6B): NIN (0x5F10), birthPlace (0x5F11), address (0x5F42)
            var birthPlace = ""
            var address = ""
            if (useDirectSecure) {
                runCatching {
                    val rawDg2 = tryReadEf(passportService, cardService, true, 0x0002.toShort())
                        .getOrNull()?.takeIf { it.isNotEmpty() } ?: return@runCatching
                    val tlv2 = parseDg11RawTlv(rawDg2)
                    tlv2[0x80]?.firstOrNull()?.firstOrNull()?.toInt()?.let { g ->
                        if (g == 1) gender = "Homme" else if (g == 2) gender = "Femme"
                    }
                    tlv2[0x84]?.firstOrNull()?.let { cleanSeparators(decodeSmartArabic(it)) }
                        ?.takeIf { it.isNotBlank() }?.let { birthPlace = it }
                    tlv2[0x85]?.firstOrNull()?.let { cleanSeparators(decodeSmartArabic(it)) }
                        ?.takeIf { it.isNotBlank() }?.let { address = it }
                }
            }
            runCatching {
                val dg11Fids = if (dg1Source == "0001") {
                    listOf(0x000B.toShort(), PassportService.EF_DG11)
                } else {
                    listOf(PassportService.EF_DG11, 0x000B.toShort())
                }
                val rawDg11 = dg11Fids.firstNotNullOfOrNull { fid ->
                    tryReadEf(passportService, cardService, useDirectSecure, fid).getOrNull()?.takeIf { it.isNotEmpty() }
                } ?: return@runCatching
                val tlv = parseDg11RawTlv(rawDg11)

                val dg11Nin = tlv[0x5F10]?.firstOrNull()?.let { decodeSmartArabic(it) }
                    ?.replace("<", "")?.trim().orEmpty()
                if (dg11Nin.length > nin.length) {
                    nin = dg11Nin
                }

                if (birthPlace.isBlank()) {
                    birthPlace = tlv[0x5F11]
                        ?.map { cleanSeparators(decodeSmartArabic(it)) }
                        ?.filter { it.isNotBlank() }
                        ?.joinToString(", ")
                        .orEmpty()
                }

                if (address.isBlank()) {
                    address = tlv[0x5F42]
                        ?.map { cleanSeparators(decodeSmartArabic(it)) }
                        ?.filter { it.isNotBlank() }
                        ?.joinToString(", ")
                        .orEmpty()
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

            Log.d(
                "KrenoNfc",
                "Parsed ($selectedApplet): name=$firstName $lastName dob=$birthDate nin=$nin auth=$issuingAuthority cats=${heldLicenses.map { "${it.category}:${it.obtainedDate}" }}"
            )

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
                    cardType = expectedCardType,
                    heldLicenses = heldLicenses,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
