# LogoApp – Design (Draft v0.3)

A German-language Android tablet app in which children with speech and language
impairments practise through short, playful exercises. It is meant to support
speech therapy (Logopädie), not to replace it.

> **Note:** this draft is written from a software perspective. The choice of
> exercises, word lists and feedback should be reviewed with a speech and
> language therapist (Logopädin/Logopäde) before the app is used with children.

---

## 1. Goals and non-goals

**Goals**
- Short, motivating practice sessions (about 5–10 minutes) for children aged
  3–6, at home with a parent or in a therapy session. The children may have
  speech and language difficulties and cannot read; an adult is always present
  and can read the text meant for adults.
- Easy to use without reading: every instruction is spoken, and every control is
  a large picture or icon.
- Modular: a game is a self-contained plug-in, and new games and word lists can
  be added without touching the core.
- Private by design: no account, no cloud, no tracking. Audio never leaves the
  device.

**Non-goals (for now)**
- Diagnosis, or any claim of therapeutic effect. This keeps the app clear of the
  EU medical-device rules (MDR) and should be kept in mind when writing the app
  description.
- Precise, sound-level grading of pronunciation (see §4.3).
- Languages other than German, phones, iOS.

## 2. Target platform

| | |
|---|---|
| Device | Android tablets, landscape; reference device Samsung Galaxy Tab S7+ (12.4", Android 10 → 13) |
| `minSdk` | 29 (Android 10) |
| `compileSdk` / `targetSdk` | 37.2 / 36 |
| Language | Kotlin |
| UI | Jetpack Compose with a custom, child-friendly theme |
| Other | Coroutines/Flow, ViewModel. Kept deliberately small for now: games are registered in a plain list (no DI framework), settings live in SharedPreferences, navigation is a small state machine. Progress is a JSON file in the app's private storage (`:core:progress`); a database is not needed for the amount of data. |

## 3. Suggested games

| # | Game (working title) | What it practises | Needs speech recognition? | First version? |
|---|---|---|---|---|
| A | **Hör genau!** – the app says a word and the child taps the matching one of two pictures (*Kanne / Tanne*) | Telling similar sounds apart (minimal pairs), a basis for correct articulation | No | ✅ |
| B | **Was ist das?** – a picture appears, the child names it, the app listens and gives feedback; if needed, the app says the word and the child repeats it | Vocabulary and articulation of target sounds | Yes | ✅ |
| C | **Silben-Trommel** – the app says a word and the child drums once per syllable (*Ba-na-ne* = 3) | Phonological awareness (syllables, rhythm) | No | ✅ |
| H | **Bildertafel** – big pictures; tapping one makes the app say the word. No tasks, no judging | Expressing wishes and feelings without words (like a communication board), learning what pictures stand for; for younger children | No | ✅ |
| I | **Bilder-Kino** – like the picture board; a picture can have a video, which plays after the word | As H, with a strong reward for pointing at a picture | No | ✅ |
| D | **Luftballon** – holding a sound (*aaaa*, *ssss*) inflates a balloon | Breath and voice control, a warm-up for shy children | Volume only | later |
| E | **Reim-Paare** – find pictures that rhyme (*Maus – Haus*) | Phonological awareness | No | later |
| F | **Anlaut-Detektiv** – which picture starts with /m/? | Hearing the first sound of a word | No (optionally yes) | later |
| G | **Was macht…?** – describe a picture in a short sentence (*Der Hund schläft.*) | Grammar and sentence building | Yes (hard) | later |

**Why A + B + C first:** together they cover listening, speaking and phonological
awareness. Two of them work without speech recognition and are therefore
reliable from day one. Game B brings in the whole speech pipeline, which is the
largest technical risk, early.

### 3.1 Game flow (example: Game B, *Was ist das?*)
1. A picture appears and the app asks: „Was ist das?“
2. A microphone animation shows that the app is listening (about 4 s, or until
   the child stops talking).
3. Result:
   - **recognised** → praise, star or sticker;
   - **similar word recognised** (e.g. the minimal-pair partner) → „Fast! Hör mal: *Schaf*.“ and a second try;
   - **nothing recognised** → „Sag es noch mal!“
4. After two unsuccessful tries, the app says the word and the child repeats it
   once. Then the app calmly says „Das ist *der Hund*.“ (with „Genau.“ before it if the
   child repeated it). No star and no green frame for such a round, but no „wrong“
   sound either.

**Principle:** never punish, always encourage. Stars are for words the child got
(also on the second try); a round that did not work out simply ends with the answer.
Wrong judgements by the recogniser are expected (§4.3), so they must not cause
frustration.

### 3.2 Who judges? (setting per game)
- **Automatisch** – the speech recogniser decides.
- **Begleitperson** – an adult taps ✓ or ✗. This is reliable and also suits
  therapy sessions.
- **Nur üben** – no judging; every attempt is rewarded.

## 4. Speech technology

### 4.1 Speech output (TTS)

All speech output goes through a common interface:
`interface Speaker { suspend fun say(text: String, rate: Float = 0.85f) }`

| Option | Pros | Cons |
|---|---|---|
| Android `TextToSpeech` (Samsung or Google engine, `Locale.GERMAN`) | Built in, no extra download size, offline once the voice is installed | Sound differs between devices; German voice data may first need installing |
| Bundled neural TTS (e.g. Piper via sherpa-onnx, German voice „thorsten“) | Same voice on every device, offline | About 60 MB larger; voice licence to be checked |
| Recordings by a human speaker | Best model pronunciation, including exaggerated sounds (e.g. a long *sch*) | Has to be recorded for every word |

**Recommendation:** start with Android TTS. Store optional recordings with each
item in the content model; when a recording exists, it is played instead of TTS.
Note that TTS is poor at isolated sounds („mach mal *sch*“), so those should
always be recordings.

### 4.2 Speech recognition (ASR)

All recognition goes through a common interface:
`interface Listener { suspend fun listen(expected: List<String>, timeoutMs: Long): RecognitionResult }`

| Option | Assessment |
|---|---|
| **Vosk**, small German model (about 45 MB, Apache 2.0) | Fully offline. Can be restricted to a fixed word list for each turn (target word, its minimal-pair partners and „unbekannt“), which suits this app well. **Preferred.** |
| Android `SpeechRecognizer`, on-device mode (API 31+) | Built in, but depends on the device and needs a German offline language pack. The standard mode sends audio to Google or Samsung servers, which is not acceptable for children's voices. |
| Whisper (whisper.cpp / sherpa-onnx) | Stronger on free speech, but large, slow on tablets, and tends to invent words. A candidate for game G at most. |

Restricting recognition to a word list means the recogniser only has to decide
„Schaf, Schal, Kaff or something else?“, which is much more robust than free
transcription.

### 4.3 Limitations, stated honestly
- Speech recognisers are trained mainly on adult speech. Children's voices, and
  especially impaired speech, are recognised noticeably worse.
- A recogniser hears whole words, not single sounds. It cannot reliably tell
  whether a /ʃ/ was formed correctly (lisping, Schetismus and similar); that
  remains a task for the therapist. Phoneme-level assessment would need research
  models and is out of scope.
- So the recogniser is used **leniently and as a guide**, never as the only
  measure of success (see §3.2).
- **First technical step:** a test spike that measures recognition accuracy with
  a constrained word list, first with adult speakers and later, with consent,
  with children.

## 5. Architecture

### 5.1 Gradle modules

```
:app                    – entry point, navigation, game list
:core:model             – Item, WordSet, MinimalPair, SessionResult …
:core:content           – loads content packs (JSON + images/audio from assets)
:core:speech            – Speaker / Listener interfaces, AudioLevelMeter
:speech:android-tts     – Speaker based on Android TextToSpeech
:speech:vosk            – Listener based on Vosk (offline)
:core:data              – Room: progress, sessions; DataStore: settings
:core:ui                – theme, large buttons, reward animations, mic indicator
:core:game              – GameModule API, GameRegistry, session engine
:game:hoer-genau        – Game A
:game:was-ist-das       – Game B
:game:silben-trommel    – Game C
:feature:parents        – parent area (behind a parent gate)
```

Games depend only on `:core:*`, never on each other or on `:app`. Adding a game
means adding a new module and registering it.

### 5.2 Game interface (sketch)

```kotlin
interface GameModule {
    val id: String                         // "was-ist-das"
    val title: String                      // "Was ist das?"
    val icon: Int                          // drawable resource
    val requires: Set<Capability>          // e.g. MICROPHONE, SPEECH_RECOGNITION
    fun availableSets(content: ContentRepository): List<WordSet>

    @Composable
    fun Play(session: GameSession, onFinish: (SessionResult) -> Unit)
}

class GameSession(
    val wordSet: WordSet,
    val settings: GameSettings,            // judging mode, number of rounds, speech rate …
    val speaker: Speaker,
    val listener: Listener?,
    val rewards: RewardService,
)
```

Games are listed in `app/.../GameRegistry.kt`; `:app` shows every registered game
for which a word set exists. The actual interface is in
`core/game/src/main/kotlin/de/logoapp/core/game/GameModule.kt`; each game session gets
its own `ViewModelStore`, which is cleared when the session ends.

### 5.3 Content model (data, not code)

Word lists and pictures live in content packs: JSON files plus images and
recordings. That way a therapist could later contribute new content without
programming.

```json
{
  "id": "schaf",
  "word": "Schaf",
  "article": "das",
  "syllables": ["Schaf"],
  "sounds": [{ "sound": "ʃ", "position": "initial" }],
  "category": "tiere",
  "image": "images/schaf.svg",
  "audio": "audio/schaf.ogg"
}
```

Further objects:
- `WordSet` – e.g. „/ʃ/ am Wortanfang“ or „Tiere“.
- `MinimalPair` – e.g. `kanne`/`tanne` with the contrast `k–t`.

**Initial content (proposal, to be reviewed by a therapist):**
- **k–t** (fronting of /k/, a common pattern): Kanne/Tanne, Kasse/Tasse, Keller/Teller, Kopf/Topf
- **sch–s**: Tasche/Tasse
- **Rhymes and minimal pairs**: Maus/Haus, Hose/Rose, Hase/Nase, Hund/Mund, Fisch/Tisch, Kuh/Schuh
- **/ʃ/ in different positions**: Schaf, Schuh, Schere (start) · Tasche, Flasche (middle) · Fisch, Tisch (end)

**Pictures:** Twemoji (CC BY 4.0), rendered to PNG. The repository is public, so
every picture must allow redistribution; see `docs/ASSETS.md` for sources and rules.
Some pictures are compromises (e.g. *Tatze* is shown as paw prints, *Kanne* as a
teapot) and can be replaced by better illustrations later.

## 6. User experience
- **Child area:** start screen with large game tiles, everything spoken
  („Tippe auf das Spiel, das du spielen möchtest“). No text that a child has to
  read. Touch targets at least 96 dp. Calm colours, no time pressure.
- **Rewards:** a star for each solved round and a sticker for a sticker album at the
  end of a session, with short animations and sounds. No loot boxes, no
  purchases.
- **Parent area** behind a parent gate (e.g. hold a button for 3 s and then solve
  a simple sum). It contains:
  - word-list selection per game (e.g. „heute: k–t“);
  - judging mode and session length;
  - progress per sound and word (local only);
  - a check of the TTS voice and the speech model.
- **Microphone indicator:** recording happens only while it is clearly visible.

## 7. Privacy and security
- **Internet only for YouTube.** Up to v0.3 the app had no `INTERNET` permission at all.
  The game „Bilder-Kino“ needs it to play YouTube videos; the permission comes from that
  game's module (`game/bilder-kino`), and CI checks that the APK asks for exactly the
  microphone and internet, nothing else. Only YouTube's player page uses the network
  (privacy-enhanced `youtube-nocookie.com`); speech recognition, photos, progress and
  settings never leave the tablet. Videos stored on the tablet work without internet.
- The speech model and TTS voice are bundled with the app or supplied by the system.
- Audio is processed only in memory and never stored. Optional recordings for
  the parents to listen to could come later: off by default, local only, with
  their own deletion function.
- Progress data stays local (a JSON file). Photos taken by the parents stay in the app's
  private storage and are deleted with their word. No analytics and no crash reporting to
  third parties.
- This matters because these are children's health-related data, which GDPR
  (Art. 8 and Art. 9) treats with particular care.

## 8. Milestones

| | Content |
|---|---|
| **M0** | Project skeleton (modules, theme, navigation), GitHub Actions builds a debug APK |
| **M1** | Speech spike: test screen for TTS and Vosk with a constrained word list; measure accuracy; final ASR decision |
| **M2** | Content pack v1 + Game A (*Hör genau!*) + reward system |
| **M3** | Game B (*Was ist das?*) with the three judging modes |
| **M4** | Game C (*Silben-Trommel*), parent area, progress |
| **M5** | Review with a speech and language therapist and a first test with children; adjust |

## 9. Decisions (answers to the open questions of v0.1)
1. **Speech and language therapist:** available for occasional feedback, but not in
   the early stages. Until then, content and exercises follow common practice and
   are marked as provisional.
2. **Recordings:** none for now; all speech comes from the system's German voice.
3. **Use:** private only (no distribution, no monetisation). The repository is public
   (for GitHub CI), so all assets must allow public redistribution.
4. **Age:** 3–6 years; children cannot read, an adult is present.

## 10. Status
- **Done:**
  - M0: project skeleton and the GitHub Actions build.
  - M1: speech-recognition spike (results below) and the `:speech:vosk` module.
  - Game A *Hör genau!*, Game B *Was ist das?* (three judging modes) and
    Game C *Silben-Trommel*.
  - Stars and an end-of-session celebration.
  - Parent area: speech-output check, speaking rate, judging mode, microphone
    permission and test, rounds per game, word set per game.
  - Saved progress: every finished session is stored on the tablet. The start
    screen shows the child's star collection. The parent area shows figures per
    game, words that are still hard, the last sessions, and a delete button.
  - CI publishes every build of `main` as the release „Neueste Version“, signed with one
    fixed key so that each build installs as an update (docs/SIGNING.md).
  - v0.4, for children who mainly need to express themselves:
    - Parent area in tabs: „Allgemein“, „Spiele“, „Bilder & Wörter“, „Fortschritt“.
    - Own pictures and words (`Customization` in `:core:model`, stored by
      `ContentRepository`): any picture can be replaced by a photo (camera app or photo
      picker, then a square crop); name, article (or none) and syllables can be changed;
      new words can be added and deleted. Bundled content stays untouched underneath,
      so „Original wiederherstellen“ always works and app updates still bring new words.
    - Each game has its own word list (pairs for „Hör genau!“), started from a preset
      („Vorlage“) and changed word by word. Games can be hidden and reordered on the start
      screen; a game with an empty list is not shown.
    - 13 everyday words for the picture board (Trinken, Essen, Toilette, Schlafen,
      Spielen, Mehr, Fertig, Ja, Nein, Hilfe, Aua, Kuscheln, Nach draußen).
    - Game H „Bildertafel“ and game I „Bilder-Kino“ (free play: no rounds, no stars).
    - Videos: per picture a YouTube link or a video file on the tablet. YouTube plays in
      the IFrame player inside a WebView, loaded with the app id as base URL so that
      YouTube gets the Referer it requires from apps. No player controls, no keyboard,
      no links out of the page. A layer on top takes every touch, so the child cannot reach
      YouTube's player (no pausing, no related videos). The video closes itself at the end;
      pressing anywhere for 1.5 s closes it early (a ring shows the progress), deliberately
      unlike the parent gate (a small gear held for 3 s). The back gesture also closes it. If the video does not load (no internet, embedding not allowed),
      a message appears and the video closes after a few seconds.
    - „Was ist das?“: words the speech model does not know (often parents' own words)
      are judged by the adult automatically.
  - v0.5:
    - „Was ist das?“ (and the other games) give a star only for solved rounds. After two
      misses the app says the word again („Das ist der Hund.“) instead of „Gut gemacht!“.
      The end screen says „Schön, dass du mitgespielt hast!“ when no star was earned.
    - New word „Spinne“ (Twemoji 🕷), in the animal lists.
    - Order of the pictures: in the word list of „Bildertafel“ and „Bilder-Kino“, a chosen
      picture can be held and dragged to another place (`GridReorder` in the app); the
      game shows the pictures in that order. New pictures are added at the end.
    - Word pairs can be edited (page „Wortpaare“, from „Was ist das?“ and „Hör genau!“):
      remove pairs, restore removed bundled ones, make new pairs from any two words
      (also own words). Stored in `Customization` (`addedPairs`, `removedPairs`); a pair
      whose word is deleted goes with it. „Was ist das?“ only listens for partner words
      the speech model knows.
    - Bilder-Kino: „YouTube durchsuchen“ opens YouTube's mobile site inside the parent
      area, searching for the word. Opening a video shows „Dieses Video nehmen“, which
      stores its id and title. Only YouTube and Google's cookie-consent pages can be opened
      there. No API key is needed.
  - v0.6:
    - Setting „Wörter unter den Bildern zeigen“ (on by default): off, the start screen and the
      picture boards show pictures only (`LocalShowLabels` in `:core:ui`).
    - The parent area says „du“ (since 1.0.0 always; the „Sie“ option was removed).
    - YouTube subtitles are switched off: `cc_load_policy: 0`, and the captions module is
      unloaded when the player is ready and whenever playback starts.
    - Not done: downloading YouTube videos for offline use. YouTube offers no way for apps to
      download videos; it would need an unofficial extractor (e.g. NewPipe Extractor, GPL-3.0),
      breaks YouTube's terms of service, and YouTube regularly changes its site to stop such
      tools. For offline use, a video file on the tablet can be chosen instead.
  - v0.7: „Bildertafel“ has several boards (`Board` in `:core:model`, stored in the settings;
    games opt in with `GameModule.usesBoards`):
    - The child first sees the boards as pictures (each with its own icon and name), taps
      one (the app says its name) and gets its pictures. A button with four small tiles,
      or the back gesture, leads back to the boards. With only one board, it opens directly.
    - Parent area › Spiele › „Bildertafeln bearbeiten“: add, rename, reorder and delete boards;
      per board choose the picture standing for it (any picture, own photos included) and
      its pictures (tap; hold and drag to order). New words can go straight onto a board.
    - Bundled boards (word sets with an `icon` in the content pack): Alltag, Tiere, Essen und
      Trinken, Spielsachen, Fahrzeuge. A Bildertafel word list arranged before becomes the first
      board „Meine Bildertafel“. New toy words: Buch, Puzzle, Buntstift, Seifenblasen, Drachen,
      Roller, Teddy, Trommel, Würfel.
  - 1.0.0 (first numbered version; the release holds only the newest signed APK,
    `LogoApp-<version>-build-<n>.apk`, no debug APK):
    - Everything the app says besides the words is configurable (parent area › „Ansagen“):
      `Phrase` catalogue `Phrases.ALL` in `:core:game`, the adult's choices (`PhraseChoice`:
      on/off, own lines) in the settings (`phrase.<id>.on`, `phrase.<id>.text`), applied by
      `PhraseBook`, which every `GameSession` carries. Several lines are variants (one chosen
      at random). Placeholders in square brackets ([Wort], [Wort mit Artikel], [Sterne] …);
      [Lob] and [Mutmacher] stand for a line of the shared praise and encouragement phrases.
      An empty or switched-off phrase says nothing. „▶ Anhören“ plays it with sample words.
    - Bundled pictures cannot be lost: each changed bundled word shows „↺ Original“; the
      editor shows the original and restores image and/or name separately
      (`ContentRepository.resetImage`, `resetName`); „Alle Originale wiederherstellen“
      (`resetAll`) keeps own words.
    - „?“ buttons (`HelpButton` in `:core:ui`, texts in `HelpTexts`) on every section and page
      of the parent area open detailed explanations.
  - Word choice from progress (`PracticePlanner` in `:core:game`, difficulty in
    `:core:progress`; switch „Schwierige Wörter öfter üben“ in the parent area, on by default):
    - Per game, each word's last four rounds score 0 (first try), 0.5 (solved later) or
      1 (not solved); the recency-weighted average (1, 0.6, 0.4, 0.25) is its difficulty.
      Sessions in mode „Nur üben“ are skipped.
    - Chance of a word: 1 + 4 × difficulty; words never played 1.2; mastered words
      (at least 3 rounds, recently always first try) 0.5.
    - Sessions stay winnable: at most half of the rounds are hard words (difficulty ≥ 0.5),
      the first round is never one, a hard word comes at most twice per session, and
      never in two neighbouring rounds. The same word or pair never comes twice in a row.
    - With the switch off, or without history, all words come equally often.
- **Next:** testing with real children's voices (with an adult judging in parallel);
  more words and pairs; human recordings for the syllables.
- **Known limitations:**
  - The YouTube player has not been tested on a device yet (no network to YouTube in the
    build environment). YouTube may show ads before some videos; as touches are blocked,
    they play to the end. Blocking all touches goes beyond what YouTube's developer
    policies foresee for embedded players; this is acceptable for private use only.
    Rules for embedding can change on YouTube's side.
  - The YouTube search shows YouTube's normal mobile site; its layout and its cookie
    question are YouTube's and may change.
  - Speech output depends on the tablet's German voice.
  - Isolated syllables in *Silben-Trommel* are spoken by text-to-speech and may
    sound odd.
  - Sessions that are ended early (home button) are not stored.
  - The APK is about 46 MB, most of it the speech model. To get there (from about 100 MB):
    the release build is shrunk with R8, only 64-bit ARM is included (no 32-bit tablets),
    and the model's free-speech grammar `Gr.fst` is replaced at build time by an empty one
    plus its word list `words.txt`, which Vosk still needs for grammar-based recognition.
    Recognition results on the spike's test words were identical with and without it.

## 11. Speech recognition spike (M1)
Setup: Vosk `vosk-model-small-de-0.15`. For each turn, recognition was restricted
to the target word, its minimal-pair partner and „unknown“. Test speech came from
espeak-ng, which is synthetic and quite robotic.

| Observation | Consequence |
|---|---|
| All 38 words are in the model's vocabulary. The word list must be passed as plain UTF-8; with `\u` escapes, *Schildkröte* is not found. | `VoskJson.grammar` writes plain UTF-8 and has a unit test. |
| 34/38 words were recognised when the target only had to appear somewhere in the result. With exact matching it was 23/38: noises often add an „unknown“ token. | Lenient judging (`Judge`): the target counts if it appears anywhere with a confidence of at least 0.4. |
| k–t, sch–s and m–h pairs were told apart reliably. Hose/Rose, Hase/Nase, Kuh/Schuh and Bus/Nuss were not (h, n and b are weak sounds). | Treat these pairs with care in automatic mode. Real voices may do better than espeak; to be checked. |
| False accepts happen (e.g. „Kakao“ → *kanne*). | Game B adds three distractor words to each word list. After two unsuccessful tries, the app says the word and rewards the child anyway. |

The real test is still to come: children's voices on the tablet. To help with that,
the parent area has a microphone test, and Game B shows the adult what was heard
(„Gehört: …“).
