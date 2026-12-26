package com.easypuzzlebox.games

import android.app.Application
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.easypuzzlebox.games.ads.AdMobAds
import com.easypuzzlebox.games.ads.Ads
import com.easypuzzlebox.games.data.Effects
import com.easypuzzlebox.games.data.Store
import com.easypuzzlebox.games.ui.PuzzleBox
import com.easypuzzlebox.games.ui.PuzzleTheme

class PuzzleApp : Application() {
    lateinit var store: Store
        private set
    lateinit var ads: Ads
        private set
    lateinit var effects: Effects
        private set

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        ads = AdMobAds(this, store)
        effects = Effects(this, store)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always light, also when the phone is in dark mode.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        super.onCreate(savedInstanceState)
        val app = application as PuzzleApp
        setContent {
            PuzzleTheme(app.store, app.ads, app.effects) { PuzzleBox() }
        }
    }
}
