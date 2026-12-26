package com.easypuzzlebox.games.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.easypuzzlebox.games.BuildConfig
import com.easypuzzlebox.games.R

const val PRIVACY_POLICY_URL = "https://github.com/TejasBansalDEV/Anddroid-game/blob/main/docs/PRIVACY_POLICY.md"

@Composable
fun SettingsScreen(onHome: () -> Unit) {
    val store = LocalStore.current
    val ads = LocalAds.current
    val activity = LocalActivity.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(R.drawable.ic_home, stringResource(R.string.home), onHome)
                Text(
                    stringResource(R.string.settings), Modifier.padding(start = 16.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium, color = Palette.brand,
                )
            }
            Column {
                Choice(stringResource(R.string.sound), store.sound) { store.sound = it }
                HorizontalDivider(color = Palette.line)
                Choice(stringResource(R.string.vibration), store.vibration) { store.vibration = it }
                HorizontalDivider(color = Palette.line)
                Choice(stringResource(R.string.symbols), store.symbols) { store.symbols = it }
            }
            Text(stringResource(R.string.offline_note), style = MaterialTheme.typography.bodyMedium, color = Palette.softInk)
            if (ads.privacyOptionsNeeded && activity != null) {
                BigButton(stringResource(R.string.privacy_choices), { ads.showPrivacyOptions(activity) }, filled = false)
            }
            BigButton(stringResource(R.string.privacy_policy), filled = false, onClick = {
                try {
                    activity?.startActivity(Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri()))
                } catch (_: ActivityNotFoundException) {
                    // No browser on this phone: nothing useful to do.
                }
            })
            Text(
                stringResource(R.string.version_n, BuildConfig.VERSION_NAME), Modifier.padding(bottom = 16.dp),
                style = MaterialTheme.typography.bodyMedium, color = Palette.softInk,
            )
        }
    }
}

@Composable
private fun Choice(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value, role = Role.Switch, onValueChange = onChange)
            .defaultMinSize(minHeight = 64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = value, onCheckedChange = null)
    }
}
