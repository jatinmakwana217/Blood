package com.example.browser

import com.example.model.AppScreen
import com.example.model.OutputMode
import com.example.model.SearchEngine
import java.net.URLEncoder

sealed interface OmniboxAction {
    data class Navigate(val url: String, val outputMode: OutputMode? = null) : OmniboxAction
    data class SwitchMode(val mode: OutputMode) : OmniboxAction
    data class OpenScreen(val screen: AppScreen) : OmniboxAction
    data object ExportPdf : OmniboxAction
    data object TakeScreenshot : OmniboxAction
    data class SetShield(val enabled: Boolean) : OmniboxAction
    data class SetJavaScript(val enabled: Boolean) : OmniboxAction
    data object ToggleDesktop : OmniboxAction
    data object NewIncognitoTab : OmniboxAction
    data object ClearHistory : OmniboxAction
    data object GoHome : OmniboxAction
    data object PickAnyFile : OmniboxAction
    data object PickVideo : OmniboxAction
    data object PickPhoto : OmniboxAction
}

object UrlAndCommandParser {
    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}(:\d+)?(/.*)?$""")

    fun parse(rawInput: String, searchEngine: SearchEngine): OmniboxAction? {
        val input = rawInput.trim()
        if (input.isEmpty()) return null

        val lower = input.lowercase()

        // Strip optional "blood " CLI prefix so users can type e.g. "blood md example.com"
        val cliText = if (lower.startsWith("blood ")) input.substring(6).trim() else input
        val parts = cliText.split(Regex("\\s+"), limit = 2)
        val verb = parts[0].lowercase()
        val arg = parts.getOrNull(1)?.trim().orEmpty()

        when (verb) {
            "md", "markdown" -> return if (arg.isNotEmpty()) {
                OmniboxAction.Navigate(resolveUrlOrSearch(arg, searchEngine), OutputMode.MARKDOWN)
            } else {
                OmniboxAction.SwitchMode(OutputMode.MARKDOWN)
            }

            "html", "source" -> return if (arg.isNotEmpty()) {
                OmniboxAction.Navigate(resolveUrlOrSearch(arg, searchEngine), OutputMode.HTML)
            } else {
                OmniboxAction.SwitchMode(OutputMode.HTML)
            }

            "json" -> return if (arg.isNotEmpty()) {
                OmniboxAction.Navigate(resolveUrlOrSearch(arg, searchEngine), OutputMode.JSON)
            } else {
                OmniboxAction.SwitchMode(OutputMode.JSON)
            }

            "text", "txt", "read", "reader" -> return if (arg.isNotEmpty()) {
                OmniboxAction.Navigate(resolveUrlOrSearch(arg, searchEngine), OutputMode.TEXT)
            } else {
                OmniboxAction.SwitchMode(OutputMode.TEXT)
            }

            "web", "open" -> return if (arg.isNotEmpty()) {
                OmniboxAction.Navigate(resolveUrlOrSearch(arg, searchEngine), OutputMode.WEB)
            } else {
                OmniboxAction.SwitchMode(OutputMode.WEB)
            }

            "pdf" -> return OmniboxAction.ExportPdf
            "shot", "screenshot", "snap" -> return OmniboxAction.TakeScreenshot
            "shield" -> {
                if (arg.equals("on", true) || arg.equals("true", true)) return OmniboxAction.SetShield(true)
                if (arg.equals("off", true) || arg.equals("false", true)) return OmniboxAction.SetShield(false)
            }
            "js" -> {
                if (arg.equals("on", true) || arg.equals("true", true)) return OmniboxAction.SetJavaScript(true)
                if (arg.equals("off", true) || arg.equals("false", true)) return OmniboxAction.SetJavaScript(false)
            }
            "desktop" -> if (arg.isEmpty()) return OmniboxAction.ToggleDesktop
            "incognito", "private" -> if (arg.isEmpty()) return OmniboxAction.NewIncognitoTab
            "home", "blood://home" -> return OmniboxAction.GoHome
            "tabs" -> if (arg.isEmpty()) return OmniboxAction.OpenScreen(AppScreen.TABS)
            "bookmarks" -> if (arg.isEmpty()) return OmniboxAction.OpenScreen(AppScreen.BOOKMARKS)
            "history" -> if (arg.isEmpty()) return OmniboxAction.OpenScreen(AppScreen.HISTORY)
            "extracts", "saved" -> if (arg.isEmpty()) return OmniboxAction.OpenScreen(AppScreen.EXTRACTS)
            "settings" -> if (arg.isEmpty()) return OmniboxAction.OpenScreen(AppScreen.SETTINGS)
            "net", "network", "requests" -> if (arg.isEmpty()) return OmniboxAction.OpenScreen(AppScreen.NETWORK)
            "file", "openfile", "files" -> if (arg.isEmpty()) return OmniboxAction.PickAnyFile
            "video", "play", "movie" -> if (arg.isEmpty()) return OmniboxAction.PickVideo
            "photo", "image", "img", "pic" -> if (arg.isEmpty()) return OmniboxAction.PickPhoto
            "clear" -> if (arg.equals("history", true) || arg.isEmpty()) return OmniboxAction.ClearHistory
        }

        return OmniboxAction.Navigate(resolveUrlOrSearch(input, searchEngine))
    }

    fun resolveUrlOrSearch(raw: String, searchEngine: SearchEngine): String {
        val text = raw.trim()
        if (text.startsWith("http://", ignoreCase = true) ||
            text.startsWith("https://", ignoreCase = true) ||
            text.startsWith("about:", ignoreCase = true)
        ) {
            return text
        }
        val looksLikeLocalhost = text.startsWith("localhost", ignoreCase = true) ||
            ipv4Regex.matches(text)
        if (looksLikeLocalhost) {
            return "http://$text"
        }
        val hasSpaces = text.any { it.isWhitespace() }
        val hasDot = text.contains('.') && !text.startsWith('.') && !text.endsWith('.')
        if (!hasSpaces && hasDot) {
            return "https://$text"
        }
        val encoded = URLEncoder.encode(text, "UTF-8")
        return searchEngine.queryUrlPrefix + encoded
    }
}
