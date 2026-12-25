// Tatami Room, 1400 x 3100. Keep the joinery fixed as the light moves.
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying mediump vec2 vTexCoord;
uniform sampler2D uTexture;
uniform float uTime;

#include "ripple.glsl"

// Coordinates in image widths, with the origin at the tip of the spout.
float steam(vec2 uv, float t) {
    float h = (0.5832 - uv.y) / 0.15;
    if (h <= 0.0 || h >= 1.0 || uv.x < 0.045 || uv.x > 0.40) return 0.0;

    // Advect successive bends upwards. The base stays attached to the pot.
    float phase = 12.0 * h - 5.0 * t;
    float bend = sin(phase + 0.7 * sin(2.0 * t - 4.0 * h));
    float x = uv.x - 0.237 + h * (0.042 - 0.055 * bend)
              + 0.012 * h * sin(24.0 * h - 9.0 * t);
    float curl = sin(phase * 2.0 + 30.0 * x + 2.0 * bend);
    float width = 0.004 + 0.032 * h * h + 0.007 * h * (1.0 + curl);
    float d = x / width;
    float core = 1.0 - smoothstep(0.0, 1.6, abs(d));
    float wisp = 1.0 - smoothstep(0.0, 1.2, abs(d + 1.65 * curl));
    float haze = 1.0 - smoothstep(0.0, 3.0, abs(d));
    float fade = smoothstep(0.0, 0.055, h) * (1.0 - smoothstep(0.24, 1.0, h));
    return fade * (0.22 * core + 0.13 * wisp + 0.08 * haze)
           * (0.81 + 0.19 * sin(14.0 * h - 6.0 * t));
}

void main() {
    vec3 ripple = refractTouch(vTexCoord);
    vec2 uv = ripple.xy;
    vec3 color = texture2D(uTexture, uv).rgb;
    float t = uTime * 0.3141592654; // Whole cycles over the renderer's 20 s clock.

    // Modulate sunlit paper and the warm reflection on the tatami.
    float panes = (1.0 - smoothstep(0.59, 0.63, uv.x)) *
                  smoothstep(0.32, 0.35, uv.y) * (1.0 - smoothstep(0.53, 0.55, uv.y));
    float floorLight = smoothstep(0.61, 0.66, uv.y) * (1.0 - smoothstep(0.78, 0.9, uv.y));
    float sun = sin(2.0 * t + 5.0 * uv.x);
    float leaves = sin(26.0 * uv.x + 17.0 * uv.y + 1.3 * sin(3.0 * t))
                 * sin(42.0 * uv.y + 0.9 * sin(5.0 * t));
    float light = panes * (0.065 * sun + 0.085 * leaves)
                + floorLight * (0.075 * sun + 0.045 * leaves);
    color *= 1.0 + light * smoothstep(0.12, 0.65, color.r);

    vec2 lamp = (uv - vec2(0.57, 0.552)) * vec2(1.0, 2.214286);
    float glow = (0.06 + 0.04 * sin(4.0 * t) + 0.015 * sin(9.0 * t))
                 / (1.0 + 250.0 * dot(lamp, lamp));
    color += vec3(1.0, 0.52, 0.18) * glow * (1.0 - color);
    color = mix(color, vec3(1.0, 0.95, 0.84), steam(uv, t));
    gl_FragColor = vec4(rippleLight(color, ripple.z), 1.0);
}
