#version 150

uniform sampler2D Sampler0;   // кадр вместе с рукой
uniform sampler2D Sampler1;   // глубина кадра
uniform sampler2D Sampler2;   // прошлый шлейф
uniform vec2 ScreenSize;
uniform vec4 Tint;            // rgb: цвет шлейфа
uniform float Time;
uniform float Dt;
uniform float Fade;           // скорость затухания, 1/с
uniform float Lift;           // подъём
uniform float Sway;           // качание
uniform float Turb;           // турбулентность
uniform vec2 CamShift;        // сдвиг от поворота камеры
uniform float Reset;          // 1 = начать шлейф с нуля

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

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    // шлейф уходит вверх, качается и сносится поворотом камеры
    vec2 drift = vec2(sin(Time * 2.5 + uv.y * 6.0) * Sway * 0.18, Lift * 0.35) * Dt;
    vec2 tur = (vec2(noise(uv * 9.0 + Time * 0.8), noise(uv * 9.0 + 7.3 - Time * 0.8)) - 0.5) * Turb * 0.5 * Dt;
    vec2 suv = uv - drift + CamShift + tur;
    vec4 prev = vec4(0.0);
    if (suv.x > 0.0 && suv.x < 1.0 && suv.y > 0.0 && suv.y < 1.0) prev = texture(Sampler2, suv);
    if (Reset > 0.5) prev = vec4(0.0);
    prev *= exp(-Fade * Dt);
    if (prev.a < 0.02) prev = vec4(0.0);
    float m = 1.0 - step(0.99999, texture(Sampler1, uv).r);
    vec3 base = texture(Sampler0, uv).rgb;
    vec3 col = mix(base, Tint.rgb, 0.65) * 1.1;
    vec4 cur = vec4(col * m, m * 0.85);
    fragColor = max(prev, cur);
}
