<p align="center"><img src="docs/icon.svg" width="88" alt="WAKit icon"></p>

<h1 align="center">WAKit</h1>

<p align="center"><b>Seven tools for WhatsApp: split long videos for your status, save statuses, free space, and more.</b></p>

<p align="center">Free, no ads, no account · Android 9 and newer · English and Hebrew</p>

<p align="center">
  <a href="https://github.com/sudo-py-dev/WAKit/releases/latest/download/WAKit.apk"><b>Download</b></a> ·
  <a href="#install">Install</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#problems">Problems</a>
</p>

<p align="center">
  <a href="https://github.com/sudo-py-dev/WAKit/releases/latest"><img src="https://img.shields.io/github/v/release/sudo-py-dev/WAKit" alt="Latest release"></a>
  <a href="https://github.com/sudo-py-dev/WAKit/actions/workflows/ci.yml"><img src="https://github.com/sudo-py-dev/WAKit/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT license"></a>
</p>

<p align="center">
  <img src="docs/screenshots/home.png" width="240" alt="The first screen with all seven tools">
  <img src="docs/screenshots/split.png" width="240" alt="A video of 3:25 in four parts, ready to send">
  <img src="docs/screenshots/clean.png" width="240" alt="Clean up in dark mode, with the space each kind of file uses">
</p>

<p align="center"><sub>The real screens with sample colors in place of photos, drawn by a test and not on a phone.</sub></p>

**Is it safe for my WhatsApp?** Yes. WAKit never signs in to WhatsApp and does not change it. It works with files that you choose, and with what Android lets each app do.

| Tool | What you get |
|---|---|
| Split video | A long video as status parts, in order |
| Status saver | Photos and videos of statuses, in your gallery |
| Clean up | Free space and find old junk, with a bin for 7 days |
| Open a chat | A chat with a number you did not save |
| Fit photo | A whole photo in your status |
| Stickers | Packs from your photos, also without the background, and from Telegram stickers |
| Deleted messages | The text of a message that was deleted |

## Install

1. [Download WAKit.apk](https://github.com/sudo-py-dev/WAKit/releases/latest/download/WAKit.apk) on your phone and open it.
2. Android asks if your browser may install apps: press **Settings**, allow it, and go back.
3. Press **Install**.

WAKit tells you when a new version is there. **Later** asks again after a day, and **Ignore** waits for the next version. **Update** downloads it inside WAKit, and Android asks you before it is installed. The first time, Android also asks if WAKit may install its updates. A version from another place, such as Google Play, cannot update this one.

**Is it the real one?** Each version is signed with the same key, and a published file can never be changed. To check a file, run `apksigner verify --print-certs WAKit.apk`. The SHA-256 of the certificate is:

`2fe57e66ef1d05d6f238fa92eb5e0bbe5d26fce46ce99f25b26bfef567d2341f`

## Split a video

1. Press **Split video** and choose a video. You can also share one to WAKit from your gallery.
2. Choose the length of each part: 30, 60 or 90 seconds, or another one.
3. Press **Send to WhatsApp**, and choose **My status** there.

The parts are prepared on your phone. You can leave the app meanwhile. Every moment of the video is in exactly one part, and your original is not changed.

**How long may a status be?** WhatsApp changes this from time to time. 60 seconds fits most phones, so WAKit starts with that.

**Which quality?** 720p at first. In Settings you can choose 1080p or the same as the original. WhatsApp makes videos smaller when it posts them, so more helps mostly for parts that you save to your gallery.

## Save a status

1. Watch the status in WhatsApp first.
2. Press **Status saver**. The first time, Android opens WhatsApp's folder: press **Use this folder**, then **Allow**.
3. Tap a status and press **Save**. Hold one to choose more.

Saved ones are in your gallery, in the album WAKit. Nothing is saved by itself.

## Clean up

See what uses the space, and choose files yourself. Of files that are there twice, the oldest stays. Deleted files wait 7 days in the bin, and **Undo** brings them back. In the bin, choose files and press **Restore** or **Delete**, or empty it all. Press **Stop** to end a long move, search or emptying: what is done stays done, and the rest stays where it is. The bin is inside WhatsApp's folder, so removing WhatsApp removes it too. A deleted file does not open in its chat any more.

Press **Find old junk** to list old ads, greetings, memes, screenshots, blurry photos and stickers. You choose how old they are. A small model inside WAKit looks at the photos on your phone, without internet. It is a guess: it misses some, and about 1 of 100 ordinary photos can be listed by mistake. Of videos it is about 5 of 100, mostly TV and lessons with words on them. So nothing is chosen for you. **Scan again** looks at all of them once more.

## On the home screen

- **Widget:** the newest status, in a ring with one line for each that is not saved yet. A press opens Status saver. Add it in **Settings**, **Add the status widget**. It looks once an hour, and only while you have it. The picture is a status of one of your contacts, so whoever sees your home screen sees it too.
- **Long press on the icon:** Split video, Status saver, Clean up or Stickers, at once.
- **While a video is cut:** a notification shows how far it is, with **Stop**. From Android 16 the percent can also stand in the status bar.

## Open a chat

Choose the country, type or paste a number, and press **Open chat**. The number is not saved anywhere.

## Fit photo

Choose a photo. All of it fits in your status, with a blurred, a white, a black or a matching background.

## Stickers

Choose photos, or sticker files from Telegram (.tgs, .webp, .webm, .gif). You see them all first: tap one to leave it out, and choose the pack. WhatsApp takes packs of 3 to 30 that are all moving or all still, so WAKit makes a second pack when it must. Then press **Add to WhatsApp**.

Tap a sticker to crop it, rotate it, or turn on **Remove background**. A small model inside WAKit finds the person or thing, on your phone and without internet. Hair and very thin things may not be perfect.

## Deleted messages

Only in the version from GitHub, because Google Play may refuse it. It is off until you turn it on. Then WAKit reads WhatsApp's notifications, and keeps the text of a message that someone deletes or changes for 30 days. They are sorted by chat, and you can search names and texts. **All** shows every message of the last 3 days. **Maybe deleted** means that WhatsApp took a message away, which it also does when you read the chat. Everything stays on your phone. In **Settings** you can lock them: then they open only with your finger, face or PIN. Muted chats, photos, and a chat that is open when the message comes are not shown.

## Privacy

Your files and messages never leave your phone by themselves. No ads and no tracking. WAKit cannot open your chats. Only Deleted messages, when you turn it on, reads WhatsApp's notifications. The version from GitHub uses the internet only for updates: once a day it asks GitHub for the number of the newest version. You can turn that off in Settings. When you press **Update**, it also downloads the new version from there. The version from Google Play has no internet permission at all. After a crash you see a report, and nothing is sent until you send it. Parts are removed after a day.

| Permission | Why |
|---|---|
| WhatsApp's folder, only when you choose it | Status saver and Clean up. WAKit sees no other folder |
| Foreground service | The video goes on when you leave the app |
| Keep awake | The video goes on when the screen is off |
| Notifications, also live ones | How far a long work is, and that the parts are ready. You can refuse it |
| After a restart | The status widget goes on. Without a widget nothing runs |
| Storage, only on Android 9 | To save to the gallery |
| Internet, only from GitHub | To see that a new version is there, and to get it |
| Install apps, only from GitHub | Its own updates, after you press **Update**. Android asks each time |
| Finger or face, only from GitHub, and only when you turn the lock on | Android checks it. WAKit gets only a yes or no |
| Reading notifications, only from GitHub, and only when you turn it on | Deleted messages |

## Problems

| What you see | What helps |
|---|---|
| Status saver is empty | Watch the status in WhatsApp first. Then open Status saver again |
| The folder is not right | Press **Use this folder** without opening another one |
| A part is too long for WhatsApp | Choose a shorter length, such as 30 seconds |
| WhatsApp does not take the stickers | A pack needs at least 3. Update WhatsApp, then try again |
| No vibration | Turn on **Touch feedback** in Android's settings |
| WAKit closed by itself | Press **Report on GitHub** on the next screen, or [write here](https://github.com/sudo-py-dev/WAKit/issues/new/choose) |

## For developers

Java 21 and the Android SDK. Run `scripts/init.sh`, then read [AGENTS.md](AGENTS.md). How the Old junk model was taught is in [training](training).

## License

[MIT](LICENSE), and [what WAKit is made with](NOTICE.md). WAKit is not made by WhatsApp and does not belong to it.
