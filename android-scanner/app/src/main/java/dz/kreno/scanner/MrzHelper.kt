package dz.kreno.scanner

import java.util.Calendar

data class MrzBacKey(
    val documentNumber: String,
    val birthDateYYMMDD: String,
    val expiryDateYYMMDD: String,
    val optionalNin: String = "",
    val gender: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val cardType: String = "cnibe",
)

object MrzHelper {
    fun yyMmDdToIso(yyMmDd: String, isBirthDate: Boolean): String {
        val clean = yyMmDd.filter { it.isDigit() }
        if (clean.length != 6) return "2000-01-01"
        val yy = clean.substring(0, 2).toInt()
        val mm = clean.substring(2, 4)
        val dd = clean.substring(4, 6)
        val currentTwoDigitYear = Calendar.getInstance().get(Calendar.YEAR) % 100
        val century = if (isBirthDate) {
            if (yy > currentTwoDigitYear) 1900 else 2000
        } else {
            2000
        }
        return "${century + yy}-$mm-$dd"
    }

    private fun fixDigits(s: String): String {
        return s.map { ch ->
            when (ch) {
                'O', 'Q', 'D' -> '0'
                'I', 'L', '|' -> '1'
                'Z' -> '2'
                'S' -> '5'
                'G' -> '6'
                'B' -> '8'
                else -> ch
            }
        }.joinToString("")
    }

    private fun mrzCheckDigit(field: String): Char {
        val weights = intArrayOf(7, 3, 1)
        var sum = 0
        for (i in field.indices) {
            val ch = field[i]
            val v = when (ch) {
                '<' -> 0
                in '0'..'9' -> ch - '0'
                in 'A'..'Z' -> ch - 'A' + 10
                else -> 0
            }
            sum += v * weights[i % 3]
        }
        return ('0' + (sum % 10))
    }

    private fun isValidYyMmDd(s: String): Boolean {
        if (s.length != 6 || !s.all { it.isDigit() }) return false
        val mm = s.substring(2, 4).toIntOrNull() ?: return false
        val dd = s.substring(4, 6).toIntOrNull() ?: return false
        return mm in 1..12 && dd in 1..31
    }

    /**
     * Parses TD1 3-line MRZ from live ML Kit OCR output on Algerian CNIBE or Biometric Driving License:
     * Line 1: IDDZA<docNum9><chk><optionalNin...> or D<DZA<docNum9><chk>... / DLDZA...
     * Line 2: <dob6><chk><sex1><exp6><chk>DZA...
     * Line 3: LAST<<FIRST<<<
     */
    fun parseTd1FromOcr(rawText: String): MrzBacKey? {
        val lines = rawText.uppercase()
            .replace(" ", "")
            .replace("«", "<")
            .replace("‹", "<")
            .replace("(", "<")
            .replace("[", "<")
            .lines()
            .map { it.trim() }
            .filter { it.length >= 16 }

        val line2Regex = Regex("([0-9OQDILZSBG]{6})([0-9OQDILZSBG])([MF<])([0-9OQDILZSBG]{6})([0-9OQDILZSBG])")

        for (i in 0 until lines.size - 1) {
            val l1 = lines[i]
            val l2 = lines[i + 1]
            val dzaIdx = l1.indexOf("DZA")
            val isDrivingLicense = l1.startsWith("DL") || l1.startsWith("D<") || l1.startsWith("DC") ||
                l1.startsWith("D1") || l1.startsWith("D2") || l1.startsWith("DF")
            val startsId = l1.startsWith("ID") || l1.startsWith("I<") || l1.startsWith("1D") ||
                isDrivingLicense || (dzaIdx in 1..4)
            if (startsId && l2.length >= 15) {
                val docStart = if (dzaIdx in 1..4) dzaIdx + 3 else 5
                val rawDocSlice = l1.substring(docStart, minOf(docStart + 9, l1.length))
                val docChkRaw = l1.getOrNull(docStart + 9)
                val docNum = if (isDrivingLicense) rawDocSlice.replace("<", "").trim() else fixDigits(rawDocSlice.replace("<", "").trim())

                val m2 = line2Regex.find(l2) ?: continue
                val dob = fixDigits(m2.groupValues[1])
                val dobChk = fixDigits(m2.groupValues[2]).firstOrNull() ?: continue
                val sexChar = m2.groupValues[3].firstOrNull() ?: 'M'
                val exp = fixDigits(m2.groupValues[4])
                val expChk = fixDigits(m2.groupValues[5]).firstOrNull() ?: continue

                // Verify ICAO 7-3-1 check digits on DOB and Expiry (and DocNum if present) so OCR typos never trigger BAC failure
                val dobOk = isValidYyMmDd(dob) && mrzCheckDigit(dob) == dobChk
                val expOk = isValidYyMmDd(exp) && mrzCheckDigit(exp) == expChk
                val docOk = docChkRaw == null || mrzCheckDigit(rawDocSlice) == fixDigits(docChkRaw.toString()).firstOrNull()

                if (docNum.length >= 6 && dobOk && expOk && docOk) {
                    val ninCandidate = fixDigits(l1.drop(docStart + 10).replace("<", "")).filter { it.isDigit() }
                    val gender = if (sexChar == 'F') "Femme" else "Homme"

                    var lastName = ""
                    var firstName = ""
                    val l3 = lines.getOrNull(i + 2)
                    if (l3 != null && l3.contains("<<")) {
                        val parts = l3.split("<<", limit = 2)
                        lastName = parts[0].replace("<", " ").trim()
                        firstName = parts.getOrNull(1)?.replace("<", " ")?.trim().orEmpty()
                    }

                    return MrzBacKey(
                        documentNumber = docNum,
                        birthDateYYMMDD = dob,
                        expiryDateYYMMDD = exp,
                        optionalNin = ninCandidate,
                        gender = gender,
                        firstName = firstName,
                        lastName = lastName,
                        cardType = if (isDrivingLicense) "driving_license" else "cnibe",
                    )
                }
            }
        }
        return null
    }
}
