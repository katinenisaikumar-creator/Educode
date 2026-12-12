package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CertificateEntity
import com.example.data.model.EducationEntity
import com.example.data.model.SubjectEntity
import com.example.ui.StudentViewModel
import com.example.ui.components.CalendarDateField
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LocalFileAndPdfManager
import com.example.util.SimpleDate

@Composable
fun EducationDetailScreen(
    education: EducationEntity,
    subjects: List<SubjectEntity>,
    attendance: List<AttendanceRecordEntity>,
    certificates: List<CertificateEntity>,
    viewModel: StudentViewModel,
    onBack: () -> Unit,
    onOpenAttendance: () -> Unit,
    onViewCertificate: (CertificateEntity) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showUploadCertDialog by remember { mutableStateOf(false) }
    var certToExport by remember { mutableStateOf<CertificateEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val cert = certToExport
        if (destUri != null && cert != null) {
            LocalFileAndPdfManager.exportFileToUri(context, cert.filePath, destUri)
        }
        certToExport = null
    }

    val eduSubjects = subjects.filter { it.educationId == education.id }
    val eduCerts = certificates.filter { it.educationId == education.id }
    val eduAtt = attendance.filter {
        it.educationId == education.id &&
            it.status != AttendanceStatus.OFFICIAL_HOLIDAY.name &&
            it.status != AttendanceStatus.UNOFFICIAL_HOLIDAY.name
    }
    val present = eduAtt.count { it.status == AttendanceStatus.PRESENT.name }
    val total = eduAtt.size
    val pct = if (total > 0) present * 100f / total else 100f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
    ) {
        Surface(color = CardSurface, shadowElevation = 2.dp) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Text("${education.level} Details", style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(education.institutionName, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(
                    color = if (education.isOngoing) BrandBlueSoft else SuccessBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = if (education.isOngoing) "Ongoing" else "Completed",
                        color = if (education.isOngoing) BrandBlue else SuccessGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Institution Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, InputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(education.institutionName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Location: ${education.place}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("Duration: ${education.startDate} to ${education.endDate}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        if (!education.isOngoing && education.marksPercentage.isNotBlank()) {
                            Text(
                                text = "Final Score: ${education.marksPercentage}",
                                style = MaterialTheme.typography.titleMedium,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }

            // Attendance Bar ONLY for Ongoing education
            if (education.isOngoing) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, BrandBlueBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Ongoing Attendance", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${pct.toInt()}% ($present/$total)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (pct < 75f && total > 0) ErrorRed else BrandBlue
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(8.dp)),
                                color = if (pct < 75f && total > 0) ErrorRed else BrandBlue,
                                trackColor = if (pct < 75f && total > 0) ErrorBg else BrandBlueSoft
                            )
                            Button(
                                onClick = onOpenAttendance,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Manage Attendance & Calendar")
                            }
                        }
                    }
                }
            }

            // Subjects List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Subjects (${eduSubjects.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    TextButton(onClick = { showAddSubjectDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Subject")
                    }
                }
            }

            if (eduSubjects.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No subjects added yet. Tap Add Subject to track subject-wise records.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(eduSubjects, key = { it.id }) { sub ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = BrandBlueSoft, shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Rounded.Book, contentDescription = null, tint = BrandBlue, modifier = Modifier.padding(8.dp).size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${sub.code} • ${sub.teacherName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Certificates Section at bottom
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Certificates (${eduCerts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showUploadCertDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("upload_certificate_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Certificate", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (eduCerts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No certificates uploaded for ${education.level} yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(eduCerts, key = { it.id }) { cert ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = BrandBlueSoft, shape = RoundedCornerShape(12.dp)) {
                                    Icon(
                                        imageVector = if (cert.mimeType.contains("pdf")) Icons.Rounded.PictureAsPdf else Icons.Rounded.Badge,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cert.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${cert.type} • ${cert.issueDate}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onViewCertificate(cert) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("View", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        certToExport = cert
                                        val ext = if (cert.mimeType.contains("pdf")) "pdf" else "jpg"
                                        exportLauncher.launch("${cert.title.replace(" ", "_")}.$ext")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        LocalFileAndPdfManager.shareFile(context, cert.filePath, cert.mimeType, cert.title)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var teacher by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Add Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudentInputField(name, { name = it }, "Subject Name (e.g. Compiler Design)")
                    StudentInputField(code, { code = it }, "Subject Code (e.g. CS401)")
                    StudentInputField(teacher, { teacher = it }, "Faculty Name")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addSubject(education.id, name, code.ifBlank { "SUB" }, teacher)
                            showAddSubjectDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubjectDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showUploadCertDialog) {
        UploadCertificateDialog(
            onDismiss = { showUploadCertDialog = false },
            onUpload = { title, type, date, uri, isPdf ->
                viewModel.uploadCertificate(education.id, title, type, date, uri, isPdf)
                showUploadCertDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UploadCertificateDialog(
    onDismiss: () -> Unit,
    onUpload: (title: String, type: String, date: String, uri: Uri, isPdf: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Marksheet") }
    var date by remember { mutableStateOf(SimpleDate.today().toIso()) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var isPdf by remember { mutableStateOf(true) }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pickedUri = uri; isPdf = true }
    }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { pickedUri = uri; isPdf = false }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Upload Certificate") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentInputField(title, { title = it }, "Certificate Title")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Marksheet", "Achievement", "Course", "Other").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t, fontSize = 11.sp) })
                    }
                }
                CalendarDateField(
                    label = "Certificate Date",
                    valueIso = date,
                    onDateSelected = { date = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Pick PDF", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = { imageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Pick Photo", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                }
                Text(
                    text = if (pickedUri != null) "Selected ${if (isPdf) "PDF" else "Image"} ready to save" else "Choose a PDF or Photo",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pickedUri != null) SuccessGreen else TextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && pickedUri != null,
                onClick = {
                    pickedUri?.let { onUpload(title, type, date, it, isPdf) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) { Text("Upload & Cache") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
