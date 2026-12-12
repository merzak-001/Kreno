package dz.kreno.scanner

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SupabaseClient {
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayIso(): String = isoDateFormat.format(Date())

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun request(
        method: String,
        path: String,
        accessToken: String? = null,
        body: String? = null,
        prefer: String? = null,
    ): Pair<Int, String> {
        val url = URL("${BuildConfig.SUPABASE_URL}$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY)
            if (accessToken != null) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            setRequestProperty("Content-Type", "application/json")
            if (prefer != null) {
                setRequestProperty("Prefer", prefer)
            }
            connectTimeout = 12000
            readTimeout = 12000
            if (body != null) {
                doOutput = true
            }
        }
        if (body != null) {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
        return code to text
    }

    fun login(email: String, password: String): Result<SupabaseSession> {
        return try {
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .toString()
            val (code, text) = request("POST", "/auth/v1/token?grant_type=password", body = payload)
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(text).optString("error_description") }
                    .getOrNull()?.ifEmpty { "Identifiants invalides ($code)" }
                    ?: "Erreur connexion ($code)"
                return Result.failure(Exception(msg))
            }

            val json = JSONObject(text)
            val token = json.getString("access_token")
            val refreshToken = json.optString("refresh_token", "")
            val user = json.getJSONObject("user")
            val appMeta = user.optJSONObject("app_metadata")
            val userMeta = user.optJSONObject("user_metadata")
            val schoolId = appMeta?.optString("school_id")?.ifEmpty { null }
                ?: userMeta?.optString("school_id")?.ifEmpty { null }
                ?: ""
            val role = appMeta?.optString("role")?.ifEmpty { null }
                ?: userMeta?.optString("role")?.ifEmpty { null }
                ?: "owner"

            if (schoolId.isEmpty()) {
                return Result.failure(Exception("Ce compte n'a pas de school_id associé."))
            }

            Result.success(
                SupabaseSession(
                    accessToken = token,
                    refreshToken = refreshToken,
                    email = user.optString("email", email),
                    schoolId = schoolId,
                    role = role,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun refreshSession(refreshToken: String): Result<SupabaseSession> {
        if (refreshToken.isBlank()) return Result.failure(Exception("Session expirée (401)"))
        return try {
            val payload = JSONObject().put("refresh_token", refreshToken).toString()
            val (code, text) = request("POST", "/auth/v1/token?grant_type=refresh_token", body = payload)
            if (code !in 200..299) {
                return Result.failure(Exception("Session expirée ($code)"))
            }
            val json = JSONObject(text)
            val token = json.getString("access_token")
            val newRefresh = json.optString("refresh_token", refreshToken)
            val user = json.getJSONObject("user")
            val appMeta = user.optJSONObject("app_metadata")
            val userMeta = user.optJSONObject("user_metadata")
            val schoolId = appMeta?.optString("school_id")?.ifEmpty { null }
                ?: userMeta?.optString("school_id")?.ifEmpty { null }
                ?: ""
            val role = appMeta?.optString("role")?.ifEmpty { null }
                ?: userMeta?.optString("role")?.ifEmpty { null }
                ?: "owner"
            Result.success(
                SupabaseSession(
                    accessToken = token,
                    refreshToken = newRefresh,
                    email = user.optString("email", ""),
                    schoolId = schoolId,
                    role = role,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun getArray(session: SupabaseSession, path: String): JSONArray {
        val (code, text) = request("GET", path, session.accessToken)
        if (code !in 200..299) {
            throw Exception("Erreur Supabase ($code): $text")
        }
        return if (text.isBlank()) JSONArray() else JSONArray(text)
    }

    fun fetchSchoolBundle(session: SupabaseSession): Result<SchoolBundle> {
        return try {
            val sid = enc(session.schoolId)

            val schoolsArr = getArray(session, "/rest/v1/schools?id=eq.$sid&select=*")
            val schoolObj = if (schoolsArr.length() > 0) schoolsArr.getJSONObject(0) else JSONObject()
            val school = SchoolInfo(
                id = schoolObj.optString("id", session.schoolId),
                name = schoolObj.optString("name", "Kreno Auto-École"),
                wilaya = schoolObj.optString("wilaya", ""),
                phone = schoolObj.optString("phone", ""),
                email = schoolObj.optString("email", ""),
            )

            val studentArr = getArray(session, "/rest/v1/students?school_id=eq.$sid&order=created_at.desc&select=*")
            val students = buildList {
                for (i in 0 until studentArr.length()) {
                    val o = studentArr.getJSONObject(i)
                    add(
                        Student(
                            id = o.optString("id"),
                            schoolId = o.optString("school_id"),
                            dossierNumber = o.optString("dossier_number"),
                            depositDate = o.optString("deposit_date"),
                            nin = o.optString("nin"),
                            bloodType = o.optString("blood_type", ""),
                            firstName = o.optString("first_name"),
                            lastName = o.optString("last_name"),
                            firstNameAr = o.optString("first_name_ar", ""),
                            lastNameAr = o.optString("last_name_ar", ""),
                            gender = o.optString("gender", "Homme"),
                            birthDate = optClean(o, "birth_date"),
                            birthCommune = optClean(o, "birth_commune"),
                            birthWilaya = optClean(o, "birth_wilaya"),
                            fatherName = optClean(o, "father_name"),
                            motherFullName = optClean(o, "mother_full_name"),
                            maritalStatus = optClean(o, "marital_status").ifBlank { "Celibataire" },
                            addressWilaya = optClean(o, "address_wilaya"),
                            addressCommune = optClean(o, "address_commune"),
                            addressDetails = optClean(o, "address_details"),
                            phoneNumber = optClean(o, "phone_number"),
                            email = optClean(o, "email"),
                            requestedCategory = optClean(o, "requested_category").ifBlank { "B" },
                            totalPackagePrice = o.optDouble("total_package_price", 0.0),
                            amountPaid = o.optDouble("amount_paid", 0.0),
                            photoUrl = optClean(o, "photo_url"),
                            heldLicenses = parseHeldLicenses(o.optJSONArray("held_licenses")),
                        )
                    )
                }
            }

            val slotArr = getArray(session, "/rest/v1/schedule_slots?school_id=eq.$sid&order=date.asc,time_start.asc&select=*")
            val slots = buildList {
                for (i in 0 until slotArr.length()) {
                    val o = slotArr.getJSONObject(i)
                    add(
                        ScheduleSlot(
                            id = o.optString("id"),
                            schoolId = o.optString("school_id"),
                            studentId = o.optString("student_id"),
                            studentName = o.optString("student_name"),
                            category = o.optString("category", "B"),
                            date = o.optString("date"),
                            timeStart = o.optString("time_start"),
                            timeEnd = o.optString("time_end"),
                            type = o.optString("type", "creneau"),
                            instructorName = o.optString("instructor_name", ""),
                            status = o.optString("status", "scheduled"),
                            notes = o.optString("notes", ""),
                        )
                    )
                }
            }

            val examArr = getArray(session, "/rest/v1/exams?school_id=eq.$sid&order=attempt_number.asc&select=*")
            val exams = buildList {
                for (i in 0 until examArr.length()) {
                    val o = examArr.getJSONObject(i)
                    add(
                        ExamRecord(
                            id = o.optString("id"),
                            schoolId = o.optString("school_id"),
                            studentId = o.optString("student_id"),
                            examType = o.optString("exam_type"),
                            attemptNumber = o.optInt("attempt_number", 1),
                            examDate = o.optString("exam_date", ""),
                            examinerName = o.optString("examiner_name", ""),
                            examCenter = o.optString("exam_center", ""),
                            result = o.optString("result", "pending"),
                            feeAmount = o.optDouble("fee_amount", 2000.0),
                            feePaid = o.optBoolean("fee_paid", false),
                            notes = o.optString("notes", ""),
                        )
                    )
                }
            }

            val payArr = getArray(session, "/rest/v1/payments?school_id=eq.$sid&order=date.desc,created_at.desc&select=*")
            val payments = buildList {
                for (i in 0 until payArr.length()) {
                    val o = payArr.getJSONObject(i)
                    add(
                        PaymentRecord(
                            id = o.optString("id"),
                            schoolId = o.optString("school_id"),
                            studentId = o.optString("student_id"),
                            amount = o.optDouble("amount", 0.0),
                            date = o.optString("date"),
                            type = o.optString("type", "installment"),
                            method = o.optString("method", "especes"),
                            receiptNumber = o.optString("receipt_number", ""),
                            notes = o.optString("notes", ""),
                        )
                    )
                }
            }

            val vehArr = getArray(session, "/rest/v1/vehicles?school_id=eq.$sid&order=created_at.asc&select=*")
            val vehicles = buildList {
                for (i in 0 until vehArr.length()) {
                    val o = vehArr.getJSONObject(i)
                    add(
                        Vehicle(
                            id = o.optString("id"),
                            schoolId = o.optString("school_id"),
                            brand = o.optString("brand"),
                            model = o.optString("model"),
                            plateNumber = o.optString("plate_number"),
                            category = o.optString("category", "B"),
                            technicalControlExpiry = o.optString("technical_control_expiry", ""),
                            insuranceExpiry = o.optString("insurance_expiry", ""),
                            isActive = o.optBoolean("is_active", true),
                        )
                    )
                }
            }

            val menArr = getArray(session, "/rest/v1/mentors?school_id=eq.$sid&order=created_at.asc&select=*")
            val mentors = buildList {
                for (i in 0 until menArr.length()) {
                    val o = menArr.getJSONObject(i)
                    add(
                        Mentor(
                            id = o.optString("id"),
                            schoolId = o.optString("school_id"),
                            name = o.optString("name"),
                            phone = o.optString("phone", ""),
                            specialties = jsonArrayToList(o.optJSONArray("specialties")),
                            licenseCategories = jsonArrayToList(o.optJSONArray("license_categories")),
                            isActive = o.optBoolean("is_active", true),
                        )
                    )
                }
            }

            Result.success(
                SchoolBundle(
                    school = school,
                    students = students,
                    scheduleSlots = slots,
                    exams = exams,
                    payments = payments,
                    vehicles = vehicles,
                    mentors = mentors,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                add(arr.optString(i))
            }
        }
    }

    fun createStudent(
        session: SupabaseSession,
        dossierNumber: String,
        nin: String,
        firstName: String,
        lastName: String,
        gender: String,
        birthDate: String,
        phoneNumber: String,
        requestedCategory: String,
        totalPackagePrice: Double,
        amountPaid: Double,
        addressWilaya: String = "",
        addressCommune: String = "",
        bloodType: String = "",
        firstNameAr: String = "",
        lastNameAr: String = "",
    ): Result<String> {
        return try {
            val today = todayIso()
            val body = JSONObject()
                .put("school_id", session.schoolId)
                .put("dossier_number", dossierNumber)
                .put("deposit_date", today)
                .put("nin", nin.trim())
                .put("first_name", firstName.trim())
                .put("last_name", lastName.trim())
                .put("gender", if (gender == "Femme") "Femme" else "Homme")
                .put("birth_date", birthDate.trim().ifEmpty { "2000-01-01" })
                .put("phone_number", phoneNumber.trim())
                .put("requested_category", requestedCategory)
                .put("total_package_price", totalPackagePrice)
                .put("amount_paid", amountPaid)
            if (addressWilaya.isNotBlank()) body.put("address_wilaya", addressWilaya.trim())
            if (addressCommune.isNotBlank()) body.put("address_commune", addressCommune.trim())
            if (bloodType.isNotBlank()) body.put("blood_type", bloodType.trim())
            if (firstNameAr.isNotBlank()) body.put("first_name_ar", firstNameAr.trim())
            if (lastNameAr.isNotBlank()) body.put("last_name_ar", lastNameAr.trim())

            val (code, text) = request(
                "POST",
                "/rest/v1/students",
                session.accessToken,
                body.toString(),
                prefer = "return=representation",
            )
            if (code !in 200..299) {
                return Result.failure(Exception("Erreur création candidat ($code): $text"))
            }
            val arr = JSONArray(text)
            val createdId = arr.getJSONObject(0).getString("id")

            if (amountPaid > 0) {
                val payBody = JSONObject()
                    .put("school_id", session.schoolId)
                    .put("student_id", createdId)
                    .put("amount", amountPaid)
                    .put("date", today)
                    .put("type", "initial_deposit")
                    .put("method", "especes")
                    .put("notes", "Versement initial à l'inscription (Android)")
                request("POST", "/rest/v1/payments", session.accessToken, payBody.toString())
            }

            Result.success(createdId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun updateStudent(
        session: SupabaseSession,
        studentId: String,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        nin: String,
        requestedCategory: String,
        totalPackagePrice: Double,
        addressWilaya: String,
        addressCommune: String,
    ): Result<Unit> {
        return try {
            val body = JSONObject()
                .put("first_name", firstName.trim())
                .put("last_name", lastName.trim())
                .put("phone_number", phoneNumber.trim())
                .put("nin", nin.trim())
                .put("requested_category", requestedCategory)
                .put("total_package_price", totalPackagePrice)
                .put("address_wilaya", addressWilaya.trim())
                .put("address_commune", addressCommune.trim())
            val (code, text) = request(
                "PATCH",
                "/rest/v1/students?id=eq.${enc(studentId)}&school_id=eq.${enc(session.schoolId)}",
                session.accessToken,
                body.toString(),
            )
            if (code !in 200..299) {
                Result.failure(Exception("Erreur mise à jour ($code): $text"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createPayment(
        session: SupabaseSession,
        student: Student,
        amount: Double,
        type: String,
        method: String,
        notes: String,
    ): Result<Unit> {
        return try {
            val body = JSONObject()
                .put("school_id", session.schoolId)
                .put("student_id", student.id)
                .put("amount", amount)
                .put("date", todayIso())
                .put("type", type)
                .put("method", method)
                .put("notes", notes)
            val (code, text) = request("POST", "/rest/v1/payments", session.accessToken, body.toString())
            if (code !in 200..299) {
                return Result.failure(Exception("Erreur paiement ($code): $text"))
            }
            // Note: students.amount_paid is recomputed conflict-free by Supabase trigger trg_payments_recalc_student_paid
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createScheduleSlot(
        session: SupabaseSession,
        student: Student,
        date: String,
        timeStart: String,
        timeEnd: String,
        type: String,
        instructorName: String,
        notes: String = "",
    ): Result<Unit> {
        return try {
            val body = JSONObject()
                .put("school_id", session.schoolId)
                .put("student_id", student.id)
                .put("student_name", student.fullName)
                .put("category", student.requestedCategory)
                .put("date", date)
                .put("time_start", timeStart)
                .put("time_end", timeEnd)
                .put("type", type)
                .put("instructor_name", instructorName.ifBlank { "Moniteur" })
                .put("status", "scheduled")
                .put("notes", notes)
            val (code, text) = request("POST", "/rest/v1/schedule_slots", session.accessToken, body.toString())
            if (code !in 200..299) {
                Result.failure(Exception("Erreur séance ($code): $text"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun updateScheduleSlotStatus(session: SupabaseSession, slotId: String, status: String): Result<Unit> {
        return try {
            val body = JSONObject().put("status", status).toString()
            val (code, text) = request(
                "PATCH",
                "/rest/v1/schedule_slots?id=eq.${enc(slotId)}&school_id=eq.${enc(session.schoolId)}",
                session.accessToken,
                body,
            )
            if (code !in 200..299) {
                Result.failure(Exception("Erreur statut séance ($code): $text"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createOrUpdateExam(
        session: SupabaseSession,
        studentId: String,
        examType: String,
        attemptNumber: Int,
        examDate: String,
        result: String,
        examinerName: String = "",
    ): Result<Unit> {
        return try {
            val body = JSONObject()
                .put("school_id", session.schoolId)
                .put("student_id", studentId)
                .put("exam_type", examType)
                .put("attempt_number", attemptNumber)
                .put("exam_date", examDate.ifBlank { todayIso() })
                .put("result", result)
                .put("examiner_name", examinerName)
            val (code, text) = request("POST", "/rest/v1/exams", session.accessToken, body.toString())
            if (code !in 200..299) {
                Result.failure(Exception("Erreur examen ($code): $text"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun updateExamResult(session: SupabaseSession, examId: String, result: String): Result<Unit> {
        return try {
            val body = JSONObject().put("result", result).toString()
            val (code, text) = request(
                "PATCH",
                "/rest/v1/exams?id=eq.${enc(examId)}&school_id=eq.${enc(session.schoolId)}",
                session.accessToken,
                body,
            )
            if (code !in 200..299) {
                Result.failure(Exception("Erreur résultat examen ($code): $text"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createVehicle(
        session: SupabaseSession,
        brand: String,
        model: String,
        plateNumber: String,
        category: String,
    ): Result<Unit> {
        return try {
            val body = JSONObject()
                .put("school_id", session.schoolId)
                .put("brand", brand.trim())
                .put("model", model.trim())
                .put("plate_number", plateNumber.trim())
                .put("category", category)
                .put("is_active", true)
            val (code, text) = request("POST", "/rest/v1/vehicles", session.accessToken, body.toString())
            if (code !in 200..299) {
                Result.failure(Exception("Erreur véhicule ($code): $text"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun toggleVehicleActive(session: SupabaseSession, vehicleId: String, isActive: Boolean): Result<Unit> {
        return try {
            val body = JSONObject().put("is_active", isActive).toString()
            val (code, text) = request(
                "PATCH",
                "/rest/v1/vehicles?id=eq.${enc(vehicleId)}&school_id=eq.${enc(session.schoolId)}",
                session.accessToken,
                body,
            )
            if (code !in 200..299) Result.failure(Exception("Erreur ($code): $text")) else Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createMentor(
        session: SupabaseSession,
        name: String,
        phone: String,
    ): Result<Unit> {
        return try {
            val body = JSONObject()
                .put("school_id", session.schoolId)
                .put("name", name.trim())
                .put("phone", phone.trim())
                .put("is_active", true)
            val (code, text) = request("POST", "/rest/v1/mentors", session.accessToken, body.toString())
            if (code !in 200..299) Result.failure(Exception("Erreur moniteur ($code): $text")) else Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun toggleMentorActive(session: SupabaseSession, mentorId: String, isActive: Boolean): Result<Unit> {
        return try {
            val body = JSONObject().put("is_active", isActive).toString()
            val (code, text) = request(
                "PATCH",
                "/rest/v1/mentors?id=eq.${enc(mentorId)}&school_id=eq.${enc(session.schoolId)}",
                session.accessToken,
                body,
            )
            if (code !in 200..299) Result.failure(Exception("Erreur ($code): $text")) else Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseHeldLicenses(arr: JSONArray?): List<HeldLicenseDraft> {
        if (arr == null) return emptyList()
        val list = mutableListOf<HeldLicenseDraft>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val cat = optClean(o, "category")
            if (cat.isBlank()) continue
            list.add(
                HeldLicenseDraft(
                    category = cat,
                    licenseNumber = optClean(o, "license_number"),
                    obtainedDate = optClean(o, "obtained_date"),
                    expiryDate = optClean(o, "expiry_date"),
                    issuingAuthority = optClean(o, "issuing_authority"),
                )
            )
        }
        return list
    }

    private fun heldLicensesToJsonArray(licenses: List<HeldLicenseDraft>): JSONArray {
        val arr = JSONArray()
        for (l in licenses) {
            if (l.category.isBlank()) continue
            val obj = JSONObject()
                .put("category", l.category.trim())
                .put("license_number", l.licenseNumber.trim())
                .put("obtained_date", l.obtainedDate.trim())
            if (l.expiryDate.isNotBlank()) obj.put("expiry_date", l.expiryDate.trim())
            if (l.issuingAuthority.isNotBlank()) obj.put("issuing_authority", l.issuingAuthority.trim())
            arr.put(obj)
        }
        return arr
    }

    enum class DraftSyncStatus { CREATED, UPDATED, UNCHANGED }

    private fun optClean(obj: JSONObject, key: String): String {
        if (obj.isNull(key)) return ""
        return obj.optString(key, "").trim()
    }

    private fun canonicalLicenses(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                listOf(
                    optClean(o, "category"),
                    optClean(o, "license_number"),
                    optClean(o, "obtained_date"),
                    optClean(o, "expiry_date"),
                    optClean(o, "issuing_authority"),
                ).joinToString("|"),
            )
        }
        return list
    }

    /**
     * Uploads a scan draft to Supabase scan_drafts.
     * - CREATED: inserted a new pending draft
     * - UPDATED: updated an existing pending draft because transmitted fields changed
     * - UNCHANGED: an identical pending draft already exists (no duplicate created)
     */
    fun createScanDraft(session: SupabaseSession, candidate: ScannedCandidate): Result<DraftSyncStatus> {
        return try {
            val sid = enc(session.schoolId)
            val ninClean = candidate.nin.trim()
            val firstNameClean = candidate.firstName.trim()
            val lastNameClean = candidate.lastName.trim()
            val firstNameArClean = candidate.firstNameAr.trim()
            val lastNameArClean = candidate.lastNameAr.trim()
            val birthDateClean = candidate.birthDate.trim()
            val genderClean = candidate.gender.trim()
            val birthPlaceClean = candidate.birthPlace.trim()
            val addressClean = candidate.address.trim()
            val photoClean = candidate.photoBase64.trim()
            val heldArr = heldLicensesToJsonArray(candidate.heldLicenses)

            val selectCols = "id,nin,first_name,last_name,first_name_ar,last_name_ar,birth_date,gender,birth_place,address,held_licenses,photo_url"
            val existing = when {
                ninClean.isNotEmpty() -> getArray(
                    session,
                    "/rest/v1/scan_drafts?school_id=eq.$sid&status=eq.pending&nin=eq.${enc(ninClean)}&select=$selectCols",
                )
                firstNameClean.isNotEmpty() && lastNameClean.isNotEmpty() -> getArray(
                    session,
                    "/rest/v1/scan_drafts?school_id=eq.$sid&status=eq.pending&first_name=eq.${enc(firstNameClean)}&last_name=eq.${enc(lastNameClean)}&birth_date=eq.${enc(birthDateClean)}&select=$selectCols",
                )
                else -> JSONArray()
            }

            if (existing.length() > 0) {
                val row = existing.getJSONObject(0)
                val existingId = row.getString("id")

                val mergedNin = ninClean.ifBlank { optClean(row, "nin") }
                val mergedFirstName = firstNameClean.ifBlank { optClean(row, "first_name") }
                val mergedLastName = lastNameClean.ifBlank { optClean(row, "last_name") }
                val mergedFirstNameAr = firstNameArClean.ifBlank { optClean(row, "first_name_ar") }
                val mergedLastNameAr = lastNameArClean.ifBlank { optClean(row, "last_name_ar") }
                val mergedBirthDate = birthDateClean.ifBlank { optClean(row, "birth_date") }
                val mergedGender = genderClean.ifBlank { optClean(row, "gender") }
                val mergedBirthPlace = birthPlaceClean.ifBlank { optClean(row, "birth_place") }
                val mergedAddress = addressClean.ifBlank { optClean(row, "address") }
                val mergedPhoto = photoClean.ifBlank { optClean(row, "photo_url") }
                val existingHeld = row.optJSONArray("held_licenses") ?: JSONArray()
                val mergedHeld = if (heldArr.length() > 0) heldArr else existingHeld

                val samePayload =
                    optClean(row, "nin") == mergedNin &&
                        optClean(row, "first_name") == mergedFirstName &&
                        optClean(row, "last_name") == mergedLastName &&
                        optClean(row, "first_name_ar") == mergedFirstNameAr &&
                        optClean(row, "last_name_ar") == mergedLastNameAr &&
                        optClean(row, "birth_date") == mergedBirthDate &&
                        optClean(row, "gender") == mergedGender &&
                        optClean(row, "birth_place") == mergedBirthPlace &&
                        optClean(row, "address") == mergedAddress &&
                        optClean(row, "photo_url") == mergedPhoto &&
                        canonicalLicenses(existingHeld) == canonicalLicenses(mergedHeld)

                if (samePayload) {
                    return Result.success(DraftSyncStatus.UNCHANGED)
                }

                val patchBody = JSONObject()
                    .put("nin", mergedNin)
                    .put("first_name", mergedFirstName)
                    .put("last_name", mergedLastName)
                    .put("first_name_ar", mergedFirstNameAr)
                    .put("last_name_ar", mergedLastNameAr)
                    .put("birth_date", mergedBirthDate)
                    .put("gender", mergedGender)
                    .put("birth_place", mergedBirthPlace)
                    .put("address", mergedAddress)
                    .put("held_licenses", mergedHeld)
                    .put("photo_url", mergedPhoto)
                val (patchCode, patchText) = request(
                    "PATCH",
                    "/rest/v1/scan_drafts?id=eq.${enc(existingId)}&school_id=eq.$sid",
                    session.accessToken,
                    patchBody.toString(),
                )
                if (patchCode !in 200..299) {
                    return Result.failure(Exception("Erreur mise à jour brouillon ($patchCode): $patchText"))
                }
                return Result.success(DraftSyncStatus.UPDATED)
            }

            val body = JSONObject()
                .put("school_id", session.schoolId)
                .put("nin", ninClean)
                .put("first_name", firstNameClean)
                .put("last_name", lastNameClean)
                .put("first_name_ar", firstNameArClean)
                .put("last_name_ar", lastNameArClean)
                .put("birth_date", birthDateClean)
                .put("gender", genderClean)
                .put("birth_place", birthPlaceClean)
                .put("address", addressClean)
                .put("held_licenses", heldArr)
                .put("photo_url", photoClean)
                .put("status", "pending")
            val (code, text) = request("POST", "/rest/v1/scan_drafts", session.accessToken, body.toString())
            if (code !in 200..299) {
                Result.failure(Exception("Erreur brouillon ($code): $text"))
            } else {
                Result.success(DraftSyncStatus.CREATED)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun broadcastScan(session: SupabaseSession, candidate: ScannedCandidate): Result<Unit> {
        return try {
            val payload = JSONObject()
                .put("nin", candidate.nin)
                .put("first_name", candidate.firstName)
                .put("last_name", candidate.lastName)
                .put("first_name_ar", candidate.firstNameAr)
                .put("last_name_ar", candidate.lastNameAr)
                .put("birth_date", candidate.birthDate)
                .put("gender", candidate.gender)
                .put("birth_place", candidate.birthPlace)
                .put("address", candidate.address)
                .put("held_licenses", heldLicensesToJsonArray(candidate.heldLicenses))
                .put("photo_url", candidate.photoBase64)

            val message = JSONObject()
                .put("topic", "nfc-scan-${session.schoolId}")
                .put("event", "id_scanned")
                .put("payload", payload)

            val root = JSONObject().put("messages", JSONArray().put(message)).toString()
            val (code, text) = request("POST", "/realtime/v1/api/broadcast", session.accessToken, root)
            if (code !in 200..299) {
                Result.failure(Exception("Erreur broadcast ($code): $text"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
