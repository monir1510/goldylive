package com.example.domain.model

/**
 * The target-alert lifecycle, which the database stores implicitly as
 * `isEnabled` + `isRecurring` + `lastTriggeredAtMillis`.
 *
 * ```
 *            user switch off                     price crosses target
 *  Paused ◀───────────────── Armed ───────────────────────────────────┐
 *    │      user switch on     ▲                                      │
 *    └─────────────────────────┤                                      ├─ one-time ─▶ Hit (switched off by the app)
 *                              │ user switch on (re-arms, clears hit) │                  │
 *                              └──────────────────────────────────────┼──────────────────┘
 *                              ▲ 6 h pass                             │
 *                         CoolingDown ◀────────────── recurring ──────┘
 * ```
 * - One-time alerts fire once and switch themselves off ([Hit]). Switching one back on re-arms it.
 * - Recurring alerts stay on but stay quiet for [RECURRING_COOLDOWN_MILLIS] after each fire ([CoolingDown]).
 */
sealed interface TargetAlertStatus {
    /** On and waiting for the price to cross the target. */
    data object Armed : TargetAlertStatus

    /** Switched off by the user. */
    data object Paused : TargetAlertStatus

    /** A one-time alert that fired at [atMillis] and switched itself off. */
    data class Hit(val atMillis: Long) : TargetAlertStatus

    /** A recurring alert that fired at [firedAtMillis] and stays quiet until [untilMillis]. */
    data class CoolingDown(val firedAtMillis: Long, val untilMillis: Long) : TargetAlertStatus
}

const val RECURRING_COOLDOWN_MILLIS: Long = 6L * 60L * 60L * 1000L

/** Where this alert is in its lifecycle at [nowMillis]. */
fun TargetAlert.status(nowMillis: Long): TargetAlertStatus {
    val fired = lastTriggeredAtMillis
    return when {
        !isEnabled && !isRecurring && fired != null -> TargetAlertStatus.Hit(fired)
        !isEnabled -> TargetAlertStatus.Paused
        isRecurring && fired != null && nowMillis - fired < RECURRING_COOLDOWN_MILLIS ->
            TargetAlertStatus.CoolingDown(fired, fired + RECURRING_COOLDOWN_MILLIS)
        else -> TargetAlertStatus.Armed
    }
}

/** True when a sync at [nowMillis] with [livePricePerVoriBdt] should fire this alert. */
fun TargetAlert.shouldFire(livePricePerVoriBdt: Long, nowMillis: Long): Boolean =
    status(nowMillis) == TargetAlertStatus.Armed &&
        condition.matches(livePricePerVoriBdt, targetPricePerVoriBdt)

/** The alert after it fires: one-time alerts switch off, recurring ones start their cool-down. */
fun TargetAlert.afterFiring(nowMillis: Long): TargetAlert =
    copy(isEnabled = isRecurring, lastTriggeredAtMillis = nowMillis)

/**
 * The alert after the user flips its switch. Switching a fired one-time alert back on re-arms it,
 * which clears the hit so it can fire again (the hit stays in the alert log).
 */
fun TargetAlert.afterUserToggle(enabled: Boolean): TargetAlert = when {
    enabled && !isRecurring -> copy(isEnabled = true, lastTriggeredAtMillis = null)
    else -> copy(isEnabled = enabled)
}
