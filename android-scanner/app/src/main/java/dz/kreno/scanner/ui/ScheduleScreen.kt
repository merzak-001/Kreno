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
                    Icon(Icons.Default.Add, contentDescription = "Nouvelle séance")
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
                listOf("scheduled" to "Planifiées", "completed" to "Terminées", "all" to "Toutes").forEach { (k, lbl) ->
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
                                    slot.type.replaceFirstChar { it.uppercase() },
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
                                        Text("Terminer", color = KrenoAccent)
                                    }
                                    TextButton(onClick = { onUpdateSlotStatus(slot.id, "absent") }) {
                                        Text("Absent", color = KrenoAmber)
                                    }
                                    TextButton(onClick = { onUpdateSlotStatus(slot.id, "cancelled") }) {
                                        Text("Annuler", color = KrenoRose)
                                    }
                                }
                            } else {
                                Text("Statut: ${slot.status}", fontSize = 12.sp, color = KrenoMuted)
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
        var instructor by remember { mutableStateOf(bundle.mentors.firstOrNull()?.name ?: "Moniteur") }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Planifier une séance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Candidat: ${selectedStudent.fullName}")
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
                    onCreateSlot(selectedStudent, date, start, end, type, instructor)
                    showCreate = false
                }) { Text("Créer") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Annuler") } },
        )
    }
}
