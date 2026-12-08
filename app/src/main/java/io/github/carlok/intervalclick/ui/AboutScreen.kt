package io.github.carlok.intervalclick.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.carlok.intervalclick.BuildConfig

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    // Links go through ACTION_VIEW: the app never renders a page itself, so a broken or hostile
    // site cannot become part of this process.
    fun open(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onBack) { Text("Back") }
        }

        Text(AboutInfo.APP_NAME, style = MaterialTheme.typography.headlineSmall)
        Text(AboutInfo.TAGLINE, style = MaterialTheme.typography.bodyMedium)

        Text(
            "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
        )
        Text("Built ${BuildConfig.BUILD_DATE} · commit ${BuildConfig.COMMIT_HASH}",
            style = MaterialTheme.typography.bodySmall)
        Text(
            "© ${BuildConfig.BUILD_DATE.take(4)} ${AboutInfo.COPYRIGHT_HOLDER}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text("${AboutInfo.AUTHOR} · ${AboutInfo.LICENSE_NAME}", style = MaterialTheme.typography.bodySmall)

        HorizontalDivider()

        LinkRow("Website", AboutInfo.WEBSITE) { open(AboutInfo.WEBSITE) }
        LinkRow("GitHub", AboutInfo.GITHUB_PROFILE) { open(AboutInfo.GITHUB_PROFILE) }
        LinkRow("Source", AboutInfo.REPOSITORY) { open(AboutInfo.REPOSITORY) }
        LinkRow("Issues", AboutInfo.ISSUE_TRACKER) { open(AboutInfo.ISSUE_TRACKER) }
        LinkRow("Licence (${AboutInfo.LICENSE_NAME})", AboutInfo.LICENSE_URL) {
            open(AboutInfo.LICENSE_URL)
        }

        HorizontalDivider()

        Text("Privacy", style = MaterialTheme.typography.titleSmall)
        AboutInfo.PRIVACY_STATEMENT.forEach { line ->
            Text("• $line", style = MaterialTheme.typography.bodySmall)
        }

        HorizontalDivider()

        Text("Third-party libraries", style = MaterialTheme.typography.titleSmall)
        AboutInfo.LIBRARIES.forEach { library ->
            Text(
                "${library.name} — ${library.license}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            "Full licence texts ship with the app's dependencies and are listed in the repository.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun LinkRow(label: String, url: String, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            url,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
