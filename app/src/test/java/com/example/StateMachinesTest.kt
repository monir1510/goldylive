package com.example

import com.example.data.remote.BajusFetchException
import com.example.data.remote.BajusPriceFetcher
import com.example.domain.model.AlertCondition
import com.example.domain.model.GoldCategory
import com.example.domain.model.RECURRING_COOLDOWN_MILLIS
import com.example.domain.model.SyncErrorKind
import com.example.domain.model.SyncFailure
import com.example.domain.model.SyncStatus
import com.example.domain.model.TargetAlert
import com.example.domain.model.TargetAlertStatus
import com.example.domain.model.afterFiring
import com.example.domain.model.afterUserToggle
import com.example.domain.model.shouldFire
import com.example.domain.model.status
import com.example.ui.SetupStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Every state and transition of the app's explicit state machines. Pure JVM, no Android. */
class StateMachinesTest {

    private val offline = SyncFailure(SyncErrorKind.OFFLINE, "Unable to resolve host")

    // ---- SyncStatus ----------------------------------------------------------------------

    @Test fun `sync status covers every combination`() {
        assertEquals(SyncStatus.NotSynced, SyncStatus.of(isSyncing = false, hasData = false, lastSuccessMillis = 0, failure = null))
        assertEquals(SyncStatus.FirstLoad, SyncStatus.of(true, false, 0, null))
        assertEquals(SyncStatus.FirstLoad, SyncStatus.of(true, false, 0, offline)) // retry after failure
        assertEquals(SyncStatus.Refreshing(5), SyncStatus.of(true, true, 5, null))
        assertEquals(SyncStatus.Refreshing(5), SyncStatus.of(true, true, 5, offline))
        assertEquals(SyncStatus.Live(5), SyncStatus.of(false, true, 5, null))
        assertEquals(SyncStatus.Cached(offline, 5), SyncStatus.of(false, true, 5, offline))
        assertEquals(SyncStatus.Unavailable(offline), SyncStatus.of(false, false, 0, offline))
    }

    @Test fun `only first load and refreshing count as syncing`() {
        assertTrue(SyncStatus.FirstLoad.isSyncing)
        assertTrue(SyncStatus.Refreshing(1).isSyncing)
        listOf(SyncStatus.NotSynced, SyncStatus.Live(1), SyncStatus.Cached(offline, 1), SyncStatus.Unavailable(offline))
            .forEach { assertFalse(it.toString(), it.isSyncing) }
    }

    // ---- SyncErrorKind -------------------------------------------------------------------

    @Test fun `fetcher decides the error kind from the exception type`() {
        assertEquals(SyncErrorKind.OFFLINE, BajusPriceFetcher.kindOf(UnknownHostException("bajus.org")))
        assertEquals(SyncErrorKind.OFFLINE, BajusPriceFetcher.kindOf(SocketTimeoutException()))
        assertEquals(SyncErrorKind.BLOCKED, BajusPriceFetcher.kindOf(BajusFetchException(SyncErrorKind.BLOCKED, "Cloudflare challenge")))
        assertEquals(SyncErrorKind.NO_DATA, BajusPriceFetcher.kindOf(IOException("HTTP 503")))
        assertEquals(SyncErrorKind.UNKNOWN, BajusPriceFetcher.kindOf(IllegalStateException("boom")))
    }

    @Test fun `combined kind - blocked wins, offline only when every source is unreachable`() {
        assertEquals(SyncErrorKind.BLOCKED, BajusPriceFetcher.combinedKind(listOf(SyncErrorKind.OFFLINE, SyncErrorKind.BLOCKED)))
        assertEquals(SyncErrorKind.OFFLINE, BajusPriceFetcher.combinedKind(listOf(SyncErrorKind.OFFLINE, SyncErrorKind.OFFLINE)))
        assertEquals(SyncErrorKind.NO_DATA, BajusPriceFetcher.combinedKind(listOf(SyncErrorKind.OFFLINE, SyncErrorKind.NO_DATA)))
        assertEquals(SyncErrorKind.UNKNOWN, BajusPriceFetcher.combinedKind(emptyList()))
    }

    @Test fun `messages saved by older versions are still classified`() {
        val legacy = "bajus.org/gold-price: Unable to resolve host \"bajus.org\": No address associated with hostname"
        assertEquals(SyncErrorKind.OFFLINE, SyncErrorKind.classify(legacy))
        assertEquals(SyncErrorKind.BLOCKED, SyncErrorKind.classify("x: Cloudflare challenge"))
        assertEquals(SyncErrorKind.UNKNOWN, SyncErrorKind.classify(null))
    }

    @Test fun `user-facing copy is unchanged`() {
        assertEquals("You're offline", SyncErrorKind.OFFLINE.title)
        assertEquals("Couldn't reach BAJUS. Check your connection and try again.", SyncErrorKind.OFFLINE.message)
        assertEquals("BAJUS is busy", SyncErrorKind.BLOCKED.title)
        assertEquals("Couldn't load live rates", SyncErrorKind.UNKNOWN.title)
    }

    // ---- TargetAlert lifecycle -----------------------------------------------------------

    private fun alert(enabled: Boolean = true, recurring: Boolean = false, fired: Long? = null) = TargetAlert(
        id = 1, category = GoldCategory.GOLD_22K, condition = AlertCondition.BELOW_OR_EQUAL, targetPricePerVoriBdt = 200_000,
        label = "", isEnabled = enabled, isRecurring = recurring, lastTriggeredAtMillis = fired, createdAtMillis = 0
    )

    private val now = 1_000_000_000L

    @Test fun `lifecycle states`() {
        assertEquals(TargetAlertStatus.Armed, alert().status(now))
        assertEquals(TargetAlertStatus.Paused, alert(enabled = false).status(now))
        assertEquals(TargetAlertStatus.Hit(now - 5), alert(enabled = false, fired = now - 5).status(now))
        assertEquals(TargetAlertStatus.Paused, alert(enabled = false, recurring = true, fired = now - 5).status(now))
        assertEquals(
            TargetAlertStatus.CoolingDown(now - 5, now - 5 + RECURRING_COOLDOWN_MILLIS),
            alert(recurring = true, fired = now - 5).status(now)
        )
        assertEquals(TargetAlertStatus.Armed, alert(recurring = true, fired = now - RECURRING_COOLDOWN_MILLIS).status(now))
    }

    @Test fun `fires only when armed and the price crosses`() {
        assertTrue(alert().shouldFire(livePricePerVoriBdt = 199_000, nowMillis = now))
        assertTrue(alert().shouldFire(200_000, now)) // "to or below" includes the target
        assertFalse(alert().shouldFire(201_000, now))
        assertFalse(alert(enabled = false).shouldFire(199_000, now))
        assertFalse(alert(recurring = true, fired = now - 1).shouldFire(199_000, now)) // cooling down
        assertTrue(alert(recurring = true, fired = now - RECURRING_COOLDOWN_MILLIS).shouldFire(199_000, now))
    }

    @Test fun `firing - one-time switches off as Hit, recurring starts cooling down`() {
        val oneTime = alert().afterFiring(now)
        assertFalse(oneTime.isEnabled)
        assertEquals(TargetAlertStatus.Hit(now), oneTime.status(now))

        val recurring = alert(recurring = true).afterFiring(now)
        assertTrue(recurring.isEnabled)
        assertTrue(recurring.status(now) is TargetAlertStatus.CoolingDown)
    }

    @Test fun `re-arming a hit one-time alert clears the hit so it can fire again`() {
        val rearmed = alert(enabled = false, fired = now - 5).afterUserToggle(true)
        assertTrue(rearmed.isEnabled)
        assertNull(rearmed.lastTriggeredAtMillis)
        assertEquals(TargetAlertStatus.Armed, rearmed.status(now))
        // ...and pausing it later reads as Paused, not as an old hit.
        assertEquals(TargetAlertStatus.Paused, rearmed.afterUserToggle(false).status(now))
    }

    @Test fun `toggling a recurring alert keeps its cool-down`() {
        val cooling = alert(recurring = true, fired = now - 5)
        assertEquals(now - 5, cooling.afterUserToggle(false).afterUserToggle(true).lastTriggeredAtMillis)
    }

    // ---- Setup checklist -----------------------------------------------------------------

    @Test fun `setup steps go in order`() {
        assertEquals(SetupStep.NOTIFICATIONS, SetupStep.of(notificationsAllowed = false, backgroundChecksAllowed = false))
        assertEquals(SetupStep.NOTIFICATIONS, SetupStep.of(false, true))
        assertEquals(SetupStep.BACKGROUND_CHECKS, SetupStep.of(true, false))
        assertEquals(SetupStep.DONE, SetupStep.of(true, true))
    }
}
