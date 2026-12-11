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
    "01" to "Jan", "02" to "Fév", "03" to "Mar", "04" to "Avr",
    "05" to "Mai", "06" to "Juin", "07" to "Juil", "08" to "Août",
    "09" to "Sep", "10" to "Oct", "11" to "Nov", "12" to "Déc",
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
        MONTH_LABELS.map { (mm, label) ->
            val prefix = "$chartYear-$mm"
            val sum = bundle.payments.filter { it.date.startsWith(prefix) }.sumOf { it.amount }
            Triple(mm, label, sum)
        }
    }
    val maxMonthSum = (monthlyTotals.maxOfOrNull { it.third } ?: 0.0).coerceAtLeast(1.0)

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
                    Icon(Icons.Default.Add, contentDescription = "Nouveau paiement")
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
                    Text("Filtre par année", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KrenoMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedYear == "ALL",
                            onClick = { selectedYear = "ALL"; selectedMonth = "ALL" },
                            label = { Text("Toutes") },
                        )
                        availableYears.forEach { yr ->
                            FilterChip(
                                selected = selectedYear == yr,
                                onClick = { selectedYear = yr },
                                label = { Text(yr) },
                            )
                        }
                    }

                    Text("Filtre par mois", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KrenoMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedMonth == "ALL",
                            onClick = { selectedMonth = "ALL" },
                            label = { Text("Tous") },
                        )
                        MONTH_LABELS.forEach { (mm, lbl) ->
                            FilterChip(
                                selected = selectedMonth == mm,
                                onClick = { selectedMonth = mm },
                                label = { Text(lbl) },
                            )
                        }
                    }

                    Text("Méthode de paiement", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KrenoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "Toutes", "especes" to "Espèces", "virement" to "Virement", "cheque" to "Chèque").forEach { (k, lbl) ->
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
                            title = "Recettes (période)",
                            value = formatDzd(periodRevenue),
                            sub = "${filteredPayments.size} versement(s)",
                            valueColor = KrenoAccent,
                            modifier = Modifier.weight(1f),
                        )
                        FinanceKpiCard(
                            title = "Reste global",
                            value = formatDzd(totalPending),
                            sub = "Recouvrement $recoveryRate%",
                            valueColor = KrenoAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FinanceKpiCard(
                            title = "Moyenne / versement",
                            value = formatDzd(avgPayment),
                            sub = "Sur la période",
                            valueColor = KrenoAccent,
                            modifier = Modifier.weight(1f),
                        )
                        FinanceKpiCard(
                            title = "Total forfaits",
                            value = formatDzd(totalContracts),
                            sub = "${bundle.students.size} dossiers",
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
                        Text("Recettes par mois ($chartYear)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = KrenoSlate)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            monthlyTotals.forEach { (mm, label, sum) ->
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
                                    Text(label.take(3), fontSize = 11.sp, color = if (isHighlighted) KrenoAccent else KrenoMuted)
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
                        Text("Répartition par méthode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = KrenoSlate)
                        MethodProgressRow("Espèces", especesSum, periodRevenue, KrenoPositive)
                        MethodProgressRow("Virement", virementSum, periodRevenue, KrenoPositive)
                        MethodProgressRow("Chèque", chequeSum, periodRevenue, KrenoAmber)
                    }
                }
            }

            item {
                Text(
                    "Versements filtrés (${filteredPayments.size})",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = KrenoSlate,
                )
            }

            if (filteredPayments.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Text(
                            "Aucun versement pour cette période.",
                            color = KrenoMuted,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(filteredPayments, key = { it.id }) { pay ->
                    val studentName = studentMap[pay.studentId]?.fullName ?: "Candidat"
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
                                Text("${pay.date} • ${pay.method} • ${pay.type}", fontSize = 12.sp, color = KrenoMuted)
                            }
                            Text(formatDzd(pay.amount), fontWeight = FontWeight.SemiBold, color = KrenoPositive)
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
            title = { Text("Enregistrer un paiement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("${selectedStudent.fullName} (Reste ${formatDzd(selectedStudent.remainingBalance)})")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            bundle.students.take(25).forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.fullName} (${formatDzd(st.remainingBalance)})") },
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
                        label = { Text("Montant (DA)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("especes", "virement", "cheque").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amount.toDoubleOrNull() ?: 0.0
                    if (v > 0) {
                        onAddPayment(selectedStudent, v, method, notes)
                        showAdd = false
                    }
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Annuler") } },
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
            Text("${formatDzd(amount)} (${(pct * 100).toInt()}%)", fontSize = 12.sp, color = KrenoMuted)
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
