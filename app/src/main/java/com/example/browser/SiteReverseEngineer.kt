package com.example.browser

import com.example.model.CacheStorageInfo
import com.example.model.FormInfo
import com.example.model.IndexedDbInfo
import com.example.model.JsFileInfo
import com.example.model.JsFileInsights
import com.example.model.KeyValueInfo
import com.example.model.NavigationTimingInfo
import com.example.model.ObjectStoreInfo
import com.example.model.ServiceWorkerInfo
import com.example.model.SiteBlueprint
import org.json.JSONArray
import org.json.JSONObject

object SiteReverseEngineer {

    val ANALYZE_SITE_JS = """
        (function() {
            var sent = false;
            function sendResult(obj) {
                if (sent) return;
                sent = true;
                var json = JSON.stringify(obj, null, 2);
                window.__bloodBlueprintJson = json;
                try {
                    if (window.BloodEditorBridge && window.BloodEditorBridge.onSiteBlueprint) {
                        window.BloodEditorBridge.onSiteBlueprint(json);
                    }
                } catch (_) {}
            }

            try {
                function arr(nodeList, limit) {
                    return Array.prototype.slice.call(nodeList || [], 0, limit || 100);
                }
                function pushUnique(list, val, max) {
                    if (val && list.length < max && list.indexOf(val) === -1) list.push(val);
                }

                // 1. Tech stack fingerprinting
                var tech = [];
                function addTech(name) { if (tech.indexOf(name) === -1) tech.push(name); }
                var html = document.documentElement ? document.documentElement.outerHTML : '';
                var generator = '';
                var genMeta = document.querySelector('meta[name="generator"]');
                if (genMeta) generator = (genMeta.getAttribute('content') || '').toLowerCase();
                var scriptEls = arr(document.querySelectorAll('script'), 120);
                var scriptSrcs = scriptEls.filter(function(s) { return s.src; }).map(function(s) { return s.src || ''; });
                var allSrcText = scriptSrcs.join(' ').toLowerCase();
                var cssHrefs = arr(document.querySelectorAll('link[rel="stylesheet"]'), 80).map(function(l) { return l.href || ''; });
                var allCssText = cssHrefs.join(' ').toLowerCase();

                if (window.__NEXT_DATA__ || document.getElementById('__next') || allSrcText.indexOf('/_next/') !== -1) addTech('Next.js');
                if (window.React || document.querySelector('[data-reactroot],[data-reactid]') || allSrcText.indexOf('react') !== -1) addTech('React');
                if (window.__NUXT__ || document.getElementById('__nuxt')) addTech('Nuxt');
                if (window.Vue || document.querySelector('[data-v-app]') || allSrcText.indexOf('vue') !== -1) addTech('Vue.js');
                if (window.ng || document.querySelector('[ng-version]') || allSrcText.indexOf('angular') !== -1) addTech('Angular');
                if (document.querySelector('[class*="svelte-"]') || allSrcText.indexOf('svelte') !== -1) addTech('Svelte');
                if (generator.indexOf('astro') !== -1 || allSrcText.indexOf('_astro') !== -1) addTech('Astro');
                if (window.jQuery || (window.$ && window.$.fn && window.$.fn.jquery) || allSrcText.indexOf('jquery') !== -1) addTech('jQuery');
                if (allCssText.indexOf('tailwind') !== -1 || (html.indexOf('sm:') !== -1 && html.indexOf('flex') !== -1 && html.indexOf('px-') !== -1)) addTech('Tailwind CSS');
                if (allCssText.indexOf('bootstrap') !== -1 || document.querySelector('.container-fluid, .col-md-6')) addTech('Bootstrap');
                if (generator.indexOf('wordpress') !== -1 || allSrcText.indexOf('wp-content') !== -1) addTech('WordPress');
                if (window.Shopify || allSrcText.indexOf('cdn.shopify.com') !== -1) addTech('Shopify');
                if (generator.indexOf('webflow') !== -1 || html.indexOf('data-wf-site') !== -1) addTech('Webflow');
                if (generator.indexOf('wix') !== -1) addTech('Wix');
                if (generator.indexOf('squarespace') !== -1) addTech('Squarespace');
                if (window.firebase || allSrcText.indexOf('firebase') !== -1) addTech('Firebase');
                if (window.supabase || allSrcText.indexOf('supabase') !== -1) addTech('Supabase');
                if (window.Stripe || allSrcText.indexOf('js.stripe.com') !== -1) addTech('Stripe');
                if (window.dataLayer || allSrcText.indexOf('googletagmanager.com') !== -1) addTech('Google Tag Manager');
                if (window.gtag || allSrcText.indexOf('google-analytics.com') !== -1) addTech('Google Analytics');
                if (allSrcText.indexOf('cloudflare') !== -1 || document.querySelector('script[src*="cloudflareinsights"]')) addTech('Cloudflare');
                if (window.webpackChunk || html.indexOf('__webpack') !== -1) addTech('Webpack');
                if (allSrcText.indexOf('/@vite/') !== -1 || document.querySelector('script[type="module"][src*="/assets/index-"]')) addTech('Vite');
                if (document.querySelector('script[type="application/ld+json"]')) addTech('JSON-LD Schema');
                if (document.querySelector('link[rel="manifest"]')) addTech('PWA Manifest');

                // 2. Color palette & fonts
                function toHex(rgb) {
                    if (!rgb) return '';
                    var m = rgb.match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([\d.]+))?\)/i);
                    if (!m) return '';
                    if (m[4] !== undefined && parseFloat(m[4]) === 0) return '';
                    function h(n) { return ('0' + parseInt(n, 10).toString(16)).slice(-2); }
                    return ('#' + h(m[1]) + h(m[2]) + h(m[3])).toUpperCase();
                }
                var colorCounts = {};
                var fontSet = {};
                var sampled = arr(document.querySelectorAll('body, header, nav, main, h1, h2, h3, p, a, button, div, section, footer'), 180);
                sampled.forEach(function(el) {
                    var cs = window.getComputedStyle(el);
                    if (!cs) return;
                    var fg = toHex(cs.color);
                    var bg = toHex(cs.backgroundColor);
                    if (fg) colorCounts[fg] = (colorCounts[fg] || 0) + 1;
                    if (bg) colorCounts[bg] = (colorCounts[bg] || 0) + 2;
                    var ff = (cs.fontFamily || '').split(',')[0].replace(/['"]/g, '').trim();
                    if (ff) fontSet[ff] = 1;
                });
                var colors = Object.keys(colorCounts).sort(function(a, b) { return colorCounts[b] - colorCounts[a]; }).slice(0, 14);
                var fonts = Object.keys(fontSet).slice(0, 12);

                // 3. DOM structure & depth
                var allEls = document.getElementsByTagName('*');
                var maxDepth = 0, shadowCount = 0, customCount = 0;
                var step = Math.max(1, Math.floor(allEls.length / 250));
                for (var i = 0; i < allEls.length; i++) {
                    var node = allEls[i];
                    if (node.shadowRoot) shadowCount++;
                    if (node.tagName && node.tagName.indexOf('-') !== -1) customCount++;
                    if (i % step === 0) {
                        var d = 0, cur = node;
                        while (cur && cur.parentElement && d < 60) { d++; cur = cur.parentElement; }
                        if (d > maxDepth) maxDepth = d;
                    }
                }

                var landmarkTags = ['header', 'nav', 'main', 'section', 'article', 'aside', 'footer'];
                var landmarks = landmarkTags.map(function(t) {
                    return { key: '<' + t + '>', value: String(document.querySelectorAll(t).length) };
                });

                var headings = arr(document.querySelectorAll('h1,h2,h3,h4'), 40).map(function(h) {
                    var txt = (h.innerText || h.textContent || '').trim().replace(/\s+/g, ' ').slice(0, 90);
                    return h.tagName + ': ' + txt;
                }).filter(function(s) { return s.length > 4; });

                // 4. Performance resources, resource sizes & navigation timing
                var apiEndpoints = [];
                var fontFiles = [];
                var mediaUrls = [];
                var resourceSizes = {};
                var webSocketHints = [];
                var navTiming = {
                    protocol: '', ttfbMs: 0, domInteractiveMs: 0,
                    domContentLoadedMs: 0, loadCompleteMs: 0,
                    redirectCount: 0, transferBytes: 0, decodedBytes: 0
                };
                if (window.performance && performance.getEntriesByType) {
                    var navEntries = performance.getEntriesByType('navigation') || [];
                    if (navEntries.length > 0) {
                        var n = navEntries[0];
                        navTiming.protocol = n.nextHopProtocol || '';
                        navTiming.ttfbMs = Math.max(0, Math.round((n.responseStart || 0) - (n.requestStart || 0)));
                        navTiming.domInteractiveMs = Math.max(0, Math.round(n.domInteractive || 0));
                        navTiming.domContentLoadedMs = Math.max(0, Math.round(n.domContentLoadedEventEnd || 0));
                        navTiming.loadCompleteMs = Math.max(0, Math.round(n.loadEventEnd || 0));
                        navTiming.redirectCount = n.redirectCount || 0;
                        navTiming.transferBytes = Math.round(n.transferSize || 0);
                        navTiming.decodedBytes = Math.round(n.decodedBodySize || 0);
                    }
                    var entries = performance.getEntriesByType('resource') || [];
                    entries.forEach(function(e) {
                        var name = e.name || '';
                        var init = (e.initiatorType || '').toLowerCase();
                        if (name) {
                            resourceSizes[name] = Math.round(e.encodedBodySize || e.transferSize || e.decodedBodySize || 0);
                        }
                        if (/^wss?:\/\//i.test(name)) {
                            pushUnique(webSocketHints, name, 20);
                        } else if (init === 'fetch' || init === 'xmlhttprequest' || /\/api\/|graphql|rest\/v1|\.json(\?|$)/i.test(name)) {
                            pushUnique(apiEndpoints, name, 50);
                        } else if (/\.(woff2?|ttf|otf)(\?|$)/i.test(name)) {
                            pushUnique(fontFiles, name, 20);
                        } else if (init === 'video' || init === 'audio' || /\.(mp4|webm|m3u8|mp3|ogg)(\?|$)/i.test(name)) {
                            pushUnique(mediaUrls, name, 25);
                        }
                    });
                }
                arr(document.querySelectorAll('video[src], video source[src], audio[src]'), 20).forEach(function(m) {
                    pushUnique(mediaUrls, m.currentSrc || m.src || '', 25);
                });

                // 5. JavaScript files (external + inline source preview) & workflow/backend hints
                var jsFiles = [];
                var backendHints = [];
                function addHint(h) { pushUnique(backendHints, h, 30); }
                var inlineIdx = 0;
                scriptEls.forEach(function(s) {
                    var src = s.src || '';
                    var type = (s.getAttribute('type') || 'classic').toLowerCase();
                    if (src) {
                        var fileName = src.split('?')[0].split('/').pop() || src;
                        if (fileName.length > 48) fileName = fileName.slice(0, 45) + '...';
                        jsFiles.push({
                            name: fileName,
                            url: src,
                            isInline: false,
                            scriptType: type,
                            isAsync: !!s.async,
                            isDefer: !!s.defer,
                            sizeBytes: resourceSizes[src] || 0,
                            preview: src.slice(0, 120),
                            inlineContent: ''
                        });
                    } else {
                        var txt = (s.textContent || '').trim();
                        if (txt.length > 0 && inlineIdx < 25) {
                            inlineIdx++;
                            var snippet = txt.replace(/\s+/g, ' ').slice(0, 110);
                            jsFiles.push({
                                name: 'inline-script-' + inlineIdx + (type === 'application/ld+json' ? '.json' : '.js'),
                                url: '',
                                isInline: true,
                                scriptType: type,
                                isAsync: false,
                                isDefer: false,
                                sizeBytes: txt.length,
                                preview: snippet,
                                inlineContent: txt.slice(0, 40000)
                            });
                            if (/wss?:\/\/[^\s"'`]+/i.test(txt)) {
                                var wsMatches = txt.match(/wss?:\/\/[^\s"'`)]+/ig) || [];
                                wsMatches.slice(0, 8).forEach(function(w) { pushUnique(webSocketHints, w, 20); });
                            }
                            if (/firebase/i.test(txt)) addHint('Firebase SDK / Firestore');
                            if (/supabase/i.test(txt)) addHint('Supabase (Postgres API)');
                            if (/graphql/i.test(txt)) addHint('GraphQL API');
                            if (/indexeddb/i.test(txt)) addHint('IndexedDB Client DB');
                            if (/localstorage/i.test(txt)) addHint('localStorage Persistence');
                            if (/fetch\s*\(|xmlhttprequest|axios/i.test(txt)) addHint('AJAX / Fetch Data Layer');
                            if (/serviceworker/i.test(txt)) addHint('Service Worker Lifecycle');
                            if (/oauth|bearer|jwt/i.test(txt)) addHint('OAuth / JWT Auth Flow');
                            if (/stripe|razorpay|paypal/i.test(txt)) addHint('Payment Gateway');
                            if (/socket\.io|new websocket/i.test(txt)) addHint('Realtime WebSocket');
                            var inlineApis = txt.match(/["'](\/api\/[a-zA-Z0-9_\/-]+)["']/g) || [];
                            inlineApis.slice(0, 15).forEach(function(m) {
                                pushUnique(apiEndpoints, location.origin + m.slice(1, -1), 50);
                            });
                        }
                    }
                });

                // 6. Links & internal SPA route discovery
                var anchors = arr(document.querySelectorAll('a[href]'), 500);
                var extLinks = 0;
                var routePaths = [];
                anchors.forEach(function(a) {
                    try {
                        if (a.host && a.host !== location.host) {
                            extLinks++;
                        } else if (a.pathname) {
                            var route = a.pathname + (a.hash && a.hash.indexOf('#/') === 0 ? a.hash : '');
                            pushUnique(routePaths, route, 40);
                        }
                    } catch (_) {}
                });

                // 7. Interactive workflow event summary
                var eventSummary = [
                    { key: 'Buttons', value: String(document.querySelectorAll('button, [role="button"], input[type="submit"]').length) },
                    { key: 'Inputs', value: String(document.querySelectorAll('input, textarea, select').length) },
                    { key: 'Inline Handlers', value: String(document.querySelectorAll('[onclick],[onchange],[onsubmit],[oninput]').length) },
                    { key: 'Modals/Dialogs', value: String(document.querySelectorAll('dialog, [role="dialog"]').length) },
                    { key: 'Data-Test/State', value: String(document.querySelectorAll('[data-state],[data-testid],[data-action]').length) },
                    { key: 'Forms', value: String(document.querySelectorAll('form').length) }
                ];

                // 8. Storage & Cookies
                function dumpStorage(store) {
                    var out = [];
                    if (!store) return out;
                    try {
                        for (var k = 0; k < store.length && out.length < 40; k++) {
                            var key = store.key(k);
                            var val = (store.getItem(key) || '').toString().slice(0, 160);
                            out.push({ key: key, value: val });
                        }
                    } catch (_) {}
                    return out;
                }
                var cookies = [];
                try {
                    if (document.cookie) {
                        document.cookie.split(';').forEach(function(pair) {
                            var idx = pair.indexOf('=');
                            if (idx > 0 && cookies.length < 40) {
                                cookies.push({
                                    key: pair.slice(0, idx).trim(),
                                    value: pair.slice(idx + 1).trim().slice(0, 140)
                                });
                            }
                        });
                    }
                } catch (_) {}

                // 9. Meta tags & Forms
                var metaTags = arr(document.querySelectorAll('meta[name], meta[property]'), 40).map(function(m) {
                    var k = m.getAttribute('name') || m.getAttribute('property') || '';
                    var v = (m.getAttribute('content') || '').slice(0, 160);
                    return { key: k, value: v };
                }).filter(function(x) { return x.key; });

                var forms = arr(document.querySelectorAll('form'), 25).map(function(f) {
                    return {
                        action: f.getAttribute('action') || '(self)',
                        method: (f.getAttribute('method') || 'GET').toUpperCase(),
                        inputCount: f.querySelectorAll('input,textarea,select').length,
                        hasPassword: !!f.querySelector('input[type="password"]')
                    };
                });

                var result = {
                    url: location.href,
                    title: document.title || '',
                    origin: location.origin || '',
                    doctype: document.doctype ? document.doctype.name : 'none',
                    lang: document.documentElement.lang || '',
                    charset: document.characterSet || 'UTF-8',
                    techStack: tech,
                    colors: colors,
                    fonts: fonts,
                    domNodes: allEls.length,
                    maxDepth: maxDepth,
                    htmlBytes: html.length,
                    inlineScripts: document.querySelectorAll('script:not([src])').length,
                    externalScripts: scriptSrcs.length,
                    stylesheetsCount: cssHrefs.length,
                    iframeCount: document.querySelectorAll('iframe').length,
                    svgCount: document.querySelectorAll('svg').length,
                    canvasCount: document.querySelectorAll('canvas').length,
                    shadowRootCount: shadowCount,
                    customElementsCount: customCount,
                    imageCount: document.querySelectorAll('img').length,
                    linkCount: anchors.length,
                    externalLinkCount: extLinks,
                    landmarks: landmarks,
                    headings: headings,
                    apiEndpoints: apiEndpoints,
                    scripts: scriptSrcs.slice(0, 60),
                    stylesheets: cssHrefs.slice(0, 40),
                    fontFiles: fontFiles,
                    mediaUrls: mediaUrls,
                    localStorageKeys: dumpStorage(window.localStorage),
                    sessionStorageKeys: dumpStorage(window.sessionStorage),
                    cookies: cookies,
                    webSqlSupported: typeof window.openDatabase === 'function',
                    metaTags: metaTags,
                    forms: forms,
                    indexedDbs: [],
                    cacheStorages: [],
                    serviceWorkers: [],
                    navigationTiming: navTiming,
                    jsFiles: jsFiles,
                    routePaths: routePaths,
                    backendHints: backendHints,
                    webSocketHints: webSocketHints,
                    eventSummary: eventSummary
                };

                // Safety fallback timer so async browser APIs never hang the UI
                var timer = setTimeout(function() { sendResult(result); }, 2500);

                // Async 1: IndexedDB databases + object stores + record counts + sample rows
                var idbPromise = Promise.resolve();
                if (window.indexedDB && typeof indexedDB.databases === 'function') {
                    idbPromise = indexedDB.databases().then(function(dbs) {
                        var tasks = (dbs || []).slice(0, 12).map(function(meta) {
                            return new Promise(function(resolve) {
                                if (!meta || !meta.name) { resolve(); return; }
                                var entry = { name: meta.name, version: meta.version || 0, stores: [], error: '' };
                                try {
                                    var req = indexedDB.open(meta.name);
                                    req.onerror = function() { entry.error = 'Access blocked'; result.indexedDbs.push(entry); resolve(); };
                                    req.onsuccess = function(ev) {
                                        try {
                                            var db = ev.target.result;
                                            var storeNames = Array.prototype.slice.call(db.objectStoreNames || [], 0, 20);
                                            if (storeNames.length === 0) {
                                                db.close();
                                                result.indexedDbs.push(entry);
                                                resolve();
                                                return;
                                            }
                                            var tx = db.transaction(storeNames, 'readonly');
                                            var remaining = storeNames.length;
                                            function doneOne() {
                                                remaining--;
                                                if (remaining <= 0) {
                                                    try { db.close(); } catch (_) {}
                                                    result.indexedDbs.push(entry);
                                                    resolve();
                                                }
                                            }
                                            storeNames.forEach(function(sn) {
                                                try {
                                                    var st = tx.objectStore(sn);
                                                    var sInfo = {
                                                        name: sn,
                                                        keyPath: st.keyPath ? String(st.keyPath) : '',
                                                        autoIncrement: !!st.autoIncrement,
                                                        recordCount: 0,
                                                        indexes: Array.prototype.slice.call(st.indexNames || [], 0, 10),
                                                        sampleRecords: []
                                                    };
                                                    entry.stores.push(sInfo);
                                                    var cReq = st.count();
                                                    cReq.onsuccess = function() { sInfo.recordCount = cReq.result || 0; };
                                                    var gReq = st.getAll(null, 5);
                                                    gReq.onsuccess = function() {
                                                        var rows = gReq.result || [];
                                                        sInfo.sampleRecords = rows.map(function(r) {
                                                            try { return JSON.stringify(r).slice(0, 220); } catch (_) { return String(r).slice(0, 120); }
                                                        });
                                                        doneOne();
                                                    };
                                                    gReq.onerror = function() { doneOne(); };
                                                } catch (_) { doneOne(); }
                                            });
                                        } catch (e) {
                                            entry.error = e.message || 'Read error';
                                            result.indexedDbs.push(entry);
                                            resolve();
                                        }
                                    };
                                } catch (e) {
                                    entry.error = e.message || 'Open failed';
                                    result.indexedDbs.push(entry);
                                    resolve();
                                }
                            });
                        });
                        return Promise.all(tasks);
                    }).catch(function() {});
                }

                // Async 2: Cache Storage
                var cachePromise = Promise.resolve();
                if (window.caches && typeof caches.keys === 'function') {
                    cachePromise = caches.keys().then(function(keys) {
                        var tasks = (keys || []).slice(0, 15).map(function(k) {
                            return caches.open(k).then(function(cache) {
                                return cache.keys().then(function(reqs) {
                                    result.cacheStorages.push({
                                        name: k,
                                        entryCount: reqs.length,
                                        sampleUrls: reqs.slice(0, 12).map(function(r) { return r.url || ''; })
                                    });
                                });
                            }).catch(function() {});
                        });
                        return Promise.all(tasks);
                    }).catch(function() {});
                }

                // Async 3: Service Workers
                var swPromise = Promise.resolve();
                if (navigator.serviceWorker && typeof navigator.serviceWorker.getRegistrations === 'function') {
                    swPromise = navigator.serviceWorker.getRegistrations().then(function(regs) {
                        (regs || []).slice(0, 10).forEach(function(r) {
                            var worker = r.active || r.waiting || r.installing;
                            result.serviceWorkers.push({
                                scope: r.scope || '',
                                scriptUrl: worker ? (worker.scriptURL || '') : '',
                                state: worker ? (worker.state || 'unknown') : 'none'
                            });
                        });
                    }).catch(function() {});
                }

                Promise.all([idbPromise, cachePromise, swPromise]).then(function() {
                    clearTimeout(timer);
                    sendResult(result);
                }).catch(function() {
                    clearTimeout(timer);
                    sendResult(result);
                });
            } catch (e) {
                sendResult({ error: e.message || 'Analysis failed' });
            }
        })();
    """.trimIndent()

    fun parseBlueprint(rawJsResult: String?): SiteBlueprint? {
        val jsonText = PageExtractors.decodeJsString(rawJsResult)
        return parseBlueprintJson(jsonText)
    }

    fun parseBlueprintJson(jsonText: String): SiteBlueprint? {
        if (jsonText.isBlank()) return null
        return runCatching {
            val obj = JSONObject(jsonText)
            fun strList(target: JSONObject, key: String): List<String> {
                val arr = target.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            }
            fun kvList(key: String): List<KeyValueInfo> {
                val arr = obj.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    KeyValueInfo(item.optString("key"), item.optString("value"))
                }
            }
            fun formList(): List<FormInfo> {
                val arr: JSONArray = obj.optJSONArray("forms") ?: return emptyList()
                return (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    FormInfo(
                        action = item.optString("action"),
                        method = item.optString("method", "GET"),
                        inputCount = item.optInt("inputCount"),
                        hasPassword = item.optBoolean("hasPassword"),
                    )
                }
            }
            fun indexedDbList(): List<IndexedDbInfo> {
                val arr = obj.optJSONArray("indexedDbs") ?: return emptyList()
                return (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val storesArr = item.optJSONArray("stores")
                    val stores = if (storesArr != null) {
                        (0 until storesArr.length()).mapNotNull { sIdx ->
                            val sObj = storesArr.optJSONObject(sIdx) ?: return@mapNotNull null
                            ObjectStoreInfo(
                                name = sObj.optString("name"),
                                keyPath = sObj.optString("keyPath"),
                                autoIncrement = sObj.optBoolean("autoIncrement"),
                                recordCount = sObj.optInt("recordCount"),
                                indexes = strList(sObj, "indexes"),
                                sampleRecords = strList(sObj, "sampleRecords"),
                            )
                        }
                    } else {
                        emptyList()
                    }
                    IndexedDbInfo(
                        name = item.optString("name"),
                        version = item.optLong("version"),
                        stores = stores,
                        error = item.optString("error"),
                    )
                }
            }
            fun cacheList(): List<CacheStorageInfo> {
                val arr = obj.optJSONArray("cacheStorages") ?: return emptyList()
                return (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    CacheStorageInfo(
                        name = item.optString("name"),
                        entryCount = item.optInt("entryCount"),
                        sampleUrls = strList(item, "sampleUrls"),
                    )
                }
            }
            fun swList(): List<ServiceWorkerInfo> {
                val arr = obj.optJSONArray("serviceWorkers") ?: return emptyList()
                return (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    ServiceWorkerInfo(
                        scope = item.optString("scope"),
                        scriptUrl = item.optString("scriptUrl"),
                        state = item.optString("state"),
                    )
                }
            }
            fun navTiming(): NavigationTimingInfo {
                val n = obj.optJSONObject("navigationTiming") ?: return NavigationTimingInfo()
                return NavigationTimingInfo(
                    protocol = n.optString("protocol"),
                    ttfbMs = n.optLong("ttfbMs"),
                    domInteractiveMs = n.optLong("domInteractiveMs"),
                    domContentLoadedMs = n.optLong("domContentLoadedMs"),
                    loadCompleteMs = n.optLong("loadCompleteMs"),
                    redirectCount = n.optInt("redirectCount"),
                    transferBytes = n.optLong("transferBytes"),
                    decodedBytes = n.optLong("decodedBytes"),
                )
            }
            fun jsFileList(): List<JsFileInfo> {
                val arr = obj.optJSONArray("jsFiles") ?: return emptyList()
                return (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    JsFileInfo(
                        name = item.optString("name", "script.js"),
                        url = item.optString("url"),
                        isInline = item.optBoolean("isInline"),
                        scriptType = item.optString("scriptType", "classic"),
                        isAsync = item.optBoolean("isAsync"),
                        isDefer = item.optBoolean("isDefer"),
                        sizeBytes = item.optLong("sizeBytes"),
                        preview = item.optString("preview"),
                        inlineContent = item.optString("inlineContent"),
                    )
                }
            }

            SiteBlueprint(
                url = obj.optString("url"),
                title = obj.optString("title"),
                origin = obj.optString("origin"),
                doctype = obj.optString("doctype"),
                lang = obj.optString("lang"),
                charset = obj.optString("charset"),
                techStack = strList(obj, "techStack"),
                colors = strList(obj, "colors"),
                fonts = strList(obj, "fonts"),
                domNodes = obj.optInt("domNodes"),
                maxDepth = obj.optInt("maxDepth"),
                htmlBytes = obj.optInt("htmlBytes"),
                inlineScripts = obj.optInt("inlineScripts"),
                externalScripts = obj.optInt("externalScripts"),
                stylesheetsCount = obj.optInt("stylesheetsCount"),
                iframeCount = obj.optInt("iframeCount"),
                svgCount = obj.optInt("svgCount"),
                canvasCount = obj.optInt("canvasCount"),
                shadowRootCount = obj.optInt("shadowRootCount"),
                customElementsCount = obj.optInt("customElementsCount"),
                imageCount = obj.optInt("imageCount"),
                linkCount = obj.optInt("linkCount"),
                externalLinkCount = obj.optInt("externalLinkCount"),
                landmarks = kvList("landmarks"),
                headings = strList(obj, "headings"),
                apiEndpoints = strList(obj, "apiEndpoints"),
                scripts = strList(obj, "scripts"),
                stylesheets = strList(obj, "stylesheets"),
                fontFiles = strList(obj, "fontFiles"),
                mediaUrls = strList(obj, "mediaUrls"),
                localStorageKeys = kvList("localStorageKeys"),
                sessionStorageKeys = kvList("sessionStorageKeys"),
                metaTags = kvList("metaTags"),
                forms = formList(),
                indexedDbs = indexedDbList(),
                cacheStorages = cacheList(),
                cookies = kvList("cookies"),
                webSqlSupported = obj.optBoolean("webSqlSupported"),
                serviceWorkers = swList(),
                navigationTiming = navTiming(),
                jsFiles = jsFileList(),
                routePaths = strList(obj, "routePaths"),
                backendHints = strList(obj, "backendHints"),
                webSocketHints = strList(obj, "webSocketHints"),
                eventSummary = kvList("eventSummary"),
                rawJson = jsonText,
            )
        }.getOrNull()
    }

    private val urlRegex = Regex("""https?://[^\s"'`<>()\\]{4,180}""")
    private val apiPathRegex = Regex("""["'](/api/[a-zA-Z0-9_./\-?=&]{1,120})["']""")
    private val wsRegex = Regex("""wss?://[^\s"'`<>()\\]{4,180}""")
    private val symbolRegex = Regex("""\b(?:function|class)\s+([A-Za-z_$][A-Za-z0-9_$]{1,40})\b|\b(?:const|let|var)\s+([A-Za-z_$][A-Za-z0-9_$]{1,40})\s*=\s*(?:async\s+)?(?:\([^)]*\)\s*=>|function\b)""")

    fun extractJsInsights(source: String): JsFileInsights {
        if (source.isBlank()) return JsFileInsights()
        val scanTarget = if (source.length > 180_000) source.substring(0, 180_000) else source

        val endpoints = linkedSetOf<String>()
        urlRegex.findAll(scanTarget).forEach { match ->
            if (endpoints.size < 60) endpoints.add(match.value)
        }
        apiPathRegex.findAll(scanTarget).forEach { match ->
            if (endpoints.size < 80) endpoints.add(match.groupValues[1])
        }

        val webSockets = linkedSetOf<String>()
        wsRegex.findAll(scanTarget).forEach { match ->
            if (webSockets.size < 25) webSockets.add(match.value)
        }

        val symbols = linkedSetOf<String>()
        symbolRegex.findAll(scanTarget).forEach { match ->
            val name = match.groupValues[1].ifBlank { match.groupValues[2] }
            if (name.length >= 2 && symbols.size < 80) symbols.add(name)
        }

        val storageRefs = buildList {
            if (scanTarget.contains("localStorage", ignoreCase = false)) add("localStorage")
            if (scanTarget.contains("sessionStorage", ignoreCase = false)) add("sessionStorage")
            if (scanTarget.contains("indexedDB", ignoreCase = true)) add("IndexedDB")
            if (scanTarget.contains("document.cookie", ignoreCase = false)) add("document.cookie")
            if (scanTarget.contains("caches.", ignoreCase = false)) add("CacheStorage")
            if (scanTarget.contains("openDatabase", ignoreCase = false)) add("WebSQL")
            if (scanTarget.contains("fetch(", ignoreCase = false)) add("fetch()")
            if (scanTarget.contains("XMLHttpRequest", ignoreCase = false)) add("XMLHttpRequest")
            if (scanTarget.contains("sendBeacon", ignoreCase = false)) add("navigator.sendBeacon")
        }

        val backendHints = buildList {
            val lower = scanTarget.lowercase()
            if ("firebase" in lower || "firestore" in lower) add("Firebase / Firestore")
            if ("supabase" in lower) add("Supabase")
            if ("graphql" in lower || "apollo" in lower) add("GraphQL")
            if ("axios" in lower) add("Axios HTTP Client")
            if ("socket.io" in lower || "new websocket" in lower) add("WebSocket Realtime")
            if ("stripe" in lower) add("Stripe Payments")
            if ("auth0" in lower || "oauth" in lower || "jsonwebtoken" in lower) add("OAuth / JWT Auth")
            if ("sentry" in lower) add("Sentry Monitoring")
            if ("serviceworker" in lower) add("Service Worker")
            if ("redux" in lower || "zustand" in lower || "mobx" in lower) add("Client State Store")
        }

        return JsFileInsights(
            endpoints = endpoints.toList(),
            webSockets = webSockets.toList(),
            symbols = symbols.toList(),
            storageRefs = storageRefs,
            backendHints = backendHints,
        )
    }

    fun prettifyJs(source: String, maxChars: Int = 120_000): String {
        val input = if (source.length > maxChars) source.substring(0, maxChars) else source
        val sb = StringBuilder(input.length + input.length / 6)
        var indent = 0
        var inSingle = false
        var inDouble = false
        var inTemplate = false
        var escaped = false

        fun appendIndent() {
            repeat(indent.coerceIn(0, 12)) { sb.append("  ") }
        }

        for (i in input.indices) {
            val ch = input[i]
            if (escaped) {
                sb.append(ch)
                escaped = false
                continue
            }
            if (ch == '\\' && (inSingle || inDouble || inTemplate)) {
                sb.append(ch)
                escaped = true
                continue
            }
            when {
                ch == '\'' && !inDouble && !inTemplate -> {
                    inSingle = !inSingle
                    sb.append(ch)
                }
                ch == '"' && !inSingle && !inTemplate -> {
                    inDouble = !inDouble
                    sb.append(ch)
                }
                ch == '`' && !inSingle && !inDouble -> {
                    inTemplate = !inTemplate
                    sb.append(ch)
                }
                inSingle || inDouble || inTemplate -> sb.append(ch)
                ch == '{' -> {
                    sb.append(" {\n")
                    indent++
                    appendIndent()
                }
                ch == '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n')
                    appendIndent()
                    sb.append('}')
                }
                ch == ';' -> {
                    sb.append(";\n")
                    appendIndent()
                }
                ch == '\n' -> {
                    sb.append('\n')
                    appendIndent()
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\n[ \t]*\n[ \t]*\n+"), "\n\n")
    }

    fun toMarkdownReport(bp: SiteBlueprint): String = buildString {
        appendLine("# Site Blueprint: ${bp.title.ifBlank { bp.url }}")
        appendLine()
        appendLine("> URL: ${bp.url}")
        appendLine("> Origin: ${bp.origin} | Charset: ${bp.charset} | Lang: ${bp.lang.ifBlank { "n/a" }}")
        appendLine()
        if (bp.techStack.isNotEmpty()) {
            appendLine("## Tech Stack")
            appendLine(bp.techStack.joinToString(", "))
            appendLine()
        }
        appendLine("## DOM & Architecture")
        appendLine("- DOM Nodes: ${bp.domNodes} (max depth ${bp.maxDepth})")
        appendLine("- HTML Size: ${PageExtractors.formatBytes(bp.htmlBytes)}")
        appendLine("- Scripts: ${bp.externalScripts} external, ${bp.inlineScripts} inline")
        appendLine("- Stylesheets: ${bp.stylesheetsCount} | Images: ${bp.imageCount} | SVGs: ${bp.svgCount} | Iframes: ${bp.iframeCount}")
        appendLine("- Links: ${bp.linkCount} total (${bp.externalLinkCount} external)")
        appendLine()
        if (bp.indexedDbs.isNotEmpty() || bp.cacheStorages.isNotEmpty() || bp.localStorageKeys.isNotEmpty()) {
            appendLine("## Client Databases & Storage")
            bp.indexedDbs.forEach { db ->
                appendLine("- IndexedDB `${db.name}` (v${db.version}): ${db.stores.size} store(s)")
            }
            bp.cacheStorages.forEach { c ->
                appendLine("- Cache `${c.name}`: ${c.entryCount} cached item(s)")
            }
            appendLine("- localStorage: ${bp.localStorageKeys.size} key(s) | sessionStorage: ${bp.sessionStorageKeys.size} key(s) | Cookies: ${bp.cookies.size}")
            appendLine()
        }
        if (bp.backendHints.isNotEmpty() || bp.serviceWorkers.isNotEmpty()) {
            appendLine("## Workflow & Backend Hints")
            if (bp.backendHints.isNotEmpty()) appendLine("- Signals: ${bp.backendHints.joinToString(", ")}")
            bp.serviceWorkers.forEach { sw -> appendLine("- ServiceWorker (${sw.state}): ${sw.scriptUrl}") }
            appendLine()
        }
        if (bp.colors.isNotEmpty()) {
            appendLine("## Color Palette")
            appendLine(bp.colors.joinToString(", "))
            appendLine()
        }
        if (bp.fonts.isNotEmpty()) {
            appendLine("## Fonts")
            appendLine(bp.fonts.joinToString(", "))
            appendLine()
        }
        if (bp.apiEndpoints.isNotEmpty()) {
            appendLine("## API & Data Endpoints")
            bp.apiEndpoints.forEach { appendLine("- $it") }
            appendLine()
        }
        if (bp.scripts.isNotEmpty()) {
            appendLine("## External Scripts")
            bp.scripts.forEach { appendLine("- $it") }
            appendLine()
        }
        if (bp.headings.isNotEmpty()) {
            appendLine("## Heading Outline")
            bp.headings.forEach { appendLine("- $it") }
        }
    }
}
