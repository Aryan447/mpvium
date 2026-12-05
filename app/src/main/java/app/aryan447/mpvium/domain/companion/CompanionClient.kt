package app.aryan447.mpvium.domain.companion

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * HTTP + SSE client for communicating with a paired Companion Mode peer on the local network.
 */
class CompanionClient(
  private val okHttpClient: OkHttpClient,
  private val json: Json,
) {
  companion object {
    private const val TAG = "CompanionClient"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }

  private val sseClient: OkHttpClient by lazy {
    okHttpClient.newBuilder()
      .readTimeout(0, TimeUnit.MILLISECONDS)
      .connectTimeout(5, TimeUnit.SECONDS)
      .build()
  }

  private fun baseUrl(peer: CompanionDeviceInfo): String = "http://${peer.host}:${peer.port}"

  fun buildStreamUrl(peer: CompanionDeviceInfo, mediaId: String, token: String?): String {
    val tokenParam = token?.takeIf { it.isNotBlank() }?.let { "?token=$it" } ?: ""
    return "${baseUrl(peer)}/api/stream/$mediaId$tokenParam"
  }

  fun buildPosterUrl(peer: CompanionDeviceInfo, mediaId: String, token: String?): String {
    val tokenParam = token?.takeIf { it.isNotBlank() }?.let { "?token=$it" } ?: ""
    return "${baseUrl(peer)}/api/poster/$mediaId$tokenParam"
  }

  suspend fun fetchInfo(host: String, port: Int): CompanionDeviceInfo? = withContext(Dispatchers.IO) {
    if (!CompanionNetworkUtils.isPrivateLanHost(host)) return@withContext null
    val req = Request.Builder()
      .url("http://$host:$port/api/info")
      .get()
      .build()
    try {
      okHttpClient.newCall(req).execute().use { res ->
        if (!res.isSuccessful) return@withContext null
        val body = res.body?.string() ?: return@withContext null
        json.decodeFromString<CompanionDeviceInfo>(body)
      }
    } catch (e: Exception) {
      Log.d(TAG, "fetchInfo failed for $host:$port", e)
      null
    }
  }

  suspend fun pair(
    peer: CompanionDeviceInfo,
    request: CompanionPairRequest,
  ): CompanionPairResponse = withContext(Dispatchers.IO) {
    if (!CompanionNetworkUtils.isPrivateLanHost(peer.host)) {
      return@withContext CompanionPairResponse(success = false, error = "Peer is not on local network")
    }
    val payload = json.encodeToString(request).toRequestBody(JSON_MEDIA_TYPE)
    val req = Request.Builder()
      .url("${baseUrl(peer)}/api/pair")
      .post(payload)
      .build()
    try {
      okHttpClient.newCall(req).execute().use { res ->
        val body = res.body?.string()
        if (body.isNullOrBlank()) {
          CompanionPairResponse(success = false, error = "Empty response (${res.code})")
        } else {
          json.decodeFromString<CompanionPairResponse>(body)
        }
      }
    } catch (e: Exception) {
      CompanionPairResponse(success = false, error = e.message ?: "Connection failed")
    }
  }

  suspend fun fetchState(peer: CompanionDeviceInfo, token: String?): CompanionPlaybackState? =
    withContext(Dispatchers.IO) {
      val req = Request.Builder()
        .url("${baseUrl(peer)}/api/state")
        .apply { if (!token.isNullOrBlank()) header(CompanionServer.HEADER_TOKEN, token) }
        .get()
        .build()
      try {
        okHttpClient.newCall(req).execute().use { res ->
          if (!res.isSuccessful) return@withContext null
          val body = res.body?.string() ?: return@withContext null
          json.decodeFromString<CompanionPlaybackState>(body)
        }
      } catch (e: Exception) {
        Log.d(TAG, "fetchState failed", e)
        null
      }
    }

  suspend fun sendCommand(
    peer: CompanionDeviceInfo,
    token: String?,
    command: CompanionCommand,
  ): CompanionCommandResult = withContext(Dispatchers.IO) {
    val payload = json.encodeToString(command).toRequestBody(JSON_MEDIA_TYPE)
    val req = Request.Builder()
      .url("${baseUrl(peer)}/api/command")
      .apply { if (!token.isNullOrBlank()) header(CompanionServer.HEADER_TOKEN, token) }
      .post(payload)
      .build()
    try {
      okHttpClient.newCall(req).execute().use { res ->
        val body = res.body?.string()
        if (!res.isSuccessful || body.isNullOrBlank()) {
          CompanionCommandResult(success = false, message = "HTTP ${res.code}")
        } else {
          json.decodeFromString<CompanionCommandResult>(body)
        }
      }
    } catch (e: Exception) {
      CompanionCommandResult(success = false, message = e.message ?: "Command failed")
    }
  }

  suspend fun fetchLibrary(
    peer: CompanionDeviceInfo,
    token: String?,
  ): CompanionLibrarySnapshot? = withContext(Dispatchers.IO) {
    val req = Request.Builder()
      .url("${baseUrl(peer)}/api/library")
      .apply { if (!token.isNullOrBlank()) header(CompanionServer.HEADER_TOKEN, token) }
      .get()
      .build()
    try {
      okHttpClient.newCall(req).execute().use { res ->
        if (!res.isSuccessful) return@withContext null
        val body = res.body?.string() ?: return@withContext null
        json.decodeFromString<CompanionLibrarySnapshot>(body)
      }
    } catch (e: Exception) {
      Log.d(TAG, "fetchLibrary failed", e)
      null
    }
  }

  fun observeEvents(peer: CompanionDeviceInfo, token: String?): Flow<CompanionPlaybackState> = flow {
    val req = Request.Builder()
      .url("${baseUrl(peer)}/api/events")
      .apply { if (!token.isNullOrBlank()) header(CompanionServer.HEADER_TOKEN, token) }
      .header("Accept", "text/event-stream")
      .get()
      .build()

    sseClient.newCall(req).execute().use { res ->
      if (!res.isSuccessful) return@use
      val stream = res.body?.byteStream() ?: return@use
      BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
        while (currentCoroutineContext().isActive) {
          val line = reader.readLine() ?: break
          if (line.startsWith("data: ")) {
            val rawJson = line.removePrefix("data: ").trim()
            if (rawJson.isNotEmpty()) {
              runCatching { json.decodeFromString<CompanionPlaybackState>(rawJson) }
                .onSuccess { emit(it) }
            }
          }
        }
      }
    }
  }.flowOn(Dispatchers.IO)
}
