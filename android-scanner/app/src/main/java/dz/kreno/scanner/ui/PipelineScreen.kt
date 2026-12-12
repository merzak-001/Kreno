package dz.kreno.scanner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
fun PipelineScreen(
    bundle: SchoolBundle,
    onOpenStudent: (Student) -> Unit,
    onAdvanceStage: (Student, PipelineStage) -> Unit,
) {
    var selectedStage by remember { mutableStateOf(PipelineStage.CODE) }
    val grouped = remember(bundle.students, bundle.exams, bundle.scheduleSlots) {
        bundle.students.groupBy { computeStudentStage(it.id, bundle.exams, bundle.scheduleSlots) }
    }
    val list = grouped[selectedStage].orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PipelineStage.entries.forEach { stage ->
                val count = grouped[stage]?.size ?: 0
                FilterChip(
                    selected = selectedStage == stage,
                    onClick = { selectedStage = stage },
                    label = { Text("${stageLabel(stage)} ($count)") },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (list.isEmpty()) {
                item {
                    val stageName = stageLabel(selectedStage)
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, KrenoHairline),
                    ) {
                        Text(
                            tr(
                                "Aucun candidat dans l'étape « $stageName ».",
                                "لا يوجد مرشح في مرحلة « $stageName ».",
                            ),
                            color = KrenoMuted,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(list, key = { it.id }) { student ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, KrenoHairline),
                        modifier = Modifier.clickable { onOpenStudent(student) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CandidateAvatar(
                                fullName = student.fullName,
                                photoUrl = student.photoUrl,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(student.fullName, fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                                Text(
                                    "${student.dossierNumber} • ${tr("Cat.", "صنف")} ${student.requestedCategory}",
                                    fontSize = 12.sp,
                                    color = KrenoMuted,
                                )
                            }
                            if (selectedStage != PipelineStage.PERMIS_OBTENU) {
                                TextButton(onClick = { onAdvanceStage(student, selectedStage) }) {
                                    Text(tr("Valider", "تأكيد"), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
