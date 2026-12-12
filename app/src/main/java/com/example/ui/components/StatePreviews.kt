package com.example.ui.components

import com.example.domain.model.SyncErrorKind
import com.example.domain.model.SyncFailure
import com.example.domain.model.SyncStatus
import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.ui.theme.GoldThemeMode
import com.example.ui.theme.SonarDorTheme
import com.example.ui.theme.Spacing

/** Light + dark at font scale 1.0 and 1.5, as required by the UI spec. */
@Preview(name = "Light 1.0x", fontScale = 1.0f, showBackground = true)
@Preview(name = "Light 1.5x", fontScale = 1.5f, showBackground = true)
@Preview(name = "Dark 1.0x", fontScale = 1.0f, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Dark 1.5x", fontScale = 1.5f, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
annotation class ThemeAndFontPreviews

@Composable
private fun PreviewFrame(mode: GoldThemeMode, content: @Composable () -> Unit) {
    SonarDorTheme(themeMode = mode) {
        Surface {
            Column(
                modifier = Modifier.padding(Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.s)
            ) { content() }
        }
    }
}

@ThemeAndFontPreviews
@Composable
private fun StatusPillStatesPreview() {
    PreviewFrame(GoldThemeMode.SYSTEM) {
        val offline = SyncFailure(SyncErrorKind.OFFLINE, "Unable to resolve host")
        GoldStatusPill(SyncStatus.FirstLoad)
        GoldStatusPill(SyncStatus.Live(0L))
        GoldStatusPill(SyncStatus.Cached(offline, 0L))
        GoldStatusPill(SyncStatus.Unavailable(offline))
        GoldStatusPill(SyncStatus.NotSynced)
    }
}

@ThemeAndFontPreviews
@Composable
private fun TrendBadgePreview() {
    PreviewFrame(GoldThemeMode.SYSTEM) {
        TrendBadge(deltaBdt = 2000, percent = 0.9)
        TrendBadge(deltaBdt = -3000, percent = -1.35)
        TrendBadge(deltaBdt = 0)
    }
}
