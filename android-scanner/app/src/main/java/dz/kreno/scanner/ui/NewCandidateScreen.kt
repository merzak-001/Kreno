package dz.kreno.scanner.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.HeldLicenseDraft
import dz.kreno.scanner.ScannedCandidate

private val ALL_LICENSE_CATEGORIES = listOf("A1", "A", "B", "BE", "C1", "C1E", "C", "CE", "D", "DE", "F")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCandidateScreen(
    scanSessionKey: Int,
    scannedCandidate: ScannedCandidate?,
    selectedCardType: String,
    scanStatusText: String,
    isNfcArmed: Boolean,
    hasNfcHardware: Boolean,
    isBusy: Boolean,
    onSelectCardType: (String) -> Unit,
    onStartLiveMrz: () -> Unit,
    onStartFrontCamera: () -> Unit,
    onBack: () -> Unit,
    onSendToWeb: (ScannedCandidate) -> Unit,
) {
    var nin by remember(scanSessionKey) { mutableStateOf("") }
    var firstName by remember(scanSessionKey) { mutableStateOf("") }
    var lastName by remember(scanSessionKey) { mutableStateOf("") }
    var firstNameAr by remember(scanSessionKey) { mutableStateOf("") }
    var lastNameAr by remember(scanSessionKey) { mutableStateOf("") }
    var gender by remember(scanSessionKey) { mutableStateOf("Homme") }
    var birthDate by remember(scanSessionKey) { mutableStateOf("") }
    var birthPlace by remember(scanSessionKey) { mutableStateOf("") }
    var address by remember(scanSessionKey) { mutableStateOf("") }
    var heldLicenses by remember(scanSessionKey) { mutableStateOf<List<HeldLicenseDraft>>(emptyList()) }
    var photoBase64 by remember(scanSessionKey) { mutableStateOf("") }
    var lastAppliedScan by remember(scanSessionKey) { mutableStateOf<ScannedCandidate?>(null) }

    val photoBitmap = remember(photoBase64) {
        if (photoBase64.isBlank()) null
        else runCatching {
            val clean = photoBase64.substringAfter("base64,", photoBase64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    LaunchedEffect(scanSessionKey, scannedCandidate) {
        if (scannedCandidate != null) {
            val prev = lastAppliedScan
            if (scannedCandidate.nin.isNotBlank() && (nin.isBlank() || scannedCandidate.nin != prev?.nin)) {
                nin = scannedCandidate.nin
            }
            if (scannedCandidate.firstName.isNotBlank() && (firstName.isBlank() || scannedCandidate.firstName != prev?.firstName)) {
                firstName = scannedCandidate.firstName
            }
            if (scannedCandidate.lastName.isNotBlank() && (lastName.isBlank() || scannedCandidate.lastName != prev?.lastName)) {
                lastName = scannedCandidate.lastName
            }
            if (scannedCandidate.firstNameAr.isNotBlank() && (firstNameAr.isBlank() || scannedCandidate.firstNameAr != prev?.firstNameAr)) {
                firstNameAr = scannedCandidate.firstNameAr
            }
            if (scannedCandidate.lastNameAr.isNotBlank() && (lastNameAr.isBlank() || scannedCandidate.lastNameAr != prev?.lastNameAr)) {
                lastNameAr = scannedCandidate.lastNameAr
            }
            if (scannedCandidate.birthDate.isNotBlank() && (birthDate.isBlank() || scannedCandidate.birthDate != prev?.birthDate)) {
                birthDate = scannedCandidate.birthDate
            }
            if (scannedCandidate.gender.isNotBlank() && (scannedCandidate.gender != prev?.gender || prev == null)) {
                gender = scannedCandidate.gender
            }
            if (scannedCandidate.birthPlace.isNotBlank() && (birthPlace.isBlank() || scannedCandidate.birthPlace != prev?.birthPlace)) {
                birthPlace = scannedCandidate.birthPlace
            }
            if (scannedCandidate.address.isNotBlank() && (address.isBlank() || scannedCandidate.address != prev?.address)) {
                address = scannedCandidate.address
            }
            if (scannedCandidate.heldLicenses.isNotEmpty() && (heldLicenses.isEmpty() || scannedCandidate.heldLicenses != prev?.heldLicenses)) {
                heldLicenses = scannedCandidate.heldLicenses
            }
            if (scannedCandidate.photoBase64.isNotBlank() && (photoBase64.isBlank() || scannedCandidate.photoBase64 != prev?.photoBase64)) {
                photoBase64 = scannedCandidate.photoBase64
            }
            lastAppliedScan = scannedCandidate
        }
    }

    val isDrivingLicenseForm = selectedCardType == "driving_license"
    val selectedTabIndex = if (isDrivingLicenseForm) 1 else 0

    Scaffold(
        containerColor = KrenoBg,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Scanner Candidat", fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                        }
                    },
                )
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.White,
                    contentColor = KrenoAccent,
                ) {
                    Tab(
                        selected = !isDrivingLicenseForm,
                        onClick = { onSelectCardType("cnibe") },
                        text = {
                            Text(
                                "Carte d'Identité",
                                fontWeight = if (!isDrivingLicenseForm) FontWeight.SemiBold else FontWeight.Normal,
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
                                fontWeight = if (isDrivingLicenseForm) FontWeight.SemiBold else FontWeight.Normal,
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
                    containerColor = if (isNfcArmed) KrenoAccentSoft else Color.White,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = KrenoAccent)
                        Text(
                            if (isDrivingLicenseForm) {
                                "Formulaire Permis de Conduire (MRZ + NFC)"
                            } else {
                                "Formulaire Carte Nationale CNIBE (MRZ + NFC)"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = KrenoSlate,
                        )
                    }

                    Text(
                        if (!hasNfcHardware) {
                            "Mode Caméra Uniquement (sans NFC) : scannez le Verso (MRZ) puis le Recto (Photo et NIN)."
                        } else if (isDrivingLicenseForm) {
                            "1. Scannez le Verso (MRZ) puis posez le permis sur le NFC.\n2. Scannez le Recto si besoin pour la photo et le NIN."
                        } else {
                            "1. Scannez le Verso (MRZ) puis posez la CNIBE sur le NFC.\n2. Scannez le Recto si besoin pour la photo."
                        },
                        fontSize = 12.sp,
                        color = KrenoMuted,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onStartLiveMrz,
                            colors = ButtonDefaults.buttonColors(containerColor = KrenoAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                "1. Verso (MRZ)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        OutlinedButton(
                            onClick = onStartFrontCamera,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                "2. Recto (Photo)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Surface(
                        color = if (isNfcArmed) KrenoAccentSoft else KrenoRaised,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = scanStatusText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isNfcArmed) KrenoOnAccentSoft else KrenoSlate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        )
                    }
                }
            }

            if (isDrivingLicenseForm) {
                // FORM 2: DRIVING LICENSE EXTRA INFO FIRST (Categories, License Number, Dates, Authority)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, KrenoHairline),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Catégories du Permis (الأصناف المتحصل عليها)",
                                    fontWeight = FontWeight.SemiBold,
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
                                color = KrenoBg,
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
                                color = KrenoBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Catégorie #${idx + 1}: ${item.category}",
                                            fontWeight = FontWeight.SemiBold,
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
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                border = androidx.compose.foundation.BorderStroke(1.dp, KrenoHairline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (isDrivingLicenseForm) {
                                "Informations du titulaire (depuis le permis)"
                            } else {
                                "Informations de la carte d'identité (CNIBE)"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = KrenoSlate,
                            modifier = Modifier.weight(1f),
                        )
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap,
                                contentDescription = "Photo du titulaire",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp, 68.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, KrenoHairline, RoundedCornerShape(8.dp)),
                            )
                        }
                    }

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
                        OutlinedTextField(
                            value = firstNameAr,
                            onValueChange = { firstNameAr = it },
                            label = { Text("الاسم (بالعربية)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lastNameAr,
                            onValueChange = { lastNameAr = it },
                            label = { Text("اللقب (بالعربية)") },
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
                            color = KrenoAccentSoft,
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
                                    color = KrenoOnAccentSoft,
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
                                    firstNameAr = firstNameAr.trim(),
                                    lastNameAr = lastNameAr.trim(),
                                    birthDate = birthDate.trim(),
                                    gender = gender,
                                    birthPlace = birthPlace.trim(),
                                    address = address.trim(),
                                    cardType = selectedCardType,
                                    heldLicenses = heldLicenses.filter { it.category.isNotBlank() },
                                    photoBase64 = photoBase64,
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
                            Text("Envoyer vers le PC Web", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
