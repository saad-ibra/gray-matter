package com.example.graymatter.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.graymatter.database.GrayMatterDatabase
import com.example.graymatter.database.TopicEntity
import com.example.graymatter.domain.Topic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class DefaultTopicRepository(
    private val database: GrayMatterDatabase,
    private val dispatcher: CoroutineDispatcher
) : TopicRepository {
    
    private val queries = database.grayMatterDatabaseQueries
    
    override val topicsStream: Flow<List<Topic>> = queries
        .getAllTopics()
        .asFlow()
        .mapToList(dispatcher)
        .map { entities -> entities.map { it.toTopic() } }

    override val deletedTopicsStream: Flow<List<Topic>> = queries
        .getDeletedTopics()
        .asFlow()
        .mapToList(dispatcher)
        .map { entities -> entities.map { it.toTopic() } }
    
    override suspend fun getTopicById(id: String): Topic? = withContext(dispatcher) {
        queries.getTopicById(id).executeAsOneOrNull()?.toTopic()
    }
    
    override suspend fun getAllTopics(): List<Topic> = withContext(dispatcher) {
        queries.getAllTopics().executeAsList().map { it.toTopic() }
    }
    
    override suspend fun getAllTopicsIncludingDeleted(): List<Topic> = withContext(dispatcher) {
        queries.getAllTopicsIncludingDeleted().executeAsList().map { it.toTopic() }
    }

    override suspend fun saveTopic(topic: Topic) = withContext(dispatcher) {
        queries.insertTopic(
            id = topic.id,
            name = topic.name,
            notes = topic.notes,
            resourceCount = topic.resourceCount.toLong(),
            sortOrder = topic.sortOrder.toLong(),
            updatedAt = topic.updatedAt,
            isDeleted = if (topic.isDeleted) 1L else 0L,
            deletedAt = topic.deletedAt,
            color = topic.color,
            parentId = topic.parentId
        )
    }

    private fun collectActiveSubtreeIds(rootId: String): List<String> {
        val result = mutableListOf<String>()
        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visited.add(current)) continue
            result.add(current)
            val children = queries.getChildTopics(current).executeAsList()
            children.forEach { queue.add(it.id) }
        }
        return result
    }

    private fun collectAllSubtreeTopics(rootId: String): List<TopicEntity> {
        val result = mutableListOf<TopicEntity>()
        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        val root = queries.getTopicById(rootId).executeAsOneOrNull() ?: return emptyList()
        visited.add(root.id)
        result.add(root)
        queue.add(root.id)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val children = queries.getAllChildTopics(current).executeAsList()
            for (child in children) {
                if (visited.add(child.id)) {
                    result.add(child)
                    queue.add(child.id)
                }
            }
        }
        return result
    }
    
    override suspend fun softDeleteTopic(id: String) = withContext(dispatcher) {
        val now = Clock.System.now().toEpochMilliseconds()
        val subtreeIds = collectActiveSubtreeIds(id)
        queries.transaction {
            subtreeIds.forEach { topicId ->
                queries.softDeleteTopic(now, topicId)
                queries.softDeleteResourceEntriesByTopicId(now, topicId)
                queries.softDeleteOpinionsByTopicId(now, topicId)
                queries.softDeleteBookmarksByTopicId(now, topicId)
            }
        }
    }

    override suspend fun undoDeleteTopic(id: String) = withContext(dispatcher) {
        val topic = getTopicById(id) ?: return@withContext
        val deletedAt = topic.deletedAt ?: return@withContext
        val now = Clock.System.now().toEpochMilliseconds()
        val parentMissingOrDeleted = topic.parentId != null && (queries.getTopicById(topic.parentId).executeAsOneOrNull()?.isDeleted != 0L)
        val subtreeTopics = collectAllSubtreeTopics(id)
            .filter { it.id == id || (it.isDeleted == 1L && it.deletedAt == deletedAt) }

        queries.transaction {
            if (parentMissingOrDeleted) {
                queries.updateTopicParent(null, now, id)
            }
            subtreeTopics.forEach { t ->
                queries.undoDeleteTopic(t.id)
                queries.undoDeleteResourceEntriesByTopicId(t.id, deletedAt)
                queries.undoDeleteOpinionsByTopicId(t.id, deletedAt)
                queries.undoDeleteBookmarksByTopicId(t.id, deletedAt)
            }
        }
    }

    override suspend fun getDeletedTopics(): List<Topic> = withContext(dispatcher) {
        queries.getDeletedTopics().executeAsList().map { it.toTopic() }
    }
    
    override suspend fun updateTopicNotes(topicId: String, notes: String?) = withContext(dispatcher) {
        queries.updateTopicNotes(notes, Clock.System.now().toEpochMilliseconds(), topicId)
    }

    override suspend fun updateTopicColor(topicId: String, color: String?) = withContext(dispatcher) {
        queries.updateTopicColor(color, Clock.System.now().toEpochMilliseconds(), topicId)
    }

    
    override suspend fun incrementResourceCount(topicId: String) = withContext(dispatcher) {
        queries.incrementTopicResourceCount(Clock.System.now().toEpochMilliseconds(), topicId)
    }
    
    override suspend fun decrementResourceCount(topicId: String) = withContext(dispatcher) {
        queries.decrementTopicResourceCount(Clock.System.now().toEpochMilliseconds(), topicId)
    }
    
    override suspend fun deleteTopic(id: String) = withContext(dispatcher) {
        val subtree = collectAllSubtreeTopics(id).asReversed()
        queries.transaction {
            subtree.forEach { topic ->
                val resourceEntries = queries.getAllResourceEntriesByTopicId(topic.id).executeAsList()
                resourceEntries.forEach { resourceEntry ->
                    queries.deleteResource(resourceEntry.resourceId) // cascades to ResourceEntry and Opinions
                }
                queries.deleteTopic(topic.id)
            }
        }
    }
    
    override suspend fun searchTopics(query: String): List<Topic> = withContext(dispatcher) {
        // SQLDelight generates multiple parameters if :query is used multiple times
        queries.searchTopics(query, query).executeAsList().map { it.toTopic() }
    }

    override suspend fun findTopicByName(name: String): Topic? = withContext(dispatcher) {
        queries.findTopicByName(name).executeAsOneOrNull()?.toTopic()
    }

    override suspend fun renameTopic(id: String, newName: String) = withContext(dispatcher) {
        queries.renameTopic(newName, Clock.System.now().toEpochMilliseconds(), id)
    }

    override suspend fun updateTopicOrder(topicIds: List<String>) = withContext(dispatcher) {
        queries.transaction {
            topicIds.forEachIndexed { index, id ->
                queries.updateTopicOrder(index.toLong(), id)
            }
        }
    }

    override suspend fun updateTopicParent(topicId: String, parentId: String?) = withContext(dispatcher) {
        if (topicId == parentId) return@withContext
        if (parentId != null) {
            val allTopics = queries.getAllTopicsIncludingDeleted().executeAsList().associateBy { it.id }
            var curr: String? = parentId
            val visited = HashSet<String>()
            while (curr != null && visited.add(curr)) {
                if (curr == topicId) return@withContext // Prevent cycle
                curr = allTopics[curr]?.parentId
            }
        }
        queries.updateTopicParent(parentId, Clock.System.now().toEpochMilliseconds(), topicId)
    }
}

private fun TopicEntity.toTopic(): Topic = Topic(
    id = id,
    name = name,
    notes = notes,
    resourceCount = resourceCount.toInt(),
    sortOrder = sortOrder.toInt(),
    updatedAt = updatedAt,
    isDeleted = isDeleted == 1L,
    deletedAt = deletedAt,
    color = color,
    parentId = parentId
)
