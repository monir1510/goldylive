package com.example.ui

import androidx.compose.runtime.saveable.Saver
import com.example.domain.model.GoldCategory

/**
 * Setup checklist state machine. Steps go in order, one banner at a time:
 * NOTIFICATIONS (no permission) → BACKGROUND_CHECKS (battery optimisation on) → DONE.
 * Both facts are re-read on every resume, so granting in system Settings moves the step forward.
 */
enum class SetupStep {
    NOTIFICATIONS,
    BACKGROUND_CHECKS,
    DONE;

    companion object {
        fun of(notificationsAllowed: Boolean, backgroundChecksAllowed: Boolean): SetupStep = when {
            !notificationsAllowed -> NOTIFICATIONS
            !backgroundChecksAllowed -> BACKGROUND_CHECKS
            else -> DONE
        }
    }
}

/**
 * Which modal bottom sheet is open. At most one, by construction (it used to be two nullable
 * variables that could both be set). Survives rotation and process death via [Saver].
 */
sealed interface ActiveSheet {
    data object None : ActiveSheet
    data class NewTarget(val category: GoldCategory) : ActiveSheet
    data class Calculator(val category: GoldCategory) : ActiveSheet

    companion object {
        val Saver: Saver<ActiveSheet, String> = Saver(
            save = {
                when (it) {
                    None -> ""
                    is NewTarget -> "target:${it.category.id}"
                    is Calculator -> "calc:${it.category.id}"
                }
            },
            restore = { s ->
                val (kind, id) = s.split(":", limit = 2).let { p -> p[0] to p.getOrNull(1) }
                val category = id?.let { GoldCategory.fromId(it) }
                when {
                    category == null -> None
                    kind == "target" -> NewTarget(category)
                    kind == "calc" -> Calculator(category)
                    else -> None
                }
            }
        )
    }
}
