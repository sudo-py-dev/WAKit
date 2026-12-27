<p align="center"><img src="docs/icon.svg" width="88" alt="WAKit icon"></p>

<h1 align="center">WAKit</h1>

<p align="center"><b>Post a long video to your WhatsApp status, in parts that fit.</b></p>

<p align="center">Free, no ads, no account · Android 9 and newer · English and Hebrew</p>

WAKit is being built. The first version for everybody comes when all tools are ready. Still to come: chats without saving a number, photos that fit a status, stickers, and deleted messages. Today it splits videos, saves statuses and cleans up. There is no download yet.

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

See what uses the space, and choose files yourself. Of files that are there twice, the oldest stays. Deleted files wait 7 days in the bin, and **Undo** brings them back. The bin is inside WhatsApp's folder, so removing WhatsApp removes it too. A deleted file does not open in its chat any more.

## Privacy

Nothing leaves your phone by itself. WAKit has no internet permission, no ads and no tracking. It cannot read your chats. Parts are removed after a day.

| Permission | Why |
|---|---|
| WhatsApp's folder, only when you choose it | Status saver and Clean up. WAKit sees no other folder |
| Foreground service | The video goes on when you leave the app |
| Keep awake | The video goes on when the screen is off |
| Notifications | To say that the parts are ready. You can refuse it |
| Storage, only on Android 9 | To save to the gallery |

## For developers

Java 21 and the Android SDK. Run `scripts/init.sh`, then read [AGENTS.md](AGENTS.md).

## License

[MIT](LICENSE). WAKit is not made by WhatsApp and does not belong to it.
