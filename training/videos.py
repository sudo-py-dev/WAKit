"""Measures the rule for videos: five pictures of each, as in VideoFrames.kt. Nothing is taught with these videos.

Ordinary videos are 592 of Kinetics, after the first 400, that helped to choose the rule. The junk is drawn, or made of ads, greetings and screenshots that the
model was not taught with. It needs the photos, and `pip install av`.
"""

import csv
import io
import random
import tarfile
from collections import defaultdict
from itertools import islice
from multiprocessing import Pool
from pathlib import Path
from urllib.request import urlopen

import av
import numpy as np
from ai_edge_litert.interpreter import Interpreter
from PIL import Image

from greeting import greeting
from join import APP
from phone import screen

VIDEOS = "https://s3.amazonaws.com/kinetics/400/val/part_0.tar.gz"
SKIP, COUNT, BIGGEST = 400, 592, 6_000_000
MOMENTS = [0.1, 0.3, 0.5, 0.7, 0.9]
SURE, EMPTY = 0.65, 4  # as in VideoFrames.kt and JunkModel.kt


def get():
    folder = Path("videos")
    folder.mkdir(exist_ok=True)
    if len(list(folder.iterdir())) >= COUNT:
        return
    with tarfile.open(fileobj=urlopen(VIDEOS, timeout=60), mode="r|gz") as videos:
        small = (v for v in videos if v.name.endswith(".mp4") and v.size < BIGGEST)
        for i, video in zip(range(COUNT), islice(small, SKIP, None)):
            Path(folder, f"{i:03}.mp4").write_bytes(videos.extractfile(video).read())


def frames(path):
    with av.open(path) as video:
        times = [video.duration / 1e6 * m for m in MOMENTS]
        found = []
        for frame in video.decode(video=0):
            while len(found) < len(times) and frame.time >= times[len(found)]:
                found.append(frame.to_image())
            if len(found) == len(times):
                break
        return found


def slides(cards):
    """Each comes softly after the one before it, and grows a little."""
    size, found = cards[0].size, []
    for moment in MOMENTS:
        at = moment * len(cards)
        i, part = int(at), at % 1
        w, h = size
        edge = part * 0.05
        card = cards[i].convert("RGB").resize(size).crop((w * edge, h * edge, w * (1 - edge), h * (1 - edge)))
        before = cards[i - 1].convert("RGB").resize(size) if i else Image.new("RGB", size)
        found.append(Image.blend(before, card.resize(size), min(1, part / 0.12)))
    return found


def make(kind, seed, what):
    rng = random.Random(seed)
    if kind == "Ordinary videos (wrong)":
        return frames(what)
    if kind == "Moving video with words or an ad on it":
        return [greeting(random.Random(seed), f.convert("RGB"), for_check=True) for f in frames(what)]
    if kind == "Drawn greetings, memes and ads, one after the other":
        return slides([greeting(rng, Image.open(p).convert("RGB"), for_check=True) for p in what])
    if kind == "Drawn phone screens":
        return slides([screen(rng, Image.open(p).convert("RGB")) for p in what])
    return slides([Image.open(p) for p in what])


def is_junk(job):
    model = Interpreter(str(APP), num_threads=1)
    model.allocate_tensors()
    rng, keeps = random.Random(job[1]), []
    for picture in make(*job):
        file = io.BytesIO()
        picture.convert("RGB").save(file, "JPEG", quality=rng.randrange(40, 80))
        small = Image.open(file).resize((224, 224), Image.BILINEAR)
        if np.asarray(small.convert("L"), np.float32).std() <= EMPTY:
            continue
        model.set_tensor(model.get_input_details()[0]["index"], np.asarray(small, np.float32)[None])
        model.invoke()
        keeps.append(model.get_tensor(model.get_output_details()[0]["index"])[0][2])
    return len(keeps) >= 2 and 1 - np.mean(keeps) > SURE


def jobs():
    with open("pictures.csv") as file:
        rows = [r for r in csv.DictReader(file) if r["group"] != "train"]
    photos = defaultdict(list)
    for row in rows:
        path = Path("photos", f"{row['picture']}.jpg")
        if path.exists():
            photos["ordinary" if row["group"] in ("check keep", "test keep") else row["answer"]].append(path)
    rng = random.Random(7)
    videos = sorted(Path("videos").iterdir())
    some = lambda kind: rng.sample(photos[kind], rng.randrange(1, 5))
    for i in range(150):
        yield "Real ads, greetings and memes, one after the other", i, some("card")
        yield "Drawn greetings, memes and ads, one after the other", i, some("ordinary")
        yield "Moving video with words or an ad on it", i, str(rng.choice(videos))
        yield "Real screenshots, one after the other", i, some("screenshot")
        yield "Drawn phone screens", i, some("ordinary")
    for video in videos:
        yield "Ordinary videos (wrong)", 0, str(video)


if __name__ == "__main__":
    get()
    todo = list(jobs())
    with Pool() as pool:
        answers = pool.starmap(is_junk, [(job,) for job in todo], 8)
    found = defaultdict(list)
    for (kind, *_), answer in zip(todo, answers):
        found[kind].append(answer)
    for kind, answers in found.items():
        print(f"{kind}: {sum(answers)} of {len(answers)}, {np.mean(answers):.0%}")
