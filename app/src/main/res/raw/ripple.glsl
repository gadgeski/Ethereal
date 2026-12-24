// xy: texture coordinates, z: signed light from the local water slope.
// Each vec4 contains the center, radius and remaining amplitude.
uniform vec4 uWaves[4];
uniform vec2 uAspect;
uniform int uWaveCount;

vec3 refractTouch(vec2 uv) {
    if (uWaveCount == 0) return vec3(uv, 0.0);
    vec2 offset = vec2(0.0);
    float light = 0.0;
    for (int i = 0; i < 4; ++i) {
        if (i >= uWaveCount) break;
        vec4 wave = uWaves[i];
        vec2 delta = (uv - wave.xy) * uAspect;
        float d = length(delta);
        float front = d - wave.z;
        if (front > 0.13) continue;

        // Rounded lens under the fingertip, followed by two diminishing crests.
        vec2 normal = delta / max(0.012, d);
        float width = 0.047 + 0.085 * wave.z;
        float x = front / width;
        float envelope = 1.0 - smoothstep(0.0, 2.55, abs(x + 0.66));
        float slope = sin(4.65 * x) * envelope;
        float lens = (1.0 - smoothstep(0.0, 0.15, d)) *
                     (1.0 - smoothstep(0.0, 0.18, wave.z));
        offset += normal * (0.012 * slope - 0.016 * lens) * wave.w;

        // The bright edge faces a soft light at upper left. No opaque ring.
        float highlight = 1.0 - smoothstep(0.0, 0.42, abs(x - 0.12));
        float incidence = dot(normal, vec2(-0.6, -0.8));
        light += wave.w * (0.085 * slope * incidence +
                 highlight * (0.065 + 0.045 * incidence) + 0.03 * lens);
    }
    vec2 margin = min(uv, 1.0 - uv) * uAspect;
    vec2 shift = clamp(offset, vec2(-0.027), vec2(0.027));
    shift *= smoothstep(vec2(0.0), vec2(0.045), margin);
    return vec3(uv + shift / uAspect, clamp(light, -0.13, 0.20));
}

vec3 rippleLight(vec3 color, float light) {
    return color + max(light, 0.0) * (1.0 - color) + min(light, 0.0) * color;
}
