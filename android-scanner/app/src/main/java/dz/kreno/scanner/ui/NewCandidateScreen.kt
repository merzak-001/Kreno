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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = KrenoSurface,
                        titleContentColor = KrenoSlate,
                        navigationIconContentColor = KrenoSlate,
                    ),
                    title = {
                        Column {
                            Text(tr("Nouveau Candidat", "مرشح جديد"), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = KrenoSlate)
                            Text(tr("Scan MRZ • NFC • Recto", "مسح MRZ • NFC • الوجه الأمامي"), fontSize = 12.sp, color = KrenoMuted)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Retour", "رجوع"))
                        }
                    },
                )
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = KrenoSurface,
                    contentColor = KrenoAccent,
                ) {
                    Tab(
                        selected = !isDrivingLicenseForm,
                        onClick = { onSelectCardType("cnibe") },
                        text = {
                            Text(
                                tr("Carte d'Identité", "بطاقة التعريف"),
                                fontWeight = if (!isDrivingLicenseForm) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (!isDrivingLicenseForm) KrenoAccent else KrenoMuted,
                                fontSize = 13.sp,
                            )
                        },
                    )
                    Tab(
                        selected = isDrivingLicenseForm,
                        onClick = { onSelectCardType("driving_license") },
                        text = {
                            Text(
                                if (heldLicenses.isNotEmpty()) "${tr("Permis", "رخصة السياقة")} (${heldLicenses.size})" else tr("Permis de Conduire", "رخصة السياقة"),
                                fontWeight = if (isDrivingLicenseForm) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isDrivingLicenseForm) KrenoAccent else KrenoMuted,
                                fontSize = 13.sp,
                            )
                        },
                    )
                }
                HorizontalDivider(color = KrenoHairline, thickness = 1.dp)
            }
        },
        bottomBar = {
            Surface(
                color = KrenoSurface,
                shadowElevation = 6.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, KrenoHairline),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KrenoAccent,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(tr("Envoyer vers le PC Web", "إرسال إلى الحاسوب"), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Step-by-Step Scanner Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = KrenoSurface),
                border = androidx.compose.foundation.BorderStroke(
                    width = if (isNfcArmed) 1.5.dp else 1.dp,
                    color = if (isNfcArmed) KrenoAccent else KrenoHairline,
                ),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = KrenoAccent, modifier = Modifier.size(20.dp))
                            Text(
                                if (isDrivingLicenseForm) tr("Scanner Permis de Conduire", "مسح رخصة السياقة") else tr("Scanner Carte d'Identité (CNIBE)", "مسح بطاقة التعريف (CNIBE)"),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = KrenoSlate,
                            )
                        }
                        if (isNfcArmed) {
                            Surface(color = KrenoPositiveSoft, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    tr("NFC prêt", "NFC جاهز"),
                                    color = KrenoPositive,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Text(
                        if (!hasNfcHardware) {
                            tr(
                                "1. Scannez le Verso (MRZ)  •  2. Scannez le Recto (Photo + NIN).",
                                "1. امسح الظهر (MRZ)  •  2. امسح الوجه الأمامي (الصورة + NIN).",
                            )
                        } else {
                            tr(
                                "1. Scannez le Verso (MRZ) puis posez la carte sur le NFC.\n2. Scannez le Recto pour la photo et le NIN si besoin.",
                                "1. امسح الظهر (MRZ) ثم ضع البطاقة على NFC.\n2. امسح الوجه الأمامي للصورة ورقم التعريف عند الحاجة.",
                            )
                        },
                        fontSize = 12.sp,
                        color = KrenoMuted,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onStartLiveMrz,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KrenoAccent,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(tr("1. Verso (MRZ)", "1. الظهر (MRZ)"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onStartFrontCamera,
                            border = androidx.compose.foundation.BorderStroke(1.dp, KrenoAccent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KrenoAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(tr("2. Recto (Photo)", "2. الوجه (الصورة)"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Surface(
                        color = if (isNfcArmed) KrenoAccentSoft else KrenoRaised,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isNfcArmed) KrenoAccent.copy(alpha = 0.3f) else KrenoHairline,
                        ),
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
                                    tr("Catégories du Permis", "أصناف الرخصة المتحصل عليها"),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = KrenoSlate,
                                )
                                Text(
                                    tr(
                                        "Remplies par NFC ou ajoutées manuellement (si le candidat a une copie).",
                                        "تُملأ عبر NFC أو تُضاف يدوياً (إذا كان لدى المرشح نسخة).",
                                    ),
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
                                Text(tr("Ajouter", "إضافة"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (heldLicenses.isEmpty()) {
                            Surface(
                                color = KrenoBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    tr(
                                        "Aucune catégorie détectée. Scannez le permis via NFC ou appuyez sur « + Ajouter ».",
                                        "لم يتم اكتشاف أي صنف. امسح الرخصة عبر NFC أو اضغط على « + إضافة ».",
                                    ),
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
                                            "${tr("Catégorie", "صنف")} #${idx + 1}: ${item.category}",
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
                                                contentDescription = tr("Supprimer", "حذف"),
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
                                        label = { Text(tr("N° du permis", "رقم الرخصة")) },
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
                                            label = { Text(tr("Date (AAAA-MM-JJ)", "التاريخ (YYYY-MM-DD)")) },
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
                                            label = { Text(tr("Expiration", "تاريخ الانتهاء")) },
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
                                        label = { Text(tr("Autorité d'émission", "هيئة الإصدار")) },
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
                                tr("Informations du titulaire (depuis le permis)", "معلومات صاحب الرخصة (من رخصة السياقة)")
                            } else {
                                tr("Informations de la carte d'identité (CNIBE)", "معلومات بطاقة التعريف (CNIBE)")
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = KrenoSlate,
                            modifier = Modifier.weight(1f),
                        )
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap,
                                contentDescription = tr("Photo du titulaire", "صورة صاحب البطاقة"),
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
                        label = { Text(tr("NIN (Numéro National)", "رقم التعريف الوطني (NIN)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it },
                            label = { Text(tr("Prénom", "الاسم (باللاتينية)")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            label = { Text(tr("Nom", "اللقب (باللاتينية)")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firstNameAr,
                            onValueChange = { firstNameAr = it },
                            label = { Text(tr("Prénom (Arabe)", "الاسم (بالعربية)")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lastNameAr,
                            onValueChange = { lastNameAr = it },
                            label = { Text(tr("Nom (Arabe)", "اللقب (بالعربية)")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Homme" to tr("Homme", "ذكر"), "Femme" to tr("Femme", "أنثى")).forEach { (g, lbl) ->
                            FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(lbl) })
                        }
                    }

                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text(tr("Date de naissance (AAAA-MM-JJ)", "تاريخ الميلاد (YYYY-MM-DD)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = birthPlace,
                        onValueChange = { birthPlace = it },
                        label = { Text(tr("Lieu de naissance", "مكان الميلاد")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(tr("Adresse", "العنوان")) },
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
                                    tr(
                                        "${heldLicenses.size} catégorie(s) de permis incluse(s) : ${heldLicenses.joinToString(", ") { it.category }}",
                                        "تم تضمين ${heldLicenses.size} صنف من الرخصة: ${heldLicenses.joinToString(", ") { it.category }}",
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = KrenoOnAccentSoft,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onSelectCardType("driving_license") }) {
                                    Text(tr("Voir", "عرض"), fontSize = 12.sp)
                                }
                            }
                        }
                    }

                }
            }
        }
    }
}
