#version 150

uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform float Vibrance;      // -1..1
uniform float Saturation;    // 0..2
uniform float Contrast;      // 0.5..1.6
uniform float Gamma;         // 0.5..2
uniform float Temperature;   // -1 холоднее, 1 теплее
uniform float TintShift;     // -1 зеленее, 1 розовее

out vec4 fragColor;

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    vec3 c = texture(Sampler0, uv).rgb;

    // температура и оттенок
    c.r *= 1.0 + Temperature * 0.18;
    c.b *= 1.0 - Temperature * 0.18;
    c.g *= 1.0 - TintShift * 0.14;
    c.r *= 1.0 + TintShift * 0.05;
    c.b *= 1.0 + TintShift * 0.05;

    c = (c - 0.5) * Contrast + 0.5;
    c = pow(max(c, vec3(0.0)), vec3(1.0 / max(Gamma, 0.05)));

    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(luma), c, Saturation);
    // вибрантность: сильнее усиливает блёклые цвета и почти не трогает уже насыщенные
    float spread = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    c = mix(vec3(luma), c, 1.0 + Vibrance * (1.0 - clamp(spread, 0.0, 1.0)) * 1.5);

    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
