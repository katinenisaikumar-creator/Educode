package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PublicQrProfile
import com.example.data.model.CertificateEntity
import com.example.data.model.QrAccessRequestEntity
import com.example.data.model.QrRequestStatus
import com.example.data.model.UserEntity
import com.example.ui.StudentViewModel
import com.example.ui.components.OwnerVerificationDialog
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.util.StudentCodeGenerator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QrCenterScreen(
    user: UserEntity,
    currentInstitution: String,
    certificates: List<CertificateEntity>,
    qrRequests: List<QrAccessRequestEntity>,
    viewModel: StudentViewModel,
    onBack: () -> Unit,
    onViewApprovedCertificate: (CertificateEntity, String, Boolean, Long) -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Tick every second for live 5-minute approval countdown
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    var requestBeingApproved by remember { mutableStateOf<QrAccessRequestEntity?>(null) }
    var selectedCertId by remember(certificates) { mutableStateOf(certificates.firstOrNull()?.id ?: "") }
    var allowDownloadToggle by remember { mutableStateOf(false) }
    var verifyPinForApproval by remember { mutableStateOf<Triple<QrAccessRequestEntity, String, Boolean>?>(null) }

    // Scanner / Verifier Tab state
    val scope = rememberCoroutineScope()
    var scanCodeInput by remember { mutableStateOf("") }
    var requesterName by remember { mutableStateOf(user.fullName) }
    var scannedProfile by remember { mutableStateOf<PublicQrProfile?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val incomingRequests = remember(qrRequests, user.id) { qrRequests.filter { it.studentId == user.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
    ) {
        Surface(color = CardSurface, shadowElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("QR Identity & Approval", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }

                TabRow(selectedTabIndex = selectedTab, containerColor = Color.White, contentColor = BrandBlue) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("My QR & Approvals") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Scan Other QR") })
                }
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, BrandBlueBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(user.fullName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(currentInstitution, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            QrCodeCanvas(content = "EDUCODE:${user.studentCode}")
                            Surface(color = BrandBlueSoft, shape = RoundedCornerShape(12.dp)) {
                                Text(
                                    text = StudentCodeGenerator.formatCode(user.studentCode),
                                    fontFamily = JetBrainsMono,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandBlue,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            Text(
                                text = "Others only see your name, code, institution & locked normal certificates. Aadhaar/PAN never appear.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                item {
                    Text("Access Requests (${incomingRequests.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }

                items(incomingRequests, key = { it.id }) { req ->
                    val isApproved = req.status == QrRequestStatus.APPROVED.name
                    val remainingSec = ((req.expiresAt - nowMillis) / 1000L).coerceAtLeast(0L)
                    val active = isApproved && remainingSec > 0
                    val certTitle = certificates.firstOrNull { it.id == req.approvedCertificateId }?.title ?: "Selected Certificate"

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.requesterName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(req.requesterDevice, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Surface(
                                    color = when {
                                        req.status == QrRequestStatus.PENDING.name -> WarningBg
                                        active -> SuccessBg
                                        else -> ErrorBg
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            req.status == QrRequestStatus.PENDING.name -> "PENDING"
                                            active -> "ACTIVE (${remainingSec / 60}:${"%02d".format(remainingSec % 60)})"
                                            isApproved -> "EXPIRED"
                                            else -> req.status
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            req.status == QrRequestStatus.PENDING.name -> WarningAmber
                                            active -> SuccessGreen
                                            else -> ErrorRed
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (active) {
                                Text(
                                    text = "Showing: $certTitle (${if (req.allowDownload) "View + Download" else "View Only"})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandBlue
                                )
                            }

                            if (req.status == QrRequestStatus.PENDING.name) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            selectedCertId = certificates.firstOrNull()?.id ?: ""
                                            allowDownloadToggle = false
                                            requestBeingApproved = req
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f).testTag("qr_approve_button")
                                    ) { Text("Approve", fontSize = 13.sp, maxLines = 1, softWrap = false) }
                                    OutlinedButton(
                                        onClick = { viewModel.rejectQrRequest(req) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Decline", fontSize = 13.sp, color = ErrorRed, maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Tab 1: Verifier / Other Phone View
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Verify a Student ID", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Enter a 7-digit Student ID to view public certificates or request access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            StudentInputField(scanCodeInput, { scanCodeInput = it }, "7-digit Student ID (e.g. 4827193)")
                            StudentInputField(requesterName, { requesterName = it }, "Your Name or Organization")
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = viewModel.lookupPublicQr(scanCodeInput)
                                        if (res == null) {
                                            scanError = "No student found with code '$scanCodeInput'."
                                            scannedProfile = null
                                        } else {
                                            scanError = null
                                            scannedProfile = res
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("qr_scan_lookup_button")
                            ) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check Student QR", maxLines = 1)
                            }
                            if (scanError != null) {
                                Text(scanError!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                val profile = scannedProfile
                if (profile != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, BrandBlueBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(CircleShape).background(BrandBlueSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            profile.user.fullName.take(1).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue,
                                            fontSize = 20.sp
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(profile.user.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            "${StudentCodeGenerator.formatCode(profile.user.studentCode)} • ${profile.currentInstitution}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrandBlue
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        viewModel.sendQrAccessRequest(profile.user.id, profile.user.studentCode, requesterName) {}
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                    modifier = Modifier.fillMaxWidth().testTag("qr_request_access_button")
                                ) {
                                    Text("Request Access to View Certificate")
                                }

                                Text(
                                    "Normal Certificates (${profile.certificates.size}) — Sensitive Docs Hidden",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )

                                profile.certificates.forEach { cert ->
                                    val matchingApproval = qrRequests.firstOrNull { req ->
                                        req.studentId == profile.user.id &&
                                            req.status == QrRequestStatus.APPROVED.name &&
                                            req.approvedCertificateId == cert.id &&
                                            req.expiresAt > nowMillis
                                    }
                                    val unlocked = matchingApproval != null
                                    val secsLeft = if (matchingApproval != null) ((matchingApproval.expiresAt - nowMillis) / 1000L).coerceAtLeast(0L) else 0L

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (unlocked) SuccessBg else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (unlocked) SuccessGreen else InputBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = if (unlocked) SuccessGreen else TextSecondary
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(cert.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                                Text(
                                                    if (unlocked) "Approved • ${secsLeft / 60}:${"%02d".format(secsLeft % 60)} left" else "${cert.type} • Locked",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (unlocked) SuccessGreen else TextSecondary
                                                )
                                            }
                                            if (unlocked && matchingApproval != null) {
                                                Button(
                                                    onClick = {
                                                        scope.launch {
                                                            val resolvedCert = viewModel.resolveApprovedQrCertificatePath(
                                                                request = matchingApproval,
                                                                fallbackCert = cert
                                                            )
                                                            onViewApprovedCertificate(
                                                                resolvedCert,
                                                                profile.user.studentCode,
                                                                !matchingApproval.allowDownload,
                                                                matchingApproval.expiresAt
                                                            )
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                                ) { Text("View", fontSize = 12.sp) }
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
    }

    // Owner selects which certificate + download permission before Biometric/PIN confirmation
    val approvingReq = requestBeingApproved
    if (approvingReq != null) {
        AlertDialog(
            onDismissRequest = { requestBeingApproved = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Select Certificate to Share (5 min)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Only normal certificates are shown. Sensitive Aadhaar, PAN, Caste, and Income documents stay private.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    certificates.forEach { cert ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCertId = cert.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedCertId == cert.id, onClick = { selectedCertId = cert.id })
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cert.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(cert.type, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Allow Download (View-only by default)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Switch(checked = allowDownloadToggle, onCheckedChange = { allowDownloadToggle = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedCertId.isNotBlank(),
                    onClick = {
                        verifyPinForApproval = Triple(approvingReq, selectedCertId, allowDownloadToggle)
                        requestBeingApproved = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Confirm Identity") }
            },
            dismissButton = {
                TextButton(onClick = { requestBeingApproved = null }) { Text("Cancel") }
            }
        )
    }

    val verifyTriple = verifyPinForApproval
    if (verifyTriple != null) {
        OwnerVerificationDialog(
            title = "Approve 5-Minute Access",
            subtitle = "Confirm with Fingerprint or PIN on owner's phone to share this certificate.",
            expectedPin = user.appPin,
            onDismiss = { verifyPinForApproval = null },
            onVerified = {
                viewModel.approveQrRequest(verifyTriple.first, verifyTriple.second, verifyTriple.third)
                verifyPinForApproval = null
            }
        )
    }
}
