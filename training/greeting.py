"""Draws greetings, quotes, memes and ads on ordinary photos, and photos with only a small date on them."""

from PIL import Image, ImageDraw, ImageEnhance, ImageFilter, ImageFont

import fonts
import words

WHITE, BLACK = (255, 255, 255), (0, 0, 0)
STRONG = [WHITE] * 4 + [BLACK, (255, 230, 0), (230, 20, 40), (255, 80, 170), (20, 60, 220), (255, 140, 0)]
STRONG += [(0, 130, 60), (120, 0, 140), (212, 175, 55)]
PAPER = [WHITE, (250, 243, 224), (20, 20, 20), (245, 222, 230)]


def against(color):
    return BLACK if sum(color) > 380 else WHITE


class Card:
    """One picture. Its sizes are shares of its width [w] and height [h]."""

    def __init__(self, photo, rng, for_check):
        self.rng, self.for_check = rng, for_check
        self.is_hebrew = rng.random() < 0.55
        shape = rng.choice([1, 1, 0.75, 0.8, 0.56, 1.33, 1.6])
        self.image = self.cut(photo, shape).resize((420, int(420 / shape)))
        self.w, self.h = self.image.size

    def cut(self, photo, shape):
        w, h = photo.size
        width, height = (int(h * shape), h) if w / h > shape else (w, int(w / shape))
        x, y = self.rng.randrange(w - width + 1), self.rng.randrange(h - height + 1)
        return photo.crop((x, y, x + width, y + height))

    def maybe(self, share):
        return self.rng.random() < share

    def text(self, hebrew, latin):
        return self.rng.choice(hebrew if self.is_hebrew else latin)

    def greeting(self):
        return self.text(words.GREETINGS_HEBREW, words.GREETINGS)

    def quote(self):
        return self.text(words.QUOTES_HEBREW, words.QUOTES)

    def any_words(self):
        return self.greeting() if self.maybe(0.75) else self.quote()

    def color(self):
        return tuple(self.rng.randrange(256) for _ in range(3))

    def fade(self):
        first, last = self.color(), self.color()
        mask = Image.linear_gradient("L").resize(self.image.size)
        ends = [Image.new("RGB", self.image.size, c) for c in (first, first if self.maybe(0.5) else last)]
        return Image.composite(*ends, mask)

    def write(self, text, box, size, color=None, stroke=None, font=None):
        """In the middle of [box], on as many lines as it needs. Returns where the next text can start."""
        left, y, right, bottom = box
        file = font or fonts.for_text(self.rng, text, self.for_check)
        draw = ImageDraw.Draw(self.image)
        face = ImageFont.truetype(file, max(9, int(size)))
        lines = [""]
        for word in text.split():
            longer = f"{lines[-1]} {word}".strip()
            if draw.textlength(longer, font=face) > right - left and lines[-1]:
                lines.append(word)
            else:
                lines[-1] = longer
        while max(draw.textlength(line, font=face) for line in lines) > right - left and face.size > 9:
            face = ImageFont.truetype(file, int(face.size * 0.88))
        color = color or self.rng.choice(STRONG)
        stroke = self.rng.choice([0, 0, 1, 2, 3]) if stroke is None else stroke
        has_shadow = self.maybe(0.4)
        for line in lines:
            x = left + (right - left - draw.textlength(line, font=face)) / 2
            if has_shadow:
                draw.text((x + 2, y + 2), line, font=face, fill=against(color))
            draw.text((x, y), line, font=face, fill=color, stroke_width=stroke, stroke_fill=against(color))
            y += face.size * 1.2
            if y > bottom:
                break
        return y

    def emoji(self, most):
        for _ in range(self.rng.randrange(1, most)):
            one = Image.new("RGBA", (136, 136))
            ImageDraw.Draw(one).text((0, 0), self.rng.choice(words.EMOJI), font=fonts.EMOJI, embedded_color=True)
            size = int(self.w * self.rng.uniform(0.07, 0.22))
            one = one.resize((size, size)).rotate(self.rng.uniform(-20, 20))
            low = int(self.h * 0.8) - size // 2
            at = self.rng.randrange(self.w - size), self.rng.choice([self.rng.randrange(self.h - size), low])
            self.image.paste(one, at, one)

    def on_photo(self):
        w, h, rng = self.w, self.h, self.rng
        if self.maybe(0.3):
            self.image = self.image.filter(ImageFilter.GaussianBlur(rng.uniform(1, 4)))
        if self.maybe(0.4):
            self.image = ImageEnhance.Brightness(self.image).enhance(rng.uniform(0.5, 1.3))
        if self.maybe(0.4):
            self.image = ImageEnhance.Color(self.image).enhance(rng.uniform(1.2, 2))
        top = h * rng.choice([0.04, 0.1, 0.3, 0.62, 0.75])
        y = self.write(self.greeting(), (w * 0.05, top, w * 0.95, h * 0.97), w * rng.uniform(0.09, 0.22))
        if self.maybe(0.55) and y < h * 0.85:
            self.write(self.any_words(), (w * 0.08, y + 4, w * 0.92, h * 0.97), w * rng.uniform(0.045, 0.1))
        if self.maybe(0.5):
            self.emoji(6)

    def on_paper(self):
        w, h, rng = self.w, self.h, self.rng
        self.image = self.fade() if self.maybe(0.5) else Image.new("RGB", (w, h), rng.choice(PAPER))
        is_dark = against(self.image.getpixel((w // 2, h // 2))) == WHITE
        if self.maybe(0.5):
            edge = int(w * rng.uniform(0.03, 0.08))
            box = [edge, edge, w - edge, h - edge]
            ImageDraw.Draw(self.image).rectangle(box, outline=rng.choice(STRONG), width=rng.randrange(1, 6))
        ink = WHITE if is_dark else rng.choice([BLACK, (120, 0, 40), (20, 40, 120)])
        box = (w * 0.12, h * rng.uniform(0.12, 0.35), w * 0.88, h * 0.9)
        y = self.write(self.any_words(), box, w * rng.uniform(0.08, 0.17), ink, 0)
        if self.maybe(0.4):
            soft = (230, 230, 230) if is_dark else (60, 60, 60)
            self.write(self.quote(), (w * 0.15, y + 12, w * 0.85, h * 0.95), w * 0.06, soft, 0)
        if self.maybe(0.6):
            self.emoji(7)

    def in_frame(self):
        w, h = self.w, self.h
        edge, tall = int(w * self.rng.uniform(0.05, 0.14)), int(h * self.rng.uniform(0.5, 0.68))
        is_text_first = self.maybe(0.5)
        photo, self.image = self.image.resize((w - 2 * edge, tall)), self.fade()
        self.image.paste(photo, (edge, h - tall - edge if is_text_first else edge))
        box = (edge, edge // 2, w - edge, h - tall - edge) if is_text_first else (edge, tall + edge + 4, w - edge, h)
        self.write(self.greeting(), box, w * self.rng.uniform(0.08, 0.15))
        if self.maybe(0.5):
            self.emoji(5)

    def meme(self):
        w, h = self.w, self.h
        font = self.rng.choice(fonts.HEBREW if self.is_hebrew else fonts.LATIN if self.for_check else fonts.POSTER)
        size = w * self.rng.uniform(0.08, 0.14)
        for top, bottom, share in ((0.02, 0.4, 1), (0.8, 1, 0.7)):
            if self.maybe(share):
                text = self.any_words()
                text = text.upper() if text.isascii() or self.is_hebrew else "WHEN YOU REALIZE"
                self.write(text, (w * 0.03, h * top, w * 0.97, h * bottom), size, WHITE, 3, font)

    def words_above(self):
        w, h = self.w, self.h
        tall, is_dark = int(h * self.rng.uniform(0.15, 0.35)), self.maybe(0.25)
        photo, self.image = self.image.resize((w, h - tall)), Image.new("RGB", (w, h), BLACK if is_dark else WHITE)
        self.image.paste(photo, (0, tall))
        box = (w * 0.04, tall * 0.12, w * 0.96, tall)
        self.write(self.any_words(), box, tall * self.rng.uniform(0.25, 0.5), WHITE if is_dark else BLACK, 0)

    def ad(self):
        w, h, rng = self.w, self.h, self.rng
        share, back = rng.choice([0.3, 0.45, 0.6]), self.color()
        top, bottom = (int(h * (1 - share)), h) if self.maybe(0.6) else (0, int(h * share))
        ImageDraw.Draw(self.image).rectangle([0, top, w, bottom], fill=back)
        ink = against(back)
        offer = lambda: self.text(words.ADS_HEBREW, words.ADS)
        y = self.write(offer(), (w * 0.05, top + 6, w * 0.95, bottom), w * rng.uniform(0.1, 0.22), ink, 0)
        for _ in range(rng.randrange(4)):
            if y < bottom - 14:
                y = self.write(offer(), (w * 0.08, y + 3, w * 0.92, bottom), w * rng.uniform(0.04, 0.08), ink, 0)
        if self.maybe(0.6):
            number = f"0{rng.randrange(50, 59)}-{rng.randrange(10**6, 10**7)}"
            self.write(number, (w * 0.2, h * 0.9, w * 0.8, h), w * 0.08)
        if self.maybe(0.5):
            size = int(w * 0.27)
            x, y = rng.randrange(w - size), rng.randrange(h - size)
            fill = rng.choice([(230, 20, 40), (255, 220, 0), (0, 120, 220)])
            ImageDraw.Draw(self.image).ellipse([x, y, x + size, y + size], fill=fill)
            self.write(rng.choice(words.PRICES), (x + 8, y + size * 0.3, x + size - 8, y + size), size * 0.35, WHITE, 1)
        if self.maybe(0.3):
            self.emoji(4)


KINDS = [Card.on_photo] * 3 + [Card.on_paper] * 2 + [Card.in_frame, Card.words_above]
KINDS += [Card.meme] * 2 + [Card.ad] * 2


def greeting(rng, photo, for_check=False):
    card = Card(photo, rng, for_check)
    rng.choice(KINDS)(card)
    return card.image


def dated(rng, photo):
    """An ordinary photo, with what a camera writes on it. It has words, and it is still a photo to keep."""
    image = photo.copy()
    draw = ImageDraw.Draw(image)
    w, h = image.size
    size = int(max(10, w * rng.uniform(0.025, 0.05)))
    font = ImageFont.truetype(rng.choice(fonts.LATIN), size)
    clock = f"{rng.randrange(24)}:{rng.randrange(60):02}"
    day = f"{rng.randrange(1, 29):02}.{rng.randrange(1, 13):02}.{rng.randrange(2010, 2026)}"
    text = rng.choice([day, f"{day} {clock}", clock, "AI CAMERA", "Shot on my phone", "© Photo by Dana"])
    x = rng.choice([w * 0.03, w * 0.97 - draw.textlength(text, font=font)])
    draw.text((x, h - size * 1.6), text, font=font, fill=rng.choice([(255, 140, 0), WHITE, (255, 220, 60)]))
    return image
