package dz.kreno.scanner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    val todaySlots = remember(bundle.scheduleSlots, today) {
        bundle.scheduleSlots.filter { it.date == today && it.status == "scheduled" }
    }
    val allUpcomingSlots = remember(bundle.scheduleSlots, today) {
        bundle.scheduleSlots.filter { it.date >= today && it.status == "scheduled" }
    }

    // Progressive scroll-based loading (never renders all lists upfront)
    var visibleSlotsLimit by remember(bundle.scheduleSlots.size) { mutableIntStateOf(3) }
    var visibleStudentsLimit by remember(bundle.students.size) { mutableIntStateOf(5) }
    val listState = rememberLazyListState()

    val reachedBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= totalItems - 2
        }
    }

    LaunchedEffect(reachedBottom, visibleStudentsLimit, totalStudents) {
        if (reachedBottom && visibleStudentsLimit < totalStudents) {
            visibleStudentsLimit = (visibleStudentsLimit + 8).coerceAtMost(totalStudents)
        }
    }

    val displayedSlots = remember(allUpcomingSlots, visibleSlotsLimit) {
        allUpcomingSlots.take(visibleSlotsLimit)
    }
    val displayedStudents = remember(bundle.students, visibleStudentsLimit) {
        bundle.students.take(visibleStudentsLimit)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val horizontalPad = if (isWide) 24.dp else 16.dp

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Clean School Summary Header (no scanner clutter)
            item(key = "header") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = KrenoSlate),
                    border = BorderStroke(1.dp, Color(0xFF1E293B)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            bundle.school.name.ifBlank { tr("Kreno Auto-École", "كرينو لتعليم السياقة") },
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "$totalStudents ${tr("candidats", "مترشح")} • ${bundle.vehicles.count { it.isActive }} ${tr("véhicules", "مركبات")} • ${bundle.mentors.count { it.isActive }} ${tr("moniteurs", "مدربون")}",
                            color = KrenoOnDarkMuted,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            // 2. Simple 2x2 KPI Grid (4 columns in landscape/tablet)
            if (isWide) {
                item(key = "kpi_wide") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiCard(tr("Candidats", "المترشحون"), "$totalStudents", Icons.Default.Person, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                        KpiCard(tr("Séances auj.", "حصص اليوم"), "${todaySlots.size}", Icons.Default.DateRange, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                        KpiCard(tr("Encaissé", "المحصل"), formatDzdLoc(totalRevenue), Icons.Default.CheckCircle, KrenoPositive, KrenoPositiveSoft, Modifier.weight(1f))
                        KpiCard(tr("Reste", "الباقي"), formatDzdLoc(totalRemaining), Icons.Default.Info, KrenoAmber, KrenoAmberSoft, Modifier.weight(1f))
                    }
                }
            } else {
                item(key = "kpi_row1") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiCard(tr("Candidats", "المترشحون"), "$totalStudents", Icons.Default.Person, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                        KpiCard(tr("Séances auj.", "حصص اليوم"), "${todaySlots.size}", Icons.Default.DateRange, KrenoAccent, KrenoAccentSoft, Modifier.weight(1f))
                    }
                }
                item(key = "kpi_row2") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KpiCard(tr("Encaissé", "المحصل"), formatDzdLoc(totalRevenue), Icons.Default.CheckCircle, KrenoPositive, KrenoPositiveSoft, Modifier.weight(1f))
                        KpiCard(tr("Reste", "الباقي"), formatDzdLoc(totalRemaining), Icons.Default.Info, KrenoAmber, KrenoAmberSoft, Modifier.weight(1f))
                    }
                }
            }

            // 3. Upcoming Sessions (compact, first 3)
            item(key = "slots_header") {
                SectionTitle(
                    tr("Prochaines séances", "الحصص القادمة"),
                    "${displayedSlots.size}/${allUpcomingSlots.size}",
                )
            }
            if (displayedSlots.isEmpty()) {
                item(key = "slots_empty") {
                    EmptyCard(tr("Aucune séance planifiée à venir.", "لا توجد حصص مبرمجة قادمة."))
                }
            } else {
                items(displayedSlots, key = { "slot_${it.id}" }) { slot -> SlotRowCard(slot) }
                if (visibleSlotsLimit < allUpcomingSlots.size) {
                    item(key = "slots_more") {
                        TextButton(
                            onClick = { visibleSlotsLimit += 5 },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                tr(
                                    "Voir plus (${allUpcomingSlots.size - visibleSlotsLimit})",
                                    "عرض المزيد (${allUpcomingSlots.size - visibleSlotsLimit})",
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KrenoAccent,
                            )
                        }
                    }
                }
            }

            // 4. Recent Candidates (lazy-loaded on scroll)
            item(key = "students_header") {
                SectionTitle(
                    tr("Candidats récents", "أحدث المترشحين"),
                    "${displayedStudents.size}/$totalStudents",
                )
            }
            if (displayedStudents.isEmpty()) {
                item(key = "students_empty") {
                    EmptyCard(tr("Aucun candidat enregistré.", "لا يوجد مترشحون مسجلون."))
                }
            } else {
                items(displayedStudents, key = { "st_${it.id}" }) { student ->
                    val stage = computeStudentStage(student.id, bundle.exams, bundle.scheduleSlots)
                    StudentRowCard(student, stageLabel(stage)) { onOpenStudent(student) }
                }
                if (visibleStudentsLimit < totalStudents) {
                    item(key = "students_scroll_hint") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                tr(
                                    "Faites défiler pour charger plus...",
                                    "مرر للأسفل لتحميل المزيد...",
                                ),
                                fontSize = 12.sp,
                                color = KrenoMuted,
                            )
                        }
                    }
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
        Text(meta, fontSize = 12.sp, color = KrenoMuted, fontWeight = FontWeight.Medium)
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
                    disciplineLabel(slot.type),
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
private fun StudentRowCard(student: Student, stageLabelText: String, onClick: () -> Unit) {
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
            CandidateAvatar(
                fullName = student.fullName,
                photoUrl = student.photoUrl,
                width = 42.dp,
                height = 46.dp,
                cornerRadius = 10.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    student.fullName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = KrenoSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (student.fullNameAr.isNotBlank()) {
                    Text(
                        student.fullNameAr,
                        fontSize = 12.sp,
                        color = KrenoSlateMid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "${student.dossierNumber} • ${student.requestedCategory} • ${student.phoneNumber}",
                    fontSize = 12.sp,
                    color = KrenoMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(color = KrenoAccentSoft, shape = RoundedCornerShape(8.dp)) {
                Text(
                    stageLabelText,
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
