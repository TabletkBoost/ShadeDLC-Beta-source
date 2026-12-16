#version 330 core

in vec2 vUv;
in vec4 vColor;
in float vPhase;
in vec3 vLocalPos;

out vec4 fragColor;

uniform float uTime;
uniform vec3 uAccentStart;
uniform vec3 uAccentEnd;
uniform float uPulseSpeed;
uniform float uAlpha;

void main() {
    // Centered coordinates in [-1..1] for radial ring / frame SDF
    vec2 p = vUv * 2.0 - 1.0;
    float r = length(p);

    // Smooth radial ring profile around r = 0.72 with soft inner/outer glow
    float ringCenter = 0.72 + 0.04 * sin(uTime * max(uPulseSpeed, 0.1) + vPhase * 6.2831853);
    float ringThickness = 0.085;
    float dRing = abs(r - ringCenter) - ringThickness;
    float aa = max(fwidth(dRing) * 0.85, 0.002);

    float coreMask = 1.0 - smoothstep(-aa, aa, dRing);
    float outerGlow = exp(-max(abs(r - ringCenter), 0.0) * 6.5) * (1.0 - smoothstep(0.65, 1.05, r));

    // Angular sweep around target ring (#6366F1 -> #8B5CF6)
    float angle = atan(p.y, p.x); // [-pi .. pi]
    float normAngle = fract((angle + 3.14159265) / 6.2831853 + uTime * 0.22 + vPhase);
    vec3 gradCol = mix(uAccentStart, uAccentEnd, normAngle);
    vec3 tint = mix(gradCol, vColor.rgb, 0.35);

    float pulse = 0.78 + 0.22 * sin(uTime * max(uPulseSpeed, 0.1) * 1.3 + vPhase * 3.14159265);
    float mask = clamp((coreMask * 0.95 + outerGlow * 0.55) * pulse * vColor.a, 0.0, 1.0);
    float finalAlpha = mask * uAlpha;

    if (finalAlpha <= 0.001) {
        discard;
    }

    fragColor = vec4(tint, clamp(finalAlpha, 0.0, 1.0));
}