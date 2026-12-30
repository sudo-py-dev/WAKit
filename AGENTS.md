# WAKit

Tools for WhatsApp on Android. What it does, and what comes in which version, is in `PLAN.md`. Change the plan first, then the code.

## Commands

```bash
./gradlew ktlintFormat                                   # style
./gradlew testGithubDebugUnitTest --tests '*SplitterTest*'
./gradlew testGithubDebugUnitTest --tests '*PicturesTest*' -Plooks=LIGHT,SMALL_BIG_TEXT   # pictures in build/pictures
./gradlew ktlintCheck testGithubDebugUnitTest lintGithubRelease assembleGithubRelease assembleGithubPreview
```

`assembleGithubPreview` makes the test app: the small code of the release, its own id, and the public key `test.p12`. Never sign a release with that key.

## Tree

```
app/src/main/kotlin/
  MainActivity, AppRoot     Android: the picker, permissions, WhatsApp, links
  AppScreens                which screen is on top, and Back
  ...Tool                   Android for one tool: messages, sharing, permission
  home/  settings/          the first screen (HomeStage: the last video, LiveCards: what is known), and Settings
  folder/                   access to WhatsApp's folder, and what is in it (FileTree)
  status/  clean/           Status saver, and Clean up with its Bin and Memory (what was read before). JunkFinder looks at old photos with JunkModel
  work/                     Steps and Stop for each long work, and LiveWork: how its notification looks
  quick/                    outside the app: the status widget (StatusNews: what it says), and Jumps, the long press on the icon
  chat/  fit/  sticker/     Open a chat, Fit photo, Stickers (StickerImport checks new ones, StickerProvider is what WhatsApp reads, CutOut removes the background)
  crash/                    the screen after a crash, in a process of its own
  split/                    SplitPlan (where to cut), Splitter (the work), Media3PartMaker (one part), its screens (Deck: the parts to swipe)
  share/                    WhatsApp and its intents, and the album in the gallery
  ui/                       parts used by two screens or more, and theme/
app/src/github/kotlin/
  Extra, LockSettings, UpdateTool   what `play` has only as empty functions of the same names
  secure/                   the lock of Deleted messages
  deleted/  update/         Deleted messages by chat, and new versions from GitHub (UpdateInstaller gives them to Android)
training/                   how the model of Old junk was taught, with its pictures as a list (Python, not in the app)
```

Builds: `github` has everything. `play` leaves out what Google Play may refuse, and has no internet permission. Its empty functions are in `app/src/play/kotlin/Extra.kt`.

## Rules

- Screens draw state and send events. `Splitter` belongs to the app, not to a screen.
- Every moment of a video is in exactly one part. `SplitPlanTest` checks it for thousands of lengths.
- A part is finished when its file has its real name. New settings get a new folder, so parts never mix.
- The original video is only read.
- Any app can send an intent: `Jumps` opens only its own list, and `Shared` takes no address inside WAKit.
- WhatsApp's files are only moved, by `Bin`, and deleted only from there. `BinTest` checks that nothing is lost.
- Sizes, colors and times are in `ui/theme`. Texts are in `strings.xml`, in English and Hebrew, in the same commit.
- `val`, not `var`. No `!!`. An exception has a `// why:` note.
- Files under 200 lines. No duplicate and no dead code.
- As few permissions as possible. Each one has its reason in the README.
- The model in `assets/` and the libraries, with their licenses, are in `NOTICE.md`.
- A published release is locked: its files must be in the draft before it goes out, and its number is never free again. Publish only the draft that `release.yml` made.
- To add a language: one word in `languages` in `app/build.gradle.kts`, then translate `values/strings.xml`.
