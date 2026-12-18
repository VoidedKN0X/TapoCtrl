package com.vknxworks.tapoctrl.ui.devices

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.ts.TsExtractor
import com.vknxworks.tapoctrl.R
import com.vknxworks.tapoctrl.container
import com.vknxworks.tapoctrl.net.LanAddress
import com.vknxworks.tapoctrl.net.TestLoopback
import com.vknxworks.tapoctrl.tapo.CameraSecret
import com.vknxworks.tapoctrl.tapo.CameraStream
import com.vknxworks.tapoctrl.tapo.StreamProblem
import java.io.IOException
import java.io.InputStream

/** Hands the camera's decrypted transport stream to the player. One connection per open; it can't be sought. */
private class CameraDataSource(private val host: String, private val port: Int, private val secret: CameraSecret, private val hd: Boolean) : BaseDataSource(true) {
    private var stream: CameraStream? = null
    private var input: InputStream? = null
    private var uri: Uri? = null

    override fun open(dataSpec: DataSpec): Long {
        if (dataSpec.position != 0L) throw IOException("a live picture can't be sought")
        uri = dataSpec.uri
        transferInitializing(dataSpec)
        val s = CameraStream(host, port, secret, hd).open()
        stream = s
        input = s.stream()
        transferStarted(dataSpec)
        return C.LENGTH_UNSET.toLong()
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val n = input?.read(buffer, offset, length) ?: return C.RESULT_END_OF_INPUT
        if (n < 0) return C.RESULT_END_OF_INPUT
        bytesTransferred(n)
        return n
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        if (stream != null) transferEnded()
        stream?.close()
        stream = null
        input = null
    }
}

private fun Context.activity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun problemText(context: Context, e: Throwable?): String {
    var t = e
    while (t != null) {
        when (t) {
            is StreamProblem.WrongAccount -> return context.getString(R.string.live_wrong_account)
            is StreamProblem.Unreachable -> return context.getString(R.string.live_unreachable)
            is StreamProblem.Ended -> return context.getString(R.string.live_ended)
            is StreamProblem.NotUnderstood -> return context.getString(R.string.live_not_understood)
        }
        t = t.cause
    }
    return context.getString(R.string.live_cant_show)
}

/**
 * A camera's live picture, from the camera itself on your own network (see [CameraStream]): video only, no sound.
 * It plays only while this is on screen and the app is in front; leaving the page, or the app, ends the connection.
 * Tap for full screen (sideways for a wide picture), pinch to zoom there, HD or SD. With [privacy] on the camera
 * isn't filming: that is said instead of trying.
 */
@Composable
fun CameraLiveView(ip: String, privacy: Boolean?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val secret = remember { context.container.account.parts().camera }
    var hd by rememberSaveable { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var full by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var showing by remember { mutableStateOf(false) }
    var ratio by remember { mutableFloatStateOf(16f / 9f) }
    var player by remember { mutableStateOf<ExoPlayer?>(null) }

    // Only while the app is in front.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var started by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(lifecycle) {
        val o = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_START) started = true
            if (ev == Lifecycle.Event.ON_STOP) {
                started = false
                // Straight away, not at the next frame (there is none while the app is behind others).
                player?.release()
                player = null
            }
        }
        lifecycle.addObserver(o)
        onDispose { lifecycle.removeObserver(o) }
    }

    val addr = remember(ip) { LanAddress.parse(ip) }
    val wanted = started && privacy != true && secret != null && addr != null
    DisposableEffect(wanted, hd, attempt, ip) {
        if (!wanted) return@DisposableEffect onDispose { }
        problem = null
        showing = false
        val (host, port) = TestLoopback.target(addr!!, CameraStream.PORT)
        val p = ExoPlayer.Builder(context)
            // A live picture: start at once and stay close to "now".
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(400, 2_000, 200, 200).build())
            .build()
        // Video only: a camera's microphone stays off here.
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
        p.volume = 0f
        p.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                showing = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            }

            override fun onPlayerError(error: PlaybackException) {
                problem = problemText(context, error)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                // The camera stopped sending (privacy mode turned on, it restarted, the network dropped).
                if (playbackState == Player.STATE_ENDED) problem = context.getString(R.string.live_ended)
            }
        })
        val source = ProgressiveMediaSource.Factory(DataSource.Factory { CameraDataSource(host, port, secret!!, hd) }, ExtractorsFactory { arrayOf(TsExtractor()) })
            // The address is only a name for the player: the connection is made by CameraDataSource, without it.
            .createMediaSource(MediaItem.fromUri("tapo://camera/live"))
        p.setMediaSource(source)
        p.prepare()
        p.playWhenReady = true
        player = p
        onDispose {
            p.release()
            if (player === p) player = null
        }
    }

    // The screen stays on while the picture shows.
    val view = LocalView.current
    DisposableEffect(showing && problem == null) {
        if (showing && problem == null) view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    @Composable
    fun Picture(inFull: Boolean) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        val label = stringResource(R.string.live_view)
        Box(
            (if (inFull) Modifier.fillMaxSize() else Modifier.widthIn(max = 520.dp).fillMaxWidth().aspectRatio(ratio.coerceIn(1f, 2.4f)).clip(RoundedCornerShape(22.dp)))
                .background(Color.Black)
                .semantics { contentDescription = label }
                .then(
                    if (inFull) Modifier.pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            val maxX = size.width * (scale - 1) / 2
                            val maxY = size.height * (scale - 1) / 2
                            offset = if (scale == 1f) Offset.Zero else Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                        }
                    } else Modifier.clickable(enabled = showing && problem == null) { full = true },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val p = player
            if (p != null && problem == null && privacy != true) {
                AndroidView(
                    factory = { TextureView(it) },
                    update = { tv -> p.setVideoTextureView(tv) },
                    onRelease = { tv -> runCatching { p.clearVideoTextureView(tv) } },
                    modifier = Modifier.aspectRatio(ratio).graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
                )
            }
            when {
                privacy == true -> Note(stringResource(R.string.live_privacy_on))
                secret == null -> Note(stringResource(R.string.live_needs_account))
                problem != null -> Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Note(problem!!)
                    TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.live_retry), color = Color.White) }
                }
                !showing -> CircularProgressIndicator(Modifier.size(28.dp), color = Color.White, strokeWidth = 3.dp)
            }
            if (showing && problem == null && privacy != true) {
                Row(Modifier.align(Alignment.BottomEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // HD is the camera's full picture, SD its small one (less data, quicker to start).
                    Text(
                        if (hd) "HD" else "SD", color = Color.White, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.5f)).clickable(onClickLabel = stringResource(R.string.live_quality)) { hd = !hd }.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                    Icon(
                        if (inFull) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen, stringResource(if (inFull) R.string.live_exit_full else R.string.live_full),
                        Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)).clickable { full = !inFull }.padding(10.dp), tint = Color.White,
                    )
                }
            }
        }
    }

    // Not wider than 520 dp: on a phone held sideways the picture would otherwise be taller than the screen.
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (!full) Picture(false) else Box(Modifier.widthIn(max = 520.dp).fillMaxWidth().aspectRatio(ratio.coerceIn(1f, 2.4f)).clip(RoundedCornerShape(22.dp)).background(Color.Black))
    }
    if (full) {
        val activity = context.activity()
        DisposableEffect(ratio >= 1f) {
            val before = activity?.requestedOrientation
            if (ratio >= 1f) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            onDispose { activity?.requestedOrientation = before ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
        Dialog(onDismissRequest = { full = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Picture(true)
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}

