package com.example.feature.reader

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.AnnotationEntity
import com.example.core.database.AnnotationType
import com.example.core.database.SignatureEntity
import com.example.core.datastore.PageLayoutMode
import com.example.core.datastore.ScrollDirection
import com.example.core.datastore.UserPreferences
import com.example.core.i18n.LocalNovaStrings
import com.example.core.pdf.AnnotationGeometry
import com.example.core.pdf.FileFormatters
import com.example.core.pdf.NormalizedPoint
import com.example.core.pdf.NormalizedRect
import com.example.core.pdf.SignatureGeometry
import com.example.core.signature.SignatureStore
import com.example.core.ui.shareFile
import com.example.core.ui.sharePdfFile
import com.example.feature.signature.SignaturePadDialog
import com.example.feature.signature.SignaturePickerSheet
import com.example.feature.signature.SignatureThumbnail
import com.example.feature.ai.AiAssistantSheet
import com.example.ui.theme.HighlightMint
import com.example.ui.theme.HighlightRose
import com.example.ui.theme.HighlightSky
import com.example.ui.theme.HighlightViolet
import com.example.ui.theme.HighlightYellow
import com.example.ui.theme.NovaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private data class SignatureDraft(
    val signature: SignatureEntity,
    val rect: NormalizedRect
)

private val InvertColorMatrix = ColorMatrix(
    floatArrayOf(
        -1f, 0f, 0f, 0f, 245f,
        0f, -1f, 0f, 0f, 245f,
        0f, 0f, -1f, 0f, 245f,
        0f, 0f, 0f, 1f, 0f
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    viewModel: ReaderViewModel,
    preferences: UserPreferences,
    openAiInitially: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalNovaStrings.current
    val tokens = NovaTheme.tokens
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val openState by viewModel.openState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val annotations by viewModel.annotations.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val toc by viewModel.toc.collectAsStateWithLifecycle()
    val metadata by viewModel.metadata.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()

    var showChrome by remember { mutableStateOf(true) }
    var nightMode by remember { mutableStateOf(preferences.defaultNightMode) }
    var scrollDirection by remember { mutableStateOf(preferences.scrollDirection) }
    var pageLayout by remember { mutableStateOf(preferences.pageLayoutMode) }
    var readerBrightness by remember { mutableFloatStateOf(1f) }
    var showBrightnessSlider by remember { mutableStateOf(false) }

    var activeAnnotationTool by remember { mutableStateOf<AnnotationType?>(null) }
    var activeColorArgb by remember { mutableLongStateOf(0xFFFFE066L) }
    var pendingTextAnchor by remember { mutableStateOf<Pair<Int, NormalizedPoint>?>(null) }

    var showGoToPageDialog by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showBookmarksTocSheet by remember { mutableStateOf(false) }
    var showMetadataSheet by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(openAiInitially) }
    var showThumbStrip by remember { mutableStateOf(false) }

    val signatures by viewModel.signatures.collectAsStateWithLifecycle()
    val exportedFile by viewModel.exportedFile.collectAsStateWithLifecycle()
    var showSignatureSheet by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var showSignatureExportPrompt by remember { mutableStateOf(false) }
    var signatureDraft by remember { mutableStateOf<SignatureDraft?>(null) }

    val startSignaturePlacement: (SignatureEntity) -> Unit = { signature ->
        val placement = SignatureGeometry.defaultPlacement(
            signatureId = signature.id,
            imageAspect = viewModel.signatureImageAspect(signature)
        )
        signatureDraft = SignatureDraft(signature, placement.rect)
    }

    var currentPage by remember { mutableIntStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    // Keep screen on while reading if enabled
    DisposableEffect(preferences.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (preferences.keepScreenOn) {
            view.keepScreenOn = true
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            view.keepScreenOn = false
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { snackbarHostState.showSnackbar(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightMode) Color(0xFF0A0D18) else Color(0xFF141B30))
    ) {
        when (val state = openState) {
            ReaderOpenUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = tokens.accentBlue)
                        Text(strings.loading, color = Color.White)
                    }
                }
            }

            is ReaderOpenUiState.PasswordRequired -> {
                var pwd by remember { mutableStateOf("") }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        modifier = Modifier.padding(24.dp).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = tokens.warning, modifier = Modifier.size(36.dp))
                            Text(strings.readerPasswordTitle, style = MaterialTheme.typography.titleLarge)
                            Text(strings.readerPasswordBody, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(
                                value = pwd,
                                onValueChange = { pwd = it },
                                label = { Text(strings.readerPasswordHint) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                isError = state.wrongAttempt,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (state.wrongAttempt) {
                                Text(strings.readerWrongPassword, color = tokens.danger, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TextButton(onClick = onBack) { Text(strings.cancel) }
                                Button(onClick = { viewModel.openDocument(pwd) }) { Text(strings.readerUnlock) }
                            }
                        }
                    }
                }
            }

            is ReaderOpenUiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(state.message, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = onBack) { Text(strings.back) }
                    }
                }
            }

            is ReaderOpenUiState.Ready -> {
                val doc = state.document
                val pageCount = state.pageCount
                val listState = rememberLazyListState(initialFirstVisibleItemIndex = doc.lastPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                val pagerState = rememberPagerState(initialPage = doc.lastPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) { pageCount }

                val isVerticalContinuous = scrollDirection == ScrollDirection.VERTICAL && pageLayout == PageLayoutMode.CONTINUOUS

                LaunchedEffect(listState.firstVisibleItemIndex, isVerticalContinuous) {
                    if (isVerticalContinuous) {
                        currentPage = listState.firstVisibleItemIndex
                        viewModel.onPageVisible(currentPage, pageCount)
                    }
                }
                LaunchedEffect(pagerState.currentPage, isVerticalContinuous) {
                    if (!isVerticalContinuous) {
                        currentPage = pagerState.currentPage
                        viewModel.onPageVisible(currentPage, pageCount)
                    }
                }

                val jumpToPage: (Int) -> Unit = { target ->
                    val safe = target.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                    currentPage = safe
                    scope.launch {
                        if (isVerticalContinuous) listState.scrollToItem(safe) else pagerState.scrollToPage(safe)
                    }
                }

                val isBookmarked by remember(bookmarks, currentPage) {
                    derivedStateOf { bookmarks.any { it.pageIndex == currentPage } }
                }

                val annotationsByPage = remember(annotations) {
                    annotations.groupBy { it.pageIndex }
                }

                // Zoom / Pan / Tap Gesture Host
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeAnnotationTool, signatureDraft == null) {
                            if (activeAnnotationTool == null && signatureDraft == null) {
                                detectTapGestures(
                                    onTap = { showChrome = !showChrome },
                                    onDoubleTap = {
                                        if (scale > 1.2f) {
                                            scale = 1f; offsetX = 0f; offsetY = 0f
                                        } else {
                                            scale = 2.25f
                                        }
                                    }
                                )
                            }
                        }
                        .pointerInput(activeAnnotationTool, signatureDraft == null) {
                            if (activeAnnotationTool == null && signatureDraft == null) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                                    scale = newScale
                                    if (newScale > 1.01f) {
                                        offsetX = (offsetX + pan.x).coerceIn(-1200f, 1200f)
                                        offsetY = (offsetY + pan.y).coerceIn(-1400f, 1400f)
                                    } else {
                                        offsetX = 0f; offsetY = 0f
                                    }
                                }
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                ) {
                    if (isVerticalContinuous) {
                        LazyColumn(
                            state = listState,
                            userScrollEnabled = activeAnnotationTool == null && scale <= 1.05f && signatureDraft == null,
                            contentPadding = PaddingValues(top = 82.dp, bottom = 140.dp, start = 10.dp, end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(pageCount, key = { it }) { pageIndex ->
                                PdfPageCard(
                                    pageIndex = pageIndex,
                                    nightMode = nightMode,
                                    pageAnnotations = annotationsByPage[pageIndex].orEmpty(),
                                    activeTool = activeAnnotationTool,
                                    activeColorArgb = activeColorArgb,
                                    renderPage = { idx, w -> viewModel.renderPage(idx, w) },
                                    signatureDraft = if (signatureDraft != null && currentPage == pageIndex) signatureDraft else null,
                                    onSignatureDraftChange = { updated ->
                                        signatureDraft = signatureDraft?.copy(rect = updated)
                                    },
                                    onCommitAnnotation = { type, color, geo, stroke ->
                                        viewModel.addAnnotation(pageIndex, type, color, geo, stroke)
                                    },
                                    onRequestTextAnchor = { anchor ->
                                        pendingTextAnchor = pageIndex to anchor
                                    }
                                )
                            }
                        }
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = activeAnnotationTool == null && scale <= 1.05f && signatureDraft == null,
                            modifier = Modifier.fillMaxSize()
                        ) { pageIndex ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = 76.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                PdfPageCard(
                                    pageIndex = pageIndex,
                                    nightMode = nightMode,
                                    pageAnnotations = annotationsByPage[pageIndex].orEmpty(),
                                    activeTool = activeAnnotationTool,
                                    activeColorArgb = activeColorArgb,
                                    renderPage = { idx, w -> viewModel.renderPage(idx, w) },
                                    signatureDraft = if (signatureDraft != null && currentPage == pageIndex) signatureDraft else null,
                                    onSignatureDraftChange = { updated ->
                                        signatureDraft = signatureDraft?.copy(rect = updated)
                                    },
                                    onCommitAnnotation = { type, color, geo, stroke ->
                                        viewModel.addAnnotation(pageIndex, type, color, geo, stroke)
                                    },
                                    onRequestTextAnchor = { anchor ->
                                        pendingTextAnchor = pageIndex to anchor
                                    }
                                )
                            }
                        }
                    }
                }

                // Independent in-reader brightness dimming veil
                if (readerBrightness < 0.99f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = (1f - readerBrightness).coerceIn(0f, 0.78f)))
                    )
                }

                // Top Glass Floating Chrome
                AnimatedVisibility(
                    visible = showChrome && signatureDraft == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Surface(
                        color = Color(0xE60B1024),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.pageLabel} ${currentPage + 1} / $pageCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9EAAD1),
                                    modifier = Modifier.clickable { showGoToPageDialog = true }
                                )
                            }
                            IconButton(onClick = { showSearchSheet = true }, modifier = Modifier.testTag("reader_search_btn")) {
                                Icon(Icons.Filled.Search, contentDescription = strings.readerSearchInDoc, tint = Color.White)
                            }
                            IconButton(onClick = { viewModel.toggleBookmark(currentPage) }, modifier = Modifier.testTag("reader_bookmark_btn")) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = strings.readerBookmarks,
                                    tint = if (isBookmarked) tokens.warning else Color.White
                                )
                            }
                            IconButton(onClick = { showBookmarksTocSheet = true }) {
                                Icon(Icons.Filled.MenuBook, contentDescription = strings.readerContents, tint = Color.White)
                            }
                            IconButton(onClick = { showAiSheet = true }, modifier = Modifier.testTag("reader_ai_btn")) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = strings.aiTitle, tint = tokens.accentViolet)
                            }
                        }
                    }
                }

                // Bottom Glass Toolbar + Annotation Bar
                AnimatedVisibility(
                    visible = showChrome && signatureDraft == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Thumbnail strip overlay
                        AnimatedVisibility(visible = showThumbStrip) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xEB0B1024),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(pageCount) { idx ->
                                        val isCurrent = idx == currentPage
                                        Surface(
                                            onClick = { jumpToPage(idx) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCurrent) tokens.accentBlue.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.08f),
                                            border = BorderStroke(1.5.dp, if (isCurrent) tokens.accentBlue else Color.Transparent),
                                            modifier = Modifier.size(width = 52.dp, height = 68.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("${idx + 1}", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Brightness slider
                        AnimatedVisibility(visible = showBrightnessSlider) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xEB0B1024),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.Brightness6, contentDescription = null, tint = tokens.accentBlue)
                                    Slider(
                                        value = readerBrightness,
                                        onValueChange = { readerBrightness = it },
                                        valueRange = 0.25f..1f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Active Annotation Sub-Toolbar
                        AnimatedVisibility(visible = activeAnnotationTool != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xF0101733),
                                border = BorderStroke(1.dp, tokens.accentBlue.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = { showSignatureSheet = true },
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.Transparent
                                        ) {
                                            Box(Modifier.padding(10.dp)) {
                                                Icon(
                                                    Icons.Filled.Gesture,
                                                    contentDescription = strings.signDocument,
                                                    tint = tokens.accentCyan,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        listOf(
                                            AnnotationType.HIGHLIGHT to Icons.Filled.Highlight,
                                            AnnotationType.UNDERLINE to Icons.Filled.FormatUnderlined,
                                            AnnotationType.STRIKETHROUGH to Icons.Filled.FormatStrikethrough,
                                            AnnotationType.DRAW to Icons.Filled.Draw,
                                            AnnotationType.TEXT to Icons.Filled.TextFields,
                                            AnnotationType.NOTE to Icons.Filled.StickyNote2
                                        ).forEach { (type, icon) ->
                                            val selected = activeAnnotationTool == type
                                            Surface(
                                                onClick = { activeAnnotationTool = type },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) tokens.accentBlue.copy(alpha = 0.28f) else Color.Transparent
                                            ) {
                                                Box(Modifier.padding(10.dp)) {
                                                    Icon(icon, contentDescription = type.name, tint = if (selected) Color.White else Color(0xFF9EAAD1), modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                        IconButton(onClick = { viewModel.undoAnnotation() }, enabled = canUndo) {
                                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = strings.undo, tint = if (canUndo) Color.White else Color.Gray)
                                        }
                                        IconButton(onClick = { viewModel.redoAnnotation() }, enabled = canRedo) {
                                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = strings.redo, tint = if (canRedo) Color.White else Color.Gray)
                                        }
                                        IconButton(onClick = { viewModel.exportAnnotatedPdf() }) {
                                            Icon(Icons.Filled.FileDownload, contentDescription = strings.exportAnnotated, tint = tokens.success)
                                        }
                                        IconButton(onClick = { activeAnnotationTool = null }) {
                                            Icon(Icons.Filled.Close, contentDescription = strings.close, tint = Color.White)
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    ) {
                                        listOf(
                                            0xFFFFE066L to HighlightYellow,
                                            0xFF4ADE80L to HighlightMint,
                                            0xFF38BDF8L to HighlightSky,
                                            0xFFC084FCL to HighlightViolet,
                                            0xFFFB7185L to HighlightRose
                                        ).forEach { (argb, color) ->
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                                    .clickable { activeColorArgb = argb },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (activeColorArgb == argb) {
                                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF060914)))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Primary Bottom Reader Bar
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xEB0B1024),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { activeAnnotationTool = if (activeAnnotationTool == null) AnnotationType.HIGHLIGHT else null },
                                    modifier = Modifier.testTag("reader_annotate_btn")
                                ) {
                                    Icon(Icons.Filled.Draw, contentDescription = strings.annotate, tint = if (activeAnnotationTool != null) tokens.accentBlue else Color.White)
                                }
                                IconButton(onClick = { nightMode = !nightMode }, modifier = Modifier.testTag("reader_night_btn")) {
                                    Icon(Icons.Filled.DarkMode, contentDescription = strings.readerNightMode, tint = if (nightMode) tokens.accentViolet else Color.White)
                                }
                                IconButton(onClick = {
                                    scrollDirection = if (scrollDirection == ScrollDirection.VERTICAL) ScrollDirection.HORIZONTAL else ScrollDirection.VERTICAL
                                }) {
                                    Icon(
                                        if (scrollDirection == ScrollDirection.VERTICAL) Icons.Filled.SwapVert else Icons.Filled.SwapHoriz,
                                        contentDescription = "Scroll direction",
                                        tint = Color.White
                                    )
                                }
                                IconButton(onClick = {
                                    pageLayout = if (pageLayout == PageLayoutMode.CONTINUOUS) PageLayoutMode.SINGLE_PAGE else PageLayoutMode.CONTINUOUS
                                }) {
                                    Icon(
                                        if (pageLayout == PageLayoutMode.CONTINUOUS) Icons.Filled.ViewAgenda else Icons.Filled.ViewDay,
                                        contentDescription = "Page mode",
                                        tint = Color.White
                                    )
                                }
                                IconButton(onClick = { showBrightnessSlider = !showBrightnessSlider }) {
                                    Icon(Icons.Filled.Brightness6, contentDescription = strings.readerBrightness, tint = if (showBrightnessSlider) tokens.warning else Color.White)
                                }
                                IconButton(onClick = { showThumbStrip = !showThumbStrip }) {
                                    Icon(Icons.Filled.Fullscreen, contentDescription = "Pages", tint = if (showThumbStrip) tokens.accentCyan else Color.White)
                                }
                                IconButton(onClick = { showMetadataSheet = true }) {
                                    Icon(Icons.Filled.Info, contentDescription = strings.readerMetadata, tint = Color.White)
                                }
                                IconButton(onClick = { sharePdfFile(context, doc) }) {
                                    Icon(Icons.Filled.Share, contentDescription = strings.share, tint = Color.White)
                                }
                            }
                        }
                    }
                }

                // Signature placement bar (drag to move, corner handle to resize)
                AnimatedVisibility(
                    visible = signatureDraft != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xF0101733),
                        border = BorderStroke(1.dp, tokens.accentCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.signaturePlaceHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB9C4E4)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { signatureDraft = null }) {
                                    Text(strings.cancel, color = Color.White)
                                }
                                Button(
                                    onClick = {
                                        val draft = signatureDraft
                                        if (draft != null) {
                                            viewModel.placeSignature(currentPage, draft.signature, draft.rect)
                                            signatureDraft = null
                                            showSignatureExportPrompt = true
                                            scope.launch { snackbarHostState.showSnackbar(strings.signaturePlaced) }
                                        }
                                    }
                                ) { Text(strings.signaturePlace) }
                            }
                        }
                    }
                }

                // Modals & Dialogs
                pendingTextAnchor?.let { (pIdx, anchor) ->
                    val isNote = activeAnnotationTool == AnnotationType.NOTE
                    var textVal by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { pendingTextAnchor = null },
                        title = { Text(if (isNote) strings.toolNote else strings.toolText) },
                        text = {
                            OutlinedTextField(
                                value = textVal,
                                onValueChange = { textVal = it },
                                placeholder = { Text(if (isNote) strings.noteHint else strings.textAnnotationHint) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                if (textVal.isNotBlank()) {
                                    viewModel.addAnnotation(
                                        pageIndex = pIdx,
                                        type = if (isNote) AnnotationType.NOTE else AnnotationType.TEXT,
                                        colorArgb = activeColorArgb,
                                        geometryJson = AnnotationGeometry.encodeAnchor(anchor),
                                        textContent = textVal.trim()
                                    )
                                }
                                pendingTextAnchor = null
                            }) { Text(strings.save) }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingTextAnchor = null }) { Text(strings.cancel) }
                        }
                    )
                }

                if (showSignatureSheet) {
                    SignaturePickerSheet(
                        title = strings.signatureTitle,
                        pickLabel = strings.signaturePickSaved,
                        drawNewLabel = strings.signatureDrawNew,
                        emptyLabel = strings.signatureEmptyList,
                        deleteLabel = strings.signatureDelete,
                        signatures = signatures,
                        onPick = { signature ->
                            showSignatureSheet = false
                            startSignaturePlacement(signature)
                        },
                        onDrawNew = {
                            showSignatureSheet = false
                            showSignaturePad = true
                        },
                        onDelete = { signature -> viewModel.deleteSignature(signature) },
                        onDismiss = { showSignatureSheet = false }
                    )
                }

                if (showSignatureExportPrompt) {
                    AlertDialog(
                        onDismissRequest = { showSignatureExportPrompt = false },
                        title = { Text(strings.signatureAddedTitle) },
                        text = { Text(strings.signaturePlaced) },
                        confirmButton = {
                            Button(onClick = {
                                showSignatureExportPrompt = false
                                viewModel.exportAnnotatedPdf()
                            }) { Text(strings.signatureExportShare) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showSignatureExportPrompt = false }) {
                                Text(strings.signatureKeepEditing)
                            }
                        }
                    )
                }

                val exportedPdf = exportedFile
                if (exportedPdf != null) {
                    AlertDialog(
                        onDismissRequest = { viewModel.consumeExportedFile() },
                        title = { Text(strings.signatureExportNow) },
                        text = { Text("${strings.signedPdfReady}\n${exportedPdf.name}") },
                        confirmButton = {
                            Button(onClick = {
                                shareFile(context, exportedPdf, doc.title)
                                viewModel.consumeExportedFile()
                            }) { Text(strings.share) }
                        },
                        dismissButton = {
                            TextButton(onClick = { viewModel.consumeExportedFile() }) { Text(strings.done) }
                        }
                    )
                }

                if (showGoToPageDialog) {
                    var pageInput by remember { mutableStateOf("${currentPage + 1}") }
                    AlertDialog(
                        onDismissRequest = { showGoToPageDialog = false },
                        title = { Text(strings.readerGoToPage) },
                        text = {
                            OutlinedTextField(
                                value = pageInput,
                                onValueChange = { pageInput = it.filter { c -> c.isDigit() } },
                                label = { Text("1 - $pageCount") },
                                singleLine = true
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                pageInput.toIntOrNull()?.let { jumpToPage(it - 1) }
                                showGoToPageDialog = false
                            }) { Text(strings.confirm) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showGoToPageDialog = false }) { Text(strings.cancel) }
                        }
                    )
                }

                if (showSearchSheet) {
                    var q by remember { mutableStateOf("") }
                    ModalBottomSheet(
                        onDismissRequest = { showSearchSheet = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(strings.readerSearchInDoc, style = MaterialTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = q,
                                    onValueChange = { q = it },
                                    placeholder = { Text(strings.readerSearchInDoc) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = { viewModel.searchInPdf(q) }) { Text(strings.navHome.take(0).ifEmpty { "Go" }) }
                            }
                            if (isSearching) CircularProgressIndicator(Modifier.size(22.dp))
                            LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(searchResults) { hit ->
                                    Surface(
                                        onClick = {
                                            jumpToPage(hit.pageIndex)
                                            showSearchSheet = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "${strings.pageLabel} ${hit.pageIndex + 1} · ${hit.matchCount} match(es)",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = tokens.accentBlue
                                            )
                                            Text(hit.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showBookmarksTocSheet) {
                    var showTocTab by remember { mutableStateOf(true) }
                    ModalBottomSheet(
                        onDismissRequest = { showBookmarksTocSheet = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = showTocTab, onClick = { showTocTab = true }, label = { Text(strings.readerContents) })
                                FilterChip(selected = !showTocTab, onClick = { showTocTab = false }, label = { Text("${strings.readerBookmarks} (${bookmarks.size})") })
                            }
                            LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (showTocTab) {
                                    if (toc.isEmpty()) {
                                        item { Text(strings.readerNoToc, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    } else {
                                        items(toc) { item ->
                                            Surface(
                                                onClick = { jumpToPage(item.pageIndex); showBookmarksTocSheet = false },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier.fillMaxWidth().padding(start = (item.level * 12).dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(item.title, modifier = Modifier.weight(1f), maxLines = 1)
                                                    Text("${item.pageIndex + 1}", color = tokens.accentBlue)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    items(bookmarks) { bm ->
                                        Surface(
                                            onClick = { jumpToPage(bm.pageIndex); showBookmarksTocSheet = false },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = tokens.warning)
                                                    Text(bm.label)
                                                }
                                                Text("${strings.pageLabel} ${bm.pageIndex + 1}", color = tokens.accentBlue)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showMetadataSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showMetadataSheet = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(strings.readerMetadata, style = MaterialTheme.typography.titleLarge)
                            val m = metadata
                            if (m == null) {
                                Text("Title: ${doc.title}")
                                Text("Pages: $pageCount")
                                Text("Size: ${FileFormatters.formatSize(doc.fileSizeBytes)}")
                            } else {
                                Text("Title: ${m.title}")
                                Text("Author: ${m.author}")
                                Text("Subject: ${m.subject}")
                                Text("Producer: ${m.producer}")
                                Text("Version: ${m.pdfVersion}")
                                Text("Pages: ${m.pageCount}")
                                Text("Size: ${FileFormatters.formatSize(m.fileSizeBytes)}")
                                Text("Created: ${m.creationDate}")
                                Text("Encrypted: ${if (m.isEncrypted) "Yes" else "No"}")
                            }
                        }
                    }
                }

                if (showAiSheet) {
                    AiAssistantSheet(
                        documentTitle = doc.title,
                        messages = aiMessages,
                        aiState = aiState,
                        defaultLanguage = preferences.aiLanguage,
                        onDismiss = { showAiSheet = false },
                        onQuickAction = { action, lang -> viewModel.runAiQuickAction(action, lang) },
                        onSendQuestion = { q, lang -> viewModel.askAi(q, lang) },
                        onClearHistory = { viewModel.clearAiChat() }
                    )
                }
            }
        }

        if (showSignaturePad) {
            SignaturePadDialog(
                title = strings.signatureTitle,
                hint = strings.signaturePadHint,
                nameLabel = strings.signatureNameLabel,
                initialName = "${strings.signatureTitle} ${signatures.size + 1}",
                clearLabel = strings.signatureClear,
                undoLabel = strings.signatureUndoStroke,
                saveLabel = strings.signatureSaveAction,
                cancelLabel = strings.cancel,
                needInkMessage = strings.signatureNeedInk,
                onDismiss = { showSignaturePad = false },
                onSave = { bitmap, name ->
                    viewModel.saveSignature(bitmap, name) { saved ->
                        showSignaturePad = false
                        if (saved != null) {
                            scope.launch { snackbarHostState.showSnackbar(strings.signatureSaved) }
                            startSignaturePlacement(saved)
                        }
                    }
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp)
        )
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    nightMode: Boolean,
    pageAnnotations: List<AnnotationEntity>,
    activeTool: AnnotationType?,
    activeColorArgb: Long,
    renderPage: suspend (Int, Int) -> Bitmap?,
    onCommitAnnotation: (AnnotationType, Long, String, Float) -> Unit,
    onRequestTextAnchor: (NormalizedPoint) -> Unit,
    signatureDraft: SignatureDraft? = null,
    onSignatureDraftChange: (NormalizedRect) -> Unit = {}
) {
    var bitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    val activeStroke = remember { mutableStateListOf<NormalizedPoint>() }
    var activeRectStart by remember { mutableStateOf<NormalizedPoint?>(null) }
    var activeRectEnd by remember { mutableStateOf<NormalizedPoint?>(null) }

    val signaturePaths = remember(pageAnnotations) {
        pageAnnotations.filter { it.type == AnnotationType.SIGNATURE.name }.map { it.textContent }
    }
    val signatureBitmaps = rememberSignatureBitmaps(signaturePaths)

    LaunchedEffect(pageIndex) {
        bitmap = renderPage(pageIndex, 1280)
    }

    val aspect = remember(bitmap) {
        val b = bitmap
        if (b != null && b.height > 0) b.width.toFloat() / b.height.toFloat() else 0.707f
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = if (nightMode) ColorFilter.colorMatrix(InvertColorMatrix) else null,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                }
            }

            // Annotation rendering & gesture capture layer
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeTool, activeColorArgb) {
                        when (activeTool) {
                            AnnotationType.TEXT, AnnotationType.NOTE -> {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                    onRequestTextAnchor(NormalizedPoint(nx, ny))
                                }
                            }
                            AnnotationType.DRAW -> {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        activeStroke.clear()
                                        activeStroke.add(NormalizedPoint(start.x / size.width, start.y / size.height))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val p = change.position
                                        activeStroke.add(
                                            NormalizedPoint(
                                                (p.x / size.width).coerceIn(0f, 1f),
                                                (p.y / size.height).coerceIn(0f, 1f)
                                            )
                                        )
                                    },
                                    onDragEnd = {
                                        if (activeStroke.size >= 2) {
                                            onCommitAnnotation(
                                                AnnotationType.DRAW,
                                                activeColorArgb,
                                                AnnotationGeometry.encodePoints(activeStroke.toList()),
                                                4.5f
                                            )
                                        }
                                        activeStroke.clear()
                                    }
                                )
                            }
                            AnnotationType.HIGHLIGHT, AnnotationType.UNDERLINE, AnnotationType.STRIKETHROUGH -> {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val pt = NormalizedPoint((start.x / size.width).coerceIn(0f, 1f), (start.y / size.height).coerceIn(0f, 1f))
                                        activeRectStart = pt
                                        activeRectEnd = pt
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val p = change.position
                                        activeRectEnd = NormalizedPoint((p.x / size.width).coerceIn(0f, 1f), (p.y / size.height).coerceIn(0f, 1f))
                                    },
                                    onDragEnd = {
                                        val s = activeRectStart
                                        val e = activeRectEnd
                                        if (s != null && e != null) {
                                            val rect = NormalizedRect(
                                                left = minOf(s.x, e.x),
                                                top = minOf(s.y, e.y),
                                                right = maxOf(s.x, e.x),
                                                bottom = maxOf(s.y, e.y)
                                            )
                                            if (rect.right - rect.left > 0.02f) {
                                                onCommitAnnotation(
                                                    activeTool,
                                                    activeColorArgb,
                                                    AnnotationGeometry.encodeRect(rect),
                                                    4f
                                                )
                                            }
                                        }
                                        activeRectStart = null
                                        activeRectEnd = null
                                    }
                                )
                            }
                            AnnotationType.SIGNATURE -> Unit
                            null -> Unit
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Saved annotations
                pageAnnotations.forEach { ann ->
                    val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: return@forEach
                    val color = Color(ann.colorArgb.toInt())
                    when (type) {
                        AnnotationType.HIGHLIGHT -> {
                            val r = AnnotationGeometry.decodeRect(ann.geometryJson) ?: return@forEach
                            drawRoundRect(
                                color = color.copy(alpha = 0.36f),
                                topLeft = Offset(r.left * w, r.top * h),
                                size = Size((r.right - r.left) * w, ((r.bottom - r.top) * h).coerceAtLeast(18f)),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                        AnnotationType.UNDERLINE -> {
                            val r = AnnotationGeometry.decodeRect(ann.geometryJson) ?: return@forEach
                            drawLine(
                                color = color,
                                start = Offset(r.left * w, r.bottom * h),
                                end = Offset(r.right * w, r.bottom * h),
                                strokeWidth = 4.5f,
                                cap = StrokeCap.Round
                            )
                        }
                        AnnotationType.STRIKETHROUGH -> {
                            val r = AnnotationGeometry.decodeRect(ann.geometryJson) ?: return@forEach
                            val cy = ((r.top + r.bottom) / 2f) * h
                            drawLine(
                                color = color,
                                start = Offset(r.left * w, cy),
                                end = Offset(r.right * w, cy),
                                strokeWidth = 4.5f,
                                cap = StrokeCap.Round
                            )
                        }
                        AnnotationType.DRAW -> {
                            val pts = AnnotationGeometry.decodePoints(ann.geometryJson)
                            if (pts.size >= 2) {
                                val path = Path().apply {
                                    moveTo(pts.first().x * w, pts.first().y * h)
                                    pts.drop(1).forEach { lineTo(it.x * w, it.y * h) }
                                }
                                drawPath(path, color = color, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                        AnnotationType.SIGNATURE -> {
                            val placement = SignatureGeometry.decode(ann.geometryJson) ?: return@forEach
                            val image = signatureBitmaps[ann.textContent] ?: return@forEach
                            val r = placement.rect
                            val dstWidth = ((r.right - r.left) * w).roundToInt().coerceAtLeast(1)
                            val dstHeight = ((r.bottom - r.top) * h).roundToInt().coerceAtLeast(1)
                            drawImage(
                                image = image,
                                dstOffset = IntOffset((r.left * w).roundToInt(), (r.top * h).roundToInt()),
                                dstSize = IntSize(dstWidth, dstHeight)
                            )
                        }
                        AnnotationType.NOTE -> {
                            val anchor = AnnotationGeometry.decodeAnchor(ann.geometryJson) ?: return@forEach
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(anchor.x * w - 16f, anchor.y * h - 16f),
                                size = Size(32f, 32f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                        AnnotationType.TEXT -> {
                            val anchor = AnnotationGeometry.decodeAnchor(ann.geometryJson) ?: return@forEach
                            drawCircle(color = color.copy(alpha = 0.7f), radius = 10f, center = Offset(anchor.x * w, anchor.y * h))
                        }
                    }
                }

                // Live freehand preview
                if (activeStroke.size >= 2) {
                    val path = Path().apply {
                        moveTo(activeStroke.first().x * w, activeStroke.first().y * h)
                        activeStroke.drop(1).forEach { lineTo(it.x * w, it.y * h) }
                    }
                    drawPath(path, color = Color(activeColorArgb.toInt()), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                // Live highlight/underline preview
                val rs = activeRectStart
                val re = activeRectEnd
                if (rs != null && re != null) {
                    drawRoundRect(
                        color = Color(activeColorArgb.toInt()).copy(alpha = 0.35f),
                        topLeft = Offset(minOf(rs.x, re.x) * w, minOf(rs.y, re.y) * h),
                        size = Size(kotlin.math.abs(re.x - rs.x) * w, kotlin.math.abs(re.y - rs.y) * h.coerceAtLeast(18f)),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            // Live signature placement (move by dragging, resize from the corner handle)
            val draft = signatureDraft
            if (draft != null) {
                SignaturePlacementOverlay(
                    rect = draft.rect,
                    path = draft.signature.filePath,
                    onRectChange = onSignatureDraftChange
                )
            }

            // Render crisp text/note badges as Compose overlays (full Arabic RTL support!)
            pageAnnotations.filter { it.type == AnnotationType.TEXT.name || it.type == AnnotationType.NOTE.name }.forEach { ann ->
                val anchor = AnnotationGeometry.decodeAnchor(ann.geometryJson) ?: return@forEach
                if (ann.textContent.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(
                                start = (anchor.x * 260).dp.coerceIn(8.dp, 220.dp),
                                top = (anchor.y * 360).dp.coerceIn(8.dp, 320.dp)
                            )
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (ann.type == AnnotationType.NOTE.name) Color(ann.colorArgb.toInt()).copy(alpha = 0.92f) else Color.Transparent
                        ) {
                            Text(
                                text = ann.textContent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ann.type == AnnotationType.NOTE.name) Color(0xFF0E152E) else Color(ann.colorArgb.toInt()),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberSignatureBitmaps(paths: List<String>): Map<String, ImageBitmap> {
    var cache by remember { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(paths) {
        val missing = paths.filter { it.isNotBlank() && !cache.containsKey(it) }
        if (missing.isEmpty()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            missing.mapNotNull { path ->
                SignatureStore.loadBitmap(path)?.let { bitmap -> path to bitmap.asImageBitmap() }
            }
        }
        if (loaded.isNotEmpty()) cache = cache + loaded
    }
    return cache
}

@Composable
private fun SignaturePlacementOverlay(
    rect: NormalizedRect,
    path: String,
    onRectChange: (NormalizedRect) -> Unit
) {
    val density = LocalDensity.current
    val latestRect = rememberUpdatedState(rect)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val boxWidth = ((rect.right - rect.left) * widthPx).coerceAtLeast(56f)
        val boxHeight = ((rect.bottom - rect.top) * heightPx).coerceAtLeast(28f)
        Box(
            modifier = Modifier
                .offset { IntOffset((rect.left * widthPx).roundToInt(), (rect.top * heightPx).roundToInt()) }
                .size(
                    width = with(density) { boxWidth.toDp() },
                    height = with(density) { boxHeight.toDp() }
                )
                .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(6.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val r = latestRect.value
                        val dx = dragAmount.x / widthPx
                        val dy = dragAmount.y / heightPx
                        onRectChange(
                            SignatureGeometry.clamp(
                                r.copy(
                                    left = r.left + dx,
                                    top = r.top + dy,
                                    right = r.right + dx,
                                    bottom = r.bottom + dy
                                )
                            )
                        )
                    }
                }
        ) {
            SignatureThumbnail(
                path = path,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(30.dp)
                    .background(Color(0xFF38BDF8), CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val r = latestRect.value
                            val dw = dragAmount.x / widthPx
                            val dh = dragAmount.y / heightPx
                            onRectChange(
                                SignatureGeometry.clamp(
                                    r.copy(right = r.right + dw, bottom = r.bottom + dh)
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.OpenWith,
                    contentDescription = null,
                    tint = Color(0xFF06121F),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
