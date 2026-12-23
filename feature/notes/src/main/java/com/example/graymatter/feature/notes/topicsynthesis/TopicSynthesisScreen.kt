package com.example.graymatter.feature.notes.topicsynthesis
import androidx.compose.animation.core.*

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.graymatter.android.ui.theme.GrayMatterColors
import com.example.graymatter.android.ui.theme.GrayMatterTheme
import com.example.graymatter.domain.Resource
import com.example.graymatter.domain.ResourceType
import com.example.graymatter.domain.Topic
import com.example.graymatter.domain.ancestorChainOf
import com.example.graymatter.domain.toHierarchicalOrder
import com.example.graymatter.android.ui.components.MarkdownEditor

/**
 * Topic Synthesis Screen.
 * Lists resources and allows adding a topic overview with a robust markdown editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicSynthesisScreen(
    topic: Topic?,
    resources: List<Resource>,
    onBackClick: () -> Unit,
    onAddResource: () -> Unit,
    onResourceClick: (Resource) -> Unit,
    onSaveOverallOpinion: (String, List<com.example.graymatter.domain.ReferenceSelectorItem>) -> Unit,
    onDeleteTopic: () -> Unit,
    onRenameTopic: (String) -> Unit,
    onExport: () -> Unit,
    onExportPdf: () -> Unit,
    onViewInGraph: (String) -> Unit,
    onLoadLinks: (String) -> kotlinx.coroutines.flow.Flow<List<com.example.graymatter.domain.ReferenceSelectorItem>>,
    referenceSelectorViewModel: com.example.graymatter.viewmodel.ReferenceSelectorViewModel? = null,
    topics: List<Topic> = emptyList(),
    onTopicClick: (Topic) -> Unit = {},
    onCreateSubtopic: (String) -> Unit = {},
    onMoveTopic: (String, String?) -> Unit = { _, _ -> },
    onDeleteResources: (List<String>) -> List<String> = { emptyList() },
    onUndoDeleteResources: (List<String>) -> Unit = {},
    onMoveResources: (List<String>, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (topic == null) return

    var showEditor by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var showReferenceSelector by remember { mutableStateOf(false) }
    var selectedReferences by remember { mutableStateOf<List<com.example.graymatter.domain.ReferenceSelectorItem>>(emptyList()) }
    var referenceToInsert by remember { mutableStateOf<String?>(null) }
    var currentEditorText by remember { mutableStateOf(topic.notes ?: "") }

    // Load existing references on startup
    LaunchedEffect(topic.id) {
        if (referenceSelectorViewModel != null) {
            onLoadLinks(topic.id).collect { links ->
                selectedReferences = links
            }
        }
    }

    // Robust reference synchronizer (matches NewEntryScreen)
    LaunchedEffect(currentEditorText) {
        val regex = Regex("\\[\\[(.*?)\\]\\]")
        val foundTexts = regex.findAll(currentEditorText).map { it.groupValues[1] }.toSet()
        
        selectedReferences = selectedReferences.filter { ref ->
            val refText = when (ref) {
                is com.example.graymatter.domain.ReferenceSelectorItem.TopicItem -> ref.name
                is com.example.graymatter.domain.ReferenceSelectorItem.ResourceItem -> ref.title
                is com.example.graymatter.domain.ReferenceSelectorItem.DetailItem -> ref.snippet
            }
            foundTexts.contains(refText) || foundTexts.any { it.endsWith(refText) }
        }.distinctBy { it.id }
    }
    
    var showRenameDialog by remember { mutableStateOf(false) }
    var showCreateSubtopicDialog by remember { mutableStateOf(false) }
    var newSubtopicName by remember { mutableStateOf("") }
    var showMoveTopicSheet by remember { mutableStateOf(false) }
    var showPullTopicSheet by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    val selectedResources = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    var showMoveSheet by remember { mutableStateOf(false) }
    var deletedResourcesInfo by remember { mutableStateOf<List<String>?>(null) }

    val subtopics = remember(topics, topic.id) { topics.filter { it.parentId == topic.id } }
    val ancestorChain = remember(topics, topic.id) { topics.ancestorChainOf(topic.id) }
    val subtopicCountMap = remember(topics) {
        topics.filter { it.parentId != null }.groupingBy { it.parentId!! }.eachCount()
    }
    
    androidx.activity.compose.BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedResources.clear()
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val appPreferences = remember { com.example.graymatter.android.preferences.AppPreferences.getInstance(context) }
    
    var topicSortOption by remember(topic.id) { 
        mutableStateOf(
            try { com.example.graymatter.android.ui.components.SortOption.valueOf(appPreferences.getTopicSortOption(topic.id)) }
            catch (e: Exception) { com.example.graymatter.android.ui.components.SortOption.DATE_MODIFIED }
        ) 
    }
    var groupOption by remember(topic.id) { 
        mutableStateOf(
            try { com.example.graymatter.android.ui.components.GroupOption.valueOf(appPreferences.getTopicGroupOption(topic.id)) }
            catch (e: Exception) { com.example.graymatter.android.ui.components.GroupOption.NONE }
        ) 
    }
    
    LaunchedEffect(topicSortOption, topic.id) {
        appPreferences.setTopicSortOption(topic.id, topicSortOption.name)
    }
    LaunchedEffect(groupOption, topic.id) {
        appPreferences.setTopicGroupOption(topic.id, groupOption.name)
    }
    var showSortDialog by remember { mutableStateOf(false) }
    
    val sortedResources = remember(resources, topicSortOption) {
        when (topicSortOption) {
            com.example.graymatter.android.ui.components.SortOption.DATE_MODIFIED -> resources.sortedByDescending { it.createdAt }
            com.example.graymatter.android.ui.components.SortOption.ALPHABETICAL_ASC -> resources.sortedBy { it.title?.lowercase() ?: "" }
            com.example.graymatter.android.ui.components.SortOption.ALPHABETICAL_DESC -> resources.sortedByDescending { it.title?.lowercase() ?: "" }
            else -> resources
        }
    }

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
    if (showEditor) {
        MarkdownEditor(
            title = topic.name,
            initialText = topic.notes ?: "",
            onBackClick = { showEditor = false },
            onSave = { content -> 
                onSaveOverallOpinion(content, selectedReferences)
                showEditor = false
            },
            onTextChange = { currentEditorText = it },
            initialPreviewMode = topic.notes?.isNotBlank() == true,
            onShowReferenceSelector = { 
                referenceSelectorViewModel?.clearSelection()
                showReferenceSelector = true 
            },
            referenceToInsert = referenceToInsert,
            onReferenceInserted = { referenceToInsert = null }
        )
        
        if (showReferenceSelector && referenceSelectorViewModel != null) {
            com.example.graymatter.android.ui.components.ReferenceSelectorSheet(
                viewModel = referenceSelectorViewModel,
                onDismissRequest = { showReferenceSelector = false },
                onConfirm = { items ->
                    showReferenceSelector = false
                    if (items.isNotEmpty()) {
                        selectedReferences = (selectedReferences + items).distinctBy { it.id }
                        val item = items.first()
                        val text = when (item) {
                            is com.example.graymatter.domain.ReferenceSelectorItem.TopicItem -> "Topic: ${item.name}"
                            is com.example.graymatter.domain.ReferenceSelectorItem.ResourceItem -> "Resource: ${item.title}"
                            is com.example.graymatter.domain.ReferenceSelectorItem.DetailItem -> "Opinion: ${item.snippet.take(15)}..."
                        }
                        referenceToInsert = "[[$text]]"
                    }
                }
            )
        }
    } else {
        Scaffold(
            modifier = androidx.compose.ui.Modifier
                .fillMaxSize()
                .background(GrayMatterTheme.colors.background),
            containerColor = GrayMatterTheme.colors.background
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (selectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GrayMatterTheme.colors.surface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectionMode = false; selectedResources.clear() }) {
                            Icon(Icons.Default.Close, "Cancel Selection", tint = GrayMatterTheme.colors.textPrimary)
                        }
                        Text(
                            text = "${selectedResources.size} Selected",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GrayMatterTheme.colors.textPrimary,
                            modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
                        )
                        IconButton(onClick = { 
                            if (selectedResources.size == resources.size) {
                                selectedResources.clear()
                            } else {
                                selectedResources.clear()
                                selectedResources.addAll(resources.map { it.id })
                            }
                        }) {
                            Icon(Icons.Default.SelectAll, "Select All", tint = GrayMatterTheme.colors.primary)
                        }
                        IconButton(onClick = { showMoveSheet = true }) {
                            Icon(Icons.Default.DriveFileMove, "Move to Topic", tint = GrayMatterTheme.colors.primary)
                        }
                        IconButton(onClick = { 
                            val ids = selectedResources.toList()
                            val entryIds = onDeleteResources(ids)
                            deletedResourcesInfo = entryIds
                            selectionMode = false
                            selectedResources.clear()
                        }) {
                            Icon(Icons.Default.Delete, "Delete", tint = GrayMatterTheme.colors.error)
                        }
                    }
                } else {
                    TopicHeader(
                        topicName = topic.name,
                        onBackClick = onBackClick,
                        onRenameClick = { showRenameDialog = true },
                        onNewSubtopicClick = { showCreateSubtopicDialog = true },
                        onMoveTopicClick = { showMoveTopicSheet = true },
                        onDeleteClick = { showDeleteConfirm = true },
                        onExportClick = onExport,
                        onExportPdfClick = onExportPdf,
                        onViewInGraphClick = { onViewInGraph(topic.id) },
                        onSortClick = { showSortDialog = true },
                        onSelectResourcesClick = { selectionMode = true }
                    )
                    if (ancestorChain.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = GrayMatterTheme.colors.neutral500,
                                modifier = Modifier.size(14.dp)
                            )
                            ancestorChain.forEachIndexed { idx, ancestor ->
                                if (idx > 0) {
                                    Text(
                                        text = "›",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GrayMatterTheme.colors.neutral600
                                    )
                                }
                                Text(
                                    text = ancestor.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = GrayMatterTheme.colors.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onTopicClick(ancestor) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        OverallOpinionSection(
                            hasOpinion = !topic.notes.isNullOrBlank(),
                            onClick = { showEditor = true }
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    item {
                        SubtopicsHeader(
                            count = subtopics.size,
                            onAddClick = { showCreateSubtopicDialog = true }
                        )
                    }

                    if (subtopics.isNotEmpty()) {
                        items(subtopics, key = { "subtopic_${it.id}" }) { subtopic ->
                            SubtopicItem(
                                topic = subtopic,
                                subtopicCount = subtopicCountMap[subtopic.id] ?: 0,
                                onClick = { onTopicClick(subtopic) }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    item {
                        ResourcesHeader(
                            count = resources.size,
                            onAddClick = onAddResource
                        )
                    }
                    
                    if (groupOption != com.example.graymatter.android.ui.components.GroupOption.NONE) {
                        val grouped = sortedResources.groupBy { com.example.graymatter.android.util.DateGroupUtils.getGroupForTimestamp(it.createdAt) }
                        val order = listOf("Today", "Yesterday", "Previous 7 Days", "Previous 30 Days", "Older")
                        val sortedGroups = grouped.entries.sortedBy { order.indexOf(it.key).takeIf { idx -> idx != -1 } ?: 99 }
                        
                        sortedGroups.forEach { (groupName, resourcesInGroup) ->
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (!selectionMode) selectionMode = true
                                            val groupIds = resourcesInGroup.map { it.id }
                                            if (selectedResources.containsAll(groupIds)) {
                                                selectedResources.removeAll(groupIds)
                                            } else {
                                                selectedResources.addAll(groupIds.filter { !selectedResources.contains(it) })
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    androidx.compose.material3.Text(
                                        text = groupName.uppercase(),
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = 1.sp),
                                        color = GrayMatterTheme.colors.neutral500
                                    )
                                    if (selectionMode) {
                                        val allSelected = resourcesInGroup.all { selectedResources.contains(it.id) }
                                        Icon(
                                            imageVector = if (allSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "Select Group",
                                            tint = if (allSelected) GrayMatterTheme.colors.primary else GrayMatterTheme.colors.neutral600,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            items(resourcesInGroup, key = { it.id }) { resource ->
                                ResourceItem(
                                    resource = resource,
                                    selected = selectedResources.contains(resource.id),
                                    selectionMode = selectionMode,
                                    onLongClick = {
                                        if (!selectionMode) {
                                            selectionMode = true
                                            selectedResources.add(resource.id)
                                        }
                                    },
                                    onClick = {
                                        if (selectionMode) {
                                            if (selectedResources.contains(resource.id)) {
                                                selectedResources.remove(resource.id)
                                                if (selectedResources.isEmpty()) selectionMode = false
                                            } else {
                                                selectedResources.add(resource.id)
                                            }
                                        } else {
                                            onResourceClick(resource)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        items(sortedResources, key = { it.id }) { resource ->
                            ResourceItem(
                                resource = resource,
                                selected = selectedResources.contains(resource.id),
                                selectionMode = selectionMode,
                                onLongClick = {
                                    if (!selectionMode) {
                                        selectionMode = true
                                        selectedResources.add(resource.id)
                                    }
                                },
                                onClick = {
                                    if (selectionMode) {
                                        if (selectedResources.contains(resource.id)) {
                                            selectedResources.remove(resource.id)
                                            if (selectedResources.isEmpty()) selectionMode = false
                                        } else {
                                            selectedResources.add(resource.id)
                                        }
                                    } else {
                                        onResourceClick(resource)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortDialog) {
        com.example.graymatter.android.ui.components.SortAndGroupDialog(
            onDismissRequest = { showSortDialog = false },
            currentSortOption = topicSortOption,
            onSortOptionSelected = { topicSortOption = it },
            currentGroupOption = groupOption,
            onGroupOptionSelected = { groupOption = it }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Topic", color = GrayMatterTheme.colors.textPrimary) },
            text = { Text("Are you sure you want to delete this topic? Any nested topics and resources within it will be moved to Recently Deleted.", color = GrayMatterTheme.colors.textSecondary) },
            containerColor = GrayMatterTheme.colors.neutral800,
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteTopic()
                }) {
                    Text("Delete", color = GrayMatterTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = GrayMatterTheme.colors.textPrimary)
                }
            }
        )
    }

    if (showMoveSheet) {
        val hierarchicalTargets = remember(topics, topic.id) {
            topics.toHierarchicalOrder().filter { it.topic.id != topic.id }
        }
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showMoveSheet = false },
            containerColor = GrayMatterTheme.colors.surface,
            scrimColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Move ${selectedResources.size} resources to...", style = MaterialTheme.typography.titleMedium, color = GrayMatterTheme.colors.textPrimary, modifier = Modifier.padding(bottom = 16.dp))
                LazyColumn {
                    items(hierarchicalTargets, key = { it.topic.id }) { item ->
                        val t = item.topic
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMoveResources(selectedResources.toList(), t.id)
                                    showMoveSheet = false
                                    selectionMode = false
                                    selectedResources.clear()
                                }
                                .padding(start = (8 + item.depth * 16).dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (item.depth > 0) Icons.Default.SubdirectoryArrowRight else Icons.Default.Folder,
                                null,
                                tint = GrayMatterTheme.colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(t.name, style = MaterialTheme.typography.bodyLarge, color = GrayMatterTheme.colors.textPrimary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

        if (deletedResourcesInfo != null) {
            com.example.graymatter.android.ui.components.UndoSnackbar(
                message = "${deletedResourcesInfo!!.size} resource(s) deleted",
                onUndo = {
                    onUndoDeleteResources(deletedResourcesInfo!!)
                    deletedResourcesInfo = null
                },
                onDismissRequest = {
                    deletedResourcesInfo = null
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp)
                    .imePadding()
            )
        }

        if (showRenameDialog) {
            com.example.graymatter.android.ui.components.RenameTopicDialog(
                initialName = topic.name,
                onDismiss = { showRenameDialog = false },
                onConfirm = { newName ->
                    onRenameTopic(newName)
                    showRenameDialog = false
                }
            )
        }

        if (showCreateSubtopicDialog) {
            AlertDialog(
                onDismissRequest = {
                    showCreateSubtopicDialog = false
                    newSubtopicName = ""
                },
                title = { Text("Add Subtopic", color = GrayMatterTheme.colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = newSubtopicName,
                            onValueChange = { newSubtopicName = it },
                            label = { Text("Subtopic Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = GrayMatterTheme.colors.textPrimary,
                                unfocusedTextColor = GrayMatterTheme.colors.textPrimary,
                                cursorColor = GrayMatterTheme.colors.primary,
                                focusedBorderColor = GrayMatterTheme.colors.primary,
                                unfocusedBorderColor = GrayMatterTheme.colors.neutral700
                            )
                        )
                        TextButton(
                            onClick = {
                                showCreateSubtopicDialog = false
                                newSubtopicName = ""
                                showPullTopicSheet = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.DriveFileMove, null, tint = GrayMatterTheme.colors.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Or move an existing topic here", color = GrayMatterTheme.colors.primary)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (newSubtopicName.isNotBlank()) {
                                onCreateSubtopic(newSubtopicName.trim())
                            }
                            showCreateSubtopicDialog = false
                            newSubtopicName = ""
                        }
                    ) {
                        Text("Create", color = GrayMatterTheme.colors.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showCreateSubtopicDialog = false
                        newSubtopicName = ""
                    }) {
                        Text("Cancel", color = GrayMatterTheme.colors.neutral500)
                    }
                },
                containerColor = GrayMatterTheme.colors.surface
            )
        }

        if (showMoveTopicSheet) {
            com.example.graymatter.android.ui.components.MoveTopicSheet(
                topicToMove = topic,
                allTopics = topics,
                onDismiss = { showMoveTopicSheet = false },
                onMoveToParent = { newParentId ->
                    onMoveTopic(topic.id, newParentId)
                    showMoveTopicSheet = false
                }
            )
        }

        if (showPullTopicSheet) {
            val ancestorIds = remember(ancestorChain) { ancestorChain.mapTo(HashSet()) { it.id } }
            val eligibleTopics = remember(topics, topic.id, ancestorIds) {
                topics.toHierarchicalOrder().filter { item ->
                    val candidate = item.topic
                    candidate.id != topic.id &&
                        candidate.parentId != topic.id &&
                        candidate.id !in ancestorIds
                }
            }
            androidx.compose.material3.ModalBottomSheet(
                onDismissRequest = { showPullTopicSheet = false },
                containerColor = GrayMatterTheme.colors.surface,
                scrimColor = Color.Black.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp).navigationBarsPadding()) {
                    Text(
                        text = "Move existing topic into \"${topic.name}\"",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GrayMatterTheme.colors.textPrimary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    if (eligibleTopics.isEmpty()) {
                        Text(
                            text = "No eligible topics available to move here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GrayMatterTheme.colors.neutral500,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                            items(eligibleTopics, key = { it.topic.id }) { item ->
                                val candidate = item.topic
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onMoveTopic(candidate.id, topic.id)
                                            showPullTopicSheet = false
                                        }
                                        .padding(start = (8 + item.depth * 16).dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (item.depth > 0) Icons.Default.SubdirectoryArrowRight else Icons.Default.Folder,
                                        null,
                                        tint = GrayMatterTheme.colors.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = candidate.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = GrayMatterTheme.colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}


@Composable
private fun TopicHeader(
    topicName: String,
    onBackClick: () -> Unit,
    onRenameClick: () -> Unit,
    onNewSubtopicClick: () -> Unit = {},
    onMoveTopicClick: () -> Unit = {},
    onDeleteClick: () -> Unit,
    onExportClick: () -> Unit,
    onExportPdfClick: () -> Unit,
    onViewInGraphClick: () -> Unit,
    onSortClick: () -> Unit = {},
    onSelectResourcesClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GrayMatterTheme.colors.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.KeyboardArrowLeft, "Back", tint = GrayMatterTheme.colors.textPrimary, modifier = Modifier.size(28.dp))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = "TOPIC", 
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp), 
                color = GrayMatterTheme.colors.neutral500,
                textAlign = TextAlign.Center
            )
            Text(
                text = topicName, 
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), 
                color = GrayMatterTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        
        var showMenu by remember { mutableStateOf(false) }
        
        Box {
            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.MoreVert, "Menu", tint = GrayMatterTheme.colors.textPrimary, modifier = Modifier.size(24.dp))
            }
            
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(GrayMatterTheme.colors.surface)
            ) {
                DropdownMenuItem(
                    text = { Text("Sort and Group", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onSortClick()
                    },
                    leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.Sort, null, tint = GrayMatterTheme.colors.primary) }
                )
                
                DropdownMenuItem(
                    text = { Text("Select resources", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onSelectResourcesClick()
                    },
                    leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.Checklist, null, tint = GrayMatterTheme.colors.primary) }
                )
                
                DropdownMenuItem(
                    text = { Text("New Subtopic", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onNewSubtopicClick()
                    },
                    leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, tint = GrayMatterTheme.colors.primary) }
                )

                DropdownMenuItem(
                    text = { Text("Move Topic", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onMoveTopicClick()
                    },
                    leadingIcon = { Icon(Icons.Default.DriveFileMove, null, tint = GrayMatterTheme.colors.primary) }
                )

                DropdownMenuItem(
                    text = { Text("Rename Topic", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onRenameClick()
                    },
                    leadingIcon = { Icon(Icons.Default.Edit, null, tint = GrayMatterTheme.colors.primary) }
                )

                DropdownMenuItem(
                    text = { Text("Export to PDF", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onExportPdfClick()
                    },
                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, null, tint = GrayMatterTheme.colors.primary) }
                )

                DropdownMenuItem(
                    text = { Text("Export to Markdown", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onExportClick()
                    },
                    leadingIcon = { Icon(Icons.Default.Description, null, tint = GrayMatterTheme.colors.primary) }
                )
                
                DropdownMenuItem(
                    text = { Text("View in Relatrix", color = GrayMatterTheme.colors.textPrimary) },
                    onClick = {
                        showMenu = false
                        onViewInGraphClick()
                    },
                    leadingIcon = { Icon(Icons.Default.Hub, null, tint = GrayMatterTheme.colors.primary) }
                )
                
                HorizontalDivider(color = GrayMatterTheme.colors.neutral800)
                
                DropdownMenuItem(
                    text = { Text("Delete Topic", color = GrayMatterTheme.colors.error) },
                    onClick = {
                        showMenu = false
                        onDeleteClick()
                    },
                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = GrayMatterTheme.colors.error) }
                )
            }
        }
    }
}

@Composable
private fun SubtopicsHeader(
    count: Int,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "SUBTOPICS ($count)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            color = GrayMatterTheme.colors.neutral500
        )
        IconButton(onClick = onAddClick) {
            Icon(Icons.Default.Add, "Add Subtopic", tint = GrayMatterTheme.colors.textPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SubtopicItem(
    topic: Topic,
    subtopicCount: Int,
    onClick: () -> Unit
) {
    val accentColor = remember(topic.color) {
        if (!topic.color.isNullOrEmpty()) {
            try { Color(android.graphics.Color.parseColor(topic.color)) } catch (_: Exception) { null }
        } else null
    }
    val subtitleText = if (subtopicCount > 0) {
        "$subtopicCount topic${if (subtopicCount == 1) "" else "s"} • ${topic.resourceCount} resources"
    } else {
        "${topic.resourceCount} resources"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(GrayMatterTheme.colors.surface)
            .border(1.dp, GrayMatterTheme.colors.neutral800, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background((accentColor ?: GrayMatterTheme.colors.primary).copy(alpha = 0.14f))
                    .border(1.dp, (accentColor ?: GrayMatterTheme.colors.neutral700).copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = accentColor ?: GrayMatterTheme.colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topic.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = GrayMatterTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = GrayMatterTheme.colors.neutral500,
                    maxLines = 1
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = GrayMatterTheme.colors.neutral700)
        }
    }
}

@Composable
private fun ResourcesHeader(
    count: Int,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("RESOURCES ($count)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp), color = GrayMatterTheme.colors.neutral500)
        IconButton(onClick = onAddClick) {
            Icon(Icons.Default.Add, "Add Resource", tint = GrayMatterTheme.colors.textPrimary, modifier = Modifier.size(20.dp))
        }
    }
}



@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ResourceItem(
    resource: Resource,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val icon = when (resource.type) {
        ResourceType.WEB_LINK -> Icons.Default.Language
        ResourceType.MARKDOWN -> Icons.Default.EditNote
        ResourceType.PDF -> Icons.Default.PictureAsPdf
        ResourceType.IMAGE -> Icons.Default.Image
        else -> Icons.Default.Description
    }

    val typeLabel = when (resource.type) {
        ResourceType.WEB_LINK -> "URL"
        else -> "Local File"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) GrayMatterTheme.colors.primary.copy(alpha = 0.1f) else GrayMatterTheme.colors.surface)
            .border(1.dp, if (selected) GrayMatterTheme.colors.primary else GrayMatterTheme.colors.neutral800, RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GrayMatterTheme.colors.background)
                    .border(1.dp, GrayMatterTheme.colors.neutral800, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GrayMatterTheme.colors.neutral500,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = resource.title ?: resource.url ?: "Untitled",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = GrayMatterTheme.colors.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = if (resource.type == ResourceType.WEB_LINK) resource.url ?: "URL" else typeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = GrayMatterTheme.colors.neutral600,
                    maxLines = 1
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = GrayMatterTheme.colors.neutral700)
        }
    }
}
@Composable
private fun OverallOpinionSection(
    hasOpinion: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TOPIC OVERVIEW",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                color = GrayMatterTheme.colors.neutral500
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(GrayMatterColors.TypeOpinion.copy(alpha = 0.12f))
                .border(1.5.dp, GrayMatterColors.TypeOpinion.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    imageVector = if (hasOpinion) Icons.Default.EditNote else Icons.Default.RateReview,
                    contentDescription = null,
                    tint = GrayMatterColors.TypeOpinion
                )
                Text(
                    text = if (hasOpinion) "Edit Topic Overview" else "Add Topic Overview",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterColors.TypeOpinion
                )
            }
        }
    }
}
