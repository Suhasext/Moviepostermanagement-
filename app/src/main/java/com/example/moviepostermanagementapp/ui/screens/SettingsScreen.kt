package com.example.moviepostermanagementapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moviepostermanagementapp.data.preferences.PosterSize
import com.example.moviepostermanagementapp.ui.theme.*
import com.example.moviepostermanagementapp.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val posterSize by viewModel.posterSize.collectAsStateWithLifecycle()
    var showPosterSizeDialog by remember { mutableStateOf(false) }
    val zoomEnabled by viewModel.zoomEnabled.collectAsStateWithLifecycle()
    val obsidianVaultName by viewModel.obsidianVaultName.collectAsStateWithLifecycle()
    
    // SAF folder picker launcher
    val vaultPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.setObsidianVault(uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(BackgroundDark, BackgroundSecondary)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onNavigateBack,
                    shape = CircleShape,
                    color = CardBackground.copy(alpha = 0.5f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Settings List
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Display Section Header
                Text(
                    text = "Display",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryPurple,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                // Poster Size Setting
                SettingsItem(
                    icon = Icons.Default.GridView,
                    title = "Poster Size",
                    subtitle = posterSize.displayName,
                    onClick = { showPosterSizeDialog = true }
                )

                // Zoom Toggle Setting
                SettingsItemWithSwitch(
                    icon = Icons.Default.ZoomIn,
                    title = "Enable Zoom",
                    subtitle = "Allow pinch-to-zoom on poster grid",
                    checked = zoomEnabled,
                    onCheckedChange = { viewModel.setZoomEnabled(it) }
                )

                // Filter Tabs setting removed as per user request
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Obsidian Integration Section Header
                Text(
                    text = "Obsidian Integration",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryPurple,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
                
                // Obsidian Vault Setting
                SettingsItem(
                    icon = Icons.Default.Folder,
                    title = "Obsidian Vault",
                    subtitle = obsidianVaultName ?: "Not configured",
                    onClick = { vaultPickerLauncher.launch(null) }
                )
                
                // Note filename settings (only show if vault is configured)
                if (obsidianVaultName != null) {
                    val watchedNoteName by viewModel.obsidianWatchedNoteName.collectAsStateWithLifecycle()
                    val watchlistNoteName by viewModel.obsidianWatchlistNoteName.collectAsStateWithLifecycle()
                    var showWatchedNoteDialog by remember { mutableStateOf(false) }
                    var showWatchlistNoteDialog by remember { mutableStateOf(false) }
                    
                    SettingsItem(
                        icon = Icons.Default.Description,
                        title = "Watched Note",
                        subtitle = watchedNoteName,
                        onClick = { showWatchedNoteDialog = true }
                    )
                    
                    SettingsItem(
                        icon = Icons.Default.BookmarkBorder,
                        title = "Watchlist Note",
                        subtitle = watchlistNoteName,
                        onClick = { showWatchlistNoteDialog = true }
                    )
                    
                    // Watched Note Dialog
                    if (showWatchedNoteDialog) {
                        var textValue by remember { mutableStateOf(watchedNoteName) }
                        AlertDialog(
                            onDismissRequest = { showWatchedNoteDialog = false },
                            containerColor = BackgroundDark,
                            title = {
                                Text(
                                    "Watched Note Name",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            },
                            text = {
                                OutlinedTextField(
                                    value = textValue,
                                    onValueChange = { textValue = it },
                                    label = { Text("Note name (without .md)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryPurple,
                                        unfocusedBorderColor = TextSecondary,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = PrimaryPurple
                                    )
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.setWatchedNoteName(textValue)
                                    showWatchedNoteDialog = false
                                }) {
                                    Text("Save", color = PrimaryPurple)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showWatchedNoteDialog = false }) {
                                    Text("Cancel", color = TextSecondary)
                                }
                            }
                        )
                    }
                    
                    // Watchlist Note Dialog
                    if (showWatchlistNoteDialog) {
                        var textValue by remember { mutableStateOf(watchlistNoteName) }
                        AlertDialog(
                            onDismissRequest = { showWatchlistNoteDialog = false },
                            containerColor = BackgroundDark,
                            title = {
                                Text(
                                    "Watchlist Note Name",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            },
                            text = {
                                OutlinedTextField(
                                    value = textValue,
                                    onValueChange = { textValue = it },
                                    label = { Text("Note name (without .md)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryPurple,
                                        unfocusedBorderColor = TextSecondary,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = PrimaryPurple
                                    )
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.setWatchlistNoteName(textValue)
                                    showWatchlistNoteDialog = false
                                }) {
                                    Text("Save", color = PrimaryPurple)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showWatchlistNoteDialog = false }) {
                                    Text("Cancel", color = TextSecondary)
                                }
                            }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Media Library Section Header
                Text(
                    text = "Media Library",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryPurple,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
                
                val mediaFolderName by viewModel.moviesFolderName.collectAsStateWithLifecycle()
                val mediaFolderUri by viewModel.moviesFolderUri.collectAsStateWithLifecycle()
                
                // Media folder picker (reusing movies folder logic as generic media folder)
                val mediaFolderPicker = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) {
                        viewModel.setMoviesFolder(uri)
                    }
                }
                
                // Media Folder Setting
                SettingsItem(
                    icon = Icons.Default.Folder,
                    title = "Media Folder",
                    subtitle = mediaFolderName ?: "Not configured",
                    onClick = { mediaFolderPicker.launch(null) }
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Scan for Media Files
                val context = androidx.compose.ui.platform.LocalContext.current
                var isScanning by remember { mutableStateOf(false) }
                var scanResult by remember { mutableStateOf<String?>(null) }
                val coroutineScope = rememberCoroutineScope()
                
                SettingsItem(
                    icon = Icons.Default.FolderOpen,
                    title = "Scan for Media Files",
                    subtitle = scanResult ?: "Auto-link downloaded videos to posters",
                    onClick = {
                        isScanning = true
                        scanResult = "Scanning..."
                        
                        // Get Downloads folder path (Fallback)
                        val downloadsPath = android.os.Environment.getExternalStoragePublicDirectory(
                            android.os.Environment.DIRECTORY_DOWNLOADS
                        ).absolutePath
                        
                        // Trigger media scan worker
                        val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.moviepostermanagementapp.worker.MediaScanWorker>()
                            .setInputData(
                                androidx.work.workDataOf(
                                    com.example.moviepostermanagementapp.worker.MediaScanWorker.KEY_SCAN_PATH to downloadsPath,
                                    com.example.moviepostermanagementapp.worker.MediaScanWorker.KEY_SCAN_URI to mediaFolderUri
                                )
                            )
                            .build()
                        
                        val workManager = androidx.work.WorkManager.getInstance(context)
                        workManager.enqueueUniqueWork(
                            com.example.moviepostermanagementapp.worker.MediaScanWorker.WORK_NAME,
                            androidx.work.ExistingWorkPolicy.REPLACE,
                            workRequest
                        )
                        
                        // Observe work status
                        coroutineScope.launch {
                            workManager.getWorkInfoByIdFlow(workRequest.id).collect { workInfo ->
                                if (workInfo != null) {
                                    when (workInfo.state) {
                                        androidx.work.WorkInfo.State.SUCCEEDED -> {
                                            val filesScanned = workInfo.outputData.getInt(
                                                com.example.moviepostermanagementapp.worker.MediaScanWorker.KEY_FILES_SCANNED, 0
                                            )
                                            val filesLinked = workInfo.outputData.getInt(
                                                com.example.moviepostermanagementapp.worker.MediaScanWorker.KEY_FILES_LINKED, 0
                                            )
                                            scanResult = "✓ Linked $filesLinked of $filesScanned files"
                                            isScanning = false
                                        }
                                        androidx.work.WorkInfo.State.FAILED -> {
                                            scanResult = "Scan failed. Please try again."
                                            isScanning = false
                                        }
                                        else -> {
                                            // Still running
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    // Poster Size Selection Dialog
    if (showPosterSizeDialog) {
        PosterSizeDialog(
            currentSize = posterSize,
            onSizeSelected = { size ->
                viewModel.setPosterSize(size)
                showPosterSizeDialog = false
            },
            onDismiss = { showPosterSizeDialog = false }
        )
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CardBackground.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PrimaryPurple.copy(alpha = 0.15f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Arrow
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsItemWithSwitch(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardBackground.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PrimaryPurple.copy(alpha = 0.15f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Switch
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PrimaryPurple,
                    uncheckedThumbColor = Color.Gray,
                    checkedTrackColor = PrimaryPurple.copy(alpha = 0.5f),
                    uncheckedTrackColor = Color.LightGray
                ),
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
private fun PosterSizeDialog(
    currentSize: PosterSize,
    onSizeSelected: (PosterSize) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundDark,
        title = {
            Text(
                "Poster Size",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PosterSize.entries.forEach { size ->
                    val isSelected = size == currentSize

                    Surface(
                        onClick = { onSizeSelected(size) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) PrimaryPurple.copy(alpha = 0.2f) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Size preview indicator
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.width(40.dp)
                            ) {
                                repeat(size.columns.coerceAtMost(4)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(24.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                if (isSelected) PrimaryPurple
                                                else TextSecondary.copy(alpha = 0.3f)
                                            )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Text(
                                text = size.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) PrimaryPurple else TextPrimary,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = "${size.columns} columns",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}
