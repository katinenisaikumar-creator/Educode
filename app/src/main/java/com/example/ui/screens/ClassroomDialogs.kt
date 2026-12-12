package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PdfPermission
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueDark
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.ClassroomPalette
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningBg
import com.example.ui.theme.WarningBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateClassroomDialog(
    existingColorHexes: List<Long>,
    onDismiss: () -> Unit,
    onCreate: (subjectName: String, institutionName: String, themeColorHex: Long) -> Unit
) {
    var subName by remember { mutableStateOf("") }
    var inst by remember { mutableStateOf("CARE Institute of Technology") }
    var selectedColor by remember {
        mutableLongStateOf(ClassroomPalette.pickNextUnused(existingColorHexes))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Create Classroom") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentInputField(subName, { subName = it }, "Subject Name (e.g. Machine Learning)")
                StudentInputField(inst, { inst = it }, "Institution Name")
                Text("Classroom Theme Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClassroomPalette.colors.forEach { swatch ->
                        val isChosen = swatch.primaryHex == selectedColor
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(swatch.primaryHex))
                                .border(
                                    width = if (isChosen) 3.dp else 1.dp,
                                    color = if (isChosen) Color(0xFF0F172A) else Color.White,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = swatch.primaryHex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChosen) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = swatch.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = subName.isNotBlank(),
                onClick = { onCreate(subName, inst, selectedColor) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(selectedColor))
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun JoinClassroomDialog(
    onDismiss: () -> Unit,
    onJoin: (code: String, onError: (String?) -> Unit) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Join Classroom") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter the Class Code shared by your teacher (e.g. CS301A).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                StudentInputField(code, { code = it.uppercase(); err = null }, "Class Code")
                if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                enabled = code.isNotBlank(),
                onClick = { onJoin(code) { message -> err = message } },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) { Text("Join") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadPdfDialog(
    isTeacher: Boolean,
    accentColor: Color,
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentInputField(title, { title = it }, "PDF Title")
                if (isTeacher) {
                    Text("Student Access Permission", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedUri != null) "PDF Selected (Change)" else "Choose PDF File", maxLines = 1)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && pickedUri != null,
                onClick = { pickedUri?.let { onUpload(title, permission, it) } },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) { Text("Upload") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SendClassroomMessageDialog(
    subjectName: String,
    enrolledCount: Int,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSend: (title: String, body: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(8.dp))
                Text("Message $subjectName")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = BrandBlueSoft,
                    border = BorderStroke(1.dp, BrandBlueBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sent only to the $enrolledCount student(s) joined in $subjectName as a phone & app notification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandBlueDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                StudentInputField(title, { title = it }, "Title (e.g. Lab Update)")
                StudentInputField(body, { body = it }, "Write message for your class...", singleLine = false)
            }
        },
        confirmButton = {
            Button(
                enabled = body.isNotBlank(),
                onClick = { onSend(title, body) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) { Text("Send Alert") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SendAnonymousComplaintDialog(
    subjectName: String,
    onDismiss: () -> Unit,
    onSubmit: (title: String, body: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = WarningAmber)
                Spacer(Modifier.width(8.dp))
                Text("Anonymous Complaint")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = WarningBg,
                    border = BorderStroke(1.dp, WarningBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Your name and Student ID are hidden. The teacher of $subjectName only sees \"Anonymous Student\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                StudentInputField(title, { title = it }, "Topic (e.g. Lab Audio / Timing)")
                StudentInputField(body, { body = it }, "Describe your concern...", singleLine = false)
            }
        },
        confirmButton = {
            Button(
                enabled = body.isNotBlank(),
                onClick = { onSubmit(title, body) },
                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
            ) { Text("Send Anonymously") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
