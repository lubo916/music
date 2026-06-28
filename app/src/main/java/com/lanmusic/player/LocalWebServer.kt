package com.lanmusic.player

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.IHTTPSession
import fi.iki.elonen.NanoHTTPD.Method
import fi.iki.elonen.NanoHTTPD.Response
import fi.iki.elonen.NanoHTTPD.newFixedLengthResponse
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLDecoder

class LocalWebServer(
    context: Context,
    port: Int
) : NanoHTTPD(port) {

    private val cacheTempDir = File(context.cacheDir, "upload-temp").apply { mkdirs() }

    init {
        // 关键：让 NanoHTTPD 把上传的临时文件写到可写的 cache 目录
        setTempFileManagerFactory { AndroidTempFileManager(cacheTempDir) }
    }

    override fun serve(session: IHTTPSession): Response {
        return try {
            when {
                session.method == Method.POST && session.uri == "/upload" -> handleUpload(session)
                session.method == Method.POST && session.uri == "/delete" -> handleDelete(session)
                session.uri == "/list" -> handleList()
                session.uri == "/" || session.uri == "/index.html" ->
                    newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", WEB_PAGE)
                session.uri == "/favicon.ico" ->
                    newFixedLengthResponse(Response.Status.NO_CONTENT, "image/x-icon", "")
                else ->
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain; charset=utf-8", "Not Found")
            }
        } catch (e: Exception) {
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "text/plain; charset=utf-8",
                "Error: " + e.message
            )
        }
    }

    private fun handleUpload(session: IHTTPSession): Response {
        val files = HashMap<String, String>()
        session.parseBody(files)
        val params = session.parms
        val tempPath = files["file"]
            ?: return json(JSONObject().put("ok", false).put("error", "no file"))
        val rawName = params["name"] ?: params["file"] ?: ("audio_" + System.currentTimeMillis())
        val safeName = sanitize(decode(rawName))
        val dest = uniqueFile(File(AudioRepository.audioDir(), safeName))
        File(tempPath).copyTo(dest, overwrite = true)
        AudioRepository.refresh()
        return json(JSONObject().put("ok", true).put("name", dest.name))
    }

    private fun handleDelete(session: IHTTPSession): Response {
        val files = HashMap<String, String>()
        session.parseBody(files)
        val params = session.parms
        val name = params["name"]?.let { decode(it) }
            ?: return json(JSONObject().put("ok", false))
        val f = File(AudioRepository.audioDir(), sanitize(name))
        val ok = f.exists() && f.delete()
        if (ok) AudioRepository.refresh()
        return json(JSONObject().put("ok", ok))
    }

    private fun handleList(): Response {
        val arr = JSONArray()
        AudioRepository.audioDir().listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.forEach { f ->
                arr.put(JSONObject().put("name", f.name).put("size", f.length()))
            }
        return json(JSONObject().put("ok", true).put("files", arr))
    }

    private fun json(obj: JSONObject): Response =
        newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", obj.toString())

    private fun decode(s: String): String =
        try { URLDecoder.decode(s, "UTF-8") } catch (_: Exception) { s }

    private fun sanitize(name: String): String {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = base.replace(Regex("[\\x00-\\x1f\\\\/:*?\"<>|]"), "_").trim()
        return if (cleaned.isBlank()) ("audio_" + System.currentTimeMillis()) else cleaned
    }

    private fun uniqueFile(file: File): File {
        if (!file.exists()) return file
        val name = file.nameWithoutExtension
        val ext = file.extension
        var i = 1
        while (true) {
            val candidate = File(
                file.parentFile,
                if (ext.isBlank()) "$name ($i)" else "$name ($i).$ext"
            )
            if (!candidate.exists()) return candidate
            i++
        }
    }
}
