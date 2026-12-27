# Generator własnych tekstur Luck Visuals (białe z przezroczystością, barwione w grze)
import math, zlib, struct, os, json
N, SS = 64, 3
OUT = "src/main/resources/assets/luckvisuals/textures/fx"

def png(path, w, h, px):
    raw = b"".join(b"\0" + bytes(px[y*w*4:(y+1)*w*4]) for y in range(h))
    def chunk(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))

def clamp(v): return max(0.0, min(1.0, v))
def edge(d, soft=0.05): return clamp(0.5 - d / soft)          # d < 0 = wnętrze
def halo(r, k): return math.exp(-(r*r) * k) * clamp((1 - r) * 4)

def smooth(v): v = clamp(v); return v*v*(3-2*v)
def glow(d, k=5.5):                      # miękka poświata na zewnątrz kształtu
    return 0.62 * math.exp(-max(0.0, d) * k)
def fade(x, y): return smooth((1 - math.hypot(x, y)) * 3.5)   # nic nie dotyka krawędzi
def lit(d, x, y, soft=0.07, k=5.5):
    return clamp(max(edge(d, soft), glow(d, k))) * (fade(x, y) if d > 0 else 1)

def seg(px, py, ax, ay, bx, by):
    vx, vy, wx, wy = bx-ax, by-ay, px-ax, py-ay
    t = clamp((wx*vx+wy*vy)/(vx*vx+vy*vy))
    return math.hypot(wx-vx*t, wy-vy*t)
def poly(x, y, pts):                     # odległość ze znakiem do wielokąta
    d, inside = 9.0, False
    for i in range(len(pts)):
        ax, ay = pts[i]; bx, by = pts[i-1]
        d = min(d, seg(x, y, ax, ay, bx, by))
        if (ay > y) != (by > y) and x < (bx-ax)*(y-ay)/(by-ay)+ax: inside = not inside
    return -d if inside else d

STAR = [((0.56 if i % 2 == 0 else 0.27) * math.sin(i*math.pi/5), -(0.56 if i % 2 == 0 else 0.27) * math.cos(i*math.pi/5)) for i in range(10)]
def heart_pts():
    out = []
    for i in range(48):
        t = i/48*2*math.pi
        out.append((0.5*math.sin(t)**3, -0.5*(13*math.cos(t)-5*math.cos(2*t)-2*math.cos(3*t)-math.cos(4*t))/16 - 0.04))
    return out
HEART = heart_pts()

def dot(x, y):     return edge(math.hypot(x, y) - 0.9, 0.1)
def orb(x, y):
    r = math.hypot(x, y)
    return clamp(0.95*math.exp(-r*r*16) + 0.5*math.exp(-r*r*4)) * fade(x, y)
def star(x, y):    return lit(poly(x, y, STAR) - 0.05, x, y)
def heart(x, y):   return lit(poly(x, y, HEART) - 0.02, x, y)
def ring(x, y):
    d = abs(math.hypot(x, y) - 0.5) - 0.05
    return lit(d, x, y, 0.06, 8)
def diamond(x, y): return lit((abs(x)/0.4 + abs(y)/0.62 - 1) * 0.34, x, y)
def clover(x, y):
    d = min(math.hypot(x-px, y-py) - 0.23 for px, py in ((0.26,0),(-0.26,0),(0,0.26),(0,-0.26)))
    return lit(d, x, y, 0.07, 6)
def shard(x, y):   return lit(poly(x, y, [(0,-0.62),(0.3,0.4),(-0.34,0.26)]), x, y)
def flake(x, y):
    r = math.hypot(x, y); t = math.atan2(y, x)
    a = ((t + math.pi/6) % (math.pi/3)) - math.pi/6
    d = min(max(abs(r*math.sin(a)) - 0.045, r - 0.62), r - 0.13)
    return lit(d, x, y, 0.06, 9)
def puff(x, y):    return halo(math.hypot(x, y), 2.6) * 0.85
def streak(x, y):  # przekrój wstęgi: jasny środek i miękkie brzegi, stały wzdłuż
    return clamp(0.8*math.exp(-y*y*22) + 0.35*math.exp(-y*y*4)) * smooth((1-abs(y))*3) * clamp((1-abs(x))/0.4)   # końce nachodzą na sąsiedni odcinek

sprites = dict(dot=dot, orb=orb, star=star, ring=ring, diamond=diamond, clover=clover, shard=shard, flake=flake, puff=puff, heart=heart, streak=streak)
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
S, C = 2, 4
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
            for c, v in enumerate((110, 240, 160)):
                img[o+c] = round(img[o+c]*(1-a) + v*a)
png("/home/claude/work/tekstury.png", W, H, img)

# ── atlas: wszystko w jednej teksturze = jeden element GUI na całą partię ──
def build_atlas():
    order = ["dot", "orb", "star", "ring", "diamond", "clover", "shard", "flake", "puff", "heart", "streak"]
    A = 256
    atlas = [0] * (A * A * 4)
    def put(cell, alpha):
        ox, oy = (cell % 4) * N, (cell // 4) * N
        for j in range(N):
            for i in range(N):
                o = ((oy + j) * A + ox + i) * 4
                atlas[o:o+4] = [255, 255, 255, alpha(i, j)]
    for k, name in enumerate(order):
        put(k, lambda i, j, p=data[name]: p[(j * N + i) * 4 + 3])
    put(11, lambda i, j: 255)                                                                  # pełny kolor
    put(12, lambda i, j: round(clamp(N/2 - math.hypot(i+.5-N/2, j+.5-N/2) + .5) * 255))       # wygładzone koło
    put(13, lambda i, j: round(smooth((1 - math.hypot(i+.5-N/2, j+.5-N/2) / (N/2)) * 1.6) * 255))  # miękki cień
    png(f"{OUT}/atlas.png", A, A, atlas)
    open(f"{OUT}/atlas.png.mcmeta", "w").write(json.dumps({"texture": {"blur": True, "clamp": True}}))
    for name in order:
        for ext in (".png", ".png.mcmeta"):
            if os.path.exists(f"{OUT}/{name}{ext}"): os.remove(f"{OUT}/{name}{ext}")
build_atlas()
