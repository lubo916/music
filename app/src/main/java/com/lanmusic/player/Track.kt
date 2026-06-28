package com.lanmusic.player

/** 一首歌曲的元数据。id 直接用文件绝对路径，保证唯一。 */
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val path: String,
    val sizeBytes: Long,
    val dateAdded: Long
)
