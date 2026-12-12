package dz.kreno.scanner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
                it.fullNameAr.lowercase().contains(q) ||
                it.dossierNumber.lowercase().contains(q) ||
                it.nin.lowercase().contains(q) ||
                it.phoneNumber.lowercase().contains(q)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val columns = if (isWide) 2 else 1
        val horizontalPad = if (isWide) 24.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad),
        ) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr("Rechercher par nom, NIN, dossier ou téléphone", "بحث بالاسم، رقم التعريف، الملف أو الهاتف")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = KrenoMuted) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = tr("Effacer", "مسح"))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KrenoSurface,
                    unfocusedContainerColor = KrenoSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "${filtered.size} ${tr("candidat(s) trouvé(s)", "مترشح")}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = KrenoMuted,
            )
            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                items(filtered, key = { it.id }) { student ->
                    val stage = computeStudentStage(student.id, bundle.exams, bundle.scheduleSlots)

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                        border = BorderStroke(1.dp, KrenoHairline),
                        modifier = Modifier.clickable { onOpenStudent(student) },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CandidateAvatar(
                                    fullName = student.fullName,
                                    photoUrl = student.photoUrl,
                                    width = 44.dp,
                                    height = 50.dp,
                                    cornerRadius = 10.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        student.fullName,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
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
                                        stageLabel(stage),
                                        color = KrenoOnAccentSoft,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            HorizontalDivider(color = KrenoHairline, thickness = 0.75.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${tr("Payé", "المدفوع")} : ${formatDzdLoc(student.amountPaid)}",
                                    fontSize = 12.sp,
                                    color = KrenoPositive,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${tr("Reste", "الباقي")} : ${formatDzdLoc(student.remainingBalance)}",
                                    fontSize = 12.sp,
                                    color = if (student.remainingBalance > 0) KrenoAmber else KrenoMuted,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
