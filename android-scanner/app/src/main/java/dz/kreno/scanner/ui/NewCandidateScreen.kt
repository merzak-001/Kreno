package dz.kreno.scanner.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.HeldLicenseDraft
import dz.kreno.scanner.ScannedCandidate

private val ALL_LICENSE_CATEGORIES = listOf("A1", "A", "B", "BE", "C1", "C1E", "C", "CE", "D", "DE", "F")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCandidateScreen(
    scannedCandidate: ScannedCandidate?,
    selectedCardType: String,
    scanStatusText: String,
    isNfcArmed: Boolean,
    isBusy: Boolean,
    onSelectCardType: (String) -> Unit,
    onStartLiveMrz: () -> Unit,
    onBack: () -> Unit,
    onSendToWeb: (ScannedCandidate) -> Unit,
) {
    var nin by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Homme") }
    var birthDate by remember { mutableStateOf("") }
    var birthPlace by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var heldLicenses by remember { mutableStateOf<List<HeldLicenseDraft>>(emptyList()) }

    LaunchedEffect(scannedCandidate) {
        if (scannedCandidate != null) {
            if (scannedCandidate.nin.isNotBlank()) nin = scannedCandidate.nin
            if (scannedCandidate.firstName.isNotBlank()) firstName = scannedCandidate.firstName
            if (scannedCandidate.lastName.isNotBlank()) lastName = scannedCandidate.lastName
            if (scannedCandidate.birthDate.isNotBlank()) birthDate = scannedCandidate.birthDate
            if (scannedCandidate.gender.isNotBlank()) gender = scannedCandidate.gender
            if (scannedCandidate.birthPlace.isNotBlank()) birthPlace = scannedCandidate.birthPlace
            if (scannedCandidate.address.isNotBlank()) address = scannedCandidate.address
            if (scannedCandidate.heldLicenses.isNotEmpty()) {
                heldLicenses = scannedCandidate.heldLicenses
            }
        }
    }

    val isDrivingLicenseForm = selectedCardType == "driving_license"
    val selectedTabIndex = if (isDrivingLicenseForm) 1 else 0

    Scaffold(
        containerColor = KrenoBg,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Scanner Candidat", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                        }
                    },
                )
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.White,
                    contentColor = KrenoEmerald,
                ) {
                    Tab(
                        selected = !isDrivingLicenseForm,
                        onClick = { onSelectCardType("cnibe") },
                        text = {
                            Text(
                                "Carte d'Identité",
                                fontWeight = if (!isDrivingLicenseForm) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp,
                            )
                        },
                    )
                    Tab(
                        selected = isDrivingLicenseForm,
                        onClick = { onSelectCardType("driving_license") },
                        text = {
                            Text(
                                if (heldLicenses.isNotEmpty()) "Permis (${heldLicenses.size})" else "Permis de Conduire",
                                fontWeight = if (isDrivingLicenseForm) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp,
                            )
                        },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Scanner Card (adapts to active form: ID Card vs Driving License)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isNfcArmed) Color(0xFFECFDF5) else Color.White,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = KrenoEmerald)
                        Text(
                            if (isDrivingLicenseForm) {
                                "Formulaire Permis de Conduire (MRZ + NFC)"
                            } else {
                                "Formulaire Carte Nationale CNIBE (MRZ + NFC)"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = KrenoSlate,
                        )
                    }

                    Text(
                        if (isDrivingLicenseForm) {
                            "Scannez le permis biométrique pour remplir automatiquement les informations du candidat + les catégories obtenues (ou saisissez-les manuellement)."
                        } else {
                            "1. Scannez en direct la zone MRZ au verso de la CNIBE.\n2. Posez ensuite la carte sur le capteur NFC du téléphone."
                        },
                        fontSize = 12.sp,
                        color = KrenoMuted,
                    )

                    Button(
                        onClick = onStartLiveMrz,
                        colors = ButtonDefaults.buttonColors(containerColor = KrenoEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isDrivingLicenseForm) "Scanner MRZ du Permis (Live)" else "Scanner MRZ CNIBE (Live)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Surface(
                        color = if (isNfcArmed) KrenoEmeraldLight else Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = scanStatusText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isNfcArmed) Color(0xFF065F46) else KrenoSlate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                        )
                    }
                }
            }

            if (isDrivingLicenseForm) {
                // FORM 2: DRIVING LICENSE EXTRA INFO FIRST (Categories, License Number, Dates, Authority)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Catégories du Permis (الأصناف المتحصل عليها)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = KrenoSlate,
                                )
                                Text(
                                    "Remplies par NFC ou ajoutées manuellement (si le candidat a une copie).",
                                    fontSize = 11.sp,
                                    color = KrenoMuted,
                                )
                            }
                            TextButton(
                                onClick = {
                                    val nextCat = ALL_LICENSE_CATEGORIES.firstOrNull { c ->
                                        heldLicenses.none { it.category == c }
                                    } ?: "B"
                                    heldLicenses = heldLicenses + HeldLicenseDraft(
                                        category = nextCat,
                                        licenseNumber = heldLicenses.firstOrNull()?.licenseNumber.orEmpty(),
                                        issuingAuthority = heldLicenses.firstOrNull()?.issuingAuthority.orEmpty(),
                                    )
                                },
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ajouter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (heldLicenses.isEmpty()) {
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "Aucune catégorie détectée. Scannez le permis via NFC ou appuyez sur « + Ajouter ».",
                                    fontSize = 12.sp,
                                    color = KrenoMuted,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        heldLicenses.forEachIndexed { idx, item ->
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Catégorie #${idx + 1}: ${item.category}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = KrenoSlate,
                                        )
                                        IconButton(
                                            onClick = {
                                                heldLicenses = heldLicenses.filterIndexed { i, _ -> i != idx }
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Supprimer",
                                                tint = KrenoRose,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ALL_LICENSE_CATEGORIES.forEach { cat ->
                                            FilterChip(
                                                selected = item.category == cat,
                                                onClick = {
                                                    heldLicenses = heldLicenses.mapIndexed { i, h ->
                                                        if (i == idx) h.copy(category = cat) else h
                                                    }
                                                },
                                                label = { Text(cat, fontSize = 11.sp) },
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = item.licenseNumber,
                                        onValueChange = { v ->
                                            heldLicenses = heldLicenses.mapIndexed { i, h ->
                                                if (i == idx) h.copy(licenseNumber = v) else h
                                            }
                                        },
                                        label = { Text("N° du permis (الرقم)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = item.obtainedDate,
                                            onValueChange = { v ->
                                                heldLicenses = heldLicenses.mapIndexed { i, h ->
                                                    if (i == idx) h.copy(obtainedDate = v) else h
                                                }
                                            },
                                            label = { Text("Date (AAAA-MM-JJ)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = item.expiryDate,
                                            onValueChange = { v ->
                                                heldLicenses = heldLicenses.mapIndexed { i, h ->
                                                    if (i == idx) h.copy(expiryDate = v) else h
                                                }
                                            },
                                            label = { Text("Expiration") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    OutlinedTextField(
                                        value = item.issuingAuthority,
                                        onValueChange = { v ->
                                            heldLicenses = heldLicenses.mapIndexed { i, h ->
                                                if (i == idx) h.copy(issuingAuthority = v) else h
                                            }
                                        },
                                        label = { Text("Autorité d'émission (هيئة الإصدار)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SHARED CANDIDATE IDENTITY FIELDS (filled by ID Card OR by Driving License)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        if (isDrivingLicenseForm) {
                            "Informations du titulaire (depuis le permis)"
                        } else {
                            "Informations de la carte d'identité (CNIBE)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = KrenoSlate,
                    )

                    OutlinedTextField(
                        value = nin,
                        onValueChange = { nin = it },
                        label = { Text("NIN (Numéro National)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it },
                            label = { Text("Prénom") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            label = { Text("Nom") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Homme", "Femme").forEach { g ->
                            FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                        }
                    }

                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text("Date de naissance (AAAA-MM-JJ)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = birthPlace,
                        onValueChange = { birthPlace = it },
                        label = { Text("Lieu de naissance") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Adresse") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (!isDrivingLicenseForm && heldLicenses.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${heldLicenses.size} catégorie(s) de permis incluse(s) : ${heldLicenses.joinToString(", ") { it.category }}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF065F46),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onSelectCardType("driving_license") }) {
                                    Text("Voir", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSendToWeb(
                                ScannedCandidate(
                                    nin = nin.trim(),
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    birthDate = birthDate.trim(),
                                    gender = gender,
                                    birthPlace = birthPlace.trim(),
                                    address = address.trim(),
                                    cardType = selectedCardType,
                                    heldLicenses = heldLicenses.filter { it.category.isNotBlank() },
                                )
                            )
                        },
                        enabled = !isBusy && firstName.isNotBlank() && lastName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Envoyer vers le PC Web", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
