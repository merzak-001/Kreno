package dz.kreno.scanner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val recentStudents = bundle.students.take(5)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val isTwoPane = maxWidth >= 680.dp
        val horizontalPad = if (isWide) 24.dp else 16.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Banner (single-row in landscape/tablet, stacked in portrait)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = KrenoSlate),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
                ) {
                    if (isWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    bundle.school.name.ifBlank { "Kreno Auto-École" },
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "$totalStudents candidats • ${bundle.vehicles.count { it.isActive }} véhicules actifs • ${bundle.mentors.count { it.isActive }} moniteurs",
                                    color = KrenoOnDarkMuted,
                                    fontSize = 13.sp,
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onNewCandidate,
                                    colors = ButtonDefaults.buttonColors(containerColor = KrenoAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scanner carte", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                                OutlinedButton(
                                    onClick = onOpenFleetMentors,
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0x1AFFFFFF),
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Flotte & équipe", fontSize = 13.sp)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    bundle.school.name.ifBlank { "Kreno Auto-École" },
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "$totalStudents candidats • ${bundle.vehicles.count { it.isActive }} véhicules • ${bundle.mentors.count { it.isActive }} moniteurs",
                                    color = KrenoOnDarkMuted,
                                    fontSize = 13.sp,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onNewCandidate,
                                    colors = ButtonDefaults.buttonColors(containerColor = KrenoAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scanner carte", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenFleetMentors,
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0x1AFFFFFF),
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Flotte & équipe", fontSize = 13.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // KPI Grid: 4 columns on landscape/tablet, 2x2 on portrait phone
            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiCard("Candidats actifs", "$totalStudents", Icons.Default.Person, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                        KpiCard("Séances auj.", "${todaySlots.size}", Icons.Default.DateRange, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                        KpiCard("Encaissé", formatDzd(totalRevenue), Icons.Default.CheckCircle, KrenoPositive, KrenoPositiveSoft, Modifier.weight(1f))
                        KpiCard("Reste à percevoir", formatDzd(totalRemaining), Icons.Default.Info, KrenoAmber, KrenoAmberSoft, Modifier.weight(1f))
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiCard("Candidats actifs", "$totalStudents", Icons.Default.Person, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                        KpiCard("Séances auj.", "${todaySlots.size}", Icons.Default.DateRange, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiCard("Encaissé", formatDzd(totalRevenue), Icons.Default.CheckCircle, KrenoPositive, KrenoPositiveSoft, Modifier.weight(1f))
                        KpiCard("Reste à percevoir", formatDzd(totalRemaining), Icons.Default.Info, KrenoAmber, KrenoAmberSoft, Modifier.weight(1f))
                    }
                }
            }

            // Two-column split on tablet/landscape, stacked on portrait
            if (isTwoPane) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SectionTitle("Prochaines séances", "${upcomingSlots.size} à venir")
                            if (upcomingSlots.isEmpty()) {
                                EmptyCard("Aucune séance planifiée à venir.")
                            } else {
                                upcomingSlots.forEach { slot -> SlotRowCard(slot) }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SectionTitle("Derniers candidats", "Total : $totalStudents")
                            if (recentStudents.isEmpty()) {
                                EmptyCard("Aucun candidat enregistré.")
                            } else {
                                recentStudents.forEach { student ->
                                    val stage = computeStudentStage(student.id, bundle.exams, bundle.scheduleSlots)
                                    StudentRowCard(student, stage.label) { onOpenStudent(student) }
                                }
                            }
                        }
                    }
                }
            } else {
                item { SectionTitle("Prochaines séances", "${upcomingSlots.size} à venir") }
                if (upcomingSlots.isEmpty()) {
                    item { EmptyCard("Aucune séance planifiée à venir.") }
                } else {
                    items(upcomingSlots, key = { it.id }) { slot -> SlotRowCard(slot) }
                }

                item { SectionTitle("Derniers candidats inscrits", "Total : $totalStudents") }
                items(recentStudents, key = { it.id }) { student ->
                    val stage = computeStudentStage(student.id, bundle.exams, bundle.scheduleSlots)
                    StudentRowCard(student, stage.label) { onOpenStudent(student) }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, meta: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = KrenoSlate)
        Text(meta, fontSize = 12.sp, color = KrenoMuted)
    }
}

@Composable
private fun EmptyCard(message: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
        border = BorderStroke(1.dp, KrenoHairline),
    ) {
        Text(message, color = KrenoMuted, modifier = Modifier.padding(16.dp), fontSize = 14.sp)
    }
}

@Composable
private fun SlotRowCard(slot: ScheduleSlot) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
        border = BorderStroke(1.dp, KrenoHairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    slot.studentName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = KrenoSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${slot.date} • ${slot.timeStart}-${slot.timeEnd} • ${slot.instructorName}",
                    fontSize = 12.sp,
                    color = KrenoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = KrenoRaised,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, KrenoHairline),
            ) {
                Text(
                    slot.type.replaceFirstChar { it.uppercase() },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KrenoSlateMid,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun StudentRowCard(student: Student, stageLabel: String, onClick: () -> Unit) {
    val initials = student.fullName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
        border = BorderStroke(1.dp, KrenoHairline),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = KrenoAccentSoft, shape = CircleShape, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(initials, color = KrenoOnAccentSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    student.fullName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = KrenoSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${student.dossierNumber} • Cat. ${student.requestedCategory} • ${student.phoneNumber}",
                    fontSize = 12.sp,
                    color = KrenoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(color = KrenoAccentSoft, shape = RoundedCornerShape(8.dp)) {
                Text(
                    stageLabel,
                    color = KrenoOnAccentSoft,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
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
    accentBg: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
        border = BorderStroke(1.dp, KrenoHairline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(color = accentBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    value,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = KrenoSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    title,
                    fontSize = 12.sp,
                    color = KrenoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
