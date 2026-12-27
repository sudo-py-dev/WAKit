<p align="center"><img src="docs/icon.svg" width="88" alt="WAKit icon"></p>

<h1 align="center">WAKit</h1>

<p align="center"><b>Post a long video to your WhatsApp status, in parts that fit.</b></p>

<p align="center">Free, no ads, no account · Android 9 and newer · English and Hebrew</p>

WAKit is being built. The first version for everybody comes when all tools are ready: a status saver, a cleaner for WhatsApp files, chats without saving a number, photos that fit a status, stickers, and deleted messages. Today it splits videos. There is no download yet.

## Split a video

1. Press **Split video** and choose a video. You can also share one to WAKit from your gallery.
2. Choose the length of each part: 30, 60 or 90 seconds, or another one.
3. Press **Send to WhatsApp**, and choose **My status** there.

The parts are prepared on your phone. You can leave the app meanwhile. Every moment of the video is in exactly one part, and your original is not changed.

**How long may a status be?** WhatsApp changes this from time to time. 60 seconds fits most phones, so WAKit starts with that.

**Which quality?** 720p at first. In Settings you can choose 1080p or the same as the original. WhatsApp makes videos smaller when it posts them, so more helps mostly for parts that you save to your gallery.

## Privacy

Nothing leaves your phone by itself. WAKit has no internet permission, no ads and no tracking. It cannot read your chats. Parts are removed after a day.

| Permission | Why |
|---|---|
| Foreground service | The video goes on when you leave the app |
| Keep awake | The video goes on when the screen is off |
| Notifications | To say that the parts are ready. You can refuse it |
| Storage, only on Android 9 | To save parts to the gallery |

## For developers

Java 21 and the Android SDK. Run `scripts/init.sh`, then read [AGENTS.md](AGENTS.md).

## License

[MIT](LICENSE). WAKit is not made by WhatsApp and does not belong to it.
