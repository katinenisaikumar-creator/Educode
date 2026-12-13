package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.StudentRepository
import com.example.data.local.SessionPreferences
import com.example.data.local.StudentDatabase
import com.example.data.model.AttendanceStatus
import com.example.data.model.EducationEntity
import com.example.data.model.PdfPermission
import com.example.data.model.SyncStatus
import com.example.data.model.UserEntity
import com.example.data.remote.FirestoreSyncRepository
import com.example.ui.AuthBootstrapState
import com.example.ui.AuthViewModel
import com.example.ui.MainTab
import com.example.ui.StudentViewModel
import com.example.ui.components.StudentAppHeader
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.ClassroomScreen
import com.example.ui.screens.EducationDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InAppPdfViewerScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NightCallReminderOverlay
import com.example.ui.screens.PersonalVaultScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QrCenterScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.ViewerPayload
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBorder
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.StudentTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FirebaseBootstrap
import com.example.util.NetworkAndNotificationHelper
import com.example.util.SimpleDate
import com.example.util.attemptAutoSignIn
import com.example.util.authStateFlow
import com.example.util.signOutWithCredentialCleanup
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudentTheme {
                StudentRootApp()
            }
        }
    }
}

@Composable
fun StudentRootApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val firebaseReady = remember(appContext) { FirebaseBootstrap.ensureInitialized(appContext) }
    if (!firebaseReady) {
        FirebaseConfigMissingScreen()
        return
    }
    val appScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(appContext) { StudentDatabase.getInstance(appContext) }
    val prefs = remember(appContext) { SessionPreferences(appContext) }
    val repo = remember(appContext, db, prefs) { StudentRepository(appContext, db.studentDao(), prefs) }
    val cloudRepo = remember(appContext) { FirestoreSyncRepository(appContext) }

    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AuthViewModel(repo, cloudRepo) }
        }
    )

    val firebaseUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    val bootstrapState by authViewModel.bootstrapState.collectAsStateWithLifecycle()
    val showRegister by authViewModel.showRegister.collectAsStateWithLifecycle()
    val loginError by authViewModel.loginError.collectAsStateWithLifecycle()
    val deviceOnline by NetworkAndNotificationHelper.observeDeviceOnline(appContext)
        .collectAsStateWithLifecycle(initialValue = true)
    val simulatedOffline by repo.simulatedOffline.collectAsStateWithLifecycle(initialValue = false)
    val isOnline = deviceOnline && !simulatedOffline

    LaunchedEffect(Unit) {
        if (!autoSignInChecked) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = this
            )
        }
    }

    LaunchedEffect(firebaseUser?.uid, autoSignInChecked) {
        if (autoSignInChecked) {
            authViewModel.onFirebaseUserChanged(firebaseUser)
        }
    }

    when {
        !autoSignInChecked || bootstrapState is AuthBootstrapState.CheckingProfile -> {
            Box(
                modifier = Modifier.fillMaxSize().background(OuterBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BrandBlue)
            }
        }

        showRegister || bootstrapState is AuthBootstrapState.NeedsRegistration -> {
            val isGoogleSignedIn = (bootstrapState as? AuthBootstrapState.NeedsRegistration)?.isGoogleSignedIn
                ?: (firebaseUser?.providerData?.any { it.providerId == "google.com" } == true)
            RegisterScreen(
                authViewModel = authViewModel,
                isOnline = isOnline,
                isGoogleSignedIn = isGoogleSignedIn,
                onBackToLogin = {
                    if (Firebase.auth.currentUser != null) {
                        signOutWithCredentialCleanup(
                            credentialManager = credentialManager,
                            scope = appScope,
                            onSignOutComplete = { authViewModel.cancelRegistration() }
                        )
                    } else {
                        authViewModel.cancelRegistration()
                    }
                }
            )
        }

        bootstrapState is AuthBootstrapState.Authenticated -> {
            val authenticatedUser = (bootstrapState as AuthBootstrapState.Authenticated).user
            key(authenticatedUser.id) {
                val studentViewModel: StudentViewModel = viewModel(
                    key = authenticatedUser.id,
                    factory = viewModelFactory {
                        initializer {
                            StudentViewModel(
                                appContext = appContext,
                                currentUserId = authenticatedUser.id,
                                repo = repo,
                                cloudRepo = cloudRepo
                            )
                        }
                    }
                )
                AuthenticatedShell(
                    viewModel = studentViewModel,
                    initialUser = authenticatedUser,
                    onLogout = {
                        signOutWithCredentialCleanup(
                            credentialManager = credentialManager,
                            scope = appScope,
                            onBeforeSignOut = {
                                studentViewModel.stopCloudSync()
                                repo.logout()
                            },
                            onSignOutComplete = {
                                authViewModel.resetStateOnSignOut()
                            }
                        )
                    }
                )
            }
        }

        else -> {
            LoginScreen(
                authViewModel = authViewModel,
                loginError = loginError,
                onNavigateToRegister = { authViewModel.startRegistration() }
            )
        }
    }
}

@Composable
private fun FirebaseConfigMissingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, InputBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Educode Setup Required",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "This APK was built without app/google-services.json, so Firebase Auth and Cloud Sync are not initialized yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = "Add google-services.json inside app/ (or set GOOGLE_SERVICES_JSON_BASE64 in GitHub Secrets) and rebuild the APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: StudentViewModel,
    initialUser: UserEntity,
    onLogout: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser ?: initialUser

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val educations by viewModel.educations.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()
    val personalDocs by viewModel.personalDocs.collectAsStateWithLifecycle()
    val classRooms by viewModel.classRooms.collectAsStateWithLifecycle()
    val memberships by viewModel.memberships.collectAsStateWithLifecycle()
    val allMemberships by viewModel.allMemberships.collectAsStateWithLifecycle()
    val classroomMessages by viewModel.classroomMessages.collectAsStateWithLifecycle()
    val allPdfs by viewModel.allPdfs.collectAsStateWithLifecycle()
    val qrRequests by viewModel.qrRequests.collectAsStateWithLifecycle()
    val syncQueue by viewModel.syncQueue.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val showNightCall by viewModel.showNightCallReminder.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedClassCodeForNav by remember { mutableStateOf<String?>(null) }
    var selectedEducation by remember { mutableStateOf<EducationEntity?>(null) }
    var activeViewer by remember { mutableStateOf<ViewerPayload?>(null) }
    var showQrCenter by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(4000L)
            viewModel.clearBanner()
        }
    }

    val isTeacher = user.role == "TEACHER"
    LaunchedEffect(isTeacher, currentTab) {
        if (isTeacher && currentTab == MainTab.ATTENDANCE) {
            currentTab = MainTab.HOME
        }
    }

    // Full-screen Night Call Attendance Reminder Overlay (Students only)
    if (showNightCall && !isTeacher) {
        val ongoingEdu = educations.firstOrNull { it.isOngoing }
        val today = SimpleDate.today()
        val eduSubIds = ongoingEdu?.let { edu -> subjects.filter { it.educationId == edu.id }.map { it.id } } ?: emptyList()
        NightCallReminderOverlay(
            studentName = user.fullName,
            dateDisplay = today.toDisplay(),
            onMarkPresent = {
                if (ongoingEdu != null) viewModel.markAllToday(ongoingEdu.id, eduSubIds, today.toIso(), AttendanceStatus.PRESENT)
            },
            onMarkAbsent = {
                if (ongoingEdu != null) viewModel.markAllToday(ongoingEdu.id, eduSubIds, today.toIso(), AttendanceStatus.ABSENT)
            },
            onMarkUnofficialHoliday = {
                if (ongoingEdu != null) viewModel.markAllToday(ongoingEdu.id, eduSubIds, today.toIso(), AttendanceStatus.UNOFFICIAL_HOLIDAY)
            },
            onAutoHolidayTimeout = {
                if (ongoingEdu != null) viewModel.autoMarkMissedAsUnofficialHoliday(ongoingEdu.id, eduSubIds, today.toIso())
            },
            onDismiss = { viewModel.dismissNightCallReminder() }
        )
        return
    }

    // Full-screen In-App PDF / Document Viewer
    val viewerPayload = activeViewer
    if (viewerPayload != null) {
        InAppPdfViewerScreen(
            payload = viewerPayload,
            viewModel = viewModel,
            onBack = { activeViewer = null }
        )
        return
    }

    // Full-screen QR Code + Approval Center
    if (showQrCenter) {
        val inst = educations.firstOrNull { it.isOngoing }?.institutionName
            ?: educations.lastOrNull()?.institutionName
            ?: "Registered Member"
        QrCenterScreen(
            user = user,
            currentInstitution = inst,
            certificates = certificates,
            qrRequests = qrRequests,
            viewModel = viewModel,
            onBack = { showQrCenter = false },
            onViewApprovedCertificate = { cert, code, viewOnly, expiresAt ->
                activeViewer = ViewerPayload(
                    id = cert.id,
                    title = cert.title,
                    filePath = cert.filePath,
                    mimeType = cert.mimeType,
                    studentCode = code,
                    viewOnly = viewOnly,
                    expiresAtMillis = expiresAt
                )
            }
        )
        return
    }

    // Education Detail Screen
    val activeEdu = selectedEducation?.let { sel -> educations.firstOrNull { it.id == sel.id } ?: sel }
    if (activeEdu != null) {
        EducationDetailScreen(
            education = activeEdu,
            allEducations = educations,
            subjects = subjects,
            attendance = attendance,
            certificates = certificates,
            viewModel = viewModel,
            onBack = { selectedEducation = null },
            onSelectEducation = { selectedEducation = it },
            onOpenAttendance = {
                selectedEducation = null
                currentTab = MainTab.ATTENDANCE
            },
            onViewCertificate = { cert ->
                activeViewer = ViewerPayload(
                    id = cert.id,
                    title = cert.title,
                    filePath = cert.filePath,
                    mimeType = cert.mimeType,
                    studentCode = user.studentCode,
                    viewOnly = false
                )
            }
        )
        return
    }

    val pendingSyncCount = syncQueue.count { it.status == SyncStatus.PENDING.name }
    val unreadNotifCount = notifications.count { !it.isRead }

    Scaffold(
        containerColor = OuterBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                StudentAppHeader(
                    user = user,
                    isOnline = isOnline,
                    pendingSyncCount = pendingSyncCount,
                    unreadNotificationCount = unreadNotifCount,
                    onToggleOnline = { viewModel.toggleSimulatedOffline() },
                    onOpenQr = { showQrCenter = true },
                    onOpenNotifications = { showNotificationsDialog = true }
                )
                AnimatedVisibility(visible = statusBanner != null) {
                    Surface(
                        color = BrandBlue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.clearBanner() },
                                modifier = Modifier.height(24.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            val visibleTabs = remember(isTeacher) {
                if (isTeacher) {
                    listOf(MainTab.HOME, MainTab.CLASSROOM, MainTab.PERSONAL, MainTab.PROFILE)
                } else {
                    MainTab.entries.toList()
                }
            }
            NavigationBar(
                containerColor = CardSurface,
                tonalElevation = 4.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                visibleTabs.forEach { tab ->
                    val selected = currentTab == tab
                    val icon = when (tab) {
                        MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                        MainTab.CLASSROOM -> if (selected) Icons.Rounded.Class else Icons.Outlined.Class
                        MainTab.ATTENDANCE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
                        MainTab.PERSONAL -> if (selected) Icons.Rounded.FolderShared else Icons.Outlined.FolderShared
                        MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandBlue,
                            selectedTextColor = BrandBlue,
                            indicatorColor = BrandBlueSoft,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainTab.HOME -> HomeScreen(
                    user = user,
                    educations = educations,
                    attendance = attendance,
                    certificates = certificates,
                    classRooms = classRooms,
                    memberships = memberships,
                    allMemberships = allMemberships,
                    classroomMessages = classroomMessages,
                    allPdfs = allPdfs,
                    qrRequests = qrRequests,
                    syncQueue = syncQueue,
                    onOpenEducation = { selectedEducation = it },
                    onOpenClassroom = { classCode ->
                        selectedClassCodeForNav = classCode
                        currentTab = MainTab.CLASSROOM
                    },
                    onSwitchTab = { currentTab = it },
                    onOpenQr = { showQrCenter = true },
                    onTriggerNightCall = { viewModel.triggerNightCallReminder() }
                )
                MainTab.CLASSROOM -> ClassroomScreen(
                    user = user,
                    classRooms = classRooms,
                    memberships = memberships,
                    allMemberships = allMemberships,
                    subjects = subjects,
                    allPdfs = allPdfs,
                    classroomMessages = classroomMessages,
                    initialClassCode = selectedClassCodeForNav,
                    onConsumeInitialClassCode = { selectedClassCodeForNav = null },
                    viewModel = viewModel,
                    onOpenPdf = { pdf ->
                        activeViewer = ViewerPayload(
                            id = pdf.id,
                            title = pdf.title,
                            filePath = pdf.cachedPath.ifBlank { pdf.filePath },
                            mimeType = "application/pdf",
                            studentCode = user.studentCode,
                            viewOnly = pdf.permission == PdfPermission.VIEW_ONLY.name,
                            classroomPdf = pdf
                        )
                    }
                )
                MainTab.ATTENDANCE -> {
                    if (!isTeacher) {
                        AttendanceScreen(
                            user = user,
                            educations = educations,
                            subjects = subjects,
                            attendance = attendance,
                            viewModel = viewModel
                        )
                    }
                }
                MainTab.PERSONAL -> PersonalVaultScreen(
                    user = user,
                    personalDocs = personalDocs,
                    viewModel = viewModel,
                    onViewDocument = { doc ->
                        activeViewer = ViewerPayload(
                            id = doc.id,
                            title = doc.title,
                            filePath = doc.filePath,
                            mimeType = doc.mimeType,
                            studentCode = user.studentCode,
                            viewOnly = false
                        )
                    }
                )
                MainTab.PROFILE -> ProfileScreen(
                    user = user,
                    viewModel = viewModel,
                    onOpenQr = { showQrCenter = true },
                    onLogout = onLogout
                )
            }
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = {
                viewModel.markNotificationsRead()
                showNotificationsDialog = false
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Notifications (${notifications.size})") },
            text = {
                if (notifications.isEmpty()) {
                    Text("All caught up! No notifications right now.", color = TextSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.id }) { notif ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (!notif.isRead) BrandBlueSoft else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, InputBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(notif.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.markNotificationsRead()
                    showNotificationsDialog = false
                }) { Text("Mark All Read") }
            }
        )
    }
}
