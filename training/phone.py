"""Draws phone screens: chats, lists, articles and photos with words below."""

from PIL import Image, ImageDraw, ImageFont

import fonts

WORDS = (
    "the of and to in is you that it for on are with as this be at have from or one had by word but not what all "
    "were we when your can said there use an each which she do how their if will up other about out many then them "
    "these so some her would make like him into time has look two more write go see number no way could people "
    "שלום מה נשמע אני בדרך תודה רבה היום מחר בערב אולי כן לא בסדר מצוין איפה אתם מגיע עוד מעט"
).split()
WIDTH = 360
GRAY = (130, 130, 130)
DARK = [(17, 24, 32), (0, 0, 0), (30, 30, 34)]
LIGHT = [(255, 255, 255), (240, 242, 245), (236, 229, 221)]
BUBBLES = [(220, 248, 198), (0, 92, 75), (255, 255, 255), (32, 44, 51)]


def screen(rng, photo):
    height = rng.choice([640, 720, 780, 800])
    is_dark = rng.random() < 0.4
    back = rng.choice(DARK if is_dark else LIGHT)
    ink = (235, 235, 235) if is_dark else (20, 20, 20)
    accent = tuple(rng.randrange(30, 230) for _ in range(3))
    image = Image.new("RGB", (WIDTH, height), back)
    draw = ImageDraw.Draw(image)

    def write(x, y, count, size, color):
        text = " ".join(rng.choice(WORDS) for _ in range(count))
        draw.text((x, y), text, font=ImageFont.truetype(rng.choice(fonts.HEBREW), size), fill=color)

    def bubble(y):
        width, tall = rng.randrange(90, 280), rng.choice([34, 54, 74, 120])
        x = WIDTH - width - 10 if rng.random() < 0.5 else 10
        draw.rounded_rectangle([x, y, x + width, y + tall], 12, fill=rng.choice([*BUBBLES, accent]))
        for line in range((tall - 10) // 20):
            write(x + 10, y + 8 + 20 * line, max(1, width // 55), 14, (20, 20, 20) if rng.random() < 0.5 else ink)
        return tall + 8

    def row(y):
        shape = draw.ellipse if rng.random() < 0.5 else draw.rectangle
        shape([12, y + 6, 52, y + 46], fill=tuple(rng.randrange(40, 240) for _ in range(3)))
        write(66, y + 8, 3, 16, ink)
        write(66, y + 30, 5, 12, GRAY)
        draw.line([66, y + 58, WIDTH, y + 58], fill=GRAY)
        return 60

    def text(y):
        write(14, y, rng.randrange(4, 8), rng.choice([14, 14, 14, 22]), ink)
        return rng.choice([22, 22, 22, 40])

    if rng.random() < 0.75:
        clock = f"{rng.randrange(24)}:{rng.randrange(60):02}"
        draw.text((14, 5), clock, font=ImageFont.truetype(rng.choice(fonts.LATIN), 13), fill=ink)
        for i in range(3):
            draw.rectangle([WIDTH - 20 * i - 24, 8, WIDTH - 20 * i - 12, 17], fill=ink)
    if rng.random() < 0.7:
        draw.rectangle([0, 24, WIDTH, 74], fill=accent if rng.random() < 0.6 else back)
        write(60, 38, 2, 18, (255, 255, 255) if sum(accent) < 420 else (0, 0, 0))

    y = 84
    kind = rng.choice([bubble, row, text, None])
    if kind is None:
        tall = int(WIDTH * rng.uniform(0.6, 1.1))
        image.paste(photo.resize((WIDTH, tall)), (0, y))
        y += tall + 8
        kind = text
    while y < height - 70:
        y += kind(y)
    if rng.random() < 0.6:
        draw.rectangle([0, height - 52, WIDTH, height], fill=back)
        for i in range(4):
            x = i * WIDTH // 4 + 34
            draw.ellipse([x, height - 40, x + 24, height - 16], fill=GRAY)
    return image
