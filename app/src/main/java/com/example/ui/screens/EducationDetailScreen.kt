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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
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
import com.example.ui.theme.SuccessBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningBorder
import com.example.util.EducationCatalog
import com.example.util.EducationStageStatus
import com.example.util.LocalFileAndPdfManager
import com.example.util.SimpleDate

@Composable
fun EducationDetailScreen(
    education: EducationEntity,
    allEducations: List<EducationEntity>,
    subjects: List<SubjectEntity>,
    attendance: List<AttendanceRecordEntity>,
    certificates: List<CertificateEntity>,
    viewModel: StudentViewModel,
    onBack: () -> Unit,
    onSelectEducation: (EducationEntity) -> Unit,
    onOpenAttendance: () -> Unit,
    onViewCertificate: (CertificateEntity) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showUploadCertDialog by remember { mutableStateOf(false) }
    var showEditMarksDialog by remember { mutableStateOf(false) }
    var showCompleteAdvanceDialog by remember { mutableStateOf(false) }
    var showStartUpcomingDialog by remember { mutableStateOf(false) }
    var certToExport by remember { mutableStateOf<CertificateEntity?>(null) }

    val status = remember(education) { EducationCatalog.stageStatus(education) }
    val nextLevelName = remember(education.level) { EducationCatalog.nextStageLevel(education.level) }
    val nextEducation = remember(allEducations, nextLevelName) {
        if (nextLevelName == null) null
        else allEducations.firstOrNull { it.level.equals(nextLevelName, ignoreCase = true) }
    }
    val currentOngoingStage = remember(allEducations) {
        allEducations.firstOrNull { it.isOngoing }
    }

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

    val badgeBg = when (status) {
        EducationStageStatus.ONGOING -> BrandBlueSoft
        EducationStageStatus.COMPLETED -> SuccessBg
        EducationStageStatus.UPCOMING -> WarningBg
    }
    val badgeFg = when (status) {
        EducationStageStatus.ONGOING -> BrandBlue
        EducationStageStatus.COMPLETED -> SuccessGreen
        EducationStageStatus.UPCOMING -> WarningAmber
    }
    val badgeLabel = when (status) {
        EducationStageStatus.ONGOING -> "Ongoing"
        EducationStageStatus.COMPLETED -> "Completed"
        EducationStageStatus.UPCOMING -> "Upcoming"
    }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("edu_detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${education.level} Details",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        education.institutionName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        color = badgeFg,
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
                        Text(
                            text = if (status == EducationStageStatus.UPCOMING) {
                                "Schedule: Upcoming stage (not started yet)"
                            } else {
                                "Duration: ${education.startDate} to ${education.endDate}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        if (status == EducationStageStatus.COMPLETED) {
                            Spacer(Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessBg,
                                border = BorderStroke(1.dp, SuccessBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (education.marksPercentage.isNotBlank()) {
                                                "Final Score: ${education.marksPercentage}"
                                            } else {
                                                "Score / SGPA not entered yet"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SuccessGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Tap Edit to record or update marks/SGPA",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    TextButton(
                                        onClick = { showEditMarksDialog = true },
                                        modifier = Modifier.testTag("edit_marks_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (education.marksPercentage.isNotBlank()) "Edit" else "Add")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Status-specific interactive card
            when (status) {
                EducationStageStatus.ONGOING -> {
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
                                    modifier = Modifier.fillMaxWidth().testTag("open_attendance_button")
                                ) {
                                    Text("Manage Attendance & Calendar")
                                }
                                OutlinedButton(
                                    onClick = { showCompleteAdvanceDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SuccessGreen),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SuccessGreen),
                                    modifier = Modifier.fillMaxWidth().testTag("complete_advance_button")
                                ) {
                                    Icon(
                                        imageVector = if (nextEducation != null) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (nextEducation != null) {
                                            "Complete & Move to ${nextEducation.level}"
                                        } else {
                                            "Mark ${education.level} Completed"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                EducationStageStatus.UPCOMING -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = WarningBg,
                            border = BorderStroke(1.dp, WarningBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = WarningAmber)
                                    Text("Upcoming Stage", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                }
                                Text(
                                    text = "This stage hasn't started yet. When you move into ${education.level}, tap below to make it your active semester/year and unlock attendance tracking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Button(
                                    onClick = { showStartUpcomingDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                    modifier = Modifier.fillMaxWidth().testTag("start_upcoming_stage_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start ${education.level} Now")
                                }
                            }
                        }
                    }
                }

                EducationStageStatus.COMPLETED -> Unit
            }

            // Subjects List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Subjects (${eduSubjects.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    TextButton(onClick = { showAddSubjectDialog = true }, modifier = Modifier.testTag("add_subject_button")) {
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

    if (showEditMarksDialog) {
        var scoreInput by remember(education.id) { mutableStateOf(education.marksPercentage) }
        AlertDialog(
            onDismissRequest = { showEditMarksDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("${education.level} Score") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter percentage, CGPA, or SGPA (for example: 92% or 8.8 SGPA).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    StudentInputField(
                        value = scoreInput,
                        onValueChange = { scoreInput = it },
                        placeholder = "Marks % / SGPA / CGPA",
                        modifier = Modifier.testTag("edit_marks_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateEducationMarks(education, scoreInput)
                        showEditMarksDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.testTag("save_marks_button")
                ) { Text("Save Score") }
            },
            dismissButton = {
                TextButton(onClick = { showEditMarksDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCompleteAdvanceDialog) {
        var finalMarks by remember(education.id) { mutableStateOf(education.marksPercentage) }
        var endDate by remember(education.id) { mutableStateOf(SimpleDate.today().toIso()) }
        AlertDialog(
            onDismissRequest = { showCompleteAdvanceDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    if (nextEducation != null) "Complete ${education.level}?" else "Mark ${education.level} Completed?"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (nextEducation != null) {
                            "This saves ${education.level} as Completed and activates ${nextEducation.level} as your Ongoing stage."
                        } else {
                            "Save your final result and mark ${education.level} as Completed."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    StudentInputField(
                        value = finalMarks,
                        onValueChange = { finalMarks = it },
                        placeholder = "Final Marks % / SGPA (optional)",
                        modifier = Modifier.testTag("complete_marks_input")
                    )
                    CalendarDateField(
                        label = "Completion Date",
                        valueIso = endDate,
                        onDateSelected = { endDate = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.completeAndAdvanceEducation(
                            currentEdu = education,
                            finalMarks = finalMarks,
                            endDateIso = endDate,
                            nextEdu = nextEducation
                        )
                        showCompleteAdvanceDialog = false
                        if (nextEducation != null) {
                            onSelectEducation(
                                nextEducation.copy(
                                    isOngoing = true,
                                    startDate = endDate.ifBlank { SimpleDate.today().toIso() },
                                    endDate = EducationCatalog.END_DATE_ONGOING
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    modifier = Modifier.testTag("confirm_complete_advance_button")
                ) { Text(if (nextEducation != null) "Complete & Advance" else "Mark Completed") }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteAdvanceDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showStartUpcomingDialog) {
        var startDate by remember(education.id) { mutableStateOf(SimpleDate.today().toIso()) }
        AlertDialog(
            onDismissRequest = { showStartUpcomingDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Start ${education.level}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (currentOngoingStage != null && currentOngoingStage.id != education.id) {
                            "This marks ${currentOngoingStage.level} as completed and sets ${education.level} as your Ongoing stage."
                        } else {
                            "Set ${education.level} as your Ongoing stage to track attendance and subjects."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    CalendarDateField(
                        label = "Start Date",
                        valueIso = startDate,
                        onDateSelected = { startDate = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startUpcomingEducation(
                            targetEdu = education,
                            currentOngoingInGroup = currentOngoingStage,
                            startDateIso = startDate
                        )
                        showStartUpcomingDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.testTag("confirm_start_upcoming_button")
                ) { Text("Start Now") }
            },
            dismissButton = {
                TextButton(onClick = { showStartUpcomingDialog = false }) { Text("Cancel") }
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
