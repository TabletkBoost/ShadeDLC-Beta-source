#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 localUv;
layout(location = 2) in vec2 shapeData;

layout(location = 0) out vec4 fragColor;

float sdRoundedBox(vec2 point, vec2 halfSize, float radius) {
    float r = clamp(radius, 0.0, min(halfSize.x, halfSize.y));
    vec2 q = abs(point) - halfSize + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

void main() {
    vec2 uvPerPixel = max(fwidth(localUv), vec2(0.000001));
    vec2 halfSize = 0.5 / uvPerPixel;
    vec2 point = (localUv - vec2(0.5)) * (2.0 * halfSize);

    float distanceToEdge = shapeData.x < 0.0
            ? length(point) - min(halfSize.x, halfSize.y)
            : sdRoundedBox(point, halfSize, shapeData.x);

    float aa = max(fwidth(distanceToEdge), 0.0001);
    float outerCoverage = 1.0 - smoothstep(-aa, aa, distanceToEdge);
    float coverage = outerCoverage;

    if (shapeData.y > 0.001) {
        float innerCoverage = 1.0 - smoothstep(
                -aa, aa, distanceToEdge + shapeData.y
        );
        coverage = outerCoverage * (1.0 - innerCoverage);
    }

    float alpha = vertexColor.a * coverage;
    if (alpha <= 0.0005) {
        discard;
    }
    fragColor = vec4(vertexColor.rgb, alpha);
}
