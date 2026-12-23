package com.example.graymatter.feature.graph

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.graymatter.data.ResourceEntryRepository
import com.example.graymatter.data.OpinionRepository
import com.example.graymatter.data.ReferenceLinkRepository
import com.example.graymatter.data.ResourceRepository
import com.example.graymatter.data.TopicRepository
import com.example.graymatter.domain.ReferenceType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class GraphDataState(
    val nodes: List<GraphNode> = emptyList(),
    val edges: List<GraphEdge> = emptyList(),
    val isLoading: Boolean = true
)

class KnowledgeGraphViewModel(
    private val topicRepository: TopicRepository,
    private val resourceRepository: ResourceRepository,
    private val resourceEntryRepository: ResourceEntryRepository,
    private val opinionRepository: OpinionRepository,
    private val referenceLinkRepository: ReferenceLinkRepository
) : ViewModel() {

    private val _graphState = MutableStateFlow(GraphDataState())
    val graphState: StateFlow<GraphDataState> = _graphState.asStateFlow()

    init {
        viewModelScope.launch {
            topicRepository.topicsStream.collect {
                loadGraphData()
            }
        }
        viewModelScope.launch {
            resourceEntryRepository.resourceEntriesStream.collect {
                loadGraphData()
            }
        }
    }

    fun loadGraphData() {
        viewModelScope.launch {
            _graphState.value = GraphDataState(isLoading = true)

            val nodes = mutableListOf<GraphNode>()
            val edges = mutableListOf<GraphEdge>()
            val existingEdgePairs = mutableSetOf<Pair<String, String>>()
            val oldNodesMap = _graphState.value.nodes.associateBy { it.id }

            // 1. Fetch Topics
            val topics = topicRepository.getAllTopics()
            val topicLookup = topics.associateBy { it.id }
            val childTopicCounts = topics.filter { it.parentId != null }.groupingBy { it.parentId!! }.eachCount()

            fun computeDepth(topicId: String): Int {
                var depth = 0
                var currId = topicLookup[topicId]?.parentId
                val visited = HashSet<String>()
                visited.add(topicId)
                while (currId != null && visited.add(currId)) {
                    val parent = topicLookup[currId] ?: break
                    depth++
                    currId = parent.parentId
                }
                return depth
            }

            topics.forEach { topic ->
                val depth = computeDepth(topic.id)
                val parentTopic = topic.parentId?.let { topicLookup[it] }
                val connections = topic.resourceCount + (childTopicCounts[topic.id] ?: 0)
                val radius = if (depth == 0) {
                    30f + (connections * 5f).coerceAtMost(30f)
                } else {
                    (27f - (depth - 1) * 3f).coerceAtLeast(22f) + (connections * 3f).coerceAtMost(14f)
                }
                val node = GraphNode(
                    id = topic.id,
                    type = NodeType.TOPIC,
                    label = topic.name,
                    radius = radius,
                    color = topic.color,
                    parentTopicId = parentTopic?.id,
                    parentTopicLabel = parentTopic?.name,
                    depth = depth
                )
                oldNodesMap[node.id]?.let { old ->
                    node.x = old.x; node.y = old.y; node.z = old.z
                    node.vx = old.vx; node.vy = old.vy; node.vz = old.vz
                }
                nodes.add(node)
            }

            // Edge: Parent Topic -> Child Topic (Hierarchical containment)
            topics.forEach { topic ->
                val parentId = topic.parentId ?: return@forEach
                val parentNode = nodes.find { it.id == parentId }
                val childNode = nodes.find { it.id == topic.id }
                if (parentNode != null && childNode != null && parentNode.id != childNode.id &&
                    existingEdgePairs.add(parentNode.id to childNode.id)
                ) {
                    edges.add(
                        GraphEdge(
                            id = "topic_parent_${parentNode.id}_${childNode.id}",
                            source = parentNode,
                            target = childNode,
                            weight = 1.6f
                        )
                    )
                }
            }

            // 2. Fetch Resources and Items (Resources act as hubs)
            val allItems = resourceEntryRepository.resourceEntriesStream.first()
            val allOpinions = opinionRepository.getAllOpinions().first()
            val allReferenceLinks = referenceLinkRepository.getAllReferenceLinks().first()

            val resourceMap = resourceRepository.resourcesStream.first().associateBy { it.id }
            val itemMap = allItems.associateBy { it.id }

            // Build topic lookup for hierarchy
            val topicMap = topics.associateBy { it.id }

            allItems.forEach { item ->
                val resource = resourceMap[item.resourceId]
                if (resource != null) {
                    val parentTopic = if (item.topicId != null) topicMap[item.topicId] else null
                    val resourceNode = GraphNode(
                        id = resource.id,
                        type = NodeType.RESOURCE,
                        label = resource.title ?: "Untitled",
                        radius = 20f,
                        parentTopicId = parentTopic?.id,
                        parentTopicLabel = parentTopic?.name
                    )
                    oldNodesMap[resourceNode.id]?.let { old ->
                        resourceNode.x = old.x; resourceNode.y = old.y; resourceNode.z = old.z
                        resourceNode.vx = old.vx; resourceNode.vy = old.vy; resourceNode.vz = old.vz
                    }
                    nodes.add(resourceNode)

                    // Edge: Topic -> Resource
                    if (item.topicId != null) {
                        val topicNode = nodes.find { it.id == item.topicId }
                        if (topicNode != null && existingEdgePairs.add(topicNode.id to resourceNode.id)) {
                            edges.add(
                                GraphEdge(
                                    id = "${item.topicId}_${resource.id}",
                                    source = topicNode,
                                    target = resourceNode,
                                    weight = 1.5f
                                )
                            )
                        }
                    }
                }
            }

            // 3. Process Opinions
            allOpinions.forEach { opinion ->
                val cleanText = opinion.text.replace(Regex("\\[COLOR:[^\\]]+\\]\\s*", RegexOption.IGNORE_CASE), "")
                val nodeType = when {
                    opinion.imagePath != null -> NodeType.VISUAL
                    cleanText.startsWith("[DICT") -> NodeType.LOOKUP
                    cleanText.startsWith("[TEMPLATE:") -> NodeType.TEMPLATE
                    cleanText.startsWith("[CUSTOM:") -> NodeType.CUSTOM
                    opinion.pageNumber != null && (cleanText.startsWith(">") || cleanText.startsWith("[INDEX:")) -> NodeType.ANNOTATION
                    opinion.pageNumber != null && cleanText.isBlank() -> NodeType.BOOKMARK
                    else -> NodeType.OPINION
                }
                
                val displayLabel = when (nodeType) {
                    NodeType.LOOKUP -> cleanText.substringAfter("]").trim().take(20) + "..."
                    NodeType.TEMPLATE -> cleanText.substringAfter("]\n").replace("### ", "").replace("|", ": ").replace("\n", " • ").trim().take(40) + "..."
                    NodeType.CUSTOM -> cleanText.substringAfter("]\n").replace("### ", "").replace("|", ": ").replace("\n", " • ").trim().take(40) + "..."
                    NodeType.ANNOTATION -> cleanText.substringAfter(">").trim().take(20) + "..."
                    NodeType.VISUAL -> if (cleanText.isNotBlank()) cleanText.take(20) + "..." else "Visual"
                    NodeType.BOOKMARK -> if (cleanText.isNotBlank()) cleanText.take(20) + "..." else "Bookmark pg ${opinion.pageNumber}"
                    else -> cleanText.take(20) + "..."
                }

                // Resolve parent resource and topic for hierarchy
                val item = itemMap[opinion.itemId]
                val parentResource = if (item != null) resourceMap[item.resourceId] else null
                val parentTopic = if (item?.topicId != null) topicMap[item.topicId] else null

                val opinionNode = GraphNode(
                    id = opinion.id,
                    type = nodeType,
                    label = displayLabel,
                    radius = when (nodeType) {
                        else -> 18f
                    },
                    parentTopicId = parentTopic?.id,
                    parentTopicLabel = parentTopic?.name,
                    parentResourceId = parentResource?.id,
                    parentResourceLabel = parentResource?.title ?: "Untitled"
                )
                oldNodesMap[opinionNode.id]?.let { old ->
                    opinionNode.x = old.x; opinionNode.y = old.y; opinionNode.z = old.z
                    opinionNode.vx = old.vx; opinionNode.vy = old.vy; opinionNode.vz = old.vz
                }
                nodes.add(opinionNode)

                // Edge: Resource -> Opinion (Containment edge)
                if (item != null) {
                    val resourceNode = nodes.find { it.id == item.resourceId }
                    if (resourceNode != null && existingEdgePairs.add(resourceNode.id to opinionNode.id)) {
                        edges.add(
                            GraphEdge(
                                id = "${resourceNode.id}_${opinion.id}",
                                source = resourceNode,
                                target = opinionNode,
                                weight = 0.8f
                            )
                        )
                    }
                }
            }

            // 4. Fetch and add real Bookmark entities
            val allResources = resourceRepository.resourcesStream.first()
            for (resource in allResources) {
                val bookmarks = resourceRepository.getBookmarks(resource.id)
                for (bookmark in bookmarks) {
                    if (bookmark.isDeleted) continue
                    val resourceNode = nodes.find { it.id == resource.id }
                    val parentItem = allItems.find { it.resourceId == resource.id }
                    val parentTopic = if (parentItem?.topicId != null) topicMap[parentItem.topicId] else null

                    val bookmarkNode = GraphNode(
                        id = bookmark.id,
                        type = NodeType.BOOKMARK,
                        label = bookmark.title?.take(20)?.plus("...") ?: "Bookmark pg ${bookmark.page + 1}",
                        radius = 18f,
                        parentTopicId = parentTopic?.id,
                        parentTopicLabel = parentTopic?.name,
                        parentResourceId = resource.id,
                        parentResourceLabel = resource.title ?: "Untitled"
                    )
                    oldNodesMap[bookmarkNode.id]?.let { old ->
                        bookmarkNode.x = old.x; bookmarkNode.y = old.y; bookmarkNode.z = old.z
                        bookmarkNode.vx = old.vx; bookmarkNode.vy = old.vy; bookmarkNode.vz = old.vz
                    }
                    nodes.add(bookmarkNode)

                    // Edge: Resource -> Bookmark
                    if (resourceNode != null && existingEdgePairs.add(resourceNode.id to bookmarkNode.id)) {
                        edges.add(
                            GraphEdge(
                                id = "${resourceNode.id}_${bookmark.id}",
                                source = resourceNode,
                                target = bookmarkNode,
                                weight = 0.8f
                            )
                        )
                    }
                }
            }

            // 5. Setup Reference Links
            val existingRefEdges = mutableSetOf<Pair<String, String>>()
            allReferenceLinks.forEach { link ->
                // Links are created from Opinions, Topics, or Resources to other Types
                val sourceNode = nodes.find { it.id == link.sourceId }
                
                val targetNodeId = when (link.targetType) {
                    ReferenceType.TOPIC -> link.targetId
                    ReferenceType.RESOURCE -> link.targetId
                    ReferenceType.OPINION -> link.targetId
                    ReferenceType.BOOKMARK -> link.targetId
                    ReferenceType.ANNOTATION -> link.targetId
                }
                
                val targetNode = nodes.find { it.id == targetNodeId }

                // Allow reference edges even if a containment edge exists, but deduplicate within the reference layer
                if (sourceNode != null && targetNode != null && existingRefEdges.add(sourceNode.id to targetNode.id)) {
                    edges.add(
                        GraphEdge(
                            id = "${sourceNode.id}_${targetNode.id}_ref",
                            source = sourceNode,
                            target = targetNode,
                            weight = 0.5f // Weaker bond for references
                        )
                    )
                }
            }

            _graphState.value = GraphDataState(
                nodes = nodes,
                edges = edges,
                isLoading = false
            )
        }
    }

    fun deleteNodeById(node: GraphNode) {
        viewModelScope.launch {
            when (node.type) {
                NodeType.TOPIC -> topicRepository.softDeleteTopic(node.id)
                NodeType.RESOURCE -> {
                    val item = resourceEntryRepository.getResourceEntryByResourceId(node.id)
                    if (item != null) {
                        resourceEntryRepository.softDeleteResourceEntry(item.id)
                    }
                }
                NodeType.OPINION,
                NodeType.ANNOTATION,
                NodeType.BOOKMARK,
                NodeType.LOOKUP,
                NodeType.TEMPLATE,
                NodeType.CUSTOM,
                NodeType.VISUAL -> {
                    opinionRepository.softDeleteOpinion(node.id)
                }
            }
            loadGraphData()
        }
    }

    fun undoDeleteNode(node: GraphNode) {
        viewModelScope.launch {
            when (node.type) {
                NodeType.TOPIC -> topicRepository.undoDeleteTopic(node.id)
                NodeType.RESOURCE -> {
                    val item = resourceEntryRepository.getResourceEntryByResourceId(node.id) // It still has the mapping
                    if (item != null) {
                        resourceEntryRepository.undoDeleteResourceEntry(item.id)
                    }
                }
                NodeType.OPINION,
                NodeType.ANNOTATION,
                NodeType.BOOKMARK,
                NodeType.LOOKUP,
                NodeType.TEMPLATE,
                NodeType.CUSTOM,
                NodeType.VISUAL -> {
                    opinionRepository.undoDeleteOpinion(node.id)
                }
            }
            loadGraphData()
        }
    }
}
