package com.golivealarm.app.logic

/**
 * Parses what the user typed for a Kick channel into a clean slug.
 * Accepts a plain name ("chinnzz"), a full link with or without scheme
 * ("https://kick.com/chinnzz", "kick.com/chinnzz", "www.kick.com/chinnzz/"),
 * and returns null for empty or invalid input.
 */
object KickSlugParser {

    private val SLUG_REGEX = Regex("^[A-Za-z0-9_]{3,25}$")

    fun parse(rawInput: String?): String? {
        if (rawInput == null) return null
        var text = rawInput.trim()
        if (text.isEmpty()) return null
        text = text.removePrefix("https://").removePrefix("http://")
        text = text.removePrefix("www.")
        // Strip a kick.com host prefix if present, keeping only the first path part.
        if (text.startsWith("kick.com/", ignoreCase = true)) {
            text = text.substring("kick.com/".length)
        } else if (text.equals("kick.com", ignoreCase = true)) {
            return null
        }
        // More than one path part means a deeper link, not a channel link.
        // Reject it instead of silently guessing a channel from it.
        val pathParts = text.split("/").filter { it.isNotEmpty() }
        if (pathParts.size > 1) return null
        // Drop any query string or fragment, then trailing slashes.
        text = pathParts.firstOrNull().orEmpty().split("?", "#").firstOrNull().orEmpty().trim()
        if (!SLUG_REGEX.matches(text)) return null
        return text.lowercase()
    }
}
