package dz.kreno.scanner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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

    var showEditDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showExamDialog by remember { mutableStateOf(false) }
    var showSlotDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = KrenoBg,
        topBar = {
            TopAppBar(
                title = { Text(student.fullName, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Modifier")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, KrenoHairline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(student.dossierNumber, fontWeight = FontWeight.SemiBold, color = KrenoAccent)
                            Surface(color = KrenoAccentSoft, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    stage.label,
                                    color = KrenoOnAccentSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text("NIN: ${student.nin.ifBlank { "—" }}", fontSize = 13.sp, color = KrenoSlate)
                        Text("Né(e) le: ${student.birthDate} (${student.gender})", fontSize = 13.sp, color = KrenoSlate)
                        Text("Tél: ${student.phoneNumber}", fontSize = 13.sp, color = KrenoSlate)
                        Text("Catégorie: ${student.requestedCategory} • Dépôt: ${student.depositDate}", fontSize = 13.sp, color = KrenoMuted)
                        if (student.addressWilaya.isNotBlank() || student.addressCommune.isNotBlank()) {
                            Text("Adresse: ${student.addressCommune} ${student.addressWilaya}", fontSize = 13.sp, color = KrenoMuted)
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Forfait", fontSize = 11.sp, color = KrenoMuted)
                                Text(formatDzd(student.totalPackagePrice), fontWeight = FontWeight.SemiBold)
                            }
                            Column {
                                Text("Payé", fontSize = 11.sp, color = KrenoMuted)
                                Text(formatDzd(student.amountPaid), fontWeight = FontWeight.SemiBold, color = KrenoPositive)
                            }
                            Column {
                                Text("Reste", fontSize = 11.sp, color = KrenoMuted)
                                Text(
                                    formatDzd(student.remainingBalance),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (student.remainingBalance > 0) KrenoAmber else KrenoMuted,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { showPaymentDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paiement", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { showExamDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Examen", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { showSlotDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Séance", fontSize = 12.sp)
                    }
                }
            }

            item {
                Text("Examens (${studentExams.size})", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            if (studentExams.isEmpty()) {
                item { Text("Aucun examen enregistré.", fontSize = 13.sp, color = KrenoMuted) }
            } else {
                items(studentExams, key = { it.id }) { ex ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("${ex.examType.replaceFirstChar { it.uppercase() }} (Essai #${ex.attemptNumber})", fontWeight = FontWeight.SemiBold)
                                Text(ex.examDate.ifBlank { "Date non définie" }, fontSize = 12.sp, color = KrenoMuted)
                            }
                            Text(
                                ex.result.replaceFirstChar { it.uppercase() },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when (ex.result) {
                                    "passed" -> KrenoAccent
                                    "failed" -> KrenoRose
                                    else -> KrenoAmber
                                },
                            )
                        }
                    }
                }
            }

            item {
                Text("Paiements (${studentPayments.size})", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            if (studentPayments.isEmpty()) {
                item { Text("Aucun versement enregistré.", fontSize = 13.sp, color = KrenoMuted) }
            } else {
                items(studentPayments, key = { it.id }) { p ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(formatDzd(p.amount), fontWeight = FontWeight.SemiBold, color = KrenoPositive)
                                Text("${p.date} • ${p.method}", fontSize = 12.sp, color = KrenoMuted)
                            }
                            Text(p.type, fontSize = 11.sp, color = KrenoMuted)
                        }
                    }
                }
            }

            item {
                Text("Séances (${studentSlots.size})", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
            items(studentSlots, key = { it.id }) { s ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("${s.date} (${s.timeStart}-${s.timeEnd})", fontWeight = FontWeight.SemiBold)
                            Text("${s.type.replaceFirstChar { it.uppercase() }} • ${s.instructorName}", fontSize = 12.sp, color = KrenoMuted)
                        }
                        Text(s.status, fontSize = 12.sp, color = KrenoAccent, fontWeight = FontWeight.Medium)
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
            title = { Text("Modifier le dossier") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text("Prénom") }, singleLine = true)
                    OutlinedTextField(value = last, onValueChange = { last = it }, label = { Text("Nom") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") }, singleLine = true)
                    OutlinedTextField(value = nin, onValueChange = { nin = it }, label = { Text("NIN") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Catégorie") }, singleLine = true)
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Prix forfait (DA)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(value = wilaya, onValueChange = { wilaya = it }, label = { Text("Wilaya") }, singleLine = true)
                    OutlinedTextField(value = commune, onValueChange = { commune = it }, label = { Text("Commune") }, singleLine = true)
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
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Annuler") } },
        )
    }

    if (showPaymentDialog) {
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("especes") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Nouveau versement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Montant (DA)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("especes", "virement", "cheque").forEach { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(m) },
                            )
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optionnel)") })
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
                ) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { showPaymentDialog = false }) { Text("Annuler") } },
        )
    }

    if (showExamDialog) {
        var examType by remember { mutableStateOf("code") }
        var result by remember { mutableStateOf("passed") }

        AlertDialog(
            onDismissRequest = { showExamDialog = false },
            title = { Text("Enregistrer un examen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Épreuve", fontSize = 12.sp, color = KrenoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("code", "creneau", "circulation").forEach { t ->
                            FilterChip(selected = examType == t, onClick = { examType = t }, label = { Text(t) })
                        }
                    }
                    Text("Résultat", fontSize = 12.sp, color = KrenoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("passed" to "Admis", "failed" to "Ajourné", "pending" to "En attente").forEach { (k, lbl) ->
                            FilterChip(selected = result == k, onClick = { result = k }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddExam(examType, result)
                    showExamDialog = false
                }) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showExamDialog = false }) { Text("Annuler") } },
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
            title = { Text("Planifier une séance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (AAAA-MM-JJ)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Début") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("Fin") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("code", "creneau", "circulation").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Moniteur") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddSlot(date, start, end, type, instructor)
                    showSlotDialog = false
                }) { Text("Planifier") }
            },
            dismissButton = { TextButton(onClick = { showSlotDialog = false }) { Text("Annuler") } },
        )
    }
}
