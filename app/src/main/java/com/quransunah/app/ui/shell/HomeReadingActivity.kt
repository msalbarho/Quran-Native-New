package com.quransunah.app.ui.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.ReadingStats
import com.quransunah.app.domain.model.PlaybackDomain
import com.quransunah.app.domain.model.PlaybackProgress
import com.quransunah.app.ui.theme.LuxCard

@Composable
internal fun HomeReadingActivity(progress: PlaybackProgress, stats: ReadingStats, today: Long, onListen: () -> Unit, daily: com.quransunah.app.core.DailyAyah?, onDaily: () -> Unit) {
    var statsOpen by remember { mutableStateOf(false) }
    var dailyOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (progress.domain == PlaybackDomain.SURAH || progress.domain == PlaybackDomain.AYAH) {
            LuxCard(Modifier.weight(1f).clickable(role = Role.Button, onClick = onListen)) {
                Text(stringResource(R.string.continue_listening, EasternArabic.format(progress.surah)),
                    modifier = Modifier.heightIn(min = 48.dp).padding(10.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        if (daily != null) LuxCard(Modifier.weight(1f).clickable(role = Role.Button) { dailyOpen = true }) {
            Text(stringResource(R.string.daily_ayah), modifier = Modifier.heightIn(min = 48.dp).padding(10.dp),
                style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
        }
        LuxCard(Modifier.weight(1f).clickable(role = Role.Button) { statsOpen = true }) {
            Text(stringResource(R.string.reading_stats) + " · " + EasternArabic.format(stats.currentStreak(today)),
                modifier = Modifier.heightIn(min = 48.dp).padding(10.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
        }
    }
    if (dailyOpen && daily != null) AlertDialog(onDismissRequest = { dailyOpen = false },
        title = { Text(stringResource(R.string.daily_ayah)) },
        text = { Column(Modifier.heightIn(max = 360.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(daily.text, style = MaterialTheme.typography.titleLarge)
            Text(EasternArabic.format(daily.ref.surah) + " : " + EasternArabic.format(daily.ref.ayah))
        } },
        confirmButton = { TextButton(onClick = { dailyOpen = false; onDaily() }) { Text(stringResource(R.string.daily_ayah_open)) } },
        dismissButton = { TextButton(onClick = { dailyOpen = false }) { Text(stringResource(R.string.close)) } })
    if (statsOpen) AlertDialog(onDismissRequest = { statsOpen = false },
        title = { Text(stringResource(R.string.reading_stats)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.reading_stats_summary, EasternArabic.format(stats.currentStreak(today)),
                EasternArabic.format(stats.totalDays), EasternArabic.format(stats.pageTurns)))
            Text(stringResource(R.string.reading_stats_hint))
        } },
        confirmButton = { TextButton(onClick = { statsOpen = false }) { Text(stringResource(R.string.close)) } })
}
