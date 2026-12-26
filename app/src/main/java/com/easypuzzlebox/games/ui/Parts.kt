package com.easypuzzlebox.games.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easypuzzlebox.games.R

@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Palette.brand,
    @DrawableRes icon: Int? = null,
    filled: Boolean = true,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(color) else Modifier.border(2.dp, color, shape))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (filled) Color.White else color
        if (icon != null) {
            Icon(painterResource(icon), null, Modifier.size(28.dp), tint = ink)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = ink, textAlign = TextAlign.Center)
    }
}

/** A help button under the board. [left] is how many free uses remain; at 0 it offers a video instead. */
@Composable
fun RowScope.HelperButton(
    @DrawableRes icon: Int,
    label: String,
    color: Color,
    onClick: () -> Unit,
    left: Int? = null,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .weight(1f)
            .clip(shape)
            .background(if (active) color else Palette.card)
            .border(2.dp, if (active) color else Palette.line, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 64.dp),
    ) {
        val ink = if (active) Color.White else color
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 4.dp, vertical = 6.dp).alpha(if (enabled) 1f else 0.4f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), null, Modifier.size(28.dp), tint = ink)
                if (left != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.size(24.dp).background(if (left > 0) color else Palette.brand, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (left > 0) {
                            Text("$left", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        } else {
                            Icon(painterResource(R.drawable.ic_play), stringResource(R.string.watch_video), Modifier.size(18.dp), tint = Color.White)
                        }
                    }
                }
            }
            Text(
                label, style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else Palette.ink,
                maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 15.sp),
            )
        }
    }
}

@Composable
fun RoundIcon(@DrawableRes icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Palette.brand) {
    Box(
        modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Palette.card)
            .border(2.dp, Palette.line, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(icon), description, Modifier.size(30.dp), tint = color) }
}

/** The frame every game shares: title on top, board in the middle, helpers below. */
@Composable
fun GameFrame(
    title: String,
    subtitle: String,
    color: Color,
    onHome: () -> Unit,
    onHelp: () -> Unit,
    helpers: @Composable RowScope.() -> Unit,
    overlay: @Composable () -> Unit = {},
    board: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(R.drawable.ic_home, stringResource(R.string.home), onHome, color = color)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.softInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val help = stringResource(R.string.how_to_play)
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Palette.card)
                        .border(2.dp, Palette.line, CircleShape)
                        .clickable(role = Role.Button, onClick = onHelp)
                        .semantics { contentDescription = help },
                    contentAlignment = Alignment.Center,
                ) { Text("?", style = MaterialTheme.typography.headlineMedium, color = color) }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), content = board)
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = helpers,
            )
        }
        overlay()
    }
}

/** A card over a dimmed screen. Taps outside do nothing, so nobody loses it by accident. */
@Composable
fun OverlayCard(title: String, text: String? = null, onBack: () -> Unit, buttons: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99201C18))
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Palette.card)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, color = Palette.ink, textAlign = TextAlign.Center)
            if (text != null) {
                Spacer(Modifier.height(10.dp))
                Text(text, style = MaterialTheme.typography.bodyLarge, color = Palette.ink, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(22.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), content = buttons)
        }
    }
}

@Composable
fun HelpCard(lines: List<String>, color: Color, onClose: () -> Unit) {
    OverlayCard(stringResource(R.string.how_to_play), onBack = onClose) {
        lines.forEachIndexed { i, line ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Text(line, style = MaterialTheme.typography.bodyLarge, color = Palette.ink)
            }
        }
        Spacer(Modifier.height(4.dp))
        BigButton(stringResource(R.string.got_it), onClose, color = color)
    }
}

/** Remembers which "watch a video" question is open and hands out what was promised. */
@Stable
class RewardOffer {
    var text by mutableStateOf<String?>(null)
        private set
    private var grant: () -> Unit = {}

    fun ask(text: String, grant: () -> Unit) {
        this.text = text
        this.grant = grant
    }

    fun close() {
        text = null
    }

    fun give() {
        close()
        grant()
    }
}

/** Asks first, always. Offline it says so plainly instead of showing a button that cannot work. */
@Composable
fun RewardCard(offer: RewardOffer) {
    val text = offer.text ?: return
    val ads = LocalAds.current
    var unavailable by remember(text) { mutableStateOf(!ads.rewardReady) }
    if (unavailable) {
        OverlayCard(stringResource(R.string.no_video_title), stringResource(R.string.no_video_text), onBack = offer::close) {
            BigButton(stringResource(R.string.ok), offer::close)
        }
    } else {
        OverlayCard(stringResource(R.string.reward_title), text, onBack = offer::close) {
            WatchButton(
                stringResource(R.string.watch_video),
                onEarned = offer::give,
                onSkipped = offer::close,
                onUnavailable = { unavailable = true },
            )
            BigButton(stringResource(R.string.no_thanks), offer::close, filled = false)
        }
    }
}

@Composable
fun WatchButton(
    text: String,
    onEarned: () -> Unit,
    onSkipped: () -> Unit,
    onUnavailable: () -> Unit,
) {
    val ads = LocalAds.current
    val activity = LocalActivity.current
    var busy by remember { mutableStateOf(false) }
    BigButton(text, icon = R.drawable.ic_play, onClick = {
        if (busy) return@BigButton
        if (activity == null || !ads.rewardReady) return@BigButton onUnavailable()
        busy = true
        ads.showReward(activity) { earned ->
            busy = false
            if (earned) onEarned() else onSkipped()
        }
    })
}
