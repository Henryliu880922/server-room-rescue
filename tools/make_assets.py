"""Makes the sounds and the launcher icon, so the project has no third-party art."""
import math, struct, sys, wave
from PIL import Image, ImageDraw
res = sys.argv[1]
SR = 44100
def save(name, notes, square=0.0):
    out = []
    for freq, start, length, vol in notes:
        a = int(start * SR); n = int(length * SR)
        out += [0.0] * max(0, a + n - len(out))
        for i in range(n):
            t = i / SR
            f = freq(t / length) if callable(freq) else freq
            s = math.sin(2 * math.pi * f * t)
            s = (1 - square) * s + square * (0.5 if s > 0 else -0.5)
            env = min(1, i / 200) * math.exp(-3.5 * i / n) * min(1, (n - i) / 400)
            out[a + i] += s * env * vol
    with wave.open(f"{res}/raw/{name}.wav", "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, x)) * 32000)) for x in out))
save("ok", [(880, 0, .09, .6), (1318, .07, .16, .6)])
save("alarm", [(1040, 0, .08, .6), (1040, .12, .08, .6)], .4)
save("wrong", [(170, 0, .22, .9)], .7)
save("lost", [(lambda k: 520 - 180 * k, 0, .6, .9)], .5)
save("click", [(1500, 0, .035, .7)], .3)
save("win", [(523, 0, .2, .5), (659, .13, .2, .5), (784, .26, .2, .5), (1047, .39, .5, .6)])

S = 768
im = Image.new("RGB", (S, S), "#10151C"); d = ImageDraw.Draw(im)
rows = [("#4ADE80", False), ("#FF5A52", True), ("#4ADE80", False)]
for i, (led, hot) in enumerate(rows):
    y = 168 + i * 150
    d.rounded_rectangle((128, y, 640, y + 126), 28, fill="#FF5A52" if hot else "#33404F")
    d.ellipse((168, y + 41, 212, y + 85), fill="#FFFFFF" if hot else led)
    if hot:
        d.rounded_rectangle((372, y + 22, 396, y + 74), 12, fill="#FFFFFF")
        d.ellipse((371, y + 82, 397, y + 108), fill="#FFFFFF")
    else:
        for k in range(5): d.rounded_rectangle((440 + k * 34, y + 38, 454 + k * 34, y + 88), 6, fill="#10151C")
im.resize((512, 512), Image.LANCZOS).save(sys.argv[2])
mask = Image.new("L", (S, S), 0); ImageDraw.Draw(mask).rounded_rectangle((16, 16, S - 16, S - 16), 160, fill=255)
im.putalpha(mask); im.resize((192, 192), Image.LANCZOS).save(f"{res}/drawable-xxxhdpi/ic_launcher.png")
