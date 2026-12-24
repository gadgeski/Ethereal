// Indigo Grain, 1400 x 3100. UV origin is the upper left.
// All motion is periodic over 20 seconds to preserve precision on long runs.
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying mediump vec2 vTexCoord;
uniform sampler2D uTexture;
uniform float uTime;
uniform float uScanlineStrength;

float inside(float v, float lo, float hi, float fade) {
    return smoothstep(lo, lo + fade, v) * (1.0 - smoothstep(hi - fade, hi, v));
}

// In sheared space each streak stays in its lane as it falls to the left.
float rain(vec2 uv, float lanes, float speed) {
    float x = (uv.x + 1.21 * uv.y) * lanes;
    float lane = floor(x);
    float seed = fract(lane * 0.61803);
    float y = fract(uv.y * 4.0 - uTime * speed + seed * 7.0);
    float dx = abs(fract(x) - (0.2 + 0.6 * fract(seed * 11.0)));
    float line = 1.0 - smoothstep(0.0, lanes * 0.0024, dx);
    return line * inside(y, 0.0, 0.08 + seed * 0.1, 0.036) * (0.5 + seed);
}

#include "ripple.glsl"

void main() {
    vec3 ripple = refractTouch(vTexCoord);
    vec2 uv = ripple.xy;
    float phase = uTime * 0.314159265;
    float panes = inside(uv.y, 0.239, 0.372, 0.004)
                + inside(uv.y, 0.388, 0.714, 0.004);
    float glass = panes * (inside(uv.x, 0.200, 0.486, 0.007)
                         + inside(uv.x, 0.508, 0.800, 0.007));

    // The artwork is flattened. Pin the rod, frame, mullions and sill.
    vec2 sampleUV = uv;
    if (uv.x < 0.49) {
        // Slide continuously across horizontal bars to avoid creases in the folds.
        float frame = inside(uv.x, 0.107, 0.265, 0.062) * inside(uv.y, 0.195, 0.795, 0.052);
        float fabric = inside(uv.x, 0.008, 0.489, 0.078) * (1.0 - frame);
        float wind = sin(phase * 4.0 - uv.y * 4.0) + 0.28 * sin(phase * 7.0 - uv.y * 6.0);
        sampleUV.x -= fabric * smoothstep(0.185, 0.84, uv.y) * wind * 0.031;
    }
    vec3 color = texture2D(uTexture, sampleUV).rgb;
    if (glass > 0.0) {
        // Fade behind the curtain, silhouettes, plant and cup.
        float sky = smoothstep(0.33, 0.52, color.b);
        float drops = rain(uv, 14.0, 1.45) + 0.55 * rain(uv + 0.31, 23.0, 0.95);
        color += vec3(0.115, 0.145, 0.19) * drops * glass * sky;
    }

    // Steam rises from the cup rim, widening and dispersing as it ascends.
    if (uv.x > 0.55 && uv.x < 0.67 && uv.y > 0.618 && uv.y < 0.708) {
        float h = (0.708 - uv.y) / 0.09;
        float curl = h * 8.0 - phase * 6.0;
        float center = 0.609 + h * (0.018 * sin(curl) + 0.011 * sin(phase * 4.0));
        float width = 0.006 + 0.017 * h;
        float mist = 1.0 - smoothstep(0.0, width, abs(uv.x - center));
        mist *= inside(h, 0.0, 1.0, 0.28) * (0.66 + 0.34 * cos(curl));
        color += mist * vec3(0.135, 0.15, 0.19);
    }
    color -= uScanlineStrength * (0.5 + 0.5 * sin(uv.y * 800.0));
    gl_FragColor = vec4(rippleLight(color, ripple.z), 1.0);
}
