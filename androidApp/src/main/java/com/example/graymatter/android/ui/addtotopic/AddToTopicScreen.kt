package com.example.graymatter.android.ui.addtotopic

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.graymatter.android.ui.theme.GrayMatterTheme
import com.example.graymatter.domain.Topic
import com.example.graymatter.domain.ancestorChainOf
import com.example.graymatter.domain.toHierarchicalOrder
import kotlinx.coroutines.launch

@Composable
fun AddToTopicScreen(
    topics: List<Topic>,
    onSelectTopic: (Topic) -> Unit,
    onCreateNewTopic: (String) -> Unit,
    currentTopicName: String? = null,
    currentTopicId: String? = null,
    onSelectTopicId: ((String) -> Unit)? = null,
    onCreateTopicInParent: (suspend (name: String, parentId: String?) -> String)? = null,
    onCreateTopicPath: (suspend (segments: List<String>, startParentId: String?) -> String)? = null,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    val breadcrumbScrollState = rememberScrollState()

    var searchQuery by remember { mutableStateOf("") }
    var currentParentId by remember { mutableStateOf<String?>(null) }
    var hasInitializedFromCurrent by remember { mutableStateOf(false) }
    var isCreating by remember { mutableStateOf(false) }
    val pendingTopics = remember { mutableStateMapOf<String, Topic>() }

    // Merge real DB topics with optimistically created topics so breadcrumbs never flicker
    val effectiveTopics = remember(topics, pendingTopics.values.toList()) {
        val realIds = topics.mapTo(HashSet()) { it.id }
        val extras = pendingTopics.values.filter { it.id !in realIds }
        topics + extras
    }

    LaunchedEffect(topics) {
        val realIds = topics.mapTo(HashSet()) { it.id }
        realIds.forEach { pendingTopics.remove(it) }
    }

    val topicMap = remember(effectiveTopics) { effectiveTopics.associateBy { it.id } }
    val validTopicIds = remember(effectiveTopics) { topicMap.keys }

    // When moving an existing entry, start at its current topic's parent so siblings are visible
    LaunchedEffect(currentTopicId, topicMap) {
        if (!hasInitializedFromCurrent && currentTopicId != null) {
            val current = topicMap[currentTopicId]
            if (current != null) {
                currentParentId = current.parentId?.takeIf { it in validTopicIds }
                hasInitializedFromCurrent = true
            }
        }
    }

    // Safety guard: if currentParentId disappears (e.g. deleted externally), fall back to root
    LaunchedEffect(validTopicIds, currentParentId) {
        if (currentParentId != null && currentParentId !in validTopicIds) {
            currentParentId = null
        }
    }

    val currentParent = currentParentId?.let { topicMap[it] }
    val ancestorChain = remember(effectiveTopics, currentParentId) {
        if (currentParentId == null) emptyList()
        else effectiveTopics.ancestorChainOf(currentParentId!!)
    }
    val fullCurrentPath = remember(ancestorChain, currentParent) {
        if (currentParent == null) emptyList()
        else ancestorChain + currentParent
    }

    // Auto-scroll breadcrumb trail to the right when drilling deeper
    LaunchedEffect(fullCurrentPath.size) {
        breadcrumbScrollState.animateScrollTo(breadcrumbScrollState.maxValue)
    }

    val subtopicCountMap = remember(effectiveTopics) {
        effectiveTopics
            .filter { it.parentId != null && it.parentId in validTopicIds }
            .groupingBy { it.parentId!! }
            .eachCount()
    }

    // Step up one level on system Back; stay locked at root to enforce Topic > Resource hierarchy
    BackHandler(enabled = true) {
        if (currentParentId != null) {
            currentParentId = currentParent?.parentId?.takeIf { it in validTopicIds }
            searchQuery = ""
        }
    }

    val assignById: (String) -> Unit = { topicId ->
        val found = topicMap[topicId]
        if (onSelectTopicId != null) {
            onSelectTopicId(topicId)
        } else if (found != null) {
            onSelectTopic(found)
        }
    }

    val isMovingExisting = currentTopicName != null
    val actionVerb = if (isMovingExisting) "Move" else "Save"

    val createAndOptionallyOpen: (String, Boolean) -> Unit = { rawName, openAfterCreate ->
        val cleanName = rawName.trim()
        if (cleanName.isNotEmpty() && !isCreating) {
            if (onCreateTopicInParent != null) {
                isCreating = true
                coroutineScope.launch {
                    try {
                        val targetParentId = currentParentId
                        val newId = onCreateTopicInParent(cleanName, targetParentId)
                        if (openAfterCreate) {
                            pendingTopics[newId] = Topic(
                                id = newId,
                                name = cleanName,
                                notes = null,
                                resourceCount = 0,
                                updatedAt = System.currentTimeMillis(),
                                parentId = targetParentId
                            )
                            currentParentId = newId
                            searchQuery = ""
                        } else {
                            assignById(newId)
                        }
                    } finally {
                        isCreating = false
                    }
                }
            } else {
                onCreateNewTopic(cleanName)
            }
        }
    }

    val createPathAndOptionallyOpen: (List<String>, Boolean) -> Unit = { segments, openAfterCreate ->
        val cleanSegments = segments.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanSegments.isNotEmpty() && !isCreating) {
            if (onCreateTopicPath != null) {
                isCreating = true
                coroutineScope.launch {
                    try {
                        val startParent = currentParentId
                        val finalId = onCreateTopicPath(cleanSegments, startParent)
                        if (openAfterCreate) {
                            // Optimistically mirror any missing nodes along the path for instant breadcrumbs
                            var rollingParent = startParent
                            cleanSegments.forEachIndexed { index, seg ->
                                val existing = effectiveTopics.firstOrNull {
                                    it.parentId == rollingParent && it.name.equals(seg, ignoreCase = true)
                                }
                                if (existing != null) {
                                    rollingParent = existing.id
                                } else if (index == cleanSegments.lastIndex) {
                                    pendingTopics[finalId] = Topic(
                                        id = finalId,
                                        name = seg,
                                        notes = null,
                                        resourceCount = 0,
                                        updatedAt = System.currentTimeMillis(),
                                        parentId = rollingParent
                                    )
                                    rollingParent = finalId
                                }
                            }
                            currentParentId = finalId
                            searchQuery = ""
                        } else {
                            assignById(finalId)
                        }
                    } finally {
                        isCreating = false
                    }
                }
            } else {
                onCreateNewTopic(cleanSegments.last())
            }
        }
    }

    val currentLevelTopics = remember(effectiveTopics, validTopicIds, currentParentId) {
        effectiveTopics.filter { topic ->
            val effectiveParent = topic.parentId?.takeIf { it in validTopicIds }
            effectiveParent == currentParentId
        }
    }

    val trimmedQuery = searchQuery.trim()
    val pathSeparator = remember(trimmedQuery) {
        when {
            trimmedQuery.contains(">") -> ">"
            trimmedQuery.contains("/") -> "/"
            else -> null
        }
    }
    val parsedPathSegments = remember(trimmedQuery, pathSeparator) {
        if (pathSeparator == null) emptyList()
        else trimmedQuery.split(pathSeparator).map { it.trim() }.filter { it.isNotBlank() }
    }
    val isMultiSegmentPath = parsedPathSegments.size >= 2

    val exactMatchAtCurrentLevel = remember(currentLevelTopics, trimmedQuery) {
        trimmedQuery.isNotBlank() && currentLevelTopics.any { it.name.equals(trimmedQuery, ignoreCase = true) }
    }

    // Search results across current level + rest of tree
    val hierarchicalAll = remember(effectiveTopics) { effectiveTopics.toHierarchicalOrder() }
    val matchingCurrentLevel = remember(currentLevelTopics, trimmedQuery) {
        if (trimmedQuery.isBlank()) currentLevelTopics
        else currentLevelTopics.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
    }
    val matchingElsewhere = remember(hierarchicalAll, currentParentId, trimmedQuery) {
        if (trimmedQuery.isBlank()) emptyList()
        else {
            val currentIds = currentLevelTopics.mapTo(HashSet()) { it.id }
            hierarchicalAll.filter { item ->
                item.topic.id !in currentIds &&
                    item.topic.name.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val levelLabel = when (fullCurrentPath.size) {
        0 -> "topic"
        1 -> "subtopic"
        else -> "sub-subtopic"
    }
    val parentContextLabel = fullCurrentPath.joinToString(" › ") { it.name }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GrayMatterTheme.colors.background)
            .imePadding()
    ) {
        // Header with optional Up button when browsing inside a topic
        AddToTopicHeader(
            currentTopicName = currentTopicName,
            canGoUp = currentParentId != null,
            onGoUp = {
                currentParentId = currentParent?.parentId?.takeIf { it in validTopicIds }
                searchQuery = ""
            },
            modifier = Modifier.statusBarsPadding()
        )

        // Interactive Breadcrumb Trail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(breadcrumbScrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BreadcrumbChip(
                label = "All Topics",
                isRoot = true,
                isActive = currentParentId == null,
                onClick = {
                    currentParentId = null
                    searchQuery = ""
                }
            )
            fullCurrentPath.forEachIndexed { idx, crumb ->
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = GrayMatterTheme.colors.neutral600,
                    modifier = Modifier.size(16.dp)
                )
                BreadcrumbChip(
                    label = crumb.name,
                    isRoot = false,
                    isActive = idx == fullCurrentPath.lastIndex,
                    onClick = {
                        currentParentId = crumb.id
                        searchQuery = ""
                    }
                )
            }
        }

        // Context-aware Search / Create Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(GrayMatterTheme.colors.neutral900)
                .border(1.dp, GrayMatterTheme.colors.surfaceBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = GrayMatterTheme.colors.neutral500,
                    modifier = Modifier.size(20.dp)
                )

                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = GrayMatterTheme.colors.textPrimary,
                        fontSize = 15.sp
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(GrayMatterTheme.colors.textPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocusRequester),
                    decorationBox = { innerTextField ->
                        Box {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = if (currentParent == null) {
                                        "Search, create, or type A > B > C..."
                                    } else {
                                        "Search or create $levelLabel in \"${currentParent.name}\"..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = GrayMatterTheme.colors.neutral600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = GrayMatterTheme.colors.neutral500,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Subtle helper hint for nested path creation when at root with empty query
        if (trimmedQuery.isEmpty() && currentParent == null) {
            Text(
                text = "Tap a topic to open it & add subtopics, or tap $actionVerb to pick it directly.",
                style = MaterialTheme.typography.labelSmall,
                color = GrayMatterTheme.colors.neutral500,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
        }

        // Scrollable Content
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = if (currentParent != null) 24.dp else 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Smart Nested Path Create Option (e.g. "Science > Physics > Quantum")
            if (isMultiSegmentPath && onCreateTopicPath != null) {
                item(key = "__create_path__") {
                    val previewPath = if (currentParent == null) {
                        parsedPathSegments.joinToString(" › ")
                    } else {
                        "$parentContextLabel › ${parsedPathSegments.joinToString(" › ")}"
                    }
                    CreateTopicCard(
                        title = "Create nested path & $actionVerb",
                        subtitle = previewPath,
                        helperText = "Reuses existing topics and creates missing levels",
                        enabled = !isCreating,
                        showOpenAndNest = onCreateTopicInParent != null,
                        onPrimaryClick = { createPathAndOptionallyOpen(parsedPathSegments, false) },
                        onCreateAndOpenClick = { createPathAndOptionallyOpen(parsedPathSegments, true) }
                    )
                }
            }

            // 2. Single Topic / Subtopic / Sub-subtopic Create Card
            if (trimmedQuery.isNotBlank() && !exactMatchAtCurrentLevel && !(isMultiSegmentPath && pathSeparator == ">")) {
                item(key = "__create_single__") {
                    val titleText = if (currentParent == null) {
                        "Create \"$trimmedQuery\" & $actionVerb"
                    } else {
                        "Create $levelLabel \"$trimmedQuery\""
                    }
                    val subtitleText = if (currentParent == null) {
                        "Top-level topic"
                    } else {
                        "inside $parentContextLabel"
                    }
                    CreateTopicCard(
                        title = titleText,
                        subtitle = subtitleText,
                        helperText = if (onCreateTopicInParent != null) "Tap Nest to open it and add a topic inside" else null,
                        enabled = !isCreating,
                        showOpenAndNest = onCreateTopicInParent != null,
                        onPrimaryClick = { createAndOptionallyOpen(trimmedQuery, false) },
                        onCreateAndOpenClick = { createAndOptionallyOpen(trimmedQuery, true) }
                    )
                }
            }

            // 3. Inline "New subtopic" shortcut row when browsing with empty search
            if (trimmedQuery.isBlank() && onCreateTopicInParent != null) {
                item(key = "__inline_new__") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                GrayMatterTheme.colors.primary.copy(alpha = 0.25f),
                                RoundedCornerShape(12.dp)
                            )
                            .background(GrayMatterTheme.colors.primary.copy(alpha = 0.06f))
                            .clickable { searchFocusRequester.requestFocus() }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = null,
                            tint = GrayMatterTheme.colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (currentParent == null) {
                                "New topic (or path like Science > Physics)"
                            } else {
                                "New $levelLabel inside \"${currentParent.name}\""
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = GrayMatterTheme.colors.primary
                        )
                    }
                }
            }

            // 4. Section Header for Current Level
            if (matchingCurrentLevel.isNotEmpty()) {
                item(key = "__header_current__") {
                    SectionLabel(
                        text = when {
                            currentParent == null && trimmedQuery.isBlank() -> "TOPICS (${matchingCurrentLevel.size})"
                            currentParent == null -> "TOP-LEVEL MATCHES (${matchingCurrentLevel.size})"
                            trimmedQuery.isBlank() -> "INSIDE \"${currentParent.name.uppercase()}\" (${matchingCurrentLevel.size})"
                            else -> "MATCHES IN \"${currentParent.name.uppercase()}\" (${matchingCurrentLevel.size})"
                        }
                    )
                }

                items(matchingCurrentLevel, key = { it.id }) { topic ->
                    val childCount = subtopicCountMap[topic.id] ?: 0
                    TopicBrowserRow(
                        topic = topic,
                        subtopicCount = childCount,
                        isNestedIcon = currentParent != null,
                        parentPathHint = null,
                        isCurrentAssigned = topic.id == currentTopicId,
                        actionLabel = actionVerb,
                        onOpenFolder = {
                            currentParentId = topic.id
                            searchQuery = ""
                        },
                        onPickTopic = { assignById(topic.id) }
                    )
                }
            } else if (trimmedQuery.isBlank()) {
                item(key = "__empty_level__") {
                    EmptyLevelCard(
                        currentParentName = currentParent?.name,
                        levelLabel = levelLabel
                    )
                }
            }

            // 5. Other Matches across the full hierarchy when searching
            if (matchingElsewhere.isNotEmpty()) {
                item(key = "__header_other__") {
                    SectionLabel(text = "OTHER TOPICS (${matchingElsewhere.size})")
                }

                items(matchingElsewhere, key = { "other_${it.topic.id}" }) { item ->
                    val topic = item.topic
                    val chain = effectiveTopics.ancestorChainOf(topic.id)
                    val parentPath = chain.takeIf { it.isNotEmpty() }?.joinToString(" › ") { it.name }
                    TopicBrowserRow(
                        topic = topic,
                        subtopicCount = subtopicCountMap[topic.id] ?: 0,
                        isNestedIcon = chain.isNotEmpty(),
                        parentPathHint = parentPath,
                        isCurrentAssigned = topic.id == currentTopicId,
                        actionLabel = actionVerb,
                        onOpenFolder = {
                            currentParentId = topic.id
                            searchQuery = ""
                        },
                        onPickTopic = { assignById(topic.id) }
                    )
                }
            }
        }

        // Sticky Bottom Confirm Bar when inside any topic/subtopic/sub-subtopic
        AnimatedVisibility(
            visible = currentParent != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            currentParent?.let { target ->
                val isCurrentTarget = target.id == currentTopicId
                Surface(
                    color = GrayMatterTheme.colors.surface,
                    shadowElevation = 12.dp,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = GrayMatterTheme.colors.neutral800)
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Button(
                            onClick = { assignById(target.id) },
                            enabled = !isCurrentTarget && !isCreating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GrayMatterTheme.colors.primary,
                                contentColor = GrayMatterTheme.colors.onPrimary,
                                disabledContainerColor = GrayMatterTheme.colors.neutral800,
                                disabledContentColor = GrayMatterTheme.colors.neutral500
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isCurrentTarget) {
                                        "Already in \"${target.name}\""
                                    } else {
                                        "$actionVerb to \"${target.name}\""
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (fullCurrentPath.size > 1) {
                                    Text(
                                        text = parentContextLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddToTopicHeader(
    currentTopicName: String? = null,
    canGoUp: Boolean = false,
    onGoUp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        if (canGoUp) {
            IconButton(
                onClick = onGoUp,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Up one level",
                    tint = GrayMatterTheme.colors.textPrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (currentTopicName != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currentTopicName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = GrayMatterTheme.colors.neutral500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = GrayMatterTheme.colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Move Entry",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GrayMatterTheme.colors.textPrimary
                    )
                }
            } else {
                Text(
                    text = "Organize Entry",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.textPrimary
                )
                Text(
                    text = "Choose a topic, subtopic, or create one",
                    style = MaterialTheme.typography.labelSmall,
                    color = GrayMatterTheme.colors.neutral500
                )
            }
        }
    }
}

@Composable
private fun BreadcrumbChip(
    label: String,
    isRoot: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isActive) {
        GrayMatterTheme.colors.primary.copy(alpha = 0.16f)
    } else {
        GrayMatterTheme.colors.surface
    }
    val borderColor = if (isActive) {
        GrayMatterTheme.colors.primary.copy(alpha = 0.45f)
    } else {
        GrayMatterTheme.colors.neutral800
    }
    val contentColor = if (isActive) {
        GrayMatterTheme.colors.primary
    } else {
        GrayMatterTheme.colors.textSecondary
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = if (isRoot) Icons.Default.Home else Icons.Default.FolderOpen,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        color = GrayMatterTheme.colors.neutral500,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
    )
}

@Composable
private fun TopicBrowserRow(
    topic: Topic,
    subtopicCount: Int,
    isNestedIcon: Boolean,
    parentPathHint: String?,
    isCurrentAssigned: Boolean,
    actionLabel: String,
    onOpenFolder: () -> Unit,
    onPickTopic: () -> Unit
) {
    val accentColor = remember(topic.color) { parseTopicColor(topic.color) }
    val iconColor = accentColor ?: GrayMatterTheme.colors.primary
    val metaText = when {
        subtopicCount > 0 && topic.resourceCount > 0 ->
            "$subtopicCount subtopic${if (subtopicCount == 1) "" else "s"} · ${topic.resourceCount} resource${if (topic.resourceCount == 1) "" else "s"}"
        subtopicCount > 0 ->
            "$subtopicCount subtopic${if (subtopicCount == 1) "" else "s"}"
        topic.resourceCount > 0 ->
            "${topic.resourceCount} resource${if (topic.resourceCount == 1) "" else "s"}"
        else -> "Empty"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GrayMatterTheme.colors.surface)
            .border(
                width = 1.dp,
                color = if (isCurrentAssigned) {
                    GrayMatterTheme.colors.primary.copy(alpha = 0.5f)
                } else {
                    GrayMatterTheme.colors.neutral800
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onOpenFolder)
            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconColor.copy(alpha = 0.14f))
                .border(1.dp, iconColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isNestedIcon) Icons.Default.SubdirectoryArrowRight else Icons.Default.Folder,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = topic.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = GrayMatterTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (parentPathHint != null) {
                Text(
                    text = "in $parentPathHint",
                    style = MaterialTheme.typography.labelSmall,
                    color = GrayMatterTheme.colors.primary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = metaText,
                style = MaterialTheme.typography.labelSmall,
                color = GrayMatterTheme.colors.neutral500,
                maxLines = 1
            )
        }

        // Quick 1-tap assign pill (clearly separated from row tap which drills into subtopics)
        if (isCurrentAssigned) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(GrayMatterTheme.colors.neutral800)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Current",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = GrayMatterTheme.colors.neutral400
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(GrayMatterTheme.colors.primary.copy(alpha = 0.14f))
                    .border(
                        1.dp,
                        GrayMatterTheme.colors.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable(onClick = onPickTopic)
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.primary
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Open subtopics",
            tint = GrayMatterTheme.colors.neutral600,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CreateTopicCard(
    title: String,
    subtitle: String,
    helperText: String? = null,
    enabled: Boolean,
    showOpenAndNest: Boolean,
    onPrimaryClick: () -> Unit,
    onCreateAndOpenClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GrayMatterTheme.colors.primary.copy(alpha = 0.12f))
            .border(1.dp, GrayMatterTheme.colors.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onPrimaryClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(GrayMatterTheme.colors.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!enabled) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = GrayMatterTheme.colors.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = GrayMatterTheme.colors.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = GrayMatterTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showOpenAndNest) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GrayMatterTheme.colors.surface)
                        .border(1.dp, GrayMatterTheme.colors.primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled, onClick = onCreateAndOpenClick)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = "Create and add subtopic inside",
                        tint = GrayMatterTheme.colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Nest",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GrayMatterTheme.colors.primary
                    )
                }
            }
        }

        if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = GrayMatterTheme.colors.neutral500
            )
        }
    }
}

@Composable
private fun EmptyLevelCard(
    currentParentName: String?,
    levelLabel: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.FolderOpen,
            contentDescription = null,
            tint = GrayMatterTheme.colors.neutral600,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = if (currentParentName == null) {
                "No topics yet"
            } else {
                "No subtopics in \"$currentParentName\" yet"
            },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = GrayMatterTheme.colors.textSecondary
        )
        Text(
            text = if (currentParentName == null) {
                "Type a topic name above — or use A > B > C to create nested topics in one step."
            } else {
                "Type a name above to create a $levelLabel, or use the button below to save here."
            },
            style = MaterialTheme.typography.bodySmall,
            color = GrayMatterTheme.colors.neutral500,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

private fun parseTopicColor(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        null
    }
}
