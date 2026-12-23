package com.example.graymatter.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.graymatter.android.preferences.AppLanguage
import com.example.graymatter.android.preferences.AppPreferences
import com.example.graymatter.android.ui.i18n.LocalAppStrings
import com.example.graymatter.android.ui.theme.GrayMatterTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSettingsScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val selectedLanguage by appPreferences.languageState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) AppLanguage.entries
        else AppLanguage.entries.filter {
            it.nativeName.contains(q, ignoreCase = true) ||
                it.englishName.contains(q, ignoreCase = true) ||
                it.tag.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = GrayMatterTheme.colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = GrayMatterTheme.colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.interfaceLanguage,
                            color = GrayMatterTheme.colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back,
                            tint = GrayMatterTheme.colors.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GrayMatterTheme.colors.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchLanguages, color = GrayMatterTheme.colors.neutral500) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = GrayMatterTheme.colors.neutral500)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = GrayMatterTheme.colors.neutral500)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GrayMatterTheme.colors.surface,
                    unfocusedContainerColor = GrayMatterTheme.colors.surface,
                    focusedBorderColor = GrayMatterTheme.colors.primary,
                    unfocusedBorderColor = GrayMatterTheme.colors.neutral800,
                    focusedTextColor = GrayMatterTheme.colors.textPrimary,
                    unfocusedTextColor = GrayMatterTheme.colors.textPrimary,
                    cursorColor = GrayMatterTheme.colors.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredLanguages, key = { it.tag }) { language ->
                    val isSelected = selectedLanguage == language
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) GrayMatterTheme.colors.primary.copy(alpha = 0.12f)
                                else GrayMatterTheme.colors.surface
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) GrayMatterTheme.colors.primary.copy(alpha = 0.45f)
                                else GrayMatterTheme.colors.neutral800,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                appPreferences.appLanguage = language
                                appPreferences.applyAppLocale(context, language)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.SYSTEM) strings.systemDefault else language.nativeName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSelected) GrayMatterTheme.colors.primary else GrayMatterTheme.colors.textPrimary
                                )
                                if (language.isRtl) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(GrayMatterTheme.colors.neutral800)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "RTL",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = GrayMatterTheme.colors.neutral400
                                        )
                                    }
                                }
                            }
                            if (language == AppLanguage.SYSTEM) {
                                Text(
                                    text = strings.followDeviceLanguage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GrayMatterTheme.colors.neutral500
                                )
                            } else if (language.nativeName != language.englishName) {
                                Text(
                                    text = language.englishName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GrayMatterTheme.colors.neutral500
                                )
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = GrayMatterTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
