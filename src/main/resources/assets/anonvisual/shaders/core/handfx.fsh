#version 150

uniform sampler2D Sampler0;   // кадр вместе с рукой
uniform sampler2D Sampler1;   // глубина того же кадра
uniform vec2 ScreenSize;
uniform sampler2D Sampler2;   // шлейф
uniform vec4 Tint;            // rgb: цвет эффекта, a: сила заливки
uniform float Mode;           // 0 ничего, 1 заливка, 2 шейдер, 3 зеркало, 4 заливка+шейдер
uniform float GlowBlur;       // радиус свечения вокруг руки, px
uniform float GlowBright;
uniform float InnerGlow;
uniform float Outline;        // толщина обводки, px
uniform float TrailOn;
uniform float Flicker;
uniform float Time;
uniform float Pattern;        // 0 магма, 1 плазма, 2 вихрь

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


float handAt(vec2 uv) {
    return hand(clamp(uv, vec2(0.0), vec2(1.0)));
}

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    float aspect = ScreenSize.x / ScreenSize.y;
    vec2 p = uv * vec2(aspect, 1.0) * 3.0;
    float inside = hand(uv);
    vec3 scene = texture(Sampler0, uv).rgb;
    float reachMax = max(GlowBlur, Outline);
    vec3 eff = Tint.rgb;

    if (inside > 0.5) {
        // ---- рука: заливка, шейдер или зеркало + внутреннее свечение ----
        float rin = max(4.0, min(GlowBlur * 0.6 + 4.0, 22.0));
        float edge = 0.0;
        if (InnerGlow > 0.001 || Mode > 2.5 && Mode < 3.5) {
            for (int i = 0; i < 12; i++) {
                float a = float(i) * 0.5236;
                vec2 d = vec2(cos(a), sin(a)) / ScreenSize;
                edge += 1.0 - handAt(uv + d * rin * 0.5);
                edge += 1.0 - handAt(uv + d * rin);
            }
            edge /= 24.0;
        }
        float light = dot(scene, vec3(0.299, 0.587, 0.114));
        vec3 rgb = scene;
        bool changed = false;
        if (Mode > 0.5) {
            if (Mode > 2.5 && Mode < 3.5) {
                // зеркало: хромовый градиент, отражение кадра и блик на кромке
                vec2 wob = (vec2(noise(p * 2.0 + Time * 0.3), noise(p * 2.0 + 9.1 - Time * 0.3)) - 0.5) * 0.04;
                vec3 refl = texture(Sampler0, vec2(1.0 - uv.x, uv.y) + wob).rgb;
                float k = smoothstep(0.1, 0.95, uv.y + 0.15 * sin(uv.x * 6.0 + Time * 0.5));
                vec3 chrome = mix(vec3(0.10, 0.12, 0.2), vec3(0.85, 0.92, 1.0), k);
                chrome = mix(chrome, chrome * (0.6 + 0.8 * eff), 0.35);
                rgb = mix(chrome, refl, 0.3) * (0.7 + 0.5 * light) + pow(edge, 1.6) * 0.7;
            } else {
                vec3 pat = vec3(0.0);
                if (Mode > 1.5) {
                    if (Pattern < 0.5) pat = magma(p, Time);
                    else if (Pattern < 1.5) pat = plasma(p, Time);
                    else pat = swirl(p, aspect, Time);
                    rgb = mix(scene, pat * (0.55 + 0.9 * light), Mode > 3.5 ? 0.85 : Tint.a);
                }
                if (Mode < 2.5 || Mode > 3.5) {
                    vec3 fillc = eff * (0.45 + 0.85 * light);
                    rgb = mix(rgb, fillc, Mode > 3.5 ? Tint.a * 0.4 : Tint.a);
                }
            }
            changed = true;
        }
        if (InnerGlow > 0.001) {
            rgb += eff * pow(edge, 1.4) * InnerGlow * 1.6;
            changed = true;
        }
        if (!changed) discard;
        fragColor = vec4(rgb, 1.0);
        return;
    }

    // ---- вне руки: шлейф, свечение, обводка ----
    vec3 oc = vec3(0.0);
    float oa = 0.0;
    if (TrailOn > 0.5) {
        vec4 t = texture(Sampler2, uv);
        if (t.a > 0.01) {
            float f = 1.0 - Flicker * (0.5 + 0.5 * sin(Time * 38.0 + hash(floor(uv * 14.0)) * 40.0)) * hash(vec2(floor(Time * 24.0), 3.0) + floor(uv * 6.0));
            oc = t.rgb / t.a;
            oa = clamp(t.a * f, 0.0, 1.0) * 0.9;
        }
    }
    if (reachMax > 0.5) {
        // грубая проверка: рядом с рукой вообще что-то есть?
        float coarse = 0.0;
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.785398;
            coarse = max(coarse, handAt(uv + vec2(cos(a), sin(a)) * reachMax / ScreenSize));
            coarse = max(coarse, handAt(uv + vec2(cos(a), sin(a)) * reachMax * 0.5 / ScreenSize));
        }
        if (coarse > 0.5 || GlowBlur > 0.5) {
            float halo = 0.0;
            if (GlowBlur > 0.5 && GlowBright > 0.001) {
                for (int r = 1; r <= 3; r++) {
                    float rr = GlowBlur * float(r) / 3.0;
                    for (int i = 0; i < 12; i++) {
                        float a = float(i) * 0.5236 + float(r) * 0.3;
                        halo += handAt(uv + vec2(cos(a), sin(a)) * rr / ScreenSize) * (1.2 - float(r) * 0.3);
                    }
                }
                halo = clamp(halo / 20.0, 0.0, 1.0);
                float ga = clamp(pow(halo, 1.2) * GlowBright, 0.0, 1.0);
                vec3 gc = eff * (0.8 + 0.6 * GlowBright);
                float na = ga + oa * (1.0 - ga);
                oc = (gc * ga + oc * oa * (1.0 - ga)) / max(na, 0.0001);
                oa = na;
            }
            if (Outline > 0.4) {
                float nearH = 0.0;
                for (int i = 0; i < 12; i++) {
                    float a = float(i) * 0.5236;
                    nearH = max(nearH, handAt(uv + vec2(cos(a), sin(a)) * Outline / ScreenSize));
                }
                if (nearH > 0.5) {
                    vec3 lc = eff * 1.35 + 0.1;
                    oc = lc;
                    oa = 1.0;
                }
            }
        }
    }
    if (oa <= 0.004) discard;
    fragColor = vec4(oc, oa);
}
