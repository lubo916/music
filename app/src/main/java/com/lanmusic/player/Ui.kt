package com.lanmusic.player

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return if (m >= 60) {
        val h = m / 60
        val mm = m % 60
        "%d:%02d:%02d".format(h, mm, s)
    } else {
        "%02d:%02d".format(m, s)
    }
}

@Composable
fun AppRoot() {
    val vm: PlayerViewModel = viewModel()
    var tab by remember { mutableStateOf(0) }
    var showNowPlaying by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            if (!showNowPlaying) {
                NavigationBar {
                    NavigationBarItem(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null) },
                        label = { Text("音乐库") }
                    )
                    NavigationBarItem(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        icon = { Icon(Icons.Filled.Wifi, contentDescription = null) },
                        label = { Text("传输") }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (tab) {
                0 -> LibraryScreen(vm, onOpenNowPlaying = { showNowPlaying = true })
                else -> TransferScreen(vm)
            }
            if (showNowPlaying) {
                Surface(Modifier.fillMaxSize()) {
                    NowPlayingScreen(vm, onClose = { showNowPlaying = false })
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(vm: PlayerViewModel, onOpenNowPlaying: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var sortByName by remember { mutableStateOf(false) }
    val snapshot = vm.tracks.toList()

    val filtered = remember(snapshot, query, sortByName) {
        val q = query.trim().lowercase()
        var list = if (q.isBlank()) snapshot
        else snapshot.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
        list = if (sortByName) list.sortedBy { it.title.lowercase() }
        else list.sortedByDescending { it.dateAdded }
        list
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("音乐库", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.refreshLibrary() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "刷新")
            }
            IconButton(onClick = { sortByName = !sortByName }) {
                Icon(Icons.Filled.SwapVert, contentDescription = "排序")
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("搜索歌曲或艺术家") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.LibraryMusic,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("音乐库还是空的", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "到「传输」页开启局域网，\n用电脑浏览器把音频上传进来",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { track ->
                    TrackRow(
                        track = track,
                        isCurrent = vm.currentTrackId == track.id,
                        isPlaying = vm.isPlaying && vm.currentTrackId == track.id,
                        onClick = { vm.playTrack(track) },
                        onDelete = { vm.deleteTrack(track) }
                    )
                }
            }
        }

        if (vm.currentTrack() != null) {
            MiniPlayer(vm, onOpenNowPlaying)
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(track.path, Modifier.size(48.dp), corner = 8.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                track.artist + " · " + formatTime(track.durationMs),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (isCurrent && isPlaying) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(4.dp))
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("删除") },
                    onClick = { menu = false; onDelete() },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) }
                )
            }
        }
    }
}

@Composable
fun MiniPlayer(vm: PlayerViewModel, onOpen: () -> Unit) {
    val track = vm.currentTrack() ?: return
    Surface(
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(track.path, Modifier.size(48.dp), corner = 8.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    track.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { vm.togglePlayPause() }) {
                Icon(
                    if (vm.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "播放/暂停"
                )
            }
            IconButton(onClick = { vm.next() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "下一首")
            }
        }
    }
}

@Composable
fun NowPlayingScreen(vm: PlayerViewModel, onClose: () -> Unit) {
    val track = vm.currentTrack()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "收起")
            }
            Text(
                "正在播放",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.width(48.dp))
        }

        Spacer(Modifier.height(20.dp))
        AlbumArt(
            track?.path,
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            corner = 24.dp
        )
        Spacer(Modifier.height(26.dp))

        Text(
            track?.title ?: "未在播放",
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            track?.artist ?: "",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(18.dp))

        val dur = if (vm.durationMs > 0) vm.durationMs.toFloat()
        else (track?.durationMs?.toFloat() ?: 0f)
        val maxValue = if (dur > 0f) dur else 1f
        var dragging by remember { mutableStateOf(false) }
        var dragValue by remember { mutableStateOf(0f) }
        val sliderValue = if (dragging) dragValue
        else vm.positionMs.toFloat().coerceIn(0f, maxValue)

        Slider(
            value = sliderValue,
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = { vm.seekTo(dragValue.toLong()); dragging = false },
            valueRange = 0f..maxValue
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatTime(sliderValue.toLong()), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.weight(1f))
            Text(formatTime(dur.toLong()), style = MaterialTheme.typography.labelMedium)
        }

        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.toggleShuffle() }) {
                Icon(
                    Icons.Filled.Shuffle,
                    contentDescription = "随机播放",
                    tint = if (vm.shuffle) MaterialTheme.colorScheme.primary else LocalContentColor.current
                )
            }
            IconButton(onClick = { vm.previous() }) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(38.dp))
            }
            FilledIconButton(onClick = { vm.togglePlayPause() }, modifier = Modifier.size(72.dp)) {
                Icon(
                    if (vm.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "播放/暂停",
                    modifier = Modifier.size(38.dp)
                )
            }
            IconButton(onClick = { vm.next() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "下一首", modifier = Modifier.size(38.dp))
            }
            IconButton(onClick = { vm.cycleRepeat() }) {
                val active = vm.repeatMode != Player.REPEAT_MODE_OFF
                Icon(
                    if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "循环模式",
                    tint = if (active) MaterialTheme.colorScheme.primary else LocalContentColor.current
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
            TextButton(onClick = {
                val idx = speeds.indexOfFirst { kotlin.math.abs(it - vm.speed) < 0.01f }
                vm.setSpeed(speeds[(idx + 1).mod(speeds.size)])
            }) {
                Icon(Icons.Filled.Speed, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(formatSpeed(vm.speed))
            }

            var menu by remember { mutableStateOf(false) }
            Box {
                TextButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.Timer, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (vm.sleepTimerEndMs > 0) {
                            val left = ((vm.sleepTimerEndMs - System.currentTimeMillis()) / 60000).coerceAtLeast(0)
                            "定时 " + left + " 分"
                        } else "定时关闭"
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    listOf(0, 15, 30, 45, 60, 90).forEach { m ->
                        DropdownMenuItem(
                            text = { Text(if (m == 0) "取消定时" else (m.toString() + " 分钟后停止")) },
                            onClick = { vm.setSleepTimer(m); menu = false }
                        )
                    }
                }
            }
        }
    }
}

private fun formatSpeed(s: Float): String {
    val r = (Math.round(s * 100f) / 100f)
    return if (r == r.toInt().toFloat()) r.toInt().toString() + ".0x" else r.toString() + "x"
}

@Composable
fun TransferScreen(vm: PlayerViewModel) {
    val context = LocalContext.current
    var running by remember { mutableStateOf(WebServerService.running) }

    LaunchedEffect(Unit) {
        while (true) {
            running = WebServerService.running
            delay(700)
        }
    }

    val ip = remember(running) { NetworkUtil.getLocalIpAddress() }
    val url = if (ip != null) "http://" + ip + ":" + WebServerService.PORT else null

    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "局域网传输",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "把手机和电脑连到同一个 WiFi，开启传输后，在电脑浏览器里打开下面的网址，就能把音频拖进来。",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(30.dp))
        Icon(
            Icons.Filled.Wifi,
            contentDescription = null,
            modifier = Modifier.size(76.dp),
            tint = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        if (running) {
            if (url != null) {
                Text("在电脑浏览器打开：", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                SelectionContainer {
                    Text(
                        url,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    "未获取到局域网地址，请确认手机已连接 WiFi",
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(26.dp))
            Button(
                onClick = { WebServerService.stop(context); running = false },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Filled.Stop, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("关闭传输")
            }
        } else {
            Button(onClick = { WebServerService.start(context); running = true }) {
                Icon(Icons.Filled.Wifi, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("开启传输")
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "当前音乐库：" + vm.tracks.size + " 首",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AlbumArt(path: String?, modifier: Modifier, corner: Dp = 16.dp) {
    var bmp by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) {
        bmp = null
        if (path != null) {
            val bytes = withContext(Dispatchers.IO) { AudioRepository.embeddedArt(path) }
            if (bytes != null && bytes.isNotEmpty()) {
                val decoded = withContext(Dispatchers.IO) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
                bmp = decoded?.asImageBitmap()
            }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.linearGradient(listOf(Color(0xFF6C5CE7), Color(0xFF00B894)))
            ),
        contentAlignment = Alignment.Center
    ) {
        val image = bmp
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxSize(0.4f)
            )
        }
    }
}
