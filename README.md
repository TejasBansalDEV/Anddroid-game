# Easy Puzzle Box

Four calm puzzle games in one Android app, made for players aged 40 to 80:

- **Water Sort**: pour until every tube holds one colour
- **Sudoku**: easy, medium and hard
- **Tile Match**: find three alike before the tray is full
- **Block Puzzle**: fill rows and columns, play as long as the pieces fit

Every game is endless, because the levels are made on the phone. All of them work without the internet. The
app is free and earns money with ads, which show only when the phone is online.

**Want to publish it? Start with [docs/PUBLISHING_GUIDE.md](docs/PUBLISHING_GUIDE.md).**

## Made for older eyes and hands

- Large text in Atkinson Hyperlegible, a typeface designed for people with low vision
- Dark text on warm paper, big buttons, one-finger play, no timers
- Water colours can carry shapes too, for people who find colours hard to tell apart (off by default, in Settings)
- Block pieces can be dragged, or tapped and then placed with a second tap
- Every move is saved at once: a phone call never costs anyone their game
- Labels for TalkBack, Android's screen reader

## How the app earns

| Ad | When | Works offline |
|---|---|---|
| Banner | Always at the bottom, apart from the buttons | No |
| Full screen | Only after a finished round, at most one every 3 minutes | No |
| Reward video | Only when the player asks for more help or a second chance | No |

A new player's first 3 rounds are **Light** (no full-screen ads). After that the app is **Balanced**. The
numbers are in [`AdPolicy.kt`](app/src/main/java/com/easypuzzlebox/games/ads/AdPolicy.kt), and your AdMob IDs go
in [`ads.properties`](ads.properties).

## Building

Open the folder in Android Studio and press Run. Or, with the Android SDK installed:

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:testDebugUnitTest
```

The tests play all four games by touch, prove that hundreds of generated levels can be won, and write pictures
of every screen to `app/build/screenshots`.

## Where things are

| Folder in `app/src/main/java/com/easypuzzlebox/games` | What it holds |
|---|---|
| `water`, `sudoku`, `tiles`, `blocks` | One game each: `...Game.kt` has the rules, `...Screen.kt` the screen |
| `ads` | When ads may show, and the only code that talks to AdMob |
| `data` | Saved progress, settings and sounds |
| `ui` | Look and feel, home, settings, shared buttons and pop-ups |

All text is in `app/src/main/res/values/strings.xml`. To add a language, copy that file to `values-hi`,
`values-es` and so on, and translate it.

The font is licensed under the SIL Open Font License, see `docs/licenses`. The button icons are Google's Material
Icons (Apache License 2.0). Pictures, sounds and the app icon were made for this app.
