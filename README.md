# LogoApp

A German-language Android tablet app in which children aged 3–6 with speech and
language difficulties practise through short, playful exercises, together with an
adult. It is meant to support speech therapy, not to replace it.

**Games so far**
- **Hör genau!** – the app says a word, the child taps the matching one of two
  similar-sounding pictures (*Kanne / Tanne*).
- **Was ist das?** – a picture appears, the child names it. The app listens
  (offline speech recognition) or an adult judges with ✓ / ↻; see the parent area.
- **Silben-Trommel** – the app says a word, the child drums once per syllable.

The app works fully offline, has no internet permission and stores no recordings.
The microphone is only used during „Was ist das?“ (and the microphone test in the
parent area); speech is recognised on the tablet.
Design, plans and decisions: [`docs/DESIGN.md`](docs/DESIGN.md).
Picture credits: [`docs/ASSETS.md`](docs/ASSETS.md).

## Install on a tablet
1. Open **[Releases › Neueste Version](../../releases/latest)** (also linked on the right-hand
   side of the repository's front page) and download `LogoApp-build-….apk`. Every push to
   `main` replaces it with a fresh build. (Each build is also available as an artifact at
   the bottom of its run under **Actions › Build**; that needs a GitHub login.)
2. Open the APK on the tablet, e.g. directly in the tablet's browser (allow installing
   apps from this source when asked).
3. Make sure a German text-to-speech voice is installed. The parent area
   (hold the gear on the start screen for 3 seconds) checks this.

## Build
Requirements: JDK 21 and the Android SDK with platform `android-37.2`. The first build
downloads the German speech model (about 46 MB) from alphacephei.com and checks its
checksum.

```bash
./gradlew assembleDebug testDebugUnitTest :core:model:test
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
`:app:testDebugUnitTest` also renders screenshots of the main screens to
`app/build/outputs/roborazzi/`.

## Adding a game
1. Create a module under `game/` (see `game/hoer-genau` as an example) and add it to
   `settings.gradle.kts` and `app/build.gradle.kts`.
2. Implement `GameModule` (`core/game`).
3. Register it in `app/src/main/kotlin/de/logoapp/GameRegistry.kt`.

Words and pictures are data, not code: see
`core/content/src/main/assets/content/pack.json`.
