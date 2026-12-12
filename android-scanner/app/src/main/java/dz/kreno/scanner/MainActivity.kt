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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dz.kreno.scanner.ui.*
import java.util.Calendar
import java.util.concurrent.Executors

private enum class MainTab(val labelFr: String, val labelAr: String) {
    DASHBOARD("Accueil", "الرئيسية"),
    CANDIDATES("Candidats", "المترشحون"),
    PIPELINE("Pipeline", "الامتحانات"),
    SCHEDULE("Planning", "جدول الحصص"),
    FINANCES("Finances", "المالية"),
}

@Composable
private fun MainTab.localizedLabel(): String = tr(labelFr, labelAr)

private sealed interface SubScreen {
    data object None : SubScreen
    data object NewCandidate : SubScreen
    data object LiveMrzScanner : SubScreen
    data object FrontCardScanner : SubScreen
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
    private var appLangState = mutableStateOf(AppLang.FR)
    private var lastBackPressMs: Long = 0L

    // Scanner state for NewCandidateScreen
    private var mrzBacKey: MrzBacKey? = null
    private var selectedCardTypeState = mutableStateOf("cnibe")
    private var isNfcArmedState = mutableStateOf(false)
    private var scanStatusState = mutableStateOf("En attente : scannez en direct la zone MRZ (verso).")
    private var scannedCandidateState = mutableStateOf<ScannedCandidate?>(null)
    private var scanSessionKeyState = mutableStateOf(0)
    private var syncToWebState = mutableStateOf(true)

    private var pendingCameraTarget: SubScreen = SubScreen.LiveMrzScanner
    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            subScreenState.value = pendingCameraTarget
        } else {
            toast("Permission caméra requise pour scanner la carte")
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
            val appLang = appLangState.value
            val layoutDir = if (appLang == AppLang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

            BackHandler(enabled = true) {
                when (subScreenState.value) {
                    SubScreen.LiveMrzScanner, SubScreen.FrontCardScanner -> {
                        subScreenState.value = SubScreen.NewCandidate
                    }
                    SubScreen.NewCandidate, is SubScreen.CandidateDetail, SubScreen.FleetMentors -> {
                        subScreenState.value = SubScreen.None
                    }
                    SubScreen.None -> {
                        if (sessionState.value != null && activeTabState.value != MainTab.DASHBOARD) {
                            activeTabState.value = MainTab.DASHBOARD
                        } else {
                            val now = System.currentTimeMillis()
                            if (now - lastBackPressMs < 2000L) {
                                finish()
                            } else {
                                lastBackPressMs = now
                                toast(trSync(appLang, "Appuyez encore une fois pour quitter", "اضغط مرة أخرى للخروج"))
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(
                LocalAppLang provides appLang,
                LocalLayoutDirection provides layoutDir,
            ) {
                KrenoTheme {
                    val session = sessionState.value
                    val bundle = bundleState.value
                    val isLoading = isLoadingState.value
                    val isBusy = isBusyState.value

                    if (session == null) {
                        LoginScreen(
                            isLoading = isLoading,
                            errorMessage = loginErrorState.value,
                            onToggleLang = { toggleAppLang() },
                            onLogin = { email, password -> performLogin(email, password) },
                        )
                    } else if (bundle == null) {
                        SplashLoadingScreen(
                            userEmail = session.email,
                            errorMessage = loadErrorState.value,
                            onRetry = { refreshBundle() },
                            onLogout = { logout() },
                            onToggleLang = { toggleAppLang() },
                        )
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
                                    val hasNfc = nfcAdapter != null && nfcAdapter?.isEnabled == true
                                    isNfcArmedState.value = hasNfc
                                    val prev = scannedCandidateState.value
                                    val seededHeld = if (effectiveType == "driving_license") {
                                        listOf(
                                            HeldLicenseDraft(
                                                category = "B",
                                                licenseNumber = parsed.documentNumber,
                                                expiryDate = MrzHelper.yyMmDdToIso(parsed.expiryDateYYMMDD, isBirthDate = false),
                                            )
                                        )
                                    } else emptyList()
                                    val incomingMrz = ScannedCandidate(
                                        nin = if (parsed.optionalNin.length >= 14) parsed.optionalNin else "",
                                        firstName = parsed.firstName,
                                        lastName = parsed.lastName,
                                        birthDate = MrzHelper.yyMmDdToIso(parsed.birthDateYYMMDD, isBirthDate = true),
                                        gender = parsed.gender,
                                        cardType = effectiveType,
                                        heldLicenses = seededHeld,
                                    )
                                    val (_, isNewPerson) = applyIncomingScan(
                                        incoming = incomingMrz,
                                        incomingIsNfc = false,
                                    )
                                    val cardLabel = if (effectiveType == "driving_license") "Permis" else "Doc"
                                    val resetPrefix = if (isNewPerson) "Nouveau candidat détecté — " else ""
                                    scanStatusState.value = if (hasNfc) {
                                        "${resetPrefix}MRZ détectée ($cardLabel ${parsed.documentNumber}). Posez la carte sur le NFC (ou scannez le Recto)."
                                    } else {
                                        "${resetPrefix}MRZ détectée ($cardLabel ${parsed.documentNumber}). Scannez maintenant le Recto (Photo + NIN)."
                                    }
                                    subScreenState.value = SubScreen.NewCandidate
                                },
                                onClose = { subScreenState.value = SubScreen.NewCandidate },
                            )
                        }

                        SubScreen.FrontCardScanner -> {
                            FrontCardScannerScreen(
                                onCaptured = { front ->
                                    val prev = scannedCandidateState.value
                                    val incomingFront = ScannedCandidate(
                                        nin = front.nin,
                                        firstName = "",
                                        lastName = "",
                                        birthDate = "",
                                        gender = "",
                                        cardType = prev?.cardType ?: selectedCardTypeState.value,
                                        photoBase64 = front.photoBase64,
                                    )
                                    val (_, isNewPerson) = applyIncomingScan(
                                        incoming = incomingFront,
                                        incomingIsNfc = false,
                                    )
                                    val got = buildList {
                                        if (front.photoBase64.isNotBlank()) add("Photo")
                                        if (front.nin.isNotBlank()) add("NIN")
                                    }
                                    val resetPrefix = if (isNewPerson) "Nouveau candidat (NIN différent) — " else ""
                                    scanStatusState.value = if (got.isNotEmpty()) {
                                        "${resetPrefix}Recto lu : ${got.joinToString(", ")}."
                                    } else {
                                        "Recto capturé. Vérifiez les champs ou réessayez avec un bon éclairage."
                                    }
                                    subScreenState.value = SubScreen.NewCandidate
                                },
                                onClose = { subScreenState.value = SubScreen.NewCandidate },
                            )
                        }

                        SubScreen.NewCandidate -> {
                            NewCandidateScreen(
                                scanSessionKey = scanSessionKeyState.value,
                                scannedCandidate = scannedCandidateState.value,
                                selectedCardType = selectedCardTypeState.value,
                                scanStatusText = scanStatusState.value,
                                isNfcArmed = isNfcArmedState.value,
                                hasNfcHardware = nfcAdapter != null && nfcAdapter?.isEnabled == true,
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
                                onStartLiveMrz = { launchCameraScreen(SubScreen.LiveMrzScanner) },
                                onStartFrontCamera = { launchCameraScreen(SubScreen.FrontCardScanner) },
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
                                userEmail = session.email,
                                userRole = session.role,
                                isBusy = isBusy || isLoading,
                                onSelectTab = { activeTabState.value = it },
                                onNewCandidate = { openNewCandidate() },
                                onOpenFleetMentors = { subScreenState.value = SubScreen.FleetMentors },
                                onToggleLang = { toggleAppLang() },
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
                                                    runMutation("Étape validée") {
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
    }

    private fun toggleAppLang() {
        val next = if (appLangState.value == AppLang.FR) AppLang.AR else AppLang.FR
        appLangState.value = next
        getSharedPreferences("kreno_prefs", MODE_PRIVATE).edit()
            .putString("app_lang", next.code)
            .apply()
    }

    private fun openNewCandidate() {
        mrzBacKey = null
        selectedCardTypeState.value = "cnibe"
        isNfcArmedState.value = false
        scannedCandidateState.value = null
        scanSessionKeyState.value++
        scanStatusState.value = "En attente : scannez en direct la zone MRZ (verso)."
        subScreenState.value = SubScreen.NewCandidate
    }

    private fun launchCameraScreen(target: SubScreen) {
        pendingCameraTarget = target
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            subScreenState.value = target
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
                    val (merged, isNewPerson) = applyIncomingScan(
                        incoming = candidate,
                        incomingIsNfc = true,
                    )
                    if (isNewPerson) {
                        toast("Nouveau candidat détecté — formulaire réinitialisé")
                    }
                    val session = sessionState.value
                    if (session != null) {
                        sendDraftToWeb(session, merged)
                    } else {
                        scanStatusState.value = "Lecture NFC réussie : ${merged.firstName} ${merged.lastName}"
                    }
                }.onFailure { err ->
                    scanStatusState.value = "Erreur NFC : ${err.message}. Maintenez la carte immobile et réessayez."
                }
            }
        }
    }

    private val validNin18Regex = Regex("^[12]\\d{17}$")
    private val validIsoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    /**
     * Determines whether an incoming scan belongs to a different person than the currently loaded candidate.
     * Primary key: NIN (14+ digits). If both have NINs and they differ, it's a new person; if they match,
     * it's the same person (e.g., CNIBE + Permis) so we merge/complete the info.
     * Secondary fallback (when one scan has no NIN yet, e.g. Permis MRZ): compare birthDate and lastName.
     */
    private fun isDifferentPerson(existing: ScannedCandidate?, incoming: ScannedCandidate): Boolean {
        if (existing == null) return false

        val oldNin = existing.nin.trim()
        val newNin = incoming.nin.trim()
        if (oldNin.length >= 14 && newNin.length >= 14) {
            return oldNin != newNin
        }

        val oldDob = existing.birthDate.trim()
        val newDob = incoming.birthDate.trim()
        if (validIsoDateRegex.matches(oldDob) && validIsoDateRegex.matches(newDob) && oldDob != newDob) {
            return true
        }

        val oldLast = existing.lastName.trim().uppercase().replace(Regex("\\s+"), " ")
        val newLast = incoming.lastName.trim().uppercase().replace(Regex("\\s+"), " ")
        if (oldLast.isNotBlank() && newLast.isNotBlank()) {
            val samePrefix = oldLast.startsWith(newLast) || newLast.startsWith(oldLast)
            if (!samePrefix) return true
        }

        return false
    }

    private fun applyIncomingScan(
        incoming: ScannedCandidate,
        incomingIsNfc: Boolean,
    ): Pair<ScannedCandidate, Boolean> {
        val current = scannedCandidateState.value
        if (isDifferentPerson(current, incoming)) {
            scanSessionKeyState.value++
            scannedCandidateState.value = incoming
            return incoming to true
        }
        val merged = mergeScannedCandidates(current, incoming, incomingIsNfc)
        scannedCandidateState.value = merged
        return merged to false
    }

    /**
     * Merges data from multiple scans (MRZ, NFC, Recto camera, CNIBE + Permis) so they
     * complete and correct each other without ever wiping out already-captured valid fields.
     */
    private fun mergeScannedCandidates(
        existing: ScannedCandidate?,
        incoming: ScannedCandidate,
        incomingIsNfc: Boolean,
    ): ScannedCandidate {
        if (existing == null) return incoming

        fun isClean(s: String): Boolean = s.isNotBlank() && !s.contains('\uFFFD')

        fun pickText(oldVal: String, newVal: String): String {
            val oldClean = oldVal.trim()
            val newClean = newVal.trim()
            if (!isClean(newClean)) return oldClean
            if (!isClean(oldClean)) return newClean
            if (incomingIsNfc) return newClean
            // Keep fuller text if incoming looks truncated (e.g. MRZ truncation)
            if (oldClean.startsWith(newClean, ignoreCase = true) && oldClean.length > newClean.length) {
                return oldClean
            }
            return newClean
        }

        val mergedNin = when {
            validNin18Regex.matches(incoming.nin.trim()) -> incoming.nin.trim()
            validNin18Regex.matches(existing.nin.trim()) -> existing.nin.trim()
            incoming.nin.trim().length > existing.nin.trim().length -> incoming.nin.trim()
            else -> existing.nin.trim()
        }

        val mergedBirthDate = when {
            validIsoDateRegex.matches(incoming.birthDate.trim()) -> incoming.birthDate.trim()
            validIsoDateRegex.matches(existing.birthDate.trim()) -> existing.birthDate.trim()
            else -> incoming.birthDate.trim().ifBlank { existing.birthDate.trim() }
        }

        val mergedGender = when {
            incoming.gender == "Homme" || incoming.gender == "Femme" -> incoming.gender
            existing.gender == "Homme" || existing.gender == "Femme" -> existing.gender
            else -> "Homme"
        }

        val mergedLicenses = mergeHeldLicenses(
            existing = existing.heldLicenses,
            incoming = incoming.heldLicenses,
            incomingIsNfc = incomingIsNfc,
        )

        return ScannedCandidate(
            nin = mergedNin,
            firstName = pickText(existing.firstName, incoming.firstName),
            lastName = pickText(existing.lastName, incoming.lastName),
            firstNameAr = pickText(existing.firstNameAr, incoming.firstNameAr),
            lastNameAr = pickText(existing.lastNameAr, incoming.lastNameAr),
            birthDate = mergedBirthDate,
            gender = mergedGender,
            birthPlace = pickText(existing.birthPlace, incoming.birthPlace),
            address = pickText(existing.address, incoming.address),
            cardType = incoming.cardType.ifBlank { existing.cardType },
            heldLicenses = mergedLicenses,
            photoBase64 = incoming.photoBase64.ifBlank { existing.photoBase64 },
        )
    }

    private fun mergeHeldLicenses(
        existing: List<HeldLicenseDraft>,
        incoming: List<HeldLicenseDraft>,
        incomingIsNfc: Boolean,
    ): List<HeldLicenseDraft> {
        if (incoming.isEmpty()) return existing
        if (existing.isEmpty()) return incoming

        // If existing was only an MRZ-seeded placeholder (no obtainedDate & no issuingAuthority)
        // and NFC returned real categories, replace placeholder with NFC categories while preserving licenseNumber/expiry.
        val existingIsPlaceholder = existing.size == 1 &&
            existing[0].obtainedDate.isBlank() &&
            existing[0].issuingAuthority.isBlank()
        if (incomingIsNfc && existingIsPlaceholder) {
            val ph = existing[0]
            return incoming.map { inc ->
                inc.copy(
                    licenseNumber = inc.licenseNumber.ifBlank { ph.licenseNumber },
                    expiryDate = inc.expiryDate.ifBlank { ph.expiryDate },
                )
            }
        }

        // If incoming is just an MRZ-seeded placeholder and existing already has richer license data, enrich existing instead of duplicating.
        val incomingIsPlaceholder = !incomingIsNfc && incoming.size == 1 &&
            incoming[0].obtainedDate.isBlank() &&
            incoming[0].issuingAuthority.isBlank()
        if (incomingIsPlaceholder) {
            val ph = incoming[0]
            return existing.map { ex ->
                ex.copy(
                    licenseNumber = ex.licenseNumber.ifBlank { ph.licenseNumber },
                    expiryDate = ex.expiryDate.ifBlank { ph.expiryDate },
                )
            }
        }

        val byCategory = LinkedHashMap<String, HeldLicenseDraft>()
        for (ex in existing) {
            val key = ex.category.trim().uppercase()
            if (key.isNotBlank()) byCategory[key] = ex
        }
        for (inc in incoming) {
            val key = inc.category.trim().uppercase()
            if (key.isBlank()) continue
            val prev = byCategory[key]
            byCategory[key] = if (prev == null) {
                inc
            } else {
                HeldLicenseDraft(
                    category = inc.category.ifBlank { prev.category },
                    licenseNumber = inc.licenseNumber.ifBlank { prev.licenseNumber },
                    obtainedDate = inc.obtainedDate.ifBlank { prev.obtainedDate },
                    expiryDate = inc.expiryDate.ifBlank { prev.expiryDate },
                    issuingAuthority = inc.issuingAuthority.ifBlank { prev.issuingAuthority },
                )
            }
        }
        return byCategory.values.toList()
    }

    private fun sendDraftToWeb(session: SupabaseSession, candidate: ScannedCandidate) {
        isBusyState.value = true
        scanStatusState.value = "Envoi vers le PC Web (${candidate.firstName} ${candidate.lastName})..."
        executor.execute {
            val draftRes = SupabaseClient.createScanDraft(session, candidate)
            if (draftRes.getOrNull() != null && draftRes.getOrNull() != SupabaseClient.DraftSyncStatus.UNCHANGED) {
                SupabaseClient.broadcastScan(session, candidate)
            }
            runOnUiThread {
                isBusyState.value = false
                draftRes.onSuccess { status ->
                    when (status) {
                        SupabaseClient.DraftSyncStatus.CREATED -> {
                            scanStatusState.value = "Envoyé au PC Web (${candidate.firstName} ${candidate.lastName})"
                            toast("Informations envoyées au PC Web")
                        }
                        SupabaseClient.DraftSyncStatus.UPDATED -> {
                            scanStatusState.value = "Informations mises à jour sur le PC Web (${candidate.firstName} ${candidate.lastName})"
                            toast("Informations mises à jour sur le PC Web")
                        }
                        SupabaseClient.DraftSyncStatus.UNCHANGED -> {
                            scanStatusState.value = "Déjà envoyé au PC Web (${candidate.firstName} ${candidate.lastName}) — informations identiques."
                            toast("Déjà envoyé (informations identiques)")
                        }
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
        val savedLang = prefs.getString("app_lang", "fr")
        appLangState.value = if (savedLang == "ar") AppLang.AR else AppLang.FR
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
    userEmail: String,
    userRole: String,
    isBusy: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onNewCandidate: () -> Unit,
    onOpenFleetMentors: () -> Unit,
    onToggleLang: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val isAr = LocalAppLang.current == AppLang.AR

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        val scaffoldBody: @Composable (showMenuButton: Boolean) -> Unit = { showMenuButton ->
            Scaffold(
                containerColor = KrenoBg,
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = onNewCandidate,
                        containerColor = KrenoAccent,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(tr("Nouveau candidat", "مترشح جديد"), fontWeight = FontWeight.SemiBold) },
                    )
                },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = KrenoSurface,
                                titleContentColor = KrenoSlate,
                                navigationIconContentColor = KrenoSlate,
                                actionIconContentColor = KrenoSlateMid,
                            ),
                            navigationIcon = {
                                if (showMenuButton) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Default.Menu, contentDescription = tr("Ouvrir le menu", "فتح القائمة"))
                                    }
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        activeTab.localizedLabel(),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 17.sp,
                                        color = KrenoSlate,
                                    )
                                    Text(
                                        schoolName.ifBlank { tr("Kreno Auto-École", "كرينو لتعليم السياقة") },
                                        fontSize = 12.sp,
                                        color = KrenoMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            actions = {
                                TextButton(onClick = onToggleLang) {
                                    Text(
                                        if (isAr) "FR" else "العربية",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = KrenoAccent,
                                    )
                                }
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(end = 14.dp)
                                            .size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = KrenoAccent,
                                    )
                                } else {
                                    IconButton(
                                        onClick = onRefresh,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = tr("Actualiser", "تحديث"))
                                    }
                                }
                            },
                        )
                        HorizontalDivider(color = KrenoHairline, thickness = 1.dp)
                    }
                },
                content = content,
            )
        }

        if (isWideScreen) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        modifier = Modifier.width(256.dp),
                        drawerContainerColor = KrenoSidebarBg,
                        drawerContentColor = KrenoSidebarText,
                    ) {
                        KrenoSidebarContent(
                            activeTab = activeTab,
                            schoolName = schoolName,
                            userEmail = userEmail,
                            userRole = userRole,
                            onSelectTab = onSelectTab,
                            onNewCandidate = onNewCandidate,
                            onOpenFleetMentors = onOpenFleetMentors,
                            onToggleLang = onToggleLang,
                            onLogout = onLogout,
                        )
                    }
                },
                content = { scaffoldBody(false) },
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color(0x800F172A),
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(288.dp),
                        drawerContainerColor = KrenoSidebarBg,
                        drawerContentColor = KrenoSidebarText,
                        drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
                    ) {
                        KrenoSidebarContent(
                            activeTab = activeTab,
                            schoolName = schoolName,
                            userEmail = userEmail,
                            userRole = userRole,
                            onSelectTab = { tab ->
                                onSelectTab(tab)
                                scope.launch { drawerState.close() }
                            },
                            onNewCandidate = {
                                scope.launch { drawerState.close() }
                                onNewCandidate()
                            },
                            onOpenFleetMentors = {
                                scope.launch { drawerState.close() }
                                onOpenFleetMentors()
                            },
                            onToggleLang = {
                                scope.launch { drawerState.close() }
                                onToggleLang()
                            },
                            onLogout = {
                                scope.launch { drawerState.close() }
                                onLogout()
                            },
                        )
                    }
                },
                content = { scaffoldBody(true) },
            )
        }
    }
}

@Composable
private fun KrenoSidebarContent(
    activeTab: MainTab,
    schoolName: String,
    userEmail: String,
    userRole: String,
    onSelectTab: (MainTab) -> Unit,
    onNewCandidate: () -> Unit,
    onOpenFleetMentors: () -> Unit,
    onToggleLang: () -> Unit,
    onLogout: () -> Unit,
) {
    val isOwner = userRole.equals("owner", ignoreCase = true)
    val isAr = LocalAppLang.current == AppLang.AR
    val navItems = listOf(
        MainTab.DASHBOARD to Icons.Default.Home,
        MainTab.CANDIDATES to Icons.Default.Person,
        MainTab.PIPELINE to Icons.AutoMirrored.Filled.List,
        MainTab.SCHEDULE to Icons.Default.DateRange,
        MainTab.FINANCES to Icons.Default.Star,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = KrenoAccent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("K", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            schoolName.ifBlank { "Kreno" },
                            color = KrenoSlate,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            color = KrenoAccentSoft,
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(1.dp, KrenoAccent.copy(alpha = 0.25f)),
                        ) {
                            Text(
                                "DZ",
                                color = KrenoOnAccentSoft,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(tr("Gestion Auto-École", "تسيير مدرسة السياقة"), color = KrenoSidebarMuted, fontSize = 12.sp)
                }
            }

            HorizontalDivider(color = KrenoSidebarBorder, modifier = Modifier.padding(vertical = 4.dp))

            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                Button(
                    onClick = onNewCandidate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KrenoAccent,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Nouveau candidat", "مترشح جديد"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            Text(
                tr("MENU PRINCIPAL", "القائمة الرئيسية"),
                color = KrenoSidebarMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
            )

            navItems.forEach { (tab, icon) ->
                val selected = activeTab == tab
                NavigationDrawerItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    label = {
                        Text(
                            tab.localizedLabel(),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 14.sp,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = KrenoAccent,
                        selectedIconColor = Color.White,
                        selectedTextColor = Color.White,
                        unselectedContainerColor = Color.Transparent,
                        unselectedIconColor = KrenoSidebarMuted,
                        unselectedTextColor = KrenoSlate,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
            }

            NavigationDrawerItem(
                selected = false,
                onClick = onOpenFleetMentors,
                icon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text(tr("Flotte & Moniteurs", "المركبات والمدربون"), fontWeight = FontWeight.Medium, fontSize = 14.sp) },
                shape = RoundedCornerShape(12.dp),
                colors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = Color.Transparent,
                    unselectedIconColor = KrenoSidebarMuted,
                    unselectedTextColor = KrenoSlate,
                ),
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }

        Spacer(Modifier.height(16.dp))

        // Footer: Language Toggle, Session & Logout
        Column(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalDivider(color = KrenoSidebarBorder)
            OutlinedButton(
                onClick = onToggleLang,
                border = BorderStroke(1.dp, KrenoHairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KrenoSidebarSurface,
                    contentColor = KrenoSlate,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Text(
                    if (isAr) "Langue : Français (FR)" else "اللغة : العربية (AR)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Surface(
                color = KrenoSidebarSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, KrenoHairline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            userEmail.ifBlank { tr("Session active", "جلسة نشطة") },
                            color = KrenoSlate,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = if (isOwner) KrenoAmberSoft else KrenoPositiveSoft,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                if (isOwner) tr("Gérant", "المسير") else tr("Secrétariat", "السكرتارية"),
                                color = if (isOwner) KrenoAmber else KrenoPositive,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        border = BorderStroke(1.dp, KrenoRose.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KrenoRoseSoft,
                            contentColor = KrenoRose,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Déconnexion", "تسجيل الخروج"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
