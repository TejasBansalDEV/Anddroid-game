package com.easypuzzlebox.games.ads

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** What the games need from advertising. Screens never talk to the ads SDK directly. */
interface Ads {
    /** True when a reward video can be shown right now. Always false offline. */
    val rewardReady: Boolean

    /** True where the law asks for a "change my privacy choices" button. */
    val privacyOptionsNeeded: Boolean

    /** Call once per finished round. May show a full-screen ad; [then] always runs, exactly once. */
    fun roundFinished(activity: Activity, then: () -> Unit)

    /** Shows a reward video. [done] gets true only when it was watched far enough. */
    fun showReward(activity: Activity, done: (earned: Boolean) -> Unit)

    fun showPrivacyOptions(activity: Activity)

    @Composable
    fun Banner(modifier: Modifier)
}
