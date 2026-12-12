package com.example.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.os.Build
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClassMembershipEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.ClassroomMessageEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PdfPermission
import com.example.data.model.SubjectEntity
import com.example.data.model.UserEntity
import com.example.ui.StudentViewModel
import com.example.ui.components.ClassroomBannerCard
import com.example.ui.components.ClassroomColorBarItem
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBorder
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningBorder
import com.example.util.LocalFileAndPdfManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClassroomScreen(
    user: UserEntity?,
    classRooms: List<ClassRoomEntity>,
    memberships: List<ClassMembershipEntity>,
    allMemberships: List<ClassMembershipEntity>,
    subjects: List<SubjectEntity>,
    allPdfs: List<PdfFileEntity>,
    classroomMessages: List<ClassroomMessageEntity>,
    initialClassCode: String? = null,
    onConsumeInitialClassCode: () -> Unit = {},
    viewModel: StudentViewModel,
    onOpenPdf: (PdfFileEntity) -> Unit
) {
    val uid = user?.id
    val isTeacher = user?.role == "TEACHER"
    val joinedCodes = memberships.map { it.classCode }.toSet()
    val visibleRooms = if (isTeacher) {
        classRooms.filter { it.teacherId == uid }
    } else {
        classRooms.filter { it.classCode in joinedCodes }
    }

    var selectedClassCode by remember { mutableStateOf("") }
    var pendingClassCode by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(visibleRooms, initialClassCode) {
        if (!initialClassCode.isNullOrBlank() && visibleRooms.any { it.classCode == initialClassCode }) {
            selectedClassCode = initialClassCode
            pendingClassCode = null
            onConsumeInitialClassCode()
        } else if (pendingClassCode != null && visibleRooms.any { it.classCode == pendingClassCode }) {
            selectedClassCode = pendingClassCode!!
            pendingClassCode = null
        } else if (pendingClassCode == null && (selectedClassCode.isBlank() || visibleRooms.none { it.classCode == selectedClassCode })) {
            selectedClassCode = visibleRooms.firstOrNull()?.classCode ?: ""
        }
    }

    // Teacher tabs: 0 = PDFs, 1 = Messages, 2 = Complaints
    // Student tabs: 0 = Teacher PDFs, 1 = My PDFs, 2 = Updates
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateClassDialog by remember { mutableStateOf(false) }
    var showJoinClassDialog by remember { mutableStateOf(false) }
    var showUploadPdfDialog by remember { mutableStateOf(false) }
    var showSendMessageDialog by remember { mutableStateOf(false) }
    var showComplaintDialog by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingNotificationAction?.invoke()
        pendingNotificationAction = null
    }

    fun runWithPhoneNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val selectedRoom = visibleRooms.firstOrNull { it.classCode == selectedClassCode } ?: visibleRooms.firstOrNull()
    val activeCode = selectedRoom?.classCode ?: ""
    val roomAccent = selectedRoom?.let { Color(it.themeColorHex) } ?: BrandBlue
    val enrolledCount = allMemberships.count { it.classCode == activeCode }

    val classMessagesOnly = classroomMessages.filter { it.classCode == activeCode && !it.isComplaint }
    val classComplaintsOnly = classroomMessages.filter { it.classCode == activeCode && it.isComplaint }

    val filteredPdfs = allPdfs.filter { pdf ->
        val matchesClass = activeCode.isEmpty() || pdf.classCode == activeCode
        if (isTeacher) {
            matchesClass && pdf.isTeacherPdf
        } else {
            if (selectedTab == 0) matchesClass && pdf.isTeacherPdf
            else matchesClass && !pdf.isTeacherPdf && pdf.ownerId == user?.id
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
    ) {
        // Uniform Classroom Header + Colored Class Switcher Bar + Google Classroom Banner
        Surface(color = CardSurface, border = BorderStroke(0.5.dp, InputBorder)) {
            Column(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 0.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTeacher) "My Classrooms" else "Classrooms",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    if (isTeacher) {
                        Button(
                            onClick = { showCreateClassDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = roomAccent),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("create_class_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Create Class", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showJoinClassDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, roomAccent),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("join_class_button")
                        ) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = roomAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Join Class", color = roomAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }

                // Uniform-size colored classroom bars (identical for Teacher & Student)
                if (visibleRooms.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        visibleRooms.forEach { room ->
                            ClassroomColorBarItem(
                                room = room,
                                selected = room.classCode == activeCode,
                                onClick = { selectedClassCode = room.classCode }
                            )
                        }
                    }
                }

                // Uniform Google Classroom Colored Banner
                if (selectedRoom != null) {
                    ClassroomBannerCard(
                        room = selectedRoom,
                        subtitle = if (isTeacher) {
                            "${selectedRoom.institutionName} • $enrolledCount Student(s)"
                        } else {
                            "${selectedRoom.teacherName} • ${selectedRoom.institutionName}"
                        },
                        badgeText = if (isTeacher) {
                            "${classComplaintsOnly.size} Complaint(s)"
                        } else {
                            "${classMessagesOnly.size} Update(s)"
                        },
                        trailingContent = if (isTeacher || selectedTab == 1) {
                            {
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showUploadPdfDialog = true }
                                        .testTag("upload_pdf_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = roomAccent, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Upload PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = roomAccent, maxLines = 1)
                                    }
                                }
                            }
                        } else null
                    )

                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = roomAccent,
                        indicator = { tabPositions ->
                            if (selectedTab < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    color = roomAccent
                                )
                            }
                        }
                    ) {
                        if (isTeacher) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = { Text("PDFs", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("Messages (${classMessagesOnly.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                            )
                            Tab(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                text = { Text("Complaints (${classComplaintsOnly.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                            )
                        } else {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = { Text("Teacher PDFs", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("My PDFs", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                            )
                            Tab(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                text = { Text("Updates (${classMessagesOnly.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        }

        // Tab Body Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (visibleRooms.isEmpty()) {
                item {
                    ClassroomEmptyCard(
                        title = if (isTeacher) "Create your first class" else "Join a class with Class Code",
                        subtitle = if (isTeacher) "Each class gets its own Google Classroom color and unique code."
                        else "Ask your teacher for a Class Code (e.g. CS301A) to view PDFs and class messages."
                    )
                }
            } else if ((isTeacher && selectedTab == 0) || (!isTeacher && (selectedTab == 0 || selectedTab == 1))) {
                if (filteredPdfs.isEmpty()) {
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
                                Text("No PDFs uploaded yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                if (selectedTab == 1 || isTeacher) {
                                    Button(
                                        onClick = { showUploadPdfDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = roomAccent)
                                    ) { Text("Upload PDF") }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredPdfs, key = { it.id }) { pdf ->
                        PdfItemCard(
                            pdf = pdf,
                            accentColor = roomAccent,
                            onClick = {
                                viewModel.openPdf(pdf)
                                onOpenPdf(pdf)
                            }
                        )
                    }
                }
            } else if (isTeacher && selectedTab == 1) {
                // Teacher -> Targeted Classroom Messages
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, roomAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Send Classroom Message", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Messages are delivered only to the $enrolledCount student(s) in ${selectedRoom?.subjectName ?: "this class"} via phone & app notifications.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = { showSendMessageDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = roomAccent),
                                modifier = Modifier.fillMaxWidth().testTag("open_send_class_message_button")
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Message $enrolledCount Class Student(s)", maxLines = 1)
                            }
                        }
                    }
                }

                if (classMessagesOnly.isEmpty()) {
                    item {
                        ClassroomEmptyCard(
                            title = "No messages sent yet",
                            subtitle = "Send an announcement to notify students in this classroom."
                        )
                    }
                } else {
                    items(classMessagesOnly, key = { it.id }) { msg ->
                        ClassroomMessageCard(msg = msg, accentColor = roomAccent)
                    }
                }
            } else if (isTeacher && selectedTab == 2) {
                // Teacher -> Anonymous Student Complaints (no student name/ID shown)
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarningBg,
                        border = BorderStroke(1.dp, WarningBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = WarningAmber)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Student identities stay private. Complaints below show as \"Anonymous Student\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (classComplaintsOnly.isEmpty()) {
                    item {
                        ClassroomEmptyCard(
                            title = "No anonymous complaints",
                            subtitle = "Any anonymous student feedback for this class will appear here."
                        )
                    }
                } else {
                    items(classComplaintsOnly, key = { it.id }) { complaint ->
                        ClassroomComplaintCard(complaint = complaint)
                    }
                }
            } else {
                // Student -> Updates & Anonymous Complaint tab
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, WarningBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = WarningAmber)
                                Spacer(Modifier.width(8.dp))
                                Text("Anonymous Complaint Box", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Text(
                                "Have a concern about this class? Send it anonymously — your name and Student ID are never visible to the teacher.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = { showComplaintDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                                modifier = Modifier.fillMaxWidth().testTag("send_anonymous_complaint_button")
                            ) {
                                Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Send Anonymous Complaint", maxLines = 1)
                            }
                        }
                    }
                }

                item {
                    Text("Messages from Teacher", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }

                if (classMessagesOnly.isEmpty()) {
                    item {
                        ClassroomEmptyCard(
                            title = "No teacher announcements yet",
                            subtitle = "Messages sent by your teacher for this class will appear here and in notifications."
                        )
                    }
                } else {
                    items(classMessagesOnly, key = { it.id }) { msg ->
                        ClassroomMessageCard(msg = msg, accentColor = roomAccent)
                    }
                }

                if (classComplaintsOnly.isNotEmpty()) {
                    item {
                        Text("Recent Anonymous Feedback", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    items(classComplaintsOnly, key = { it.id }) { complaint ->
                        ClassroomComplaintCard(complaint = complaint)
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCreateClassDialog) {
        CreateClassroomDialog(
            existingColorHexes = classRooms.map { it.themeColorHex },
            onDismiss = { showCreateClassDialog = false },
            onCreate = { subName, inst, colorHex ->
                viewModel.createClassRoom(subName, inst, colorHex) { created ->
                    pendingClassCode = created.classCode
                    selectedClassCode = created.classCode
                }
                showCreateClassDialog = false
            }
        )
    }

    if (showJoinClassDialog) {
        JoinClassroomDialog(
            onDismiss = { showJoinClassDialog = false },
            onJoin = { code, onError ->
                viewModel.joinClassRoom(code) { message ->
                    if (message == null) {
                        val normalized = code.trim().uppercase()
                        pendingClassCode = normalized
                        selectedClassCode = normalized
                        showJoinClassDialog = false
                    } else {
                        onError(message)
                    }
                }
            }
        )
    }

    if (showUploadPdfDialog) {
        UploadPdfDialog(
            isTeacher = isTeacher,
            accentColor = roomAccent,
            onDismiss = { showUploadPdfDialog = false },
            onUpload = { title, permission, uri ->
                val subId = subjects.firstOrNull { it.classCode == activeCode }?.id ?: ""
                viewModel.uploadPdf(activeCode, subId, title, isTeacher, permission, uri)
                showUploadPdfDialog = false
            }
        )
    }

    if (showSendMessageDialog && selectedRoom != null) {
        SendClassroomMessageDialog(
            subjectName = selectedRoom.subjectName,
            enrolledCount = enrolledCount,
            accentColor = roomAccent,
            onDismiss = { showSendMessageDialog = false },
            onSend = { title, body ->
                runWithPhoneNotificationPermission {
                    viewModel.sendClassroomMessage(selectedRoom.classCode, selectedRoom.subjectName, title, body)
                }
                showSendMessageDialog = false
            }
        )
    }

    if (showComplaintDialog && selectedRoom != null) {
        SendAnonymousComplaintDialog(
            subjectName = selectedRoom.subjectName,
            onDismiss = { showComplaintDialog = false },
            onSubmit = { title, body ->
                runWithPhoneNotificationPermission {
                    viewModel.sendAnonymousComplaint(selectedRoom.classCode, selectedRoom.subjectName, title, body)
                }
                showComplaintDialog = false
            }
        )
    }
}

@Composable
private fun ClassroomEmptyCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, InputBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun ClassroomMessageCard(msg: ClassroomMessageEntity, accentColor: Color) {
    val timeText = remember(msg.createdAt) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(msg.createdAt))
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = accentColor.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = msg.senderDisplayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(timeText, fontSize = 11.sp, color = TextSecondary)
            }
            Text(msg.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(msg.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun ClassroomComplaintCard(complaint: ClassroomMessageEntity) {
    val timeText = remember(complaint.createdAt) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(complaint.createdAt))
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, WarningBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = WarningBg, shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Anonymous Student", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WarningAmber)
                    }
                }
                Text(timeText, fontSize = 11.sp, color = TextSecondary)
            }
            Text(complaint.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(complaint.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun PdfItemCard(pdf: PdfFileEntity, accentColor: Color, onClick: () -> Unit) {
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
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = accentColor)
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
                        Surface(color = accentColor, shape = RoundedCornerShape(6.dp)) {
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
