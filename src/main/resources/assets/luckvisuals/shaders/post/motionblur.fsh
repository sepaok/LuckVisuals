#version 330

uniform sampler2D InSampler;
uniform sampler2D PrevSampler;

layout(std140) uniform BlurConfig {
    float Amount; // udział poprzedniej klatki
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 now = texture(InSampler, texCoord);
    fragColor = vec4(mix(now.rgb, texture(PrevSampler, texCoord).rgb, Amount), now.a);
}
