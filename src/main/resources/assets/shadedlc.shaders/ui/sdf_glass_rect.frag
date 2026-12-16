#version 330 core

in vec2 vLocalPos;
out vec4 fragColor;

uniform vec2 uHalfSize;
uniform float uRadius;
uniform vec4 uFillColor;
uniform vec4 uStrokeColor;
uniform float uStrokeWidth;
uniform float uGlowRadius;
uniform float uGlowIntensity;
uniform float uAccentHeight;
uniform vec3 uAccentStart;
uniform vec3 uAccentEnd;
uniform int uUseBlur;
uniform sampler2D uBlurTex;
uniform vec2 uViewportFbSize;
uniform float uTime;
uniform float uGlobalAlpha;

float sdRoundedBox(vec2 p, vec2 b, float r) {
    float rad = min(max(r, 0.0), min(b.x, b.y));
    vec2 q = abs(p) - b + vec2(rad);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - rad;
}

void main() {
    float d = sdRoundedBox(vLocalPos, uHalfSize, uRadius);
    float aa = max(fwidth(d) * 0.75, 0.001);

    // Inner fill mask
    float fillMask = 1.0 - smoothstep(-aa, aa, d);

    // Base fill RGB/A (with optional Dual Kawase blurred background sampling)
    vec3 fillRgb = uFillColor.rgb;
    float fillAlpha = uFillColor.a;

    if (uUseBlur != 0 && fillMask > 0.0001) {
        vec2 safeFb = max(uViewportFbSize, vec2(1.0));
        vec2 screenUv = clamp(gl_FragCoord.xy / safeFb, vec2(0.0), vec2(1.0));
        vec3 blurredBg = texture(uBlurTex, screenUv).rgb;
        fillRgb = mix(blurredBg, uFillColor.rgb, clamp(uFillColor.a, 0.0, 1.0));
        fillAlpha = 1.0;
    }

    // Bottom 1.5px accent gradient line (#6366F1 -> #8B5CF6)
    if (uAccentHeight > 0.001 && fillMask > 0.0001) {
        float bottomEdge = uHalfSize.y;
        float topOfAccent = bottomEdge - uAccentHeight;
        float bandMask = smoothstep(topOfAccent - aa, topOfAccent + aa, vLocalPos.y)
                       * (1.0 - smoothstep(bottomEdge - aa, bottomEdge + aa, vLocalPos.y));

        float spanX = max(uHalfSize.x * 2.0, 1.0);
        float normX = clamp((vLocalPos.x + uHalfSize.x) / spanX, 0.0, 1.0);
        float wave = 0.5 + 0.5 * sin(normX * 3.14159265 - uTime * 2.2);
        vec3 lineGrad = mix(uAccentStart, uAccentEnd, mix(normX, wave, 0.25));

        fillRgb = mix(fillRgb, lineGrad, clamp(bandMask * 0.96, 0.0, 1.0));
        fillAlpha = mix(fillAlpha, 1.0, bandMask * (uUseBlur != 0 ? 0.0 : 1.0));
    }

    // Crisp 1px (or uStrokeWidth) perimeter stroke centered on edge d = 0
    float strokeAlpha = 0.0;
    vec3 strokeRgb = uStrokeColor.rgb;
    if (uStrokeWidth > 0.001 && uStrokeColor.a > 0.0001) {
        float halfStroke = uStrokeWidth * 0.5;
        float strokeBand = abs(d + halfStroke) - halfStroke;
        float strokeMask = 1.0 - smoothstep(-aa, aa, strokeBand);
        strokeAlpha = uStrokeColor.a * strokeMask;
    }

    float bodyAlpha = clamp(fillAlpha * fillMask, 0.0, 1.0);
    float combinedAlpha = strokeAlpha + bodyAlpha * (1.0 - strokeAlpha);
    vec3 combinedRgb = combinedAlpha > 1e-5
        ? (strokeRgb * strokeAlpha + fillRgb * bodyAlpha * (1.0 - strokeAlpha)) / combinedAlpha
        : vec3(0.0);

    // Soft outer Bloom / Glow outside d > 0
    float glowAlpha = 0.0;
    vec3 glowRgb = mix(uAccentStart, uAccentEnd, 0.5);
    if (uGlowRadius > 0.001 && uGlowIntensity > 0.001 && d > -aa) {
        float outerDist = max(d, 0.0);
        float falloff = exp(-outerDist / max(uGlowRadius * 0.45, 0.001));
        float edgeFade = 1.0 - smoothstep(uGlowRadius * 0.4, uGlowRadius, outerDist);
        glowAlpha = falloff * edgeFade * uGlowIntensity * (1.0 - fillMask);
    }

    float finalAlpha = (combinedAlpha + glowAlpha * (1.0 - combinedAlpha)) * uGlobalAlpha;
    if (finalAlpha <= 0.0005) {
        discard;
    }

    vec3 finalRgb = (combinedAlpha + glowAlpha * (1.0 - combinedAlpha)) > 1e-5
        ? (combinedRgb * combinedAlpha + glowRgb * glowAlpha * (1.0 - combinedAlpha))
          / (combinedAlpha + glowAlpha * (1.0 - combinedAlpha))
        : vec3(0.0);

    fragColor = vec4(finalRgb, clamp(finalAlpha, 0.0, 1.0));
}