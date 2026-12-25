// Halftone Curve. Coordinates refer to the 1400 x 3100 artwork.
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying mediump vec2 vTexCoord;
uniform sampler2D uTexture;
uniform float uTime;

#include "ripple.glsl"

// Two strands fold around a common path. Phase advances to the left.
float ribbon(vec2 uv, float path, float width, float phase) {
    float turn = sin(uv.x * 13.0 + phase);
    float fold = sin(uv.x * 26.0 + phase * 2.0 + 0.9 * turn);
    float y = (uv.y - path) / width - 0.62 * turn - 0.28 * fold;
    float veil = 1.0 - smoothstep(0.0, 1.9, abs(y));
    float silk = 1.0 - smoothstep(0.0, 0.62, abs(y + 0.52 * fold));
    float thread = 1.0 - smoothstep(0.0, 0.24, abs(y - 0.48 * fold));
    return (0.32 * veil + 0.48 * silk + 0.20 * thread) * (0.72 + 0.28 * turn);
}

void main() {
    vec3 ripple = refractTouch(vTexCoord);
    vec2 uv = ripple.xy;
    vec3 base = texture2D(uTexture, uv).rgb;
    float t = uTime * 0.3141592654; // Integer harmonics loop with the renderer at 20 s.
    float x = uv.x;
    float y = uv.y;

    // Illuminate the printed dots in place so wires and rooflines stay sharp.
    float dots = smoothstep(0.065, 0.27, base.g - base.r);
    float pulse = 0.5 + 0.5 * sin(11.0 * x + 24.0 * y + 3.0 * t);
    float mist = 0.0;
    if (y < 0.34) {
        float sky = 0.21 + 0.055 * sin(4.8 * x - 1.0);
        mist = 0.30 * ribbon(uv, sky, 0.020, 2.0 * t);
    } else if (y < 0.62) {
        float street = 0.475 + 0.085 * x - 0.022 * sin(x * 8.0);
        mist = ribbon(uv, street, 0.029, 3.0 * t) *
               (1.0 - smoothstep(0.70, 0.98, x));
        mist += 0.65 * ribbon(uv, 0.54 - 0.12 * x, 0.020, 3.0 * t + 1.6)
                * smoothstep(0.34, 0.68, x);
    } else {
        float nearPath = 0.75 + 0.055 * sin(5.5 * x - 2.5);
        mist = ribbon(uv, nearPath, 0.029, 2.0 * t + 2.3) * smoothstep(0.08, 0.65, x);
        // A shorter wisp travels out of the bend beneath the lamp.
        float tail = 0.5 + 0.5 * cos(6.2831853 * (x - 0.65) + 2.0 * t);
        mist += ribbon(uv, 0.71 - 0.055 * x, 0.015, 4.0 * t)
                * smoothstep(0.56, 0.98, tail) * smoothstep(0.12, 0.34, x)
                * (1.0 - smoothstep(0.67, 0.79, x));
    }

    vec2 lamp = (uv - vec2(0.775, 0.599)) * vec2(1.0, 2.214286);
    float halo = 1.0 / (1.0 + 1350.0 * dot(lamp, lamp));
    float glow = mist * (0.24 + 0.23 * dots) + dots * (0.15 * pulse - 0.045)
               + halo * (0.42 + 0.09 * sin(4.0 * t));
    vec3 color = base + vec3(0.24, 0.91, 1.0) * glow * (1.0 - base);
    gl_FragColor = vec4(rippleLight(color, ripple.z), 1.0);
}
