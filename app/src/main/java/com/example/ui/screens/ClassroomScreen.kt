package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClassMembershipEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PdfPermission
import com.example.data.model.SubjectEntity
import com.example.data.model.UserEntity
import com.example.ui.StudentViewModel
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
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
import com.example.util.LocalFileAndPdfManager

@Composable
fun ClassroomScreen(
    user: UserEntity?,
    classRooms: List<ClassRoomEntity>,
    memberships: List<ClassMembershipEntity>,
    subjects: List<SubjectEntity>,
    allPdfs: List<PdfFileEntity>,
    viewModel: StudentViewModel,
    onOpenPdf: (PdfFileEntity) -> Unit
) {
    val isTeacher = user?.role == "TEACHER"
    val joinedCodes = memberships.map { it.classCode }.toSet()
    val visibleRooms = if (isTeacher) {
        classRooms.filter { it.teacherId == user?.id }
    } else {
        classRooms.filter { it.classCode in joinedCodes }
    }

    var selectedClassCode by remember(visibleRooms) {
        mutableStateOf(visibleRooms.firstOrNull()?.classCode ?: "")
    }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Teacher PDFs, 1 = My PDFs
    var showCreateClassDialog by remember { mutableStateOf(false) }
    var showJoinClassDialog by remember { mutableStateOf(false) }
    var showUploadPdfDialog by remember { mutableStateOf(false) }

    val selectedRoom = visibleRooms.firstOrNull { it.classCode == selectedClassCode } ?: visibleRooms.firstOrNull()
    val activeCode = selectedRoom?.classCode ?: ""

    val filteredPdfs = allPdfs.filter { pdf ->
        val matchesClass = activeCode.isEmpty() || pdf.classCode == activeCode
        if (isTeacher) {
            matchesClass && pdf.isTeacherPdf
        } else {
            if (selectedTab == 0) {
                matchesClass && pdf.isTeacherPdf
            } else {
                matchesClass && !pdf.isTeacherPdf && pdf.ownerId == user?.id
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
    ) {
        // Top Classroom Action Bar
        Surface(color = CardSurface, border = BorderStroke(0.5.dp, InputBorder)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTeacher) "My Teaching Classes" else "Classroom & PDFs",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    if (isTeacher) {
                        Button(
                            onClick = { showCreateClassDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier.testTag("create_class_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Create Class", fontSize = 12.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showJoinClassDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BrandBlue),
                            modifier = Modifier.testTag("join_class_button")
                        ) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Join Class", color = BrandBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Class / Subject Chips
                if (visibleRooms.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleRooms.forEach { room ->
                            FilterChip(
                                selected = room.classCode == activeCode,
                                onClick = { selectedClassCode = room.classCode },
                                label = {
                                    Text("${room.subjectName} (${room.classCode})", fontSize = 12.sp)
                                }
                            )
                        }
                    }
                }

                // Selected Class Info Banner + Upload Button
                if (selectedRoom != null) {
                    Surface(
                        color = BrandBlueSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrandBlueBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Class, contentDescription = null, tint = BrandBlue)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedRoom.subjectName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Code: ${selectedRoom.classCode} • ${selectedRoom.teacherName}",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    color = BrandBlue
                                )
                            }
                            if (isTeacher || selectedTab == 1) {
                                Button(
                                    onClick = { showUploadPdfDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("upload_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Upload PDF", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Two Tabs for Students: Teacher PDFs | My PDFs
                if (!isTeacher) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = BrandBlue
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Teacher PDFs", fontWeight = FontWeight.SemiBold) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("My PDFs", fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
        }

        // PDF List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (visibleRooms.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(40.dp))
                            Text(
                                if (isTeacher) "Create your first class" else "Join a class with Class Code",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                if (isTeacher) "Share the generated Class Code with students to publish PDFs."
                                else "Ask your teacher for a Class Code (e.g. CS301A) to view subject PDFs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else if (filteredPdfs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, InputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No PDFs here yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            if (selectedTab == 1 || isTeacher) {
                                Button(
                                    onClick = { showUploadPdfDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                                ) {
                                    Text("Upload PDF")
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredPdfs, key = { it.id }) { pdf ->
                    PdfItemCard(pdf = pdf, onClick = {
                        viewModel.openPdf(pdf)
                        onOpenPdf(pdf)
                    })
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCreateClassDialog) {
        var subName by remember { mutableStateOf("") }
        var inst by remember { mutableStateOf("CARE Institute of Technology") }
        AlertDialog(
            onDismissRequest = { showCreateClassDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Create Classroom") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudentInputField(subName, { subName = it }, "Subject / Class Name (e.g. Machine Learning)")
                    StudentInputField(inst, { inst = it }, "Institution Name")
                }
            },
            confirmButton = {
                Button(
                    enabled = subName.isNotBlank(),
                    onClick = {
                        viewModel.createClassRoom(subName, inst) { created ->
                            selectedClassCode = created.classCode
                        }
                        showCreateClassDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateClassDialog = false }) { Text("Cancel") } }
        )
    }

    if (showJoinClassDialog) {
        var code by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showJoinClassDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Join Classroom") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the Class Code shared by your teacher (e.g. CS301A).", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    StudentInputField(code, { code = it.uppercase(); err = null }, "Class Code")
                    if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    enabled = code.isNotBlank(),
                    onClick = {
                        viewModel.joinClassRoom(code) { message ->
                            if (message == null) {
                                selectedClassCode = code.trim().uppercase()
                                showJoinClassDialog = false
                            } else {
                                err = message
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Join") }
            },
            dismissButton = { TextButton(onClick = { showJoinClassDialog = false }) { Text("Cancel") } }
        )
    }

    if (showUploadPdfDialog) {
        UploadPdfDialog(
            isTeacher = isTeacher,
            onDismiss = { showUploadPdfDialog = false },
            onUpload = { title, permission, uri ->
                val subId = subjects.firstOrNull { it.classCode == activeCode }?.id ?: ""
                viewModel.uploadPdf(
                    classCode = activeCode,
                    subjectId = subId,
                    title = title,
                    isTeacherPdf = isTeacher,
                    permission = permission,
                    uri = uri
                )
                showUploadPdfDialog = false
            }
        )
    }
}

@Composable
private fun PdfItemCard(pdf: PdfFileEntity, onClick: () -> Unit) {
    var thumbnail by remember(pdf.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(pdf.filePath) {
        thumbnail = LocalFileAndPdfManager.renderPdfPageBitmap(pdf.filePath, 0, targetWidthPx = 220)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("pdf_card_${pdf.id}"),
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, InputBorder),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // First-page thumbnail preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BrandBlueSoft,
                border = BorderStroke(1.dp, InputBorder),
                modifier = Modifier.size(width = 64.dp, height = 84.dp)
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = "First page preview of ${pdf.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = BrandBlue)
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = pdf.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!pdf.isOpened) {
                        Surface(color = BrandBlue, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "NEW",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "By ${pdf.ownerName} • ${pdf.uploadedDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "${pdf.totalPages} pages • ${pdf.fileSizeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (pdf.permission == PdfPermission.VIEW_ONLY.name) {
                        Surface(color = WarningBg, shape = RoundedCornerShape(6.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(11.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("View Only", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = WarningAmber)
                            }
                        }
                    }
                    if (pdf.isOpened) {
                        Surface(color = SuccessBg, shape = RoundedCornerShape(6.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(11.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Cached Offline", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadPdfDialog(
    isTeacher: Boolean,
    onDismiss: () -> Unit,
    onUpload: (title: String, permission: PdfPermission, uri: Uri) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var permission by remember { mutableStateOf(PdfPermission.VIEW_DOWNLOAD) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        title = { Text(if (isTeacher) "Publish Classroom PDF" else "Upload My PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudentInputField(title, { title = it }, "PDF Title")
                if (isTeacher) {
                    Text("Student Access Permission", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = permission == PdfPermission.VIEW_DOWNLOAD,
                            onClick = { permission = PdfPermission.VIEW_DOWNLOAD },
                            label = { Text("View + Download", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = permission == PdfPermission.VIEW_ONLY,
                            onClick = { permission = PdfPermission.VIEW_ONLY },
                            label = { Text("View Only", fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { launcher.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedUri != null) "PDF Selected (Change)" else "Choose PDF File")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && pickedUri != null,
                onClick = { pickedUri?.let { onUpload(title, permission, it) } },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) { Text("Upload & Cache") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
