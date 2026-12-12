package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PersonalDocumentEntity
import com.example.data.model.UserEntity
import com.example.ui.StudentViewModel
import com.example.ui.components.CalendarDateField
import com.example.ui.components.OwnerVerificationDialog
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBorder
import com.example.ui.theme.OuterBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LocalFileAndPdfManager
import com.example.util.SimpleDate

private enum class SensitiveAction { VIEW, DOWNLOAD, SHARE }

@Composable
fun PersonalVaultScreen(
    user: UserEntity?,
    personalDocs: List<PersonalDocumentEntity>,
    viewModel: StudentViewModel,
    onViewDocument: (PersonalDocumentEntity) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDocAction by remember { mutableStateOf<Pair<PersonalDocumentEntity, SensitiveAction>?>(null) }
    var docToExport by remember { mutableStateOf<PersonalDocumentEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val doc = docToExport
        if (uri != null && doc != null) {
            LocalFileAndPdfManager.exportFileToUri(context, doc.filePath, uri)
        }
        docToExport = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OuterBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BrandBlueSoft,
                border = BorderStroke(1.dp, BrandBlueBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sensitive Personal Vault", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Aadhaar, PAN, Caste & Income records stay private. Protected by Fingerprint/PIN and never shown via QR.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Personal Documents (${personalDocs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_personal_doc_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Doc", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }
        }

        items(personalDocs, key = { it.id }) { doc ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, InputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = BrandBlueSoft, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = BrandBlue, modifier = Modifier.padding(10.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${doc.category} • ${doc.docNumberMasked}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Icon(Icons.Rounded.Lock, contentDescription = "Protected", tint = BrandBlue, modifier = Modifier.size(18.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { pendingDocAction = doc to SensitiveAction.VIEW },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("View", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { pendingDocAction = doc to SensitiveAction.DOWNLOAD },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { pendingDocAction = doc to SensitiveAction.SHARE },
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

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Owner Fingerprint / App PIN Gate before viewing, downloading, or sharing sensitive docs
    val activePair = pendingDocAction
    if (activePair != null) {
        val (doc, action) = activePair
        OwnerVerificationDialog(
            title = "Unlock ${doc.category}",
            subtitle = "Confirm with Fingerprint or App PIN to ${action.name.lowercase()} ${doc.title}.",
            expectedPin = user?.appPin ?: "1234",
            onDismiss = { pendingDocAction = null },
            onVerified = {
                pendingDocAction = null
                when (action) {
                    SensitiveAction.VIEW -> onViewDocument(doc)
                    SensitiveAction.DOWNLOAD -> {
                        docToExport = doc
                        val ext = if (doc.mimeType.contains("pdf")) "pdf" else "jpg"
                        exportLauncher.launch("${doc.title.replace(" ", "_")}.$ext")
                    }
                    SensitiveAction.SHARE -> {
                        LocalFileAndPdfManager.shareFile(context, doc.filePath, doc.mimeType, doc.title)
                    }
                }
            }
        )
    }

    if (showAddDialog) {
        UploadPersonalDocDialog(
            onDismiss = { showAddDialog = false },
            onUpload = { cat, title, masked, date, uri, isPdf ->
                viewModel.uploadPersonalDoc(cat, title, masked, date, uri, isPdf)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UploadPersonalDocDialog(
    onDismiss: () -> Unit,
    onUpload: (cat: String, title: String, masked: String, date: String, uri: Uri, isPdf: Boolean) -> Unit
) {
    var category by remember { mutableStateOf("Aadhaar") }
    var title by remember { mutableStateOf("") }
    var maskedNum by remember { mutableStateOf("") }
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
        title = { Text("Add Personal Document") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Aadhaar", "PAN", "Caste", "Income", "Other").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, fontSize = 11.sp) })
                    }
                }
                StudentInputField(title, { title = it }, "Document Title")
                StudentInputField(maskedNum, { maskedNum = it }, "Masked ID (e.g. XXXX 1234)")
                CalendarDateField(
                    label = "Issue Date",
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
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && pickedUri != null,
                onClick = { pickedUri?.let { onUpload(category, title, maskedNum, date, it, isPdf) } },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) { Text("Save Securely") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
