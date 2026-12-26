package com.easypuzzlebox.games

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.easypuzzlebox.games.ads.Ads
import com.easypuzzlebox.games.data.Effects
import com.easypuzzlebox.games.data.Game
import com.easypuzzlebox.games.data.Store
import com.easypuzzlebox.games.ui.PuzzleBox
import com.easypuzzlebox.games.ui.PuzzleTheme
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Stands in for AdMob, so the tests can be "online" or "offline" at will. */
class FakeAds : Ads {
    override var rewardReady by mutableStateOf(true)
    override var privacyOptionsNeeded by mutableStateOf(false)
    var rounds = 0
    var videos = 0

    override fun roundFinished(activity: Activity, then: () -> Unit) {
        rounds++
        then()
    }

    override fun showReward(activity: Activity, done: (Boolean) -> Unit) {
        videos++
        done(true)
    }

    override fun showPrivacyOptions(activity: Activity) = Unit

    @Composable
    override fun Banner(modifier: Modifier) {
        if (rewardReady) Box(modifier.fillMaxWidth().height(60.dp).background(Color(0xFFDDE3EA)), contentAlignment = Alignment.Center) { Text("Test ad") }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
abstract class ScreenTestBase {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    val ads = FakeAds()
    lateinit var store: Store

    @Before fun prepare() {
        rule.activity.getSharedPreferences("puzzle_box", Context.MODE_PRIVATE).edit().clear().commit()
        store = Store(rule.activity)
    }

    fun start(helpSeen: Boolean = true) {
        if (helpSeen) Game.entries.forEach(store::helpSeen)
        val effects = Effects(rule.activity, store)
        rule.setContent { PuzzleTheme(store, ads, effects) { PuzzleBox() } }
    }

    fun tapText(text: String) = rule.onNodeWithText(text).performClick()
    fun tapTag(tag: String) = rule.onNodeWithTag(tag).performClick()
    fun waitForTag(tag: String) = rule.waitUntil(10_000) { rule.onAllNodesWithTagExist(tag) }
    fun waitForText(text: String) = rule.waitUntil(10_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    fun has(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    fun shoot(name: String) {
        rule.waitForIdle()
        val file = File(System.getProperty("screenshots.dir") ?: "build/screenshots", "$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTagExist(tag: String) =
    onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
