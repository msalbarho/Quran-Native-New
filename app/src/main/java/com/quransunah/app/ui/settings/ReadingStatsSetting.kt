package com.quransunah.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.ReadingStats
import com.quransunah.app.core.localEpochDay

@Composable
internal fun ReadingStatsSetting(
    stats: ReadingStats,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val today = localEpochDay()
    CompactSettingsLink(
        stringResource(R.string.reading_stats) + " · " + EasternArabic.format(stats.currentStreak(today)),
        { open = true },
        modifier = modifier,
    )
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.reading_stats)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(
                            R.string.reading_stats_summary,
                            EasternArabic.format(stats.currentStreak(today)),
                            EasternArabic.format(stats.totalDays),
                            EasternArabic.format(stats.pageTurns),
                        ),
                    )
                    Text(stringResource(R.string.reading_stats_hint))
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}
