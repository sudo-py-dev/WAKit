"""Downloads the photos of pictures.csv, the fonts, and Google's model that the teaching starts from."""

import collections
import csv
import io
import re
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import quote
from urllib.request import urlopen

from PIL import Image

PHOTOS = "https://open-images-dataset.s3.amazonaws.com"
FONTS = "https://raw.githubusercontent.com/google/fonts/main"
START = "weights_mobilenet_v3_small_224_1.0_float_no_top_v2.h5"
START_AT = "https://storage.googleapis.com/tensorflow/keras-applications/mobilenet_v3"
EMOJI = "https://raw.githubusercontent.com/googlefonts/noto-emoji/v2.047/fonts/NotoColorEmoji.ttf"
FAMILIES = """
heebo rubik assistant secularone suezone varelaround amaticsc frankruhllibre davidlibre alef miriamlibre
karantina bellefair notoserifhebrew notosanshebrew notorashihebrew opensans gveretlevin solitreo fredoka
rubikbubbles rubikmonoone rubikdirt playpensanshebrew tinos arimo pacifico lobster dancingscript greatvibes
bangers anton satisfy caveat permanentmarker shadowsintolight playfairdisplay bebasneue oswald comicneue
sacramento parisienne luckiestguy righteous cookie kaushanscript courgette indieflower abrilfatface
""".split()


def read(url):
    return urlopen(url, timeout=30).read()


def photo(name):
    """Small copies are enough: the model sees 224 x 224."""
    file = Path("photos", f"{name}.jpg")
    if file.exists():
        return "there"
    try:
        image = Image.open(io.BytesIO(read(f"{PHOTOS}/{name.replace('_', '/', 1)}.jpg")))
        image.draft("RGB", (512, 512))
        image = image.convert("RGB")
        image.thumbnail((480, 480))
        image.save(file, quality=88)
        return "new"
    except OSError:
        return "gone"  # a few photos are not online any more


def family(name):
    """Most fonts are under the OFL license, some under Apache."""
    for place in (f"{FONTS}/ofl/{name}", f"{FONTS}/apache/{name}"):
        try:
            about = read(f"{place}/METADATA.pb").decode()
        except HTTPError:
            continue
        files = [f for f in re.findall(r'filename: "(.*?)"', about) if "Italic" not in f][:3]
        for file in files:
            Path("fonts", file).write_bytes(read(f"{place}/{quote(file)}"))
        return len(files)
    return 0


if __name__ == "__main__":
    for folder in ("photos", "fonts", "work"):
        Path(folder).mkdir(exist_ok=True)
    Path("work", START).write_bytes(read(f"{START_AT}/{START}"))
    Path("work", "emoji.ttf").write_bytes(read(EMOJI))
    with ThreadPoolExecutor(8) as pool:
        print("fonts:", sum(pool.map(family, FAMILIES)))
    with open("pictures.csv") as file:
        names = {row["picture"] for row in csv.DictReader(file)}
    with ThreadPoolExecutor(48) as pool:
        print("photos:", dict(collections.Counter(pool.map(photo, sorted(names)))))
