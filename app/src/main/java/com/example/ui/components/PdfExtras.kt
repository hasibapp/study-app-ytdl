package com.example.ui.components

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.StudyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/** ক্লাস স্লাইড / T:P PDF ফুল স্ক্রিনে দেখা */
@Composable
fun FullscreenPdfDialog(offlineFile: File?, previewUrl: String, onClose: () -> Unit) {
    val activity = LocalContext.current as? Activity
    var zoom by remember { mutableFloatStateOf(1f) }
    val oldOrientation = remember { activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    var landscape by remember { mutableStateOf<Boolean?>(null) }
    DisposableEffect(Unit) { onDispose { activity?.requestedOrientation = oldOrientation } }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0B1120))) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ToolButton(Icons.Default.ScreenRotation, "Rotate") {
                    val next = !(landscape ?: false)
                    landscape = next
                    activity?.requestedOrientation = if (next) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                }
                ToolButton(Icons.Default.FullscreenExit, "Exit full screen", onClick = onClose)
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                if (offlineFile != null) {
                    NativePdfRendererView(offlineFile, zoom, { zoom = it }, Modifier.fillMaxSize())
                } else {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                webViewClient = WebViewClient()
                                loadUrl(previewUrl)
                            }
                        },
                        onRelease = { it.destroy() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/** ডানপাশের সরল রেখা + হ্যান্ডেল: টেনে বা ট্যাপ করে যেকোনো পৃষ্ঠায় যাওয়া */
@Composable
private fun PageScrubber(page: Int, count: Int, onPage: (Int) -> Unit) {
    val onPageNow by rememberUpdatedState(onPage)
    BoxWithConstraints(
        Modifier.width(44.dp).fillMaxHeight().pointerInput(count) {
            val half = 20.dp.toPx()
            fun jump(y: Float) {
                val track = (size.height - half * 2).coerceAtLeast(1f)
                onPageNow((((y - half) / track).coerceIn(0f, 1f) * (count - 1)).roundToInt())
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                jump(down.position.y)
                do {
                    val event = awaitPointerEvent()
                    event.changes.firstOrNull { it.id == down.id && it.pressed }?.let {
                        jump(it.position.y); it.consume()
                    }
                } while (event.changes.any { it.pressed })
            }
        }
    ) {
        val frac = if (count > 1) page.toFloat() / (count - 1) else 0f
        Box(
            Modifier.align(Alignment.Center).padding(vertical = 20.dp)
                .width(2.dp).fillMaxHeight().background(Color(0xFF64748B))
        )
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = (maxHeight - 40.dp) * frac)
                .size(40.dp).clip(CircleShape).background(Color(0xFFE2E8F0)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.DragHandle, "Scroll pages", tint = Color(0xFF0B1120)) }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector, label: String, tint: Color = Color.White, enabled: Boolean = true,
    selected: Boolean = false, onClick: () -> Unit
) {
    IconButton(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.clip(CircleShape).background(if (selected) Color(0xFF334155) else Color.Transparent)
    ) { Icon(icon, label, tint = if (enabled) tint else Color.Gray) }
}

/** পয়েন্টগুলো পৃষ্ঠার অনুপাতে (0..1), তাই যেকোনো রেজোলিউশনে একই জায়গায় আঁকা হয় */
private class DrawStroke(val page: Int, val color: Int, val width: Float, val erase: Boolean, val points: List<Offset>)

private fun paintStrokes(canvas: android.graphics.Canvas, strokes: List<DrawStroke>, w: Float, h: Float) {
    val layer = canvas.saveLayer(0f, 0f, w, h, null)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    for (s in strokes) {
        if (s.points.isEmpty()) continue
        paint.color = s.color
        paint.strokeWidth = s.width * w
        paint.xfermode = if (s.erase) PorterDuffXfermode(PorterDuff.Mode.CLEAR) else null
        val path = android.graphics.Path()
        path.moveTo(s.points[0].x * w, s.points[0].y * h)
        path.lineTo(s.points[0].x * w + 0.1f, s.points[0].y * h)
        for (p in s.points.drop(1)) path.lineTo(p.x * w, p.y * h)
        canvas.drawPath(path, paint)
    }
    canvas.restoreToCount(layer)
}

private fun renderPage(renderer: PdfRenderer, index: Int, width: Int): Bitmap = synchronized(renderer) {
    renderer.openPage(index).use { page ->
        var w = width
        var h = (w.toFloat() * page.height / page.width).roundToInt()
        if (h > 2400) {
            w = (w * 2400f / h).roundToInt()
            h = 2400
        }
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.eraseColor(android.graphics.Color.WHITE)
            page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
    }
}

/**
 * আঁকাসহ নতুন PDF লেখে। প্রতি পৃষ্ঠা JPEG হিসেবে সাথে সাথে ডিস্কে যায়,
 * তাই অনেক পৃষ্ঠার PDF-এও মেমরি ভরে যায় না।
 */
private fun saveDrawnPdf(renderer: PdfRenderer, target: File, strokes: List<DrawStroke>) {
    val temp = File(target.parentFile, target.name + ".draw.tmp")
    try {
        val count = renderer.pageCount
        val offsets = LongArray(3 + count * 3)
        FileOutputStream(temp).buffered().use { out ->
            var pos = 0L
            fun bytes(b: ByteArray) { out.write(b); pos += b.size }
            fun text(s: String) = bytes(s.toByteArray(Charsets.ISO_8859_1))
            fun obj(n: Int) { offsets[n] = pos; text("$n 0 obj\n") }

            text("%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n")
            for (i in 0 until count) {
                val (pw, ph) = synchronized(renderer) { renderer.openPage(i).use { it.width to it.height } }
                val bmp = renderPage(renderer, i, 1600)
                paintStrokes(android.graphics.Canvas(bmp), strokes.filter { it.page == i }, bmp.width.toFloat(), bmp.height.toFloat())
                val jpg = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
                val pageObj = 3 + i * 3
                obj(pageObj)
                text("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pw $ph] /Contents ${pageObj + 1} 0 R /Resources << /XObject << /Im ${pageObj + 2} 0 R >> >> >>\nendobj\n")
                val content = "q $pw 0 0 $ph 0 0 cm /Im Do Q"
                obj(pageObj + 1)
                text("<< /Length ${content.length} >>\nstream\n$content\nendstream\nendobj\n")
                obj(pageObj + 2)
                text("<< /Type /XObject /Subtype /Image /Width ${bmp.width} /Height ${bmp.height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpg.size} >>\nstream\n")
                bytes(jpg)
                text("\nendstream\nendobj\n")
                bmp.recycle()
            }
            obj(1)
            text("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
            obj(2)
            val kids = (0 until count).joinToString(" ") { "${3 + it * 3} 0 R" }
            text("<< /Type /Pages /Count $count /Kids [$kids] >>\nendobj\n")
            val xref = pos
            val size = 3 + count * 3
            text("xref\n0 $size\n0000000000 65535 f \n")
            for (n in 1 until size) text(offsets[n].toString().padStart(10, '0') + " 00000 n \n")
            text("trailer\n<< /Size $size /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        }
        check(temp.renameTo(target)) { "rename failed" }
    } finally {
        if (temp.exists()) temp.delete()
    }
}

/** PDF-এর উপর আঁকা: রং, মোটা-চিকন, eraser, undo, redo, save */
@Composable
fun PdfDrawDialog(file: File, initialPage: Int = 0, onSaved: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val renderer = remember {
        runCatching { PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)) }.getOrNull()
    }
    if (renderer == null) {
        LaunchedEffect(Unit) {
            Toast.makeText(context, "পিডিএফ খোলা যায়নি", Toast.LENGTH_SHORT).show()
            onClose()
        }
        return
    }
    var saving by remember { mutableStateOf(false) }
    // renderer বন্ধ করা GC-র হাতে ছাড়া হয়নি; ব্যাকগ্রাউন্ড রেন্ডারের সাথে lock করে বন্ধ হয়
    DisposableEffect(Unit) { onDispose { synchronized(renderer) { runCatching { renderer.close() } } } }

    var page by remember { mutableIntStateOf(initialPage.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))) }
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    val redo = remember { mutableStateListOf<DrawStroke>() }
    val current = remember { mutableStateListOf<Offset>() }
    var color by remember { mutableStateOf(Color.Red) }
    var widthFrac by remember { mutableFloatStateOf(0.005f) }
    var erasing by remember { mutableStateOf(false) }
    var showColors by remember { mutableStateOf(false) }
    var eraserFrac by remember { mutableFloatStateOf(0.025f) }
    var showEraser by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val bitmap by produceState<Bitmap?>(null, page) {
        value = null
        delay(60) // দ্রুত স্ক্রলের সময় মাঝের পৃষ্ঠাগুলো রেন্ডার না করা
        value = withContext(Dispatchers.IO) { runCatching { renderPage(renderer, page, 1600) }.getOrNull() }
    }
    fun goTo(p: Int) {
        page = p.coerceIn(0, renderer.pageCount - 1); zoom = 1f; pan = Offset.Zero; current.clear()
    }
    fun requestClose() { if (saving) return; if (strokes.isEmpty()) onClose() else confirmExit = true }

    Dialog(onDismissRequest = { requestClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0B1120))) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolButton(Icons.Default.Close, "Close") { requestClose() }
                ToolButton(Icons.Default.Palette, "Colour", tint = color) { showColors = !showColors; showEraser = false; erasing = false }
                ToolButton(Icons.Default.Edit, "Pen", selected = !erasing) { erasing = false; showEraser = false }
                ToolButton(Icons.Default.AutoFixNormal, "Eraser", selected = erasing) {
                    showEraser = !erasing || !showEraser; erasing = true; showColors = false
                }
                ToolButton(Icons.Default.Undo, "Undo", enabled = strokes.isNotEmpty() && !saving) {
                    val s = strokes.removeAt(strokes.lastIndex); redo.add(s); if (s.page != page) goTo(s.page)
                }
                ToolButton(Icons.Default.Redo, "Redo", enabled = redo.isNotEmpty() && !saving) {
                    val s = redo.removeAt(redo.lastIndex); strokes.add(s); if (s.page != page) goTo(s.page)
                }
                ToolButton(Icons.Default.Save, "Save", tint = Color(0xFF4ADE80), enabled = strokes.isNotEmpty() && !saving) {
                    saving = true
                    val snapshot = strokes.toList()
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching { saveDrawnPdf(renderer, file, snapshot) }
                        }
                        saving = false
                        if (result.isSuccess) {
                            Toast.makeText(context, "আঁকা PDF সেভ হয়েছে ✓", Toast.LENGTH_SHORT).show()
                            onSaved()
                        } else {
                            Toast.makeText(context, "সেভ করা যায়নি", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            if (showColors) {
                val presets = listOf(
                    Color.Black, Color.White, Color.Red, Color(0xFFFF9800), Color.Yellow, Color.Green,
                    Color(0xFF00BCD4), Color.Blue, Color(0xFF8B5CF6), Color.Magenta, Color(0xFFE91E63), Color(0xFF795548)
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                    presets.forEach { c ->
                        Box(
                            Modifier.padding(4.dp).size(30.dp).clip(CircleShape).background(c)
                                .border(if (c == color) 3.dp else 1.dp, Color.Gray, CircleShape)
                                .clickable { color = c }
                        )
                    }
                }
                var hue by remember { mutableFloatStateOf(0f) }
                Text("আরও রং", color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(start = 12.dp))
                Slider(
                    value = hue, valueRange = 0f..360f,
                    onValueChange = { hue = it; color = Color.hsv(it.coerceAtMost(359f), 1f, 1f) },
                    colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
                    modifier = Modifier.padding(horizontal = 12.dp).height(32.dp)
                )
                Text("মোটা-চিকন", color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(start = 12.dp))
                Slider(
                    value = widthFrac, valueRange = 0.002f..0.02f, onValueChange = { widthFrac = it },
                    modifier = Modifier.padding(horizontal = 12.dp).height(32.dp)
                )
            }

            var boxW by remember { mutableFloatStateOf(0f) }
            var boxH by remember { mutableFloatStateOf(0f) }
            if (showEraser) {
                // বৃত্তটি পৃষ্ঠার উপর eraser-এর আসল মাপ দেখায়
                val ratio = bitmap?.let { it.width.toFloat() / it.height } ?: 0.7f
                val diameter = with(LocalDensity.current) { (eraserFrac * minOf(boxW, boxH * ratio) * zoom).toDp() }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Eraser সাইজ", color = Color.White, fontSize = 11.sp)
                    Slider(
                        value = eraserFrac, valueRange = 0.008f..0.1f, onValueChange = { eraserFrac = it },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                    )
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(diameter.coerceIn(3.dp, 56.dp)).clip(CircleShape).background(Color.White))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().weight(1f)) {
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxHeight().clipToBounds()
                    .pointerInput(Unit) {
                        detectPdfPinch(onGesture = { centroid, drag, change ->
                            val new = (zoom * change).coerceIn(1f, 4f)
                            val f = new / zoom
                            val x = (pan.x - centroid.x) * f + centroid.x + drag.x
                            val y = (pan.y - centroid.y) * f + centroid.y + drag.y
                            pan = Offset(x.coerceIn(-boxW * (new - 1f), 0f), y.coerceIn(-boxH * (new - 1f), 0f))
                            zoom = new
                        })
                    }
            ) {
                boxW = constraints.maxWidth.toFloat()
                boxH = constraints.maxHeight.toFloat()
                val bmp = bitmap
                if (bmp == null) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                } else {
                    val ratio = bmp.width.toFloat() / bmp.height
                    val fitW = if (maxWidth / maxHeight > ratio) maxHeight * ratio else maxWidth
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = zoom; scaleY = zoom
                            translationX = pan.x; translationY = pan.y
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(fitW, fitW / ratio)) {
                            Image(bmp.asImageBitmap(), "Page", Modifier.fillMaxSize())
                            Canvas(
                                Modifier.fillMaxSize().pointerInput(page) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown()
                                        if (saving) return@awaitEachGesture
                                        fun norm(o: Offset) = Offset(o.x / size.width, o.y / size.height)
                                        current.clear()
                                        current.add(norm(down.position))
                                        var cancelled = false
                                        do {
                                            val event = awaitPointerEvent()
                                            if (event.changes.count { it.pressed } > 1) cancelled = true
                                            event.changes.firstOrNull { it.id == down.id }?.let {
                                                if (!cancelled && it.positionChanged()) {
                                                    current.add(norm(it.position)); it.consume()
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                        if (!cancelled) {
                                            val w = if (erasing) eraserFrac else widthFrac
                                            strokes.add(DrawStroke(page, color.toArgb(), w, erasing, current.toList()))
                                            redo.clear()
                                        }
                                        current.clear()
                                    }
                                }
                            ) {
                                val live = if (current.isEmpty()) null else DrawStroke(
                                    page, color.toArgb(), if (erasing) eraserFrac else widthFrac, erasing, current.toList()
                                )
                                val visible = strokes.filter { it.page == page } + listOfNotNull(live)
                                drawIntoCanvas { paintStrokes(it.nativeCanvas, visible, size.width, size.height) }
                            }
                        }
                    }
                }
                if (saving) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color(0xFF4ADE80))
            }
            PageScrubber(page, renderer.pageCount) { if (it != page && !saving) goTo(it) }
            }
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolButton(Icons.Default.ChevronLeft, "Previous page", enabled = page > 0) { goTo(page - 1) }
                Text(
                    "পৃষ্ঠা ${StudyUtils.toBengaliDigits(page + 1)} / ${StudyUtils.toBengaliDigits(renderer.pageCount)}",
                    color = Color.White, fontSize = 13.sp
                )
                ToolButton(Icons.Default.ChevronRight, "Next page", enabled = page < renderer.pageCount - 1) { goTo(page + 1) }
            }
        }
        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                title = { Text("সেভ না করে বের হবেন?") },
                text = { Text("আঁকাগুলো সেভ হয়নি।") },
                confirmButton = { TextButton(onClick = onClose) { Text("বের হোন") } },
                dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("বাতিল") } }
            )
        }
    }
}
