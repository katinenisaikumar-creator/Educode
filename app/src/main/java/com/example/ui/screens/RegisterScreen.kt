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
import androidx.compose.material3.OutlinedButton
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
import com.example.util.OtpVerificationMode
import com.example.util.SimpleDate
import com.example.util.StudentCodeGenerator
import java.util.UUID

private data class EduFormState(
    val level: String,
    var institution: String = "",
    var place: String = "",
    var startDate: String = "2024-06-01",
    var endDate: String = "2026-04-30",
    var isOngoing: Boolean = false,
    var marks: String = ""
)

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

    // Step 3: Dynamic Education History Forms
    val eduForms = remember { mutableStateListOf<EduFormState>() }

    // Step 7: Password
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    fun rebuildEduForms(level: String) {
        val levels = when (level) {
            "School" -> listOf("School")
            "Inter" -> listOf("School", "Inter")
            "Degree" -> listOf("School", "Inter", "Degree")
            else -> listOf("School", "Inter", "BTech")
        }
        val previousByLevel = eduForms.associateBy { it.level }
        eduForms.clear()
        levels.forEachIndexed { index, lvl ->
            val ongoing = index == levels.lastIndex
            val prev = previousByLevel[lvl]
            val defaultStart = when (lvl) {
                "School" -> if (ongoing) SimpleDate.today().plusDays(-10).toIso() else "2010-06-01"
                "Inter" -> if (ongoing) SimpleDate.today().plusDays(-10).toIso() else "2020-06-01"
                else -> SimpleDate.today().plusDays(-10).toIso()
            }
            val defaultEnd = when {
                ongoing -> "Ongoing"
                lvl == "School" -> "2020-04-30"
                else -> "2022-05-01"
            }
            eduForms.add(
                EduFormState(
                    level = lvl,
                    institution = prev?.institution ?: "",
                    place = prev?.place ?: "",
                    startDate = prev?.startDate?.takeIf { it.isNotBlank() } ?: defaultStart,
                    endDate = if (ongoing) "Ongoing" else prev?.endDate?.takeIf { it != "Ongoing" && it.isNotBlank() } ?: defaultEnd,
                    isOngoing = ongoing,
                    marks = if (ongoing) "" else prev?.marks ?: ""
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        rebuildEduForms(draft.currentLevel)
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
                                else "Verify your phone number using Firebase SMS OTP.",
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
                                "Select your current stage. Previous stages will automatically be marked Completed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            val options = listOf(
                                "School" to "Primary / High School (Classes 1st – 10th)",
                                "Inter" to "Intermediate / 11th & 12th",
                                "BTech" to "Bachelor of Technology (B.Tech)",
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
                                                rebuildEduForms(lvl)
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

                                    // Only ask Class when user is currently studying in School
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
                                                @OptIn(ExperimentalLayoutApi::class)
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
                                }
                            }
                        }

                        3 -> {
                            Text("Education History", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text(
                                "Only ${if (draft.currentLevel == "School" && draft.schoolClass.isNotBlank()) "School (${draft.schoolClass})" else draft.currentLevel} is Ongoing; earlier stages are Completed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            eduForms.forEachIndexed { idx, item ->
                                val isCurrentStage = idx == eduForms.lastIndex
                                val cardTitle = if (item.level == "School" && draft.currentLevel == "School" && draft.schoolClass.isNotBlank()) {
                                    "School • ${draft.schoolClass}"
                                } else if (item.level == "School") {
                                    "School (10th / Secondary)"
                                } else {
                                    item.level
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isCurrentStage) BrandBlueSoft.copy(alpha = 0.45f) else InputFill,
                                    border = BorderStroke(1.dp, if (isCurrentStage) BrandBlueBorder else InputBorder),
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
                                                text = cardTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isCurrentStage) BrandBlueDark else TextPrimary
                                            )
                                            Surface(
                                                color = if (isCurrentStage) BrandBlueSoft else SuccessBg,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isCurrentStage) BrandBlueBorder else SuccessGreen.copy(alpha = 0.3f)
                                                )
                                            ) {
                                                Text(
                                                    text = if (isCurrentStage) "Ongoing" else "Completed",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isCurrentStage) BrandBlue else SuccessGreen,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        StudentInputField(
                                            value = item.institution,
                                            onValueChange = { eduForms[idx] = eduForms[idx].copy(institution = it) },
                                            placeholder = if (item.level == "School" && draft.currentLevel == "School" && draft.schoolClass.isNotBlank()) {
                                                "School Name (${draft.schoolClass})"
                                            } else {
                                                "${item.level} Institution Name"
                                            }
                                        )
                                        StudentInputField(
                                            value = item.place,
                                            onValueChange = { eduForms[idx] = eduForms[idx].copy(place = it) },
                                            placeholder = "City / Place"
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CalendarDateField(
                                                label = "Start Date",
                                                valueIso = item.startDate,
                                                onDateSelected = { picked ->
                                                    eduForms[idx] = eduForms[idx].copy(startDate = picked)
                                                    errorMsg = null
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!isCurrentStage) {
                                                CalendarDateField(
                                                    label = "End Date",
                                                    valueIso = item.endDate,
                                                    onDateSelected = { picked ->
                                                        eduForms[idx] = eduForms[idx].copy(endDate = picked)
                                                        errorMsg = null
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        if (!isCurrentStage) {
                                            StudentInputField(
                                                value = item.marks,
                                                onValueChange = { eduForms[idx] = eduForms[idx].copy(marks = it) },
                                                placeholder = "Marks / Percentage (e.g. 92.5%)"
                                            )
                                        }
                                    }
                                }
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
                                        rebuildEduForms(draft.currentLevel)
                                        authViewModel.updateRegStep(3)
                                    }
                                }
                                3 -> {
                                    if (eduForms.any { it.institution.isBlank() || it.place.isBlank() }) {
                                        errorMsg = "Please enter institution name and place for each education."
                                    } else if (eduForms.any { it.startDate.isBlank() }) {
                                        errorMsg = "Please pick a start date from the calendar for each education."
                                    } else {
                                        val mapped = eduForms.mapIndexed { idx, it ->
                                            val isCurrentStage = idx == eduForms.lastIndex
                                            val resolvedLevel = if (it.level == "School" && draft.currentLevel == "School" && draft.schoolClass.isNotBlank()) {
                                                "School (${draft.schoolClass})"
                                            } else {
                                                it.level
                                            }
                                            EducationEntity(
                                                id = "edu_${UUID.randomUUID().toString().take(8)}",
                                                userId = "",
                                                level = resolvedLevel,
                                                institutionName = it.institution.trim(),
                                                place = it.place.trim(),
                                                startDate = it.startDate.trim(),
                                                endDate = if (isCurrentStage) "Ongoing" else it.endDate.trim(),
                                                approxEndDate = if (isCurrentStage) SimpleDate.today().plusDays(180).toIso() else "",
                                                isOngoing = isCurrentStage,
                                                marksPercentage = if (isCurrentStage) "" else it.marks.trim()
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
