package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EducationEntity
import com.example.data.model.UserRole
import com.example.ui.AuthViewModel
import com.example.ui.components.CalendarDateField
import com.example.ui.components.OtpVerificationBox
import com.example.ui.components.PasswordValidator
import com.example.ui.components.StrongPasswordGuidance
import com.example.ui.components.StrongPasswordInput
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.InputFill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.SuccessBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.EducationCatalog
import com.example.util.EducationStageStatus
import com.example.util.OtpVerificationMode
import com.example.util.SimpleDate
import com.example.util.StudentCodeGenerator
import java.util.UUID

private data class EduFormState(
    val level: String,
    val group: String,
    val shortTitle: String,
    val status: EducationStageStatus,
    val institution: String = "",
    val place: String = "",
    val startDate: String = "2024-06-01",
    val endDate: String = "2026-04-30",
    val marks: String = ""
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(
    authViewModel: AuthViewModel,
    isOnline: Boolean,
    isGoogleSignedIn: Boolean = false,
    onBackToLogin: () -> Unit
) {
    val step by authViewModel.regStep.collectAsStateWithLifecycle()
    val draft by authViewModel.regDraft.collectAsStateWithLifecycle()
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Step 3: Dynamic Education History Forms (School, Inter 2-Year, BTech 8-Sem, Degree)
    val eduForms = remember { mutableStateListOf<EduFormState>() }
    var interInstitution by remember { mutableStateOf("") }
    var interPlace by remember { mutableStateOf("") }
    var btechInstitution by remember { mutableStateOf("") }
    var btechPlace by remember { mutableStateOf("") }

    // Step 7: Password
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    fun rebuildEduForms(
        level: String,
        schoolClass: String = draft.schoolClass,
        interYear: Int = draft.interYear,
        btechSem: Int = draft.btechSemester
    ) {
        val specs = EducationCatalog.buildStageSpecs(
            currentLevel = level,
            schoolClass = schoolClass,
            interYear = interYear,
            btechSemester = btechSem
        )
        val previousByLevel = eduForms.associateBy { it.level }
        eduForms.clear()
        val today = SimpleDate.today()
        specs.forEach { spec ->
            val prev = previousByLevel[spec.level]
            val defaultStart = when (spec.group) {
                "School" -> if (spec.status == EducationStageStatus.ONGOING) today.plusDays(-10).toIso() else "2010-06-01"
                "Inter" -> when {
                    spec.status == EducationStageStatus.UPCOMING -> EducationCatalog.START_DATE_UPCOMING
                    spec.status == EducationStageStatus.ONGOING -> today.plusDays(-10).toIso()
                    spec.shortTitle == "Year 1" -> "2020-06-15"
                    else -> "2021-06-15"
                }
                "BTech" -> when (spec.status) {
                    EducationStageStatus.UPCOMING -> EducationCatalog.START_DATE_UPCOMING
                    EducationStageStatus.ONGOING -> today.plusDays(-10).toIso()
                    EducationStageStatus.COMPLETED -> {
                        val semNum = EducationCatalog.btechSemesterNumber(spec.level) ?: 1
                        val yrOffset = (semNum - 1) / 2
                        val year = (today.year - ((btechSem - 1) / 2) + yrOffset).coerceAtLeast(2018)
                        val month = if (semNum % 2 == 1) "08" else "01"
                        "$year-$month-01"
                    }
                }
                else -> today.plusDays(-10).toIso()
            }
            val defaultEnd = when (spec.status) {
                EducationStageStatus.ONGOING -> EducationCatalog.END_DATE_ONGOING
                EducationStageStatus.UPCOMING -> EducationCatalog.END_DATE_UPCOMING
                EducationStageStatus.COMPLETED -> when (spec.group) {
                    "School" -> "2020-04-30"
                    "Inter" -> if (spec.shortTitle == "Year 1") "2021-04-30" else "2022-05-15"
                    "BTech" -> {
                        val semNum = EducationCatalog.btechSemesterNumber(spec.level) ?: 1
                        val yrOffset = (semNum - 1) / 2
                        val year = (today.year - ((btechSem - 1) / 2) + yrOffset).coerceAtLeast(2018)
                        val month = if (semNum % 2 == 1) "12" else "05"
                        "$year-$month-20"
                    }
                    else -> "2024-05-01"
                }
            }

            val resolvedInstitution = when (spec.group) {
                "Inter" -> interInstitution.ifBlank { prev?.institution.orEmpty() }
                "BTech" -> btechInstitution.ifBlank { prev?.institution.orEmpty() }
                else -> prev?.institution.orEmpty()
            }
            val resolvedPlace = when (spec.group) {
                "Inter" -> interPlace.ifBlank { prev?.place.orEmpty() }
                "BTech" -> btechPlace.ifBlank { prev?.place.orEmpty() }
                else -> prev?.place.orEmpty()
            }

            val resolvedStart = when (spec.status) {
                EducationStageStatus.UPCOMING -> EducationCatalog.START_DATE_UPCOMING
                else -> prev?.startDate?.takeIf {
                    it.isNotBlank() && it != EducationCatalog.START_DATE_UPCOMING
                } ?: defaultStart
            }
            val resolvedEnd = when (spec.status) {
                EducationStageStatus.ONGOING -> EducationCatalog.END_DATE_ONGOING
                EducationStageStatus.UPCOMING -> EducationCatalog.END_DATE_UPCOMING
                EducationStageStatus.COMPLETED -> prev?.endDate?.takeIf {
                    it.isNotBlank() &&
                        it != EducationCatalog.END_DATE_ONGOING &&
                        it != EducationCatalog.END_DATE_UPCOMING
                } ?: defaultEnd
            }

            eduForms.add(
                EduFormState(
                    level = spec.level,
                    group = spec.group,
                    shortTitle = spec.shortTitle,
                    status = spec.status,
                    institution = resolvedInstitution,
                    place = resolvedPlace,
                    startDate = resolvedStart,
                    endDate = resolvedEnd,
                    marks = if (spec.status == EducationStageStatus.COMPLETED) prev?.marks.orEmpty() else ""
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        rebuildEduForms(draft.currentLevel, draft.schoolClass, draft.interYear, draft.btechSemester)
    }

    BackHandler {
        if (step > 1) {
            authViewModel.updateRegStep(if (draft.role == UserRole.TEACHER && step == 5) 1 else step - 1)
            errorMsg = null
        } else {
            onBackToLogin()
        }
    }

    // Generate permanent 7-digit Student Code when entering Step 6
    LaunchedEffect(step) {
        if (step == 6 && draft.generatedCode.isBlank()) {
            val code = authViewModel.generateUniqueStudentCode()
            authViewModel.updateRegDraft(draft.copy(generatedCode = code))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
            .safeDrawingPadding()
            .imePadding()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar + Step Indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (step > 1) {
                            authViewModel.updateRegStep(if (draft.role == UserRole.TEACHER && step == 5) 1 else step - 1)
                            errorMsg = null
                        } else {
                            onBackToLogin()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    val isTeacherFlow = draft.role == UserRole.TEACHER
                    val displayStep = if (isTeacherFlow) {
                        when (step) {
                            1 -> 1
                            5 -> 2
                            6 -> 3
                            else -> 4
                        }
                    } else step
                    val totalSteps = if (isTeacherFlow) 4 else 7

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Create Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Step $displayStep of $totalSteps",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        color = BrandBlueSoft,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (draft.role == UserRole.STUDENT) "Student" else "Teacher",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                val progressVal = if (draft.role == UserRole.TEACHER) {
                    when (step) { 1 -> 1f; 5 -> 2f; 6 -> 3f; else -> 4f } / 4f
                } else {
                    step / 7f
                }
                LinearProgressIndicator(
                    progress = { progressVal },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = BrandBlue,
                    trackColor = BrandBlueSoft
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (errorMsg != null) {
                        Surface(
                            color = ErrorBg,
                            border = BorderStroke(1.dp, ErrorBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg!!,
                                color = ErrorRed,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    when (step) {
                        1 -> {
                            Text("Account Type & Verification", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text(
                                if (isGoogleSignedIn) "Google account verified. Add your phone number or verify with Firebase SMS OTP."
                                else "Verify your phone number using real-time Firebase SMS OTP.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            if (isGoogleSignedIn) {
                                Surface(
                                    color = SuccessBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Signed in with Google (${draft.email})",
                                            color = SuccessGreen,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UserRole.entries.forEach { role ->
                                    FilterChip(
                                        selected = draft.role == role,
                                        onClick = { authViewModel.updateRegDraft(draft.copy(role = role)) },
                                        label = { Text(if (role == UserRole.STUDENT) "Student" else "Teacher") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            StudentInputField(
                                value = draft.phone,
                                onValueChange = { authViewModel.updateRegDraft(draft.copy(phone = it, otpVerified = false)); errorMsg = null },
                                placeholder = "Phone Number (e.g. +919876543210)",
                                keyboardType = KeyboardType.Phone,
                                modifier = Modifier.testTag("reg_phone_input")
                            )

                            StudentInputField(
                                value = draft.email,
                                onValueChange = { authViewModel.updateRegDraft(draft.copy(email = it)); errorMsg = null },
                                placeholder = "Email Address",
                                keyboardType = KeyboardType.Email,
                                modifier = Modifier.testTag("reg_email_input")
                            )

                            OtpVerificationBox(
                                flowKey = "register_${draft.phone.filter(Char::isDigit)}",
                                recipient = draft.phone,
                                isVerified = draft.otpVerified,
                                mode = if (isGoogleSignedIn) OtpVerificationMode.LINK_OR_UPDATE_PHONE else OtpVerificationMode.SIGN_IN,
                                onBeforeSendValidate = {
                                    if (draft.phone.filter(Char::isDigit).length < 10 || !draft.email.contains("@")) {
                                        "Enter a valid 10-digit phone number and email."
                                    } else null
                                },
                                onVerified = {
                                    authViewModel.updateRegDraft(draft.copy(otpVerified = true))
                                    errorMsg = null
                                },
                                onError = { errorMsg = it }
                            )
                        }

                        2 -> {
                            Text("Current Education", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text(
                                "Select your current stage, year, or semester. Previous stages are automatically marked Completed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            val options = listOf(
                                "School" to "Primary / High School (Classes 1st – 10th)",
                                "Inter" to "Intermediate (2 Years: 1st Year & 2nd Year)",
                                "BTech" to "B.Tech (4 Years • 8 Semesters)",
                                "Degree" to "Undergraduate Degree (B.Sc / B.Com / B.A)"
                            )
                            options.forEach { (lvl, desc) ->
                                val selected = draft.currentLevel == lvl
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                authViewModel.updateRegDraft(
                                                    draft.copy(
                                                        currentLevel = lvl,
                                                        schoolClass = if (lvl == "School") draft.schoolClass else ""
                                                    )
                                                )
                                                errorMsg = null
                                                rebuildEduForms(lvl, draft.schoolClass, draft.interYear, draft.btechSemester)
                                            }
                                            .testTag("edu_option_${lvl.lowercase()}"),
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (selected) BrandBlueSoft else InputFill,
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BrandBlue else InputBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.School, contentDescription = null, tint = if (selected) BrandBlue else TextSecondary)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(lvl, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            }
                                            if (selected) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BrandBlue)
                                            }
                                        }
                                    }

                                    // School: Ask Class 1..10
                                    AnimatedVisibility(visible = lvl == "School" && selected) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = BrandBlueSoft,
                                            border = BorderStroke(1.dp, BrandBlueBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "Which Class are you currently studying in?",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = BrandBlueDark
                                                )
                                                val schoolClasses = (1..10).map { "Class $it" }
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    schoolClasses.forEach { cls ->
                                                        val isClassSelected = draft.schoolClass == cls
                                                        FilterChip(
                                                            selected = isClassSelected,
                                                            onClick = {
                                                                authViewModel.updateRegDraft(draft.copy(schoolClass = cls))
                                                                errorMsg = null
                                                            },
                                                            label = {
                                                                Text(
                                                                    text = cls,
                                                                    fontWeight = if (isClassSelected) FontWeight.Bold else FontWeight.Medium
                                                                )
                                                            },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = BrandBlue,
                                                                selectedLabelColor = Color.White,
                                                                containerColor = Color.White,
                                                                labelColor = TextPrimary
                                                            ),
                                                            modifier = Modifier.testTag("school_class_${cls.replace(" ", "_").lowercase()}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Inter: Ask Year 1 or Year 2
                                    AnimatedVisibility(visible = lvl == "Inter" && selected) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = BrandBlueSoft,
                                            border = BorderStroke(1.dp, BrandBlueBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "Which Inter Year are you currently studying in?",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = BrandBlueDark
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    listOf(1 to "1st Year", 2 to "2nd Year").forEach { (yr, label) ->
                                                        val isYrSelected = draft.interYear == yr
                                                        FilterChip(
                                                            selected = isYrSelected,
                                                            onClick = {
                                                                authViewModel.updateRegDraft(draft.copy(interYear = yr))
                                                                errorMsg = null
                                                                rebuildEduForms("Inter", draft.schoolClass, yr, draft.btechSemester)
                                                            },
                                                            label = {
                                                                Text(
                                                                    text = label,
                                                                    fontWeight = if (isYrSelected) FontWeight.Bold else FontWeight.Medium
                                                                )
                                                            },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = BrandBlue,
                                                                selectedLabelColor = Color.White,
                                                                containerColor = Color.White,
                                                                labelColor = TextPrimary
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("inter_year_$yr")
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = if (draft.interYear == 1) {
                                                        "Year 1 will be Ongoing • Year 2 saved as Upcoming"
                                                    } else {
                                                        "Year 1 marked Completed • Year 2 will be Ongoing"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = BrandBlueDark
                                                )
                                            }
                                        }
                                    }

                                    // BTech: Ask Which Semester (Sem 1..8)
                                    AnimatedVisibility(visible = lvl == "BTech" && selected) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = BrandBlueSoft,
                                            border = BorderStroke(1.dp, BrandBlueBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "Which B.Tech Semester are you currently in?",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = BrandBlueDark
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    (1..8).forEach { sem ->
                                                        val isSemSelected = draft.btechSemester == sem
                                                        FilterChip(
                                                            selected = isSemSelected,
                                                            onClick = {
                                                                authViewModel.updateRegDraft(draft.copy(btechSemester = sem))
                                                                errorMsg = null
                                                                rebuildEduForms("BTech", draft.schoolClass, draft.interYear, sem)
                                                            },
                                                            label = {
                                                                Text(
                                                                    text = "Sem $sem",
                                                                    fontWeight = if (isSemSelected) FontWeight.Bold else FontWeight.Medium
                                                                )
                                                            },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = BrandBlue,
                                                                selectedLabelColor = Color.White,
                                                                containerColor = Color.White,
                                                                labelColor = TextPrimary
                                                            ),
                                                            modifier = Modifier.testTag("btech_sem_$sem")
                                                        )
                                                    }
                                                }
                                                val yearNum = ((draft.btechSemester - 1) / 2) + 1
                                                val completedRange = if (draft.btechSemester > 1) "Sem 1–${draft.btechSemester - 1} Completed • " else ""
                                                val upcomingRange = if (draft.btechSemester < 8) " • Sem ${draft.btechSemester + 1}–8 Upcoming" else ""
                                                Text(
                                                    text = "Year $yearNum: ${completedRange}Sem ${draft.btechSemester} Ongoing$upcomingRange",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = BrandBlueDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            Text("Education History", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text(
                                "Fill your school, 2-year Inter, and 8-semester B.Tech timeline. Only your current stage is Ongoing.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            // 1. School / Degree standalone cards
                            val schoolIdx = eduForms.indexOfFirst { it.group == "School" }
                            if (schoolIdx >= 0) {
                                val item = eduForms[schoolIdx]
                                val isOngoing = item.status == EducationStageStatus.ONGOING
                                val title = if (draft.currentLevel == "School" && draft.schoolClass.isNotBlank()) {
                                    "School • ${draft.schoolClass}"
                                } else {
                                    "School (10th / Secondary)"
                                }
                                StandaloneEduStageCard(
                                    title = title,
                                    status = item.status,
                                    institution = item.institution,
                                    place = item.place,
                                    startDate = item.startDate,
                                    endDate = item.endDate,
                                    marks = item.marks,
                                    instPlaceholder = if (isOngoing && draft.schoolClass.isNotBlank()) "School Name (${draft.schoolClass})" else "School Name",
                                    onInstitutionChange = { eduForms[schoolIdx] = item.copy(institution = it); errorMsg = null },
                                    onPlaceChange = { eduForms[schoolIdx] = item.copy(place = it); errorMsg = null },
                                    onStartDateChange = { eduForms[schoolIdx] = item.copy(startDate = it); errorMsg = null },
                                    onEndDateChange = { eduForms[schoolIdx] = item.copy(endDate = it); errorMsg = null },
                                    onMarksChange = { eduForms[schoolIdx] = item.copy(marks = it) }
                                )
                            }

                            // 2. Inter (2 Years) grouped card
                            val interIndices = eduForms.indices.filter { eduForms[it].group == "Inter" }
                            if (interIndices.isNotEmpty()) {
                                val hasOngoingInter = interIndices.any { eduForms[it].status == EducationStageStatus.ONGOING }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (hasOngoingInter) BrandBlueSoft.copy(alpha = 0.4f) else InputFill,
                                    border = BorderStroke(1.dp, if (hasOngoingInter) BrandBlueBorder else InputBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Intermediate (2 Years)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            StageStatusChip(
                                                if (hasOngoingInter) EducationStageStatus.ONGOING else EducationStageStatus.COMPLETED,
                                                customText = if (hasOngoingInter) "Year ${draft.interYear} Ongoing" else "2 Years Completed"
                                            )
                                        }
                                        StudentInputField(
                                            value = interInstitution,
                                            onValueChange = { next ->
                                                interInstitution = next
                                                interIndices.forEach { i ->
                                                    eduForms[i] = eduForms[i].copy(institution = next)
                                                }
                                                errorMsg = null
                                            },
                                            placeholder = "Junior College / Inter Institution Name"
                                        )
                                        StudentInputField(
                                            value = interPlace,
                                            onValueChange = { next ->
                                                interPlace = next
                                                interIndices.forEach { i ->
                                                    eduForms[i] = eduForms[i].copy(place = next)
                                                }
                                                errorMsg = null
                                            },
                                            placeholder = "City / Place"
                                        )

                                        interIndices.forEach { idx ->
                                            val yrItem = eduForms[idx]
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color.White,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (yrItem.status == EducationStageStatus.ONGOING) BrandBlue else InputBorder
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "Inter • ${yrItem.shortTitle}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = TextPrimary
                                                        )
                                                        StageStatusChip(yrItem.status)
                                                    }
                                                    if (yrItem.status == EducationStageStatus.UPCOMING) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                text = "Automatically saved as Upcoming. Switch to Year 2 anytime from Home.",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = TextSecondary
                                                            )
                                                        }
                                                    } else {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            CalendarDateField(
                                                                label = "Start Date",
                                                                valueIso = yrItem.startDate,
                                                                onDateSelected = { picked ->
                                                                    eduForms[idx] = eduForms[idx].copy(startDate = picked)
                                                                    errorMsg = null
                                                                },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (yrItem.status == EducationStageStatus.COMPLETED) {
                                                                CalendarDateField(
                                                                    label = "End Date",
                                                                    valueIso = yrItem.endDate,
                                                                    onDateSelected = { picked ->
                                                                        eduForms[idx] = eduForms[idx].copy(endDate = picked)
                                                                        errorMsg = null
                                                                    },
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                        }
                                                        if (yrItem.status == EducationStageStatus.COMPLETED) {
                                                            StudentInputField(
                                                                value = yrItem.marks,
                                                                onValueChange = { eduForms[idx] = eduForms[idx].copy(marks = it) },
                                                                placeholder = "${yrItem.shortTitle} Marks / % (e.g. 95%)"
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. BTech (8 Semesters) grouped card
                            val btechIndices = eduForms.indices.filter { eduForms[it].group == "BTech" }
                            if (btechIndices.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = BrandBlueSoft.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, BrandBlueBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("B.Tech (8 Semesters)", style = MaterialTheme.typography.titleMedium, color = BrandBlueDark)
                                            StageStatusChip(
                                                EducationStageStatus.ONGOING,
                                                customText = "Sem ${draft.btechSemester} Ongoing"
                                            )
                                        }

                                        StudentInputField(
                                            value = btechInstitution,
                                            onValueChange = { next ->
                                                btechInstitution = next
                                                btechIndices.forEach { i ->
                                                    eduForms[i] = eduForms[i].copy(institution = next)
                                                }
                                                errorMsg = null
                                            },
                                            placeholder = "B.Tech College / University Name"
                                        )
                                        StudentInputField(
                                            value = btechPlace,
                                            onValueChange = { next ->
                                                btechPlace = next
                                                btechIndices.forEach { i ->
                                                    eduForms[i] = eduForms[i].copy(place = next)
                                                }
                                                errorMsg = null
                                            },
                                            placeholder = "City / Place"
                                        )

                                        // Compact 8-Semester Roadmap Strip
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            btechIndices.forEach { idx ->
                                                val semItem = eduForms[idx]
                                                val bg = when (semItem.status) {
                                                    EducationStageStatus.COMPLETED -> SuccessBg
                                                    EducationStageStatus.ONGOING -> BrandBlue
                                                    EducationStageStatus.UPCOMING -> Color.White
                                                }
                                                val fg = when (semItem.status) {
                                                    EducationStageStatus.COMPLETED -> SuccessGreen
                                                    EducationStageStatus.ONGOING -> Color.White
                                                    EducationStageStatus.UPCOMING -> TextSecondary
                                                }
                                                Surface(
                                                    color = bg,
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (semItem.status == EducationStageStatus.UPCOMING) InputBorder else Color.Transparent
                                                    )
                                                ) {
                                                    Text(
                                                        text = semItem.shortTitle,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = fg,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Ongoing & Completed Semester Cards (editable dates/SGPA)
                                        btechIndices
                                            .filter { eduForms[it].status != EducationStageStatus.UPCOMING }
                                            .forEach { idx ->
                                                val semItem = eduForms[idx]
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (semItem.status == EducationStageStatus.ONGOING) BrandBlue else InputBorder
                                                    ),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "BTech • ${semItem.shortTitle}",
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = TextPrimary
                                                            )
                                                            StageStatusChip(semItem.status)
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            CalendarDateField(
                                                                label = "Start Date",
                                                                valueIso = semItem.startDate,
                                                                onDateSelected = { picked ->
                                                                    eduForms[idx] = eduForms[idx].copy(startDate = picked)
                                                                    errorMsg = null
                                                                },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (semItem.status == EducationStageStatus.COMPLETED) {
                                                                CalendarDateField(
                                                                    label = "End Date",
                                                                    valueIso = semItem.endDate,
                                                                    onDateSelected = { picked ->
                                                                        eduForms[idx] = eduForms[idx].copy(endDate = picked)
                                                                        errorMsg = null
                                                                    },
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                        }
                                                        if (semItem.status == EducationStageStatus.COMPLETED) {
                                                            StudentInputField(
                                                                value = semItem.marks,
                                                                onValueChange = { eduForms[idx] = eduForms[idx].copy(marks = it) },
                                                                placeholder = "${semItem.shortTitle} SGPA / % (e.g. 8.7 SGPA)"
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                        val upcomingSems = btechIndices
                                            .map { eduForms[it] }
                                            .filter { it.status == EducationStageStatus.UPCOMING }
                                        if (upcomingSems.isNotEmpty()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = BrandBlueDark, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "${upcomingSems.joinToString(", ") { it.shortTitle }} saved as Upcoming in your 8-Semester roadmap.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = BrandBlueDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. Degree card if selected
                            val degreeIdx = eduForms.indexOfFirst { it.group == "Degree" }
                            if (degreeIdx >= 0) {
                                val item = eduForms[degreeIdx]
                                StandaloneEduStageCard(
                                    title = "Degree",
                                    status = item.status,
                                    institution = item.institution,
                                    place = item.place,
                                    startDate = item.startDate,
                                    endDate = item.endDate,
                                    marks = item.marks,
                                    instPlaceholder = "Degree College / University Name",
                                    onInstitutionChange = { eduForms[degreeIdx] = item.copy(institution = it); errorMsg = null },
                                    onPlaceChange = { eduForms[degreeIdx] = item.copy(place = it); errorMsg = null },
                                    onStartDateChange = { eduForms[degreeIdx] = item.copy(startDate = it); errorMsg = null },
                                    onEndDateChange = { eduForms[degreeIdx] = item.copy(endDate = it); errorMsg = null },
                                    onMarksChange = { eduForms[degreeIdx] = item.copy(marks = it) }
                                )
                            }
                        }

                        4 -> {
                            Text("Parent Details", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("Required for academic emergency & guardian profile records.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            StudentInputField(
                                value = draft.fatherName,
                                onValueChange = { authViewModel.updateRegDraft(draft.copy(fatherName = it)) },
                                placeholder = "Father's Full Name"
                            )
                            StudentInputField(
                                value = draft.motherName,
                                onValueChange = { authViewModel.updateRegDraft(draft.copy(motherName = it)) },
                                placeholder = "Mother's Full Name"
                            )
                            StudentInputField(
                                value = draft.parentPhone,
                                onValueChange = { authViewModel.updateRegDraft(draft.copy(parentPhone = it)) },
                                placeholder = "Parent Phone Number",
                                keyboardType = KeyboardType.Phone
                            )
                        }

                        5 -> {
                            Text("Personal Details", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            StudentInputField(
                                value = draft.fullName,
                                onValueChange = { authViewModel.updateRegDraft(draft.copy(fullName = it)) },
                                placeholder = "Full Name"
                            )
                            CalendarDateField(
                                label = "Date of Birth",
                                valueIso = draft.dob,
                                placeholder = "Tap to choose DOB from calendar",
                                defaultCalendarDate = SimpleDate(2006, 1, 1),
                                onDateSelected = { picked ->
                                    authViewModel.updateRegDraft(draft.copy(dob = picked))
                                    errorMsg = null
                                },
                                modifier = Modifier.testTag("reg_dob_calendar")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Male", "Female", "Other").forEach { g ->
                                    FilterChip(
                                        selected = draft.gender == g,
                                        onClick = { authViewModel.updateRegDraft(draft.copy(gender = g)) },
                                        label = { Text(g) }
                                    )
                                }
                            }
                            StudentInputField(
                                value = draft.address,
                                onValueChange = { authViewModel.updateRegDraft(draft.copy(address = it)) },
                                placeholder = "Full Address",
                                singleLine = false
                            )
                            StudentInputField(
                                value = draft.appPin,
                                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) authViewModel.updateRegDraft(draft.copy(appPin = it)) },
                                placeholder = "4-digit Vault PIN (for ID lock)",
                                keyboardType = KeyboardType.NumberPassword
                            )
                        }

                        6 -> {
                            Text("Your Permanent Student Code", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("This unique 7-digit ID is linked to your QR code and never changes.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                            Spacer(Modifier.height(8.dp))

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = BrandBlueSoft,
                                border = BorderStroke(2.dp, BrandBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = StudentCodeGenerator.formatCode(draft.generatedCode),
                                        fontFamily = JetBrainsMono,
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandBlueDark,
                                        modifier = Modifier.testTag("generated_student_code")
                                    )
                                    Surface(color = SuccessBg, shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            text = "Unique • Non-Sequential • Permanent",
                                            color = SuccessGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Use ${StudentCodeGenerator.formatCode(draft.generatedCode)} or ${draft.phone} to log in anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        7 -> {
                            Text("Create a Strong Password", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text(
                                "Protect your Educode account with a strong password.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            StrongPasswordGuidance(password = password)
                            StrongPasswordInput(
                                value = password,
                                onValueChange = { password = it; errorMsg = null },
                                placeholder = "Enter strong password",
                                showPassword = showPassword,
                                onToggleShow = { showPassword = !showPassword },
                                modifier = Modifier.testTag("reg_password_input")
                            )
                            StrongPasswordInput(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it; errorMsg = null },
                                placeholder = "Confirm password",
                                showPassword = showPassword,
                                onToggleShow = { showPassword = !showPassword },
                                modifier = Modifier.testTag("reg_confirm_password_input")
                            )
                        }
                    }
                }

                // Bottom Continue Button
                Surface(shadowElevation = 4.dp, color = Color.White) {
                    Button(
                        onClick = {
                            errorMsg = null
                            when (step) {
                                1 -> {
                                    if (draft.phone.filter(Char::isDigit).length < 10 || !draft.email.contains("@")) {
                                        errorMsg = "Enter a valid 10-digit phone number and email."
                                    } else if (!draft.otpVerified && !isGoogleSignedIn) {
                                        errorMsg = "Please send and verify the Firebase OTP first."
                                    } else {
                                        authViewModel.updateRegStep(if (draft.role == UserRole.TEACHER) 5 else 2)
                                    }
                                }
                                2 -> {
                                    if (draft.currentLevel == "School" && draft.schoolClass.isBlank()) {
                                        errorMsg = "Please select which Class (Class 1 – Class 10) you are currently studying in."
                                    } else {
                                        rebuildEduForms(draft.currentLevel, draft.schoolClass, draft.interYear, draft.btechSemester)
                                        authViewModel.updateRegStep(3)
                                    }
                                }
                                3 -> {
                                    val syncedForms = eduForms.map { item ->
                                        when (item.group) {
                                            "Inter" -> item.copy(
                                                institution = interInstitution.ifBlank { item.institution },
                                                place = interPlace.ifBlank { item.place }
                                            )
                                            "BTech" -> item.copy(
                                                institution = btechInstitution.ifBlank { item.institution },
                                                place = btechPlace.ifBlank { item.place }
                                            )
                                            else -> item
                                        }
                                    }
                                    if (syncedForms.any { it.institution.isBlank() || it.place.isBlank() }) {
                                        errorMsg = "Please enter institution name and city/place for each education stage."
                                    } else if (syncedForms.any { it.startDate.isBlank() }) {
                                        errorMsg = "Please pick a start date from the calendar for each stage."
                                    } else {
                                        val mapped = syncedForms.map { item ->
                                            val isOngoing = item.status == EducationStageStatus.ONGOING
                                            val isUpcoming = item.status == EducationStageStatus.UPCOMING
                                            EducationEntity(
                                                id = "edu_${UUID.randomUUID().toString().take(8)}",
                                                userId = "",
                                                level = item.level,
                                                institutionName = item.institution.trim(),
                                                place = item.place.trim(),
                                                startDate = if (isUpcoming) EducationCatalog.START_DATE_UPCOMING else item.startDate.trim(),
                                                endDate = when {
                                                    isOngoing -> EducationCatalog.END_DATE_ONGOING
                                                    isUpcoming -> EducationCatalog.END_DATE_UPCOMING
                                                    else -> item.endDate.trim()
                                                },
                                                approxEndDate = if (isOngoing) SimpleDate.today().plusDays(150).toIso() else "",
                                                isOngoing = isOngoing,
                                                marksPercentage = if (item.status == EducationStageStatus.COMPLETED) item.marks.trim() else ""
                                            )
                                        }
                                        authViewModel.updateRegDraft(draft.copy(educations = mapped))
                                        authViewModel.updateRegStep(4)
                                    }
                                }
                                4 -> {
                                    if (draft.fatherName.isBlank() || draft.motherName.isBlank() || draft.parentPhone.length < 10) {
                                        errorMsg = "Please fill father name, mother name, and valid parent phone."
                                    } else {
                                        authViewModel.updateRegStep(5)
                                    }
                                }
                                5 -> {
                                    if (draft.fullName.isBlank() || draft.dob.isBlank() || draft.address.isBlank() || draft.appPin.length != 4) {
                                        errorMsg = "Please fill full name, DOB, address, and a 4-digit PIN."
                                    } else {
                                        authViewModel.updateRegStep(6)
                                    }
                                }
                                6 -> authViewModel.updateRegStep(7)
                                7 -> {
                                    val pwError = PasswordValidator.evaluate(password).validationError()
                                    when {
                                        pwError != null -> errorMsg = pwError
                                        password != confirmPassword -> errorMsg = "Passwords do not match."
                                        else -> {
                                            authViewModel.completeRegistration(
                                                draft = draft,
                                                password = password,
                                                isOnline = isOnline,
                                                onError = { errorMsg = it },
                                                onSuccess = {}
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .height(54.dp)
                            .testTag("reg_next_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                    ) {
                        Text(
                            text = if (step == 7) "Finish & Go Home" else "Continue",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageStatusChip(
    status: EducationStageStatus,
    customText: String? = null
) {
    val (bg, border, fg, label) = when (status) {
        EducationStageStatus.ONGOING -> Quad(BrandBlueSoft, BrandBlueBorder, BrandBlue, customText ?: "Ongoing")
        EducationStageStatus.COMPLETED -> Quad(SuccessBg, SuccessGreen.copy(alpha = 0.3f), SuccessGreen, customText ?: "Completed")
        EducationStageStatus.UPCOMING -> Quad(InputFill, InputBorder, TextSecondary, customText ?: "Upcoming")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun StandaloneEduStageCard(
    title: String,
    status: EducationStageStatus,
    institution: String,
    place: String,
    startDate: String,
    endDate: String,
    marks: String,
    instPlaceholder: String,
    onInstitutionChange: (String) -> Unit,
    onPlaceChange: (String) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onMarksChange: (String) -> Unit
) {
    val isOngoing = status == EducationStageStatus.ONGOING
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isOngoing) BrandBlueSoft.copy(alpha = 0.45f) else InputFill,
        border = BorderStroke(1.dp, if (isOngoing) BrandBlueBorder else InputBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isOngoing) BrandBlueDark else TextPrimary
                )
                StageStatusChip(status)
            }
            StudentInputField(
                value = institution,
                onValueChange = onInstitutionChange,
                placeholder = instPlaceholder
            )
            StudentInputField(
                value = place,
                onValueChange = onPlaceChange,
                placeholder = "City / Place"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalendarDateField(
                    label = "Start Date",
                    valueIso = startDate,
                    onDateSelected = onStartDateChange,
                    modifier = Modifier.weight(1f)
                )
                if (!isOngoing) {
                    CalendarDateField(
                        label = "End Date",
                        valueIso = endDate,
                        onDateSelected = onEndDateChange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (!isOngoing) {
                StudentInputField(
                    value = marks,
                    onValueChange = onMarksChange,
                    placeholder = "Marks / Percentage (e.g. 92.5%)"
                )
            }
        }
    }
}
