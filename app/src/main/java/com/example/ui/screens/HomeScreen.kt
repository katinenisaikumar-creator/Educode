package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.CertificateEntity
import com.example.data.model.ClassRoomEntity
import com.example.data.model.EducationEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.QrAccessRequestEntity
import com.example.data.model.QrRequestStatus
import com.example.data.model.SyncQueueEntity
import com.example.data.model.SyncStatus
import com.example.data.model.UserEntity
import com.example.ui.MainTab
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningBorder
import com.example.util.SimpleDate

@Composable
fun HomeScreen(
    user: UserEntity?,
    educations: List<EducationEntity>,
    attendance: List<AttendanceRecordEntity>,
    certificates: List<CertificateEntity>,
    classRooms: List<ClassRoomEntity>,
    allPdfs: List<PdfFileEntity>,
    qrRequests: List<QrAccessRequestEntity>,
    syncQueue: List<SyncQueueEntity>,
    onOpenEducation: (EducationEntity) -> Unit,
    onSwitchTab: (MainTab) -> Unit,
    onOpenQr: () -> Unit,
    onTriggerNightCall: () -> Unit
) {
    val today = SimpleDate.today()
    val todayIso = today.toIso()
    val ongoingEdu = educations.firstOrNull { it.isOngoing }
    val todayMarked = ongoingEdu != null && attendance.any { it.educationId == ongoingEdu.id && it.dateIso == todayIso }
    val pendingSync = syncQueue.count { it.status == SyncStatus.PENDING.name }
    val pendingQr = qrRequests.count { it.status == QrRequestStatus.PENDING.name }
    val unreadPdfs = allPdfs.count { it.isTeacherPdf && !it.isOpened }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Offline Sync Banner
        if (pendingSync > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarningBg,
                    border = BorderStroke(1.dp, WarningBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = WarningAmber)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Sync Queue ($pendingSync)", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                            Text("Saved offline, will sync automatically when internet returns.", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // In-app Daily Attendance Reminder Banner (for students with ongoing education)
        if (user?.role != "TEACHER" && ongoingEdu != null && !todayMarked && !today.isAutoLockedHoliday()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = BrandBlueSoft,
                    border = BorderStroke(1.dp, BrandBlueBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = BrandBlue)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Today's Attendance Pending", style = MaterialTheme.typography.titleSmall, color = BrandBlueDark)
                                Text("Mark ${today.toDisplay()} classes before night cutoff.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onSwitchTab(MainTab.ATTENDANCE) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                modifier = Modifier.weight(1f).testTag("home_mark_attendance_button")
                            ) {
                                Text("Mark Now", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onTriggerNightCall,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BrandBlue),
                                modifier = Modifier.weight(1f).testTag("home_night_reminder_preview")
                            ) {
                                Text("Night Call Alert", fontSize = 13.sp, color = BrandBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Pending QR Approval Alert
        if (pendingQr > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenQr),
                    shape = RoundedCornerShape(18.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BrandBlueBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = BrandBlueSoft, shape = RoundedCornerShape(12.dp)) {
                            Icon(
                                Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$pendingQr QR Certificate Request", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Tap to review and approve with PIN/Fingerprint", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = BrandBlue)
                    }
                }
            }
        }

        // Teacher Dashboard Cards if Teacher Role
        if (user?.role == "TEACHER") {
            item {
                Text("Teacher Workspace", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            item {
                val myRooms = classRooms.filter { it.teacherId == user.id }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, InputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Class, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Active Classrooms: ${myRooms.size}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Share Class Codes & publish PDFs to students", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        Button(
                            onClick = { onSwitchTab(MainTab.CLASSROOM) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Classroom Manager")
                        }
                    }
                }
            }
        } else {
            // Academic Journey Cards (School, Inter, BTech / Degree)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Academic Journey", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("${educations.size} Stages", style = MaterialTheme.typography.labelMedium, color = BrandBlue)
                }
            }

            items(educations, key = { it.id }) { edu ->
                val eduCertCount = certificates.count { it.educationId == edu.id }
                val eduAtt = attendance.filter {
                    it.educationId == edu.id &&
                        it.status != AttendanceStatus.OFFICIAL_HOLIDAY.name &&
                        it.status != AttendanceStatus.UNOFFICIAL_HOLIDAY.name
                }
                val presentCount = eduAtt.count { it.status == AttendanceStatus.PRESENT.name }
                val totalCount = eduAtt.size
                val pct = if (totalCount > 0) (presentCount * 100f / totalCount) else 100f
                val isBelow75 = totalCount > 0 && pct < 75f

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenEducation(edu) }
                        .testTag("education_card_${edu.level.lowercase()}"),
                    shape = RoundedCornerShape(20.dp),
                    color = CardSurface,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, if (edu.isOngoing) BrandBlueBorder else InputBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = if (edu.isOngoing) BrandBlueSoft else Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.School,
                                        contentDescription = null,
                                        tint = if (edu.isOngoing) BrandBlue else TextSecondary,
                                        modifier = Modifier.padding(10.dp).size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${edu.level} • ${if (edu.isOngoing) "Ongoing" else "Completed"}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${edu.institutionName}, ${edu.place}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Surface(
                                color = if (edu.isOngoing) BrandBlueSoft else SuccessBg,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (edu.isOngoing) "ACTIVE" else edu.marksPercentage.ifBlank { "DONE" },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (edu.isOngoing) BrandBlue else SuccessGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (edu.isOngoing) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Attendance Progress",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "${pct.toInt()}% ($presentCount/$totalCount)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isBelow75) ErrorRed else BrandBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    color = if (isBelow75) ErrorRed else BrandBlue,
                                    trackColor = if (isBelow75) ErrorBg else BrandBlueSoft
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "$eduCertCount Certificate${if (eduCertCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Open Details", style = MaterialTheme.typography.labelMedium, color = BrandBlue)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Quick Shortcuts Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSwitchTab(MainTab.CLASSROOM) },
                    shape = RoundedCornerShape(18.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, InputBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = BrandBlue)
                        Text("Classroom PDFs", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = if (unreadPdfs > 0) "$unreadPdfs NEW PDF(s)" else "${allPdfs.size} Cached PDFs",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (unreadPdfs > 0) BrandBlue else TextSecondary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSwitchTab(MainTab.PERSONAL) },
                    shape = RoundedCornerShape(18.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, InputBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                        Text("Personal Vault", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("PIN / Biometric Protected", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
