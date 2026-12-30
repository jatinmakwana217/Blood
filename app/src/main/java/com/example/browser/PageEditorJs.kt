package com.example.browser

import com.example.model.SelectedDomElement
import org.json.JSONObject

object PageEditorJs {

    val ENABLE_EDIT_MODE_JS = """
        (function() {
            if (window.__bloodEditActive) return;
            window.__bloodEditActive = true;
            window.__bloodUndoStack = window.__bloodUndoStack || [];
            window.__bloodSelectedEl = null;

            var styleId = '__blood_editor_style__';
            if (!document.getElementById(styleId)) {
                var s = document.createElement('style');
                s.id = styleId;
                s.textContent =
                    '.__blood_el_selected__ { outline: 2.5px solid #F43F5E !important; outline-offset: 2px !important; box-shadow: 0 0 0 4px rgba(244,63,94,0.22) !important; }' +
                    '.__blood_el_hover__ { outline: 1.5px dashed #FB7185 !important; outline-offset: 1px !important; }';
                (document.head || document.documentElement).appendChild(s);
            }

            function rgbToHex(rgb) {
                if (!rgb) return '';
                var m = rgb.match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)/i);
                if (!m) return '';
                function h(n) { return ('0' + parseInt(n, 10).toString(16)).slice(-2); }
                return '#' + h(m[1]) + h(m[2]) + h(m[3]);
            }

            function cssSelector(el) {
                if (!el || !el.tagName) return '';
                var tag = el.tagName.toLowerCase();
                if (el.id) return tag + '#' + el.id;
                var cls = (typeof el.className === 'string' ? el.className : '')
                    .replace(/__blood_el_selected__|__blood_el_hover__/g, '')
                    .trim()
                    .split(/\s+/)
                    .filter(Boolean)
                    .slice(0, 2)
                    .join('.');
                return cls ? (tag + '.' + cls) : tag;
            }

            window.__bloodClearHighlight = function() {
                if (window.__bloodSelectedEl && window.__bloodSelectedEl.classList) {
                    window.__bloodSelectedEl.classList.remove('__blood_el_selected__');
                }
            };

            window.__bloodEditClickHandler = function(e) {
                if (!window.__bloodEditActive) return;
                if (document.designMode === 'on') return;
                var target = e.target;
                if (!target || target === document.documentElement || target === document.body) return;
                e.preventDefault();
                e.stopPropagation();
                e.stopImmediatePropagation();

                window.__bloodClearHighlight();
                window.__bloodSelectedEl = target;
                target.classList.add('__blood_el_selected__');

                var cs = window.getComputedStyle(target);
                var rawOuter = '';
                try {
                    rawOuter = (target.outerHTML || '')
                        .replace(/\s*__blood_el_selected__\s*/g, ' ')
                        .replace(/\s*class="\s*"/g, '');
                } catch (_) {}
                if (rawOuter.length > 8000) rawOuter = rawOuter.slice(0, 8000);

                var rect = target.getBoundingClientRect();
                var rectSummary = Math.round(rect.width) + 'x' + Math.round(rect.height) + ' px';
                var cssProps = [
                    'display: ' + cs.display,
                    'position: ' + cs.position,
                    'width: ' + Math.round(rect.width) + 'px',
                    'height: ' + Math.round(rect.height) + 'px',
                    'margin: ' + cs.margin,
                    'padding: ' + cs.padding,
                    'font-family: ' + cs.fontFamily,
                    'font-size: ' + cs.fontSize,
                    'font-weight: ' + cs.fontWeight,
                    'line-height: ' + cs.lineHeight,
                    'color: ' + cs.color,
                    'background: ' + cs.backgroundColor,
                    'border-radius: ' + cs.borderRadius,
                    'z-index: ' + cs.zIndex,
                    'opacity: ' + cs.opacity
                ].join('\n');

                var attrs = [];
                try {
                    if (target.attributes) {
                        for (var ai = 0; ai < Math.min(target.attributes.length, 60); ai++) {
                            var attr = target.attributes[ai];
                            if (attr.name === 'class') {
                                var cleanedCls = (attr.value || '').replace(/__blood_el_selected__|__blood_el_hover__/g, '').trim();
                                if (cleanedCls) attrs.push({ key: 'class', value: cleanedCls });
                            } else {
                                attrs.push({ key: attr.name, value: attr.value || '' });
                            }
                        }
                    }
                } catch (_) {}

                var payload = {
                    tagName: (target.tagName || 'EL').toLowerCase(),
                    selector: cssSelector(target),
                    textContent: (target.innerText || target.textContent || '').trim().slice(0, 4000),
                    outerHtml: rawOuter,
                    src: (target.getAttribute && (target.getAttribute('src') || target.currentSrc)) || '',
                    href: (target.getAttribute && (target.getAttribute('href') || target.href)) || '',
                    colorHex: rgbToHex(cs.color),
                    backgroundHex: rgbToHex(cs.backgroundColor),
                    fontSizePx: parseInt(cs.fontSize, 10) || 16,
                    isHidden: cs.display === 'none' || cs.visibility === 'hidden',
                    computedCss: cssProps,
                    rectSummary: rectSummary,
                    marginTopPx: parseInt(cs.marginTop, 10) || 0,
                    marginRightPx: parseInt(cs.marginRight, 10) || 0,
                    marginBottomPx: parseInt(cs.marginBottom, 10) || 0,
                    marginLeftPx: parseInt(cs.marginLeft, 10) || 0,
                    paddingTopPx: parseInt(cs.paddingTop, 10) || 0,
                    paddingRightPx: parseInt(cs.paddingRight, 10) || 0,
                    paddingBottomPx: parseInt(cs.paddingBottom, 10) || 0,
                    paddingLeftPx: parseInt(cs.paddingLeft, 10) || 0,
                    borderRadiusPx: parseInt(cs.borderRadius, 10) || 0,
                    borderWidthPx: parseInt(cs.borderTopWidth, 10) || 0,
                    borderColorHex: rgbToHex(cs.borderTopColor),
                    opacity: parseFloat(cs.opacity),
                    fontWeight: String(cs.fontWeight || '400'),
                    display: String(cs.display || 'block'),
                    inputValue: ('value' in target && target.tagName && /^(INPUT|TEXTAREA|SELECT)$/i.test(target.tagName)) ? String(target.value || '') : '',
                    isDisabled: !!(target.disabled || target.hasAttribute('disabled') || target.hasAttribute('readonly')),
                    attributes: attrs
                };
                if (window.BloodEditorBridge && window.BloodEditorBridge.onElementSelected) {
                    window.BloodEditorBridge.onElementSelected(JSON.stringify(payload));
                }
            };

            document.addEventListener('click', window.__bloodEditClickHandler, true);
        })();
    """.trimIndent()

    val DISABLE_EDIT_MODE_JS = """
        (function() {
            window.__bloodEditActive = false;
            document.designMode = 'off';
            if (window.__bloodEditClickHandler) {
                document.removeEventListener('click', window.__bloodEditClickHandler, true);
                window.__bloodEditClickHandler = null;
            }
            if (window.__bloodClearHighlight) window.__bloodClearHighlight();
            document.querySelectorAll('.__blood_el_selected__,.__blood_el_hover__').forEach(function(el) {
                el.classList.remove('__blood_el_selected__', '__blood_el_hover__');
            });
            window.__bloodSelectedEl = null;
        })();
    """.trimIndent()

    val CLEAR_SELECTION_JS = """
        (function() {
            if (window.__bloodClearHighlight) window.__bloodClearHighlight();
            window.__bloodSelectedEl = null;
        })();
    """.trimIndent()

    fun setDesignModeJs(enabled: Boolean): String {
        val value = if (enabled) "on" else "off"
        return "(function(){ try { document.designMode = '$value'; } catch(e) {} })();"
    }

    fun applyTextEditJs(newText: String): String {
        val quoted = JSONObject.quote(newText)
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el) return;
                window.__bloodUndoStack = window.__bloodUndoStack || [];
                window.__bloodUndoStack.push({ type: 'text', el: el, value: el.innerText });
                el.innerText = $quoted;
            })();
        """.trimIndent()
    }

    fun applyHtmlEditJs(newOuterHtml: String): String {
        val quoted = JSONObject.quote(newOuterHtml)
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el || !el.parentNode) return;
                var prevHtml = el.outerHTML.replace(/__blood_el_selected__/g, '');
                var tpl = document.createElement('template');
                tpl.innerHTML = $quoted.trim();
                var nextEl = tpl.content.firstElementChild;
                if (!nextEl) return;
                var parent = el.parentNode;
                parent.replaceChild(nextEl, el);
                nextEl.classList.add('__blood_el_selected__');
                window.__bloodSelectedEl = nextEl;
                window.__bloodUndoStack = window.__bloodUndoStack || [];
                window.__bloodUndoStack.push({ type: 'replace', el: nextEl, prevHtml: prevHtml });
            })();
        """.trimIndent()
    }

    fun applyAttrEditJs(attr: String, value: String): String {
        val attrQ = PageDbEditorJs.quoteJs(attr.trim())
        val valQ = PageDbEditorJs.quoteJs(value)
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el) return;
                window.__bloodUndoStack = window.__bloodUndoStack || [];
                window.__bloodUndoStack.push({ type: 'attr', el: el, attr: $attrQ, value: el.getAttribute($attrQ) });
                el.setAttribute($attrQ, $valQ);
                if ($attrQ === 'value' && 'value' in el) el.value = $valQ;
            })();
        """.trimIndent()
    }

    fun removeAttrEditJs(attr: String): String {
        val attrQ = PageDbEditorJs.quoteJs(attr.trim())
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el) return;
                window.__bloodUndoStack = window.__bloodUndoStack || [];
                window.__bloodUndoStack.push({ type: 'attr', el: el, attr: $attrQ, value: el.getAttribute($attrQ) });
                el.removeAttribute($attrQ);
                if ($attrQ === 'disabled' && 'disabled' in el) el.disabled = false;
                if ($attrQ === 'readonly' && 'readOnly' in el) el.readOnly = false;
            })();
        """.trimIndent()
    }

    fun applyInputValueJs(newValue: String): String {
        val valQ = PageDbEditorJs.quoteJs(newValue)
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el) return;
                window.__bloodUndoStack = window.__bloodUndoStack || [];
                window.__bloodUndoStack.push({ type: 'attr', el: el, attr: 'value', value: el.getAttribute('value') });
                el.value = $valQ;
                el.setAttribute('value', $valQ);
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
            })();
        """.trimIndent()
    }

    fun insertAdjacentHtmlJs(position: String, html: String): String {
        val safePos = when (position) {
            "beforebegin", "afterbegin", "beforeend", "afterend" -> position
            else -> "afterend"
        }
        val htmlQ = PageDbEditorJs.quoteJs(html)
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el) return 'NONE';
                var tpl = document.createElement('template');
                tpl.innerHTML = $htmlQ.trim();
                var node = tpl.content.firstElementChild || tpl.content.firstChild;
                if (!node) return 'ERR';
                var pos = '$safePos';
                if (pos === 'beforebegin' && el.parentNode) el.parentNode.insertBefore(node, el);
                else if (pos === 'afterend' && el.parentNode) el.parentNode.insertBefore(node, el.nextSibling);
                else if (pos === 'afterbegin') el.insertBefore(node, el.firstChild);
                else el.appendChild(node);
                window.__bloodUndoStack = window.__bloodUndoStack || [];
                window.__bloodUndoStack.push({ type: 'insert', el: node });
                return 'OK';
            })();
        """.trimIndent()
    }

    fun moveElementJs(up: Boolean): String = """
        (function() {
            var el = window.__bloodSelectedEl;
            if (!el || !el.parentNode) return 'NONE';
            var parent = el.parentNode;
            var sibling = ${if (up) "el.previousElementSibling" else "el.nextElementSibling"};
            if (!sibling) return 'NONE';
            window.__bloodUndoStack = window.__bloodUndoStack || [];
            window.__bloodUndoStack.push({ type: 'delete', el: el, parent: parent, next: el.nextSibling });
            if (${if (up) "true" else "false"}) {
                parent.insertBefore(el, sibling);
            } else {
                parent.insertBefore(el, sibling.nextSibling);
            }
            el.scrollIntoView({ behavior: 'smooth', block: 'center' });
            return 'OK';
        })();
    """.trimIndent()

    val UNLOCK_ELEMENT_JS = """
        (function() {
            var el = window.__bloodSelectedEl;
            if (!el) return;
            window.__bloodUndoStack = window.__bloodUndoStack || [];
            window.__bloodUndoStack.push({ type: 'style', el: el, value: el.getAttribute('style') || '' });
            el.removeAttribute('disabled');
            el.removeAttribute('readonly');
            el.removeAttribute('hidden');
            if ('disabled' in el) el.disabled = false;
            if ('readOnly' in el) el.readOnly = false;
            el.style.setProperty('pointer-events', 'auto', 'important');
            el.style.setProperty('user-select', 'text', 'important');
            el.style.setProperty('opacity', '1', 'important');
        })();
    """.trimIndent()

    fun applyStyleJs(colorHex: String?, backgroundHex: String?, fontSizePx: Int?): String {
        val colorStmt = if (!colorHex.isNullOrBlank()) "el.style.setProperty('color', ${JSONObject.quote(colorHex)}, 'important');" else ""
        val bgStmt = if (!backgroundHex.isNullOrBlank()) "el.style.setProperty('background-color', ${JSONObject.quote(backgroundHex)}, 'important');" else ""
        val sizeStmt = if (fontSizePx != null && fontSizePx in 8..96) "el.style.setProperty('font-size', '${fontSizePx}px', 'important');" else ""
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el) return;
                window.__bloodUndoStack = window.__bloodUndoStack || [];
                window.__bloodUndoStack.push({ type: 'style', el: el, value: el.getAttribute('style') || '' });
                $colorStmt
                $bgStmt
                $sizeStmt
            })();
        """.trimIndent()
    }

    private val cssPropRegex = Regex("^[a-zA-Z-]{1,40}$")

    fun sanitizeCssProperty(raw: String): String {
        val cleaned = raw.trim().lowercase()
        return if (cssPropRegex.matches(cleaned)) cleaned else ""
    }

    fun applyCssPropertyJs(property: String, value: String, recordUndo: Boolean = true): String {
        val prop = sanitizeCssProperty(property)
        if (prop.isEmpty()) return "''"
        val propQ = PageDbEditorJs.quoteJs(prop)
        val valQ = PageDbEditorJs.quoteJs(value.trim())
        val undoStmt = if (recordUndo) {
            "window.__bloodUndoStack = window.__bloodUndoStack || []; window.__bloodUndoStack.push({ type: 'style', el: el, value: el.getAttribute('style') || '' });"
        } else {
            ""
        }
        return """
            (function() {
                var el = window.__bloodSelectedEl;
                if (!el) return '';
                $undoStmt
                var v = $valQ;
                if (v === '') {
                    el.style.removeProperty($propQ);
                } else {
                    el.style.setProperty($propQ, v, 'important');
                }
                var cs = window.getComputedStyle(el);
                var rect = el.getBoundingClientRect();
                return [
                    'display: ' + cs.display,
                    'position: ' + cs.position,
                    'width: ' + Math.round(rect.width) + 'px',
                    'height: ' + Math.round(rect.height) + 'px',
                    'margin: ' + cs.margin,
                    'padding: ' + cs.padding,
                    'font-family: ' + cs.fontFamily,
                    'font-size: ' + cs.fontSize,
                    'font-weight: ' + cs.fontWeight,
                    'line-height: ' + cs.lineHeight,
                    'color: ' + cs.color,
                    'background: ' + cs.backgroundColor,
                    'border: ' + cs.borderTopWidth + ' ' + cs.borderTopStyle + ' ' + cs.borderTopColor,
                    'border-radius: ' + cs.borderRadius,
                    'z-index: ' + cs.zIndex,
                    'opacity: ' + cs.opacity
                ].join('\n');
            })();
        """.trimIndent()
    }

    val HIDE_SELECTED_JS = """
        (function() {
            var el = window.__bloodSelectedEl;
            if (!el) return;
            window.__bloodUndoStack = window.__bloodUndoStack || [];
            window.__bloodUndoStack.push({ type: 'style', el: el, value: el.getAttribute('style') || '' });
            el.style.setProperty('display', 'none', 'important');
            if (window.__bloodClearHighlight) window.__bloodClearHighlight();
            window.__bloodSelectedEl = null;
        })();
    """.trimIndent()

    val DELETE_SELECTED_JS = """
        (function() {
            var el = window.__bloodSelectedEl;
            if (!el || !el.parentNode) return;
            window.__bloodUndoStack = window.__bloodUndoStack || [];
            window.__bloodUndoStack.push({ type: 'delete', el: el, parent: el.parentNode, next: el.nextSibling });
            if (window.__bloodClearHighlight) window.__bloodClearHighlight();
            el.parentNode.removeChild(el);
            window.__bloodSelectedEl = null;
        })();
    """.trimIndent()

    val SELECT_PARENT_JS = """
        (function() {
            var el = window.__bloodSelectedEl;
            if (!el || !el.parentElement || el.parentElement === document.documentElement || el.parentElement === document.body) return 'NONE';
            var parent = el.parentElement;
            parent.click();
            return 'OK';
        })();
    """.trimIndent()

    val DUPLICATE_SELECTED_JS = """
        (function() {
            var el = window.__bloodSelectedEl;
            if (!el || !el.parentNode) return;
            var clone = el.cloneNode(true);
            clone.classList.remove('__blood_el_selected__', '__blood_el_hover__');
            el.parentNode.insertBefore(clone, el.nextSibling);
            window.__bloodUndoStack = window.__bloodUndoStack || [];
            window.__bloodUndoStack.push({ type: 'insert', el: clone });
        })();
    """.trimIndent()

    val UNDO_LAST_EDIT_JS = """
        (function() {
            var stack = window.__bloodUndoStack || [];
            if (!stack.length) return 'EMPTY';
            var op = stack.pop();
            try {
                if (op.type === 'text' && op.el) {
                    op.el.innerText = op.value || '';
                } else if (op.type === 'style' && op.el) {
                    if (op.value) op.el.setAttribute('style', op.value);
                    else op.el.removeAttribute('style');
                } else if (op.type === 'attr' && op.el) {
                    if (op.value === null || op.value === undefined) op.el.removeAttribute(op.attr);
                    else op.el.setAttribute(op.attr, op.value);
                } else if (op.type === 'insert' && op.el && op.el.parentNode) {
                    op.el.parentNode.removeChild(op.el);
                } else if (op.type === 'delete' && op.el && op.parent) {
                    op.parent.insertBefore(op.el, op.next || null);
                } else if (op.type === 'replace' && op.el && op.el.parentNode) {
                    var tpl = document.createElement('template');
                    tpl.innerHTML = (op.prevHtml || '').trim();
                    var restored = tpl.content.firstElementChild;
                    if (restored) {
                        op.el.parentNode.replaceChild(restored, op.el);
                        window.__bloodSelectedEl = restored;
                    }
                }
                return 'OK';
            } catch (e) {
                return 'ERR';
            }
        })();
    """.trimIndent()

    fun parseSelectedElement(json: String?): SelectedDomElement? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(json)
            SelectedDomElement(
                tagName = obj.optString("tagName", "element"),
                selector = obj.optString("selector", ""),
                textContent = obj.optString("textContent", ""),
                outerHtml = obj.optString("outerHtml", ""),
                src = obj.optString("src", ""),
                href = obj.optString("href", ""),
                colorHex = obj.optString("colorHex", ""),
                backgroundHex = obj.optString("backgroundHex", ""),
                fontSizePx = obj.optInt("fontSizePx", 16).coerceIn(8, 96),
                isHidden = obj.optBoolean("isHidden", false),
                computedCss = obj.optString("computedCss", ""),
                rectSummary = obj.optString("rectSummary", ""),
                marginTopPx = obj.optInt("marginTopPx", 0).coerceIn(-200, 300),
                marginRightPx = obj.optInt("marginRightPx", 0).coerceIn(-200, 300),
                marginBottomPx = obj.optInt("marginBottomPx", 0).coerceIn(-200, 300),
                marginLeftPx = obj.optInt("marginLeftPx", 0).coerceIn(-200, 300),
                paddingTopPx = obj.optInt("paddingTopPx", 0).coerceIn(0, 200),
                paddingRightPx = obj.optInt("paddingRightPx", 0).coerceIn(0, 200),
                paddingBottomPx = obj.optInt("paddingBottomPx", 0).coerceIn(0, 200),
                paddingLeftPx = obj.optInt("paddingLeftPx", 0).coerceIn(0, 200),
                borderRadiusPx = obj.optInt("borderRadiusPx", 0).coerceIn(0, 120),
                borderWidthPx = obj.optInt("borderWidthPx", 0).coerceIn(0, 24),
                borderColorHex = obj.optString("borderColorHex", ""),
                opacity = obj.optDouble("opacity", 1.0).toFloat().takeIf { !it.isNaN() }?.coerceIn(0f, 1f) ?: 1f,
                fontWeight = obj.optString("fontWeight", "400"),
                display = obj.optString("display", "block"),
                inputValue = obj.optString("inputValue", ""),
                isDisabled = obj.optBoolean("isDisabled", false),
                attributes = buildList {
                    val arr = obj.optJSONArray("attributes")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val k = item.optString("key", "")
                            if (k.isNotBlank()) {
                                add(com.example.model.KeyValueInfo(k, item.optString("value", "")))
                            }
                        }
                    }
                },
            )
        }.getOrNull()
    }
}
