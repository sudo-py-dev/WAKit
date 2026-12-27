"""Makes one list of small pictures for a round of teaching, and the pictures to measure with.

python data.py 1    python data.py 2
"""

import csv
import io
import random
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image

SIDE = 224
ANSWERS = ["card", "screenshot", "keep"]

# What is drawn for each round on ordinary photos: how many, the answer, and how much each one counts
DRAWN = {
    1: [("greeting", 9000, "card", 1), ("screen", 2500, "screenshot", 0.7), ("dated", 2500, "keep", 1)],
    2: [("greeting", 12000, "card", 1), ("screen", 2500, "screenshot", 0.7), ("dated", 2500, "keep", 1)],
}
DRAWN_TO_CHECK = [("greeting to check", 600, "card", 1), ("dated", 400, "keep", 1)]


def small(image):
    return np.asarray(image.convert("RGB").resize((SIDE, SIDE), Image.BILINEAR), np.uint8)


def as_sent(image, rng):
    """WhatsApp makes pictures smaller, so they are not perfect."""
    file = io.BytesIO()
    image.convert("RGB").save(file, "JPEG", quality=rng.randrange(45, 93))
    return Image.open(file)


def make(what):
    from greeting import dated, greeting
    from phone import screen

    how, picture, seed = what
    rng = random.Random(seed)
    photo = Image.open(f"photos/{picture}.jpg").convert("RGB")
    if how == "photo":
        return small(photo)
    draw = {
        "greeting": greeting,
        "greeting to check": lambda r, p: greeting(r, p, for_check=True),
        "screen": screen,
        "dated": dated,
    }
    return small(as_sent(draw[how](rng, photo), rng))


def rows_of(round_number):
    with open("pictures.csv") as file:
        return [
            row
            for row in csv.DictReader(file)
            if str(round_number) in row["rounds"] and Path("photos", f"{row['picture']}.jpg").exists()
        ]


def plan(round_number):
    """Each line: how, picture, answer, how much it counts, and its group ("train" or what it measures)."""
    rows = rows_of(round_number)
    lines = [("photo", r["picture"], r["answer"], float(r["weight"]), r["group"]) for r in rows]
    rng = random.Random(3)
    for group, drawn in (("train", DRAWN[round_number]), ("check keep", DRAWN_TO_CHECK)):
        photos = [r["picture"] for r in rows if r["group"] == group and r["answer"] == "keep"]
        for how, count, answer, weight in drawn:
            to = group if group == "train" else f"check drawn {how.split()[0]}"
            lines += [(how, rng.choice(photos), answer, weight, to) for _ in range(count)]
    return lines


if __name__ == "__main__":
    number = int(sys.argv[1])
    lines = plan(number)
    size = (len(lines), SIDE, SIDE, 3)
    pictures = np.lib.format.open_memmap(f"work/pictures{number}.npy", "w+", np.uint8, size)
    with Pool() as pool:
        todo = [(how, picture, seed) for seed, (how, picture, *_) in enumerate(lines)]
        for i, picture in enumerate(pool.imap(make, todo, 64)):
            pictures[i] = picture
    pictures.flush()
    _, _, answers, weights, groups = zip(*lines)
    np.savez(f"work/list{number}.npz", answer=[ANSWERS.index(a) for a in answers], weight=weights, group=groups)
    print(len(lines), "pictures")
