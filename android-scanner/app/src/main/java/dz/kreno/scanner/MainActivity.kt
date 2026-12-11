package dz.kreno.scanner

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dz.kreno.scanner.ui.*
import java.util.Calendar
import java.util.concurrent.Executors

private enum class MainTab(val label: String) {
    DASHBOARD("Accueil"),
    CANDIDATES("Candidats"),
    PIPELINE("Pipeline"),
    SCHEDULE("Planning"),
    FINANCES("Finances"),
}

private sealed interface SubScreen {
    data object None : SubScreen
    data object NewCandidate : SubScreen
    data object LiveMrzScanner : SubScreen
    data class CandidateDetail(val studentId: String) : SubScreen
    data object FleetMentors : SubScreen
}

class MainActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private var nfcAdapter: NfcAdapter? = null

    private var sessionState = mutableStateOf<SupabaseSession?>(null)
    private var bundleState = mutableStateOf<SchoolBundle?>(null)
    private var isLoadingState = mutableStateOf(false)
    private var isBusyState = mutableStateOf(false)
    private var loginErrorState = mutableStateOf<String?>(null)
    private var loadErrorState = mutableStateOf<String?>(null)

    private var activeTabState = mutableStateOf(MainTab.DASHBOARD)
    private var subScreenState = mutableStateOf<SubScreen>(SubScreen.None)

    // Scanner state for NewCandidateScreen
    private var mrzBacKey: MrzBacKey? = null
    private var selectedCardTypeState = mutableStateOf("cnibe")
    private var isNfcArmedState = mutableStateOf(false)
    private var scanStatusState = mutableStateOf("En attente : scannez en direct la zone MRZ (verso).")
    private var scannedCandidateState = mutableStateOf<ScannedCandidate?>(null)
    private var syncToWebState = mutableStateOf(true)

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            subScreenState.value = SubScreen.LiveMrzScanner
        } else {
            toast("Permission caméra requise pour lire la zone MRZ")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        restoreSession()
        if (sessionState.value != null) {
            refreshBundle()
        }

        setContent {
            KrenoTheme {
                val session = sessionState.value
                val bundle = bundleState.value
                val isLoading = isLoadingState.value
                val isBusy = isBusyState.value

                if (session == null) {
                    LoginScreen(
                        isLoading = isLoading,
                        errorMessage = loginErrorState.value,
                        onLogin = { email, password -> performLogin(email, password) },
                    )
                } else if (bundle == null) {
                    val loadErr = loadErrorState.value
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (loadErr == null) {
                                CircularProgressIndicator(color = KrenoEmerald)
                                Text("Chargement des données Supabase...", color = KrenoMuted)
                            } else {
                                Text("Impossible de charger les données", fontWeight = FontWeight.Bold, color = KrenoRose)
                                Text(loadErr, color = KrenoMuted, style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { refreshBundle() }) { Text("Réessayer") }
                            }
                            TextButton(onClick = { logout() }) { Text("Se reconnecter / Changer de compte") }
                        }
                    }
                } else {
                    when (val sub = subScreenState.value) {
                        SubScreen.LiveMrzScanner -> {
                            LiveMrzScannerScreen(
                                onMrzDetected = { parsed ->
                                    mrzBacKey = parsed
                                    if (parsed.cardType == "driving_license") {
                                        selectedCardTypeState.value = "driving_license"
                                    }
                                    val effectiveType = if (parsed.cardType == "driving_license") "driving_license" else selectedCardTypeState.value
                                    isNfcArmedState.value = true
                                    val existingHeld = scannedCandidateState.value?.heldLicenses.orEmpty()
                                    val seededHeld = if (effectiveType == "driving_license" && existingHeld.isEmpty()) {
                                        listOf(
                                            HeldLicenseDraft(
                                                category = "B",
                                                licenseNumber = parsed.documentNumber,
                                                expiryDate = MrzHelper.yyMmDdToIso(parsed.expiryDateYYMMDD, isBirthDate = false),
                                            )
                                        )
                                    } else existingHeld
                                    scannedCandidateState.value = ScannedCandidate(
                                        nin = parsed.optionalNin,
                                        firstName = parsed.firstName,
                                        lastName = parsed.lastName,
                                        birthDate = MrzHelper.yyMmDdToIso(parsed.birthDateYYMMDD, isBirthDate = true),
                                        gender = parsed.gender,
                                        cardType = effectiveType,
                                        heldLicenses = seededHeld,
                                    )
                                    val cardLabel = if (effectiveType == "driving_license") "Permis" else "Doc"
                                    scanStatusState.value = "MRZ détectée ($cardLabel ${parsed.documentNumber}) ! Posez maintenant la carte sur le capteur NFC."
                                    subScreenState.value = SubScreen.NewCandidate
                                },
                                onClose = { subScreenState.value = SubScreen.NewCandidate },
                            )
                        }

                        SubScreen.NewCandidate -> {
                            NewCandidateScreen(
                                scannedCandidate = scannedCandidateState.value,
                                selectedCardType = selectedCardTypeState.value,
                                scanStatusText = scanStatusState.value,
                                isNfcArmed = isNfcArmedState.value,
                                isBusy = isBusy,
                                onSelectCardType = { type ->
                                    selectedCardTypeState.value = type
                                    if (!isNfcArmedState.value) {
                                        scanStatusState.value = if (type == "driving_license") {
                                            "Mode Permis : scannez la zone MRZ du permis ou saisissez manuellement."
                                        } else {
                                            "En attente : scannez en direct la zone MRZ (verso)."
                                        }
                                    }
                                },
                                onStartLiveMrz = { launchCameraForMrz() },
                                onBack = { subScreenState.value = SubScreen.None },
                                onSendToWeb = { candidate ->
                                    sendDraftToWeb(session, candidate)
                                },
                            )
                        }

                        is SubScreen.CandidateDetail -> {
                            val student = bundle.students.find { it.id == sub.studentId }
                            if (student == null) {
                                subScreenState.value = SubScreen.None
                            } else {
                                CandidateDetailScreen(
                                    student = student,
                                    bundle = bundle,
                                    isBusy = isBusy,
                                    onBack = { subScreenState.value = SubScreen.None },
                                    onUpdateStudent = { first, last, phone, nin, cat, pkg, wilaya, commune ->
                                        runMutation("Dossier mis à jour") {
                                            SupabaseClient.updateStudent(session, student.id, first, last, phone, nin, cat, pkg, wilaya, commune)
                                        }
                                    },
                                    onAddPayment = { amount, method, notes ->
                                        runMutation("Paiement enregistré") {
                                            SupabaseClient.createPayment(session, student, amount, "installment", method, notes)
                                        }
                                    },
                                    onAddExam = { examType, result ->
                                        val attempts = bundle.exams.count { it.studentId == student.id && it.examType == examType } + 1
                                        runMutation("Examen enregistré") {
                                            SupabaseClient.createOrUpdateExam(session, student.id, examType, attempts, SupabaseClient.todayIso(), result)
                                        }
                                    },
                                    onAddSlot = { date, start, end, type, instructor ->
                                        runMutation("Séance planifiée") {
                                            SupabaseClient.createScheduleSlot(session, student, date, start, end, type, instructor)
                                        }
                                    },
                                )
                            }
                        }

                        SubScreen.FleetMentors -> {
                            FleetMentorsScreen(
                                bundle = bundle,
                                onBack = { subScreenState.value = SubScreen.None },
                                onToggleVehicle = { v ->
                                    runMutation("Véhicule mis à jour") {
                                        SupabaseClient.toggleVehicleActive(session, v.id, !v.isActive)
                                    }
                                },
                                onCreateVehicle = { brand, model, plate, cat ->
                                    runMutation("Véhicule ajouté") {
                                        SupabaseClient.createVehicle(session, brand, model, plate, cat)
                                    }
                                },
                                onToggleMentor = { m ->
                                    runMutation("Moniteur mis à jour") {
                                        SupabaseClient.toggleMentorActive(session, m.id, !m.isActive)
                                    }
                                },
                                onCreateMentor = { name, phone ->
                                    runMutation("Moniteur ajouté") {
                                        SupabaseClient.createMentor(session, name, phone)
                                    }
                                },
                            )
                        }

                        SubScreen.None -> {
                            MainScaffold(
                                activeTab = activeTabState.value,
                                schoolName = bundle.school.name,
                                isBusy = isBusy || isLoading,
                                onSelectTab = { activeTabState.value = it },
                                onRefresh = { refreshBundle() },
                                onLogout = { logout() },
                            ) { innerPadding ->
                                Box(Modifier.padding(innerPadding)) {
                                    when (activeTabState.value) {
                                        MainTab.DASHBOARD -> DashboardScreen(
                                            bundle = bundle,
                                            onNewCandidate = { openNewCandidate() },
                                            onOpenStudent = { subScreenState.value = SubScreen.CandidateDetail(it.id) },
                                            onOpenFleetMentors = { subScreenState.value = SubScreen.FleetMentors },
                                        )

                                        MainTab.CANDIDATES -> CandidatesScreen(
                                            bundle = bundle,
                                            onNewCandidate = { openNewCandidate() },
                                            onOpenStudent = { subScreenState.value = SubScreen.CandidateDetail(it.id) },
                                        )

                                        MainTab.PIPELINE -> PipelineScreen(
                                            bundle = bundle,
                                            onOpenStudent = { subScreenState.value = SubScreen.CandidateDetail(it.id) },
                                            onAdvanceStage = { student, currentStage ->
                                                val nextExam = when (currentStage) {
                                                    PipelineStage.EN_ATTENTE, PipelineStage.CODE -> "code"
                                                    PipelineStage.CRENEAU -> "creneau"
                                                    PipelineStage.CIRCUIT -> "circulation"
                                                    PipelineStage.PERMIS_OBTENU -> null
                                                }
                                                if (nextExam != null) {
                                                    val attempt = bundle.exams.count { it.studentId == student.id && it.examType == nextExam } + 1
                                                    runMutation("Étape validée !") {
                                                        SupabaseClient.createOrUpdateExam(
                                                            session,
                                                            student.id,
                                                            nextExam,
                                                            attempt,
                                                            SupabaseClient.todayIso(),
                                                            "passed",
                                                        )
                                                    }
                                                }
                                            },
                                        )

                                        MainTab.SCHEDULE -> ScheduleScreen(
                                            bundle = bundle,
                                            onUpdateSlotStatus = { slotId, status ->
                                                runMutation("Séance mise à jour") {
                                                    SupabaseClient.updateScheduleSlotStatus(session, slotId, status)
                                                }
                                            },
                                            onCreateSlot = { student, date, start, end, type, instructor ->
                                                runMutation("Séance planifiée") {
                                                    SupabaseClient.createScheduleSlot(session, student, date, start, end, type, instructor)
                                                }
                                            },
                                        )

                                        MainTab.FINANCES -> FinancesScreen(
                                            bundle = bundle,
                                            onAddPayment = { student, amount, method, notes ->
                                                runMutation("Paiement enregistré") {
                                                    SupabaseClient.createPayment(session, student, amount, "installment", method, notes)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun openNewCandidate() {
        mrzBacKey = null
        selectedCardTypeState.value = "cnibe"
        isNfcArmedState.value = false
        scannedCandidateState.value = null
        scanStatusState.value = "En attente : scannez en direct la zone MRZ (verso)."
        subScreenState.value = SubScreen.NewCandidate
    }

    private fun launchCameraForMrz() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            subScreenState.value = SubScreen.LiveMrzScanner
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onResume() {
        super.onResume()
        val adapter = nfcAdapter ?: return
        val intent = Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, flags)
        adapter.enableForegroundDispatch(this, pendingIntent, null, null)
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (subScreenState.value != SubScreen.NewCandidate) return

        val key = mrzBacKey
        if (key == null) {
            scanStatusState.value = "Photographiez d'abord la zone MRZ avant de poser la carte NFC."
            return
        }

        val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
        if (tag == null) return

        val effectiveType = selectedCardTypeState.value
        scanStatusState.value = if (effectiveType == "driving_license") {
            "Lecture de la puce du Permis en cours... ne bougez pas."
        } else {
            "Lecture de la puce CNIBE en cours... ne bougez pas."
        }
        executor.execute {
            val res = NfcReaderHelper.readCardTag(tag, key, effectiveType)
            runOnUiThread {
                res.onSuccess { candidate ->
                    val prev = scannedCandidateState.value
                    val merged = if (prev != null) {
                        ScannedCandidate(
                            nin = candidate.nin.ifBlank { prev.nin },
                            firstName = candidate.firstName.ifBlank { prev.firstName },
                            lastName = candidate.lastName.ifBlank { prev.lastName },
                            firstNameAr = candidate.firstNameAr.ifBlank { prev.firstNameAr },
                            lastNameAr = candidate.lastNameAr.ifBlank { prev.lastNameAr },
                            birthDate = candidate.birthDate.ifBlank { prev.birthDate },
                            gender = candidate.gender.ifBlank { prev.gender },
                            birthPlace = candidate.birthPlace.ifBlank { prev.birthPlace },
                            address = candidate.address.ifBlank { prev.address },
                            cardType = candidate.cardType,
                            heldLicenses = if (candidate.heldLicenses.isNotEmpty()) candidate.heldLicenses else prev.heldLicenses,
                        )
                    } else candidate
                    scannedCandidateState.value = merged
                    val session = sessionState.value
                    if (session != null) {
                        sendDraftToWeb(session, merged)
                    } else {
                        scanStatusState.value = "Lecture NFC réussie : ${merged.firstName} ${merged.lastName} !"
                    }
                }.onFailure { err ->
                    scanStatusState.value = "Erreur NFC : ${err.message}. Maintenez la carte immobile et réessayez."
                }
            }
        }
    }

    private fun sendDraftToWeb(session: SupabaseSession, candidate: ScannedCandidate) {
        isBusyState.value = true
        scanStatusState.value = "Envoi vers le PC Web (${candidate.firstName} ${candidate.lastName})..."
        executor.execute {
            val draftRes = SupabaseClient.createScanDraft(session, candidate)
            if (draftRes.isSuccess) {
                SupabaseClient.broadcastScan(session, candidate)
            }
            runOnUiThread {
                isBusyState.value = false
                draftRes.onSuccess { createdNew ->
                    if (createdNew) {
                        scanStatusState.value = "Envoyé au PC Web (${candidate.firstName} ${candidate.lastName}) !"
                        toast("Informations envoyées au PC Web")
                    } else {
                        scanStatusState.value = "Déjà envoyé au PC Web (${candidate.firstName} ${candidate.lastName}) — aucun doublon créé."
                        toast("Déjà envoyé au PC Web")
                    }
                }.onFailure { err ->
                    scanStatusState.value = "Lu (${candidate.firstName} ${candidate.lastName}), erreur envoi : ${err.message}"
                }
            }
        }
    }

    private fun performLogin(email: String, password: String) {
        isLoadingState.value = true
        loginErrorState.value = null
        executor.execute {
            val res = SupabaseClient.login(email, password)
            runOnUiThread {
                isLoadingState.value = false
                res.onSuccess { s ->
                    saveSession(s)
                    sessionState.value = s
                    refreshBundle()
                }.onFailure { err ->
                    loginErrorState.value = err.message ?: "Échec de connexion"
                }
            }
        }
    }

    private fun refreshBundle() {
        val currentSession = sessionState.value ?: return
        isLoadingState.value = true
        loadErrorState.value = null
        executor.execute {
            var res = SupabaseClient.fetchSchoolBundle(currentSession)
            val errMsg = res.exceptionOrNull()?.message.orEmpty()
            val isAuthError = errMsg.contains("401") || errMsg.contains("JWT", ignoreCase = true) || errMsg.contains("expired", ignoreCase = true)

            if (res.isFailure && isAuthError) {
                if (currentSession.refreshToken.isNotBlank()) {
                    val refreshed = SupabaseClient.refreshSession(currentSession.refreshToken)
                    if (refreshed.isSuccess) {
                        val newSession = refreshed.getOrThrow()
                        saveSession(newSession)
                        runOnUiThread { sessionState.value = newSession }
                        res = SupabaseClient.fetchSchoolBundle(newSession)
                    } else {
                        runOnUiThread {
                            isLoadingState.value = false
                            loginErrorState.value = "Session expirée, veuillez vous reconnecter."
                            logout()
                        }
                        return@execute
                    }
                } else {
                    runOnUiThread {
                        isLoadingState.value = false
                        loginErrorState.value = "Session expirée, veuillez vous reconnecter."
                        logout()
                    }
                    return@execute
                }
            }

            runOnUiThread {
                isLoadingState.value = false
                res.onSuccess { bundle ->
                    loadErrorState.value = null
                    bundleState.value = bundle
                }.onFailure { err ->
                    val msg = err.message ?: "Erreur réseau Supabase"
                    loadErrorState.value = msg
                    toast("Erreur sync : $msg")
                }
            }
        }
    }

    private fun runMutation(successMessage: String, block: () -> Result<Any>) {
        isBusyState.value = true
        executor.execute {
            val res = block()
            runOnUiThread {
                isBusyState.value = false
                res.onSuccess {
                    toast(successMessage)
                    refreshBundle()
                }.onFailure { err ->
                    toast("Erreur : ${err.message}")
                }
            }
        }
    }

    private fun saveSession(s: SupabaseSession) {
        getSharedPreferences("kreno_prefs", MODE_PRIVATE).edit()
            .putString("access_token", s.accessToken)
            .putString("refresh_token", s.refreshToken)
            .putString("email", s.email)
            .putString("school_id", s.schoolId)
            .putString("role", s.role)
            .apply()
    }

    private fun restoreSession() {
        val prefs = getSharedPreferences("kreno_prefs", MODE_PRIVATE)
        val token = prefs.getString("access_token", null)
        val refresh = prefs.getString("refresh_token", "") ?: ""
        val email = prefs.getString("email", null)
        val schoolId = prefs.getString("school_id", null)
        val role = prefs.getString("role", "owner") ?: "owner"
        if (!token.isNullOrBlank() && !email.isNullOrBlank() && !schoolId.isNullOrBlank()) {
            sessionState.value = SupabaseSession(token, refresh, email, schoolId, role)
        }
    }

    private fun logout() {
        getSharedPreferences("kreno_prefs", MODE_PRIVATE).edit().clear().apply()
        sessionState.value = null
        bundleState.value = null
        subScreenState.value = SubScreen.None
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(
    activeTab: MainTab,
    schoolName: String,
    isBusy: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = KrenoBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(activeTab.label, fontWeight = FontWeight.Bold)
                        Text(schoolName, style = MaterialTheme.typography.bodySmall, color = KrenoMuted)
                    }
                },
                actions = {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualiser")
                        }
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Déconnexion")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                val items = listOf(
                    MainTab.DASHBOARD to Icons.Default.Home,
                    MainTab.CANDIDATES to Icons.Default.Person,
                    MainTab.PIPELINE to Icons.Default.List,
                    MainTab.SCHEDULE to Icons.Default.DateRange,
                    MainTab.FINANCES to Icons.Default.Star,
                )
                items.forEach { (tab, icon) ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
        content = content,
    )
}
