package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.HighlightEntity
import com.example.data.model.PdfFileEntity
import com.example.data.model.PdfPermission
import com.example.ui.StudentViewModel
import com.example.ui.components.StudentInputField
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InputBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.util.LocalFileAndPdfManager
import com.example.util.StudentCodeGenerator

data class ViewerPayload(
    val id: String,
    val title: String,
    val filePath: String,
    val mimeType: String,
    val studentCode: String,
    val viewOnly: Boolean,
    val classroomPdf: PdfFileEntity? = null,
    val expiresAtMillis: Long? = null
)

@Composable
fun InAppPdfViewerScreen(
    payload: ViewerPayload,
    viewModel: StudentViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val pdf = payload.classroomPdf
    val isPdf = payload.mimeType.contains("pdf")

    val totalPages = remember(payload.filePath) {
        if (isPdf) LocalFileAndPdfManager.getPdfPageCount(payload.filePath) else 1
    }
    var currentPage by remember(payload.id) {
        mutableIntStateOf((pdf?.lastOpenedPage ?: 0).coerceIn(0, (totalPages - 1).coerceAtLeast(0)))
    }
    var bookmarks by remember(payload.id) {
        val set = pdf?.bookmarkedPagesCsv
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet() ?: emptySet()
        mutableStateOf(set)
    }

    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var nightMode by remember { mutableStateOf(false) }
    var highlightMode by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showGoToPageDialog by remember { mutableStateOf(false) }
    var showHighlightsListDialog by remember { mutableStateOf(false) }
    var pendingHighlightNormY by remember { mutableStateOf<Float?>(null) }

    val highlights by if (pdf != null) {
        viewModel.repo.observeHighlightsForPdf(pdf.id).collectAsStateWithLifecycle(emptyList())
    } else {
        remember { mutableStateOf(emptyList<HighlightEntity>()) }
    }

    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(payload.filePath, currentPage) {
        if (isPdf) {
            pageBitmap = LocalFileAndPdfManager.renderPdfPageBitmap(payload.filePath, currentPage, targetWidthPx = 1080)
        }
        zoom = 1f; offsetX = 0f; offsetY = 0f
    }

    // Persist last opened page & bookmarks
    DisposableEffect(payload.id, currentPage, bookmarks) {
        onDispose {
            if (pdf != null) {
                viewModel.updatePdfPageState(pdf.id, currentPage, bookmarks)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(payload.mimeType)
    ) { destUri ->
        if (destUri != null) {
            LocalFileAndPdfManager.exportFileToUri(context, payload.filePath, destUri)
        }
    }

    // Night mode invert matrix
    val nightFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 240f,
                    0f, -1f, 0f, 0f, 240f,
                    0f, 0f, -1f, 0f, 245f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val searchMatchingPages = remember(searchQuery, pdf?.searchableText) {
        if (searchQuery.isBlank() || pdf == null) emptyList()
        else {
            val pages = pdf.searchableText.split("\u000C")
            pages.mapIndexedNotNull { idx, text ->
                if (text.contains(searchQuery, ignoreCase = true)) idx else null
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val watermarkLabel = StudentCodeGenerator.formatCode(payload.studentCode)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightMode) Color(0xFF0F172A) else Color(0xFFF1F5F9))
            .safeDrawingPadding()
            .testTag("in_app_pdf_viewer")
    ) {
        // Top Viewer Header
        Surface(color = if (nightMode) Color(0xFF1E293B) else Color.White, shadowElevation = 3.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = if (nightMode) Color.White else TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = payload.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (nightMode) Color.White else TextPrimary,
                            maxLines = 1
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isPdf) {
                                Text(
                                    text = "Page ${currentPage + 1} / $totalPages",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    color = BrandBlue,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showGoToPageDialog = true }
                                        .padding(vertical = 2.dp)
                                )
                            }
                            if (payload.viewOnly) {
                                Text("• VIEW ONLY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WarningAmber)
                            }
                        }
                    }

                    if (pdf != null) {
                        IconButton(onClick = { showSearchBar = !showSearchBar }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search inside PDF", tint = if (nightMode) Color.White else TextPrimary)
                        }
                        val isBookmarked = currentPage in bookmarks
                        IconButton(onClick = {
                            bookmarks = if (isBookmarked) bookmarks - currentPage else bookmarks + currentPage
                            viewModel.updatePdfPageState(pdf.id, currentPage, bookmarks)
                        }) {
                            Icon(
                                if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark page",
                                tint = if (isBookmarked) WarningAmber else if (nightMode) Color.White else TextPrimary
                            )
                        }
                    }

                    IconButton(onClick = { nightMode = !nightMode }) {
                        Icon(
                            if (nightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle night mode",
                            tint = if (nightMode) Color(0xFFFDE047) else TextPrimary
                        )
                    }
                }

                if (showSearchBar && pdf != null) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        StudentInputField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search word inside PDF..."
                        )
                        if (searchQuery.isNotBlank()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                if (searchMatchingPages.isEmpty()) {
                                    item { Text("No matches found", fontSize = 12.sp, color = ErrorRed) }
                                } else {
                                    items(searchMatchingPages) { p ->
                                        FilterChip(
                                            selected = p == currentPage,
                                            onClick = { currentPage = p },
                                            label = { Text("Match: Page ${p + 1}", fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Interactive Page Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val newZoom = (zoom * gestureZoom).coerceIn(1f, 3f)
                        zoom = newZoom
                        if (newZoom > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f; offsetY = 0f
                        }
                    }
                }
                .pointerInput(highlightMode, currentPage) {
                    if (highlightMode && pdf != null) {
                        detectTapGestures { tapOffset ->
                            val normY = (tapOffset.y / size.height.toFloat()).coerceIn(0.08f, 0.9f)
                            pendingHighlightNormY = normY
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoom,
                        scaleY = zoom,
                        translationX = offsetX,
                        translationY = offsetY
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isPdf) {
                    if (pageBitmap != null) {
                        Image(
                            bitmap = pageBitmap!!.asImageBitmap(),
                            contentDescription = "PDF page ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            colorFilter = if (nightMode) nightFilter else null,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("Rendering page...", color = TextSecondary)
                    }
                } else {
                    AsyncImage(
                        model = payload.filePath,
                        contentDescription = payload.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Render page highlights overlay
                val pageHighlights = highlights.filter { it.pageNumber == currentPage }
                if (pageHighlights.isNotEmpty()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        pageHighlights.forEach { hl ->
                            val topY = size.height * hl.normY
                            drawRect(
                                color = Color(hl.colorHex).copy(alpha = 0.35f),
                                topLeft = Offset(size.width * 0.08f, topY - 18f),
                                size = androidx.compose.ui.geometry.Size(size.width * 0.84f, 44f)
                            )
                        }
                    }
                }

                // Student Code Watermark when VIEW_ONLY
                if (payload.viewOnly) {
                    WatermarkOverlay(text = watermarkLabel, textMeasurer = textMeasurer)
                }
            }

            if (highlightMode) {
                Surface(
                    color = BrandBlue,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = "Tap anywhere on the page to highlight & add note",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Bottom PDF Controls Bar
        Surface(color = if (nightMode) Color(0xFF1E293B) else Color.White, shadowElevation = 6.dp) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Page Navigation
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = currentPage > 0,
                            onClick = { currentPage-- }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous page")
                        }
                        Text(
                            text = "${currentPage + 1}/$totalPages",
                            fontFamily = JetBrainsMono,
                            fontSize = 12.sp,
                            color = if (nightMode) Color.White else TextPrimary,
                            modifier = Modifier.clickable { showGoToPageDialog = true }
                        )
                        IconButton(
                            enabled = currentPage < totalPages - 1,
                            onClick = { currentPage++ }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next page")
                        }
                    }

                    // Zoom Controls
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f); if (zoom == 1f) { offsetX = 0f; offsetY = 0f } }) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                        }
                        Text("${(zoom * 100).toInt()}%", fontSize = 11.sp, color = TextSecondary)
                        IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(3f) }) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                        }
                    }

                    // Highlights & Download/Share (hidden if View Only!)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (pdf != null) {
                            IconButton(onClick = { highlightMode = !highlightMode }) {
                                Icon(
                                    Icons.Rounded.BorderColor,
                                    contentDescription = "Highlight mode",
                                    tint = if (highlightMode) BrandBlue else if (nightMode) Color.White else TextPrimary
                                )
                            }
                            IconButton(onClick = { showHighlightsListDialog = true }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    contentDescription = "All highlights",
                                    tint = if (nightMode) Color.White else TextPrimary
                                )
                            }
                        }
                        if (!payload.viewOnly) {
                            IconButton(onClick = {
                                val ext = if (isPdf) "pdf" else "jpg"
                                exportLauncher.launch("${payload.title.replace(" ", "_")}.$ext")
                            }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Download", tint = BrandBlue)
                            }
                            IconButton(onClick = {
                                LocalFileAndPdfManager.shareFile(context, payload.filePath, payload.mimeType, payload.title)
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = BrandBlue)
                            }
                        }
                    }
                }

                // Bookmarked pages quick chips
                if (bookmarks.isNotEmpty() && pdf != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(bookmarks.sorted()) { bm ->
                            FilterChip(
                                selected = bm == currentPage,
                                onClick = { currentPage = bm },
                                label = { Text("Bookmark p.${bm + 1}", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGoToPageDialog) {
        var pageInput by remember { mutableStateOf((currentPage + 1).toString()) }
        AlertDialog(
            onDismissRequest = { showGoToPageDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Go to Page (1 - $totalPages)") },
            text = { StudentInputField(pageInput, { pageInput = it }, "Page number") },
            confirmButton = {
                Button(
                    onClick = {
                        val p = pageInput.toIntOrNull()
                        if (p != null && p in 1..totalPages) currentPage = p - 1
                        showGoToPageDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { showGoToPageDialog = false }) { Text("Cancel") } }
        )
    }

    if (pendingHighlightNormY != null && pdf != null) {
        var snippet by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var colorHex by remember { mutableStateOf(0xFFFDE047L) }
        AlertDialog(
            onDismissRequest = { pendingHighlightNormY = null; highlightMode = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Highlight & Note (Page ${currentPage + 1})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(0xFFFDE047L, 0xFF86EFACL, 0xFF93C5FDL, 0xFFF9A8D4L).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .clickable { colorHex = c }
                            )
                        }
                    }
                    StudentInputField(snippet, { snippet = it }, "Highlighted heading / phrase")
                    StudentInputField(note, { note = it }, "Revision note", singleLine = false)
                }
            },
            confirmButton = {
                Button(
                    enabled = snippet.isNotBlank() || note.isNotBlank(),
                    onClick = {
                        viewModel.addHighlight(
                            pdfId = pdf.id,
                            page = currentPage,
                            snippet = snippet.ifBlank { "Page ${currentPage + 1} highlight" },
                            note = note,
                            colorHex = colorHex,
                            normY = pendingHighlightNormY ?: 0.5f
                        )
                        pendingHighlightNormY = null
                        highlightMode = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("Save Highlight") }
            },
            dismissButton = {
                TextButton(onClick = { pendingHighlightNormY = null; highlightMode = false }) { Text("Cancel") }
            }
        )
    }

    if (showHighlightsListDialog) {
        AlertDialog(
            onDismissRequest = { showHighlightsListDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Revision Highlights (${highlights.size})") },
            text = {
                if (highlights.isEmpty()) {
                    Text("No highlights yet. Tap the highlighter icon and tap on any page to add a revision note.", color = TextSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(highlights, key = { it.id }) { hl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(hl.colorHex).copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, InputBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        currentPage = hl.pageNumber.coerceIn(0, totalPages - 1)
                                        showHighlightsListDialog = false
                                    }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Page ${hl.pageNumber + 1}: ${hl.snippet}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                        if (hl.note.isNotBlank()) {
                                            Text(hl.note, fontSize = 12.sp, color = TextSecondary)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteHighlight(hl.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete highlight", tint = ErrorRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHighlightsListDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun WatermarkOverlay(text: String, textMeasurer: TextMeasurer) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val style = TextStyle(
            color = Color(0x282563EB),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
        val measured = textMeasurer.measure(text, style)
        rotate(-30f) {
            var y = -size.height * 0.2f
            while (y < size.height * 1.2f) {
                var x = -size.width * 0.2f
                while (x < size.width * 1.2f) {
                    drawText(measured, topLeft = Offset(x, y))
                    x += measured.size.width + 90f
                }
                y += measured.size.height + 110f
            }
        }
    }
}
