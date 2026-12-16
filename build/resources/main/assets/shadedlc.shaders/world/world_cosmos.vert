#version 330 core

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec2 aUv;
layout(location = 2) in vec4 aColor;

uniform mat4 uViewProj;
uniform vec3 uCameraPos;
uniform vec3 uCameraDir;

out vec3 vWorldDir;
out vec2 vUv;
out vec4 vColor;

void main() {
    vUv = aUv;
    vColor = aColor;

    vec3 relPos = aPos - uCameraPos;
    float lenPos = length(relPos);
    vec3 dirFromPos = lenPos > 1e-4 ? (relPos / lenPos) : normalize(uCameraDir);
    vec3 camForward = length(uCameraDir) > 1e-4 ? normalize(uCameraDir) : vec3(0.0, 0.0, -1.0);

    // Blend vertex view direction with camera look direction for smooth ambient parallax
    vWorldDir = normalize(mix(dirFromPos, camForward, 0.25));
    gl_Position = uViewProj * vec4(aPos, 1.0);
}