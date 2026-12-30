# How the Old junk model was taught

WAKit's model looks at a photo and says one of three things: a **card** (ad, greeting, meme or drawing), a **screenshot**, or a photo to **keep**. This folder has all that is needed to teach it again. Nothing here is inside the app, only the result: `app/src/main/assets/junk.tflite`.

## Do it again

You need Python 3.13, 15 GB of space and about an hour and a half. No graphics card.

```bash
cd training
pip install -r requirements.txt
python get.py                            # photos, fonts, and Google's model to start from
python data.py 1 && python train.py 1    # models/one.keras
python data.py 2 && python train.py 2    # models/two.keras
python join.py                           # both in one file, into the app
python measure.py                        # how good it is
```

To measure the model that is already here, run `get.py`, `data.py 1` and `measure.py`. A model that you teach again is about as good, but not the same to the last number.

After a new model: put its SHA-256 in `NOTICE.md`, and change the number in `lookKey` in `Memory.kt`, so the app looks at each photo again.

## What is here

| File | What it does |
|---|---|
| `pictures.csv` | The photos, by their number in Open Images, and what each one is |
| `greeting.py`, `words.py`, `fonts.py` | Draw greetings, quotes, memes and ads in Hebrew and English on ordinary photos |
| `phone.py` | Draws phone screens |
| `data.py` | Puts all of it together for one round |
| `train.py` | Teaches one model |
| `models/` | The two taught models |
| `join.py`, `measure.py` | Make the file for the app, and measure it |
| `videos.py` | Measures the rule for videos |

In `pictures.csv`, **group** says if a photo is for teaching (`train`) or only for measuring (`check`, `test`). No photo is in both. **weight** is how much it counts. **rounds** says in which of the two rounds it was used: after the first, pictures that were sorted wrongly were repaired, and more drawings were added.

## How good it is

On pictures it was not taught with:

| | Found |
|---|---|
| Ads | 86 of 98 |
| Greetings, memes and drawings | 143 of 207 |
| Screenshots | 89 of 103 |

| | Wrong |
|---|---|
| Ordinary photos | 25 of 3600 |
| Ordinary photos with signs, logos or paper in them | 19 of 234 |

The limit was chosen with the `check` pictures. The `test` pictures were sorted by eye before any model saw them, but the mistakes on them helped to choose what to add for the second round. So on new photos it may be a little worse.

It is weakest with pencil drawings, photos of paper cards, and maps.

### Videos

The app asks the model about five pictures of a video, and they answer together. `pip install av` and `python videos.py` measure it on pictures that the model was not taught with:

| | Found |
|---|---|
| Drawn greetings, memes and ads, one after the other | 150 of 150 |
| Moving video with words or an ad on it | 150 of 150 |
| Real ads, greetings and memes, one after the other | 109 of 150 |
| Drawn phone screens | 150 of 150 |
| Real screenshots, one after the other | 136 of 150 |

| | Wrong |
|---|---|
| Ordinary videos from the web | 27 of 592 |

The junk videos are made up, because there is no open collection of real ones. Nearly all of the 27 are TV, ads or lessons with words on them. The five moments and the limit were chosen with 280 other videos.

## Where it comes from

- Photos: [Open Images](https://storage.googleapis.com/openimages/web/index.html), listed as [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/), with labels by Google under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Many labels were changed here by eye. The photos are not in this repository, only their numbers.
- The start: MobileNetV3 small of [Keras](https://github.com/keras-team/keras), [Apache License 2.0](../licenses/Apache-2.0.txt).
- Fonts: [Google Fonts](https://github.com/google/fonts) and [Noto Emoji](https://github.com/googlefonts/noto-emoji). `get.py` downloads them.
- Videos, only to measure: some of [Kinetics](https://github.com/cvdfoundation/kinetics-dataset). They are not in this repository.
- The first round also had 150 pictures of WAKit's own screens. They are not in the list.
