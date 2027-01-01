"""Dibuja la lluvia. Se ejecuta a mano cuando se quiera cambiar; las imágenes se guardan en el repositorio.
Dos capas (lejos y cerca). Cada una es una tesela que se repite en vertical: al bajar su altura entera queda igual que al empezar."""
import random
from PIL import Image, ImageDraw
W, H, CORTE, DX, E = 1482, 612, 180, -119, 2   # ancho con márgenes, alto, margen de cada lado, deriva del viento, sobremuestreo
def tesela(n, largo, grueso, alfa, semilla):
    random.seed(semilla); im = Image.new("RGBA", (W * E, H * E), (200, 216, 255, 0)); d = ImageDraw.Draw(im)
    for i in range(n):
        x = (i + random.random()) * (W + 120) / n; y = random.uniform(0, H); l = largo * random.uniform(.55, 1); a = int(alfa * random.uniform(.5, 1))
        for ox, oy in ((0, 0), (-DX, -H)):
            x0, y0 = x + ox, y + oy; d.line([(x0 * E, y0 * E), ((x0 + DX * l / H) * E, (y0 + l) * E)], fill=(206, 220, 255, a), width=max(1, round(grueso * E)))
    return im.resize((W, H), Image.LANCZOS)
lejos, cerca = tesela(150, 34, 1.5, 120, 5), tesela(64, 62, 2.2, 205, 9)
lejos.save("lluvia_lejos.webp", lossless=True); cerca.save("lluvia_cerca.webp", lossless=True)
N = 12
for k in range(N):
    f = Image.new("RGBA", (W, H))
    for capa in (lejos, cerca):
        for j in (0, -1):
            g = Image.new("RGBA", (W, H)); g.paste(capa, (round(DX * (k / N + j)), round(H * (k / N + j)))); f.alpha_composite(g)
    f.crop((CORTE, 0, W - CORTE, H)).resize((748, 408), Image.LANCZOS).save(f"gotas_{k:02d}.webp", lossless=True)
