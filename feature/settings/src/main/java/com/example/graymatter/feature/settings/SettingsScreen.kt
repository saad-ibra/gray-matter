package com.example.graymatter.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.graymatter.android.preferences.AppLanguage
import com.example.graymatter.android.preferences.AppPreferences
import com.example.graymatter.android.ui.i18n.LocalAppStrings
import com.example.graymatter.android.ui.theme.GrayMatterTheme
import com.example.graymatter.android.ui.theme.GrayMatterColors
import com.example.graymatter.android.ui.components.TutorialOverlay

@Composable
fun SettingsScreen(
    onNavigateToTemplates: () -> Unit,
    onNavigateToRecentlyDeleted: () -> Unit,
    onNavigateToLookups: () -> Unit,
    onNavigateToSecurityBackup: () -> Unit = {},
    onNavigateToBackupSettings: () -> Unit = onNavigateToSecurityBackup,
    onNavigateToSecuritySettings: () -> Unit = onNavigateToSecurityBackup,
    onNavigateToAppearanceSettings: () -> Unit = {},
    onNavigateToLanguageSettings: () -> Unit = {},
    onNavigateToTags: () -> Unit = {},
    onBackClick: () -> Unit,
    onExportLibrary: (android.net.Uri) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showTutorial by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val appPreferences = remember { AppPreferences.getInstance(context) }
    var currentUrl by remember { mutableStateOf(appPreferences.lookupUrl) }
    val selectedLanguage by appPreferences.languageState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GrayMatterTheme.colors.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                SettingsHeader(strings.settings, strings.back, onBackClick)
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = strings.management,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.textSecondary,
                    modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp)
                )

                SettingsButton(
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    title = strings.templateManagement,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = onNavigateToTemplates
                )
                SettingsButton(
                    icon = Icons.Default.Search,
                    title = strings.lookupManagement,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = onNavigateToLookups
                )
                
                SettingsButton(
                    icon = Icons.Default.Style,
                    title = strings.tagManagement,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = onNavigateToTags
                )
                
                SettingsButton(
                    icon = Icons.Default.Public,
                    title = strings.lookupSearchEngine,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = { showSearchEngineDialog = true }
                )
                
                SettingsButton(
                    icon = Icons.Default.School,
                    title = strings.replayTutorial,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = { showTutorial = true }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = strings.system,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.textSecondary,
                    modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp)
                )

                SettingsButton(
                    icon = Icons.Outlined.Security,
                    title = strings.securityAndBackup,
                    subtitle = strings.securityAndBackupSubtitle,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = onNavigateToSecurityBackup
                )
                SettingsButton(
                    icon = Icons.Default.Language,
                    title = strings.interfaceLanguage,
                    subtitle = if (selectedLanguage == AppLanguage.SYSTEM) strings.systemDefault else selectedLanguage.nativeName,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = onNavigateToLanguageSettings
                )
                SettingsButton(
                    icon = Icons.Default.Palette,
                    title = strings.appearance,
                    subtitle = strings.appearanceSubtitle,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = onNavigateToAppearanceSettings
                )
                SettingsButton(
                    icon = Icons.Default.Restore,
                    title = strings.recentlyDeleted,
                    subtitle = strings.recentlyDeletedSubtitle,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = onNavigateToRecentlyDeleted
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = strings.support,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.textSecondary,
                    modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp)
                )

                SettingsButton(
                    icon = Icons.Default.Mail,
                    title = strings.getInTouch,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://saadibra.mooo.com/contact/"))
                        context.startActivity(intent)
                    }
                )
                SettingsButton(
                    icon = Icons.Default.BugReport,
                    title = strings.helpUsImprove,
                    tint = GrayMatterTheme.colors.primary,
                    onClick = {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/saad-ibra/gray-matter/issues"))
                        context.startActivity(intent)
                    }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showTutorial) {
        TutorialOverlay(onDismiss = { showTutorial = false })
    }

    if (showSearchEngineDialog) {
        var selectedEngine by remember { 
            mutableStateOf(
                when (currentUrl) {
                    "https://duckduckgo.com/?q=" -> "DuckDuckGo"
                    "https://www.google.com/search?q=" -> "Google"
                    "https://www.bing.com/search?q=" -> "Bing"
                    "https://search.yahoo.com/search?p=" -> "Yahoo"
                    else -> "Custom"
                }
            )
        }
        
        AlertDialog(
            onDismissRequest = { showSearchEngineDialog = false },
            title = { Text("Search Engine URL") },
            text = {
                Column {
                    Text("Select your preferred search engine for lookups.", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val engines = listOf("DuckDuckGo", "Google", "Bing", "Yahoo", "Custom")
                    engines.forEach { engine ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    selectedEngine = engine
                                    when (engine) {
                                        "DuckDuckGo" -> currentUrl = "https://duckduckgo.com/?q="
                                        "Google" -> currentUrl = "https://www.google.com/search?q="
                                        "Bing" -> currentUrl = "https://www.bing.com/search?q="
                                        "Yahoo" -> currentUrl = "https://search.yahoo.com/search?p="
                                    }
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = selectedEngine == engine,
                                onClick = { 
                                    selectedEngine = engine
                                    when (engine) {
                                        "DuckDuckGo" -> currentUrl = "https://duckduckgo.com/?q="
                                        "Google" -> currentUrl = "https://www.google.com/search?q="
                                        "Bing" -> currentUrl = "https://www.bing.com/search?q="
                                        "Yahoo" -> currentUrl = "https://search.yahoo.com/search?p="
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(engine)
                        }
                    }
                    
                    if (selectedEngine == "Custom") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Enter custom URL prefix (selected text will be appended):", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = currentUrl,
                            onValueChange = { currentUrl = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    appPreferences.lookupUrl = currentUrl
                    showSearchEngineDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    currentUrl = appPreferences.lookupUrl
                    showSearchEngineDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    tint: androidx.compose.ui.graphics.Color = GrayMatterTheme.colors.primary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(GrayMatterTheme.colors.surface)
            .border(1.dp, GrayMatterTheme.colors.neutral800, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = GrayMatterTheme.colors.textPrimary
                    )
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = GrayMatterTheme.colors.neutral500
                        )
                    }
                }
            }
            Icon(Icons.Default.ChevronRight, null, tint = GrayMatterTheme.colors.neutral700)
        }
    }
}

@Composable
private fun SettingsHeader(title: String, backLabel: String, onBackClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .padding(end = 16.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(GrayMatterTheme.colors.surfaceCard)
                .border(1.dp, GrayMatterTheme.colors.neutral800, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = backLabel,
                tint = GrayMatterTheme.colors.textPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = GrayMatterTheme.colors.textPrimary
        )
    }
}
