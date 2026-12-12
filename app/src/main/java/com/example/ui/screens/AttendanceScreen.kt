package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.EducationEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.UserEntity
import com.example.ui.StudentViewModel
import com.example.ui.components.CalendarDateField
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningBorder
import com.example.util.AttendanceMath
import com.example.util.SimpleDate

@Composable
fun AttendanceScreen(
    user: UserEntity?,
    educations: List<EducationEntity>,
    subjects: List<SubjectEntity>,
    attendance: List<AttendanceRecordEntity>,
    viewModel: StudentViewModel
) {
    val ongoingEdu = educations.firstOrNull { it.isOngoing }
    val today = SimpleDate.today()
    var selectedDate by remember { mutableStateOf(today) }
    var displayYear by remember { mutableIntStateOf(today.year) }
    var displayMonth by remember { mutableIntStateOf(today.month) }
    var showEditDatesDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.sendReminderNotification()
    }

    if (ongoingEdu == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OuterBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, InputBorder)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(44.dp))
                    Text("No Ongoing Education", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "Attendance tracking is active only for ongoing education stages (like BTech, Degree, or School).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val eduSubjects = subjects.filter { it.educationId == ongoingEdu.id }
    val eduSubjectIds = eduSubjects.map { it.id }
    val eduAttendance = attendance.filter { it.educationId == ongoingEdu.id }

    // Counts across working class records
    val presentCount = eduAttendance.count { it.status == AttendanceStatus.PRESENT.name }
    val absentCount = eduAttendance.count { it.status == AttendanceStatus.ABSENT.name }
    val unofficialHolidayDays = eduAttendance
        .filter { it.status == AttendanceStatus.UNOFFICIAL_HOLIDAY.name }
        .map { it.dateIso }.distinct().size
    val officialHolidayDays = eduAttendance
        .filter { it.status == AttendanceStatus.OFFICIAL_HOLIDAY.name }
        .map { it.dateIso }.distinct().size
    val totalClasses = presentCount + absentCount
    val overallPct = if (totalClasses > 0) presentCount * 100f / totalClasses else 100f
    val below75 = totalClasses > 0 && overallPct < 75f

    // Past unmarked working days between startDate and yesterday
    val startParsed = SimpleDate.parseIso(ongoingEdu.startDate) ?: today
    val unmarkedPastDays = remember(eduAttendance, ongoingEdu.startDate) {
        val list = mutableListOf<SimpleDate>()
        var c = startParsed
        while (c < today) {
            if (!c.isAutoLockedHoliday()) {
                val iso = c.toIso()
                val hasRecord = eduAttendance.any { it.dateIso == iso }
                if (!hasRecord) list.add(c)
            }
            c = c.plusDays(1)
        }
        list
    }

    val selectedIso = selectedDate.toIso()
    val isSelectedFuture = selectedDate > today
    val isSelectedAutoHoliday = selectedDate.isAutoLockedHoliday()
    val isSelectedEditable = AttendanceMath.canEditDate(selectedIso, today)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Academic Term Dates + End Date Editable Anytime
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, InputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${ongoingEdu.level} • ${ongoingEdu.institutionName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Start: ${ongoingEdu.startDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            "Target End: ${ongoingEdu.approxEndDate.ifBlank { "Tap edit to set" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { showEditDatesDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit start and end dates", tint = BrandBlue)
                    }
                }
            }
        }

        // 2. Overall Percentage + 75% Calculator
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, if (below75) ErrorBorder else BrandBlueBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Overall Attendance", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                        Text(
                            text = "${"%.1f".format(overallPct)}%",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (below75) ErrorRed else BrandBlue
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniPill("Present", presentCount.toString(), SuccessGreen, SuccessBg, Modifier.weight(1f))
                        StatMiniPill("Absent", absentCount.toString(), ErrorRed, ErrorBg, Modifier.weight(1f))
                        StatMiniPill("Holiday", (unofficialHolidayDays + officialHolidayDays).toString(), WarningAmber, WarningBg, Modifier.weight(1f))
                    }

                    LinearProgressIndicator(
                        progress = { (overallPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(8.dp)),
                        color = if (below75) ErrorRed else SuccessGreen,
                        trackColor = if (below75) ErrorBg else SuccessBg
                    )

                    if (totalClasses > 0) {
                        if (below75) {
                            val needed = AttendanceMath.classesNeededFor75(presentCount, totalClasses)
                            Surface(
                                color = ErrorBg,
                                border = BorderStroke(1.dp, ErrorBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = ErrorRed)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Below 75%! You need $needed more classes to reach 75%.",
                                        color = ErrorRed,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            val canMiss = AttendanceMath.classesCanMissSafely(presentCount, totalClasses)
                            Surface(
                                color = SuccessBg,
                                border = BorderStroke(1.dp, SuccessBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Above 75%! You can miss $canMiss class${if (canMiss == 1) "" else "es"} safely.",
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Past Unmarked Working Days Backfill Prompt
        if (unmarkedPastDays.isNotEmpty()) {
            val nextPast = unmarkedPastDays.first()
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WarningBg,
                    border = BorderStroke(1.dp, WarningBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Past Attendance Pending (${unmarkedPastDays.size} day${if (unmarkedPastDays.size == 1) "" else "s"})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "How was ${nextPast.toDisplay()}?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.markAllToday(ongoingEdu.id, eduSubjectIds, nextPast.toIso(), AttendanceStatus.PRESENT) },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Present", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            Button(
                                onClick = { viewModel.markAllToday(ongoingEdu.id, eduSubjectIds, nextPast.toIso(), AttendanceStatus.ABSENT) },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Absent", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            OutlinedButton(
                                onClick = { viewModel.markAllToday(ongoingEdu.id, eduSubjectIds, nextPast.toIso(), AttendanceStatus.UNOFFICIAL_HOLIDAY) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Holiday", fontSize = 12.sp, color = WarningAmber, maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }

        // 4. Interactive Calendar View
        item {
            CalendarMonthCard(
                year = displayYear,
                month = displayMonth,
                today = today,
                selectedDate = selectedDate,
                attendance = eduAttendance,
                onPrevMonth = {
                    if (displayMonth == 1) { displayMonth = 12; displayYear-- } else displayMonth--
                },
                onNextMonth = {
                    if (displayMonth == 12) { displayMonth = 1; displayYear++ } else displayMonth++
                },
                onSelectDate = { selectedDate = it }
            )
        }

        // 5. Selected Day Marking & Subject-Wise Breakdown
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, InputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Selected: ${selectedDate.toDisplay()}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = when {
                                    isSelectedFuture -> "Future date — no attendance allowed"
                                    isSelectedAutoHoliday -> "Auto-locked Official Holiday (Sunday / 2nd Saturday)"
                                    !isSelectedEditable -> "Locked (editable only within 3 days)"
                                    else -> "Editable (${3 - SimpleDate.daysBetween(selectedDate, today)} day(s) left to edit)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelectedEditable) BrandBlue else TextSecondary
                            )
                        }
                        if (!isSelectedEditable) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = TextMuted)
                        }
                    }

                    if (isSelectedEditable) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.markAllToday(ongoingEdu.id, eduSubjectIds, selectedIso, AttendanceStatus.PRESENT) },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).testTag("mark_all_present_button")
                            ) { Text("All Present", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            Button(
                                onClick = { viewModel.markAllToday(ongoingEdu.id, eduSubjectIds, selectedIso, AttendanceStatus.ABSENT) },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("All Absent", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            OutlinedButton(
                                onClick = { viewModel.markAllToday(ongoingEdu.id, eduSubjectIds, selectedIso, AttendanceStatus.UNOFFICIAL_HOLIDAY) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Holiday", fontSize = 12.sp, color = WarningAmber, maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }

        // 6. Subject-wise Attendance (BTech / Degree / any ongoing subjects)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Subject-Wise Attendance", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                TextButton(onClick = { showAddSubjectDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Subject")
                }
            }
        }

        items(eduSubjects.size) { idx ->
            val sub = eduSubjects[idx]
            val subRecords = eduAttendance.filter {
                it.subjectId == sub.id &&
                    (it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.ABSENT.name)
            }
            val subP = subRecords.count { it.status == AttendanceStatus.PRESENT.name }
            val subT = subRecords.size
            val subPct = if (subT > 0) subP * 100f / subT else 100f
            val dayStatus = eduAttendance.firstOrNull { it.subjectId == sub.id && it.dateIso == selectedIso }?.status

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, InputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${sub.code} • $subP/$subT classes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Surface(
                            color = if (subT > 0 && subPct < 75f) ErrorBg else BrandBlueSoft,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${subPct.toInt()}%",
                                fontWeight = FontWeight.Bold,
                                color = if (subT > 0 && subPct < 75f) ErrorRed else BrandBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (isSelectedEditable) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val pSelected = dayStatus == AttendanceStatus.PRESENT.name
                            val aSelected = dayStatus == AttendanceStatus.ABSENT.name
                            OutlinedButton(
                                onClick = { viewModel.markAttendance(ongoingEdu.id, sub.id, selectedIso, AttendanceStatus.PRESENT) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (pSelected) SuccessBg else Color.White,
                                    contentColor = SuccessGreen
                                ),
                                border = BorderStroke(if (pSelected) 1.5.dp else 1.dp, if (pSelected) SuccessGreen else InputBorder),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Present", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                            OutlinedButton(
                                onClick = { viewModel.markAttendance(ongoingEdu.id, sub.id, selectedIso, AttendanceStatus.ABSENT) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (aSelected) ErrorBg else Color.White,
                                    contentColor = ErrorRed
                                ),
                                border = BorderStroke(if (aSelected) 1.5.dp else 1.dp, if (aSelected) ErrorRed else InputBorder),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Absent", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }

        // 7. Daily 2 Reminders Settings & Night Call Preview
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, InputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = BrandBlue)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Reminders", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "Evening: ${user?.eveningReminderTime ?: "16:30"}  •  Night: ${user?.nightReminderTime ?: "21:00"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        TextButton(onClick = { showReminderDialog = true }) { Text("Edit") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendReminderNotification()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Send Reminder", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = { viewModel.triggerNightCallReminder() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Night Call", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showEditDatesDialog) {
        var sDate by remember { mutableStateOf(ongoingEdu.startDate) }
        var eDate by remember { mutableStateOf(ongoingEdu.approxEndDate) }
        AlertDialog(
            onDismissRequest = { showEditDatesDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Update Term Dates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalendarDateField(
                        label = "Start Date",
                        valueIso = sDate,
                        onDateSelected = { sDate = it }
                    )
                    CalendarDateField(
                        label = "Approx End Date",
                        valueIso = eDate,
                        placeholder = "Choose target end date",
                        onDateSelected = { eDate = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateEducationDates(ongoingEdu, sDate, eDate)
                        showEditDatesDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDatesDialog = false }) { Text("Cancel") } }
        )
    }

    if (showReminderDialog) {
        var ev by remember { mutableStateOf(user?.eveningReminderTime ?: "16:30") }
        var ni by remember { mutableStateOf(user?.nightReminderTime ?: "21:00") }
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Daily Reminder Times") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudentInputField(ev, { ev = it }, "Evening After College (HH:mm)")
                    StudentInputField(ni, { ni = it }, "Night Call Reminder (HH:mm)")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateReminderTimes(ev, ni)
                        showReminderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showReminderDialog = false }) { Text("Cancel") } }
        )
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
                    StudentInputField(name, { name = it }, "Subject Name")
                    StudentInputField(code, { code = it }, "Subject Code")
                    StudentInputField(teacher, { teacher = it }, "Teacher Name")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addSubject(ongoingEdu.id, name, code.ifBlank { "SUB" }, teacher)
                            showAddSubjectDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddSubjectDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatMiniPill(label: String, value: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Surface(color = bg, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.Bold, color = fg, fontSize = 15.sp, maxLines = 1)
            Text(label, color = fg, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
private fun CalendarMonthCard(
    year: Int,
    month: Int,
    today: SimpleDate,
    selectedDate: SimpleDate,
    attendance: List<AttendanceRecordEntity>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (SimpleDate) -> Unit
) {
    val monthNames = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    val totalDays = SimpleDate.daysInMonth(year, month)
    val offset = SimpleDate.firstDayOfWeekOffset(year, month)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, InputBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text("${monthNames[month - 1]} $year", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (day == "Sun") ErrorRed else TextSecondary
                    )
                }
            }

            val totalCells = ((offset + totalDays + 6) / 7) * 7
            for (rowStart in 0 until totalCells step 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIdx = rowStart + col
                        val dayNum = cellIdx - offset + 1
                        if (dayNum in 1..totalDays) {
                            val d = SimpleDate(year, month, dayNum)
                            val iso = d.toIso()
                            val recs = attendance.filter { it.dateIso == iso }
                            val isSelected = d == selectedDate
                            val autoHol = d.isAutoLockedHoliday()
                            val bg = when {
                                autoHol -> Color(0xFFF1F5F9)
                                recs.any { it.status == AttendanceStatus.UNOFFICIAL_HOLIDAY.name } -> WarningBg
                                recs.any { it.status == AttendanceStatus.ABSENT.name } -> ErrorBg
                                recs.any { it.status == AttendanceStatus.PRESENT.name } -> SuccessBg
                                else -> Color.Transparent
                            }
                            val fg = when {
                                autoHol -> TextMuted
                                recs.any { it.status == AttendanceStatus.UNOFFICIAL_HOLIDAY.name } -> WarningAmber
                                recs.any { it.status == AttendanceStatus.ABSENT.name } -> ErrorRed
                                recs.any { it.status == AttendanceStatus.PRESENT.name } -> SuccessGreen
                                d > today -> TextMuted
                                else -> TextPrimary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .clickable { onSelectDate(d) },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (isSelected) BorderStroke(2.dp, BrandBlue) else null,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (d == today || isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendDot("Present", SuccessGreen)
                LegendDot("Absent", ErrorRed)
                LegendDot("Holiday", WarningAmber)
                LegendDot("Sun/2nd Sat", TextMuted)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
fun NightCallReminderOverlay(
    studentName: String,
    dateDisplay: String,
    onMarkPresent: () -> Unit,
    onMarkAbsent: () -> Unit,
    onMarkUnofficialHoliday: () -> Unit,
    onAutoHolidayTimeout: () -> Unit,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), BrandBlueDark, Color(0xFF1E3A8A))
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("night_call_reminder_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 32.dp)
            ) {
                Text("NIGHT ATTENDANCE REMINDER", color = Color(0xFF93C5FD), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(10.dp))
                Text("Mark Today's Attendance", color = Color.White, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text("$studentName • $dateDisplay", color = Color(0xFFDBEAFE), style = MaterialTheme.typography.bodyMedium)
            }

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(BrandBlue.copy(alpha = 0.25f))
                )
                Surface(
                    shape = CircleShape,
                    color = BrandBlue,
                    modifier = Modifier.size(96.dp),
                    shadowElevation = 12.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onMarkPresent,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Text("Mark All Present Today", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onMarkAbsent,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                    ) {
                        Text("Absent", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onMarkUnofficialHoliday,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                    ) {
                        Text("Holiday", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onAutoHolidayTimeout,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                ) {
                    Text("No Response? Mark as Holiday", color = Color.White, fontSize = 13.sp, maxLines = 1)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Remind Me Later", color = Color(0xFFBFDBFE))
                }
            }
        }
    }
}
