package com.example.data.remote

import com.example.domain.model.SyncErrorKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class BajusPriceFetcher(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun fetchLiveGoldPrices(): Result<BajusParseResult> = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        val kinds = mutableListOf<SyncErrorKind>()

        for ((url, label) in DATA_SOURCES) {
            try {
                val parsed = fetchFromUrl(url, label)
                if (parsed.rates.isNotEmpty()) {
                    return@withContext Result.success(parsed)
                }
                errors.add("$label: gold rate table not found")
                kinds.add(SyncErrorKind.NO_DATA)
            } catch (t: Throwable) {
                errors.add("$label: ${t.message ?: t.javaClass.simpleName}")
                kinds.add(kindOf(t))
            }
        }

        Result.failure(BajusFetchException(combinedKind(kinds), errors.joinToString(" | ")))
    }

    private fun fetchFromUrl(url: String, sourceLabel: String): BajusParseResult {
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9,bn;q=0.8")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body?.string()
                ?: throw IOException("Empty response")

            if (body.contains("cf-mitigated", ignoreCase = true) ||
                body.contains("challenges.cloudflare.com", ignoreCase = true)
            ) {
                throw BajusFetchException(SyncErrorKind.BLOCKED, "Cloudflare challenge")
            }

            return BajusHtmlParser.parse(body, sourceName = sourceLabel)
        }
    }

    companion object {
        /** Kind of one source's failure. */
        internal fun kindOf(t: Throwable): SyncErrorKind = when (t) {
            is BajusFetchException -> t.kind
            is UnknownHostException, is SocketTimeoutException, is ConnectException, is NoRouteToHostException -> SyncErrorKind.OFFLINE
            is IOException -> SyncErrorKind.classify(t.message).takeIf { it != SyncErrorKind.UNKNOWN } ?: SyncErrorKind.NO_DATA
            else -> SyncErrorKind.UNKNOWN
        }

        /** One kind for the whole sync: a security check wins, then "offline" only if every source was unreachable. */
        internal fun combinedKind(kinds: List<SyncErrorKind>): SyncErrorKind = when {
            kinds.isEmpty() -> SyncErrorKind.UNKNOWN
            SyncErrorKind.BLOCKED in kinds -> SyncErrorKind.BLOCKED
            kinds.all { it == SyncErrorKind.OFFLINE } -> SyncErrorKind.OFFLINE
            SyncErrorKind.NO_DATA in kinds -> SyncErrorKind.NO_DATA
            else -> SyncErrorKind.UNKNOWN
        }

        const val BAJUS_GOLD_PRICE_URL = "https://bajus.org/gold-price"
        const val BAJUS_MIRROR_URL = "https://goldratebd.com/"

        private val DATA_SOURCES = listOf(
            BAJUS_GOLD_PRICE_URL to "bajus.org/gold-price",
            BAJUS_MIRROR_URL to "BAJUS Live (goldratebd.com)"
        )

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}

/** A failed BAJUS fetch, with its [kind] decided here rather than guessed later from the message. */
class BajusFetchException(val kind: SyncErrorKind, message: String) : IOException(message)
