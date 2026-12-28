#version 330

// Luck Visuals: blocks around you light up after a jump (or an impact). World position comes from depth.
uniform sampler2D DepthSampler;

layout(std140) uniform PulseConfig {
    vec4 RightTan;   // camera right, tan(half fov x)
    vec4 UpTan;      // camera up, tan(half fov y)
    vec4 FwdTime;    // camera forward, seconds
    vec4 CamStyle;   // camera position (wrapped), style 0 fill, 1 grid, 2 both
    vec4 Origin0;    // wave centre relative to camera, progress 0..1
    vec4 Origin1;
    vec4 Origin2;
    vec4 Origin3;
    vec4 Color0;     // rgb, radius
    vec4 Color1;
    vec4 Color2;
    vec4 Color3;
};

in vec2 texCoord;
out vec4 fragColor;

vec4 wave(vec4 origin, vec4 color, vec3 pos, vec3 cell, float line) {
    if (color.a <= 0.0 || origin.w >= 1.0) return vec4(0.0);
    float dy = pos.y - origin.y;
    if (dy > 1.15 || dy < -3.5) return vec4(0.0);
    // whole blocks light up together: distance is measured from the block centre
    vec3 centre = cell + 0.5 - CamStyle.xyz;
    float d = length(centre.xz - origin.xz);
    float t = origin.w;
    float radius = color.a * (1.0 - pow(1.0 - min(t * 1.8, 1.0), 3.0));
    if (d > radius) return vec4(0.0);
    float front = exp(-pow((radius - d) / 0.9, 2.0));
    float fade = 1.0 - smoothstep(0.55, 1.0, t);
    float edge = 1.0 - smoothstep(color.a * 0.7, color.a, d);
    float checker = mod(cell.x + cell.y + cell.z, 2.0);
    int style = int(CamStyle.w + 0.5);
    float fill = style == 1 ? front * 0.15 : 0.22 + 0.10 * checker + 0.28 * front;
    float grid = style == 0 ? front * line * 0.4 : line * (0.55 + 0.45 * front);
    float a = clamp((fill + grid) * fade * edge, 0.0, 0.85);
    return vec4(mix(color.rgb, vec3(1.0), line * 0.45 + front * 0.15) * a, a);
}

void main() {
    float depth = texture(DepthSampler, texCoord).r;
    if (depth >= 0.999999) discard;
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 ray = FwdTime.xyz + RightTan.xyz * ndc.x * RightTan.w + UpTan.xyz * ndc.y * UpTan.w;
    vec3 pos = ray * (0.05 / max(1.0 - depth, 0.0000001));
    vec3 n = normalize(cross(dFdx(pos), dFdy(pos)));
    if (dot(n, pos) > 0.0) n = -n;
    vec3 world = pos + CamStyle.xyz;
    vec3 cell = floor(world - n * 0.02);
    // distance to the nearest edge of the block face
    vec3 f = abs(fract(world) - 0.5);
    vec3 an = abs(n);
    vec2 uv = an.y > an.x && an.y > an.z ? f.xz : an.x > an.z ? f.zy : f.xy;
    float e = 0.5 - max(uv.x, uv.y);
    float px = max(length(fwidth(pos)) * 1.2, 0.012);
    float line = 1.0 - smoothstep(0.012, 0.012 + px, e);

    vec4 sum = wave(Origin0, Color0, pos, cell, line);
    sum = max(sum, wave(Origin1, Color1, pos, cell, line));
    sum = max(sum, wave(Origin2, Color2, pos, cell, line));
    sum = max(sum, wave(Origin3, Color3, pos, cell, line));
    if (sum.a < 0.004) discard;
    fragColor = vec4(sum.rgb / sum.a, sum.a);
}
