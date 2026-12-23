package com.example.graymatter.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.graymatter.data.ResourceEntryRepository
import com.example.graymatter.data.OpinionRepository
import com.example.graymatter.data.ResourceRepository
import com.example.graymatter.data.TopicRepository
import com.example.graymatter.data.ReferenceLinkRepository
import com.example.graymatter.domain.Bookmark
import com.example.graymatter.domain.ResourceEntry
import com.example.graymatter.domain.ResourceEntryWithDetails
import com.example.graymatter.domain.Opinion
import com.example.graymatter.domain.Topic
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

/**
 * ViewModel responsible for all trash/deletion operations.
 * Manages the Recently Deleted screen, cascade deletions,
 * purge scheduling, and restore flows.
 */
class TrashViewModel(
    private val resourceEntryRepository: ResourceEntryRepository,
    private val resourceRepository: ResourceRepository,
    private val opinionRepository: OpinionRepository,
    private val topicRepository: TopicRepository,
    private val referenceLinkRepository: ReferenceLinkRepository
) : ViewModel() {

    // -- Deleted items state (Reactive) --
    
    val deletedTopics: StateFlow<List<Topic>> = topicRepository.deletedTopicsStream
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedResourceEntries: StateFlow<List<ResourceEntryWithDetails>> = combine(
        resourceEntryRepository.deletedResourceEntriesStream,
        deletedTopics
    ) { entries, topics ->
        val deletedTopicIds = topics.map { it.id }.toSet()
        entries.filter { it.topicId == null || it.topicId !in deletedTopicIds }
            .mapNotNull { resourceEntryRepository.getResourceEntryWithDetails(it.id) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedOpinions: StateFlow<List<Opinion>> = combine(
        opinionRepository.deletedOpinionsStream,
        resourceEntryRepository.deletedResourceEntriesStream
    ) { opinions, entries ->
        val deletedEntryIds = entries.map { it.id }.toSet()
        opinions.filter { it.itemId !in deletedEntryIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedBookmarks: StateFlow<List<Bookmark>> = combine(
        resourceRepository.deletedBookmarksStream,
        resourceEntryRepository.deletedResourceEntriesStream
    ) { bookmarks, entries ->
        val deletedResourceIds = entries.map { it.resourceId }.toSet()
        bookmarks.filter { it.resourceId !in deletedResourceIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Restore flow: when non-null, the restored resource entry needs a topic assigned
    private val _restoreNeedsTopicId = MutableStateFlow<String?>(null)
    val restoreNeedsTopicId: StateFlow<String?> = _restoreNeedsTopicId.asStateFlow()

    init {
        purgeOldDeletedItems()
    }

    // -- Load & Refresh (Removed in favor of reactive streams) --

    fun purgeOldDeletedItems() {
        viewModelScope.launch {
            val now = Clock.System.now().toEpochMilliseconds()
            val thirtyDaysInMillis = 30L * 24 * 60 * 60 * 1000

            topicRepository.getDeletedTopics().forEach {
                val deletedAt = it.deletedAt
                if (deletedAt != null && now - deletedAt > thirtyDaysInMillis) permanentlyDeleteTopic(it.id)
            }
            resourceEntryRepository.getDeletedResourceEntries().forEach {
                val deletedAt = it.deletedAt
                if (deletedAt != null && now - deletedAt > thirtyDaysInMillis) permanentlyDeleteResourceEntry(it.id)
            }
            opinionRepository.getDeletedOpinions().forEach {
                val deletedAt = it.deletedAt
                if (deletedAt != null && now - deletedAt > thirtyDaysInMillis) permanentlyDeleteOpinion(it.id)
            }
            resourceRepository.getDeletedBookmarks().forEach {
                val deletedAt = it.deletedAt
                if (deletedAt != null && now - deletedAt > thirtyDaysInMillis) permanentlyDeleteBookmark(it.id)
            }

            // Sweep orphans left behind by any data leak
            resourceRepository.cleanOrphanResources()
            resourceRepository.cleanOrphanReadingData()
            referenceLinkRepository.cleanOrphanReferenceLinks()
        }
    }

    // -- Restore flow --

    fun clearRestoreNeedsTopic() {
        _restoreNeedsTopicId.value = null
    }

    fun cancelRestore(resourceEntryId: String) {
        viewModelScope.launch {
            // Put it back in trash since user declined to pick a topic
            resourceEntryRepository.softDeleteResourceEntry(resourceEntryId)
            _restoreNeedsTopicId.value = null
        }
    }

    // -- Opinion delete/undo/permanent --

    fun deleteOpinion(opinionId: String) {
        viewModelScope.launch {
            val opinion = opinionRepository.getOpinionById(opinionId)
            opinionRepository.softDeleteOpinion(opinionId)
            if (opinion != null && opinion.pageNumber != null) {
                val item = resourceEntryRepository.getResourceEntryById(opinion.itemId)
                if (item != null) {
                    val bookmarks = resourceRepository.getBookmarks(item.resourceId)
                    val matchingBookmark = bookmarks.find { it.createdAt == opinion.createdAt }
                    if (matchingBookmark != null) {
                        resourceRepository.softDeleteBookmark(matchingBookmark.id)
                    }
                }
            }
        }
    }

    fun undoDeleteOpinion(opinionId: String) {
        viewModelScope.launch {
            val opinion = opinionRepository.getOpinionById(opinionId)
            opinionRepository.undoDeleteOpinion(opinionId)
            if (opinion != null && opinion.pageNumber != null) {
                val item = resourceEntryRepository.getResourceEntryById(opinion.itemId)
                if (item != null) {
                    val bookmarks = resourceRepository.getDeletedBookmarks()
                    val matchingBookmark = bookmarks.find { it.createdAt == opinion.createdAt && it.resourceId == item.resourceId }
                    if (matchingBookmark != null) {
                        resourceRepository.undoDeleteBookmark(matchingBookmark.id)
                    }
                }
            }
        }
    }

    fun permanentlyDeleteOpinion(opinionId: String) {
        viewModelScope.launch {
            // Clean up the image file if this is a Vision Entry
            val opinion = opinionRepository.getOpinionById(opinionId)
            if (opinion?.imagePath != null && opinion.imagePath!!.contains("/files/")) {
                val file = java.io.File(opinion.imagePath!!)
                if (file.exists()) file.delete()
            }
            // Clean reference links before deleting
            referenceLinkRepository.deleteReferenceLinksBySource(opinionId)
            referenceLinkRepository.deleteReferenceLinksByTarget(opinionId)
            opinionRepository.deleteOpinion(opinionId)
        }
    }

    // -- Resource Entry delete/undo/permanent --

    fun deleteResourceEntry(resourceEntryId: String) {
        viewModelScope.launch {
            resourceEntryRepository.softDeleteResourceEntry(resourceEntryId)
        }
    }

    fun undoDeleteResourceEntry(resourceEntryId: String) {
        viewModelScope.launch {
            resourceEntryRepository.undoDeleteResourceEntry(resourceEntryId)

            // Validate parent still exists — if not, prompt user to pick a topic
            val entry = resourceEntryRepository.getResourceEntryById(resourceEntryId)
            if (entry != null) {
                val topicId = entry.topicId
                if (topicId == null) {
                    // No topic assigned — needs re-parenting
                    _restoreNeedsTopicId.value = resourceEntryId
                } else {
                    // Check if the topic still exists (not permanently deleted)
                    val topic = topicRepository.getTopicById(topicId)
                    if (topic == null) {
                        // Topic was permanently deleted — needs re-parenting
                        _restoreNeedsTopicId.value = resourceEntryId
                    }
                }
            }
        }
    }

    fun assignTopicToResourceEntry(resourceEntryId: String, topicId: String) {
        viewModelScope.launch {
            resourceEntryRepository.updateResourceEntryTopic(resourceEntryId, topicId)
        }
    }

    fun permanentlyDeleteResourceEntry(resourceEntryId: String) {
        viewModelScope.launch {
            val details = resourceEntryRepository.getResourceEntryWithDetails(resourceEntryId)
            val filePath = details?.resource?.filePath

            // Clean up reference links for all child opinions and the resource itself
            if (details != null) {
                details.opinions.forEach { opinion ->
                    referenceLinkRepository.deleteReferenceLinksBySource(opinion.id)
                    referenceLinkRepository.deleteReferenceLinksByTarget(opinion.id)
                }
                referenceLinkRepository.deleteReferenceLinksBySource(details.resource.id)
                referenceLinkRepository.deleteReferenceLinksByTarget(details.resource.id)
            }

            resourceEntryRepository.deleteResourceEntry(resourceEntryId)

            // Delete physical file if it exists and is in our app's private directory
            if (filePath != null && filePath.contains("/files/resources/")) {
                val file = java.io.File(filePath)
                if (file.exists()) {
                    file.delete()
                }
            }
        }
    }

    // -- Topic delete/undo/permanent --

    fun deleteTopic(topicId: String) {
        viewModelScope.launch {
            topicRepository.softDeleteTopic(topicId)
        }
    }

    fun deleteTopics(topicIds: List<String>) {
        viewModelScope.launch {
            topicIds.forEach { topicRepository.softDeleteTopic(it) }
        }
    }

    fun undoDeleteTopics(topicIds: List<String>) {
        viewModelScope.launch {
            topicIds.forEach { topicRepository.undoDeleteTopic(it) }
        }
    }

    fun undoDeleteTopic(topicId: String) {
        viewModelScope.launch {
            topicRepository.undoDeleteTopic(topicId)
        }
    }

    fun permanentlyDeleteTopic(topicId: String) {
        viewModelScope.launch {
            cascadeDeleteTopic(topicId)
        }
    }

    /**
     * Deletes multiple topics and ALL their contents permanently.
     */
    fun deleteTopicsPermanently(topicIds: List<String>) {
        viewModelScope.launch {
            topicIds.forEach { cascadeDeleteTopic(it) }
        }
    }

    /**
     * Full cascade delete: cleans up reference links, physical files,
     * opinions, resource entries, and the topic record itself.
     */
    private suspend fun cascadeDeleteTopic(topicId: String) {
        // Collect this topic and all nested descendant topics
        val allTopics = topicRepository.getAllTopicsIncludingDeleted()
        val childrenByParent = allTopics.groupBy { it.parentId }
        val subtreeIds = mutableListOf<String>()
        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        queue.add(topicId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visited.add(current)) continue
            subtreeIds.add(current)
            childrenByParent[current]?.forEach { queue.add(it.id) }
        }

        for (tId in subtreeIds) {
            // 1. Get ALL resource entries belonging to this topic (including deleted ones)
            val topicEntries = resourceEntryRepository.getAllResourceEntriesByTopicId(tId)

            for (entry in topicEntries) {
                // 2. Clean up opinion image files and hard delete all opinions for this entry
                val opinions = opinionRepository.getAllOpinionsByItemId(entry.id)
                for (opinion in opinions) {
                    if (opinion.imagePath != null && opinion.imagePath!!.contains("/files/")) {
                        val imageFile = java.io.File(opinion.imagePath!!)
                        if (imageFile.exists()) imageFile.delete()
                    }
                }
                opinionRepository.deleteOpinionsByItemId(entry.id)

                // 3. Hard delete all bookmarks and reading data for the associated resource
                resourceRepository.deleteBookmarksByResourceId(entry.resourceId)
                resourceRepository.deleteReadingProgress(entry.resourceId)
                resourceRepository.deleteReadingSettings(entry.resourceId)

                // 4. Delete reference links where this resource is the target
                referenceLinkRepository.deleteReferenceLinksByTarget(entry.resourceId)

                // 5. Delete physical file if it lives in our private storage
                val resource = resourceRepository.getResourceById(entry.resourceId)
                val filePath = resource?.filePath
                if (filePath != null && filePath.contains("/files/resources/")) {
                    val file = java.io.File(filePath)
                    if (file.exists()) file.delete()
                }

                // 6. Delete the resource entry record
                resourceEntryRepository.deleteResourceEntry(entry.id)
            }

            // Delete reference links involving this topic
            referenceLinkRepository.deleteReferenceLinksBySource(tId)
            referenceLinkRepository.deleteReferenceLinksByTarget(tId)
        }

        // 8. Delete the topic subtree itself
        topicRepository.deleteTopic(topicId)

        // 9. Run global cleanups to remove orphan resources and dead reference links
        resourceRepository.cleanOrphanResources()
        resourceRepository.cleanOrphanReadingData()
        referenceLinkRepository.cleanOrphanReferenceLinks()
    }

    // -- Bookmark delete/undo/permanent --

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            resourceRepository.softDeleteBookmark(bookmarkId)
        }
    }

    fun undoDeleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            resourceRepository.undoDeleteBookmark(bookmarkId)
        }
    }

    fun permanentlyDeleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            // Clean reference links before deleting
            referenceLinkRepository.deleteReferenceLinksBySource(bookmarkId)
            referenceLinkRepository.deleteReferenceLinksByTarget(bookmarkId)
            resourceRepository.deleteBookmark(bookmarkId)
        }
    }
}
