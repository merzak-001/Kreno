package dz.kreno.scanner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.*

@Composable
fun DashboardScreen(
    bundle: SchoolBundle,
    onNewCandidate: () -> Unit,
    onOpenStudent: (Student) -> Unit,
    onOpenFleetMentors: () -> Unit,
) {
    val today = SupabaseClient.todayIso()
    val totalStudents = bundle.students.size
    val totalRevenue = bundle.payments.sumOf { it.amount }
    val totalRemaining = bundle.students.sumOf { it.remainingBalance }
    val todaySlots = bundle.scheduleSlots.filter { it.date == today && it.status == "scheduled" }
    val upcomingSlots = bundle.scheduleSlots.filter { it.date >= today && it.status == "scheduled" }.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = KrenoSlate),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        bundle.school.name.ifBlank { "Kreno Auto-École" },
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${bundle.students.size} candidats • ${bundle.vehicles.count { it.isActive }} véhicules actifs • ${bundle.mentors.count { it.isActive }} moniteurs",
                        color = Color(0xFFCBD5E1),
                        fontSize = 13.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNewCandidate,
                            colors = ButtonDefaults.buttonColors(containerColor = KrenoEmerald),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nouveau + NFC", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onOpenFleetMentors,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Flotte & Équipe")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    title = "Candidats",
                    value = "$totalStudents",
                    icon = Icons.Default.Person,
                    accent = KrenoEmerald,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "Séances auj.",
                    value = "${todaySlots.size}",
                    icon = Icons.Default.DateRange,
                    accent = KrenoIndigo,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    title = "Encaissé",
                    value = formatDzd(totalRevenue),
                    icon = Icons.Default.Star,
                    accent = KrenoEmerald,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "Reste à percevoir",
                    value = formatDzd(totalRemaining),
                    icon = Icons.Default.Info,
                    accent = KrenoAmber,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Text(
                "Prochaines séances",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = KrenoSlate,
            )
        }

        if (upcomingSlots.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Text(
                        "Aucune séance planifiée à venir.",
                        color = KrenoMuted,
                        modifier = Modifier.padding(16.dp),
                        fontSize = 14.sp,
                    )
                }
            }
        } else {
            items(upcomingSlots, key = { it.id }) { slot ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.studentName, fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                            Text(
                                "${slot.date} • ${slot.timeStart}-${slot.timeEnd} • ${slot.instructorName}",
                                fontSize = 12.sp,
                                color = KrenoMuted,
                            )
                        }
                        AssistChip(
                            onClick = {},
                            label = { Text(slot.type.uppercase(), fontSize = 11.sp) },
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Derniers candidats inscrits",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = KrenoSlate,
            )
        }

        items(bundle.students.take(5), key = { it.id }) { student ->
            val stage = computeStudentStage(student.id, bundle.exams, bundle.scheduleSlots)
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.clickable { onOpenStudent(student) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(student.fullName, fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                        Text(
                            "${student.dossierNumber} • Cat. ${student.requestedCategory} • ${student.phoneNumber}",
                            fontSize = 12.sp,
                            color = KrenoMuted,
                        )
                    }
                    Surface(
                        color = KrenoEmeraldLight,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            stage.label,
                            color = Color(0xFF065F46),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = KrenoSlate)
            Text(title, fontSize = 12.sp, color = KrenoMuted)
        }
    }
}
