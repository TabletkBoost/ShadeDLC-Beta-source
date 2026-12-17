#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 localUv;
layout(location = 2) in vec2 shapeData;

uniform sampler2D Sampler0;

layout(location = 0) out vec4 fragColor;

float sdRoundedBox(vec2 point, vec2 halfSize, float radius) {
    float r = clamp(radius, 0.0, min(halfSize.x, halfSize.y));
    vec2 q = abs(point) - halfSize + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

void main() {
    // Derivatives convert normalized quad UVs into framebuffer-pixel units.
    // Shape parameters are ratios, so radii and strokes scale with GUI scale
    // and any active pose transform instead of becoming too thin at HiDPI.
    vec2 uvPerPixel = max(fwidth(localUv), vec2(0.000001));
    vec2 halfSize = 0.5 / uvPerPixel;
    vec2 point = (localUv - vec2(0.5)) * (2.0 * halfSize);
    float minHalfSize = min(halfSize.x, halfSize.y);

    float distanceToEdge;
    if (shapeData.x < 0.0) {
        distanceToEdge = length(point) - minHalfSize;
    } else {
        float radiusPx = shapeData.x * (2.0 * minHalfSize);
        distanceToEdge = sdRoundedBox(point, halfSize, radiusPx);
    }

    float aa = max(fwidth(distanceToEdge), 0.0001);
    float outerCoverage = 1.0 - smoothstep(-aa, aa, distanceToEdge);
    float coverage = outerCoverage;

    float strokePx = shapeData.y * (2.0 * minHalfSize);
    if (strokePx > 0.001) {
        float innerCoverage = 1.0 - smoothstep(
                -aa, aa, distanceToEdge + strokePx
        );
        coverage = outerCoverage * (1.0 - innerCoverage);
    }

    if (coverage <= 0.0005) {
        discard;
    }

    // The captured scene texture is refreshed after Minecraft's native blur barrier.
    // GUI elements are prepared earlier, so the stable texture view can be bound now.
    vec2 screenUv = gl_FragCoord.xy / vec2(textureSize(Sampler0, 0));
    vec3 backdrop = texture(Sampler0, screenUv).rgb;
    vec3 glassColor = mix(backdrop, vertexColor.rgb, clamp(vertexColor.a, 0.0, 1.0));
    fragColor = vec4(glassColor, coverage);
}
