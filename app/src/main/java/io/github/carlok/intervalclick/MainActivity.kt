package io.github.carlok.intervalclick

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import io.github.carlok.intervalclick.data.SettingsRepository
import io.github.carlok.intervalclick.ui.IntervalClickApp
import io.github.carlok.intervalclick.ui.theme.IntervalClickTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = SettingsRepository(applicationContext)
        setContent {
            IntervalClickTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    IntervalClickApp(repository)
                }
            }
        }
    }
}
