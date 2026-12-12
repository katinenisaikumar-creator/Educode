package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EducationEntity
import com.example.data.model.UserRole
import com.example.ui.RegistrationDraft
import com.example.ui.StudentViewModel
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
    viewModel: StudentViewModel,
    onBackToLogin: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var draft by remember { mutableStateOf(RegistrationDraft()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Step 1: Contact + OTP
    var otpSent by remember { mutableStateOf(false) }
    var demoOtp by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    // Step 3: Dynamic Education History Forms
    val eduForms = remember { mutableStateListOf<EduFormState>() }

    // Step 7: Password
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    fun rebuildEduForms(level: String) {
        eduForms.clear()
        val levels = when (level) {
            "School" -> listOf("School")
            "Inter" -> listOf("School", "Inter")
            "Degree" -> listOf("School", "Inter", "Degree")
            else -> listOf("School", "Inter", "BTech")
        }
        levels.forEachIndexed { index, lvl ->
            val ongoing = index == levels.lastIndex
            eduForms.add(
                EduFormState(
                    level = lvl,
                    startDate = if (ongoing) SimpleDate.today().plusDays(-10).toIso() else "2020-06-01",
                    endDate = if (ongoing) "Ongoing" else "2022-05-01",
                    isOngoing = ongoing
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        rebuildEduForms(draft.currentLevel)
    }

    BackHandler {
        if (step > 1) {
            step = if (draft.role == UserRole.TEACHER && step == 5) 1 else step - 1
            errorMsg = null
        } else {
            onBackToLogin()
        }
    }

    // Generate permanent 7-digit Student Code when entering Step 6
    LaunchedEffect(step) {
        if (step == 6 && draft.generatedCode.isBlank()) {
            val code = viewModel.generateStudentCode()
            draft = draft.copy(generatedCode = code)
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
                            step = if (draft.role == UserRole.TEACHER && step == 5) 1 else step - 1
                            errorMsg = null
                        } else {
                            onBackToLogin()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Create Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Step $step of 7",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        color = BrandBlueSoft,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = draft.role.name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { step / 7f },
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
                            Text("Verify your phone and email with an instant OTP.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UserRole.entries.forEach { role ->
                                    FilterChip(
                                        selected = draft.role == role,
                                        onClick = { draft = draft.copy(role = role) },
                                        label = { Text(if (role == UserRole.STUDENT) "Student" else "Teacher") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            StudentInputField(
                                value = draft.phone,
                                onValueChange = { draft = draft.copy(phone = it); errorMsg = null },
                                placeholder = "Phone Number (e.g. 9876543211)",
                                keyboardType = KeyboardType.Phone,
                                modifier = Modifier.testTag("reg_phone_input")
                            )

                            StudentInputField(
                                value = draft.email,
                                onValueChange = { draft = draft.copy(email = it); errorMsg = null },
                                placeholder = "Email Address",
                                keyboardType = KeyboardType.Email,
                                modifier = Modifier.testTag("reg_email_input")
                            )

                            if (!otpSent) {
                                OutlinedButton(
                                    onClick = {
                                        if (draft.phone.filter(Char::isDigit).length < 10 || !draft.email.contains("@")) {
                                            errorMsg = "Enter a valid 10-digit phone number and email."
                                        } else {
                                            demoOtp = (100000..999999).random().toString()
                                            otpSent = true
                                            errorMsg = null
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reg_send_otp_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BrandBlue)
                                ) {
                                    Text("Send Verification OTP", color = BrandBlue, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Surface(
                                    color = BrandBlueSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BrandBlueBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Demo OTP: $demoOtp (enter below to verify)",
                                        color = BrandBlueDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StudentInputField(
                                        value = otpInput,
                                        onValueChange = { if (it.length <= 6) otpInput = it; errorMsg = null },
                                        placeholder = "6-digit OTP",
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f).testTag("reg_otp_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (otpInput.trim() == demoOtp) {
                                                draft = draft.copy(otpVerified = true)
                                                errorMsg = null
                                            } else {
                                                errorMsg = "OTP mismatch. Enter $demoOtp."
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (draft.otpVerified) SuccessGreen else BrandBlue),
                                        modifier = Modifier.height(54.dp).testTag("reg_verify_otp_button")
                                    ) {
                                        Text(if (draft.otpVerified) "Verified" else "Verify")
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text("Current Education", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("Select your current level. We'll ask your past education history next.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            val options = listOf(
                                "School" to "High School / Secondary (10th)",
                                "Inter" to "Intermediate / 11th & 12th",
                                "BTech" to "Bachelor of Technology (B.Tech)",
                                "Degree" to "Undergraduate Degree (B.Sc / B.Com / B.A)"
                            )
                            options.forEach { (lvl, desc) ->
                                val selected = draft.currentLevel == lvl
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            draft = draft.copy(currentLevel = lvl)
                                            rebuildEduForms(lvl)
                                        },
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
                            }
                        }

                        3 -> {
                            Text("Education History", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("Fill details for your ${eduForms.joinToString(" + ") { it.level }} journey.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                            eduForms.forEachIndexed { idx, item ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = InputFill,
                                    border = BorderStroke(1.dp, InputBorder),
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
                                            Text(item.level, style = MaterialTheme.typography.titleMedium, color = BrandBlue)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Ongoing", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                                Spacer(Modifier.width(6.dp))
                                                Switch(
                                                    checked = item.isOngoing,
                                                    onCheckedChange = { checked ->
                                                        eduForms[idx] = item.copy(
                                                            isOngoing = checked,
                                                            endDate = if (checked) "Ongoing" else "2024-05-01"
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                        StudentInputField(
                                            value = item.institution,
                                            onValueChange = { eduForms[idx] = item.copy(institution = it) },
                                            placeholder = "${item.level} Institution Name"
                                        )
                                        StudentInputField(
                                            value = item.place,
                                            onValueChange = { eduForms[idx] = item.copy(place = it) },
                                            placeholder = "City / Place"
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StudentInputField(
                                                value = item.startDate,
                                                onValueChange = { eduForms[idx] = item.copy(startDate = it) },
                                                placeholder = "Start (YYYY-MM-DD)",
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!item.isOngoing) {
                                                StudentInputField(
                                                    value = item.endDate,
                                                    onValueChange = { eduForms[idx] = item.copy(endDate = it) },
                                                    placeholder = "End (YYYY-MM-DD)",
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        if (!item.isOngoing) {
                                            StudentInputField(
                                                value = item.marks,
                                                onValueChange = { eduForms[idx] = item.copy(marks = it) },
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
                                onValueChange = { draft = draft.copy(fatherName = it) },
                                placeholder = "Father's Full Name"
                            )
                            StudentInputField(
                                value = draft.motherName,
                                onValueChange = { draft = draft.copy(motherName = it) },
                                placeholder = "Mother's Full Name"
                            )
                            StudentInputField(
                                value = draft.parentPhone,
                                onValueChange = { draft = draft.copy(parentPhone = it) },
                                placeholder = "Parent Phone Number",
                                keyboardType = KeyboardType.Phone
                            )
                        }

                        5 -> {
                            Text("Personal Details", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            StudentInputField(
                                value = draft.fullName,
                                onValueChange = { draft = draft.copy(fullName = it) },
                                placeholder = "Full Name"
                            )
                            StudentInputField(
                                value = draft.dob,
                                onValueChange = { draft = draft.copy(dob = it) },
                                placeholder = "Date of Birth (YYYY-MM-DD)"
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Male", "Female", "Other").forEach { g ->
                                    FilterChip(
                                        selected = draft.gender == g,
                                        onClick = { draft = draft.copy(gender = g) },
                                        label = { Text(g) }
                                    )
                                }
                            }
                            StudentInputField(
                                value = draft.address,
                                onValueChange = { draft = draft.copy(address = it) },
                                placeholder = "Full Address",
                                singleLine = false
                            )
                            StudentInputField(
                                value = draft.appPin,
                                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) draft = draft.copy(appPin = it) },
                                placeholder = "4-digit Vault PIN (for Aadhaar/PAN lock)",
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
                            Text("Set Account Password", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("Create a strong password to protect your STUDENT account.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; errorMsg = null },
                                placeholder = { Text("New Password (min 6 chars)") },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle password"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = InputFill,
                                    unfocusedContainerColor = InputFill,
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = InputBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it; errorMsg = null },
                                placeholder = { Text("Confirm Password") },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = InputFill,
                                    unfocusedContainerColor = InputFill,
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = InputBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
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
                                    if (!draft.otpVerified) {
                                        errorMsg = "Please send and verify the OTP first."
                                    } else {
                                        step = if (draft.role == UserRole.TEACHER) 5 else 2
                                    }
                                }
                                2 -> step = 3
                                3 -> {
                                    if (eduForms.any { it.institution.isBlank() || it.place.isBlank() }) {
                                        errorMsg = "Please enter institution name and place for each education."
                                    } else {
                                        val mapped = eduForms.map {
                                            EducationEntity(
                                                id = "edu_${UUID.randomUUID().toString().take(8)}",
                                                userId = "",
                                                level = it.level,
                                                institutionName = it.institution.trim(),
                                                place = it.place.trim(),
                                                startDate = it.startDate.trim(),
                                                endDate = if (it.isOngoing) "Ongoing" else it.endDate.trim(),
                                                approxEndDate = if (it.isOngoing) SimpleDate.today().plusDays(180).toIso() else "",
                                                isOngoing = it.isOngoing,
                                                marksPercentage = if (it.isOngoing) "" else it.marks.trim()
                                            )
                                        }
                                        draft = draft.copy(educations = mapped)
                                        step = 4
                                    }
                                }
                                4 -> {
                                    if (draft.fatherName.isBlank() || draft.motherName.isBlank() || draft.parentPhone.length < 10) {
                                        errorMsg = "Please fill father name, mother name, and valid parent phone."
                                    } else {
                                        step = 5
                                    }
                                }
                                5 -> {
                                    if (draft.fullName.isBlank() || draft.dob.isBlank() || draft.address.isBlank() || draft.appPin.length != 4) {
                                        errorMsg = "Please fill full name, DOB, address, and a 4-digit PIN."
                                    } else {
                                        step = 6
                                    }
                                }
                                6 -> step = 7
                                7 -> {
                                    when {
                                        password.length < 6 -> errorMsg = "Password must be at least 6 characters."
                                        password != confirmPassword -> errorMsg = "Passwords do not match."
                                        else -> {
                                            viewModel.completeRegistration(
                                                draft = draft,
                                                password = password,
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
