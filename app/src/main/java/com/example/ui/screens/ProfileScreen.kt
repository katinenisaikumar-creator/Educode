package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.UserEntity
import com.example.ui.StudentViewModel
import com.example.ui.components.OtpVerificationBox
import com.example.ui.components.PasswordValidator
import com.example.ui.components.StrongPasswordGuidance
import com.example.ui.components.StrongPasswordInput
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LocalFileAndPdfManager
import com.example.util.OtpVerificationManager
import com.example.util.OtpVerificationMode
import com.example.util.StudentCodeGenerator
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    user: UserEntity,
    viewModel: StudentViewModel,
    onOpenQr: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEditDetailsDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showOtpContactDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val (path, _) = LocalFileAndPdfManager.copyUriToInternalVault(context, uri, "avatar", "jpg")
                viewModel.updateUserProfile(user.copy(photoUri = path))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BrandBlueBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(BrandBlueSoft)
                                .border(2.dp, BrandBlue, CircleShape)
                                .clickable {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (user.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = user.photoUri,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(user.fullName.take(1).uppercase(), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(BrandBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "Change photo", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }

                        Text(user.fullName, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = BrandBlueSoft, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "ID: ${StudentCodeGenerator.formatCode(user.studentCode)}",
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlue,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenQr,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BrandBlue)
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("My QR", color = BrandBlue, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Student / Teacher Details
            item {
                ProfileSectionCard(if (user.role == "TEACHER") "Faculty Details" else "Student Details") {
                    ProfileInfoRow("Full Name", user.fullName)
                    ProfileInfoRow("Date of Birth", user.dob)
                    ProfileInfoRow("Gender", user.gender)
                    ProfileInfoRow("Address", user.address)
                    if (user.role == "TEACHER") {
                        ProfileInfoRow("Account Role", "Teacher")
                    } else {
                        ProfileInfoRow("Current Stage", user.currentEducationLevel)
                    }
                }
            }

            // Parent Details
            item {
                ProfileSectionCard("Parent Details") {
                    ProfileInfoRow("Father Name", user.fatherName)
                    ProfileInfoRow("Mother Name", user.motherName)
                    ProfileInfoRow("Parent Phone", user.parentPhone)
                }
            }

            // Contact & Account Security
            item {
                ProfileSectionCard("Contact & Security") {
                    ProfileInfoRow("Phone Number", user.phone)
                    ProfileInfoRow("Email Address", user.email)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { showOtpContactDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrandBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Update Phone or Email",
                            color = BrandBlue,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Password", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { showPinDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Vault PIN", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Logout
            item {
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorBg, contentColor = ErrorRed),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Log Out", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Pencil FAB at bottom right to edit details
        FloatingActionButton(
            onClick = { showEditDetailsDialog = true },
            containerColor = BrandBlue,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("edit_profile_fab")
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit student and parent details")
        }
    }

    if (showEditDetailsDialog) {
        var name by remember { mutableStateOf(user.fullName) }
        var dob by remember { mutableStateOf(user.dob) }
        var address by remember { mutableStateOf(user.address) }
        var father by remember { mutableStateOf(user.fatherName) }
        var mother by remember { mutableStateOf(user.motherName) }
        var parentPhone by remember { mutableStateOf(user.parentPhone) }

        AlertDialog(
            onDismissRequest = { showEditDetailsDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Edit Profile Details") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudentInputField(name, { name = it }, "Full Name")
                    StudentInputField(dob, { dob = it }, "Date of Birth (YYYY-MM-DD)")
                    StudentInputField(address, { address = it }, "Address", singleLine = false)
                    StudentInputField(father, { father = it }, "Father's Name")
                    StudentInputField(mother, { mother = it }, "Mother's Name")
                    StudentInputField(parentPhone, { parentPhone = it }, "Parent Phone Number")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateUserProfile(
                            user.copy(
                                fullName = name.trim(),
                                dob = dob.trim(),
                                address = address.trim(),
                                fatherName = father.trim(),
                                motherName = mother.trim(),
                                parentPhone = parentPhone.trim()
                            )
                        )
                        showEditDetailsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Save Changes") }
            },
            dismissButton = { TextButton(onClick = { showEditDetailsDialog = false }) { Text("Cancel") } }
        )
    }

    if (showChangePasswordDialog) {
        var currentPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        var confirmPw by remember { mutableStateOf("") }
        var showPasswords by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Change Password") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StrongPasswordGuidance(password = newPw)
                    StrongPasswordInput(
                        value = currentPw,
                        onValueChange = { currentPw = it; err = null },
                        placeholder = "Current password",
                        showPassword = showPasswords,
                        onToggleShow = { showPasswords = !showPasswords }
                    )
                    StrongPasswordInput(
                        value = newPw,
                        onValueChange = { newPw = it; err = null },
                        placeholder = "New strong password",
                        showPassword = showPasswords,
                        onToggleShow = { showPasswords = !showPasswords }
                    )
                    StrongPasswordInput(
                        value = confirmPw,
                        onValueChange = { confirmPw = it; err = null },
                        placeholder = "Confirm new password",
                        showPassword = showPasswords,
                        onToggleShow = { showPasswords = !showPasswords }
                    )
                    if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pwError = PasswordValidator.evaluate(newPw).validationError()
                        when {
                            currentPw != user.password -> err = "Current password is incorrect."
                            pwError != null -> err = pwError
                            newPw != confirmPw -> err = "Passwords do not match."
                            else -> {
                                viewModel.updateUserProfile(user.copy(password = newPw))
                                showChangePasswordDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Update Password") }
            },
            dismissButton = { TextButton(onClick = { showChangePasswordDialog = false }) { Text("Cancel") } }
        )
    }

    if (showOtpContactDialog) {
        var newPhone by remember { mutableStateOf(user.phone) }
        var newEmail by remember { mutableStateOf(user.email) }
        var otpVerified by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showOtpContactDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Update Phone or Email") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudentInputField(newPhone, { newPhone = it; otpVerified = false; err = null }, "New Phone Number")
                    StudentInputField(newEmail, { newEmail = it; otpVerified = false; err = null }, "New Email Address")
                    OtpVerificationBox(
                        flowKey = "profile_contact_${user.id}_${newPhone.filter(Char::isDigit)}",
                        recipient = newPhone,
                        isVerified = otpVerified,
                        mode = OtpVerificationMode.LINK_OR_UPDATE_PHONE,
                        onBeforeSendValidate = {
                            if (OtpVerificationManager.formatE164Phone(newPhone) == null || !newEmail.contains("@")) {
                                "Enter a valid phone number (e.g. +919876543210) and email."
                            } else null
                        },
                        onVerified = {
                            otpVerified = true
                            err = null
                        },
                        onError = { err = it }
                    )
                    if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    enabled = otpVerified,
                    onClick = {
                        viewModel.updateUserProfile(user.copy(phone = newPhone.trim(), email = newEmail.trim()))
                        showOtpContactDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Save Verified Contact") }
            },
            dismissButton = { TextButton(onClick = { showOtpContactDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf(user.appPin) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Update 4-Digit Vault PIN") },
            text = {
                StudentInputField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    placeholder = "Enter 4-digit PIN"
                )
            },
            confirmButton = {
                Button(
                    enabled = newPin.length == 4,
                    onClick = {
                        viewModel.updateUserProfile(user.copy(appPin = newPin))
                        showPinDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileSectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, InputBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = BrandBlue)
            content()
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(0.40f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value.ifBlank { "-" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.60f)
        )
    }
}
