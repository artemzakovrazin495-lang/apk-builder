package dev.ghostfeed

enum class Action { SHOW, BLUR, HIDE }
enum class Kind { WORD, TAG, AUTHOR }

data class Video(val title: String, val author: String, val tags: Set<String>, val url: String)

data class Rule(val kind: Kind, val value: String, val action: Action) {
    fun matches(v: Video): Boolean = when (kind) {
        Kind.WORD -> Regex(
            "(?<![\\p{L}\\p{N}_])${Regex.escape(value)}(?![\\p{L}\\p{N}_])",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(v.title)
        Kind.TAG -> v.tags.any { it.equals(value, ignoreCase = true) }
        Kind.AUTHOR -> v.author.equals(value, ignoreCase = true)
    }
}

fun decide(v: Video, rules: List<Rule>): Action =
    rules.filter { it.matches(v) }.maxOfOrNull { it.action } ?: Action.SHOW
