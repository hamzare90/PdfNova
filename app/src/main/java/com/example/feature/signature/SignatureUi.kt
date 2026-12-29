package com.example.feature.signature

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.SignatureEntity
import com.example.core.signature.SignatureStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun normalized(offset: Offset, size: IntSize): Offset {
    if (size.width <= 0 || size.height <= 0) return Offset.Zero
    return Offset(
        (offset.x / size.width).coerceIn(0f, 1f),
        (offset.y / size.height).coerceIn(0f, 1f)
    )
}

/**
 * Full-screen pad where the user draws a signature with a finger. The strokes are kept
 * normalized so the saved PNG keeps the shape the user drew whatever the screen size is.
 */
@Composable
fun SignaturePadDialog(
    title: String,
    hint: String,
    nameLabel: String,
    initialName: String,
    clearLabel: String,
    undoLabel: String,
    saveLabel: String,
    cancelLabel: String,
    needInkMessage: String,
    onDismiss: () -> Unit,
    onSave: (Bitmap, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var showEmptyError by remember { mutableStateOf(false) }
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(nameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .background(Color.White, RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(18.dp))
                        .onSizeChanged { padSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    showEmptyError = false
                                    strokes.add(listOf(normalized(start, size)))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val last = strokes.lastOrNull() ?: return@detectDragGestures
                                    strokes[strokes.lastIndex] = last + normalized(change.position, size)
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        strokes.forEach { stroke ->
                            if (stroke.size == 1) {
                                drawCircle(
                                    color = Color(0xFF0F172A),
                                    radius = 3.5f,
                                    center = Offset(stroke[0].x * size.width, stroke[0].y * size.height)
                                )
                            } else if (stroke.size > 1) {
                                val path = Path().apply {
                                    moveTo(stroke[0].x * size.width, stroke[0].y * size.height)
                                    stroke.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFF0F172A),
                                    style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                    if (strokes.isEmpty()) {
                        Text(
                            text = hint,
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp)
                        )
                    }
                }
                if (showEmptyError) {
                    Text(
                        text = needInkMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = { strokes.clear() }) { Text(clearLabel) }
                    TextButton(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        enabled = strokes.isNotEmpty()
                    ) { Text(undoLabel) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(cancelLabel) }
                    Button(
                        onClick = {
                            if (strokes.isEmpty()) {
                                showEmptyError = true
                            } else {
                                val normalizedStrokes = strokes.map { stroke -> stroke.map { it.x to it.y } }
                                // Keep the pad's aspect ratio so the saved signature is not stretched.
                                val aspect = if (padSize.width > 0) {
                                    padSize.height.toFloat() / padSize.width.toFloat()
                                } else {
                                    0.66f
                                }
                                val bitmap = SignatureStore.renderStrokes(
                                    strokes = normalizedStrokes,
                                    widthPx = 1400,
                                    heightPx = (1400 * aspect).toInt().coerceIn(240, 1600),
                                    strokeWidth = 12f
                                )
                                onSave(bitmap, name)
                            }
                        }
                    ) { Text(saveLabel) }
                }
            }
        }
    }
}

/**
 * Sheet listing the saved signatures with a shortcut to draw a new one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignaturePickerSheet(
    title: String,
    pickLabel: String,
    drawNewLabel: String,
    emptyLabel: String,
    deleteLabel: String,
    signatures: List<SignatureEntity>,
    onPick: (SignatureEntity) -> Unit,
    onDrawNew: () -> Unit,
    onDelete: (SignatureEntity) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Button(onClick = onDrawNew) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(drawNewLabel)
                }
            }
            if (signatures.isEmpty()) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = pickLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(signatures, key = { it.id }) { signature ->
                        Surface(
                            onClick = { onPick(signature) },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .width(210.dp)
                                .height(110.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                SignatureThumbnail(
                                    path = signature.filePath,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp, vertical = 20.dp)
                                )
                                IconButton(
                                    onClick = { onDelete(signature) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = deleteLabel,
                                        tint = Color(0xFFB91C1C),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = signature.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 10.dp, bottom = 4.dp, end = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SignatureThumbnail(
    path: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            SignatureStore.loadBitmap(path)?.asImageBitmap()
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
