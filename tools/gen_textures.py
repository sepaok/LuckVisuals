# Generator własnych tekstur Luck Visuals (białe z przezroczystością, barwione w grze)
import math, zlib, struct, os, json
N, SS = 32, 4
OUT = "src/main/resources/assets/luckvisuals/textures/fx"

def png(path, w, h, px):
    raw = b"".join(b"\0" + bytes(px[y*w*4:(y+1)*w*4]) for y in range(h))
    def chunk(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))

def clamp(v): return max(0.0, min(1.0, v))
def edge(d, soft=0.05): return clamp(0.5 - d / soft)          # d < 0 = wnętrze
def halo(r, k): return math.exp(-(r*r) * k) * clamp((1 - r) * 4)

def dot(x, y):     return edge(math.hypot(x, y) - 0.9, 0.12)
def orb(x, y):
    r = math.hypot(x, y)
    return clamp(edge(r - 0.28, 0.16) + 0.6 * halo(r, 4.5))
def star(x, y):
    a, b = abs(x), abs(y)
    d = a**0.5 + b**0.5 - 0.96                                 # czteroramienna gwiazdka
    return clamp(edge(d, 0.12) + 0.4 * halo(math.hypot(x, y), 9))
def ring(x, y):
    r = math.hypot(x, y); d = abs(r - 0.68)
    return clamp(edge(d - 0.07, 0.07) + 0.35 * math.exp(-d*d*60))
def diamond(x, y):
    d = abs(x) / 0.62 + abs(y) / 0.9 - 1
    return clamp(edge(abs(d + 0.08) - 0.08, 0.1) + 0.35 * edge(d, 0.1))
def clover(x, y):
    d = min(math.hypot(x - px, y - py) - 0.36 for px, py in ((0.4,0),(-0.4,0),(0,0.4),(0,-0.4)))
    return edge(d, 0.08) * (0.55 + 0.45 * clamp(math.hypot(x, y) * 1.6))
def shard(x, y):
    d = max(-y * 0.45 + abs(x) * 1.0 - 0.36, y - 0.6)
    return edge(d, 0.08) * (0.65 + 0.35 * clamp(x * 3 + 0.5))
def flake(x, y):
    r = math.hypot(x, y); t = math.atan2(y, x)
    a = ((t + math.pi/6) % (math.pi/3)) - math.pi/6
    arm = edge(max(abs(r * math.sin(a)) - 0.06, r - 0.85), 0.08)
    return clamp(arm + edge(r - 0.2, 0.1) + 0.2 * halo(r, 5))
def puff(x, y):    return halo(math.hypot(x, y), 2.6) * 0.85

sprites = dict(dot=dot, orb=orb, star=star, ring=ring, diamond=diamond, clover=clover, shard=shard, flake=flake, puff=puff)
os.makedirs(OUT, exist_ok=True)
data = {}
for name, f in sprites.items():
    px = []
    for j in range(N):
        for i in range(N):
            a = sum(f((i + (sx+.5)/SS) / N * 2 - 1, (j + (sy+.5)/SS) / N * 2 - 1) for sx in range(SS) for sy in range(SS)) / SS**2
            px += [255, 255, 255, round(clamp(a) * 255)]
    data[name] = px
    png(f"{OUT}/{name}.png", N, N, px)
    open(f"{OUT}/{name}.png.mcmeta", "w").write(json.dumps({"texture": {"blur": True, "clamp": True}}))

# podgląd (powiększony, zielone na czarnym)
S, C = 4, 3
cell = N*S + 24
rows = (len(data) + C - 1) // C
W, H = cell*C, cell*rows
img = [v for _ in range(W*H) for v in (8, 14, 10, 255)]
for k, px in enumerate(data.values()):
    ox, oy = (k % C)*cell + 12, (k // C)*cell + 12
    for y in range(N*S):
        for x in range(N*S):
            a = px[((y//S)*N + x//S)*4 + 3] / 255
            o = ((oy+y)*W + ox+x)*4
            for c, v in enumerate((57, 224, 122)):
                img[o+c] = round(img[o+c]*(1-a) + v*a)
png("/home/claude/work/tekstury.png", W, H, img)
