#version 330 core

in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uTex;
uniform vec2 uHalfPixel;
uniform float uOffset;

void main() {
    vec2 o = uHalfPixel * max(uOffset, 0.0);

    // 8 samples: 4 axial at weight 1.0, 4 diagonal at weight 2.0 -> total weight = 12.0
    vec4 sum = vec4(0.0);
    sum += texture(uTex, vUv + vec2(-o.x * 2.0, 0.0)) * 1.0;
    sum += texture(uTex, vUv + vec2( o.x * 2.0, 0.0)) * 1.0;
    sum += texture(uTex, vUv + vec2( 0.0,  o.y * 2.0)) * 1.0;
    sum += texture(uTex, vUv + vec2( 0.0, -o.y * 2.0)) * 1.0;

    sum += texture(uTex, vUv + vec2(-o.x,  o.y)) * 2.0;
    sum += texture(uTex, vUv + vec2( o.x,  o.y)) * 2.0;
    sum += texture(uTex, vUv + vec2( o.x, -o.y)) * 2.0;
    sum += texture(uTex, vUv + vec2(-o.x, -o.y)) * 2.0;

    fragColor = sum / 12.0;
}