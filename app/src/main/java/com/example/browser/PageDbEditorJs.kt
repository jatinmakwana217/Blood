package com.example.browser

import org.json.JSONArray
import org.json.JSONObject

/**
 * Client-side JavaScript helpers for live editing of browser-accessible storage and databases
 * (localStorage, sessionStorage, JS-readable cookies, IndexedDB, and CacheStorage) on the
 * currently loaded webpage. Private server-side databases cannot be accessed from a browser.
 */
object PageDbEditorJs {

    internal fun quoteJs(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    fun setLocalStorageJs(key: String, value: String): String =
        "(function(){try{window.localStorage.setItem(${quoteJs(key)},${quoteJs(value)});return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun deleteLocalStorageJs(key: String): String =
        "(function(){try{window.localStorage.removeItem(${quoteJs(key)});return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun clearLocalStorageJs(): String =
        "(function(){try{window.localStorage.clear();return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun setSessionStorageJs(key: String, value: String): String =
        "(function(){try{window.sessionStorage.setItem(${quoteJs(key)},${quoteJs(value)});return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun deleteSessionStorageJs(key: String): String =
        "(function(){try{window.sessionStorage.removeItem(${quoteJs(key)});return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun clearSessionStorageJs(): String =
        "(function(){try{window.sessionStorage.clear();return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun setCookieJs(key: String, value: String): String =
        "(function(){try{document.cookie=${quoteJs(key)}+'='+${quoteJs(value)}+';path=/;SameSite=Lax';return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun deleteCookieJs(key: String): String =
        "(function(){try{var k=${quoteJs(key)};document.cookie=k+'=;expires=Thu, 01 Jan 1970 00:00:00 GMT;path=/';document.cookie=k+'=;expires=Thu, 01 Jan 1970 00:00:00 GMT;path=/;domain='+location.hostname;return 'OK';}catch(e){return 'ERR:'+(e.message||'blocked');}})()"

    fun putIndexedDbRecordJs(
        dbName: String,
        storeName: String,
        jsonPayload: String,
        explicitKeyJson: String? = null,
    ): String {
        val keyArg = if (!explicitKeyJson.isNullOrBlank()) {
            "var explicitKey = JSON.parse(${quoteJs(explicitKeyJson)});"
        } else {
            "var explicitKey = undefined;"
        }
        return """
            (function(){
                try {
                    var val = JSON.parse(${quoteJs(jsonPayload)});
                    $keyArg
                    var req = indexedDB.open(${quoteJs(dbName)});
                    req.onsuccess = function(e) {
                        try {
                            var db = e.target.result;
                            var tx = db.transaction([${quoteJs(storeName)}], 'readwrite');
                            var store = tx.objectStore(${quoteJs(storeName)});
                            if (store.keyPath || store.autoIncrement || explicitKey === undefined) {
                                store.put(val);
                            } else {
                                store.put(val, explicitKey);
                            }
                            tx.oncomplete = function() { db.close(); };
                            tx.onerror = function() { db.close(); };
                        } catch (_) {}
                    };
                    return 'OK';
                } catch (e) {
                    return 'ERR:' + (e.message || 'Invalid JSON');
                }
            })();
        """.trimIndent()
    }

    fun createIndexedDbJs(
        dbName: String,
        storeName: String,
        keyPath: String,
        autoIncrement: Boolean,
    ): String = """
        (function(){
            try {
                var dbN = ${quoteJs(dbName)};
                var stN = ${quoteJs(storeName)};
                var kp = ${quoteJs(keyPath)};
                var autoInc = ${if (autoIncrement) "true" else "false"};
                function openAndCreate(ver) {
                    var req = ver ? indexedDB.open(dbN, ver) : indexedDB.open(dbN);
                    req.onupgradeneeded = function(e) {
                        var db = e.target.result;
                        if (!db.objectStoreNames.contains(stN)) {
                            var opts = { autoIncrement: autoInc };
                            if (kp) opts.keyPath = kp;
                            db.createObjectStore(stN, opts);
                        }
                    };
                    req.onsuccess = function(e) {
                        var db = e.target.result;
                        if (!db.objectStoreNames.contains(stN)) {
                            var nextVer = (db.version || 1) + 1;
                            db.close();
                            openAndCreate(nextVer);
                            return;
                        }
                        db.close();
                    };
                }
                openAndCreate(0);
                return 'OK';
            } catch (e) {
                return 'ERR:' + (e.message || 'Failed to create store');
            }
        })();
    """.trimIndent()

    fun readIndexedDbRowsJs(
        dbName: String,
        storeName: String,
        limit: Int = 120,
    ): String = """
        (function(){
            var sent = false;
            function send(payload) {
                if (sent) return;
                sent = true;
                var json = JSON.stringify(payload);
                window.__bloodIdbRowsJson = json;
                try {
                    if (window.BloodEditorBridge && window.BloodEditorBridge.onIndexedDbRows) {
                        window.BloodEditorBridge.onIndexedDbRows(json);
                    }
                } catch (_) {}
            }
            try {
                var dbN = ${quoteJs(dbName)};
                var stN = ${quoteJs(storeName)};
                var req = indexedDB.open(dbN);
                req.onerror = function() {
                    send({ dbName: dbN, storeName: stN, error: 'Could not open database', rows: [] });
                };
                req.onsuccess = function(e) {
                    var db = e.target.result;
                    try {
                        if (!db.objectStoreNames.contains(stN)) {
                            db.close();
                            send({ dbName: dbN, storeName: stN, error: 'Object store not found', rows: [] });
                            return;
                        }
                        var tx = db.transaction([stN], 'readonly');
                        var store = tx.objectStore(stN);
                        var kp = store.keyPath ? String(store.keyPath) : '';
                        var autoInc = !!store.autoIncrement;
                        var total = 0;
                        var rows = [];
                        var countReq = store.count();
                        countReq.onsuccess = function() { total = countReq.result || 0; };
                        var curReq = store.openCursor();
                        curReq.onsuccess = function(ev) {
                            var cursor = ev.target.result;
                            if (cursor && rows.length < ${limit.coerceIn(10, 500)}) {
                                var kJson = 'null';
                                var vJson = 'null';
                                try { kJson = JSON.stringify(cursor.key); } catch (_) { kJson = JSON.stringify(String(cursor.key)); }
                                try { vJson = JSON.stringify(cursor.value, null, 2); } catch (_) { vJson = JSON.stringify(String(cursor.value)); }
                                if (vJson && vJson.length > 8000) vJson = vJson.slice(0, 8000) + '\n/* truncated */';
                                rows.push({ keyJson: kJson, displayKey: String(cursor.key), valueJson: vJson || 'null' });
                                cursor.continue();
                            } else {
                                db.close();
                                send({ dbName: dbN, storeName: stN, keyPath: kp, autoIncrement: autoInc, totalCount: total || rows.length, rows: rows });
                            }
                        };
                        curReq.onerror = function() {
                            db.close();
                            send({ dbName: dbN, storeName: stN, error: 'Cursor read error', rows: [] });
                        };
                    } catch (err) {
                        db.close();
                        send({ dbName: dbN, storeName: stN, error: err.message || 'Read error', rows: [] });
                    }
                };
            } catch (e) {
                send({ dbName: ${quoteJs(dbName)}, storeName: ${quoteJs(storeName)}, error: e.message || 'IndexedDB error', rows: [] });
            }
        })();
    """.trimIndent()

    fun deleteIndexedDbRecordJs(dbName: String, storeName: String, keyJson: String): String = """
        (function(){
            try {
                var k = JSON.parse(${quoteJs(keyJson)});
                var req = indexedDB.open(${quoteJs(dbName)});
                req.onsuccess = function(e) {
                    try {
                        var db = e.target.result;
                        var tx = db.transaction([${quoteJs(storeName)}], 'readwrite');
                        tx.objectStore(${quoteJs(storeName)}).delete(k);
                        tx.oncomplete = function() { db.close(); };
                        tx.onerror = function() { db.close(); };
                    } catch (_) {}
                };
                return 'OK';
            } catch (e) {
                return 'ERR:' + (e.message || 'Invalid key');
            }
        })();
    """.trimIndent()

    fun clearIndexedDbStoreJs(dbName: String, storeName: String): String = """
        (function(){
            try {
                var req = indexedDB.open(${quoteJs(dbName)});
                req.onsuccess = function(e) {
                    try {
                        var db = e.target.result;
                        var tx = db.transaction([${quoteJs(storeName)}], 'readwrite');
                        tx.objectStore(${quoteJs(storeName)}).clear();
                        tx.oncomplete = function() { db.close(); };
                        tx.onerror = function() { db.close(); };
                    } catch (_) {}
                };
                return 'OK';
            } catch (e) {
                return 'ERR:' + (e.message || 'Failed');
            }
        })();
    """.trimIndent()

    fun deleteIndexedDbJs(dbName: String): String =
        "(function(){try{indexedDB.deleteDatabase(${quoteJs(dbName)});return 'OK';}catch(e){return 'ERR:'+(e.message||'failed');}})()"

    fun deleteCacheBucketJs(cacheName: String): String =
        "(function(){try{if(window.caches&&caches.delete){caches.delete(${quoteJs(cacheName)});}return 'OK';}catch(e){return 'ERR:'+(e.message||'failed');}})()"

    fun deleteCacheEntryJs(cacheName: String, url: String): String =
        "(function(){try{if(window.caches&&caches.open){caches.open(${quoteJs(cacheName)}).then(function(c){c.delete(${quoteJs(url)});});}return 'OK';}catch(e){return 'ERR:'+(e.message||'failed');}})()"

    fun clearAllCookiesJs(): String = """
        (function(){
            try {
                var parts = (document.cookie || '').split(';');
                for (var i = 0; i < parts.length; i++) {
                    var name = parts[i].split('=')[0].trim();
                    if (!name) continue;
                    document.cookie = name + '=;expires=Thu, 01 Jan 1970 00:00:00 GMT;path=/';
                    document.cookie = name + '=;expires=Thu, 01 Jan 1970 00:00:00 GMT;path=/;domain=' + location.hostname;
                }
                return 'OK';
            } catch (e) {
                return 'ERR:' + (e.message || 'failed');
            }
        })();
    """.trimIndent()

    val EXPORT_STORAGE_SNAPSHOT_JS = """
        (function(){
            try {
                var ls = {};
                for (var i = 0; i < localStorage.length; i++) {
                    var k = localStorage.key(i);
                    ls[k] = localStorage.getItem(k);
                }
                var ss = {};
                for (var j = 0; j < sessionStorage.length; j++) {
                    var sk = sessionStorage.key(j);
                    ss[sk] = sessionStorage.getItem(sk);
                }
                var ck = {};
                (document.cookie || '').split(';').forEach(function(p) {
                    var idx = p.indexOf('=');
                    if (idx > 0) ck[p.slice(0, idx).trim()] = p.slice(idx + 1).trim();
                });
                return JSON.stringify({ url: location.href, origin: location.origin, localStorage: ls, sessionStorage: ss, cookies: ck }, null, 2);
            } catch (e) {
                return JSON.stringify({ error: e.message || 'Export failed' });
            }
        })();
    """.trimIndent()

    fun importStorageSnapshotJs(jsonSnapshot: String): String = """
        (function(){
            try {
                var data = JSON.parse(${quoteJs(jsonSnapshot)});
                var counts = { ls: 0, ss: 0, ck: 0 };
                if (data.localStorage && typeof data.localStorage === 'object') {
                    Object.keys(data.localStorage).forEach(function(k) {
                        localStorage.setItem(k, String(data.localStorage[k]));
                        counts.ls++;
                    });
                }
                if (data.sessionStorage && typeof data.sessionStorage === 'object') {
                    Object.keys(data.sessionStorage).forEach(function(k) {
                        sessionStorage.setItem(k, String(data.sessionStorage[k]));
                        counts.ss++;
                    });
                }
                if (data.cookies && typeof data.cookies === 'object') {
                    Object.keys(data.cookies).forEach(function(k) {
                        document.cookie = k + '=' + String(data.cookies[k]) + ';path=/;SameSite=Lax';
                        counts.ck++;
                    });
                }
                return 'OK:Imported ' + counts.ls + ' local, ' + counts.ss + ' session, ' + counts.ck + ' cookies';
            } catch (e) {
                return 'ERR:' + (e.message || 'Invalid snapshot JSON');
            }
        })();
    """.trimIndent()

    fun buildDbQueryJs(rawCode: String): String = """
        (function(){
            var started = Date.now();
            function send(out, err) {
                var res = JSON.stringify({ output: out || '', error: err || '', durationMs: Date.now() - started });
                window.__bloodDbQueryResult = res;
                try {
                    if (window.BloodEditorBridge && window.BloodEditorBridge.onDbQueryResult) {
                        window.BloodEditorBridge.onDbQueryResult(res);
                    }
                } catch (_) {}
            }
            function format(v) {
                if (v === undefined) return 'undefined';
                if (typeof v === 'string') return v;
                try { return JSON.stringify(v, null, 2); } catch (_) { return String(v); }
            }
            try {
                var fn = new Function('return (async function(){\n' + ${quoteJs(rawCode)} + '\n})()');
                var p = fn();
                if (p && typeof p.then === 'function') {
                    p.then(function(val) {
                        var s = format(val);
                        if (s.length > 60000) s = s.slice(0, 60000) + '\n/* truncated */';
                        send(s, '');
                    }).catch(function(err) {
                        send('', err && err.message ? err.message : String(err));
                    });
                } else {
                    send(format(p), '');
                }
            } catch (e) {
                send('', e && e.message ? e.message : String(e));
            }
        })();
    """.trimIndent()

    fun parseIndexedDbRows(rawJson: String?): com.example.model.IndexedDbStoreState? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val arr = obj.optJSONArray("rows") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        com.example.model.IndexedDbRowEntry(
                            keyJson = item.optString("keyJson", "null"),
                            displayKey = item.optString("displayKey", item.optString("keyJson", "")),
                            valueJson = item.optString("valueJson", "null"),
                        ),
                    )
                }
            }
            val err = obj.optString("error", "").takeIf { it.isNotBlank() }
            com.example.model.IndexedDbStoreState(
                dbName = obj.optString("dbName", ""),
                storeName = obj.optString("storeName", ""),
                keyPath = obj.optString("keyPath", ""),
                autoIncrement = obj.optBoolean("autoIncrement", false),
                isLoading = false,
                rows = list,
                totalCount = obj.optInt("totalCount", list.size),
                error = err,
            )
        }.getOrNull()
    }

    fun parseDbQueryResult(rawJson: String?): com.example.model.DbQueryState {
        if (rawJson.isNullOrBlank()) return com.example.model.DbQueryState(isRunning = false, error = "No result")
        return runCatching {
            val obj = JSONObject(rawJson)
            val err = obj.optString("error", "").takeIf { it.isNotBlank() }
            com.example.model.DbQueryState(
                isRunning = false,
                output = obj.optString("output", ""),
                error = err,
                durationMs = obj.optLong("durationMs", 0L),
            )
        }.getOrElse {
            com.example.model.DbQueryState(isRunning = false, output = rawJson)
        }
    }

    fun prettyPrintJsonIfValid(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val orgResult = runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> raw
            }
        }.getOrNull()
        if (!orgResult.isNullOrBlank()) return orgResult
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return raw
        val sb = StringBuilder(trimmed.length + trimmed.length / 4)
        var indent = 0
        var inString = false
        var escaped = false
        fun pad() { repeat(indent.coerceIn(0, 12)) { sb.append("  ") } }
        for (ch in trimmed) {
            if (escaped) {
                sb.append(ch)
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                sb.append(ch)
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                sb.append(ch)
                continue
            }
            if (inString) {
                sb.append(ch)
                continue
            }
            when (ch) {
                '{', '[' -> {
                    sb.append(ch).append('\n')
                    indent++
                    pad()
                }
                '}', ']' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n')
                    pad()
                    sb.append(ch)
                }
                ',' -> {
                    sb.append(",\n")
                    pad()
                }
                ':' -> sb.append(": ")
                ' ', '\n', '\r', '\t' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
