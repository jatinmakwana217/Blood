package com.example.browser

/**
 * Pure-Kotlin CSS rule manager that cleanly merges visual element edits into a single
 * persistent Global ("*") or per-site CSS override stylesheet with !important priority.
 */
object GlobalCssAutoSaver {

    const val GLOBAL_RULE_NAME = "Global Auto-Edit CSS"
    const val SITE_RULE_PREFIX = "Auto-Edit CSS: "

    fun siteRuleName(host: String): String = "$SITE_RULE_PREFIX${SiteOverridesInjector.extractHost(host)}"

    fun parseRuleMap(css: String): LinkedHashMap<String, LinkedHashMap<String, String>> {
        val result = LinkedHashMap<String, LinkedHashMap<String, String>>()
        val cleaned = css.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
        val blockRegex = Regex("([^{}]+)\\{([^{}]*)}")
        for (match in blockRegex.findAll(cleaned)) {
            val selector = match.groupValues[1].trim()
            val body = match.groupValues[2].trim()
            if (selector.isEmpty()) continue
            val decls = result.getOrPut(selector) { LinkedHashMap() }
            body.split(';').forEach { part ->
                val idx = part.indexOf(':')
                if (idx <= 0) return@forEach
                val prop = part.substring(0, idx).trim().lowercase()
                val value = part.substring(idx + 1).trim()
                if (prop.isNotEmpty() && value.isNotEmpty()) {
                    decls[prop] = value
                }
            }
        }
        return result
    }

    fun serializeRuleMap(rules: LinkedHashMap<String, LinkedHashMap<String, String>>): String {
        val nonEmpty = rules.filterValues { it.isNotEmpty() }
        if (nonEmpty.isEmpty()) return ""
        return nonEmpty.entries.joinToString("\n\n") { (selector, decls) ->
            buildString {
                append(selector).append(" {\n")
                decls.forEach { (prop, value) ->
                    append("  ").append(prop).append(": ").append(value).append(";\n")
                }
                append("}")
            }
        }
    }

    fun ensureImportant(rawValue: String): String {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.endsWith("!important", ignoreCase = true)) {
            trimmed
        } else {
            "$trimmed !important"
        }
    }

    fun upsertProperty(
        existingCss: String,
        selector: String,
        property: String,
        value: String,
        forceImportant: Boolean = true,
    ): String {
        val cleanSel = selector.trim()
        val cleanProp = PageEditorJs.sanitizeCssProperty(property)
        val cleanVal = value.trim()
        if (cleanSel.isEmpty() || cleanProp.isEmpty()) return existingCss
        val map = parseRuleMap(existingCss)
        if (cleanVal.isEmpty()) {
            map[cleanSel]?.remove(cleanProp)
            if (map[cleanSel]?.isEmpty() == true) map.remove(cleanSel)
        } else {
            val decls = map.getOrPut(cleanSel) { LinkedHashMap() }
            decls[cleanProp] = if (forceImportant) ensureImportant(cleanVal) else cleanVal
        }
        return serializeRuleMap(map)
    }

    fun removeSelector(existingCss: String, selector: String): String {
        val cleanSel = selector.trim()
        if (cleanSel.isEmpty()) return existingCss
        val map = parseRuleMap(existingCss)
        map.remove(cleanSel)
        return serializeRuleMap(map)
    }

    fun countRules(css: String): Int = parseRuleMap(css).count { it.value.isNotEmpty() }

    fun selectorRuleCount(css: String, selector: String): Int =
        parseRuleMap(css)[selector.trim()]?.size ?: 0

    fun formatSelectorBlock(selector: String, css: String): String {
        val cleanSel = selector.trim()
        val decls = parseRuleMap(css)[cleanSel] ?: return ""
        if (decls.isEmpty()) return ""
        return buildString {
            append(cleanSel).append(" {\n")
            decls.forEach { (p, v) ->
                append("  ").append(p).append(": ").append(v).append(";\n")
            }
            append("}")
        }
    }
}
