#version 150

uniform sampler2D Sampler0;   // кадр без размытия
uniform vec2 ScreenSize;
uniform vec2 Shift;           // смещение картинки за кадр в долях экрана
uniform float Samples;        // сколько точек усреднять

out vec4 fragColor;

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    int count = int(Samples);
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = 0; i < 32; i++) {
        if (i >= count) break;
        // точки идут вдоль смещения, от начала кадра до конца
        float t = (float(i) + 0.5) / float(count) - 0.5;
        // у краёв вес меньше, чтобы размытие выглядело мягче
        float w = 1.0 - abs(t) * 0.8;
        sum += texture(Sampler0, clamp(uv + Shift * t, vec2(0.001), vec2(0.999))).rgb * w;
        total += w;
    }
    fragColor = vec4(sum / total, 1.0);
}
