package io.github.pocketkitapps.minimal.data

/**
 * Ordered pin list used by Home. Pure logic so it can be unit tested without Android.
 */
class PinLogic(initial: List<PinItem> = emptyList()) {
    private val items = initial.toMutableList()

    fun snapshot(): List<PinItem> = items.toList()

    fun isPinned(kind: PinKind, key: String): Boolean =
        items.any { it.kind == kind && it.key == key }

    fun pin(item: PinItem): Boolean {
        if (item.key.isBlank() || isPinned(item.kind, item.key)) return false
        items.add(item)
        return true
    }

    fun unpin(kind: PinKind, key: String): Boolean =
        items.removeAll { it.kind == kind && it.key == key }

    fun toggle(item: PinItem): Boolean {
        return if (isPinned(item.kind, item.key)) {
            unpin(item.kind, item.key)
            false
        } else {
            pin(item)
            true
        }
    }

    fun moveUp(index: Int): Boolean {
        if (index <= 0 || index >= items.size) return false
        val item = items.removeAt(index)
        items.add(index - 1, item)
        return true
    }

    fun moveDown(index: Int): Boolean {
        if (index < 0 || index >= items.lastIndex) return false
        val item = items.removeAt(index)
        items.add(index + 1, item)
        return true
    }

    fun move(from: Int, to: Int): Boolean {
        if (from == to) return false
        if (from !in items.indices || to !in items.indices) return false
        val item = items.removeAt(from)
        items.add(to, item)
        return true
    }

    fun replaceAll(next: List<PinItem>) {
        items.clear()
        val seen = mutableSetOf<Pair<PinKind, String>>()
        for (item in next) {
            if (item.key.isBlank()) continue
            if (seen.add(item.kind to item.key)) {
                items.add(item)
            }
        }
    }

    fun updateLabel(kind: PinKind, key: String, label: String): Boolean {
        val index = items.indexOfFirst { it.kind == kind && it.key == key }
        if (index < 0) return false
        items[index] = items[index].copy(label = label)
        return true
    }

    fun pruneMissingAndroid(existingKeys: Set<String>) {
        items.removeAll { it.kind == PinKind.ANDROID && it.key !in existingKeys }
    }

    fun pruneMissingWeb(existingUrls: Set<String>) {
        items.removeAll { it.kind == PinKind.WEB && it.key !in existingUrls }
    }
}
