package dev.grod.quick

import java.text.Normalizer

private val marks = Regex("\\p{M}+")

fun fold(s: String) = Normalizer.normalize(s.lowercase().replace('ı', 'i'), Normalizer.Form.NFD)
    .replace(marks, "").trim()

data class Entry(val id: String, val label: String, val count: Int = 0) {
    val key = fold(label)
}

fun results(entries: List<Entry>, query: String): List<Entry> {
    val q = fold(query)
    val matches = entries.filter { q in it.key }.sortedWith(
        compareBy<Entry> { !it.key.startsWith(q) }.thenByDescending { it.count }.thenBy { it.key }
    )
    return if (q.isEmpty()) matches.take(8) else matches
}

data class Clip(val text: String, val pinned: Boolean = false) {
    val key = fold(text)
}

fun remember(history: List<Clip>, text: String, sensitive: Boolean): List<Clip> {
    if (sensitive || text.isBlank() || text.length > 4096) return history
    val item = history.find { it.text == text } ?: Clip(text)
    return (listOf(item) + history.filterNot { it.text == text }).sortedByDescending { it.pinned }.take(50)
}

enum class Gesture { SEARCH, HISTORY, LAUNCH }

fun gesture(left: Float, up: Float, hit: Boolean) = when {
    up >= 48 && left < 36 -> Gesture.HISTORY
    left >= 36 && hit -> Gesture.LAUNCH
    else -> Gesture.SEARCH
}
