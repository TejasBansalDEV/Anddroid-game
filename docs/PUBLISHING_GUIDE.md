# How to publish and earn

You already have a Google Play developer account. These are the remaining steps, in order.

## 1. Create your AdMob account

1. Go to <https://apps.admob.com> and sign up with your Google account.
2. Choose **Apps > Add app > Android**. When asked if it is on an app store, choose **No**.
3. Name it `Easy Puzzle Box`. Copy the **App ID** (it has a `~` in it).
4. Under **Ad units**, create three. Copy each **Ad unit ID** (they have a `/` in them).

| Create this type | Name it | Setting to choose |
|---|---|---|
| Banner | `banner` | Automatic refresh: Google optimised |
| Interstitial | `round-end` | Leave frequency capping off, the app does this itself |
| Rewarded | `more-help` | Reward amount 1, item `help` |

## 2. Put your IDs in the app

Open `ads.properties` in the main folder and replace the four test values with yours. Nothing else has to change.

- Debug builds always show test ads, whatever is in that file. That is on purpose.
- If you forget this step, the release build prints a warning. The app would work but earn nothing.

> **Never tap your own real ads, and never ask friends to.** Google detects it and closes the AdMob account, often
> for good. To try the app yourself, use a debug build, or add your phone under
> **AdMob > Settings > Test devices**.

### Check the ads on your own phone

Do this once before you upload anything. In Android Studio, connect your phone and press **Run**. That installs the
debug build, which shows Google's test ads. They are marked "Test Ad" and are safe to tap.

1. With the internet on, wait up to a minute on the home screen. A **banner** appears at the bottom.
2. Use up the hints in Water Sort and tap **Hint** again. The app offers a **reward video**. Watch it: you get the help.
3. Finish 4 rounds, for example the first 4 Water Sort levels. After the 4th, a **full-screen ad** appears, as long as
   the app has been open for a minute and you watched no reward video in the last 3 minutes. Close it: "Well done!"
   shows.
4. Switch on flight mode and play. No ads, and everything else works.

## 3. Finish the AdMob settings

- **Privacy & messaging**: create and publish the *European regulations* message, and the *US states* message. The
  app shows them by itself where the law needs them. Without the European message, players there see few or no ads.
- **Blocking controls > Sensitive categories**: older players are a favourite target of misleading ads. Block
  gambling, "get rich quick", dating, and drugs and supplements. This costs a little income and saves a lot of bad reviews.
- **Payments**: add your address and tax details. Google pays out once you have earned about US$100.

## 4. Decide on the name now

The app's permanent ID is `com.easypuzzlebox.games`. After the first upload it can **never** change. To use another
one, change `applicationId` in `app/build.gradle.kts` first. The visible name is `app_name` in
`app/src/main/res/values/strings.xml`. Search Google Play for the name before you commit to it.

## 5. Build the file for Google Play

1. Install [Android Studio](https://developer.android.com/studio) and open this folder.
2. Choose **Build > Generate Signed App Bundle or APK > Android App Bundle**.
3. Choose **Create new** for the key store. Save the file **outside** this folder and write down the passwords.
4. Pick **release** and press **Create**. The result is `app/release/app-release.aab`.

Keep the key file and its passwords in two safe places. Never put them on GitHub, this repository is public.

For each later update, raise `versionCode` in `app/build.gradle.kts` by one.

## 6. Fill in Google Play Console

Create the app as **Game**, **Free**. Text and pictures are ready: see [STORE_LISTING.md](STORE_LISTING.md) and the
`store` folder.

| Question | Answer |
|---|---|
| Privacy policy | `https://github.com/TejasBansalDEV/Anddroid-game/blob/main/docs/PRIVACY_POLICY.md` (works once this code is on the `main` branch) |
| Contains ads | Yes |
| App access | Everything is available without special access |
| Target audience | **18 and over** only. Choosing children brings much stricter ad rules |
| Advertising ID | Yes, used for advertising |
| Content rating | Fill in the form truthfully: no violence, no gambling, no user content |

**Data safety form.** The game itself sends nothing. AdMob does, so answer:

| Data type | Collected | Shared | Why |
|---|---|---|---|
| Approximate location (from the IP address) | Yes | Yes | Advertising, analytics, fraud prevention |
| App interactions | Yes | Yes | Advertising, analytics, fraud prevention |
| Crash logs and diagnostics | Yes | Yes | Advertising, analytics, fraud prevention |
| Device or other IDs | Yes | Yes | Advertising, analytics, fraud prevention |

Data is encrypted while it is sent: **Yes**. Check this against
[Google's own list](https://developers.google.com/admob/android/next-gen/privacy/play-data-disclosure) when you fill it in.

## 7. The 12 testers rule

If yours is a **personal** account made after 13 November 2023, Google wants a closed test first:

1. Upload the bundle under **Testing > Closed testing**.
2. Get at least **12 people** to join and stay in for **14 days in a row**. Invite 15 to 20, because some drop out.
3. Ask them to really play, then press **Apply for production**. Google usually answers within a week.

Family and friends aged 40 to 80 are ideal. Ask them what was hard to see or understand.
[Google's page about this rule](https://support.google.com/googleplay/android-developer/answer/14151465)

## 8. After it is live

1. In AdMob, open your app, choose **App settings** and link it to the Google Play listing. Ads are limited until then.
2. Set up **app-ads.txt**. You need a small website, and its address in your Play listing.
   [Google's instructions](https://support.google.com/admob/answer/9363762)
3. Wait a few weeks before changing anything about the ads.

## Tuning the ads

Everything is in `app/src/main/java/com/easypuzzlebox/games/ads/AdPolicy.kt`:

| Name | Now | Meaning |
|---|---|---|
| `LIGHT_ROUNDS` | 3 | How many first rounds are free of full-screen ads |
| `MIN_GAP_MS` | 3 minutes | Shortest time between two full-screen ads |
| `QUIET_AFTER_START_MS` | 1 minute | No full-screen ad this soon after opening the app |

Change one number at a time and compare the next two weeks in AdMob. Do not show full-screen ads during play or when a
round starts: Google Play removes apps for that.

## What to expect

- Income is roughly *daily players × ads each sees × price per ad*. The first number matters most, and with no
  advertising a new game usually gets few downloads. This is a crowded kind of game.
- Players in the US, UK, Canada and Australia usually bring in several times more per ad than players elsewhere.
- Playing offline earns nothing at that moment. It does keep people coming back, which is what earns later.
- Things that help most: good reviews, regular updates, and replying to every review.
