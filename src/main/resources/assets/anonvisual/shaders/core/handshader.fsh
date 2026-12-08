#version 150

uniform sampler2D Sampler0;   // кадр вместе с рукой
uniform sampler2D Sampler1;   // глубина того же кадра
uniform vec2 ScreenSize;
uniform vec4 Tint;            // rgb: цвет узора, a: сила заливки
uniform float Time;
uniform float Pattern;        // 0 магма, 1 плазма, 2 вихрь
uniform float Part;           // 0 заливка, 1 обводка, 2 вместе
uniform float Thickness;      // толщина обводки в пикселях

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float fbm(vec2 p) {
    float s = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        s += a * noise(p);
        p = p * 2.03 + vec2(17.1, 9.7);
        a *= 0.5;
    }
    return s;
}

// рука и предмет единственные, что есть в буфере глубины: фон остаётся на дальней границе
float hand(vec2 uv) {
    return 1.0 - step(0.99999, texture(Sampler1, uv).r);
}

vec3 magma(vec2 p, float t) {
    vec2 q = vec2(fbm(p + vec2(0.0, -t * 0.15)), fbm(p + vec2(5.2, 1.3) + t * 0.1));
    float n = fbm(p + 2.0 * q);
    float ridge = 1.0 - abs(2.0 * n - 1.0);
    float heat = pow(ridge, 3.0) * 1.5;
    vec3 col = mix(vec3(0.10, 0.015, 0.01), vec3(0.95, 0.2, 0.02), smoothstep(0.2, 0.7, heat));
    return mix(col, vec3(1.0, 0.85, 0.3), smoothstep(0.75, 1.1, heat));
}

vec3 plasma(vec2 p, float t) {
    float v = sin(p.x * 3.0 + t) + sin(p.y * 3.0 - t * 1.2) + sin((p.x + p.y) * 2.5 + t * 0.8)
            + sin(length(p - vec2(1.2, 0.5)) * 5.0 - t * 1.5);
    float k = smoothstep(0.0, 1.0, v * 0.25 + 0.5);
    vec3 col = mix(Tint.rgb * 0.3, mix(Tint.rgb, Tint.gbr, 0.55), k);
    return col + vec3(pow(k, 5.0) * 0.3);
}

vec3 swirl(vec2 p, float aspect, float t) {
    vec2 d = p - vec2(0.75 * aspect, 0.2) * 3.0;
    float r = length(d);
    float a = atan(d.y, d.x);
    float twist = a + r * 2.4 - t * 1.6;
    float band = 0.5 + 0.5 * sin(twist * 3.0 + fbm(d * 1.5) * 3.0);
    vec3 col = mix(Tint.rgb * 0.3, mix(Tint.rgb, vec3(1.0), 0.5), band);
    return col + vec3(0.15 * pow(band, 3.0));
}

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    float aspect = ScreenSize.x / ScreenSize.y;
    vec2 p = uv * vec2(aspect, 1.0) * 3.0;

    float inside = hand(uv);
    vec3 base = texture(Sampler0, uv).rgb;

    vec3 pat;
    if (Pattern < 0.5) pat = magma(p, Time);
    else if (Pattern < 1.5) pat = plasma(p, Time);
    else pat = swirl(p, aspect, Time);

    // обводка: рядом с краем руки по одну или по другую сторону
    vec2 reach = Thickness / ScreenSize;
    float nearHand = 0.0;
    float least = 1.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        float h = hand(uv + vec2(cos(a), sin(a)) * reach);
        nearHand = max(nearHand, h);
        least = min(least, h);
    }
    float line = (1.0 - inside) * nearHand + inside * (1.0 - least);

    float fillOn = Part > 0.5 && Part < 1.5 ? 0.0 : 1.0;
    float lineOn = Part < 0.5 ? 0.0 : 1.0;
    float strength = Part > 1.5 ? Tint.a * 0.7 : Tint.a;

    // заливка сохраняет свет и тень руки
    float light = dot(base, vec3(0.299, 0.587, 0.114));
    vec3 shaded = pat * (0.55 + 0.9 * light);
    vec3 filled = mix(base, shaded, strength);
    vec3 edge = pat * 1.4 + 0.15;

    float lineA = line * lineOn;
    vec3 rgb = mix(filled, edge, lineA);
    float alpha = max(inside * fillOn, lineA);
    if (alpha <= 0.0) discard;
    fragColor = vec4(rgb, alpha);
}
