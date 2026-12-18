#version 150

uniform sampler2D Sampler0;
uniform vec2 ScreenSize;
uniform vec4 Rect;       // центр.xy и половина размера.zw в пикселях экрана
uniform float Radius;
uniform vec4 Tint;
uniform float Glass;     // 1 = стекло, 0 = обычная скруглённая заливка
uniform float PixelScale;
uniform float Dim;
uniform float Light;      // 0 = тёмная тема, 1 = светлая
uniform float Angle;      // поворот панели (радианы, как в GUI)

out vec4 fragColor;

float roundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    float ca = cos(Angle);
    float sa = sin(Angle);
    vec2 p0 = gl_FragCoord.xy - Rect.xy;
    vec2 p = vec2(ca * p0.x - sa * p0.y, sa * p0.x + ca * p0.y);
    float r = min(Radius, min(Rect.z, Rect.w));
    float d = roundedBox(p, Rect.zw, r);
    float mask = 1.0 - smoothstep(-1.0, 1.0, d);
    if (mask <= 0.0) discard;

    if (Glass < 0.5) {
        fragColor = vec4(Tint.rgb, Tint.a * mask);
        return;
    }

    // нормаль края: нужна для преломления и блика
    vec2 e = vec2(1.0, 0.0);
    vec2 g = vec2(
        roundedBox(p + e.xy, Rect.zw, r) - roundedBox(p - e.xy, Rect.zw, r),
        roundedBox(p + e.yx, Rect.zw, r) - roundedBox(p - e.yx, Rect.zw, r));
    vec2 n = g / max(length(g), 0.0001);
    // назад в экранную систему координат
    n = vec2(ca * n.x + sa * n.y, -sa * n.x + ca * n.y);

    float bevel = 12.0 * PixelScale;
    float edge = clamp(1.0 + d / bevel, 0.0, 1.0);
    vec2 bend = -n * edge * edge * 16.0 * PixelScale;
    vec2 uv = (gl_FragCoord.xy + bend) / ScreenSize;

    // размытие по спирали (48 выборок)
    vec3 sum = vec3(0.0);
    float total = 0.0;
    float spread = mix(9.0, 3.0, edge) * PixelScale;
    for (int i = 0; i < 48; i++) {
        float t = (float(i) + 0.5) / 48.0;
        float a = float(i) * 2.399963;
        vec2 off = vec2(cos(a), sin(a)) * sqrt(t) * spread / ScreenSize;
        float w = 1.0 - t * 0.6;
        sum += texture(Sampler0, uv + off).rgb * w;
        total += w;
    }
    vec3 color = sum / total;

    float luma = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(vec3(luma), color, 1.35);
    vec3 base = mix(vec3(0.04, 0.05, 0.09), vec3(0.95, 0.96, 1.0), Light);
    // светлому стеклу нужно больше основы, иначе тёмный текст не читается
    color = mix(color, base, mix(Dim, min(0.9, Dim + 0.34), Light)); // чтобы текст читался на светлом фоне
    color = mix(color, Tint.rgb, Tint.a);

    float rim = smoothstep(-2.0 * PixelScale, 0.0, d);
    float light = pow(abs(dot(n, normalize(vec2(-0.55, 0.83)))), 3.0);
    color += rim * (0.12 + 0.55 * light);
    color += edge * edge * 0.05;

    fragColor = vec4(color, mask);
}
