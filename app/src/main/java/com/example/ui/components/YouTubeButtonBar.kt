package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import android.view.View
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer

/** YouTube এর নিজস্ব টাইমলাইনের নিচে app এর ৮টা বাটন (player কে ঢাকে না)। */
@Composable
fun YouTubeButtonBar(
    visible: Boolean,
    isPlaying: Boolean, isFullscreen: Boolean, isNotesOpen: Boolean,
    playbackSpeed: Float, captionsOn: Boolean, videoView: View?,
    onPlayPause: () -> Unit, onSeekBy: (Long) -> Unit, onSpeedSelected: (Float) -> Unit,
    onToggleCaptions: () -> Unit, onToggleNotes: (() -> Unit)?,
    onToggleFullscreen: (() -> Unit)?, modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findPlayerActivity() }
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var muted by remember { mutableStateOf(audio.isStreamMute(AudioManager.STREAM_MUSIC)) }
    var menu by remember { mutableStateOf(false) }

    if (!visible && !menu) return

    @Composable
    fun Btn(icon: ImageVector, desc: String, onClick: () -> Unit) {
        IconButton(onClick = onClick) { Icon(icon, desc, tint = Color.White) }
    }

    Row(
        modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Btn(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play", onPlayPause)
        IconButton(onClick = { onSeekBy(-20_000L) }) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Replay, "20s back", tint = Color.White,
                    modifier = Modifier.size(30.dp).graphicsLayer(scaleX = 1f))
                Text("20", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        IconButton(onClick = { onSeekBy(20_000L) }) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Replay, "20s forward", tint = Color.White,
                    modifier = Modifier.size(30.dp).graphicsLayer(scaleX = -1f))
                Text("20", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Btn(if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp, "Volume") {
            muted = !muted
            audio.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                if (muted) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE, 0
            )
        }
        Spacer(Modifier.weight(1f))
        Btn(Icons.Default.PhotoCamera, "Screenshot") {
            val v = videoView
            if (activity != null && v != null) {
                val at = IntArray(2)
                v.getLocationInWindow(at)
                val rect = android.graphics.Rect(at[0], at[1], at[0] + v.width, at[1] + v.height)
                captureWindowRegion(activity, rect) { bmp ->
                    val ok = bmp != null && saveBitmapToGallery(context, bmp)
                    Toast.makeText(context, if (ok) "স্ক্রিনশট সেভ হয়েছে" else "স্ক্রিনশট নেওয়া যায়নি", Toast.LENGTH_SHORT).show()
                }
            }
        }
        Btn(Icons.Default.StickyNote2, if (isNotesOpen) "Close notes" else "Notes") { onToggleNotes?.invoke() }
        Box {
            Btn(Icons.Default.Settings, "Settings") { menu = true }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                listOf(0.5f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { s ->
                    DropdownMenuItem(
                        text = { Text((if (s == playbackSpeed) "✓ " else "") + "${s}x") },
                        onClick = { onSpeedSelected(s); menu = false }
                    )
                }
                DropdownMenuItem(
                    text = { Text(if (captionsOn) "বাংলা ক্যাপশন বন্ধ" else "বাংলা ক্যাপশন চালু") },
                    onClick = { onToggleCaptions(); menu = false }
                )
            }
        }
        Btn(if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, "Fullscreen") {
            onToggleFullscreen?.invoke()
        }
    }
}
