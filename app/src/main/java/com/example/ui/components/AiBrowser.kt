package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.Toast
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.ValueCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

private const val AI_URL = "https://gemini.google.com/app"
private const val AI_HOST = "gemini.google.com"
private const val FALLBACK_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36"

/** ভিডিও player থেকে পাশের প্যানেল খোলার সংকেত */
object AiPanel {
    var open by mutableStateOf(false)
    var request by mutableStateOf<String?>(null)
}

/** একটাই WebView: ট্যাব ও পাশের প্যানেলে একই চ্যাট/লগইন থাকে */
private object AiWeb {
    var view: WebView? = null
    var chooser: ValueCallback<Array<Uri>>? = null
    var pick: (() -> Unit)? = null
    var progress by mutableStateOf(0)
    var error by mutableStateOf<String?>(null)
    var canGoBack by mutableStateOf(false)
}

/** WebView-এর ডিফল্ট UA থেকে "; wv" ও "Version/4.0" বাদ দিয়ে সাধারণ Chrome Mobile UA বানায়,
 *  যাতে Google লগইন "ব্রাউজার বা অ্যাপ নিরাপদ নয়" বলে আটকে না দেয়। */
private fun chromeUserAgent(defaultUa: String?): String {
    val cleaned = defaultUa.orEmpty()
        .replace("; wv", "")
        .replace(Regex("Version/\\d+(?:\\.\\d+)*\\s*"), "")
        .replace(Regex("\\s*Build/[^;)]+"), "")
        .trim()
    return cleaned.ifBlank { FALLBACK_CHROME_UA }
}

/** মোবাইলের ক্লিপবোর্ড থেকে সর্বশেষ কপি করা টেক্সট পড়ে (Android 10+ এ অ্যাপ foreground-এ থাকলে কাজ করে) */
private fun readClipboardText(context: Context): String {
    return try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
        } else ""
    } catch (_: Exception) {
        ""
    }
}

/** Gemini-র চ্যাটবক্সে (Quill/contenteditable বা textarea) ক্লিপবোর্ড টেক্সট বসিয়ে auto-send করার JS — __TEXT__ বদলে JSON string বসে */
private val GEMINI_PASTE_JS = """
(function(){
  var t = __TEXT__;
  var sels = ['rich-textarea .ql-editor[contenteditable="true"]','.ql-editor[contenteditable="true"]','rich-textarea [contenteditable="true"]','[contenteditable="true"][role="textbox"]','div[contenteditable="true"]','textarea'];
  var el = null;
  for (var i = 0; i < sels.length; i++) { var e = document.querySelector(sels[i]); if (e) { el = e; break; } }
  if (!el) { return 'noeditor'; }
  el.focus();
  if (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT') {
    var proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
    var d = Object.getOwnPropertyDescriptor(proto, 'value');
    if (d && d.set) { d.set.call(el, (el.value || '') + t); } else { el.value = (el.value || '') + t; }
    el.dispatchEvent(new Event('input', { bubbles: true }));
  } else {
    try {
      var sel = window.getSelection();
      var range = document.createRange();
      range.selectNodeContents(el);
      range.collapse(false);
      sel.removeAllRanges();
      sel.addRange(range);
    } catch (err) {}
    var ok = false;
    try { ok = document.execCommand('insertText', false, t); } catch (err2) {}
    if (!ok) { el.textContent = (el.textContent || '') + t; }
    el.dispatchEvent(new InputEvent('input', { bubbles: true, inputType: 'insertText', data: t }));
  }

  // পেস্টের পর Send বাটনে ক্লিক (Gemini-র UI আপডেট হতে একটু সময় লাগে), না পেলে Enter
  function findSend() {
    var btns = document.querySelectorAll('button');
    for (var i = 0; i < btns.length; i++) {
      var b = btns[i];
      var label = ((b.getAttribute('aria-label') || '') + ' ' + (b.getAttribute('data-test-id') || '') + ' ' + (b.getAttribute('title') || '')).toLowerCase();
      if (label.indexOf('send') >= 0 && !b.disabled && b.getAttribute('aria-disabled') !== 'true') return b;
    }
    var icons = document.querySelectorAll('mat-icon');
    for (var j = 0; j < icons.length; j++) {
      var ic = icons[j];
      var txt = ((ic.getAttribute('fonticon') || '') + ' ' + (ic.textContent || '')).toLowerCase();
      if (txt.indexOf('send') >= 0) {
        var btn = ic.closest('button');
        if (btn && !btn.disabled && btn.getAttribute('aria-disabled') !== 'true') return btn;
      }
    }
    return null;
  }
  function trySend(attempt) {
    var send = findSend();
    if (send) { try { send.click(); } catch (e) {} return; }
    if (attempt < 6) { setTimeout(function() { trySend(attempt + 1); }, 300); return; }
    try {
      el.focus();
      ['keydown', 'keypress', 'keyup'].forEach(function(type) {
        el.dispatchEvent(new KeyboardEvent(type, {
          key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true
        }));
      });
    } catch (e) {}
  }
  setTimeout(function() { trySend(0); }, 250);
  return 'ok';
})()
""".trimIndent()

/** ক্লিপবোর্ডের টেক্সট Gemini চ্যাটবক্সে auto-paste করে */
private fun pasteClipboardIntoGemini(context: Context, web: WebView) {
    val text = readClipboardText(context)
    if (text.isBlank()) {
        Toast.makeText(context, "ক্লিপবোর্ডে কোনো টেক্সট নেই", Toast.LENGTH_SHORT).show()
        return
    }
    val js = GEMINI_PASTE_JS.replace("__TEXT__", JSONObject.quote(text))
    web.evaluateJavascript(js) { result ->
        val ok = result != null && result.contains("ok")
        if (ok) {
            Toast.makeText(context, "পেস্ট করে পাঠানো হয়েছে", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                context,
                "Gemini চ্যাটবক্সে পেস্ট করা যায়নি — আগে লগইন করুন ও চ্যাটবক্স লোড হওয়া পর্যন্ত অপেক্ষা করুন",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AiBrowser(modifier: Modifier = Modifier, onClose: (() -> Unit)? = null) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        AiWeb.chooser?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        AiWeb.chooser = null
    }
    AiWeb.pick = { picker.launch("*/*") }
    val web = remember {
        AiWeb.view ?: WebView(android.content.MutableContextWrapper(context)).apply {
            // MATCH_PARENT না দিলে পেজের উচ্চতা ০ হয়ে সাদা স্ক্রিন আসতে পারে
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.WHITE)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(false)
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_DEFAULT
                userAgentString = chromeUserAgent(userAgentString)
            }
            // Gemini-তে একবার লগইন করলে যেন সেশন থেকে যায় (persistent cookies)
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    AiWeb.error = null
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    AiWeb.canGoBack = view?.canGoBack() == true
                    CookieManager.getInstance().flush()
                }
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase()
                    if (scheme == "http" || scheme == "https") return false
                    runCatching {
                        val ctx = (view?.context as? ContextWrapper)?.baseContext ?: view?.context ?: return true
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    return true
                }
                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, e: WebResourceError?) {
                    if (request?.isForMainFrame == true) AiWeb.error = e?.description?.toString()
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, p: Int) { AiWeb.progress = p }
                override fun onShowFileChooser(v: WebView?, cb: ValueCallback<Array<Uri>>?, p: FileChooserParams?): Boolean {
                    AiWeb.chooser?.onReceiveValue(null)
                    AiWeb.chooser = cb
                    AiWeb.pick?.invoke()
                    return true
                }
            }
            loadUrl(AI_URL)
            AiWeb.view = this
        }
    }
    DisposableEffect(Unit) { onDispose { runCatching { CookieManager.getInstance().flush() } } }

    // AI ট্যাবে system Back চাপলে আগে Gemini-র ভেতরের পেজে ফেরে, রুটে থাকলে ট্যাব বন্ধ করে
    BackHandler(enabled = AiWeb.canGoBack) {
        if (web.canGoBack()) web.goBack()
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .imePadding()
    ) {
        // টপ অ্যাড্রেস বার (image 01-এর মতো): 🔒 gemini.google.com + reload
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                Modifier.fillMaxWidth().height(44.dp).padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Lock, null,
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    AI_HOST,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp).weight(1f)
                )
                // ক্লিপবোর্ডের সর্বশেষ কপি করা টেক্সট Gemini চ্যাটবক্সে auto-paste
                IconButton(onClick = { pasteClipboardIntoGemini(context, web) }) {
                    Icon(Icons.Default.ContentPaste, "Paste clipboard")
                }
                IconButton(onClick = { web.reload() }) {
                    Icon(Icons.Default.Refresh, "Reload")
                }
                if (onClose != null) {
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close") }
                }
            }
        }
        if (AiWeb.progress < 100) LinearProgressIndicator(
            progress = { AiWeb.progress / 100f }, modifier = Modifier.fillMaxWidth()
        )
        AiWeb.error?.let {
            Text(
                "পেজ লোড হয়নি: $it\nইন্টারনেট দেখে ↻ চাপুন।",
                modifier = Modifier.padding(16.dp)
            )
        }
        AndroidView(
            factory = {
                (web.parent as? ViewGroup)?.removeView(web)
                (web.context as? android.content.MutableContextWrapper)?.baseContext = context
                web.setOnTouchListener { v, _ -> v.parent?.requestDisallowInterceptTouchEvent(true); false }
                web
            },
            onRelease = {
                runCatching { CookieManager.getInstance().flush() }
            },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}
