# Third-party assets

The **code** in this repository is licensed under the MIT License (see `LICENSE`).
The **pictures** come from third parties and keep their own licences:

| Files | Source | Licence |
|---|---|---|
| `core/content/src/main/assets/content/images/*.png` | [Twemoji](https://github.com/jdecked/twemoji), © Twitter, Inc. and other contributors | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| `core/ui/src/main/res/drawable-nodpi/emoji_*.png` | Twemoji (as above) | CC BY 4.0 |
| `app/src/main/res/drawable-nodpi/ic_launcher_foreground_image.png` | Twemoji (as above) | CC BY 4.0 |
| `docs/art/nase.svg` (source of `nase.png`, changed, see below) | Twemoji (as above) | CC BY 4.0 |
| German speech model `vosk-model-small-de-0.15` (downloaded at build time, not stored in the repository; ends up in the APK's assets) | [Vosk / Alpha Cephei](https://alphacephei.com/vosk/models) | Apache 2.0 (its `COPYING` file is included in the APK) |

Changes: the SVG originals were rendered to PNG (384 × 384 px, transparent background).
One picture was changed: `nase.png` is the Twemoji face 👦🏼 (U+1F466 U+1F3FC) with the small
nose replaced by a larger drawn nose and the mouth moved down a little, so that the picture
clearly means „Nase“ (the Twemoji nose 👃 on its own looked strange). Its source is
`docs/art/nase.svg`; it is licensed under CC BY 4.0 like the original. No other changes were
made. The credit is also shown in the app (parent area › „Über diese App“).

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
