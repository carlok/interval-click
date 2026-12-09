package io.github.carlok.intervalclick.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.carlok.intervalclick.data.Settings

@Composable
fun SettingsScreen(
    settings: Settings,
    onSettingsChange: (Settings) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onBack) { Text("Back") }
        }

        Text(
            text = "Every change is saved as you make it, and applies the next time you press Start.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        HorizontalDivider()

        NumberField(
            label = "Interval in seconds",
            value = settings.intervalSeconds,
            range = Settings.MIN_INTERVAL_SECONDS..Settings.MAX_INTERVAL_SECONDS,
            onValue = { onSettingsChange(settings.copy(intervalSeconds = it)) },
        )
        Text(
            text = "Currently every ${formatInterval(settings.intervalSeconds)}.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IntervalPresets(
            current = settings.intervalSeconds,
            onPick = { onSettingsChange(settings.copy(intervalSeconds = it)) },
        )

        LabelledSlider(
            label = "Pitch",
            value = settings.pitchHz,
            range = Settings.MIN_PITCH_HZ..Settings.MAX_PITCH_HZ,
            valueText = "${settings.pitchHz.toInt()} Hz",
            onValue = { onSettingsChange(settings.copy(pitchHz = it)) },
        )

        LabelledSlider(
            label = "Volume",
            value = settings.volume,
            range = 0f..1f,
            valueText = "${(settings.volume * 100).toInt()} %",
            onValue = { onSettingsChange(settings.copy(volume = it)) },
        )

        ToggleRow(
            label = "Double click",
            explanation = "Two clicks 120 ms apart at each interval.",
            checked = settings.doubleClick,
            onChecked = { onSettingsChange(settings.copy(doubleClick = it)) },
        )

        ToggleRow(
            label = "Flash screen on click",
            explanation = "Blink the screen at each click while the app is open.",
            checked = settings.flashOnClick,
            onChecked = { onSettingsChange(settings.copy(flashOnClick = it)) },
        )

        NumberField(
            label = "Auto-stop after minutes (0 = no limit)",
            value = settings.autoStopMinutes,
            range = Settings.MIN_AUTO_STOP_MINUTES..Settings.MAX_AUTO_STOP_MINUTES,
            onValue = { onSettingsChange(settings.copy(autoStopMinutes = it)) },
        )

        HorizontalDivider()

        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
            Text("Reset to defaults")
        }
        Text(
            text = "Defaults: every ${formatInterval(Settings.DEFAULT_INTERVAL_SECONDS)}, " +
                "${Settings.DEFAULT_PITCH_HZ.toInt()} Hz, " +
                "${(Settings.DEFAULT_VOLUME * 100).toInt()} %, no double click, screen flash on, no auto-stop.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
