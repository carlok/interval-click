package io.github.carlok.intervalclick.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.carlok.intervalclick.data.Settings
import io.github.carlok.intervalclick.service.ClickService

@Composable
fun MainScreen(
    settings: Settings,
    running: Boolean,
    secondsToNextClick: Double,
    secondsPlayed: Double,
    onSettingsChange: (Settings) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val context = LocalContext.current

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
                text = "Interval Click",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpenSettings) { Text("Settings") }
            TextButton(onClick = onOpenAbout) { Text("About") }
        }

        // The countdown is the screen: one number, readable across a room. While stopped it shows
        // the interval that is about to be used, so the control and the display never disagree.
        Text(
            text = formatCountdown(
                if (running) secondsToNextClick else settings.intervalSeconds.toDouble(),
            ),
            style = MaterialTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = when {
                running -> "next click · ${formatInterval(settings.intervalSeconds)} interval · " +
                    "played ${formatCountdown(secondsPlayed)}"
                else -> "every ${formatInterval(settings.intervalSeconds)} · stopped"
            },
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = {
                if (running) ClickService.stop(context) else ClickService.start(context, settings)
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            Text(if (running) "Stop" else "Start", style = MaterialTheme.typography.titleMedium)
        }

        HorizontalDivider()

        NumberField(
            label = "Interval (seconds, ${Settings.MIN_INTERVAL_SECONDS}–${Settings.MAX_INTERVAL_SECONDS})",
            value = settings.intervalSeconds,
            range = Settings.MIN_INTERVAL_SECONDS..Settings.MAX_INTERVAL_SECONDS,
            onValue = { onSettingsChange(settings.copy(intervalSeconds = it)) },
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

        NumberField(
            label = "Auto-stop after minutes (0 = no limit)",
            value = settings.autoStopMinutes,
            range = Settings.MIN_AUTO_STOP_MINUTES..Settings.MAX_AUTO_STOP_MINUTES,
            onValue = { onSettingsChange(settings.copy(autoStopMinutes = it)) },
        )

        Spacer(Modifier.height(24.dp))
    }
}
