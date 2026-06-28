package com.lanmusic.player

import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Android 上 java.io.tmpdir 默认不可写，NanoHTTPD 默认的临时文件管理器会失败。
 * 这里改成把临时文件写到 App 的 cache 目录。
 */
class AndroidTempFileManager(private val dir: File) : NanoHTTPD.ITempFileManager {

    private val files = ArrayList<NanoHTTPD.ITempFile>()

    init {
        if (!dir.exists()) dir.mkdirs()
    }

    override fun createTempFile(filename_hint: String?): NanoHTTPD.ITempFile {
        val tf = AndroidTempFile(dir)
        files.add(tf)
        return tf
    }

    override fun clear() {
        for (f in files) {
            try { f.delete() } catch (_: Exception) {}
        }
        files.clear()
    }
}

class AndroidTempFile(dir: File) : NanoHTTPD.ITempFile {

    private val file: File = File.createTempFile("nano-", ".tmp", dir)
    private var stream: OutputStream? = null

    override fun open(): OutputStream {
        val s = FileOutputStream(file)
        stream = s
        return s
    }

    override fun delete() {
        try { stream?.close() } catch (_: Exception) {}
        file.delete()
    }

    override fun getName(): String = file.absolutePath
}
