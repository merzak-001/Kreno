package dz.kreno.scanner

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String = "",
    val email: String,
    val schoolId: String,
    val role: String = "owner",
)

data class HeldLicenseDraft(
    val category: String,
    val licenseNumber: String = "",
    val obtainedDate: String = "",
    val expiryDate: String = "",
    val issuingAuthority: String = "",
)

data class ScannedCandidate(
    val nin: String,
    val firstName: String,
    val lastName: String,
    val firstNameAr: String = "",
    val lastNameAr: String = "",
    val birthDate: String,
    val gender: String,
    val birthPlace: String = "",
    val address: String = "",
    val cardType: String = "cnibe",
    val heldLicenses: List<HeldLicenseDraft> = emptyList(),
    val photoBase64: String = "",
)

data class SchoolInfo(
    val id: String = "",
    val name: String = "Kreno Auto-École",
    val wilaya: String = "",
    val phone: String = "",
    val email: String = "",
)

data class Student(
    val id: String,
    val schoolId: String,
    val dossierNumber: String,
    val depositDate: String,
    val nin: String,
    val bloodType: String,
    val firstName: String,
    val lastName: String,
    val firstNameAr: String = "",
    val lastNameAr: String = "",
    val gender: String,
    val birthDate: String,
    val birthCommune: String,
    val birthWilaya: String,
    val fatherName: String = "",
    val motherFullName: String = "",
    val maritalStatus: String = "Celibataire",
    val addressWilaya: String,
    val addressCommune: String,
    val addressDetails: String,
    val phoneNumber: String,
    val email: String,
    val requestedCategory: String,
    val totalPackagePrice: Double,
    val amountPaid: Double,
    val photoUrl: String = "",
    val heldLicenses: List<HeldLicenseDraft> = emptyList(),
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val fullNameAr: String get() = listOf(firstNameAr, lastNameAr).filter { it.isNotBlank() }.joinToString(" ")
    val remainingBalance: Double get() = (totalPackagePrice - amountPaid).coerceAtLeast(0.0)
}

data class ScheduleSlot(
    val id: String,
    val schoolId: String,
    val studentId: String,
    val studentName: String,
    val category: String,
    val date: String,
    val timeStart: String,
    val timeEnd: String,
    val type: String, // code | creneau | circulation
    val instructorName: String,
    val status: String, // scheduled | completed | absent | cancelled
    val notes: String = "",
)

data class ExamRecord(
    val id: String,
    val schoolId: String,
    val studentId: String,
    val examType: String, // code | creneau | circulation
    val attemptNumber: Int,
    val examDate: String,
    val examinerName: String,
    val examCenter: String,
    val result: String, // pending | passed | failed | absent_excused | absent_unexcused
    val feeAmount: Double,
    val feePaid: Boolean,
    val notes: String = "",
)

data class PaymentRecord(
    val id: String,
    val schoolId: String,
    val studentId: String,
    val amount: Double,
    val date: String,
    val type: String, // initial_deposit | installment | exam_fee
    val method: String, // especes | virement | cheque
    val receiptNumber: String = "",
    val notes: String = "",
)

data class Vehicle(
    val id: String,
    val schoolId: String,
    val brand: String,
    val model: String,
    val plateNumber: String,
    val category: String,
    val technicalControlExpiry: String,
    val insuranceExpiry: String,
    val isActive: Boolean,
)

data class Mentor(
    val id: String,
    val schoolId: String,
    val name: String,
    val phone: String,
    val specialties: List<String>,
    val licenseCategories: List<String>,
    val isActive: Boolean,
)

data class SchoolBundle(
    val school: SchoolInfo,
    val students: List<Student>,
    val scheduleSlots: List<ScheduleSlot>,
    val exams: List<ExamRecord>,
    val payments: List<PaymentRecord>,
    val vehicles: List<Vehicle>,
    val mentors: List<Mentor>,
)

enum class PipelineStage(val label: String) {
    EN_ATTENTE("En Attente"),
    CODE("Code"),
    CRENEAU("Créneau"),
    CIRCUIT("Circuit"),
    PERMIS_OBTENU("Permis Obtenu"),
}

fun computeStudentStage(studentId: String, exams: List<ExamRecord>, slots: List<ScheduleSlot>): PipelineStage {
    val studentExams = exams.filter { it.studentId == studentId }
    val passedCode = studentExams.any { it.examType == "code" && it.result == "passed" }
    val passedCreneau = studentExams.any { it.examType == "creneau" && it.result == "passed" }
    val passedCircuit = studentExams.any { it.examType == "circulation" && it.result == "passed" }
    if (passedCircuit) return PipelineStage.PERMIS_OBTENU
    if (passedCreneau) return PipelineStage.CIRCUIT
    if (passedCode) return PipelineStage.CRENEAU
    val hasActivity = studentExams.isNotEmpty() || slots.any { it.studentId == studentId }
    return if (hasActivity) PipelineStage.CODE else PipelineStage.EN_ATTENTE
}

fun formatDzd(amount: Double): String {
    val whole = amount.toLong()
    return "%,d DA".format(whole).replace(',', ' ')
}
