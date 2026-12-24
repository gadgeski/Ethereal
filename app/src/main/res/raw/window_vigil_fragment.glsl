// Window Vigil, 1400 x 3100. The artwork's grain stays fixed to the glass.
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying mediump vec2 vTexCoord;
uniform sampler2D uTexture;
uniform float uTime;

float hash(vec2 cell) {
    vec3 p = fract(cell.xyx * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 19.19);
    return fract((p.x + p.y) * p.z);
}

// A bead gathers, clings, then slips down, leaving a narrowing wet trail.
// xy = local refraction, z = rim lighting. Each cycle fades before it wraps.
vec3 bead(vec2 uv, vec2 grid, float radius, float travel) {
    // Stagger columns so resting drops do not line up across the pane.
    uv.y += fract(floor(uv.x * grid.x) * 0.618034) / grid.y;
    vec2 id = floor(uv * grid);
    float seed = hash(id);
    float age = fract(uTime * (2.0 + floor(4.0 * seed)) / 20.0 + hash(id + 3.1));
    float life = smoothstep(0.0, 0.22, age) * (1.0 - smoothstep(0.79, 1.0, age));
    float slip = smoothstep(0.39 + 0.22 * seed, 0.94, age);
    vec2 center = vec2(0.17 + 0.66 * hash(id + 7.7), 0.12 + (0.78 - travel) * seed);
    center.y += travel * slip;
    vec2 d = (fract(uv * grid) - center) / grid;
    d.y *= 3100.0 / 1400.0;
    float r = radius * (0.55 + 0.45 * seed);
    float tail = (1.0 - smoothstep(0.0, 0.23 * r, abs(d.x)))
        * smoothstep(0.0, r, -d.y) * (1.0 - smoothstep(0.0, 0.15, -d.y)) * slip;
    vec2 p = d / r;
    p.y *= 0.78 - 0.26 * sin(3.141593 * slip);
    p.x *= 1.0 + 0.4 * clamp(-p.y, 0.0, 1.0);
    float lens = 1.0 - smoothstep(0.42, 1.1, dot(p, p));
    float shine = 1.0 - smoothstep(0.05, 0.50, length(p - vec2(0.25, 0.38)));
    float light = 0.055 * tail + 0.30 * shine - 0.062 * lens;
    return life * vec3(-p * lens * r * vec2(2.4, 1.1), light);
}

#include "ripple.glsl"

void main() {
    vec3 ripple = refractTouch(vTexCoord);
    vec2 uv = ripple.xy;
    // Exclude the flat top margin, jamb, sloping sash, latch and sill.
    float rail = uv.y + 0.046 * uv.x;
    float edge = min(uv.x - 0.088, min(uv.y - 0.133, 0.851 + 0.112 * uv.x - uv.y));
    float latch = 0.012 * (1.0 - smoothstep(0.046, 0.062, abs(uv.x - 0.558)));
    float pane = smoothstep(0.0, 0.012, edge)
        * (1.0 - smoothstep(0.335 - latch, 0.344 - latch, rail)
           + smoothstep(0.378, 0.387, rail));
    vec3 drops = vec3(0.0);
    if (pane > 0.0) {
        drops = bead(uv, vec2(8.0, 5.0), 0.011, 0.60)
              + 0.64 * bead(uv + vec2(0.131, 0.057), vec2(12.0, 8.0), 0.006, 0.16);
    }
    vec3 color = texture2D(uTexture, uv + pane * drops.xy).rgb;
    color += pane * drops.z * vec3(0.78, 0.90, 1.0);
    gl_FragColor = vec4(rippleLight(color, ripple.z), 1.0);
}
