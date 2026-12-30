# WAKit plan

One sentence: tools for people who use WhatsApp a lot, on the phone only, with no ads and no account.
**Must work perfectly:** a long video becomes status parts, in order, with nothing lost or repeated.
**Will not do:** post by itself, save statuses by itself, read chats, change WhatsApp, upload anything, delete a file nobody chose.

## One use, from start to end

You open WAKit and press **Split video**. You choose a video of 3:25. On the same screen it is cut into 4 strips, and each one fills while its part is made. The same button now says **Stop, 43%**. You may leave the app: a notification says when it is ready. The strips become 4 cards, and the button says **Send to WhatsApp**. WhatsApp opens with all 4 parts in order. You choose **My status** and send. Another length or quality: a press on the cards. A video can also come in through **Share** from the gallery, and then you choose first.

## When this happens, the app does that

| When | Then | Test |
|---|---|---|
| The rest is shorter than 1 second | The last cut moves back a little, so no part is only one frame | oneFrameIsNoPart |
| The last part is 2 seconds | It stays its own part, nothing is cut | lastPartOfTwoSecondsStays |
| Splitting stops halfway | Finished parts stay, the rest continues when the app opens | stoppedSplitContinues |
| The screen goes off while it works | The phone stays awake until the parts are ready | the phone stays awake while it works |
| The video is gone, or Android took the access back, and all parts are ready | The parts stay, with pictures from the parts themselves. They can be sent and saved. Length and quality are not offered, because nothing could be made again | without its video, finished parts stay, and a new length does not delete them |
| The same, but parts are missing | No empty preview, here or on the first screen. It says so, and offers to choose the video again. When the access is back, it goes on | without its video, unfinished parts are not shown and not started |
| You choose a video on the first screen | It is cut at once, with the length and quality of Settings. Nothing is sent or saved by itself | a video from the first screen is cut at once, and waits to be sent |
| A video chosen there cannot be opened | Split video opens, with the reason and **Choose a video** | an error nobody thought of keeps the last video |
| Android closes the app while it is cut | It goes on when the app opens, and then waits | parts that only wait go on after Android closed the app, and are not saved or sent |
| You press Cancel | The unfinished parts are removed, the original is never touched | cancelKeepsOriginal |
| One part fails | It is tried once more, then a clear message with **Try again**. Finished parts stay | failedPartIsTriedAgain |
| You change the length after parts were made | The parts are made again, never mixed | newLengthMakesAllPartsAgain |
| Quality is 1080p, but the video is smaller | It keeps its own size, never made bigger | smallVideoIsNeverMadeBigger |
| The phone cannot make a part in the original quality | It says so, and offers the best one that works | tooHighQualityOffersLower |
| You change the quality after parts were made | The parts are made again, never mixed | newQualityMakesAllPartsAgain |
| Too little space | It says how much is needed, before it starts | tooLittleSpaceIsSaidFirst |
| The video is shorter than one part | One part, ready to send | shortVideoIsOnePart |
| More parts than WhatsApp takes at once | They are sent in groups: "Send 1 to 30", then the next | manyPartsGoInGroups |
| WhatsApp is not installed | **Save to gallery** becomes the main button | noWhatsAppSavesToGallery |
| Both WhatsApps are installed | You choose which. The last choice is remembered | bothAppsAsk |
| No access to WhatsApp's folder, or it was taken away | Status saver and Clean up show one button that opens the right folder. All else works | noFolderStillSplits, access that was taken back is simply no folder |
| A status expires unsaved | It leaves **New** too. There is no hidden copy | an expired status leaves New, and the choice too |
| You save the same status twice | One copy, and it says Saved | savedTwiceIsOneCopy |
| You delete in Clean up | The files go to the bin for 7 days, with Undo, several at a time. **Delete forever** is beside it, after a question | deleted files go to the bin, and Undo brings back exactly the same; a file can be deleted for good from a list, after a question |
| You open the bin | A row chooses all or none. What is chosen can be restored, or deleted for good after a question | what is chosen in the bin can be restored or deleted, and Choose all works both ways |
| The phone is full | The bin offers **Empty bin**, and says it cannot be undone | fullPhoneOffersEmpty, and says that it cannot be undone |
| The same file is there twice | You see both. The oldest is kept, the copies are suggested | oldestCopyStays, and choosing all takes only its copies |
| The only message of a chat is deleted | WhatsApp takes its notification away, as when you read it. So it is shown as **Maybe deleted** | the only message of a chat that WhatsApp takes away is maybe deleted |
| WAKit did not see that a message was deleted | It is still in **All**, for 3 days | a chat with several messages that goes away was read |
| A chat is muted | Its deleted messages are not shown, and the screen says so | mutedChatIsExplained |
| The first screen opens, and WAKit may see WhatsApp's folder | It shows how many statuses are not saved yet, and the used space as of the last look. Only the statuses are read, Clean up does not start | the first screen says what is known, and reads none of the files |
| WAKit may not see the folder, or never looked | The two tools say what they do, with no number | without a folder the first screen has no numbers |
| You press **Stop** in the middle | What is done stays done, and the rest stays chosen, so one press continues | a stop keeps what was moved, and the rest stays chosen to go on |
| A greeting video starts and ends in black | The black pictures say nothing, and the others decide | a greeting that starts and ends in black is found, and black alone is nothing |
| **Old junk** guesses wrong | Nothing is chosen for you, only files older than 1, 3, 6 or 12 months are listed, and all go to the bin first | old junk is found, kept for the next time, and can go to the bin |
| A see-through Telegram sticker moves | Each picture takes the place of the one before, so nothing piles up | a moving sticker leaves no trail of what it drew before |
| You choose photos or Telegram files for stickers | You see them all first, the moving ones moving. A tap leaves one out. Nothing is in a pack before you press **Add** | nothing is in a pack before Add, and what was left out stays out |
| Moving and still stickers come together, or more than fit | Each kind has its own heading, and what does not fit the chosen pack gets a new one. Nothing is refused | moving and still ones get a pack each; more than 30 go on in a new pack |
| A chosen file is not a sticker | The others go on. **Why?** shows its name and the reason | a file that does not open says why, and the others go on |
| You press **Stop** while stickers are added | What is added stays, the rest is still chosen, so one press continues | a stop keeps the stickers that are made, and the rest is still chosen |
| Android closes the app while you check | The same files are looked at again | what was chosen is there after Android closed the app |
| You tap a sticker that moves | It plays big, and can be deleted. It cannot be cropped | a moving sticker opens big, and never the crop |
| You search in Deleted messages | Names, senders and texts, without capital letters, accents and vowel signs. The chat opens at the message found | the search finds names, senders and texts |
| A wrong number in **Open a chat** | It says what is missing, before WhatsApp opens | wrongNumberIsExplained |
| Nothing stands out in a sticker photo | The background stays, and a message says why | the background goes away once, and stays when nothing stands out |
| A new version is on GitHub | A pop-up over the first screen: Download, Later (asks again after a day) or Ignore (until the next version). Never in the Google Play version | it asks once a day, Later is for a day, and Ignore is until the next version |
| You press **Update** | WAKit downloads the new version and shows how far it is. Android asks before it installs, and takes only this app with the same key | the whole file goes to Android, and Android's question is shown |
| Android does not let WAKit install yet | The sheet says so and opens the switch. Nothing is downloaded before | nothing is downloaded before Android allows it |
| The download breaks off, or Android refuses the file | It says so, with **Try again** and **Open in the browser** | a file that ends too early, or that Android refuses, says that it did not work |
| No internet, or a strange answer | Nothing is shown. Only "Check for updates" says so | no internet is quiet, and asked again |
| A status is not saved yet, and there is a widget | The newest one is in a ring with one line for each. It looks when you leave WAKit, and once an hour | the widget counts what is not saved, and shows the newest of it |
| The widget may not see the folder | It says **Press to set it up**, with no number | without the folder the widget has no number |
| You press long on the icon | Four tools. No other app can open the deleted messages this way | a long press opens four tools, and no app can open another screen |
| Deleted messages are locked | They open after the finger, the face or the PIN. After 30 seconds away they are locked again, and the recent apps show an empty picture | locked shows no message, asks again, and lets go back; who comes back later does not see the messages, not even for a moment |
| The phone has no screen lock | The lock cannot be turned on, and a press opens Android's settings for it. Was it taken away later, the messages open | lockRow |
| Another app sends an address inside WAKit | It is not opened | an app cannot make WAKit read its own files |
| A small sticker file unpacks to a huge one | It stops, and says that it is too big | a small file that unpacks to a huge one is refused, and does not fill the phone |
| A finger chooses, or something ends | A small vibration of the phone itself: a step, on or off, done, did not work. None for a simple press | a choice is felt once |
| WAKit crashes | A calm screen with the report: Open again, Copy, Report on GitHub. Nothing is sent by itself | the report has no message of the error |

## Screens

| Screen | What is on it | Main button |
|---|---|---|
| Tools | The last video on the stage, that cuts itself into its parts. Status saver with the newest pictures, Clean up with the used space, four small tools, Settings | Split video, then Stop, then Send to WhatsApp |
| Split video | The parts as a deck to swipe, how many, length (30, 60, 90, Other), quality, progress | Send to WhatsApp |
| Status saver | New and Saved, All, Photos, Videos, hold to choose more | Tap a status |
| One status | Photo or video, swipe, Post again, Share | Save |
| Clean up | Space used, then three groups: free up space (biggest files, the same file twice), by kind (small tiles, only kinds that have files), and the bin | Find old junk |
| Files | Pictures with size and date, nothing chosen before | Move to bin, or Delete forever |
| Open a chat | Country, number, optional message | Open chat |
| Fit photo | Photo on a 9:16 page, blurred or plain color | Send to WhatsApp |
| Stickers | Packs, 3 to 30 photos in each, crop, rotate, remove the background | Add to WhatsApp |
| Check the stickers | All that was chosen, from photos or Telegram (.tgs, .webp, .webm, .gif), moving and still apart, and the pack they go to. A tap leaves one out | Add 8 stickers |
| Deleted messages (GitHub only) | What it reads, on or off. Then the chats, the newest first, with how many were deleted, and a search. Deleted or All | Turn on |
| One chat | Its messages as in WhatsApp, the newest at the bottom, under the day | none |
| Settings and About | Part length, video quality, which WhatsApp, look, language, the widget, the lock and updates (GitHub), privacy | none |
| Outside the app | The status widget in four sizes, a long press on the icon, the live notification | See them |

## What is saved

| Thing | What it holds | Until when | Leaves the phone? |
|---|---|---|---|
| Video parts | Finished parts | 24 hours, or until you save them | Only when you send |
| Saved statuses | Copies in the gallery | Until you delete them | Only when you send |
| Bin | Moved WhatsApp files | 7 days | No |
| Messages from notifications | Text, sender, time | Deleted ones 30 days, all others 3 days, or **Delete all** | No, and never in a backup |
| List of WhatsApp's files | Names, sizes and fingerprints, no content, so Clean up opens at once | Until WAKit is removed | No, and never in a backup |
| The newest version number | From GitHub, once a day, only in the GitHub version | The next answer | It asks GitHub, and sends nothing about the person |
| Sticker packs | The stickers | Until you delete them | Only to WhatsApp |

## Look

From: look C, "On stage", chosen by the user from three looks. The chosen one is `docs/design/looks/on-stage.png`. Before it was "Cutting room" (`docs/design/board.png`). Never WhatsApp's logo or its icon.
Style: the person's own video is the color. All around it is black, white and one yellow, the one of the icon. Buttons, chips and fields are round (28dp), cards 24dp.
Its own thing: **the stage.** The last video fills the top half of the first screen, like a status, with one line for each part above it. A new video is cut there: scissors go down, the strips come apart and fill, and then they are a hand of cards. They move for a quarter of a minute and then lie still, so the phone can rest. Up to five strips, more parts share them. On a low stage the picture stays whole. In Split video the parts are a deck: a swipe takes the first one away, and the line above follows. While it works, the lines fill, and the deck goes to the part that is made now. More than 30 parts would be lines too thin to see, so then it is one line for all.
Motion: special. A button gives way a little, a screen comes softly, the number of parts rolls, the check mark springs in when a part is ready. With animations off in the phone, things simply appear.
Learned from: a status itself (one line for each part, a swipe for the next), and Google's Androidify (a big photo first, shapes that answer a touch, https://android-developers.googleblog.com/2025/05/androidify-building-delightful-ui-with-compose.html).
Parts: every button that acts has an icon and its word: send, download, share, repeat, delete, put back. The strong button is for the main thing, soft ones for the others. Yellow on black is the main button only on the stage. New or Saved is one bar with two sides, a filter is a chip, Regular or Business and quality are menus that open in place. What is chosen is filled and strong. Photos and videos are a grid, other files are a list with check boxes. A bar shows what fills the space, in the color of each kind. One status, big, is always on black.
Icon: number 2, a white status ring in three parts around a yellow play button (`#FFC95C`), on cobalt `#2747D9`. It stays.

| Color | Light | Dark |
|---|---|---|
| Background | `#FAF9F6` | `#0E0E10` |
| Card | `#FFFFFF` | `#1D1C20` |
| Text | `#17161A` | `#F1EFEA` |
| Second text | `#605D66` | `#ABA7B0` |
| Main, text on it | `#17161A`, `#FFFFFF` | `#FFC95C`, `#2B1D00` |
| Second button, text on it | `#FFE7B0`, `#3D2A00` | `#3B3120`, `#FFE7B0` |
| Field border | `#85818C` | `#7B7782` |
| Lines | `#E8E5DE` | `#2E2C32` |
| Stage, text, main button, text on it | `#17161A`, `#FFFFFF`, `#FFC95C`, `#2B1D00` | the same |

## Decided

- Name WAKit, id `com.wakit.app`. English and Hebrew
- GitHub and Google Play from one project, in two versions, as in WAReply. Deleted messages is only in the GitHub one
- Exact cuts. **Ways looked at:** make each part anew (exact, slower, **chosen**); copy without change (seconds, but cuts are off); ask each time (one more choice)
- Video quality in Settings: 720p (first choice), 1080p, or same as the original
- Regular and Business. Others can download it only when all tools are ready

## Decided for you

- Access to **one folder** that you pick, never to all files. Play rarely allows the other way
- Videos and photos come from Android's own picker, with no permission
- Google's Media3 library makes the parts
- Old junk: two small MobileNetV3 models from Google, taught again as a whole for WAKit and joined in one file, find ads, greetings, memes and screenshots. On 3600 ordinary photos 25 were listed by mistake. On 408 pictures sorted by eye it found 88% of ads, 69% of greetings, memes and drawings, and 86% of screenshots. The first model found 85%, 59% and 84%, with 30 mistakes. A video is asked about through five pictures from inside it, never its black ends, and they answer together: videos made of drawn greetings and ads are found 99% of the time (72% before), of real ads and greetings 77% (49%), of real screenshots 80% (57%). Of 592 ordinary web videos it lists 5% by mistake, as before, nearly all of them TV, ads or lessons with words on them. Blurry is measured, stickers are known by their folder. Nothing is chosen for the person. **Ways looked at:** ML Kit (sends usage numbers), Gemini Nano (only on a few phones)
- The small U-2-Net model removes a background on the phone. **Ways looked at:** Google's ML Kit (sends usage numbers), by hand with a finger (slow)
- Android 9 and newer. MIT, no ads, no tracking
- Repository `sudo-py-dev/WAKit`, public
- In Clean up, wallpapers, statuses and chat backups are never offered

## Known limits

- After you install WAKit again, **Saved** starts empty. The photos themselves are still in the gallery

- WhatsApp makes videos smaller when it posts them, so a higher quality may not be seen in the status. It helps for parts saved to the gallery
- WhatsApp decides how long a status may be, and reports differ (60 or 90 s). So the length can be changed
- A status can be saved only after you watched it in WhatsApp
- WhatsApp may move its folder, or Android may close it. Then Status saver and Clean up stop until an update
- A file deleted here cannot be opened in its chat any more
- Deleted messages: only text, only from when it is on, only if a notification came
- The bin is inside WhatsApp's folder, so it works on a full phone. Removing WhatsApp removes the bin too

## Versions

| Version | What | Done when |
|---|---|---|
| 0.0.1 | Split video, only for you | A real video is posted from your phone, in order |
| 0.0.2 | Status saver, Clean up with the bin | Save, delete and undo work on your phone |
| 0.0.3 | Open a chat, Fit photo, Stickers, Deleted messages, updates and crash reports | Each one tried |
| 1.0.1 | Remove background. First public version, GitHub, then Google Play | All of step 6 passed |
| 1.1.0 | The new look, Telegram stickers with a check first, deleted messages by chat, junk videos | The signed app is tried on a phone |
