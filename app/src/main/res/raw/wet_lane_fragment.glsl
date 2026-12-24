// Wet Lane, 1400 x 3100. The canopy is on the left, sunset at (0.46, 0.38).
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying mediump vec2 vTexCoord;
uniform sampler2D uTexture;
uniform float uTime;

// Each leaf swings while falling, rolling to reveal a warmer underside.
// Distances in the local leaf frame are measured in units of image width.
vec3 drift(vec3 scene, vec2 uv, vec2 start, float age, float seed, float size) {
    if (age > 0.84) return scene;
    float t = age / 0.84;
    float swing = t * (13.0 + seed) + seed;
    vec2 pos = start + vec2(0.22 * t + 0.06 * (sin(swing) - sin(seed)),
                            0.39 * t + 0.009 * (sin(2.0 * swing) - sin(2.0 * seed)));
    vec2 local = (uv - pos) * vec2(1.0, 2.214286);
    if (dot(local, local) > 1.6 * size * size) return scene;

    float angle = 1.35 * cos(swing) + 0.37 * swing;
    float roll = sin(swing * 1.77);
    float c = cos(angle), s = sin(angle);
    vec2 p = mat2(c, -s, s, c) * local / size;
    p.y += 0.16 * (p.x * p.x - 0.3);
    float halfWidth = (0.15 + 0.42 * abs(roll)) * (1.0 - p.x * p.x);
    float cover = (1.0 - smoothstep(-0.09, 0.09, abs(p.y) - halfWidth))
                * smoothstep(0.0, 0.04, t) * (1.0 - smoothstep(0.72, 1.0, t));
    vec3 leaf = mix(vec3(0.15, 0.045, 0.10), vec3(0.52, 0.24, 0.075), 0.5 + 0.5 * roll);
    leaf *= 0.76 + 0.24 * smoothstep(-0.04, 0.04, p.y);
    return mix(scene, leaf, cover * 0.93);
}

#include "ripple.glsl"

void main() {
    vec3 ripple = refractTouch(vTexCoord);
    vec2 uv = ripple.xy;
    vec2 sampleUV = uv;
    float phase = uTime * 0.314159265;
    // Pin the power lines and lamp. Let only the outermost leaves catch the wind.
    if (uv.x < 0.62 && uv.y < 0.31) {
        float edge = 0.445 + 0.17 * (1.0 - smoothstep(0.23, 0.255, uv.y));
        float tips = smoothstep(0.15, 0.43, uv.x) * (1.0 - smoothstep(edge - 0.035, edge, uv.x))
                   * (1.0 - smoothstep(0.28, 0.31, uv.y));
        float wires = smoothstep(0.075, 0.116, uv.y) * (1.0 - smoothstep(0.17, 0.20, uv.y));
        tips *= 1.0 - wires * smoothstep(0.39, 0.49, uv.x);
        float breeze = sin(phase * 4.0 + uv.y * 19.0) + 0.41 * sin(phase * 9.0 + uv.x * 32.0);
        sampleUV += tips * breeze * vec2(0.004, 0.00085);
    }
    vec3 color = texture2D(uTexture, sampleUV).rgb;
    if (uv.y > 0.56) {
        // Vary only the warm reflected highlights, never the road geometry.
        float wet = smoothstep(0.56, 0.65, uv.y) * (1.0 - smoothstep(0.21, 0.35, abs(uv.x - 0.39)));
        float glint = sin(phase * 5.0 + uv.y * 69.0) * sin(phase * 3.0 + uv.x * 23.0);
        color += vec3(0.034, 0.024, 0.014) * wet * smoothstep(0.55, 0.91, color.r) * glint;
    }
    if (uv.x > 0.22 && uv.y > 0.18 && uv.y < 0.71) {
        color = drift(color, uv, vec2(0.423, 0.276), fract(0.15 * uTime + 0.13), 0.8, 0.017);
        color = drift(color, uv, vec2(0.580, 0.224), fract(0.10 * uTime + 0.06), 2.3, 0.013);
        color = drift(color, uv, vec2(0.367, 0.279), fract(0.15 * uTime + 0.92), 4.1, 0.010);
    }
    gl_FragColor = vec4(rippleLight(color, ripple.z), 1.0);
}
