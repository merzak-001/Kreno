package dz.kreno.scanner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.ScannedCandidate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewCandidateScreen(
    scannedCandidate: ScannedCandidate?,
    scanStatusText: String,
    isNfcArmed: Boolean,
    isBusy: Boolean,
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

    LaunchedEffect(scannedCandidate) {
        if (scannedCandidate != null) {
            if (scannedCandidate.nin.isNotBlank()) nin = scannedCandidate.nin
            if (scannedCandidate.firstName.isNotBlank()) firstName = scannedCandidate.firstName
            if (scannedCandidate.lastName.isNotBlank()) lastName = scannedCandidate.lastName
            if (scannedCandidate.birthDate.isNotBlank()) birthDate = scannedCandidate.birthDate
            if (scannedCandidate.gender.isNotBlank()) gender = scannedCandidate.gender
            if (scannedCandidate.birthPlace.isNotBlank()) birthPlace = scannedCandidate.birthPlace
            if (scannedCandidate.address.isNotBlank()) address = scannedCandidate.address
        }
    }

    Scaffold(
        containerColor = KrenoBg,
        topBar = {
            TopAppBar(
                title = { Text("Scanner CNIBE", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
            )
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
                            "Scan Carte Nationale (MRZ + NFC)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = KrenoSlate,
                        )
                    }
                    Text(
                        "1. Scannez en direct la zone MRZ au verso de la carte.\n2. Posez ensuite la carte sur le capteur NFC du téléphone.",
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
                        Text("1. Scanner MRZ (Live)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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

            // ID Card Data Only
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
                        "Informations de la carte d'identité",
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
