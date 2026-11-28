package com.br.salesly.tasks.bridge

internal class TaskRequestDeduplicator {
    private val seen = LinkedHashSet<String>()
    fun accept(request: NativeTaskRequest): Boolean {
        val key = request.requestId
        if (!seen.add(key)) return false
        if (seen.size > 128) seen.remove(seen.first())
        return true
    }
    fun clear() = seen.clear()
}
