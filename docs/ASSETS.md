# Third-party assets

The **code** in this repository is licensed under the MIT License (see `LICENSE`).
The **pictures** come from third parties and keep their own licences:

| Files | Source | Licence |
|---|---|---|
| `core/content/src/main/assets/content/images/*.png` | [Twemoji](https://github.com/jdecked/twemoji), © Twitter, Inc. and other contributors | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| `core/ui/src/main/res/drawable-nodpi/emoji_*.png` | Twemoji (as above) | CC BY 4.0 |
| `app/src/main/res/drawable-nodpi/ic_launcher_foreground_image.png` | Twemoji (as above) | CC BY 4.0 |
| `docs/art/nase.svg` (source of `nase.png`, see below) | drawn for this project | CC BY 4.0 |
| `core/ui/src/main/res/drawable/icon_boards.xml` (four tiles: „all picture boards“) | drawn for this project | CC BY 4.0 |
| German speech model `vosk-model-small-de-0.15` (downloaded at build time, not stored in the repository; ends up in the APK's assets) | [Vosk / Alpha Cephei](https://alphacephei.com/vosk/models) | Apache 2.0 (its `COPYING` file is included in the APK) |

Changes: the SVG originals were rendered to PNG (384 × 384 px, transparent background).
One picture is not from Twemoji: `nase.png` (a face seen from the side, the nose filling most
of the picture) was drawn for this project in Twemoji's style and colours, because the
Twemoji nose 👃 on its own was hard to recognise. Its source is `docs/art/nase.svg`; it is
licensed under CC BY 4.0 like the other pictures. No other changes were
made to the pictures. The speech model is changed at build time: `graph/Gr.fst` is replaced by
an empty graph, and its word list is saved as `graph/words.txt` (see `speech/vosk/build.gradle.kts`). The credit is also shown in the app (parent area › „Über diese App“).

Which emoji each picture is: `tools/emoji.txt` (word, Twemoji code point).

Photos that parents take or choose in the app are stored only on the tablet; they are never
part of the repository or the APK.

YouTube videos in „Bilder-Kino“ are not stored or redistributed: the app plays them in
YouTube's embedded player, under YouTube's terms. Which videos are used is the parents' choice.

## Rules for new assets
The repository is public, so every new picture or recording must allow redistribution
in a public repository. Suitable licences: CC0, CC BY, CC BY-SA, or your own work.
Avoid NC licences (e.g. ARASAAC's CC BY-NC-SA): they restrict anyone who reuses the
repository. Never use pictures from web searches without a stated licence. Add every new source to the table above.
