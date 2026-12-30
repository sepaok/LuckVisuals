package pl.sepaok.luckvisuals.knife;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Własne modele noży (bez zależności od gry). Układ: x od rękojeści do czubka, y ku grzbietowi, z grubość.
 * Części ruchome: 0 = korpus, 1 i 2 = elementy obracane wokół swojej osi (rączki motylka, ostrze składanego).
 */
public final class KnifeGeo {
    private KnifeGeo() {}

    public static final String[] KNIVES = {"Karambit", "Motylkowy", "Bagnet", "Flip", "Sztylet"};
    public static final String[] FINISHES = {"Ruby", "Sapphire", "Emerald", "Black Pearl", "Bright Water", "Fade",
            "Marble Fade", "Doppler", "Tiger Tooth", "Stal",
            "Crimson", "Lore", "Autotronic", "Czarny", "Biały"};
    public static final int KARAMBIT = 0, BUTTERFLY = 1, BAYONET = 2, FLIP = 3, STILETTO = 4;

    public static final class Tri {
        public final float[] v = new float[9];
        public final int[] c = new int[3];
        public final float nx, ny, nz, gloss;
        public final int part;
        Tri(float[] p, int c0, int c1, int c2, float gloss, int part) {
            System.arraycopy(p, 0, v, 0, 9);
            c[0] = c0; c[1] = c1; c[2] = c2;
            float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2], bx = p[6] - p[0], by = p[7] - p[1], bz = p[8] - p[2];
            float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
            float l = (float) Math.sqrt(x * x + y * y + z * z);
            if (l < 1e-9f) l = 1;
            nx = x / l; ny = y / l; nz = z / l;
            this.gloss = gloss; this.part = part;
        }
    }

    /** Osie obrotu części 1 i 2 (x, y). */
    public static float[] pivot(int knife, int part) {
        if (knife == BUTTERFLY) return new float[]{0.1f, part == 1 ? 0.55f : -0.55f};
        return new float[]{0.1f, knife == STILETTO ? 0f : 0.05f}; // składany
    }

    private static final Map<Integer, List<Tri>> CACHE = new HashMap<>();

    public static List<Tri> get(int knife, int finish) {
        return CACHE.computeIfAbsent(knife * 100 + finish, k -> new Builder(finish).build(knife));
    }

    // ───────── kolory wykończeń ─────────
    private static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t),
                bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    private static int ramp(double t, int... cols) {
        t = Math.max(0, Math.min(0.9999, t)) * (cols.length - 1);
        int i = (int) t;
        return mix(cols[i], cols[i + 1], t - i);
    }

    /** Kolor ostrza w punkcie (x, y). */
    static int finish(int f, double x, double y) {
        double swirl = Math.sin(x * 0.9 + 1.8 * Math.sin(y * 1.7 + x * 0.35));
        return switch (f) {
            case 0 -> ramp(0.55 + 0.4 * swirl, 0x5a0410, 0xb00b2a, 0xe81e45, 0xff6b81);
            case 1 -> ramp(0.55 + 0.4 * swirl, 0x061247, 0x0b33a8, 0x1f6dff, 0x7fc4ff);
            case 2 -> ramp(0.55 + 0.4 * swirl, 0x02301c, 0x057a41, 0x10c46a, 0x8dffc0);
            case 3 -> ramp(0.5 + 0.5 * Math.sin(x * 0.75 + 2.2 * Math.sin(y * 1.3 - x * 0.4)), 0x07070d, 0x141a3a, 0x3b1d63, 0x0d4d57, 0x0a0a12);
            case 4 -> { // jasne fale na granacie
                double w = Math.abs(Math.sin(x * 1.35 + 2.1 * Math.sin(y * 2.3 + x * 0.5)));
                yield w < 0.34 ? mix(0xbfefff, 0x2f9fd0, w / 0.34) : ramp((w - 0.34) / 0.66, 0x14639a, 0x0a3563, 0x061d3d);
            }
            case 5 -> ramp((x + y * 0.5) / 9.5, 0xf6cf55, 0xf2894a, 0xe0487a, 0x9447c9, 0x4a5fd0);
            case 6 -> ramp(0.5 + 0.55 * Math.sin(x * 0.62 + 1.4 * Math.sin(y * 1.4) - 0.6), 0x1d3fd1, 0x2f6fe8, 0xf4d03a, 0xf08a24, 0xd91e2e);
            case 7 -> ramp(0.5 + 0.5 * Math.sin(x * 0.55 + 2.4 * Math.sin(y * 1.1 + x * 0.3)), 0x0b0716, 0x2a0f6b, 0x8a1fa8, 0xff3fae, 0x3050d8);
            case 8 -> mix(0xf5a81c, 0x3a1c03, Math.pow(Math.abs(Math.sin(x * 2.6 + y * 1.1 + 1.3 * Math.sin(y * 3.1))), 6));
            case 10 -> { // czerwień z czarną pajęczyną wokół środka na ostrzu
                double dx = x - 4.2, dy = y - 0.2, r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
                double spoke = Math.abs(Math.sin(a * 4)) * r, ring = Math.abs(((r + 0.22 * Math.abs(Math.sin(a * 4))) % 1.5) - 0.75);
                yield spoke < 0.2 || ring > 0.6 ? 0x120306 : ramp(0.5 + 0.4 * swirl, 0x6e0712, 0xb3101f, 0xd6202c);
            }
            case 11 -> { // złoto z ciemnozielonymi ornamentami
                double v = Math.sin(x * 2.1 + 1.6 * Math.sin(y * 3.2)) * Math.sin(y * 2.7 + 1.4 * Math.sin(x * 1.3));
                yield Math.abs(v) < 0.16 ? 0x2c3d12 : v < -0.5 ? 0x6b5410 : ramp(0.5 + 0.45 * swirl, 0x9a7416, 0xd9aa2b, 0xf7dc73);
            }
            case 12 -> { // czerwony lakier przechodzący w ciemną siatkę z chromem
                if (y > 0.12 + 0.18 * Math.sin(x * 1.1)) yield ramp(0.55 + 0.4 * swirl, 0x5c060c, 0xc41420, 0xf0424a);
                double u = Math.abs(((x + y) % 0.95 + 0.95) % 0.95 - 0.475), w = Math.abs(((x - y) % 0.95 + 0.95) % 0.95 - 0.475);
                yield u < 0.13 || w < 0.13 ? 0xaeb8c0 : 0x16181d;
            }
            case 13 -> ramp(0.5 + 0.4 * swirl, 0x0b0c0f, 0x15171b, 0x23262c);
            case 14 -> ramp(0.5 + 0.4 * swirl, 0xd9dee3, 0xf1f3f5, 0xffffff);
            default -> ramp(0.5 + y * 0.35, 0x77838a, 0xaab4ba, 0xdfe6ea);
        };
    }

    /** Kolor wstawek na rękojeści. */
    public static int accent(int f) {
        return new int[]{0xd4153a, 0x1f66f0, 0x10b863, 0x4b2a86, 0x2aa7d8, 0xe0487a, 0xf08a24, 0x9b2bd0, 0xf5a81c, 0x8a969e, 0xc8121f, 0xd9aa2b, 0xe0262f, 0x17191d, 0xf2f4f6}[f];
    }

    private interface Paint { int at(double x, double y); }

    private static final class Builder {
        private final List<Tri> out = new ArrayList<>();
        private final int fin;
        private int part;
        Builder(int fin) { this.fin = fin; }

        private final Paint blade = (x, y) -> finish(fin(), x, y);
        private int fin() { return fin; }
        private static Paint flat(int c) { return (x, y) -> c; }

        private static final Paint STEEL = flat(0xa3adb3), GUN = flat(0x4a5258), BLACK = flat(0x262a31), DARK = flat(0x0a0b0e);

        List<Tri> build(int knife) {
            switch (knife) {
                case KARAMBIT -> karambit();
                case BUTTERFLY -> butterfly();
                case BAYONET -> bayonet();
                case FLIP -> flip();
                default -> stiletto();
            }
            return out;
        }

        private void karambit() {
            double[][] b = {{2.9, 1.05, 1}, {5.0, 1.35}, {7.4, 0.75}, {9.1, -0.9}, {9.9, -3.9, 1}, {8.3, -2.1}, {6.6, -0.95}, {4.8, -0.55}, {2.9, -0.8, 1}};
            part(b, 0.34, 0.3, blade, STEEL, 0, 0.8, 0.08);
            line(new double[][]{{3.7, 0.7}, {5.6, 0.75}, {7.2, 0.15}, {8.4, -1.1}}, 0.12, 0.175, DARK);
            for (int i = 0; i < 6; i++) { // nacięcia na grzbiecie przy rękojeści
                double x = 3.0 + i * 0.3, y = 1.0 + 0.16 * Math.min(1, i / 4.0);
                part(new double[][]{{x, y, 1}, {x + 0.27, y + 0.03, 1}, {x + 0.06, y + 0.36, 1}}, 0.24, 0.04, BLACK, BLACK, 0, 0.5, 0.3);
            }
            // rękojeść z trzema wcięciami na palce
            part(new double[][]{{-2.3, 0.5, 1}, {-0.6, 1.02}, {1.4, 0.9}, {3.3, 1.12, 1}, {3.3, -0.9, 1}, {2.55, -1.2, 1}, {1.75, -0.55}, {0.95, -1.2, 1},
                    {0.15, -0.55}, {-0.65, -1.2, 1}, {-1.55, -0.6}, {-2.4, -0.85, 1}}, 0.75, 0.2, BLACK, BLACK, 0, 0.3, 0.45);
            for (double x : new double[]{-1.2, 0.3, 1.8}) { // wstawki w kratkę
                for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) {
                    double cx = x + i * 0.28 + (j % 2) * 0.14, cy = -0.12 + j * 0.25;
                    part(new double[][]{{cx - 0.12, cy, 1}, {cx, cy - 0.11, 1}, {cx + 0.12, cy, 1}, {cx, cy + 0.11, 1}}, 0.82, 0.02, GUN, GUN, 0, 0.5, 0.9);
                }
            }
            line(new double[][]{{-1.6, 0.66}, {0.2, 0.78}, {2.4, 0.7}}, 0.12, 0.385, flat(accent(fin)));
            ring(-3.25, -0.15, 0.72, 1.3, 0.7, BLACK);
            part(new double[][]{{-4.3, 0.45, 1}, {-5.25, 1.0, 1}, {-4.45, -0.15, 1}}, 0.4, 0.08, BLACK, BLACK, 0, 0.6, 0.4); // kolec
            disc(2.95, 0.1, 0.24, 0.9, STEEL);
            disc(-2.0, -0.15, 0.2, 0.9, STEEL);
        }

        private void butterfly() {
            double[][] b = {{0.1, 0.45, 1}, {1.2, 0.72}, {3.6, 0.55}, {6.2, 0.95}, {8.4, 1.55}, {10.2, 1.9, 1}, {9.3, 0.55}, {7.2, -0.45}, {4.6, -0.62}, {2.2, -0.5},
                    {1.2, -0.78}, {0.1, -0.45, 1}};
            part(b, 0.3, 0.32, blade, STEEL, 0, 0.85, 0.08);
            line(new double[][]{{5.6, 0.45}, {7.4, 0.55}, {8.8, 1.15}}, 0.1, 0.155, DARK);
            for (double x : new double[]{1.9, 2.9, 3.9}) disc(x, 0.02, 0.3, 0.32, DARK); // trzy otwory w ostrzu
            disc(0.1, 0, 0.5, 0.42, GUN);
            for (int side = 1; side <= 2; side++) {
                part = side;
                double s = side == 1 ? 1 : -1;
                double[][] h = {{0.55, 0.55 * s, 1}, {0.25, 1.05 * s, 1}, {-1.8, 1.32 * s}, {-4.2, 1.3 * s}, {-6.4, 1.3 * s}, {-7.9, 1.55 * s, 1},
                        {-8.1, 0.85 * s, 1}, {-6.4, 0.45 * s}, {-4.2, 0.4 * s}, {-1.8, 0.45 * s}, {-0.1, 0.25 * s, 1}};
                part(h, 0.6, 0.18, BLACK, BLACK, 0, 0.35, 0.5);
                line(new double[][]{{-0.7, 0.62 * s}, {-2.4, 0.64 * s}, {-4.2, 0.6 * s}, {-6.0, 0.63 * s}, {-7.4, 0.95 * s}}, 0.22, 0.31, flat(accent(fin)));
                for (int i = 0; i < 6; i++) disc(-1.3 - i * 1.05, (1.02 + (i > 4 ? 0.08 : 0)) * s, 0.22, 0.62, DARK); // rząd otworów
                disc(0.1, 0.55 * s, 0.24, 0.72, STEEL);
                disc(-7.6, 1.15 * s, 0.17, 0.72, STEEL);
            }
            part = 0;
        }

        private void bayonet() {
            part(new double[][]{{0.6, 0.85, 1}, {5.8, 0.85, 1}, {7.2, 0.6}, {8.8, 0.8, 1}, {11.2, 0.2, 1}, {9.2, -0.85}, {6.6, -1.05}, {0.6, -0.95, 1}},
                    0.42, 0.42, blade, STEEL, 0, 0.75, 0.08);
            for (int i = 0; i < 7; i++) { // piła na grzbiecie
                double x = 1.3 + i * 0.62;
                part(new double[][]{{x, 0.8, 1}, {x + 0.56, 0.8, 1}, {x + 0.08, 1.32, 1}}, 0.3, 0.05, blade, STEEL, 0, 0.7, 0.3);
            }
            line(new double[][]{{1.3, 0.2}, {7.6, 0.2}}, 0.16, 0.215, DARK);
            line(new double[][]{{1.3, -0.25}, {6.8, -0.25}}, 0.1, 0.215, DARK);
            line(new double[][]{{8.3, 0.05}, {9.1, 0.08}}, 0.46, 0.22, DARK); // owalny otwór
            disc(8.3, 0.05, 0.23, 0.44, DARK);
            disc(9.1, 0.08, 0.23, 0.44, DARK);
            // jelec z pierścieniem w kolorze wykończenia
            part(new double[][]{{-0.1, 1.55, 1}, {0.7, 1.55, 1}, {0.7, -1.55, 1}, {0.2, -1.8}, {-0.1, -1.5, 1}}, 0.95, 0.16, blade, STEEL, 0, 0.7, 0.6);
            ring(0.3, 2.15, 0.44, 0.78, 0.45, flat(finish(fin, 0.3, 2.15)));
            part(new double[][]{{-5.3, 0.78, 1}, {-2.6, 0.72}, {-0.1, 0.78, 1}, {-0.1, -0.78, 1}, {-2.6, -0.92}, {-5.3, -0.78, 1}}, 0.95, 0.28, BLACK, BLACK, 0, 0.3, 0.45);
            for (int i = 0; i < 8; i++) { // żeberka rękojeści
                double x = -4.95 + i * 0.6;
                part(new double[][]{{x, 0.82, 1}, {x + 0.24, 0.82, 1}, {x + 0.24, -0.92, 1}, {x, -0.92, 1}}, 1.04, 0.07, DARK, DARK, 0, 0.3, 0.9);
            }
            part(new double[][]{{-6.3, 0.85, 1}, {-5.3, 0.95, 1}, {-5.3, -0.95, 1}, {-6.3, -0.85, 1}, {-6.7, 0, 1}}, 1.05, 0.18, blade, STEEL, 0, 0.7, 0.6);
            disc(-5.85, 0, 0.3, 1.12, GUN);
        }

        private void flip() {
            part = 1; // wygięte do góry ostrze z piłką przy nasadzie
            part(new double[][]{{0, 0.7, 1}, {2.2, 0.72}, {4.8, 1.0}, {7.4, 1.65}, {10.0, 2.75, 1}, {8.6, 1.1}, {6.8, -0.1}, {4.4, -0.85}, {2.0, -0.9}, {0, -0.7, 1}},
                    0.32, 0.36, blade, STEEL, 0, 0.85, 0.08);
            for (int i = 0; i < 6; i++) {
                double x = 1.0 + i * 0.36;
                part(new double[][]{{x, 0.68, 1}, {x + 0.33, 0.68, 1}, {x + 0.05, 1.02, 1}}, 0.22, 0.04, blade, STEEL, 0, 0.6, 0.3);
            }
            line(new double[][]{{2.0, 0.1}, {4.6, 0.25}, {6.8, 0.85}, {8.3, 1.65}}, 0.14, 0.17, DARK);
            disc(1.1, 0.0, 0.28, 0.42, flat(accent(fin)));
            part = 0;
            Paint olive = flat(0x6a6c52), groove = flat(0x41432f);
            double[][] h = {{-6.6, 0.3, 1}, {-4.8, 0.95}, {-2.0, 0.85}, {0.5, 1.02, 1}, {0.7, -0.8, 1}, {-0.3, -1.3, 1}, {-1.2, -0.62}, {-2.6, -0.95},
                    {-4.8, -1.0}, {-6.6, -0.65, 1}, {-7.1, -0.2}};
            part(h, 0.75, 0.25, olive, olive, 0, 0.3, 0.5);
            for (int i = 0; i < 9; i++) { // rowki na rękojeści
                double x = -5.6 + i * 0.52;
                line(new double[][]{{x, -0.55}, {x + 0.3, 0.55}}, 0.14, 0.385, groove);
            }
            disc(0.0, 0.1, 0.42, 0.9, flat(accent(fin)));
            disc(0.0, 0.1, 0.18, 0.96, STEEL);
            disc(-6.1, -0.15, 0.3, 0.9, flat(accent(fin)));
        }

        private void stiletto() {
            part = 1; // bardzo długie, cienkie ostrze sztyletowe
            part(new double[][]{{0.2, 0.42, 1}, {2.0, 0.62}, {6.5, 0.45}, {9.8, 0.26}, {12.8, 0.0, 1}, {9.8, -0.26}, {6.5, -0.45}, {2.0, -0.62}, {0.2, -0.42, 1}},
                    0.28, 0.42, blade, STEEL, 0, 0.9, 0.07);
            line(new double[][]{{0.9, 0.0}, {10.2, 0.0}}, 0.09, 0.146, DARK);
            part = 0;
            Paint wood = flat(0x6e3a20), grain = flat(0x431f10);
            part(new double[][]{{-5.6, 0.62, 1}, {-3.2, 0.55}, {-0.9, 0.62, 1}, {-0.9, -0.62, 1}, {-3.2, -0.55}, {-5.6, -0.62, 1}}, 0.75, 0.22, wood, wood, 0, 0.55, 0.45);
            line(new double[][]{{-5.3, 0.22}, {-3.6, 0.08}, {-1.3, 0.24}}, 0.1, 0.385, grain);
            line(new double[][]{{-5.2, -0.28}, {-3.0, -0.18}, {-1.2, -0.3}}, 0.08, 0.385, grain);
            // srebrne okucia, wąsy jelca i przycisk
            part(new double[][]{{-0.95, 0.66, 1}, {0.35, 0.6, 1}, {0.35, -0.6, 1}, {-0.95, -0.66, 1}}, 0.86, 0.14, STEEL, STEEL, 0, 0.85, 0.6);
            for (int s = -1; s <= 1; s += 2) {
                part(new double[][]{{-0.3, 0.55 * s, 1}, {0.2, 0.55 * s, 1}, {0.25, 1.15 * s}, {0.55, 1.45 * s, 1}, {-0.1, 1.35 * s}, {-0.35, 1.0 * s}}, 0.42, 0.08, STEEL, STEEL, 0, 0.85, 0.5);
                disc(0.2, 1.45 * s, 0.24, 0.46, STEEL);
            }
            part(new double[][]{{-6.9, 0.7, 1}, {-5.5, 0.68, 1}, {-5.5, -0.68, 1}, {-6.9, -0.7, 1}, {-7.25, 0}}, 0.88, 0.16, STEEL, STEEL, 0, 0.85, 0.6);
            disc(-1.8, 0.0, 0.3, 0.92, flat(accent(fin)));
            disc(-0.3, 0.0, 0.18, 0.94, DARK);
        }

        // ───────── budowanie brył ─────────
        private void tri(double[] a, double[] b, double[] c, Paint p, double gloss) {
            float[] v = {(float) a[0], (float) a[1], (float) a[2], (float) b[0], (float) b[1], (float) b[2], (float) c[0], (float) c[1], (float) c[2]};
            out.add(new Tri(v, p.at(a[0], a[1]), p.at(b[0], b[1]), p.at(c[0], c[1]), (float) gloss, part));
        }

        /** Duże trójkąty dzielimy, żeby wzór na ostrzu miał gdzie się narysować. */
        private void face(double[] a, double[] b, double[] c, Paint p, double gloss, int depth) {
            double ab = Math.hypot(a[0] - b[0], a[1] - b[1]), bc = Math.hypot(b[0] - c[0], b[1] - c[1]), ca = Math.hypot(c[0] - a[0], c[1] - a[1]);
            double m = Math.max(ab, Math.max(bc, ca));
            if (m < (fin >= 10 ? 0.34 : 0.55) || depth > 8) { tri(a, b, c, p, gloss); return; }
            if (m == ab) { double[] d = mid(a, b); face(a, d, c, p, gloss, depth + 1); face(d, b, c, p, gloss, depth + 1); }
            else if (m == bc) { double[] d = mid(b, c); face(a, b, d, p, gloss, depth + 1); face(a, d, c, p, gloss, depth + 1); }
            else { double[] d = mid(c, a); face(a, b, d, p, gloss, depth + 1); face(d, b, c, p, gloss, depth + 1); }
        }

        private static double[] mid(double[] a, double[] b) { return new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2}; }

        /** Wyciągnięty wielokąt z fazą; rim = grubość samej krawędzi jako ułamek th (ostrze ~0.08). */
        private void part(double[][] pts, double th, double bevel, Paint col, Paint edge, double z, double gloss, double rim) {
            if (col == blade) bevel *= 0.45; // wąska krawędź ostrza
            if (col != blade) col = tint(col);
            edge = tint(edge);
            double[][] p = spline(pts, 6), q = inset(p, bevel);
            for (int[] t : ears(q)) {
                face(at(q[t[0]], z + th / 2), at(q[t[1]], z + th / 2), at(q[t[2]], z + th / 2), col, gloss, 0);
                face(at(q[t[0]], z - th / 2), at(q[t[2]], z - th / 2), at(q[t[1]], z - th / 2), col, gloss, 0);
            }
            double r = th * rim / 2;
            for (int i = 0; i < p.length; i++) {
                int j = (i + 1) % p.length;
                for (int s = -1; s <= 1; s += 2) {
                    tri(at(p[i], z + s * r), at(p[j], z + s * r), at(q[j], z + s * th / 2), edge, gloss * 0.8);
                    tri(at(p[i], z + s * r), at(q[j], z + s * th / 2), at(q[i], z + s * th / 2), edge, gloss * 0.8);
                }
                tri(at(p[i], z - r), at(p[j], z - r), at(p[j], z + r), edge, gloss);
                tri(at(p[i], z - r), at(p[j], z + r), at(p[i], z + r), edge, gloss);
            }
        }

        /** Czarne i białe wykończenie obejmują też rękojeść i okucia; jasność detali zostaje, żeby było je widać. */
        private Paint tint(Paint p) {
            if (fin != 13 && fin != 14) return p;
            return (x, y) -> {
                int c = p.at(x, y), lum = (((c >> 16) & 255) + ((c >> 8) & 255) + (c & 255)) / 3;
                int v = fin == 13 ? (lum < 20 ? 5 : 12 + lum / 4) : (lum < 20 ? 108 : 222 + lum / 7);
                return v << 16 | v << 8 | v;
            };
        }

        private static double[] at(double[] p, double z) { return new double[]{p[0], p[1], z}; }

        private void disc(double x, double y, double r, double th, Paint col) {
            double[][] pts = new double[14][];
            for (int i = 0; i < 14; i++) pts[i] = new double[]{x + r * Math.cos(Math.PI * i / 7), y + r * Math.sin(Math.PI * i / 7), 1};
            part(pts, th, r * 0.3, col, col, 0, 0.7, 0.6);
        }

        private void ring(double x, double y, double r0, double r1, double th, Paint col) {
            col = tint(col);
            int n = 24;
            double[][] prof = {{r0, 0}, {r0 + 0.1, th / 2}, {r1 - 0.1, th / 2}, {r1, 0}, {r1 - 0.1, -th / 2}, {r0 + 0.1, -th / 2}};
            for (int i = 0; i < n; i++) {
                double a = 2 * Math.PI * i / n, b = 2 * Math.PI * (i + 1) / n;
                for (int k = 0; k < 6; k++) {
                    double[] p = prof[k], q = prof[(k + 1) % 6];
                    double[] ap = {x + p[0] * Math.cos(a), y + p[0] * Math.sin(a), p[1]}, aq = {x + q[0] * Math.cos(a), y + q[0] * Math.sin(a), q[1]};
                    double[] bp = {x + p[0] * Math.cos(b), y + p[0] * Math.sin(b), p[1]}, bq = {x + q[0] * Math.cos(b), y + q[0] * Math.sin(b), q[1]};
                    tri(ap, aq, bq, col, 0.6);
                    tri(ap, bq, bp, col, 0.6);
                }
            }
        }

        /** Płaski pasek po obu stronach (żłobek albo wstawka). */
        private void line(double[][] pts, double w, double z, Paint col) {
            for (int i = 0; i + 1 < pts.length; i++) {
                double dx = pts[i + 1][0] - pts[i][0], dy = pts[i + 1][1] - pts[i][1], l = Math.hypot(dx, dy);
                double nx = -dy / l * w / 2, ny = dx / l * w / 2;
                for (int s = -1; s <= 1; s += 2) {
                    double[] a = {pts[i][0] + nx, pts[i][1] + ny, z * s}, b = {pts[i + 1][0] + nx, pts[i + 1][1] + ny, z * s};
                    double[] c = {pts[i + 1][0] - nx, pts[i + 1][1] - ny, z * s}, d = {pts[i][0] - nx, pts[i][1] - ny, z * s};
                    if (s > 0) { tri(a, c, b, col, 0.5); tri(a, d, c, col, 0.5); }
                    else { tri(a, b, c, col, 0.5); tri(a, c, d, col, 0.5); }
                }
            }
        }
    }

    // ───────── wielokąty ─────────
    /** Gładki obrys (Catmull-Rom); punkt z trzecią wartością to ostry róg. Wynik przeciwnie do zegara. */
    private static double[][] spline(double[][] pts, int n) {
        List<double[]> out = new ArrayList<>();
        int len = pts.length;
        for (int i = 0; i < len; i++) {
            double[] p1 = pts[i], p2 = pts[(i + 1) % len];
            double[] p0 = p1.length > 2 ? p1 : pts[(i + len - 1) % len], p3 = p2.length > 2 ? p2 : pts[(i + 2) % len];
            for (int k = 0; k < n; k++) {
                double t = (double) k / n;
                double[] v = new double[2];
                for (int d = 0; d < 2; d++)
                    v[d] = 0.5 * (2 * p1[d] + (-p0[d] + p2[d]) * t + (2 * p0[d] - 5 * p1[d] + 4 * p2[d] - p3[d]) * t * t + (-p0[d] + 3 * p1[d] - 3 * p2[d] + p3[d]) * t * t * t);
                if (out.isEmpty() || Math.hypot(v[0] - out.get(out.size() - 1)[0], v[1] - out.get(out.size() - 1)[1]) > 0.04) out.add(v);
            }
        }
        double a = 0;
        for (int i = 0; i < out.size(); i++) {
            double[] p = out.get(i), q = out.get((i + 1) % out.size());
            a += p[0] * q[1] - q[0] * p[1];
        }
        if (a < 0) java.util.Collections.reverse(out);
        return out.toArray(new double[0][]);
    }

    /** Obrys przesunięty do środka; głębokość ograniczona szerokością, żeby czubki się nie zaginały. */
    private static double[][] inset(double[][] p, double d) {
        int n = p.length;
        double[][] normal = new double[n][2], m = new double[n][2], q = new double[n][2];
        for (int i = 0; i < n; i++) {
            double ex = p[(i + 1) % n][0] - p[i][0], ey = p[(i + 1) % n][1] - p[i][1], l = Math.hypot(ex, ey) + 1e-9;
            normal[i][0] = -ey / l; normal[i][1] = ex / l;
        }
        double[] depth = new double[n], c = new double[n];
        for (int i = 0; i < n; i++) {
            double[] a = normal[i], b = normal[(i + n - 1) % n];
            double x = a[0] + b[0], y = a[1] + b[1], l = Math.hypot(x, y) + 1e-9;
            m[i][0] = x / l; m[i][1] = y / l;
            c[i] = Math.max(0.5, Math.min(1, m[i][0] * a[0] + m[i][1] * a[1]));
            depth[i] = d;
            for (int j = 0; j < n; j++) {
                if (j == i || j == (i + n - 1) % n) continue;
                double ex = p[(j + 1) % n][0] - p[j][0], ey = p[(j + 1) % n][1] - p[j][1];
                double wx = p[j][0] - p[i][0], wy = p[j][1] - p[i][1], den = m[i][0] * ey - m[i][1] * ex;
                if (Math.abs(den) < 1e-12) continue;
                double t = (wx * ey - wy * ex) / den, u = (wx * m[i][1] - wy * m[i][0]) / den;
                if (t > 1e-4 && u >= -1e-6 && u <= 1 + 1e-6) depth[i] = Math.min(depth[i], 0.3 * t);
            }
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < n; i++) depth[i] = Math.min(depth[i], depth[(i + n - 1) % n] + 0.6 * dist(p[i], p[(i + n - 1) % n]));
            for (int i = n - 1; i >= 0; i--) depth[i] = Math.min(depth[i], depth[(i + 1) % n] + 0.6 * dist(p[i], p[(i + 1) % n]));
        }
        for (int i = 0; i < n; i++) {
            q[i][0] = p[i][0] + m[i][0] * depth[i] / c[i];
            q[i][1] = p[i][1] + m[i][1] * depth[i] / c[i];
        }
        return q;
    }

    private static double dist(double[] a, double[] b) { return Math.hypot(a[0] - b[0], a[1] - b[1]); }

    private static double cross(double[] a, double[] b, double[] c) { return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]); }

    /** Triangulacja przez obcinanie uszu. */
    private static List<int[]> ears(double[][] p) {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < p.length; i++) idx.add(i);
        List<int[]> out = new ArrayList<>();
        while (idx.size() > 3) {
            int n = idx.size(), best = -1;
            for (int j = 0; j < n && best < 0; j++) {
                int a = idx.get((j + n - 1) % n), b = idx.get(j), c = idx.get((j + 1) % n);
                if (cross(p[a], p[b], p[c]) <= 1e-9) continue;
                boolean inside = false;
                for (int k : idx) {
                    if (k == a || k == b || k == c) continue;
                    if (cross(p[a], p[b], p[k]) > 0 && cross(p[b], p[c], p[k]) > 0 && cross(p[c], p[a], p[k]) > 0) { inside = true; break; }
                }
                if (!inside) best = j;
            }
            if (best < 0) best = 0;
            out.add(new int[]{idx.get((best + n - 1) % n), idx.get(best), idx.get((best + 1) % n)});
            idx.remove(best);
        }
        out.add(new int[]{idx.get(0), idx.get(1), idx.get(2)});
        return out;
    }
}
