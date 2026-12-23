package com.example.graymatter.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.graymatter.android.backup.BackupFrequency
import com.example.graymatter.android.backup.BackupInfo
import com.example.graymatter.android.ui.i18n.LocalAppStrings
import com.example.graymatter.android.ui.theme.GrayMatterColors
import com.example.graymatter.android.ui.theme.GrayMatterTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityBackupScreen(
    securityViewModel: SecurityViewModel,
    backupViewModel: BackupViewModel,
    onExportLibrary: (Uri) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    val securityState by securityViewModel.uiState.collectAsStateWithLifecycle()
    val backupState by backupViewModel.uiState.collectAsStateWithLifecycle()

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf<BackupInfo?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var exportTarget by remember { mutableStateOf<BackupInfo?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val restorePickerWithUri = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestoreDialog = true
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null && exportTarget != null) {
            backupViewModel.exportBackup(exportTarget!!.file, uri)
            exportTarget = null
        }
    }

    val downloadDataLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        uri?.let { onExportLibrary(it) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(securityState.statusMessage) {
        securityState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            securityViewModel.clearStatusMessage()
        }
    }
    LaunchedEffect(backupState.statusMessage) {
        backupState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            backupViewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(backupState.requireRestart) {
        if (backupState.requireRestart) {
            delay(1500)
            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val componentName = intent?.component
            if (componentName != null) {
                context.startActivity(Intent.makeRestartActivityTask(componentName))
                Runtime.getRuntime().exit(0)
            }
        }
    }

    val hasPassword = securityState.isMasterPasswordSet || backupState.isPasswordSet

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = GrayMatterTheme.colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Security, null, tint = GrayMatterTheme.colors.primary, modifier = Modifier.size(22.dp))
                        Text(
                            text = strings.securityAndBackup,
                            color = GrayMatterTheme.colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.back, tint = GrayMatterTheme.colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showHelpDialog = true }) {
                        Icon(Icons.Outlined.Info, strings.help, tint = GrayMatterTheme.colors.textPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GrayMatterTheme.colors.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quick Status Summary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        label = strings.appLock,
                        value = if (securityState.isAppLockEnabled) strings.onLabel else strings.offLabel,
                        isActive = securityState.isAppLockEnabled,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        label = "Back up",
                        value = when {
                            !hasPassword -> "No password"
                            backupState.isBackupEnabled -> backupState.frequency.label
                            else -> strings.offLabel
                        },
                        isActive = hasPassword && backupState.isBackupEnabled,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ── 1. Security ──
            item {
                Spacer(modifier = Modifier.height(4.dp))
                CombinedSectionHeader(icon = Icons.Default.PhonelinkLock, title = strings.securitySection)
            }
            item {
                CombinedSettingsCard {
                    CombinedToggleRow(
                        icon = Icons.Default.Fingerprint,
                        title = strings.appLock,
                        subtitle = strings.appLockSubtitle,
                        checked = securityState.isAppLockEnabled,
                        onCheckedChange = { securityViewModel.setAppLockEnabled(it) }
                    )

                    HorizontalDivider(
                        color = GrayMatterTheme.colors.neutral800,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    CombinedToggleRow(
                        icon = Icons.Default.VisibilityOff,
                        title = strings.screenSecurity,
                        subtitle = strings.screenSecuritySubtitle,
                        checked = securityState.isScreenSecurityEnabled,
                        onCheckedChange = {
                            securityViewModel.setScreenSecurityEnabled(it)
                            val window = (context as? android.app.Activity)?.window
                            if (it) {
                                window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                            } else {
                                window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                            }
                        }
                    )

                    HorizontalDivider(
                        color = GrayMatterTheme.colors.neutral800,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, null, tint = GrayMatterTheme.colors.primary, modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                strings.libraryEncryption,
                                style = MaterialTheme.typography.titleSmall,
                                color = GrayMatterTheme.colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                strings.libraryEncryptionSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = GrayMatterTheme.colors.neutral500
                            )
                        }
                    }
                }
            }

            // ── 2. Encrypted Backups ──
            item {
                Spacer(modifier = Modifier.height(6.dp))
                CombinedSectionHeader(icon = Icons.Default.EnhancedEncryption, title = strings.encryptedBackupsSection)
            }
            item {
                CombinedSettingsCard {
                    // Master Password right beside backups — no screen hopping needed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                strings.masterPassword,
                                style = MaterialTheme.typography.titleSmall,
                                color = GrayMatterTheme.colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (hasPassword) strings.masterPasswordSet else strings.masterPasswordMissing,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasPassword) GrayMatterTheme.colors.primary else GrayMatterColors.Gamboge
                            )
                        }
                        FilledTonalButton(
                            onClick = { showPasswordDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GrayMatterTheme.colors.primary.copy(alpha = 0.15f),
                                contentColor = GrayMatterTheme.colors.primary
                            )
                        ) {
                            Text(if (hasPassword) strings.changePassword else strings.setPassword)
                        }
                    }

                    HorizontalDivider(
                        color = GrayMatterTheme.colors.neutral800,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.automaticBackups,
                                style = MaterialTheme.typography.titleSmall,
                                color = GrayMatterTheme.colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (backupState.isBackupEnabled) strings.backupsScheduled else strings.backupsDisabled,
                                style = MaterialTheme.typography.bodySmall,
                                color = GrayMatterTheme.colors.neutral500
                            )
                        }
                        Switch(
                            checked = backupState.isBackupEnabled,
                            onCheckedChange = { backupViewModel.setBackupEnabled(it) },
                            enabled = hasPassword,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GrayMatterTheme.colors.onPrimary,
                                checkedTrackColor = GrayMatterTheme.colors.primary,
                                uncheckedThumbColor = GrayMatterTheme.colors.neutral500,
                                uncheckedTrackColor = GrayMatterTheme.colors.neutral800
                            )
                        )
                    }

                    if (backupState.isBackupEnabled) {
                        HorizontalDivider(
                            color = GrayMatterTheme.colors.neutral800,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        Text(
                            strings.frequency,
                            style = MaterialTheme.typography.titleSmall,
                            color = GrayMatterTheme.colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BackupFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = backupState.frequency == freq,
                                    onClick = { backupViewModel.setFrequency(freq) },
                                    label = { Text(freq.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GrayMatterTheme.colors.primary.copy(alpha = 0.2f),
                                        selectedLabelColor = GrayMatterTheme.colors.primary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        var showTimePicker by remember { mutableStateOf(false) }
                        val timeStr = if (backupState.is24HourFormat) {
                            String.format("%02d:%02d", backupState.backupTimeHour, backupState.backupTimeMinute)
                        } else {
                            val hour = if (backupState.backupTimeHour % 12 == 0) 12 else backupState.backupTimeHour % 12
                            val amPm = if (backupState.backupTimeHour < 12) "AM" else "PM"
                            String.format("%02d:%02d %s", hour, backupState.backupTimeMinute, amPm)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                strings.timeOfDay,
                                style = MaterialTheme.typography.titleSmall,
                                color = GrayMatterTheme.colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GrayMatterTheme.colors.neutral900)
                                    .border(1.dp, GrayMatterTheme.colors.neutral800, RoundedCornerShape(10.dp))
                                    .clickable { showTimePicker = true }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(timeStr, color = GrayMatterTheme.colors.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (showTimePicker) {
                            CombinedTimePickerDialog(
                                initialHour = backupState.backupTimeHour,
                                initialMinute = backupState.backupTimeMinute,
                                is24Hour = backupState.is24HourFormat,
                                onFormatToggle = { backupViewModel.set24HourFormat(it) },
                                onDismiss = { showTimePicker = false },
                                onConfirm = { hour, minute ->
                                    backupViewModel.setBackupTime(hour, minute)
                                    showTimePicker = false
                                }
                            )
                        }
                    }

                    HorizontalDivider(
                        color = GrayMatterTheme.colors.neutral800,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.keepBackups,
                            style = MaterialTheme.typography.titleSmall,
                            color = GrayMatterTheme.colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        var backupCountStr by remember(backupState.maxBackups) { mutableStateOf(backupState.maxBackups.toString()) }
                        var errorMsg by remember { mutableStateOf<String?>(null) }

                        Column(horizontalAlignment = Alignment.End) {
                            OutlinedTextField(
                                value = backupCountStr,
                                onValueChange = { newValue ->
                                    if (newValue.all { it.isDigit() }) {
                                        backupCountStr = newValue
                                        val num = newValue.toIntOrNull()
                                        when {
                                            num == null -> errorMsg = "Required"
                                            num > 30 -> errorMsg = "Max 30"
                                            num < 1 -> errorMsg = "Min 1"
                                            else -> {
                                                errorMsg = null
                                                backupViewModel.setMaxBackups(num)
                                            }
                                        }
                                    }
                                },
                                isError = errorMsg != null,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.width(80.dp).height(50.dp),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = GrayMatterTheme.colors.textPrimary,
                                    textAlign = TextAlign.Center
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GrayMatterTheme.colors.primary,
                                    unfocusedBorderColor = GrayMatterTheme.colors.neutral700,
                                    errorBorderColor = MaterialTheme.colorScheme.error,
                                    cursorColor = GrayMatterTheme.colors.primary
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                            errorMsg?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { backupViewModel.triggerManualBackup() },
                            enabled = hasPassword && !backupState.isBackingUp,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GrayMatterTheme.colors.primary,
                                contentColor = GrayMatterTheme.colors.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (backupState.isBackingUp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = GrayMatterTheme.colors.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.Backup, null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (backupState.isBackingUp) strings.backingUp else strings.backupNow)
                        }

                        OutlinedButton(
                            onClick = { restorePickerWithUri.launch(arrayOf("*/*")) },
                            enabled = !backupState.isRestoring,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GrayMatterTheme.colors.primary)
                        ) {
                            if (backupState.isRestoring) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = GrayMatterTheme.colors.primary
                                )
                            } else {
                                Icon(Icons.Default.Restore, null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (backupState.isRestoring) strings.restoring else strings.restore)
                        }
                    }
                }
            }

            if (backupState.localBackups.isNotEmpty()) {
                item {
                    CombinedSectionHeader(
                        icon = Icons.Default.Folder,
                        title = "${strings.localBackups} (${backupState.localBackups.size})"
                    )
                }
                items(backupState.localBackups, key = { it.file.absolutePath }) { backup ->
                    CombinedBackupListItem(
                        backup = backup,
                        onExport = {
                            exportTarget = backup
                            exportBackupLauncher.launch(backup.name)
                        },
                        onDelete = { showDeleteConfirm = backup }
                    )
                }
            }

            // ── 3. Download your data (Unencrypted) ──
            item {
                Spacer(modifier = Modifier.height(6.dp))
                CombinedSectionHeader(icon = Icons.Default.Download, title = strings.downloadUnencryptedTitle)
            }
            item {
                CombinedSettingsCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(GrayMatterColors.Gamboge.copy(alpha = 0.1f))
                                .border(1.dp, GrayMatterColors.Gamboge.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = GrayMatterColors.Gamboge,
                                modifier = Modifier.size(18.dp).padding(top = 2.dp)
                            )
                            Text(
                                text = strings.downloadUnencryptedWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = GrayMatterTheme.colors.textPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = { downloadDataLauncher.launch("Relatrix_Library.zip") },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GrayMatterTheme.colors.textPrimary)
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.downloadDataButton, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showPasswordDialog) {
        CombinedPasswordDialog(
            isPasswordSet = hasPassword,
            onVerifyOldPassword = { securityViewModel.verifyMasterPassword(it) },
            onDismiss = { showPasswordDialog = false },
            onConfirm = { newPassword ->
                securityViewModel.setMasterPassword(newPassword)
                backupViewModel.refreshState()
                showPasswordDialog = false
            }
        )
    }

    if (showRestoreDialog && pendingRestoreUri != null) {
        CombinedRestoreDialog(
            onDismiss = {
                showRestoreDialog = false
                pendingRestoreUri = null
            },
            onConfirm = { password ->
                pendingRestoreUri?.let { uri -> backupViewModel.restoreFromBackup(uri, password) }
                showRestoreDialog = false
                pendingRestoreUri = null
            }
        )
    }

    showDeleteConfirm?.let { backup ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            containerColor = GrayMatterTheme.colors.surface,
            title = { Text("Delete Backup?", color = GrayMatterTheme.colors.textPrimary) },
            text = { Text("This will permanently delete ${backup.name}.", color = GrayMatterTheme.colors.neutral400) },
            confirmButton = {
                TextButton(onClick = {
                    backupViewModel.deleteBackup(backup.file)
                    showDeleteConfirm = null
                }) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text(strings.cancel, color = GrayMatterTheme.colors.neutral500)
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = GrayMatterTheme.colors.surface,
            title = { Text(strings.securityAndBackup, color = GrayMatterTheme.colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Encrypted Backups (.gm.bak): Protected by your Master Password so only you can restore them. Export them to safe storage to protect against uninstalling or losing your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GrayMatterTheme.colors.textSecondary
                    )
                    Text(
                        "Download your data (.zip): Exports readable Markdown files and images without encryption. Use this when moving notes to another app, and store the file carefully.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GrayMatterTheme.colors.textSecondary
                    )
                    Text(
                        "If you forget your Master Password, encrypted backups cannot be recovered.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(strings.gotIt, color = GrayMatterTheme.colors.primary)
                }
            }
        )
    }
}

@Composable
private fun StatusPill(
    label: String,
    value: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isActive) GrayMatterTheme.colors.primary.copy(alpha = 0.1f)
                else GrayMatterTheme.colors.surface
            )
            .border(
                1.dp,
                if (isActive) GrayMatterTheme.colors.primary.copy(alpha = 0.35f)
                else GrayMatterTheme.colors.neutral800,
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GrayMatterTheme.colors.neutral500,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isActive) GrayMatterTheme.colors.primary else GrayMatterTheme.colors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun CombinedToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icon, null, tint = GrayMatterTheme.colors.neutral400, modifier = Modifier.size(24.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = GrayMatterTheme.colors.textPrimary, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GrayMatterTheme.colors.neutral500)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GrayMatterTheme.colors.onPrimary,
                checkedTrackColor = GrayMatterTheme.colors.primary,
                uncheckedThumbColor = GrayMatterTheme.colors.neutral500,
                uncheckedTrackColor = GrayMatterTheme.colors.neutral800
            )
        )
    }
}

@Composable
private fun CombinedSectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(icon, null, tint = GrayMatterTheme.colors.neutral500, modifier = Modifier.size(16.dp))
        Text(
            title,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold),
            color = GrayMatterTheme.colors.neutral500
        )
    }
}

@Composable
private fun CombinedSettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GrayMatterTheme.colors.surface)
            .border(1.dp, GrayMatterTheme.colors.neutral800, RoundedCornerShape(16.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun CombinedBackupListItem(
    backup: BackupInfo,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GrayMatterTheme.colors.surface)
            .border(1.dp, GrayMatterTheme.colors.neutral800, RoundedCornerShape(12.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault()).format(Date(backup.timestamp)),
                style = MaterialTheme.typography.bodyMedium,
                color = GrayMatterTheme.colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                when {
                    backup.sizeBytes < 1024 -> "${backup.sizeBytes} B"
                    backup.sizeBytes < 1024 * 1024 -> "${backup.sizeBytes / 1024} KB"
                    else -> String.format("%.1f MB", backup.sizeBytes / (1024.0 * 1024.0))
                },
                style = MaterialTheme.typography.bodySmall,
                color = GrayMatterTheme.colors.neutral500
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onExport, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Upload, "Export", tint = GrayMatterTheme.colors.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, "Delete", tint = GrayMatterTheme.colors.neutral500, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CombinedPasswordDialog(
    isPasswordSet: Boolean,
    onVerifyOldPassword: (String) -> Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var oldPassword by remember { mutableStateOf("") }
    var oldPasswordError by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showOld by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GrayMatterTheme.colors.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GrayMatterTheme.colors.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Lock, null, tint = GrayMatterTheme.colors.primary, modifier = Modifier.size(26.dp))
                    }
                    Text(
                        text = if (isPasswordSet) "Change Password" else "Set Master Password",
                        style = MaterialTheme.typography.titleLarge,
                        color = GrayMatterTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "This encrypts your backups. If forgotten, backups cannot be recovered.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GrayMatterTheme.colors.neutral400,
                        textAlign = TextAlign.Center
                    )
                }

                if (isPasswordSet) {
                    OutlinedTextField(
                        value = oldPassword,
                        onValueChange = { oldPassword = it; oldPasswordError = null },
                        label = { Text("Current Password") },
                        visualTransformation = if (showOld) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showOld = !showOld }) {
                                Icon(if (showOld) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                            }
                        },
                        singleLine = true,
                        isError = oldPasswordError != null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    oldPasswordError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text(if (isPasswordSet) "New Password" else "Password") },
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showNew = !showNew }) {
                            Icon(if (showNew) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; error = null },
                    label = { Text("Confirm Password") },
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showConfirm = !showConfirm }) {
                            Icon(if (showConfirm) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = GrayMatterTheme.colors.neutral400)
                    }
                    Button(
                        onClick = {
                            if (isPasswordSet && !onVerifyOldPassword(oldPassword)) {
                                oldPasswordError = "Incorrect current password"
                                return@Button
                            }
                            when {
                                password.length < 6 -> error = "Minimum 6 characters"
                                password != confirmPassword -> error = "Passwords don't match"
                                else -> onConfirm(password)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GrayMatterTheme.colors.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirm", color = GrayMatterTheme.colors.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CombinedRestoreDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GrayMatterTheme.colors.surface,
        icon = { Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp)) },
        title = { Text("Restore Backup?", color = GrayMatterTheme.colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "This will replace ALL current data with the backup. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GrayMatterTheme.colors.neutral400
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Backup Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (password.isNotEmpty()) onConfirm(password) },
                enabled = password.isNotEmpty()
            ) { Text("Restore", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = GrayMatterTheme.colors.neutral500) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CombinedTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
    onFormatToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = is24Hour
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GrayMatterTheme.colors.surface,
            modifier = Modifier.fillMaxWidth().wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Time", style = MaterialTheme.typography.titleLarge, color = GrayMatterTheme.colors.textPrimary, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = is24Hour, onClick = { onFormatToggle(true) }, label = { Text("24h") })
                        FilterChip(selected = !is24Hour, onClick = { onFormatToggle(false) }, label = { Text("12h") })
                    }
                }
                TimePicker(state = timePickerState)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = GrayMatterTheme.colors.neutral400) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(timePickerState.hour, timePickerState.minute) },
                        colors = ButtonDefaults.buttonColors(containerColor = GrayMatterTheme.colors.primary)
                    ) { Text("Confirm", color = GrayMatterTheme.colors.onPrimary) }
                }
            }
        }
    }
}
