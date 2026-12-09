package io.github.carlok.intervalclick.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

    // Screen blink, like the web version: a white flash that fades in 350 ms at every click and
    // once at Start (the first click plays at frame 0). A click is seen as the countdown jumping
    // back up, because the countdown is derived from the audio frames. It leads the speaker by
    // the audio buffer, a fraction of a second.
    val flash = remember { Animatable(0f) }
    var clickTick by remember { mutableIntStateOf(0) }
    var previousCountdown by remember { mutableDoubleStateOf(Double.NaN) }
    LaunchedEffect(secondsToNextClick, running) {
        val before = previousCountdown
        previousCountdown = if (running) secondsToNextClick else Double.NaN
        if (running && (before.isNaN() || secondsToNextClick > before + 0.5)) clickTick++
    }
    val flashEnabled by rememberUpdatedState(settings.flashOnClick)
    LaunchedEffect(clickTick) {
        if (clickTick > 0 && flashEnabled) {
            flash.snapTo(0.85f)
            flash.animateTo(0f, tween(durationMillis = 350))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menuOpen = true }) { HamburgerIcon() }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        onClick = {
                            menuOpen = false
                            onOpenSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("About") },
                        onClick = {
                            menuOpen = false
                            onOpenAbout()
                        },
                    )
                }
            }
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
                    "played ${formatElapsed(secondsPlayed)}"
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
            colors = if (running) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                )
            } else {
                ButtonDefaults.buttonColors()
            },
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

        Spacer(Modifier.height(24.dp))
    }
    // Drawn above everything, never touchable: the alpha is read in the layer, so a flash does
    // not recompose the screen.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = flash.value }
            .background(Color.White),
    )
    }
}

/** Three bars, drawn here so the app needs no icon library for one glyph. */
@Composable
private fun HamburgerIcon() {
    val color = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .size(24.dp)
            .semantics { contentDescription = "Menu" },
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(2.dp)
                    .background(color),
            )
        }
    }
}
