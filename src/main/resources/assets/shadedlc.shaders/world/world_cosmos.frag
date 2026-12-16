#version 330 core

in vec3 vWorldDir;
in vec2 vUv;
in vec4 vColor;

out vec4 fragColor;

uniform float uTime;
uniform vec3 uBgColor;
uniform vec3 uAccentStart;
uniform vec3 uAccentEnd;
uniform float uAlpha;

float hash31(vec3 p) {
    p = fract(p * vec3(443.8975, 397.2973, 491.1871));
    p += dot(p, p.yxz + 19.19);
    return fract((p.x + p.y) * p.z);
}

float valueNoise3D(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    vec3 u = f * f * (3.0 - 2.0 * f);

    float n000 = hash31(i + vec3(0.0, 0.0, 0.0));
    float n100 = hash31(i + vec3(1.0, 0.0, 0.0));
    float n010 = hash31(i + vec3(0.0, 1.0, 0.0));
    float n110 = hash31(i + vec3(1.0, 1.0, 0.0));
    float n001 = hash31(i + vec3(0.0, 0.0, 1.0));
    float n101 = hash31(i + vec3(1.0, 0.0, 1.0));
    float n011 = hash31(i + vec3(0.0, 1.0, 1.0));
    float n111 = hash31(i + vec3(1.0, 1.0, 1.0));

    float nx00 = mix(n000, n100, u.x);
    float nx10 = mix(n010, n110, u.x);
    float nx01 = mix(n001, n101, u.x);
    float nx11 = mix(n011, n111, u.x);

    float nxy0 = mix(nx00, nx10, u.y);
    float nxy1 = mix(nx01, nx11, u.y);

    return mix(nxy0, nxy1, u.z);
}

float fbmNebula(vec3 dir) {
    float sum = 0.0;
    float amp = 0.5;
    vec3 p = dir * 3.2 + vec3(uTime * 0.04, -uTime * 0.025, uTime * 0.03);
    for (int i = 0; i < 4; i++) {
        sum += amp * valueNoise3D(p);
        p = p * 2.03 + vec3(11.3, 7.1, 5.7);
        amp *= 0.5;
    }
    return sum;
}

void main() {
    vec3 dir = normalize(vWorldDir);
    float nebula = fbmNebula(dir);
    float gradMix = clamp(nebula * 1.15 + 0.5 * dir.y, 0.0, 1.0);
    vec3 nebulaTint = mix(uAccentStart, uAccentEnd, gradMix);

    // Cool dark base (#0D0F14) blended with soft violet/indigo nebula
    vec3 col = mix(uBgColor, nebulaTint, smoothstep(0.32, 0.85, nebula) * 0.34);

    // Crisp procedural stars along view direction
    vec3 starCell = floor(dir * 140.0);
    float starSeed = hash31(starCell);
    if (starSeed > 0.992) {
        vec3 cellCenter = (starCell + 0.5) / 140.0;
        float dist = length(dir - normalize(cellCenter)) * 140.0;
        float aa = max(fwidth(dist) * 0.9, 0.02);
        float starMask = 1.0 - smoothstep(0.12 - aa, 0.28 + aa, dist);
        float twinkle = 0.65 + 0.35 * sin(uTime * 2.6 + starSeed * 90.0);
        vec3 starCol = mix(vec3(0.953, 0.957, 0.965), uAccentEnd, 0.35);
        col = mix(col, starCol, starMask * twinkle * 0.9);
    }

    float finalAlpha = clamp(vColor.a * uAlpha, 0.0, 1.0);
    if (finalAlpha <= 0.001) {
        discard;
    }

    fragColor = vec4(col * vColor.rgb, finalAlpha);
}