package com.lanmusic.player

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Environment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * 管理音频文件的仓库（单例）。
 * 所有音频都存放在 App 专属外部目录 (Android/data/包名/files/Music)，
 * 读写该目录无需任何存储权限。局域网上传的文件会落到这里。
 */
object AudioRepository {

    private lateinit var appContext: Context

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks

    private val audioExtensions = setOf(
        "mp3", "m4a", "aac", "wav", "flac", "ogg", "opus",
        "wma", "mp4", "3gp", "amr", "mid", "aif", "aiff", "ape"
    )

    fun init(context: Context) {
        appContext = context.applicationContext
        refresh()
    }

    fun audioDir(): File {
        val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?: File(appContext.filesDir, "music")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun refresh() {
        val files = audioDir().listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in audioExtensions }
            ?: emptyList()
        _tracks.value = files.map { toTrack(it) }.sortedByDescending { it.dateAdded }
    }

    private fun toTrack(f: File): Track {
        var title = f.nameWithoutExtension
        var artist = "未知艺术家"
        var duration = 0L
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(f.absolutePath)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { duration = it }
        } catch (_: Exception) {
            // 某些格式可能无法读取元数据，忽略
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }
        return Track(
            id = f.absolutePath,
            title = title,
            artist = artist,
            durationMs = duration,
            path = f.absolutePath,
            sizeBytes = f.length(),
            dateAdded = f.lastModified()
        )
    }

    fun deleteTrack(path: String): Boolean {
        val ok = File(path).delete()
        if (ok) refresh()
        return ok
    }

    /** 取出内嵌封面图（如果有）。 */
    fun embeddedArt(path: String): ByteArray? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(path)
            mmr.embeddedPicture
        } catch (_: Exception) {
            null
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }
    }
}
