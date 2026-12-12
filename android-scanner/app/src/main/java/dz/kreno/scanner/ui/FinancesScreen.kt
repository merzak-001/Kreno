package dz.kreno.scanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.*
import java.util.Calendar

private val MONTH_LABELS = listOf(
    Triple("01", "Jan", "جان"), Triple("02", "Fév", "فيف"), Triple("03", "Mar", "مار"), Triple("04", "Avr", "أفر"),
    Triple("05", "Mai", "ماي"), Triple("06", "Juin", "جوان"), Triple("07", "Juil", "جوي"), Triple("08", "Août", "أوت"),
    Triple("09", "Sep", "سبت"), Triple("10", "Oct", "أكت"), Triple("11", "Nov", "نوف"), Triple("12", "Déc", "ديس"),
)

@Composable
fun FinancesScreen(
    bundle: SchoolBundle,
    onAddPayment: (student: Student, amount: Double, method: String, notes: String) -> Unit,
) {
    val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()
    val availableYears = remember(bundle.payments) {
        val yrs = bundle.payments.mapNotNull { it.date.takeIf { d -> d.length >= 4 }?.substring(0, 4) }.toMutableSet()
        yrs.add(currentYear)
        yrs.sortedDescending()
    }

    var selectedYear by remember { mutableStateOf(currentYear) } // "ALL" or "2026"
    var selectedMonth by remember { mutableStateOf("ALL") } // "ALL" or "01".."12"
    var selectedMethod by remember { mutableStateOf("ALL") } // "ALL" | especes | virement | cheque
    var showAdd by remember { mutableStateOf(false) }

    val filteredPayments = remember(bundle.payments, selectedYear, selectedMonth, selectedMethod) {
        bundle.payments.filter { p ->
            val yOk = selectedYear == "ALL" || p.date.startsWith(selectedYear)
            val mOk = selectedMonth == "ALL" || (p.date.length >= 7 && p.date.substring(5, 7) == selectedMonth)
            val methOk = selectedMethod == "ALL" || p.method == selectedMethod
            yOk && mOk && methOk
        }
    }

    val periodRevenue = filteredPayments.sumOf { it.amount }
    val avgPayment = if (filteredPayments.isNotEmpty()) periodRevenue / filteredPayments.size else 0.0
    val totalContracts = bundle.students.sumOf { it.totalPackagePrice }
    val totalCollectedAll = bundle.students.sumOf { it.amountPaid }
    val totalPending = bundle.students.sumOf { it.remainingBalance }
    val recoveryRate = if (totalContracts > 0) ((totalCollectedAll / totalContracts) * 100).toInt().coerceIn(0, 100) else 0

    // Method breakdown for filtered period
    val especesSum = filteredPayments.filter { it.method == "especes" }.sumOf { it.amount }
    val virementSum = filteredPayments.filter { it.method == "virement" }.sumOf { it.amount }
    val chequeSum = filteredPayments.filter { it.method == "cheque" }.sumOf { it.amount }

    // Monthly totals for chart (for selectedYear, or currentYear if ALL)
    val chartYear = if (selectedYear == "ALL") currentYear else selectedYear
    val monthlyTotals = remember(bundle.payments, chartYear) {
        MONTH_LABELS.map { (mm, frLabel, arLabel) ->
            val prefix = "$chartYear-$mm"
            val sum = bundle.payments.filter { it.date.startsWith(prefix) }.sumOf { it.amount }
            Pair(Triple(mm, frLabel, arLabel), sum)
        }
    }
    val maxMonthSum = (monthlyTotals.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)

    val studentMap = remember(bundle.students) { bundle.students.associateBy { it.id } }

    Scaffold(
        containerColor = KrenoBg,
        floatingActionButton = {
            if (bundle.students.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = KrenoAccent,
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Default.Add, contentDescription = tr("Nouveau paiement", "دفعة جديدة"))
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Year Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Filtre par année", "التصفية حسب السنة"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KrenoMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedYear == "ALL",
                            onClick = { selectedYear = "ALL"; selectedMonth = "ALL" },
                            label = { Text(tr("Toutes", "الكل")) },
                        )
                        availableYears.forEach { yr ->
                            FilterChip(
                                selected = selectedYear == yr,
                                onClick = { selectedYear = yr },
                                label = { Text(yr) },
                            )
                        }
                    }

                    Text(tr("Filtre par mois", "التصفية حسب الشهر"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KrenoMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedMonth == "ALL",
                            onClick = { selectedMonth = "ALL" },
                            label = { Text(tr("Tous", "الكل")) },
                        )
                        MONTH_LABELS.forEach { (mm, frLbl, arLbl) ->
                            FilterChip(
                                selected = selectedMonth == mm,
                                onClick = { selectedMonth = mm },
                                label = { Text(tr(frLbl, arLbl)) },
                            )
                        }
                    }

                    Text(tr("Méthode de paiement", "طريقة الدفع"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KrenoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ALL" to tr("Toutes", "الكل"),
                            "especes" to tr("Espèces", "نقداً"),
                            "virement" to tr("Virement", "تحويل"),
                            "cheque" to tr("Chèque", "شيك"),
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = selectedMethod == k,
                                onClick = { selectedMethod = k },
                                label = { Text(lbl, fontSize = 12.sp) },
                            )
                        }
                    }
                }
            }

            // KPI Grid (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FinanceKpiCard(
                            title = tr("Recettes (période)", "المداخيل (الفترة)"),
                            value = formatDzdLoc(periodRevenue),
                            sub = tr("${filteredPayments.size} versement(s)", "${filteredPayments.size} دفعة"),
                            valueColor = KrenoAccent,
                            modifier = Modifier.weight(1f),
                        )
                        FinanceKpiCard(
                            title = tr("Reste global", "المتبقي الإجمالي"),
                            value = formatDzdLoc(totalPending),
                            sub = tr("Recouvrement $recoveryRate%", "نسبة التحصيل $recoveryRate%"),
                            valueColor = KrenoAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FinanceKpiCard(
                            title = tr("Moyenne / versement", "متوسط الدفعة"),
                            value = formatDzdLoc(avgPayment),
                            sub = tr("Sur la période", "خلال الفترة"),
                            valueColor = KrenoAccent,
                            modifier = Modifier.weight(1f),
                        )
                        FinanceKpiCard(
                            title = tr("Total forfaits", "إجمالي العقود"),
                            value = formatDzdLoc(totalContracts),
                            sub = tr("${bundle.students.size} dossiers", "${bundle.students.size} ملف"),
                            valueColor = KrenoSlate,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Monthly Bar Chart Card
            item {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            tr("Recettes par mois ($chartYear)", "المداخيل الشهرية ($chartYear)"),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = KrenoSlate,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            monthlyTotals.forEach { (monthTriple, sum) ->
                                val (mm, frLabel, arLabel) = monthTriple
                                val ratio = (sum / maxMonthSum).toFloat().coerceIn(0.05f, 1f)
                                val isHighlighted = selectedMonth == mm
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(12.dp)
                                            .height((78 * ratio).dp)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(
                                                if (sum <= 0) KrenoHairline
                                                else if (isHighlighted) KrenoAccent
                                                else KrenoAccent
                                            ),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(tr(frLabel.take(3), arLabel), fontSize = 10.sp, color = if (isHighlighted) KrenoAccent else KrenoMuted)
                                }
                            }
                        }
                    }
                }
            }

            // Method Breakdown Card
            item {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Répartition par méthode", "التوزيع حسب طريقة الدفع"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = KrenoSlate)
                        MethodProgressRow(paymentMethodLabel("especes"), especesSum, periodRevenue, KrenoPositive)
                        MethodProgressRow(paymentMethodLabel("virement"), virementSum, periodRevenue, KrenoPositive)
                        MethodProgressRow(paymentMethodLabel("cheque"), chequeSum, periodRevenue, KrenoAmber)
                    }
                }
            }

            item {
                Text(
                    tr("Versements filtrés (${filteredPayments.size})", "الدفعات المصفاة (${filteredPayments.size})"),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = KrenoSlate,
                )
            }

            if (filteredPayments.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Text(
                            tr("Aucun versement pour cette période.", "لا توجد دفعات لهذه الفترة."),
                            color = KrenoMuted,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(filteredPayments, key = { it.id }) { pay ->
                    val studentName = studentMap[pay.studentId]?.fullName ?: tr("Candidat", "مرشح")
                    val typeLabel = when (pay.type.lowercase()) {
                        "tranche" -> tr("Tranche", "قسط")
                        "inscription" -> tr("Inscription", "تسجيل")
                        "examen" -> tr("Examen", "امتحان")
                        else -> pay.type
                    }
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(studentName, fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                                Text("${pay.date} • ${paymentMethodLabel(pay.method)} • $typeLabel", fontSize = 12.sp, color = KrenoMuted)
                            }
                            Text(formatDzdLoc(pay.amount), fontWeight = FontWeight.SemiBold, color = KrenoPositive)
                        }
                    }
                }
            }
        }
    }

    if (showAdd && bundle.students.isNotEmpty()) {
        var selectedStudent by remember { mutableStateOf(bundle.students.first()) }
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("especes") }
        var notes by remember { mutableStateOf("") }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr("Enregistrer un paiement", "تسجيل دفعة")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("${selectedStudent.fullName} (${tr("Reste", "المتبقي")} ${formatDzdLoc(selectedStudent.remainingBalance)})")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            bundle.students.take(25).forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.fullName} (${formatDzdLoc(st.remainingBalance)})") },
                                    onClick = {
                                        selectedStudent = st
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text(tr("Montant (DA)", "المبلغ (دج)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("especes", "virement", "cheque").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(paymentMethodLabel(m)) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(tr("Notes", "ملاحظات")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amount.toDoubleOrNull() ?: 0.0
                    if (v > 0) {
                        onAddPayment(selectedStudent, v, method, notes)
                        showAdd = false
                    }
                }) { Text(tr("Valider", "تأكيد")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }
}

@Composable
private fun FinanceKpiCard(
    title: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, KrenoHairline),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 11.sp, color = KrenoMuted)
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
            Text(sub, fontSize = 11.sp, color = KrenoMuted)
        }
    }
}

@Composable
private fun MethodProgressRow(label: String, amount: Double, total: Double, color: Color) {
    val pct = if (total > 0) (amount / total).toFloat().coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = KrenoSlate, fontWeight = FontWeight.Medium)
            Text("${formatDzdLoc(amount)} (${(pct * 100).toInt()}%)", fontSize = 12.sp, color = KrenoMuted)
        }
        LinearProgressIndicator(
            progress = { pct },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = KrenoRaised,
        )
    }
}
