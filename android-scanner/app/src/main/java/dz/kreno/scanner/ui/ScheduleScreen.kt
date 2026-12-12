package dz.kreno.scanner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.*

@Composable
fun ScheduleScreen(
    bundle: SchoolBundle,
    onUpdateSlotStatus: (slotId: String, status: String) -> Unit,
    onCreateSlot: (student: Student, date: String, start: String, end: String, type: String, instructor: String) -> Unit,
) {
    var filterStatus by remember { mutableStateOf("scheduled") }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(bundle.scheduleSlots, filterStatus) {
        if (filterStatus == "all") bundle.scheduleSlots
        else bundle.scheduleSlots.filter { it.status == filterStatus }
    }

    Scaffold(
        containerColor = KrenoBg,
        floatingActionButton = {
            if (bundle.students.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = KrenoAccent,
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Default.Add, contentDescription = tr("Nouvelle séance", "حصة جديدة"))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "scheduled" to tr("Planifiées", "مبرمجة"),
                    "completed" to tr("Terminées", "مكتملة"),
                    "all" to tr("Toutes", "الكل"),
                ).forEach { (k, lbl) ->
                    FilterChip(selected = filterStatus == k, onClick = { filterStatus = k }, label = { Text(lbl) })
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { slot ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(slot.studentName, fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                                Text(
                                    disciplineLabel(slot.type),
                                    fontSize = 11.sp,
                                    color = KrenoAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                "${slot.date} • ${slot.timeStart} - ${slot.timeEnd} • ${slot.instructorName}",
                                fontSize = 13.sp,
                                color = KrenoMuted,
                            )
                            if (slot.status == "scheduled") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onUpdateSlotStatus(slot.id, "completed") }) {
                                        Text(tr("Terminer", "إنهاء"), color = KrenoAccent)
                                    }
                                    TextButton(onClick = { onUpdateSlotStatus(slot.id, "absent") }) {
                                        Text(tr("Absent", "غائب"), color = KrenoAmber)
                                    }
                                    TextButton(onClick = { onUpdateSlotStatus(slot.id, "cancelled") }) {
                                        Text(tr("Annuler", "إلغاء"), color = KrenoRose)
                                    }
                                }
                            } else {
                                val statusLabel = when (slot.status.lowercase()) {
                                    "completed" -> tr("Terminée", "مكتملة")
                                    "absent" -> tr("Absent", "غائب")
                                    "cancelled" -> tr("Annulée", "ملغاة")
                                    else -> slot.status
                                }
                                Text("${tr("Statut", "الحالة")}: $statusLabel", fontSize = 12.sp, color = KrenoMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate && bundle.students.isNotEmpty()) {
        var selectedStudent by remember { mutableStateOf(bundle.students.first()) }
        var date by remember { mutableStateOf(SupabaseClient.todayIso()) }
        var start by remember { mutableStateOf("09:00") }
        var end by remember { mutableStateOf("10:00") }
        var type by remember { mutableStateOf("creneau") }
        val defaultInstructor = tr("Moniteur", "مدرب")
        var instructor by remember { mutableStateOf(bundle.mentors.firstOrNull()?.name ?: defaultInstructor) }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(tr("Planifier une séance", "برمجة حصة")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("${tr("Candidat", "المرشح")}: ${selectedStudent.fullName}")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            bundle.students.take(25).forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.fullName) },
                                    onClick = {
                                        selectedStudent = st
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(tr("Date (AAAA-MM-JJ)", "التاريخ (YYYY-MM-DD)")) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text(tr("Début", "البداية")) }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text(tr("Fin", "النهاية")) }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("code", "creneau", "circulation").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(disciplineLabel(t)) })
                        }
                    }
                    OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text(tr("Moniteur", "المدرب")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateSlot(selectedStudent, date, start, end, type, instructor)
                    showCreate = false
                }) { Text(tr("Créer", "إنشاء")) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }
}
