package com.example.browser

import com.example.model.DownloadLinkItem
import com.example.model.LinkCheckItem
import com.example.model.MediaCheckItem
import com.example.model.SiteScanReport
import com.example.model.SourceIssueItem
import org.json.JSONObject

object SiteDeepScanner {

    val SCAN_SITE_JS = """
        (function() {
            try {
                function arr(nl, max) { return Array.prototype.slice.call(nl || [], 0, max || 200); }
                function extOf(url) {
                    try {
                        var p = new URL(url, location.href).pathname || '';
                        var m = p.match(/\.([a-zA-Z0-9]{1,6})$/);
                        return m ? m[1].toLowerCase() : '';
                    } catch (_) { return ''; }
                }
                var dlExts = {
                    apk: 'APK', xapk: 'APK', apks: 'APK',
                    zip: 'ZIP', rar: 'ARCHIVE', '7z': 'ARCHIVE', tar: 'ARCHIVE', gz: 'ARCHIVE',
                    pdf: 'PDF', exe: 'EXE', msi: 'INSTALLER', dmg: 'INSTALLER', deb: 'INSTALLER',
                    mp4: 'VIDEO', mkv: 'VIDEO', webm: 'VIDEO', mov: 'VIDEO',
                    mp3: 'AUDIO', wav: 'AUDIO', flac: 'AUDIO', m4a: 'AUDIO',
                    doc: 'DOC', docx: 'DOC', xls: 'SHEET', xlsx: 'SHEET', ppt: 'SLIDE', pptx: 'SLIDE',
                    csv: 'DATA', json: 'DATA', xml: 'DATA', txt: 'TEXT', iso: 'IMAGE'
                };
                var downloads = [];
                var seenDl = {};
                function pushDl(label, url, kind, ext, isBtn) {
                    var key = (url || label).slice(0, 260);
                    if (!key || seenDl[key] || downloads.length >= 120) return;
                    seenDl[key] = 1;
                    downloads.push({
                        label: (label || ext || kind || 'Download').trim().slice(0, 90),
                        url: url || '',
                        kind: kind,
                        extension: ext || '',
                        isButton: !!isBtn,
                        isInsecure: /^http:\/\//i.test(url || '')
                    });
                }

                // 1. Download links & buttons
                arr(document.querySelectorAll('a[href]'), 400).forEach(function(a) {
                    var href = a.href || '';
                    if (!href || href.indexOf('javascript:') === 0) return;
                    var text = (a.innerText || a.getAttribute('aria-label') || a.getAttribute('title') || '').trim();
                    var ext = extOf(href);
                    var hasDlAttr = a.hasAttribute('download');
                    var looksDlText = /\b(download|install apk|get apk|save file|export|free download)\b/i.test(text);
                    if (hasDlAttr || dlExts[ext] || looksDlText) {
                        var kind = dlExts[ext] || (hasDlAttr ? 'DOWNLOAD' : 'BUTTON');
                        pushDl(text || a.getAttribute('download') || href.split('/').pop(), href, kind, ext, looksDlText && !dlExts[ext]);
                    }
                });
                arr(document.querySelectorAll('button, input[type="submit"], input[type="button"], [role="button"]'), 150).forEach(function(b) {
                    var text = (b.innerText || b.value || b.getAttribute('aria-label') || '').trim();
                    if (/\b(download|install apk|get apk|export|save pdf|get file)\b/i.test(text)) {
                        var dataUrl = b.getAttribute('data-url') || b.getAttribute('data-href') || b.getAttribute('data-download') || '';
                        pushDl(text, dataUrl, 'BUTTON', extOf(dataUrl), true);
                    }
                });

                // 2. Photos, videos & audio checker
                var media = [];
                var seenMedia = {};
                function pushMedia(url, type, alt, dims, broken) {
                    if (!url || seenMedia[url] || media.length >= 160) return;
                    seenMedia[url] = 1;
                    media.push({
                        url: url,
                        mediaType: type,
                        alt: (alt || '').slice(0, 80),
                        dimensions: dims || '',
                        isBroken: !!broken
                    });
                }
                arr(document.querySelectorAll('img'), 140).forEach(function(img) {
                    var src = img.currentSrc || img.src || img.getAttribute('data-src') || '';
                    if (!src) return;
                    var broken = img.complete && img.naturalWidth === 0 && !/^data:/i.test(src);
                    var dims = img.naturalWidth ? (img.naturalWidth + 'x' + img.naturalHeight) : '';
                    pushMedia(src, 'IMAGE', img.alt || '', dims, broken);
                });
                arr(document.querySelectorAll('video, video source'), 40).forEach(function(v) {
                    var src = v.currentSrc || v.src || '';
                    if (!src) return;
                    var dims = v.videoWidth ? (v.videoWidth + 'x' + v.videoHeight) : '';
                    pushMedia(src, 'VIDEO', '', dims, false);
                });
                arr(document.querySelectorAll('audio, audio source'), 30).forEach(function(au) {
                    var src = au.currentSrc || au.src || '';
                    if (!src) return;
                    pushMedia(src, 'AUDIO', '', '', false);
                });

                // 3. All links checker
                var links = [];
                var seenLink = {};
                arr(document.querySelectorAll('a[href]'), 300).forEach(function(a) {
                    var href = a.href || '';
                    if (!href || seenLink[href] || links.length >= 220) return;
                    seenLink[href] = 1;
                    var isExt = false;
                    try { isExt = !!(a.host && a.host !== location.host); } catch (_) {}
                    var rel = (a.getAttribute('rel') || '').toLowerCase();
                    var missingNoOpener = a.getAttribute('target') === '_blank' && isExt && rel.indexOf('noopener') === -1;
                    links.push({
                        text: (a.innerText || a.getAttribute('aria-label') || href).trim().replace(/\s+/g, ' ').slice(0, 90),
                        url: href,
                        isExternal: isExt,
                        isInsecure: /^http:\/\//i.test(href),
                        missingNoOpener: missingNoOpener
                    });
                });

                // 4. Full HTML source & hygiene checks
                var fullHtml = document.documentElement ? document.documentElement.outerHTML : '';
                var rawLen = fullHtml.length;
                var maxHtml = 200000;
                var truncated = rawLen > maxHtml;
                var htmlPreview = truncated ? fullHtml.slice(0, maxHtml) : fullHtml;

                var issues = [];
                function addIssue(sev, title, detail) { issues.push({ severity: sev, title: title, detail: detail }); }

                var brokenImgs = media.filter(function(m) { return m.isBroken; }).length;
                if (brokenImgs > 0) addIssue('WARN', brokenImgs + ' broken image(s)', 'Images failed to load or reported 0px natural width.');

                var httpDownloads = downloads.filter(function(d) { return d.isInsecure; }).length;
                if (httpDownloads > 0) addIssue('HIGH', httpDownloads + ' unencrypted HTTP download(s)', 'Files served over plain http:// can be tampered with in transit.');

                var apkCount = downloads.filter(function(d) { return d.kind === 'APK'; }).length;
                if (apkCount > 0) addIssue('INFO', apkCount + ' APK link(s) detected', 'Download and open in File Viewer to verify package, permissions & SHA-256.');

                var inlineScripts = document.querySelectorAll('script:not([src])').length;
                if (inlineScripts > 0) addIssue('INFO', inlineScripts + ' inline <script> block(s)', 'Review inline JavaScript in Reverse Engineer → JS Files.');

                var evalMatches = (fullHtml.match(/\beval\s*\(/g) || []).length;
                if (evalMatches > 0) addIssue('WARN', 'eval() usage detected (' + evalMatches + 'x)', 'Dynamic code evaluation increases XSS risk.');

                var docWriteMatches = (fullHtml.match(/document\.write\s*\(/g) || []).length;
                if (docWriteMatches > 0) addIssue('WARN', 'document.write() detected (' + docWriteMatches + 'x)', 'Legacy blocking DOM injection pattern.');

                var httpMixed = location.protocol === 'https:' ? media.filter(function(m) { return /^http:\/\//i.test(m.url); }).length : 0;
                if (httpMixed > 0) addIssue('WARN', httpMixed + ' mixed-content media URL(s)', 'HTTPS page references plain http:// media assets.');

                var insecurePwd = location.protocol === 'http:' && !!document.querySelector('input[type="password"]');
                if (insecurePwd) addIssue('HIGH', 'Password form on HTTP page', 'Credentials entered on plain http:// are not encrypted.');

                var tabnabbing = links.filter(function(l) { return l.missingNoOpener; }).length;
                if (tabnabbing > 0) addIssue('INFO', tabnabbing + ' external blank link(s) without rel="noopener"', 'Minor best-practice note for older browsers.');

                var hiddenIframes = arr(document.querySelectorAll('iframe'), 30).filter(function(f) {
                    var cs = window.getComputedStyle(f);
                    var r = f.getBoundingClientRect();
                    return cs.display === 'none' || cs.visibility === 'hidden' || r.width <= 2 || r.height <= 2;
                }).length;
                if (hiddenIframes > 0) addIssue('WARN', hiddenIframes + ' hidden/tiny <iframe> element(s)', 'Hidden frames are sometimes used for tracking or background embeds.');

                return JSON.stringify({
                    url: location.href,
                    title: document.title || '',
                    downloadItems: downloads,
                    mediaItems: media,
                    linkItems: links,
                    sourceIssues: issues,
                    htmlSource: htmlPreview,
                    htmlTruncated: truncated,
                    rawHtmlLength: rawLen
                });
            } catch (e) {
                return JSON.stringify({ error: e.message || 'Scan failed' });
            }
        })();
    """.trimIndent()

    fun parseScanReport(rawJsResult: String?): SiteScanReport? {
        val jsonText = PageExtractors.decodeJsString(rawJsResult)
        if (jsonText.isBlank()) return null
        return runCatching {
            val obj = JSONObject(jsonText)
            val downloads = buildList {
                val arr = obj.optJSONArray("downloadItems") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        DownloadLinkItem(
                            label = item.optString("label", "Download"),
                            url = item.optString("url"),
                            kind = item.optString("kind", "FILE"),
                            extension = item.optString("extension"),
                            isButton = item.optBoolean("isButton"),
                            isInsecure = item.optBoolean("isInsecure"),
                        ),
                    )
                }
            }
            val media = buildList {
                val arr = obj.optJSONArray("mediaItems") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        MediaCheckItem(
                            url = item.optString("url"),
                            mediaType = item.optString("mediaType", "IMAGE"),
                            alt = item.optString("alt"),
                            dimensions = item.optString("dimensions"),
                            isBroken = item.optBoolean("isBroken"),
                        ),
                    )
                }
            }
            val links = buildList {
                val arr = obj.optJSONArray("linkItems") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        LinkCheckItem(
                            text = item.optString("text"),
                            url = item.optString("url"),
                            isExternal = item.optBoolean("isExternal"),
                            isInsecure = item.optBoolean("isInsecure"),
                            missingNoOpener = item.optBoolean("missingNoOpener"),
                        ),
                    )
                }
            }
            val issues = buildList {
                val arr = obj.optJSONArray("sourceIssues") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        SourceIssueItem(
                            severity = item.optString("severity", "INFO"),
                            title = item.optString("title"),
                            detail = item.optString("detail"),
                        ),
                    )
                }
            }
            SiteScanReport(
                url = obj.optString("url"),
                title = obj.optString("title"),
                downloadItems = downloads,
                mediaItems = media,
                linkItems = links,
                sourceIssues = issues,
                htmlSource = obj.optString("htmlSource"),
                htmlTruncated = obj.optBoolean("htmlTruncated"),
                rawHtmlLength = obj.optInt("rawHtmlLength"),
            )
        }.getOrNull()
    }
}
