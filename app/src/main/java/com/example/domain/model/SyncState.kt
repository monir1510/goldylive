package com.example.domain.model

/**
 * Why a BAJUS sync failed. Decided where the failure happens ([com.example.data.remote.BajusPriceFetcher])
 * and stored with the raw message, so the UI never has to guess from error text.
 */
enum class SyncErrorKind(val title: String, val message: String) {
    /** No connection, DNS failure, timeout. */
    OFFLINE("You're offline", "Couldn't reach BAJUS. Check your connection and try again."),

    /** The site answered with a Cloudflare security check instead of rates. */
    BLOCKED("BAJUS is busy", "The BAJUS site asked for a security check. Try again in a few minutes."),

    /** The page loaded but no gold rate table could be read (site layout changed, HTTP error). */
    NO_DATA("Couldn't load live rates", "Something went wrong while reading BAJUS rates. Try again in a moment."),

    UNKNOWN("Couldn't load live rates", "Something went wrong while reading BAJUS rates. Try again in a moment.");

    companion object {
        /**
         * Fallback for messages stored before the kind was recorded (older app versions),
         * and for failures that did not come from the fetcher.
         */
        fun classify(raw: String?): SyncErrorKind {
            val r = raw.orEmpty().lowercase()
            return when {
                listOf("resolve host", "unknownhost", "failed to connect", "timeout", "timed out", "network is unreachable", "no address")
                    .any { it in r } -> OFFLINE
                "cloudflare" in r || "challenge" in r -> BLOCKED
                "table not found" in r || "http " in r || "empty response" in r -> NO_DATA
                else -> UNKNOWN
            }
        }
    }
}

/** The last failed sync: what kind it was, plus the raw text shown behind "Show details". */
data class SyncFailure(val kind: SyncErrorKind, val rawMessage: String)

/**
 * The sync/connection state machine, derived in one place from four facts:
 * whether a sync is running, whether prices are cached, when the last success was, and the last failure.
 *
 * ```
 *              sync starts                 success
 * NotSynced ───────────────▶ FirstLoad ──────────────▶ Live ◀─────────┐
 *                                 │ failure              │ sync starts │ success
 *                                 ▼                      ▼             │
 *                            Unavailable            Refreshing ────────┤
 *                       (retry → FirstLoad)              │ failure     │
 *                                                        ▼             │
 *                                                     Cached ──────────┘ (sync starts → Refreshing)
 * ```
 * A failure never discards cached prices: with prices on hand it is [Cached], without them [Unavailable].
 */
sealed interface SyncStatus {
    /** True while a sync request is running. */
    val isSyncing: Boolean get() = this is FirstLoad || this is Refreshing

    /** Nothing cached, no sync yet, no error (before the first launch sync starts). */
    data object NotSynced : SyncStatus

    /** First sync running with nothing cached: show the loading card. */
    data object FirstLoad : SyncStatus

    /** Sync running while cached prices stay on screen. */
    data class Refreshing(val lastSuccessMillis: Long) : SyncStatus

    /** The last sync succeeded. */
    data class Live(val syncedAtMillis: Long) : SyncStatus

    /** The last sync failed, cached prices from [lastSuccessMillis] are shown. */
    data class Cached(val failure: SyncFailure, val lastSuccessMillis: Long) : SyncStatus

    /** The last sync failed and nothing is cached: show the error card with Retry. */
    data class Unavailable(val failure: SyncFailure) : SyncStatus

    companion object {
        fun of(isSyncing: Boolean, hasData: Boolean, lastSuccessMillis: Long, failure: SyncFailure?): SyncStatus = when {
            isSyncing && hasData -> Refreshing(lastSuccessMillis)
            isSyncing -> FirstLoad
            failure != null && hasData -> Cached(failure, lastSuccessMillis)
            failure != null -> Unavailable(failure)
            hasData -> Live(lastSuccessMillis)
            else -> NotSynced
        }
    }
}

/** The failure a sync returns, so callers read the kind instead of parsing the message. */
class SyncFailedException(val failure: SyncFailure) : Exception(failure.rawMessage)
