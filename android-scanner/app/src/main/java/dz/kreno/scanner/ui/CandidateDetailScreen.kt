package dz.kreno.scanner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CandidateDetailScreen(
    student: Student,
    bundle: SchoolBundle,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUpdateStudent: (
        firstName: String,
        lastName: String,
        phone: String,
        nin: String,
        category: String,
        packagePrice: Double,
        wilaya: String,
        commune: String,
    ) -> Unit,
    onAddPayment: (amount: Double, method: String, notes: String) -> Unit,
    onAddExam: (examType: String, result: String) -> Unit,
    onAddSlot: (date: String, start: String, end: String, type: String, instructor: String) -> Unit,
) {
    val stage = computeStudentStage(student.id, bundle.exams, bundle.scheduleSlots)
    val studentPayments = bundle.payments.filter { it.studentId == student.id }
    val studentExams = bundle.exams.filter { it.studentId == student.id }
    val studentSlots = bundle.scheduleSlots.filter { it.studentId == student.id }
    val completedHours = studentSlots.count { it.status == "completed" }

    var showEditDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showExamDialog by remember { mutableStateOf(false) }
    var showSlotDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = KrenoBg,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = KrenoSurface,
                        titleContentColor = KrenoSlate,
                        navigationIconContentColor = KrenoSlate,
                        actionIconContentColor = KrenoSlateMid,
                    ),
                    title = {
                        Column {
                            Text(
                                student.fullName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${student.dossierNumber} • ${tr("Cat.", "صنف")} ${student.requestedCategory}",
                                fontSize = 12.sp,
                                color = KrenoMuted,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Retour", "رجوع"))
                        }
                    },
                    actions = {
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = tr("Modifier", "تعديل"), tint = KrenoAccent)
                        }
                    },
                )
                HorizontalDivider(color = KrenoHairline, thickness = 1.dp)
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Web-Matching Profile Header Card with Candidate Photo + Stage + Quick Metrics
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                    border = BorderStroke(1.dp, KrenoHairline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CandidateAvatar(
                                fullName = student.fullName,
                                photoUrl = student.photoUrl,
                                width = 68.dp,
                                height = 82.dp,
                                cornerRadius = 12.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    student.fullName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = KrenoSlate,
                                )
                                if (student.fullNameAr.isNotBlank()) {
                                    Text(
                                        student.fullNameAr,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = KrenoSlateMid,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(color = KrenoAccentSoft, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            stageLabel(stage),
                                            color = KrenoOnAccentSoft,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Surface(
                                        color = KrenoRaised,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, KrenoHairline),
                                    ) {
                                        Text(
                                            "${tr("Cat.", "صنف")} ${student.requestedCategory}",
                                            color = KrenoSlate,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Text(
                                    "${tr("Dépôt", "الإيداع")}: ${student.depositDate.ifBlank { "—" }} • $completedHours/30h",
                                    fontSize = 12.sp,
                                    color = KrenoMuted,
                                )
                            }
                        }

                        HorizontalDivider(color = KrenoHairline)

                        // Quick Financial Summary (matching web app)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(tr("Forfait Global", "المبلغ الإجمالي"), fontSize = 11.sp, color = KrenoMuted)
                                Text(formatDzdLoc(student.totalPackagePrice), fontWeight = FontWeight.Bold, color = KrenoSlate)
                            }
                            Column {
                                Text(tr("Encaissé", "المدفوع"), fontSize = 11.sp, color = KrenoMuted)
                                Text(formatDzdLoc(student.amountPaid), fontWeight = FontWeight.Bold, color = KrenoPositive)
                            }
                            Column {
                                Text(tr("Reste à payer", "الباقي"), fontSize = 11.sp, color = KrenoMuted)
                                Text(
                                    formatDzdLoc(student.remainingBalance),
                                    fontWeight = FontWeight.Bold,
                                    color = if (student.remainingBalance > 0) KrenoAmber else KrenoPositive,
                                )
                            }
                        }
                    }
                }
            }

            // Quick Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { showPaymentDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Paiement", "دفع"), fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showExamDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Examen", "امتحان"), fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showSlotDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Séance", "حصة"), fontSize = 12.sp, maxLines = 1)
                    }
                }
            }

            // 2. Section 1: État Civil & Coordonnées (matching Web App)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                    border = BorderStroke(1.dp, KrenoHairline),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            tr("État Civil et Coordonnées", "الحالة المدنية والمعلومات الشخصية"),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = KrenoSlate,
                        )
                        HorizontalDivider(color = KrenoHairline)

                        InfoRow(tr("NIN (18 chiffres)", "رقم التعريف الوطني"), student.nin.ifBlank { "—" })
                        InfoRow(
                            tr("Genre", "الجنس"),
                            if (student.gender.equals("Femme", true)) tr("Femme", "أنثى") else tr("Homme", "ذكر"),
                        )
                        InfoRow(tr("Date de naissance", "تاريخ الميلاد"), student.birthDate.ifBlank { "—" })
                        val birthPlaceText = listOf(student.birthCommune, student.birthWilaya).filter { it.isNotBlank() }.joinToString(", ")
                        InfoRow(tr("Lieu de naissance", "مكان الميلاد"), birthPlaceText.ifBlank { "—" })
                        InfoRow(tr("Groupe sanguin", "فصيلة الدم"), student.bloodType.ifBlank { tr("Non renseigné", "غير محدد") })
                        if (student.fatherName.isNotBlank()) {
                            InfoRow(tr("Prénom du père", "اسم الأب"), student.fatherName)
                        }
                        if (student.motherFullName.isNotBlank()) {
                            InfoRow(tr("Nom & Prénom mère", "الاسم الكامل للأم"), student.motherFullName)
                        }
                        InfoRow(tr("Téléphone", "رقم الهاتف"), student.phoneNumber.ifBlank { "—" })
                        if (student.email.isNotBlank()) {
                            InfoRow(tr("Email", "البريد الإلكتروني"), student.email)
                        }
                        val fullAddr = listOf(student.addressDetails, student.addressCommune, student.addressWilaya)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        InfoRow(tr("Adresse", "العنوان"), fullAddr.ifBlank { "—" })
                    }
                }
            }

            // 3. Held Licenses (if any)
            if (student.heldLicenses.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                        border = BorderStroke(1.dp, KrenoHairline),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                tr("Permis déjà obtenus (${student.heldLicenses.size})", "الرخص المتحصل عليها (${student.heldLicenses.size})"),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = KrenoSlate,
                            )
                            HorizontalDivider(color = KrenoHairline)
                            student.heldLicenses.forEach { hl ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(color = KrenoAccentSoft, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            hl.category,
                                            color = KrenoOnAccentSoft,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        listOf(hl.licenseNumber, hl.obtainedDate, hl.issuingAuthority)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                            .ifBlank { "—" },
                                        fontSize = 12.sp,
                                        color = KrenoMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Exams Section
            item {
                Text(
                    "${tr("Examens d'État", "الامتحانات الرسمية")} (${studentExams.size})",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = KrenoSlate,
                )
            }
            if (studentExams.isEmpty()) {
                item { Text(tr("Aucun examen enregistré.", "لا توجد امتحانات مسجلة."), fontSize = 13.sp, color = KrenoMuted) }
            } else {
                items(studentExams, key = { it.id }) { ex ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                        border = BorderStroke(1.dp, KrenoHairline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    "${disciplineLabel(ex.examType)} (${tr("Essai", "المحاولة")} #${ex.attemptNumber})",
                                    fontWeight = FontWeight.SemiBold,
                                    color = KrenoSlate,
                                )
                                Text(
                                    ex.examDate.ifBlank { tr("Date non définie", "تاريخ غير محدد") },
                                    fontSize = 12.sp,
                                    color = KrenoMuted,
                                )
                            }
                            Text(
                                examResultLabel(ex.result),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when (ex.result) {
                                    "passed" -> KrenoPositive
                                    "failed" -> KrenoRose
                                    else -> KrenoAmber
                                },
                            )
                        }
                    }
                }
            }

            // 5. Payments Section
            item {
                Text(
                    "${tr("Historique des Paiements", "سجل الدفعات")} (${studentPayments.size})",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = KrenoSlate,
                )
            }
            if (studentPayments.isEmpty()) {
                item { Text(tr("Aucun versement enregistré.", "لا توجد دفعات مسجلة."), fontSize = 13.sp, color = KrenoMuted) }
            } else {
                items(studentPayments, key = { it.id }) { p ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                        border = BorderStroke(1.dp, KrenoHairline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(formatDzdLoc(p.amount), fontWeight = FontWeight.SemiBold, color = KrenoPositive)
                                Text("${p.date} • ${paymentMethodLabel(p.method)}", fontSize = 12.sp, color = KrenoMuted)
                            }
                            Text(p.notes.ifBlank { p.type }, fontSize = 11.sp, color = KrenoMuted)
                        }
                    }
                }
            }

            // 6. Training Sessions Section
            item {
                Text(
                    "${tr("Programme & Séances", "البرنامج والحصص")} (${studentSlots.size})",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = KrenoSlate,
                )
            }
            if (studentSlots.isEmpty()) {
                item { Text(tr("Aucune séance planifiée.", "لا توجد حصص مبرمجة."), fontSize = 13.sp, color = KrenoMuted) }
            } else {
                items(studentSlots, key = { it.id }) { s ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                        border = BorderStroke(1.dp, KrenoHairline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("${s.date} (${s.timeStart}-${s.timeEnd})", fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                                Text("${disciplineLabel(s.type)} • ${s.instructorName}", fontSize = 12.sp, color = KrenoMuted)
                            }
                            Text(
                                when (s.status) {
                                    "completed" -> tr("Effectuée", "مكتملة")
                                    "absent" -> tr("Absent", "غائب")
                                    "cancelled" -> tr("Annulée", "ملغاة")
                                    else -> tr("Planifiée", "مبرمجة")
                                },
                                fontSize = 12.sp,
                                color = if (s.status == "completed") KrenoPositive else KrenoAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var first by remember { mutableStateOf(student.firstName) }
        var last by remember { mutableStateOf(student.lastName) }
        var phone by remember { mutableStateOf(student.phoneNumber) }
        var nin by remember { mutableStateOf(student.nin) }
        var cat by remember { mutableStateOf(student.requestedCategory) }
        var price by remember { mutableStateOf(student.totalPackagePrice.toLong().toString()) }
        var wilaya by remember { mutableStateOf(student.addressWilaya) }
        var commune by remember { mutableStateOf(student.addressCommune) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(tr("Modifier le dossier", "تعديل الملف")) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text(tr("Prénom", "الاسم")) }, singleLine = true)
                    OutlinedTextField(value = last, onValueChange = { last = it }, label = { Text(tr("Nom", "اللقب")) }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr("Téléphone", "الهاتف")) }, singleLine = true)
                    OutlinedTextField(value = nin, onValueChange = { nin = it }, label = { Text(tr("NIN", "رقم التعريف الوطني")) }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text(tr("Catégorie", "الصنف")) }, singleLine = true)
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text(tr("Prix forfait (DZD)", "المبلغ الإجمالي (دج)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(value = wilaya, onValueChange = { wilaya = it }, label = { Text(tr("Wilaya", "الولاية")) }, singleLine = true)
                    OutlinedTextField(value = commune, onValueChange = { commune = it }, label = { Text(tr("Commune", "البلدية")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateStudent(
                        first,
                        last,
                        phone,
                        nin,
                        cat,
                        price.toDoubleOrNull() ?: student.totalPackagePrice,
                        wilaya,
                        commune,
                    )
                    showEditDialog = false
                }) { Text(tr("Enregistrer", "حفظ")) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }

    if (showPaymentDialog) {
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("especes") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text(tr("Nouveau versement", "دفعة جديدة")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text(tr("Montant (DZD)", "المبلغ (دج)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("especes", "virement", "cheque").forEach { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(paymentMethodLabel(m), fontSize = 11.sp) },
                            )
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(tr("Notes (optionnel)", "ملاحظات (اختياري)")) })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val v = amount.toDoubleOrNull() ?: 0.0
                        if (v > 0) {
                            onAddPayment(v, method, notes)
                            showPaymentDialog = false
                        }
                    },
                ) { Text(tr("Valider", "تأكيد")) }
            },
            dismissButton = { TextButton(onClick = { showPaymentDialog = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }

    if (showExamDialog) {
        var examType by remember { mutableStateOf("code") }
        var result by remember { mutableStateOf("passed") }

        AlertDialog(
            onDismissRequest = { showExamDialog = false },
            title = { Text(tr("Enregistrer un examen", "تسجيل امتحان")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Épreuve", "الامتحان"), fontSize = 12.sp, color = KrenoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("code", "creneau", "circulation").forEach { t ->
                            FilterChip(selected = examType == t, onClick = { examType = t }, label = { Text(disciplineLabel(t), fontSize = 11.sp) })
                        }
                    }
                    Text(tr("Résultat", "النتيجة"), fontSize = 12.sp, color = KrenoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("passed", "failed", "pending").forEach { k ->
                            FilterChip(selected = result == k, onClick = { result = k }, label = { Text(examResultLabel(k), fontSize = 11.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddExam(examType, result)
                    showExamDialog = false
                }) { Text(tr("Enregistrer", "حفظ")) }
            },
            dismissButton = { TextButton(onClick = { showExamDialog = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }

    if (showSlotDialog) {
        var date by remember { mutableStateOf(SupabaseClient.todayIso()) }
        var start by remember { mutableStateOf("09:00") }
        var end by remember { mutableStateOf("10:00") }
        var type by remember { mutableStateOf("creneau") }
        var instructor by remember { mutableStateOf(bundle.mentors.firstOrNull()?.name ?: "Moniteur") }

        AlertDialog(
            onDismissRequest = { showSlotDialog = false },
            title = { Text(tr("Planifier une séance", "برمجة حصة")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(tr("Date (AAAA-MM-JJ)", "التاريخ (YYYY-MM-DD)")) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text(tr("Début", "البداية")) }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text(tr("Fin", "النهاية")) }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("code", "creneau", "circulation").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(disciplineLabel(t), fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text(tr("Moniteur", "المدرب")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddSlot(date, start, end, type, instructor)
                    showSlotDialog = false
                }) { Text(tr("Planifier", "برمجة")) }
            },
            dismissButton = { TextButton(onClick = { showSlotDialog = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 12.sp, color = KrenoMuted)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = KrenoSlate,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
