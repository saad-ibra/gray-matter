package com.example.graymatter.domain

/**
 * Topics are internal organizational groupings.
 */
data class Topic(
    val id: String,
    val name: String,
    val notes: String? = null,
    val resourceCount: Int = 0,
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val color: String? = null,
    val parentId: String? = null
)

data class HierarchicalTopic(
    val topic: Topic,
    val depth: Int
)

fun List<Topic>.toHierarchicalOrder(): List<HierarchicalTopic> {
    if (isEmpty()) return emptyList()
    val topicIds = mapTo(HashSet()) { it.id }
    val childrenByParent = groupBy { if (it.parentId != null && it.parentId in topicIds) it.parentId else null }
    val result = mutableListOf<HierarchicalTopic>()
    val visited = HashSet<String>()

    fun visit(topic: Topic, depth: Int) {
        if (!visited.add(topic.id)) return
        result.add(HierarchicalTopic(topic, depth))
        childrenByParent[topic.id]?.forEach { child ->
            visit(child, depth + 1)
        }
    }

    childrenByParent[null]?.forEach { root -> visit(root, 0) }
    forEach { topic ->
        if (topic.id !in visited) visit(topic, 0)
    }
    return result
}

fun List<Topic>.descendantIdsOf(topicId: String): Set<String> {
    val childrenByParent = groupBy { it.parentId }
    val descendants = HashSet<String>()
    val queue = ArrayDeque<String>()
    queue.add(topicId)
    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        childrenByParent[current]?.forEach { child ->
            if (descendants.add(child.id)) {
                queue.add(child.id)
            }
        }
    }
    return descendants
}

fun List<Topic>.ancestorChainOf(topicId: String): List<Topic> {
    val map = associateBy { it.id }
    val chain = mutableListOf<Topic>()
    val visited = HashSet<String>()
    var currId = map[topicId]?.parentId
    while (currId != null && visited.add(currId)) {
        val parent = map[currId] ?: break
        chain.add(0, parent)
        currId = parent.parentId
    }
    return chain
}
