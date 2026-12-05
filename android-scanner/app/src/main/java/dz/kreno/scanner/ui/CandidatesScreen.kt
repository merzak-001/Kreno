package dz.kreno.scanner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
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
fun CandidatesScreen(
    bundle: SchoolBundle,
    onNewCandidate: () -> Unit,
    onOpenStudent: (Student) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, bundle.students) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) bundle.students
        else bundle.students.filter {
            it.fullName.lowercase().contains(q) ||
                it.dossierNumber.lowercase().contains(q) ||
                it.nin.lowercase().contains(q) ||
                it.phoneNumber.lowercase().contains(q)
        }
    }

    Scaffold(
        containerColor = KrenoBg,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewCandidate,
                containerColor = KrenoEmerald,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nouveau + NFC") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Rechercher nom, NIN, dossier, tél...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "${filtered.size} candidat(s)",
                fontSize = 12.sp,
                color = KrenoMuted,
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
            ) {
                items(filtered, key = { it.id }) { student ->
                    val stage = computeStudentStage(student.id, bundle.exams, bundle.scheduleSlots)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.clickable { onOpenStudent(student) },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    student.fullName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = KrenoSlate,
                                )
                                Surface(
                                    color = KrenoEmeraldLight,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        stage.label,
                                        color = Color(0xFF065F46),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(
                                "${student.dossierNumber} • Cat. ${student.requestedCategory} • ${student.phoneNumber}",
                                fontSize = 13.sp,
                                color = KrenoMuted,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "Payé: ${formatDzd(student.amountPaid)}",
                                    fontSize = 12.sp,
                                    color = KrenoEmerald,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    "Reste: ${formatDzd(student.remainingBalance)}",
                                    fontSize = 12.sp,
                                    color = if (student.remainingBalance > 0) KrenoAmber else KrenoMuted,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
