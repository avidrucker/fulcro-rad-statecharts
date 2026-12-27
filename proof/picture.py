"""Puts the browser's screenshots side by side: results/before-and-after.png"""
import os
from PIL import Image, ImageDraw, ImageFont
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'results'))
F = lambda s: ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', s)
cols = [('tony', "Tony's code today"), ('pr37', 'With PR 37')]
rows = [('tidy-saved.png', '1. The user typed "  Sally Ann " and clicked Save. The app tidied the name on the screen.', 0),
        ('tidy-leave.png', '2. Right after that save, the user clicks "Inventory".', 0),
        ('tidy-reloaded.png', '3. Or: the user clicks Save again, reloads the page, and opens the customer.', 0)]
w, h = Image.open('pictures/tony/tidy-saved.png').size; top, bot, foot, pad, cap = 104, 460, 90, 30, 64
ph = bot - top + foot; W = 2 * w + 3 * pad
im = Image.new('RGB', (W, 70 + 3 * (cap + ph + pad)), 'white'); d = ImageDraw.Draw(im)
for i, (_, t) in enumerate(cols): d.text((pad + i * (w + pad), 18), t, fill='#1f4e8c', font=F(36))
y = 70
for f, t, _ in rows:
    d.text((pad, y + 14), t, fill='black', font=F(28)); y += cap
    for i, (v, _) in enumerate(cols):
        x = pad + i * (w + pad); a = Image.open(f'pictures/{v}/{f}')
        im.paste(a.crop((0, top, w, bot)), (x, y)); im.paste(a.crop((0, h - foot, w, h)), (x, y + bot - top))
        d.rectangle((x, y, x + w, y + ph), outline='#999', width=2)
    y += ph + pad
im.resize((W // 2, im.size[1] // 2)).save('before-and-after.png')
