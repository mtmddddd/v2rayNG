package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Client for the Jagh Workers.
 *
 * Management Worker (https://jagh.jagh.workers.dev): the app only calls
 * POST /api/report (install registration + heartbeat); the reply carries the
 * remote enabled flag, so no separate status call is needed. It never calls
 * /api/stats or /api/toggle — those are for the management page only.
 * POST /api/link-health reports how many configs the app downloaded from
 * each sub link, so the management page can show sub health.
 *
 * Sub Worker (https://jagh-sub.jagh.workers.dev): GET / returns only the
 * list of subscription links ({"links": [...]}). The app downloads the
 * configs directly from those links; it never asks the Worker for config
 * contents, so no config traffic passes through Cloudflare.
 *
 * Fail open: every call returns null on any failure (no network, timeout,
 * non-2xx, bad JSON) and never throws, so the app keeps working when a
 * Worker is unreachable. Only an explicit enabled=false blocks connecting.
 * All calls run on Dispatchers.IO with short timeouts, never on the main thread.
 */
object JaghManager {
    private const val CONNECT_TIMEOUT_MS = 5000L
    private const val READ_TIMEOUT_MS = 5000L
    private val JSON = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .writeTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .build()
    }

    /**
     * Stable per-device id: a UUID generated once on first launch and kept in
     * MMKV. It survives app updates; a fresh install gets a fresh id.
     */
    fun deviceId(): String {
        val stored = MmkvManager.decodeSettingsString(AppConfig.PREF_JAGH_DEVICE_ID)
        if (!stored.isNullOrBlank()) return stored
        val fresh = UUID.randomUUID().toString()
        MmkvManager.encodeSettings(AppConfig.PREF_JAGH_DEVICE_ID, fresh)
        return fresh
    }

    /**
     * POST /api/report with {device_id, app_version}. Registers the install
     * and acts as a heartbeat. Returns the remote enabled flag, or null when
     * the Worker could not be reached or answered unexpectedly (fail open).
     */
    suspend fun report(appVersion: String = BuildConfig.VERSION_NAME): Boolean? =
        withContext(Dispatchers.IO) {
            try {
                val body = JSONObject().apply {
                    put("device_id", deviceId())
                    put("app_version", appVersion)
                }.toString().toRequestBody(JSON)
                val request = Request.Builder()
                    .url("${AppConfig.JAGH_WORKER_URL}/api/report")
                    .post(body)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val text = response.body?.string() ?: return@withContext null
                    parseEnabled(text)
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Jagh report failed", e)
                null
            }
        }

    /** Reads the "enabled" boolean from a Worker JSON reply; null when absent or invalid. */
    private fun parseEnabled(text: String): Boolean? {
        return try {
            val json = JSONObject(text)
            if (!json.has("enabled")) null else json.getBoolean("enabled")
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Jagh Worker reply was not JSON", e)
            null
        }
    }

    /**
     * GET the sub-link list from the Jagh sub Worker. Returns the links in
     * the order the management page lists them, or null when the Worker could
     * not be reached or answered unexpectedly (fail open: the caller falls
     * back to the saved subscriptions).
     */
    suspend fun fetchSubLinks(): List<String>? =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("${AppConfig.JAGH_SUB_WORKER_URL}/")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val text = response.body?.string() ?: return@withContext null
                    val links = JSONObject(text).optJSONArray("links") ?: return@withContext null
                    val result = mutableListOf<String>()
                    for (i in 0 until links.length()) {
                        val link = links.optString(i).trim()
                        if (link.startsWith("http://") || link.startsWith("https://")) {
                            result.add(link)
                        }
                    }
                    result
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Jagh sub-link fetch failed", e)
                null
            }
        }

    /**
     * POST /api/link-health with {link, config_count}: tells the management
     * Worker how many configs the app downloaded from one sub link, so the
     * management page can show sub health. Fire-and-forget: the result is
     * ignored and any failure is only logged.
     */
    suspend fun reportLinkHealth(link: String, configCount: Int) {
        withContext(Dispatchers.IO) {
            try {
                val body = JSONObject().apply {
                    put("link", link)
                    put("config_count", configCount)
                }.toString().toRequestBody(JSON)
                val request = Request.Builder()
                    .url("${AppConfig.JAGH_WORKER_URL}/api/link-health")
                    .post(body)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        LogUtil.e(AppConfig.TAG, "Jagh link-health report failed: ${response.code}")
                    }
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Jagh link-health report failed", e)
            }
        }
    }
}
