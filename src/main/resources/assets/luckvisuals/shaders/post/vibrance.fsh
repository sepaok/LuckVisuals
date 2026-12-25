#version 330

// Vibrance + saturation in OKLab. Only chroma changes: lightness and hue stay, so textures and lighting are kept.
uniform sampler2D InSampler;

layout(std140) uniform VibranceConfig {
    float Vibrance;   // 0..2, 1 = neutral, affects muted colours most
    float Saturation; // 0..2, 1 = neutral, affects all colours
    float Protect;    // 1 = protect skin tones and highlights
};

in vec2 texCoord;
out vec4 fragColor;

vec3 toLinear(vec3 c) {
    return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c));
}

vec3 toSrgb(vec3 c) {
    return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c));
}

vec3 toOklab(vec3 c) {
    vec3 lms = vec3(
        dot(c, vec3(0.4122214708, 0.5363325363, 0.0514459929)),
        dot(c, vec3(0.2119034982, 0.6806995451, 0.1073969566)),
        dot(c, vec3(0.0883024619, 0.2817188376, 0.6299787005)));
    lms = pow(max(lms, 0.0), vec3(1.0 / 3.0));
    return vec3(
        dot(lms, vec3(0.2104542553, 0.7936177850, -0.0040720468)),
        dot(lms, vec3(1.9779984951, -2.4285922050, 0.4505937099)),
        dot(lms, vec3(0.0259040371, 0.7827717662, -0.8086757660)));
}

vec3 fromOklab(vec3 lab) {
    vec3 lms = vec3(
        lab.x + 0.3963377774 * lab.y + 0.2158037573 * lab.z,
        lab.x - 0.1055613458 * lab.y - 0.0638541728 * lab.z,
        lab.x - 0.0894841775 * lab.y - 1.2914855480 * lab.z);
    lms = lms * lms * lms;
    return vec3(
        dot(lms, vec3(4.0767416621, -3.3077115913, 0.2309699292)),
        dot(lms, vec3(-1.2684380046, 2.6097574011, -0.3413193965)),
        dot(lms, vec3(-0.0041960863, -0.7034186147, 1.7076147010)));
}

void main() {
    vec4 src = texture(InSampler, texCoord);
    vec3 lin = toLinear(src.rgb);
    vec3 lab = toOklab(lin);
    float chroma = length(lab.yz);

    // muted colours get the full boost, already rich ones almost none
    float muted = 1.0 - smoothstep(0.05, 0.22, chroma);
    // whites, bright emissives and near-black are left alone
    float highlight = max(smoothstep(0.80, 0.96, lab.x), smoothstep(0.96, 1.0, max(src.r, max(src.g, src.b))));
    float shadow = 1.0 - smoothstep(0.05, 0.20, lab.x);
    // orange-pink hues of low to medium chroma (skin) get half the boost
    float hue = atan(lab.z, lab.y);
    float skin = (1.0 - smoothstep(0.20, 0.50, abs(hue - 0.85))) * (1.0 - smoothstep(0.10, 0.16, chroma));
    float guard = mix(1.0, (1.0 - highlight) * (1.0 - 0.5 * shadow) * (1.0 - 0.7 * skin), Protect);

    float vib = Vibrance - 1.0;
    float boost = vib > 0.0 ? 0.9 * vib * muted * guard : vib * muted;
    float sat = Saturation > 1.0 ? 1.0 + (Saturation - 1.0) * guard : Saturation;
    float scale = max(0.0, (1.0 + boost) * sat);

    vec3 target = fromOklab(vec3(lab.x, lab.yz * scale));

    // never clip: each channel may use at most 65% of the room it has left, so texture detail survives
    vec3 low = lin * 0.35;
    vec3 high = vec3(1.0) - (vec3(1.0) - lin) * 0.35;
    float room = 1000.0;
    for (int i = 0; i < 3; i++) {
        float d = target[i] - lin[i];
        if (target[i] > high[i] && d > 0.0) room = min(room, (high[i] - lin[i]) / d);
        if (target[i] < low[i] && d < 0.0) room = min(room, (low[i] - lin[i]) / d);
    }
    // soft knee, so the slider keeps having an effect instead of stopping dead at the limit
    room = max(room, 0.0001);
    float t = room * tanh(1.0 / room);
    // Saturation below 1 must still be able to reach pure grey
    if (scale < 1.0) t = 1.0;
    vec3 result = mix(lin, target, clamp(t, 0.0, 1.0));

    fragColor = vec4(toSrgb(clamp(result, 0.0, 1.0)), src.a);
}
