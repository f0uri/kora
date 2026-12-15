package com.youssef.kora.data.source

/** A minimal reader for the M3U playlists the free channel lists are published as. */
object M3uParser {

    data class Entry(
        val id: String,
        val name: String,
        val logo: String?,
        val group: String?,
        val url: String,
    )

    private val attribute = Regex("""([A-Za-z0-9-]+)="([^"]*)"""")

    fun parse(text: String): List<Entry> {
        val entries = mutableListOf<Entry>()
        var pending: Entry? = null
        for (line in text.lineSequence()) {
            val trimmed = line.trim()
            when {
                trimmed.startsWith("#EXTINF", ignoreCase = true) -> pending = extInf(trimmed)
                trimmed.isEmpty() || trimmed.startsWith("#") -> Unit
                else -> {
                    pending?.let { entries += it.copy(url = trimmed) }
                    pending = null
                }
            }
        }
        return entries
    }

    private fun extInf(line: String): Entry {
        val attributes = attribute.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
        val name = line.substringAfterLast(',', "").trim()
        return Entry(
            id = attributes["tvg-id"].orEmpty().ifBlank { name },
            name = name,
            logo = attributes["tvg-logo"]?.takeIf { it.isNotBlank() },
            group = attributes["group-title"],
            url = "",
        )
    }
}
