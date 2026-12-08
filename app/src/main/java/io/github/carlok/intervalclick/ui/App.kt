package io.github.carlok.intervalclick.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import io.github.carlok.intervalclick.data.Settings
import io.github.carlok.intervalclick.data.SettingsRepository
import io.github.carlok.intervalclick.state.Playback
import kotlinx.coroutines.launch

enum class Screen { Main, Settings, About }

@Composable
fun IntervalClickApp(repository: SettingsRepository) {
    val stored by repository.settings.collectAsState(initial = Settings.DEFAULT)
    val running by Playback.running.collectAsState()
    val secondsToNextClick by Playback.secondsToNextClick.collectAsState()
    val secondsPlayed by Playback.secondsPlayed.collectAsState()
    var screen by rememberSaveable { mutableStateOf(Screen.Main) }
    val scope = rememberCoroutineScope()

    // Editing a control persists immediately; there is no Save button to forget. The service gets
    // the settings at the moment playback starts, so changing them mid-run takes effect on the next
    // Start rather than mutating audio that is already playing.
    fun update(settings: Settings) {
        scope.launch { repository.save(settings) }
    }

    RequestNotificationPermissionOnFirstRun()

    when (screen) {
        Screen.Main -> MainScreen(
            settings = stored,
            running = running,
            secondsToNextClick = secondsToNextClick,
            secondsPlayed = secondsPlayed,
            onSettingsChange = ::update,
            onOpenSettings = { screen = Screen.Settings },
            onOpenAbout = { screen = Screen.About },
        )

        Screen.Settings -> SettingsScreen(
            settings = stored,
            onSettingsChange = ::update,
            onReset = { scope.launch { repository.reset() } },
            onBack = { screen = Screen.Main },
        )

        Screen.About -> AboutScreen(onBack = { screen = Screen.Main })
    }
}

/**
 * Android 13+ hides the notification until the user allows it, which for a foreground service means
 * an invisible but running app. Asking once on first launch is the honest moment: the very next
 * action in the app is starting playback.
 */
@Composable
private fun RequestNotificationPermissionOnFirstRun() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { },
    )
    val granted = remember {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }
    LaunchedEffect(granted) {
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
