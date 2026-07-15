package com.example.ui.screen

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.model.Movie
import com.example.ui.theme.glassyBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    movie: Movie,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    // Force orientation to landscape for maximum streaming immersion
    DisposableEffect(activity) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        // Keep screen on during playback
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // AudioManager for volume controls
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var currentVolume by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)) }

    // Screen brightness control state
    var currentBrightness by remember {
        mutableStateOf(activity?.window?.attributes?.screenBrightness ?: 0.5f).let {
            if (it.value < 0f) mutableStateOf(0.5f) else it
        }
    }

    // ExoPlayer Instance
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            playWhenReady = true
        }
    }

    // Load URL safely (supports both direct links and adaptive HLS streams like .m3u8)
    LaunchedEffect(exoPlayer, movie.videoUrl) {
        if (movie.videoUrl.isNotEmpty()) {
            val url = movie.videoUrl
            val isM3u8 = url.contains(".m3u8", ignoreCase = true) || 
                         url.contains("m3u8", ignoreCase = true) || 
                         url.contains("m3eu8", ignoreCase = true) ||
                         url.contains("hls", ignoreCase = true)
                         
            val mediaItem = if (isM3u8) {
                MediaItem.Builder()
                    .setUri(url)
                    .setMimeType(MimeTypes.APPLICATION_M3U8)
                    .build()
            } else {
                MediaItem.fromUri(url)
            }
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    // Reference to PlayerView to clear connection safely on dispose
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    // Dispose Player and clear references
    DisposableEffect(exoPlayer) {
        onDispose {
            playerViewRef?.player = null
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    // UI overlays & gesture trackers
    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var playbackPosition by remember { mutableStateOf(0L) }
    var totalDuration by remember { mutableStateOf(0L) }
    var currentSpeed by remember { mutableStateOf(1.0f) }
    var isMuted by remember { mutableStateOf(false) }

    // Gesture indicator overlays
    var brightnessOverlayVisible by remember { mutableStateOf(false) }
    var volumeOverlayVisible by remember { mutableStateOf(false) }
    
    // Double tap overlays
    var showLeftDoubleTapIndicator by remember { mutableStateOf(false) }
    var showRightDoubleTapIndicator by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // Timer to hide controllers after 4 seconds of inactivity
    LaunchedEffect(showControls) {
        if (showControls) {
            delay(4000)
            showControls = false
        }
    }

    // Continuous update for seeker tracking
    LaunchedEffect(isPlaying, exoPlayer) {
        while (isPlaying) {
            runCatching {
                playbackPosition = exoPlayer.currentPosition
                totalDuration = exoPlayer.duration.coerceAtLeast(0L)
            }
            delay(1000)
        }
    }

    // Audio volume manager sync listener
    LaunchedEffect(currentVolume) {
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, currentVolume, 0)
    }

    // Screen brightness sync
    LaunchedEffect(currentBrightness) {
        activity?.let {
            val lp = it.window.attributes
            lp.screenBrightness = currentBrightness
            it.window.attributes = lp
        }
    }

    // Listener for play state
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    totalDuration = exoPlayer.duration.coerceAtLeast(0L)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Lifecycle observer to pause playback when app goes to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Player Surface wrapped in dynamic gesture triggers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { showControls = !showControls },
                        onDoubleTap = { offset ->
                            val screenWidth = size.width
                            val isLeftSide = offset.x < (screenWidth / 2)
                            
                            coroutineScope.launch {
                                if (isLeftSide) {
                                    val newPos = max(0L, exoPlayer.currentPosition - 10000L)
                                    exoPlayer.seekTo(newPos)
                                    playbackPosition = newPos
                                    showLeftDoubleTapIndicator = true
                                    delay(650)
                                    showLeftDoubleTapIndicator = false
                                } else {
                                    val duration = exoPlayer.duration.coerceAtLeast(0L)
                                    val newPos = min(duration, exoPlayer.currentPosition + 10000L)
                                    exoPlayer.seekTo(newPos)
                                    playbackPosition = newPos
                                    showRightDoubleTapIndicator = true
                                    delay(650)
                                    showRightDoubleTapIndicator = false
                                }
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val screenWidth = size.width
                            if (offset.x < screenWidth / 2) {
                                brightnessOverlayVisible = true
                            } else {
                                volumeOverlayVisible = true
                            }
                        },
                        onDragEnd = {
                            brightnessOverlayVisible = false
                            volumeOverlayVisible = false
                        },
                        onDragCancel = {
                            brightnessOverlayVisible = false
                            volumeOverlayVisible = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val screenWidth = size.width
                            val isLeft = change.position.x < screenWidth / 2
                            
                            // Adjust factor depending on swipe drag sensitivity
                            val delta = -dragAmount.y / 800f
                            
                            if (isLeft) {
                                currentBrightness = (currentBrightness + delta).coerceIn(0.01f, 1.0f)
                            } else {
                                val volStep = (delta * maxVolume).toInt()
                                currentVolume = (currentVolume + volStep).coerceIn(0, maxVolume)
                            }
                        }
                    )
                }
        ) {
            // AndroidX Media3 PlayerView integration via layout inflation
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx).inflate(R.layout.exo_player_view, null) as PlayerView
                    view.player = exoPlayer
                    playerViewRef = view
                    view
                },
                update = { view ->
                    view.player = exoPlayer
                    playerViewRef = view
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Left side double tap indicator (Stunning visual ripple overlay)
        AnimatedVisibility(
            visible = showLeftDoubleTapIndicator,
            enter = fadeIn(tween(150)) + slideInHorizontally(animationSpec = tween(150), initialOffsetX = { -it / 2 }),
            exit = fadeOut(tween(300)),
            modifier = Modifier
                .fillMaxHeight()
                .width(200.dp)
                .align(Alignment.CenterStart)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(topEndPercent = 100, bottomEndPercent = 100)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.FastRewind,
                        contentDescription = "Rewind 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "10s",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // Right side double tap indicator (Stunning visual ripple overlay)
        AnimatedVisibility(
            visible = showRightDoubleTapIndicator,
            enter = fadeIn(tween(150)) + slideInHorizontally(animationSpec = tween(150), initialOffsetX = { it / 2 }),
            exit = fadeOut(tween(300)),
            modifier = Modifier
                .fillMaxHeight()
                .width(200.dp)
                .align(Alignment.CenterEnd)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.18f)
                            )
                        ),
                        shape = RoundedCornerShape(topStartPercent = 100, bottomStartPercent = 100)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = "Forward 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "10s",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // Gesture Overlay Feedback: Brightness HUD
        AnimatedVisibility(
            visible = brightnessOverlayVisible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .glassyBackground(RoundedCornerShape(20.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (currentBrightness < 0.4f) Icons.Filled.LightMode else Icons.Filled.WbSunny,
                        contentDescription = "Brightness",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Brightness: ${(currentBrightness * 100).toInt()}%",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Gesture Overlay Feedback: Volume HUD
        AnimatedVisibility(
            visible = volumeOverlayVisible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .glassyBackground(RoundedCornerShape(20.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (currentVolume == 0) Icons.Filled.VolumeMute else Icons.Filled.VolumeUp,
                        contentDescription = "Volume",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Volume: ${((currentVolume.toFloat() / maxVolume) * 100).toInt()}%",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // PREMIUM VIDEO PLAYER CONTROLS OVERLAY (frosted liquid glass HUD)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.75f)
                            )
                        )
                    )
            ) {
                // Top controls bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(44.dp)
                                .glassyBackground(CircleShape, borderWidth = 0.5.dp)
                                .testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Exit Player",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = movie.title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Streaming in Ultra Glass 4K • ${movie.duration}",
                                color = Color.LightGray.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Speed controls dropdown chip
                    Row(
                        modifier = Modifier
                            .glassyBackground(RoundedCornerShape(16.dp), borderWidth = 0.5.dp)
                            .clickable {
                                // Cycle playback speeds
                                val nextSpeed = when (currentSpeed) {
                                    1.0f -> 1.25f
                                    1.25f -> 1.5f
                                    1.5f -> 2.0f
                                    2.0f -> 0.75f
                                    else -> 1.0f
                                }
                                currentSpeed = nextSpeed
                                exoPlayer.setPlaybackSpeed(nextSpeed)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = "Speed",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${currentSpeed}x",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Core control button (Play/Pause/Rewind/Forward) in the center of the player
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // PRESENT BUT NOT VISIBLE jump button (backward)
                    IconButton(
                        onClick = {
                            val newPos = max(0L, exoPlayer.currentPosition - 10000L)
                            exoPlayer.seekTo(newPos)
                            playbackPosition = newPos
                        },
                        enabled = false, // Disabled to prevent interception of central taps
                        modifier = Modifier
                            .size(54.dp)
                            .alpha(0f) // Completely hidden visually but present in code structure!
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Skip back 10s",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Play/Pause center control
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .glassyBackground(CircleShape, borderWidth = 1.dp)
                            .clickable {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.play()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play/Pause Toggle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    // PRESENT BUT NOT VISIBLE jump button (forward)
                    IconButton(
                        onClick = {
                            val duration = exoPlayer.duration.coerceAtLeast(0L)
                            val newPos = min(duration, exoPlayer.currentPosition + 10000L)
                            exoPlayer.seekTo(newPos)
                            playbackPosition = newPos
                        },
                        enabled = false, // Disabled to prevent interception of central taps
                        modifier = Modifier
                            .size(54.dp)
                            .alpha(0f) // Completely hidden visually but present in code structure!
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Skip forward 10s",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Seeker and timer displays at the bottom
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    // Track Bar
                    Slider(
                        value = playbackPosition.toFloat(),
                        onValueChange = {
                            exoPlayer.seekTo(it.toLong())
                            playbackPosition = it.toLong()
                        },
                        valueRange = 0f..(if (totalDuration > 0L) totalDuration.toFloat() else 100f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatTime(playbackPosition),
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    if (isMuted) {
                                        exoPlayer.volume = 0f
                                    } else {
                                        exoPlayer.volume = 1f
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted || currentVolume == 0) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = formatTime(totalDuration),
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    if (millis <= 0) return "00:00"
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

private fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
