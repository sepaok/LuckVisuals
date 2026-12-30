#version 330

// Luck Visuals sky: stars, nebula, milky way, planets, meteors. Drawn only on sky pixels (depth == 1).
uniform sampler2D DepthSampler;
uniform sampler2D SceneSampler;

layout(std140) uniform SkyConfig {
    vec4 RightTan;   // camera right, tan(half fov x)
    vec4 UpTan;      // camera up, tan(half fov y)
    vec4 FwdTime;    // camera forward, seconds
    vec4 TopPreset;  // zenith colour, preset (0 sunrise, 1 space, 2 glamour, 3 day)
    vec4 Horizon;    // horizon colour, star amount 0..1
    vec4 Accent;     // glitter / nebula colour, planets 0/1
    vec4 Opts;       // nebula strength, meteors 0/1, planet size, pixel angle (radians)
    vec4 CamMirror;  // camera position (x and z wrapped), floor reflection 0..1
};

in vec2 texCoord;
out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.11, 0.17, 0.13));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm(vec3 p, int octaves) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < octaves; i++) {
        v += a * noise(p);
        p = p * 2.03 + vec3(1.7, 9.2, 3.1);
        a *= 0.5;
    }
    return v;
}

// one layer of round stars; size is in pixels so they never shimmer away
vec3 stars(vec3 d, float scale, float density, float px, vec3 tint) {
    vec3 cell = floor(d * scale);
    float h = hash(cell);
    if (h > density) return vec3(0.0);
    vec3 pos = (cell + 0.25 + 0.5 * vec3(hash(cell + 1.3), hash(cell + 2.9), hash(cell + 5.1))) / scale;
    // distance in 3D and a radius limited by the cell size, so a star is never cut by its cell
    float dist = length(d - pos);
    float mag = hash(cell + 7.7);
    float r = min(Opts.w * px * (0.75 + 1.0 * mag * mag), 0.13 / scale);
    float window = 1.0 - smoothstep(0.12 / scale, 0.24 / scale, dist);
    float core = exp(-dist * dist / (r * r));
    float halo = exp(-dist / (r * 2.0)) * 0.20 * mag * mag;
    float twinkle = 0.75 + 0.25 * sin(FwdTime.w * (1.0 + 2.5 * hash(cell + 3.3)) + h * 900.0);
    vec3 col = mix(vec3(0.72, 0.82, 1.0), vec3(1.0, 0.88, 0.72), hash(cell + 9.1));
    col = mix(col, tint, step(0.82, hash(cell + 4.4)));
    return col * (core + halo) * window * twinkle * (0.55 + 0.75 * mag);
}

vec3 dirOf(float yaw, float pitch) {
    return vec3(cos(pitch) * cos(yaw), sin(pitch), cos(pitch) * sin(yaw));
}

// kind: 0 ringed gas giant, 1 ocean world, 2 cratered moon, 3 lava world
void planet(inout vec3 col, inout float alpha, vec3 d, vec3 c, float radius, int kind, float strength) {
    if (dot(d, c) < 0.3) return;
    radius *= Opts.z;
    vec3 side = normalize(cross(vec3(0.0, 1.0, 0.0), c));
    vec3 up = cross(c, side);
    // position on the plane facing the camera, in planet radii
    vec2 p = vec2(dot(d, side), dot(d, up)) / (dot(d, c) * radius);
    float r = length(p);
    float aa = Opts.w * 1.5 / radius;
    vec3 light = normalize(vec3(-0.55, 0.45, 0.70));
    vec3 atmo = kind == 0 ? vec3(1.0, 0.82, 0.55) : kind == 1 ? vec3(0.35, 0.70, 1.0) : kind == 2 ? vec3(0.6, 0.65, 0.75) : vec3(1.0, 0.35, 0.15);

    // soft atmosphere outside the disc
    if (r > 1.0 && r < 1.6) {
        float g = pow(1.0 - (r - 1.0) / 0.6, 3.0) * (kind == 2 ? 0.18 : 0.55) * strength;
        col = mix(col, atmo, g * 0.8);
        alpha = max(alpha, g);
    }

    if (r < 1.0 + aa) {
        vec3 n = vec3(p, sqrt(max(0.0, 1.0 - r * r)));
        float spin = FwdTime.w * 0.012;
        vec3 q = vec3(n.x * cos(spin) + n.z * sin(spin), n.y, -n.x * sin(spin) + n.z * cos(spin));
        vec3 surf;
        float emit = 0.0;
        if (kind == 0) {
            float warp = fbm(q * 3.0, 4) * 0.55;
            float b = fbm(vec3(0.3, (q.y + warp * 0.35) * 6.5, 0.7), 4);
            surf = mix(vec3(0.55, 0.33, 0.22), vec3(0.96, 0.86, 0.66), smoothstep(0.25, 0.65, b));
            surf = mix(surf, vec3(0.80, 0.55, 0.36), smoothstep(0.55, 0.8, fbm(q * 9.0, 3)));
            float spot = length((q.xy - vec2(0.28, -0.3)) * vec2(1.0, 1.9));
            surf = mix(surf, vec3(0.78, 0.30, 0.20), smoothstep(0.2, 0.08, spot));
        } else if (kind == 1) {
            float land = fbm(q * 2.6 + 4.0, 5);
            surf = mix(vec3(0.03, 0.16, 0.42), vec3(0.06, 0.34, 0.62), smoothstep(0.35, 0.5, land));
            surf = mix(surf, vec3(0.18, 0.55, 0.28), smoothstep(0.50, 0.54, land));
            surf = mix(surf, vec3(0.55, 0.50, 0.32), smoothstep(0.62, 0.72, land));
            surf = mix(surf, vec3(0.95), smoothstep(0.78, 0.9, abs(q.y)));
            float cloud = smoothstep(0.48, 0.78, fbm(q * vec3(3.0, 6.0, 3.0) + 11.0, 5));
            surf = mix(surf, vec3(0.97), cloud * 0.85);
        } else if (kind == 2) {
            surf = vec3(0.45, 0.45, 0.50) + 0.35 * (fbm(q * 3.5, 5) - 0.5);
            float cr = noise(q * 6.0);
            surf *= 1.0 - 0.35 * smoothstep(0.68, 0.74, cr) + 0.25 * smoothstep(0.64, 0.68, cr) * (1.0 - smoothstep(0.68, 0.70, cr));
        } else {
            float crack = abs(fbm(q * 4.0, 5) - 0.5);
            surf = vec3(0.14, 0.07, 0.07) + 0.10 * fbm(q * 11.0, 3);
            emit = smoothstep(0.05, 0.0, crack);
        }
        float diff = smoothstep(-0.15, 0.85, dot(n, light));
        vec3 body = surf * (0.05 + 1.05 * diff);
        body += vec3(1.0, 0.45, 0.12) * emit * 1.3;
        float rim = pow(1.0 - n.z, 2.5);
        body += atmo * rim * (0.25 + 0.75 * diff) * (kind == 2 ? 0.25 : 0.8);
        float cover = smoothstep(1.0 + aa, 1.0 - aa, r) * strength;
        col = mix(col, body, cover);
        alpha = max(alpha, cover);
    }

    if (kind == 0) { // flat ring, tilted
        vec2 t = vec2(p.x * 0.94 + p.y * 0.34, -p.x * 0.34 + p.y * 0.94);
        vec2 e = vec2(t.x, t.y / 0.30);
        float rr = length(e);
        if (rr > 1.30 && rr < 2.35) {
            bool behind = t.y > 0.0 && r < 1.0;
            if (!behind) {
                float bands = 0.55 + 0.45 * noise(vec3(rr * 22.0, 0.5, 0.5));
                float edge = smoothstep(1.30, 1.40, rr) * smoothstep(2.35, 2.15, rr) * (1.0 - 0.8 * smoothstep(0.04, 0.0, abs(rr - 1.86)));
                float shade = (t.x > 0.15 && length(vec2(t.x - 0.55, t.y * 1.6)) < 0.9 && t.y > 0.0) ? 0.35 : 1.0;
                float a = edge * bands * 0.85 * strength;
                col = mix(col, mix(vec3(0.70, 0.55, 0.42), vec3(1.0, 0.92, 0.76), bands) * shade, a);
                alpha = max(alpha, a);
            }
        }
    }
}

// a falling star every few seconds
vec3 meteor(vec3 d, float slot) {
    float period = 3.7 + slot * 2.3;
    float t = (FwdTime.w + slot * 5.1) / period;
    float id = floor(t), f = fract(t) * period / 0.9;
    if (f > 1.0) return vec3(0.0);
    vec3 s = dirOf(hash(vec3(id, slot, 1.0)) * 6.283, 0.45 + 0.6 * hash(vec3(id, slot, 2.0)));
    vec3 e = normalize(s + 0.5 * normalize(vec3(hash(vec3(id, slot, 3.0)) - 0.5, -0.35, hash(vec3(id, slot, 4.0)) - 0.5)));
    vec3 head = normalize(mix(s, e, f)), tail = normalize(mix(s, e, max(0.0, f - 0.35)));
    vec3 ab = head - tail;
    float k = clamp(dot(d - tail, ab) / max(dot(ab, ab), 1e-6), 0.0, 1.0);
    float dist = length(d - tail - ab * k);
    float w = Opts.w * (0.6 + 1.6 * k);
    return mix(Accent.rgb, vec3(1.0), k) * exp(-dist * dist / (w * w)) * k * sin(f * 3.14159);
}

// flowing domain-warped noise on a dome, used by the plasma and nebula skies
float warped(vec2 uv, float t) {
    vec2 w = vec2(fbm(vec3(uv, t), 3), fbm(vec3(uv + 5.2, t * 1.3), 3));
    return fbm(vec3(uv + (w - 0.5) * 2.6, t * 0.6), 4);
}

// glowing electric veins
vec3 plasmaSky(vec3 d) {
    vec2 uv = d.xz / (abs(d.y) + 0.45);
    float t = FwdTime.w * 0.06;
    float v1 = 1.0 - abs(2.0 * warped(uv * 1.5, t) - 0.96);
    float v2 = 1.0 - abs(2.0 * warped(uv * 2.7 + 9.0, t * 1.4) - 0.96);
    vec3 base = mix(Horizon.rgb, TopPreset.rgb, smoothstep(0.0, 0.7, d.y));
    float glow = pow(clamp(v1, 0.0, 1.0), 7.0) * 0.55 + pow(clamp(v2, 0.0, 1.0), 14.0) * 0.35;
    float core = pow(clamp(v1, 0.0, 1.0), 40.0) + pow(clamp(v2, 0.0, 1.0), 70.0) * 0.5;
    float fade = smoothstep(-0.02, 0.20, d.y);
    vec3 col = base + Accent.rgb * glow * Opts.x * fade;
    return col + mix(Accent.rgb, vec3(1.0, 0.97, 0.88), 0.7) * core * Opts.x * fade;
}

// silky nebula clouds
vec3 nebulaSky(vec3 d) {
    vec2 uv = d.xz / (abs(d.y) + 0.30);
    float t = FwdTime.w * 0.03;
    float a = warped(uv * 1.1, t);
    float b = warped(uv * 2.4 + 13.0, t * 1.5);
    vec3 col = mix(TopPreset.rgb, Horizon.rgb, smoothstep(0.30, 0.68, a));
    col = mix(col, Accent.rgb, smoothstep(0.46, 0.74, a) * 0.85 * Opts.x);
    float silk = pow(clamp(1.0 - abs(2.0 * b - 0.96), 0.0, 1.0), 6.0);
    col += mix(Accent.rgb, vec3(1.0), 0.35) * silk * 0.55 * Opts.x * smoothstep(0.35, 0.65, a);
    return mix(Horizon.rgb * 0.8, col, smoothstep(-0.02, 0.28, d.y));
}

// deep blue night with a spiral galaxy and lit clouds
vec3 galaxySky(vec3 d) {
    float t = FwdTime.w;
    vec3 col = mix(Horizon.rgb * 0.75, TopPreset.rgb, smoothstep(0.02, 0.55, d.y));
    float n = fbm(d * 2.6 + vec3(t * 0.004, 0.0, 0.0), 5);
    col += Accent.rgb * pow(smoothstep(0.46, 0.80, n), 1.7) * 0.75 * Opts.x;
    vec3 q = vec3(d.x, d.y * 3.2, d.z) / (abs(d.y) + 0.35);
    float cl = smoothstep(0.50, 0.78, fbm(q * 2.2 + vec3(t * 0.008, 0.0, 0.0), 5)) * (1.0 - smoothstep(0.22, 0.55, d.y));
    col = mix(col, mix(Accent.rgb, TopPreset.rgb, 0.35), cl * 0.8);
    col += (stars(d, 95.0, 0.16, 1.0, Accent.rgb) + stars(d, 40.0, 0.11, 1.5, Accent.rgb) + stars(d, 17.0, 0.08, 2.2, Accent.rgb)) * Horizon.w;
    vec3 c = dirOf(-0.75, 0.72);
    if (dot(d, c) > 0.5) {
        vec3 side = normalize(cross(vec3(0.0, 1.0, 0.0), c));
        vec3 up = cross(c, side);
        vec2 p = vec2(dot(d, side), dot(d, up)) / (dot(d, c) * 0.42 * Opts.z);
        p = vec2(p.x * 0.82 + p.y * 0.57, (-p.x * 0.57 + p.y * 0.82) * 1.7);
        float r = length(p);
        float ang = atan(p.y, p.x);
        float arm = 0.5 + 0.5 * cos(ang * 2.0 - log(r + 0.04) * 7.0 + t * 0.05);
        float grain = 0.55 + 0.9 * fbm(vec3(p * 7.0, 2.0), 4);
        float disc = exp(-r * 2.6) * (0.25 + 1.5 * pow(arm, 2.5)) * grain;
        col += mix(Accent.rgb, vec3(0.92, 0.96, 1.0), exp(-r * 2.0)) * disc * 1.3 + vec3(1.0, 0.96, 0.9) * exp(-r * r * 45.0);
    }
    return mix(Horizon.rgb * 0.75, col, smoothstep(-0.02, 0.16, d.y));
}

// sky seen in direction d: rgb and coverage over the game's own sky
vec4 skyColor(vec3 d) {
    int preset = int(TopPreset.w + 0.5);
    float high = smoothstep(-0.05, 0.22, d.y);
    vec3 col = vec3(0.0);
    float alpha = 0.0;

    if (preset >= 4) { // full custom skies
        col = preset == 4 ? plasmaSky(d) : preset == 5 ? nebulaSky(d) : galaxySky(d);
        alpha = 1.0;
    } else if (preset == 1) { // space: replaces the whole sky
        vec3 haze = mix(TopPreset.rgb, Horizon.rgb, 0.55);
        col = mix(Horizon.rgb * 1.25, TopPreset.rgb, smoothstep(-0.05, 0.75, d.y));
        // milky way
        vec3 axis = normalize(vec3(0.35, 0.55, -0.76));
        float band = dot(d, axis);
        float milky = exp(-band * band * 11.0);
        float cloud = fbm(d * 4.5, 5);
        float dust = smoothstep(0.42, 0.68, fbm(d * 9.0 + 3.0, 5));
        col += vec3(0.46, 0.44, 0.62) * milky * cloud * cloud * 1.15 * Opts.x;
        col *= 1.0 - 0.45 * dust * milky;
        // nebulae
        float n1 = fbm(d * 2.2 + vec3(0.0, FwdTime.w * 0.004, 0.0), 5);
        float n2 = fbm(d * 3.1 + 17.0, 5);
        col += mix(vec3(0.38, 0.10, 0.60), vec3(0.05, 0.45, 0.62), smoothstep(0.35, 0.65, n2)) * pow(smoothstep(0.44, 0.84, n1), 1.6) * 0.95 * Opts.x;
        col += Accent.rgb * pow(smoothstep(0.56, 0.86, n2), 2.0) * 0.45 * Opts.x;
        col += (stars(d, 90.0, 0.14 + 0.35 * milky, 1.0, Accent.rgb) + stars(d, 42.0, 0.13, 1.4, Accent.rgb) + stars(d, 18.0, 0.10, 2.1, Accent.rgb)) * Horizon.w;
        col = mix(haze, col, high);
        alpha = 1.0;
    } else if (preset == 0 || preset == 2) { // thin clouds lit by the horizon colour
        vec3 q = vec3(d.x, d.y * 3.5, d.z) / (abs(d.y) + 0.35);
        float c = smoothstep(0.50, 0.82, fbm(q * 2.4 + vec3(FwdTime.w * 0.01, 0.0, 0.0), 5));
        float low = smoothstep(0.02, 0.18, d.y) * (1.0 - smoothstep(0.35, 0.8, d.y));
        col = mix(Horizon.rgb, vec3(1.0, 0.93, 0.88), 0.35 * c);
        alpha = c * low * 0.75;
        if (preset == 2) {
            // glamour: soft aurora curtains and coloured sparkles
            float wave = fbm(vec3(d.x * 2.0, FwdTime.w * 0.05, d.z * 2.0), 3);
            float h = d.y - 0.26 - 0.40 * (wave - 0.5);
            // sharp lower edge, long soft tail upwards
            float shape = smoothstep(-0.05, 0.01, h) * exp(-max(h, 0.0) * 9.0);
            float rays = 0.55 + 0.45 * noise(vec3(d.x * 26.0, FwdTime.w * 0.15, d.z * 26.0));
            float curtain = shape * rays * (0.5 + fbm(vec3(d.x * 3.0, 1.0, d.z * 3.0), 3));
            col = mix(col, Accent.rgb, clamp(curtain * 1.3, 0.0, 1.0));
            alpha = max(alpha, curtain * 0.8 * Opts.x);
            vec3 s = stars(d, 50.0, 0.11, 1.3, Accent.rgb) + stars(d, 20.0, 0.11, 2.1, Accent.rgb);
            float sl = clamp(max(s.r, max(s.g, s.b)), 0.0, 1.0) * high * Horizon.w;
            col = mix(col, s / max(sl, 0.001), sl);
            alpha = max(alpha, sl);
        }
    }

    if (Accent.w > 0.5 && preset < 4) {
        float k = preset == 1 ? 1.0 : preset == 2 ? 0.75 : 0.45;
        vec3 before = col;
        float a0 = alpha;
        planet(col, alpha, d, dirOf(-1.05, 0.52), 0.130, 0, k);
        planet(col, alpha, d, dirOf(1.95, 0.70), 0.090, 1, k);
        planet(col, alpha, d, dirOf(0.55, 0.36), 0.052, 2, k);
        planet(col, alpha, d, dirOf(-2.75, 0.33), 0.038, 3, k);
        col = mix(before, col, smoothstep(-0.02, 0.10, d.y));
        alpha = mix(a0, alpha, smoothstep(-0.02, 0.10, d.y));
    }

    if (Opts.y > 0.5 && (preset == 1 || preset == 2 || preset == 6)) {
        vec3 m = meteor(d, 0.0) + meteor(d, 1.0);
        float a = clamp(max(m.r, max(m.g, m.b)), 0.0, 1.0) * high;
        col = mix(col, m / max(a, 0.001), a);
        alpha = max(alpha, a);
    }

    return vec4(col, clamp(alpha, 0.0, 1.0));
}

void main() {
    float depth = texture(DepthSampler, texCoord).r;
    vec2 ndc = texCoord * 2.0 - 1.0;
    // not normalised: its length along the view axis is 1, so times view depth it gives the position
    vec3 ray = FwdTime.xyz + RightTan.xyz * ndc.x * RightTan.w + UpTan.xyz * ndc.y * UpTan.w;
    vec3 d = normalize(ray);
    float dither = (hash(vec3(gl_FragCoord.xy, 1.0)) - 0.5) / 255.0;

    if (depth >= 0.999999) {
        vec4 sky = skyColor(d);
        if (sky.a < 0.004) discard;
        fragColor = vec4(clamp(sky.rgb + dither, 0.0, 1.0), sky.a);
        return;
    }

    // floor mirror: only surfaces facing up and below the eyes
    if (CamMirror.w <= 0.001) discard;
    vec3 pos = ray * (0.05 / max(1.0 - depth, 0.0000001)); // relative to the camera
    vec3 n = normalize(cross(dFdx(pos), dFdy(pos)));
    float flatness = smoothstep(0.96, 0.995, abs(n.y));
    float dist = length(pos);
    float fade = 1.0 - smoothstep(40.0, 90.0, dist);
    if (flatness <= 0.0 || fade <= 0.0 || pos.y > -0.05) discard;

    vec3 world = pos + CamMirror.xyz;
    vec3 p = vec3(world.x * 0.9, FwdTime.w * 0.35, world.z * 0.9);
    vec2 ripple = vec2(noise(p) - 0.5, noise(p + 19.0) - 0.5) * 0.045;
    vec3 r = normalize(vec3(d.x + ripple.x, -d.y, d.z + ripple.y));

    // screen space reflection of blocks and players: march along the mirrored ray
    vec3 hit = vec3(0.0);
    float found = 0.0;
    float travel = 0.12, stride = 0.16;
    for (int i = 0; i < 40; i++) {
        vec3 q = pos + r * travel;
        float z = dot(q, FwdTime.xyz);
        if (z < 0.06) break;
        vec2 uv = vec2(dot(q, RightTan.xyz) / (z * RightTan.w), dot(q, UpTan.xyz) / (z * UpTan.w)) * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) break;
        float sd = texture(DepthSampler, uv).r;
        if (sd < 0.999999) {
            float sz = 0.05 / (1.0 - sd);
            if (z > sz && z - sz < stride * 2.5 + 0.4) {
                hit = texture(SceneSampler, uv).rgb;
                vec2 edge = smoothstep(vec2(0.0), vec2(0.06), uv) * (1.0 - smoothstep(vec2(0.94), vec2(1.0), uv));
                found = edge.x * edge.y;
                break;
            }
        }
        travel += stride;
        stride *= 1.09;
    }

    vec4 sky = skyColor(r);
    vec3 base = mix(Horizon.rgb, TopPreset.rgb, smoothstep(0.0, 0.75, r.y));
    vec3 mirrored = mix(base, sky.rgb, sky.a) * 1.1;
    mirrored = mix(mirrored, hit, found);
    float fresnel = 0.45 + 0.55 * pow(1.0 - clamp(-d.y, 0.0, 1.0), 3.0);
    float k = clamp(CamMirror.w * fresnel * flatness * fade, 0.0, 0.92);
    fragColor = vec4(clamp(mirrored + dither, 0.0, 1.0), k);
}
