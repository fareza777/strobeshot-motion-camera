package com.f7developer.strobeshot.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.f7developer.strobeshot.data.SavedCreation
import com.f7developer.strobeshot.monetization.StrobeBannerAd
import com.f7developer.strobeshot.monetization.SystemActions
import com.f7developer.strobeshot.ui.components.ScreenHeader
import com.f7developer.strobeshot.ui.components.StrobeLogoMark
import com.f7developer.strobeshot.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GalleryScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val creations by appViewModel.creations.collectAsStateWithLifecycle()
    val progress by appViewModel.progress.collectAsStateWithLifecycle()
    var preview by remember { mutableStateOf<SavedCreation?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(
            title = "Motion Library",
            subtitle = "${creations.size} saved sequences",
            onBack = onBack,
        )

        if (creations.isEmpty()) {
            EmptyGalleryState()
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(creations, key = { it.id }) { creation ->
                    CreationCard(
                        creation = creation,
                        appViewModel = appViewModel,
                        onPreview = { preview = creation },
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        StrobeBannerAd(adsRemoved = progress.adsRemoved)
                    }
                }
            }
        }
    }

    preview?.let { creation ->
        CreationPreviewDialog(
            creation = creation,
            appViewModel = appViewModel,
            onDismiss = { preview = null },
        )
    }
}

@Composable
private fun EmptyGalleryState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StrobeLogoMark(diameter = 104.dp, rotationDegrees = 18f)
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            "No motion sequences yet",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Capture a burst from the camera screen, tune the composite, and save it here. Finished PNG images are also mirrored to the device gallery whenever the platform media store is available.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Justify,
        )
    }
}

@Composable
private fun CreationCard(
    creation: SavedCreation,
    appViewModel: AppViewModel,
    onPreview: () -> Unit,
) {
    val context = LocalContext.current
    val bitmap by rememberBitmap(creation, appViewModel)
    var confirmDelete by remember(creation.id) { mutableStateOf(false) }

    Card(
        onClick = onPreview,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                bitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Saved stroboscopic composite",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } ?: CircularProgressIndicator(modifier = Modifier.width(28.dp))
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    formatDate(creation.createdAtMs),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${creation.frameCount} frames • ${creation.width}×${creation.height}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    IconButton(onClick = {
                        val file = appViewModel.creationRepository.compositeFile(creation)
                        val uri = appViewModel.creationRepository.shareUri(file)
                        SystemActions.shareFile(context, uri, "image/png", "Share stroboscopic photo")
                        appViewModel.recordShare()
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete sequence?") },
            text = {
                Text(
                    "This removes the composite and its app-managed GIF/MP4 exports from the StrobeShot library. Copies already mirrored into the device gallery are kept as backups.",
                    textAlign = TextAlign.Justify,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    appViewModel.deleteCreation(creation.id)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CreationPreviewDialog(
    creation: SavedCreation,
    appViewModel: AppViewModel,
    onDismiss: () -> Unit,
) {
    val bitmap by rememberBitmap(creation, appViewModel, fullSize = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        title = { Text(formatDate(creation.createdAtMs)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                bitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Composite preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp)),
                    )
                } ?: CircularProgressIndicator()
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "${creation.frameCount} frames • PNG ${creation.width}×${creation.height}" +
                        if (creation.exports.isNotEmpty()) "\nExports: ${creation.exports.keys.joinToString()}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        },
    )
}

@Composable
private fun rememberBitmap(
    creation: SavedCreation,
    appViewModel: AppViewModel,
    fullSize: Boolean = false,
) = produceState<Bitmap?>(initialValue = null, creation.id, fullSize) {
    value = withContext(Dispatchers.IO) {
        val file = appViewModel.creationRepository.compositeFile(creation)
        decodeBitmap(file.absolutePath, if (fullSize) 1 else 3)
    }
}

private fun decodeBitmap(path: String, sampleSize: Int): Bitmap? {
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull()
}

private fun formatDate(timeMs: Long): String {
    return SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(timeMs))
}
