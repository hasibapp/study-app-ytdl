package com.example.ui.components

import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Fullscreen

/** JS -> Kotlin: the iframe pushes its state ~4x per second. */
class YouTubeStateBridge(
    private val callback: (time: Float, duration: Float, state: Int, loaded: Float) -> Unit,
    private val qualityCallback: (levels: String, current: String) -> Unit = { _, _ -> }
) {
    @JavascriptInterface
    fun onState(time: Float, duration: Float, state: Int, loaded: Float) {
        callback(time, duration, state, loaded)
    }

    /** ভিডিওর উপলব্ধ কোয়ালিটি লেভেল (কমা দিয়ে আলাদা, যেমন "hd1080,hd720,large,medium,small,tiny,auto") */
    @JavascriptInterface
    fun onQualities(levels: String, current: String) {
        qualityCallback(levels, current)
    }
}

/** YouTube এর কোয়ালিটি কোড → দেখানোর নাম */
internal fun ytQualityLabel(id: String): String = when (id) {
    "highres" -> "4320p"
    "hd2880" -> "2880p"
    "hd2160" -> "2160p (4K)"
    "hd1440" -> "1440p"
    "hd1080" -> "1080p"
    "hd720" -> "720p"
    "large" -> "480p"
    "medium" -> "360p"
    "small" -> "240p"
    "tiny" -> "144p"
    "auto" -> "Auto"
    else -> id
}

/**
 * Online YouTube player with the SAME custom UI as the offline player.
 * The iframe runs with controls=0 (no YouTube chrome); the Compose overlay sits on top, swallows all
 * touches and drives the player through the IFrame API (ytPlay / ytPause / ytSeek / setPlaybackSpeed).
 *
 * NOTE: the YouTube IFrame API only accepts rates up to 2x, so 2.5x / 3x are disabled here
 * (they work in the offline ExoPlayer after download).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeCustomPlayer(
    videoId: String,
    startSeconds: Int,
    modifier: Modifier = Modifier,
    isFullscreen: Boolean = false,
    playbackSpeed: Float = 1.0f,
    boost2x: Boolean = false,
    onSpeedSelected: (Float) -> Unit = {},
    onToggleBoost: () -> Unit = {},
    onToggle2x: () -> Unit = {},
    holdBoost: Boolean = false,
    onHoldBoost: (Boolean) -> Unit = {},
    onSwipeLeft: (() -> Unit)? = null,
    externalSeek: SeekRequest? = null,
    isNotesOpen: Boolean = false,
    onToggleNotes: (() -> Unit)? = null,
    onToggleFullscreen: (() -> Unit)? = null,
    onTimeUpdate: (Float) -> Unit = {},
    onDurationUpdate: (Float) -> Unit = {},
    onWebViewReady: (WebView?) -> Unit = {},
    onCustomView: ((View?, WebChromeClient.CustomViewCallback?) -> Unit)? = null,
    onSwipeUp: (() -> Unit)? = null,
    onSwipeDown: (() -> Unit)? = null,
    onMinimize: (() -> Unit)? = null,
    // ---- floating mini-player ----
    isMinimized: Boolean = false,
    onMiniClose: () -> Unit = {},
    onMiniExpand: () -> Unit = {},
    onMiniDrag: (Float, Float) -> Unit = { _, _ -> },
    onMiniDragEnd: () -> Unit = {},
    /** fullscreen-এ T:P PDF আইকন */
    onOpenTpPdf: (() -> Unit)? = null
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var qualityOptions by remember { mutableStateOf<List<QualityOption>>(emptyList()) }
    var selectedQuality by remember { mutableStateOf("auto") }
    var captionsOn by remember { mutableStateOf(false) }

    // Menu speed (১.৫x triple-tap সহ) অথবা চেপে ধরলে 2x
    val effectiveSpeed = (if (holdBoost) 2.0f else playbackSpeed).coerceAtMost(2.0f)

    // নোট টাইমলাইনে ট্যাপ → ওই সময় থেকে প্লে
    LaunchedEffect(externalSeek, webView) {
        val req = externalSeek
        val wv = webView
        if (req != null && wv != null) {
            wv.evaluateJavascript("ytSeek(${req.ms / 1000.0}); ytPlay();", null)
            positionMs = req.ms
        }
    }

    DisposableEffect(videoId) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
            onWebViewReady(null)
        }
    }

    LaunchedEffect(effectiveSpeed, webView) {
        webView?.evaluateJavascript("if (window.setPlaybackSpeed) window.setPlaybackSpeed($effectiveSpeed);", null)
    }

    var touchTick by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0) }
    val fullNow = androidx.compose.runtime.rememberUpdatedState(isFullscreen)
    val toFull = androidx.compose.runtime.rememberUpdatedState(onToggleFullscreen)
    var controlsShown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(touchTick, isPlaying) {
        controlsShown = true
        if (isPlaying) {
            kotlinx.coroutines.delay(4000)
            controlsShown = false
        }
    }
    Box(
        modifier = modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        allowFileAccess = true
                        databaseEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    addJavascriptInterface(
                        YouTubeStateBridge({ time, duration, state, loaded ->
                            // state: -1 unstarted, 0 ended, 1 playing, 2 paused, 3 buffering, 5 cued
                            positionMs = (time * 1000f).toLong().coerceAtLeast(0L)
                            durationMs = if (duration.isNaN() || duration < 0f) 0L else (duration * 1000f).toLong()
                            val frac = if (loaded.isNaN()) 0f else loaded.coerceIn(0f, 1f)
                            bufferedMs = (durationMs * frac).toLong()
                            isPlaying = state == 1
                            isBuffering = state == 3 || state == -1
                            onTimeUpdate(time)
                            if (durationMs > 0L) onDurationUpdate(durationMs / 1000f)
                        },
                        { levels, _ ->
                            val ids = levels.split(",").map { it.trim() }
                                .filter { it.isNotBlank() && it != "auto" && it != "unknown" }
                            qualityOptions = listOf(QualityOption("auto", "Auto")) +
                                ids.map { QualityOption(it, ytQualityLabel(it)) }
                        }
                    ),
                    "AndroidBridge"
                    )
                    webChromeClient = object : WebChromeClient() {
                        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                            onCustomView?.invoke(view, callback)
                        }

                        override fun onHideCustomView() {
                            onCustomView?.invoke(null, null)
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        // YouTube লোগো / শেয়ার / চ্যানেল চাপলে বাইরে কিছু খুলবে না
                        override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean =
                            request?.isForMainFrame == true
                    }
                    settings.setSupportMultipleWindows(true) // নতুন window অনুরোধ বাতিল হয়
                    // ডাবল ট্যাপ: ডানে কিছু হবে না, বামে ২০ সেকেন্ড পেছনে
                    var lastUp = 0L
                    var lastX = 0f
                    var swallow = false
                    var downX = 0f
                    var downY = 0f
                    var swiped = false
                    setOnTouchListener { v, e ->
                        if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                            val side = e.x < v.width * 0.4f || e.x > v.width * 0.6f
                            swallow = side && e.eventTime - lastUp < 300 && kotlin.math.abs(e.x - lastX) < v.width * 0.2f
                            touchTick++
                            if (swallow && e.x < v.width / 2) {
                                evaluateJavascript("ytSeek(Math.max(0, player.getCurrentTime() - 20));", null)
                            }
                        }
                        if (e.actionMasked == android.view.MotionEvent.ACTION_UP) {
                            lastUp = e.eventTime
                            lastX = e.x
                        }
                        // উপরের দিকে swipe করলে full screen
                        when (e.actionMasked) {
                            android.view.MotionEvent.ACTION_DOWN -> {
                                downX = e.x; downY = e.y; swiped = false
                                if (!fullNow.value) v.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            android.view.MotionEvent.ACTION_MOVE -> {
                                val up = downY - e.y
                                if (!swiped && !fullNow.value && up > 60 * v.resources.displayMetrics.density &&
                                    up > 2 * kotlin.math.abs(e.x - downX)
                                ) {
                                    swiped = true
                                    val cancel = android.view.MotionEvent.obtain(e)
                                    cancel.action = android.view.MotionEvent.ACTION_CANCEL
                                    v.onTouchEvent(cancel)
                                    cancel.recycle()
                                    toFull.value?.invoke()
                                }
                            }
                        }
                        swallow || swiped
                    }
                    setBackgroundColor(0xFF000000.toInt())
                    loadDataWithBaseURL(
                        "https://www.youtube-nocookie.com",
                        buildYouTubeControlledHtml(videoId, startSeconds),
                        "text/html", "UTF-8", null
                    )
                    webView = this
                    onWebViewReady(this)
                }
            },
            // নিচে বাটন বারের জায়গা ছেড়ে ভিডিও
            modifier = Modifier.fillMaxSize()
        )

        // ▶ PLAY / PAUSE সংযোগ: IFrame API (ytPlay / ytPause)
        val doPlayPause: () -> Unit = {
            webView?.evaluateJavascript(if (isPlaying) "ytPause();" else "ytPlay();", null)
        }

        if (isMinimized) {
            MiniPlayerOverlay(
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                positionMs = positionMs,
                durationMs = durationMs,
                onPlayPause = doPlayPause,
                onClose = onMiniClose,
                onExpand = onMiniExpand,
                onDrag = onMiniDrag,
                onDragEnd = onMiniDragEnd
            )
        } else {
            if (!isFullscreen && controlsShown && onToggleFullscreen != null) {
                androidx.compose.material3.IconButton(
                    onClick = { onToggleFullscreen.invoke() },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 34.dp)
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Default.Fullscreen, contentDescription = "Fullscreen",
                        tint = androidx.compose.ui.graphics.Color.White
                    )
                }
            }
            if (isFullscreen) YouTubeButtonBar(
                visible = controlsShown,
                modifier = Modifier.align(Alignment.BottomCenter),
                isPlaying = isPlaying,
                isFullscreen = isFullscreen,
                isNotesOpen = isNotesOpen,
                playbackSpeed = playbackSpeed,
                captionsOn = captionsOn,
                videoView = webView,
                onPlayPause = doPlayPause,
                onSeekBy = { d ->
                    val t = (positionMs + d).coerceAtLeast(0L)
                    webView?.evaluateJavascript("ytSeek(${t / 1000.0});", null)
                    positionMs = t
                },
                onSpeedSelected = onSpeedSelected,
                onToggleCaptions = {
                    captionsOn = !captionsOn
                    webView?.evaluateJavascript("setCaptions($captionsOn);", null)
                },
                onToggleNotes = onToggleNotes,
                onToggleFullscreen = onToggleFullscreen
            )
            if (isFullscreen && controlsShown && !isNotesOpen && onOpenTpPdf != null) {
                IconButton(
                    onClick = { onOpenTpPdf() },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 194.dp)
                        .size(42.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "T:P PDF", tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
            // Fullscreen-এ YouTube-র উপরে ডানদিকের ৩টি আইকনের (স্পিকার / CC / সেটিংস) পাশে AI আইকন
            if (isFullscreen && controlsShown && !isNotesOpen) {
                IconButton(
                    onClick = { AiPanel.request = "ai" },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 0.dp, end = 150.dp)
                        .size(42.dp)
                ) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.ic_ai),
                        contentDescription = "AI",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

internal fun buildYouTubeControlledHtml(videoId: String, startTimeSeconds: Int = 0): String {
    val startParam = if (startTimeSeconds > 0) ",\n                            'start': $startTimeSeconds" else ""
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; background: #000; }
                html, body { width: 100%; height: 100%; overflow: hidden; background: #000; }
                .container { position: relative; width: 100%; height: 100%; }
                iframe { width: 100%; height: 100%; border: 0; }
            </style>
        </head>
        <body>
            <div class="container"><div id="player"></div></div>
            <script>
                var tag = document.createElement('script');
                tag.src = "https://www.youtube.com/iframe_api";
                document.getElementsByTagName('script')[0].parentNode.insertBefore(tag, document.getElementsByTagName('script')[0]);

                var player;
                var userExplicitlyPaused = false;
                window.currentPlaybackSpeed = 1.0;

                function pickRate(rate) {
                    try {
                        var rates = player.getAvailablePlaybackRates();
                        var best = rates[0];
                        for (var i = 0; i < rates.length; i++) { if (rates[i] <= rate + 0.001) best = rates[i]; }
                        return best;
                    } catch (e) { return Math.min(rate, 2); }
                }

                window.setPlaybackSpeed = function(rate) {
                    window.currentPlaybackSpeed = rate;
                    try { if (player && player.setPlaybackRate) player.setPlaybackRate(pickRate(rate)); } catch (e) {}
                };
                function ytPlay()  { userExplicitlyPaused = false; try { player.playVideo(); } catch (e) {} }
                function ytPause() { userExplicitlyPaused = true;  try { player.pauseVideo(); } catch (e) {} }
                function ytSeek(sec) { try { player.seekTo(sec, true); } catch (e) {} }

                // ---------- Quality (Settings -> Quality) ----------
                window.userQuality = 'auto';
                window.setQuality = function(q) {
                    window.userQuality = q;
                    try {
                        if (q === 'auto') {
                            if (player.setPlaybackQualityRange) { player.setPlaybackQualityRange('tiny', 'highres'); }
                            player.setPlaybackQuality('default');
                            return;
                        }
                        if (player.setPlaybackQualityRange) { player.setPlaybackQualityRange(q, q); }
                        player.setPlaybackQuality(q);
                        // YouTube কখনো hint উপেক্ষা করে: না মানলে একই সময় থেকে suggestedQuality দিয়ে আবার লোড
                        setTimeout(function() {
                            try {
                                if (window.userQuality === q && player.getPlaybackQuality() !== q) {
                                    var opts = { videoId: player.getVideoData().video_id, startSeconds: player.getCurrentTime(), suggestedQuality: q };
                                    window.captionsApplied = false;
                                    if (userExplicitlyPaused) { player.cueVideoById(opts); } else { player.loadVideoById(opts); }
                                }
                            } catch (e) {}
                        }, 1800);
                    } catch (e) {}
                };
                function reportQualities() {
                    try {
                        if (window.AndroidBridge && window.AndroidBridge.onQualities) {
                            window.AndroidBridge.onQualities(player.getAvailableQualityLevels().join(','), player.getPlaybackQuality());
                        }
                    } catch (e) {}
                }

                // ---------- বাংলা ক্যাপশন (Settings -> CC) ----------
                window.captionsWanted = false;
                window.captionsApplied = false;
                window.setCaptions = function(on) {
                    window.captionsWanted = on;
                    try {
                        if (!on) { player.unloadModule('captions'); window.captionsApplied = false; return; }
                        window.captionsApplied = true;
                        player.loadModule('captions');
                        var list = [];
                        try { list = player.getOption('captions', 'tracklist') || []; } catch (e) {}
                        var hasBn = false;
                        for (var i = 0; i < list.length; i++) { if (list[i].languageCode === 'bn') { hasBn = true; } }
                        player.setOption('captions', 'track', { languageCode: 'bn' });
                        if (!hasBn) {
                            // বাংলা ট্র্যাক নেই -> YouTube এর অটো-ট্রান্সলেশন চেষ্টা
                            setTimeout(function() {
                                try {
                                    var cur = player.getOption('captions', 'track');
                                    if (!cur || cur.languageCode !== 'bn') {
                                        var base = (list.length > 0 ? list[0].languageCode : 'en');
                                        player.setOption('captions', 'track', { languageCode: base, translationLanguage: { languageCode: 'bn', languageName: 'Bengali' } });
                                    }
                                } catch (e) {}
                            }, 900);
                        }
                    } catch (e) {}
                };

                window.resumePlayback = function() {
                    try {
                        if (player && !userExplicitlyPaused) player.playVideo();
                        window.setPlaybackSpeed(window.currentPlaybackSpeed);
                    } catch (e) {}
                };

                function onYouTubeIframeAPIReady() {
                    player = new YT.Player('player', {
                        height: '100%',
                        width: '100%',
                        videoId: '$videoId',
                        playerVars: {
                            'autoplay': 1,
                            'playsinline': 1,
                            'rel': 0,
                            'modestbranding': 1,
                            'controls': 1,
                            'disablekb': 0,
                            'fs': 0,
                            'iv_load_policy': 3,
                            'cc_load_policy': 0,
                            'cc_lang_pref': 'bn',
                            'hl': 'bn',
                            'enablejsapi': 1$startParam
                        },
                        events: { 'onReady': onPlayerReady, 'onStateChange': onPlayerStateChange }
                    });
                }

                function onPlayerStateChange(event) {
                    if (event.data === YT.PlayerState.PLAYING) {
                        userExplicitlyPaused = false;
                        // প্রথমবার চালুর সময় ক্যাপশন বন্ধ; পরে user চাইলে CC চালু করবে
                        if (!window.ccCleared && !window.captionsWanted) {
                            window.ccCleared = true;
                            var off = function() { if (!window.captionsWanted) { try { player.unloadModule('captions'); } catch (e) {} } };
                            off(); setTimeout(off, 1200);
                        }
                        window.setPlaybackSpeed(window.currentPlaybackSpeed);
                        if (window.captionsWanted && !window.captionsApplied) { window.setCaptions(true); }
                        reportQualities();
                    } else if (event.data === YT.PlayerState.PAUSED && !document.hidden) {
                        userExplicitlyPaused = true;
                    } else if (event.data === YT.PlayerState.ENDED) {
                        userExplicitlyPaused = true;
                    }
                }

                function onPlayerReady(event) {
                    try { event.target.playVideo(); window.setPlaybackSpeed(window.currentPlaybackSpeed); } catch (e) {}
                    var qTick = 0;
                    setInterval(function() {
                        
                        
                        qTick++;
                        if (qTick % 8 === 0) { reportQualities(); }
                        try {
                            if (player && player.getCurrentTime && window.AndroidBridge) {
                                window.AndroidBridge.onState(
                                    player.getCurrentTime() || 0,
                                    player.getDuration() || 0,
                                    player.getPlayerState(),
                                    player.getVideoLoadedFraction() || 0
                                );
                            }
                        } catch (e) {}
                    }, 250);
                }

                // keep playing across rotate / fullscreen transitions
                window.addEventListener('resize', function() {
                    if (!userExplicitlyPaused) {
                        setTimeout(window.resumePlayback, 150);
                        setTimeout(window.resumePlayback, 500);
                    }
                });
            </script>
        </body>
        </html>
    """.trimIndent()
}
