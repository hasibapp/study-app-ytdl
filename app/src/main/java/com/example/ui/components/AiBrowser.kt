package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private const val AI_URL = "https://gemini.google.com/app"

/** ভিডিও player থেকে পাশের প্যানেল খোলার সংকেত */
object AiPanel {
    var open by mutableStateOf(false)
    var request by mutableStateOf<String?>(null)
}

/** একটাই WebView: ট্যাব ও পাশের প্যানেলে একই চ্যাট থাকে */
private object AiWeb {
    var view: WebView? = null
    var chooser: ValueCallback<Array<Uri>>? = null
    var pick: (() -> Unit)? = null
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
        AiWeb.view ?: WebView(context.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            // login মনে রাখতে cookie সংরক্ষণ
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) = CookieManager.getInstance().flush()
            }
            webChromeClient = object : WebChromeClient() {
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
    DisposableEffect(Unit) { onDispose { CookieManager.getInstance().flush() } }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, null, tint = Color(0xFF16A34A), modifier = Modifier.size(16.dp))
            Text("gemini.google.com", fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp).weight(1f))
            IconButton(onClick = { web.reload() }) { Icon(Icons.Default.Refresh, "Reload") }
            IconButton(onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AI_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }) { Icon(Icons.Default.OpenInNew, "Browser") }
            if (onClose != null) IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close") }
        }
        AndroidView(
            factory = {
                (web.parent as? ViewGroup)?.removeView(web)
                web.setOnTouchListener { v, _ -> v.parent?.requestDisallowInterceptTouchEvent(true); false }
                web
            },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}
