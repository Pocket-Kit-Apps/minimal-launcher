package io.github.pocketkitapps.minimal.data

data class TodayTask(
    val text: String,
    val done: Boolean = false,
)

object TodayTasks {
    const val MAX_ITEMS = 3
    const val MAX_LENGTH = 48

    fun normalize(tasks: List<TodayTask>): List<TodayTask> {
        return tasks.mapNotNull { task ->
            val text = task.text.trim().take(MAX_LENGTH)
            if (text.isEmpty()) null else task.copy(text = text)
        }.take(MAX_ITEMS)
    }

    fun add(tasks: List<TodayTask>, text: String): List<TodayTask> {
        val current = normalize(tasks)
        if (current.size >= MAX_ITEMS) return current
        val cleaned = text.trim().take(MAX_LENGTH)
        if (cleaned.isEmpty()) return current
        return current + TodayTask(cleaned)
    }

    fun update(tasks: List<TodayTask>, index: Int, text: String): List<TodayTask> {
        val current = normalize(tasks).toMutableList()
        if (index !in current.indices) return current
        val cleaned = text.trim().take(MAX_LENGTH)
        if (cleaned.isEmpty()) {
            current.removeAt(index)
        } else {
            current[index] = current[index].copy(text = cleaned)
        }
        return current
    }

    fun toggle(tasks: List<TodayTask>, index: Int): List<TodayTask> {
        val current = normalize(tasks).toMutableList()
        if (index !in current.indices) return current
        current[index] = current[index].copy(done = !current[index].done)
        return current
    }

    fun clear(): List<TodayTask> = emptyList()

    fun encode(tasks: List<TodayTask>): String {
        return normalize(tasks).joinToString("\n") { task ->
            "${if (task.done) "1" else "0"}\t${task.text.replace('\t', ' ').replace('\n', ' ')}"
        }
    }

    fun decode(raw: String?): List<TodayTask> {
        if (raw.isNullOrBlank()) return emptyList()
        return normalize(
            raw.lineSequence().mapNotNull { line ->
                val split = line.split('\t', limit = 2)
                if (split.size != 2) return@mapNotNull null
                TodayTask(text = split[1], done = split[0] == "1")
            }.toList(),
        )
    }
}
