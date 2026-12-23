package com.example.graymatter.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.graymatter.android.ui.theme.GrayMatterColors
import com.example.graymatter.android.ui.theme.GrayMatterTheme
import com.example.graymatter.domain.Topic
import com.example.graymatter.domain.ancestorChainOf
import com.example.graymatter.domain.descendantIdsOf
import com.example.graymatter.domain.toHierarchicalOrder
import androidx.compose.ui.unit.sp

/**
 * A bottom sheet for selecting an existing topic or creating a new one.
 * Used during restoration or orphan resolution.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicPickerSheet(
    title: String,
    topics: List<Topic>,
    onDismiss: () -> Unit,
    onSelectTopic: (Topic) -> Unit,
    onCreateNewTopic: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GrayMatterTheme.colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = GrayMatterTheme.colors.neutral700) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Text(
                    text = "Assign Topic",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.textPrimary
                )
                Text(
                    text = "Regarding: $title",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GrayMatterTheme.colors.textSecondary
                )
    
                Spacer(modifier = Modifier.height(24.dp))
    
                // Search/Create section
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search or create topic...") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = GrayMatterTheme.colors.surfaceInput,
                        focusedContainerColor = GrayMatterTheme.colors.surfaceInput,
                        unfocusedBorderColor = GrayMatterTheme.colors.neutral800,
                        focusedBorderColor = GrayMatterTheme.colors.primary,
                        unfocusedTextColor = GrayMatterTheme.colors.textPrimary,
                        focusedTextColor = GrayMatterTheme.colors.textPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        if (searchQuery.isNotBlank() && topics.none { it.name.equals(searchQuery, true) }) {
                            IconButton(onClick = { onCreateNewTopic(searchQuery) }) {
                                Icon(Icons.Default.Add, null, tint = GrayMatterTheme.colors.primary)
                            }
                        }
                    }
                )
    
                Spacer(modifier = Modifier.height(16.dp))
    
                val hierarchicalTopics = remember(topics) { topics.toHierarchicalOrder() }
                val filteredTopics = remember(hierarchicalTopics, searchQuery) {
                    if (searchQuery.isBlank()) hierarchicalTopics
                    else hierarchicalTopics.filter { it.topic.name.contains(searchQuery, ignoreCase = true) }
                }
    
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    if (searchQuery.isNotBlank() && topics.none { it.name.equals(searchQuery, true) }) {
                        item {
                            TextButton(
                                onClick = { onCreateNewTopic(searchQuery) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create \"$searchQuery\"")
                            }
                        }
                    }
    
                    items(filteredTopics, key = { it.topic.id }) { item ->
                        val topic = item.topic
                        val indentDp = if (searchQuery.isBlank()) (item.depth * 16).dp else 0.dp
                        val parentChain = if (searchQuery.isNotBlank()) topics.ancestorChainOf(topic.id) else emptyList()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTopic(topic) }
                                .padding(start = 8.dp + indentDp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (item.depth > 0) Icons.Default.SubdirectoryArrowRight else Icons.Default.Folder,
                                null,
                                tint = GrayMatterTheme.colors.primary
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(topic.name, color = GrayMatterTheme.colors.textPrimary)
                                if (parentChain.isNotEmpty()) {
                                    Text(
                                        text = "in ${parentChain.joinToString(" › ") { it.name }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GrayMatterTheme.colors.neutral500
                                    )
                                }
                            }
                        }
                    }
                }
    
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = GrayMatterTheme.colors.neutral800),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel", color = GrayMatterTheme.colors.textPrimary)
                }
            }
        }
    }
}

/**
 * Bottom sheet for moving a topic inside another topic or back to root level.
 * Filters out the topic itself and all its descendants to prevent hierarchy cycles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveTopicSheet(
    topicToMove: Topic,
    allTopics: List<Topic>,
    onDismiss: () -> Unit,
    onMoveToParent: (String?) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val excludedIds = remember(topicToMove.id, allTopics) {
        setOf(topicToMove.id) + allTopics.descendantIdsOf(topicToMove.id)
    }
    val candidateTopics = remember(allTopics, excludedIds, searchQuery) {
        val hierarchical = allTopics.toHierarchicalOrder().filter { it.topic.id !in excludedIds }
        if (searchQuery.isBlank()) hierarchical
        else hierarchical.filter { it.topic.name.contains(searchQuery, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GrayMatterTheme.colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = GrayMatterTheme.colors.neutral700) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp)) {
                Text(
                    text = "Move Topic",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = GrayMatterTheme.colors.textPrimary
                )
                Text(
                    text = "Move \"${topicToMove.name}\" into:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GrayMatterTheme.colors.textSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search destination topic...") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = GrayMatterTheme.colors.surfaceInput,
                        focusedContainerColor = GrayMatterTheme.colors.surfaceInput,
                        unfocusedBorderColor = GrayMatterTheme.colors.neutral800,
                        focusedBorderColor = GrayMatterTheme.colors.primary,
                        unfocusedTextColor = GrayMatterTheme.colors.textPrimary,
                        focusedTextColor = GrayMatterTheme.colors.textPrimary
                    ),
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    if (topicToMove.parentId != null && searchQuery.isBlank()) {
                        item(key = "__root__") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMoveToParent(null) }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Home, null, tint = GrayMatterTheme.colors.primary)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "Top Level (Root Library)",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = GrayMatterTheme.colors.primary
                                )
                            }
                            HorizontalDivider(color = GrayMatterTheme.colors.neutral800)
                        }
                    }

                    if (candidateTopics.isEmpty()) {
                        item {
                            Text(
                                text = "No other topics available.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GrayMatterTheme.colors.neutral500,
                                modifier = Modifier.padding(vertical = 20.dp, horizontal = 8.dp)
                            )
                        }
                    } else {
                        items(candidateTopics, key = { it.topic.id }) { item ->
                            val target = item.topic
                            val isCurrentParent = target.id == topicToMove.parentId
                            val indentDp = if (searchQuery.isBlank()) (item.depth * 16).dp else 0.dp
                            val parentChain = if (searchQuery.isNotBlank()) allTopics.ancestorChainOf(target.id) else emptyList()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isCurrentParent) { onMoveToParent(target.id) }
                                    .padding(start = 8.dp + indentDp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (item.depth > 0) Icons.Default.SubdirectoryArrowRight else Icons.Default.Folder,
                                    null,
                                    tint = if (isCurrentParent) GrayMatterTheme.colors.neutral500 else GrayMatterTheme.colors.primary
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = target.name,
                                        color = if (isCurrentParent) GrayMatterTheme.colors.neutral500 else GrayMatterTheme.colors.textPrimary
                                    )
                                    if (parentChain.isNotEmpty()) {
                                        Text(
                                            text = "in ${parentChain.joinToString(" › ") { it.name }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GrayMatterTheme.colors.neutral500
                                        )
                                    }
                                }
                                if (isCurrentParent) {
                                    Text(
                                        text = "Current",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = GrayMatterTheme.colors.neutral500
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = GrayMatterTheme.colors.neutral800),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel", color = GrayMatterTheme.colors.textPrimary)
                }
            }
        }
    }
}
