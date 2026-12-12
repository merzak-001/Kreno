package dz.kreno.scanner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FleetMentorsScreen(
    bundle: SchoolBundle,
    onBack: () -> Unit,
    onToggleVehicle: (Vehicle) -> Unit,
    onCreateVehicle: (brand: String, model: String, plate: String, cat: String) -> Unit,
    onToggleMentor: (Mentor) -> Unit,
    onCreateMentor: (name: String, phone: String) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var showAddMentor by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = KrenoBg,
        topBar = {
            TopAppBar(
                title = { Text(tr("Flotte et moniteurs", "الأسطول والمدربون"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Retour", "رجوع"))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (tab == 0) showAddVehicle = true else showAddMentor = true },
                containerColor = KrenoAccent,
                contentColor = Color.White,
            ) {
                Icon(Icons.Default.Add, contentDescription = tr("Ajouter", "إضافة"))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("${tr("Véhicules", "المركبات")} (${bundle.vehicles.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("${tr("Moniteurs", "المدربون")} (${bundle.mentors.size})") })
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (tab == 0) {
                    items(bundle.vehicles, key = { it.id }) { v ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${v.brand} ${v.model}", fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                                    Text("${v.plateNumber} • ${tr("Cat.", "صنف")} ${v.category}", fontSize = 12.sp, color = KrenoMuted)
                                    if (v.technicalControlExpiry.isNotBlank() || v.insuranceExpiry.isNotBlank()) {
                                        Text(
                                            "${tr("CT", "المراقبة التقنية")}: ${v.technicalControlExpiry.ifBlank { "—" }} • ${tr("Assur", "التأمين")}: ${v.insuranceExpiry.ifBlank { "—" }}",
                                            fontSize = 11.sp,
                                            color = KrenoMuted,
                                        )
                                    }
                                }
                                Switch(checked = v.isActive, onCheckedChange = { onToggleVehicle(v) })
                            }
                        }
                    }
                } else {
                    items(bundle.mentors, key = { it.id }) { m ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.name, fontWeight = FontWeight.SemiBold, color = KrenoSlate)
                                    Text(m.phone.ifBlank { tr("Sans téléphone", "بدون رقم هاتف") }, fontSize = 12.sp, color = KrenoMuted)
                                }
                                Switch(checked = m.isActive, onCheckedChange = { onToggleMentor(m) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddVehicle) {
        var brand by remember { mutableStateOf("") }
        var model by remember { mutableStateOf("") }
        var plate by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("B") }
        AlertDialog(
            onDismissRequest = { showAddVehicle = false },
            title = { Text(tr("Nouveau véhicule", "مركبة جديدة")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text(tr("Marque", "العلامة")) }, singleLine = true)
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text(tr("Modèle", "الطراز")) }, singleLine = true)
                    OutlinedTextField(value = plate, onValueChange = { plate = it }, label = { Text(tr("Matricule", "رقم التسجيل")) }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text(tr("Catégorie", "الصنف")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (brand.isNotBlank() && plate.isNotBlank()) {
                        onCreateVehicle(brand, model, plate, cat)
                        showAddVehicle = false
                    }
                }) { Text(tr("Ajouter", "إضافة")) }
            },
            dismissButton = { TextButton(onClick = { showAddVehicle = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }

    if (showAddMentor) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMentor = false },
            title = { Text(tr("Nouveau moniteur", "مدرب جديد")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Nom complet", "الاسم الكامل")) }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(tr("Téléphone", "رقم الهاتف")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreateMentor(name, phone)
                        showAddMentor = false
                    }
                }) { Text(tr("Ajouter", "إضافة")) }
            },
            dismissButton = { TextButton(onClick = { showAddMentor = false }) { Text(tr("Annuler", "إلغاء")) } },
        )
    }
}
