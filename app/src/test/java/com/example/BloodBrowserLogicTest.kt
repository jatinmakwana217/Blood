package com.example

import com.example.browser.OmniboxAction
import com.example.browser.TrackerShield
import com.example.browser.UrlAndCommandParser
import com.example.model.AppScreen
import com.example.model.OutputMode
import com.example.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BloodBrowserLogicTest {

    @Test
    fun parsesBloodCliExtractCommands() {
        assertEquals(
            OmniboxAction.Navigate("https://example.com", OutputMode.MARKDOWN),
            UrlAndCommandParser.parse("md example.com", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            OmniboxAction.Navigate("https://github.com/context-dot-dev/blood-browser", OutputMode.JSON),
            UrlAndCommandParser.parse("blood json github.com/context-dot-dev/blood-browser", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            OmniboxAction.SwitchMode(OutputMode.HTML),
            UrlAndCommandParser.parse("html", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            OmniboxAction.SwitchMode(OutputMode.TEXT),
            UrlAndCommandParser.parse("read", SearchEngine.DUCKDUCKGO),
        )
    }

    @Test
    fun parsesUtilityCommands() {
        assertEquals(OmniboxAction.ExportPdf, UrlAndCommandParser.parse("pdf", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.TakeScreenshot, UrlAndCommandParser.parse("shot", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.SetShield(false), UrlAndCommandParser.parse("shield off", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.OpenScreen(AppScreen.NETWORK), UrlAndCommandParser.parse("net", SearchEngine.DUCKDUCKGO))
    }

    @Test
    fun resolvesUrlsAndSearchQueries() {
        assertEquals("https://example.com", UrlAndCommandParser.resolveUrlOrSearch("example.com", SearchEngine.DUCKDUCKGO))
        assertEquals("http://localhost:8080", UrlAndCommandParser.resolveUrlOrSearch("localhost:8080", SearchEngine.DUCKDUCKGO))
        assertEquals(
            "https://duckduckgo.com/?q=kotlin+compose",
            UrlAndCommandParser.resolveUrlOrSearch("kotlin compose", SearchEngine.DUCKDUCKGO),
        )
    }

    @Test
    fun blocksKnownTrackersAndSubdomains() {
        assertTrue(TrackerShield.isBlocked("www.google-analytics.com"))
        assertTrue(TrackerShield.isBlocked("stats.g.doubleclick.net"))
        assertTrue(TrackerShield.isBlocked("connect.facebook.net"))
        assertFalse(TrackerShield.isBlocked("example.com"))
        assertFalse(TrackerShield.isBlocked("github.com"))
    }

    @Test
    fun classifiesAllSupportedFileKinds() {
        assertEquals(com.example.model.FileKind.VIDEO, com.example.files.FileInspector.classifyKind("video/mp4", "mp4"))
        assertEquals(com.example.model.FileKind.IMAGE, com.example.files.FileInspector.classifyKind("image/jpeg", "jpg"))
        assertEquals(com.example.model.FileKind.AUDIO, com.example.files.FileInspector.classifyKind("audio/mpeg", "mp3"))
        assertEquals(com.example.model.FileKind.PDF, com.example.files.FileInspector.classifyKind("application/pdf", "pdf"))
        assertEquals(com.example.model.FileKind.HTML, com.example.files.FileInspector.classifyKind("text/html", "html"))
        assertEquals(com.example.model.FileKind.JSON, com.example.files.FileInspector.classifyKind("application/json", "json"))
        assertEquals(com.example.model.FileKind.MARKDOWN, com.example.files.FileInspector.classifyKind("text/plain", "md"))
        assertEquals(com.example.model.FileKind.BINARY, com.example.files.FileInspector.classifyKind("application/zip", "zip"))
    }

    @Test
    fun parsesMediaAndFileCommands() {
        assertEquals(OmniboxAction.PickAnyFile, UrlAndCommandParser.parse("file", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.PickVideo, UrlAndCommandParser.parse("video", SearchEngine.DUCKDUCKGO))
        assertEquals(OmniboxAction.PickPhoto, UrlAndCommandParser.parse("photo", SearchEngine.DUCKDUCKGO))
    }
}
