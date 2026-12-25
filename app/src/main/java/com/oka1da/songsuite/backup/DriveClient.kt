package com.oka1da.songsuite.backup

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder

internal data class DriveFile(val id: String, val modified: String)
internal class DriveFailure(val status: Int, val retryable: Boolean, message: String) : Exception(message)

/** Narrow appDataFolder scope; no access to the user's other Drive documents. */
internal class DriveClient(private val token: String) {
    private val api = "https://www.googleapis.com/drive/v3/files"
    private val upload = "https://www.googleapis.com/upload/drive/v3/files"
    private fun request(url: String, method: String = "GET", body: ByteArray? = null, type: String = "application/json"): String {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = false
        try {
            connection.requestMethod = method
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                require(body.size <= BackupArchive.MAX_BYTES + 8192) { "Backup maior que 20 MB." }
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", type)
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                val reason = connection.errorStream?.use { it.readLimited(8192).decodeToString() }.orEmpty()
                val text = when {
                    status == 401 -> "Autorize novamente o acesso ao Google Drive."
                    status == 403 && ("accessNotConfigured" in reason || "SERVICE_DISABLED" in reason) -> "A API Google Drive precisa ser ativada no projeto Google Cloud do app."
                    status == 403 -> "O Google Drive recusou o acesso. Confira a autorização e o espaço da conta."
                    status == 429 -> "O Google Drive limitou as solicitações. Uma nova tentativa será feita."
                    else -> "Não foi possível concluir a operação no Google Drive (HTTP $status)."
                }
                throw DriveFailure(status, status == 429 || status >= 500, text)
            }
            val bytes = connection.inputStream.use { it.readLimited(BackupArchive.MAX_BYTES + 1) }
            require(bytes.size <= BackupArchive.MAX_BYTES) { "Backup maior que 20 MB." }
            return bytes.decodeToString()
        } finally { connection.disconnect() }
    }
    fun latest(): DriveFile? {
        val query = URLEncoder.encode("name = 'SongSuite-backup-v1.json' and trashed = false", "UTF-8")
        val files = JSONObject(request("$api?spaces=appDataFolder&q=$query&fields=files(id,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=10"))
            .getJSONArray("files")
        return files.optJSONObject(0)?.let { DriveFile(it.getString("id"), it.optString("modifiedTime")) }
    }
    fun download(file: DriveFile): String = request("$api/${file.id}?alt=media")
    fun upload(file: DriveFile?, text: String): DriveFile {
        val response = if (file != null) {
            request("$upload/${file.id}?uploadType=media&fields=id,modifiedTime", "PATCH", text.toByteArray())
        } else {
            val boundary = "songsuite-backup-boundary"
            val metadata = JSONObject().put("name", "SongSuite-backup-v1.json").put("parents", JSONArray(listOf("appDataFolder")))
            val body = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n" +
                "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$text\r\n--$boundary--\r\n"
            request("$upload?uploadType=multipart&fields=id,modifiedTime", "POST", body.toByteArray(), "multipart/related; boundary=$boundary")
        }
        val result = JSONObject(response)
        return DriveFile(result.getString("id"), result.optString("modifiedTime"))
    }
}

private fun InputStream.readLimited(limit: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (output.size() < limit) {
        val size = read(buffer, 0, minOf(buffer.size, limit - output.size()))
        if (size < 0) break
        output.write(buffer, 0, size)
    }
    return output.toByteArray()
}
