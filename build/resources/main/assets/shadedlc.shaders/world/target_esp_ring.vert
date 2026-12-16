#version 330 core

layout(location = 0) in vec3 aPos;
layout(location = 1) in vec2 aUv;
layout(location = 2) in vec4 aColor;
layout(location = 3) in float aPhase;

uniform mat4 uViewProj;

out vec2 vUv;
out vec4 vColor;
out float vPhase;
out vec3 vLocalPos;

void main() {
    vUv = aUv;
    vColor = aColor;
    vPhase = aPhase;
    vLocalPos = aPos;

    gl_Position = uViewProj * vec4(aPos, 1.0);
}