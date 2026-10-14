#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Strength;
uniform float WarpProgress;
uniform float SwayX;
uniform float SwayY;

in vec2 texCoord;
out vec4 fragColor;

float stretchBand(float radius, float inner, float outer, float amplitude) {
    float t = clamp((radius - inner) / (outer - inner), 0.0, 1.0);
    float shoulder = t * (1.0 - t);
    // Identity at both ends, with matching derivatives. At amplitude <= .207
    // each band stays monotonic, so composing bands cannot fold the scene over.
    return radius + amplitude * (outer - inner) * 16.0 * shoulder * shoulder;
}

void main() {
    vec2 delta = texCoord - vec2(0.5);
    float strength = clamp(Strength, 0.0, 1.0);
    float progress = clamp(WarpProgress, 0.0, 1.0);

    // Nested rounded rectangles follow the screen proportions, all sharing one center.
    // The eighth-power norm avoids the diagonal crease of a max(x,y) rectangle.
    vec2 p = abs(delta) * 2.0;
    vec2 p2 = p * p;
    vec2 p4 = p2 * p2;
    vec2 p8 = p4 * p4;
    float radius = sqrt(sqrt(sqrt(p8.x + p8.y)));
    float mapped = radius;
    if (radius < 1.0) {
        // Outside-in onset; every band locally stretches and compresses the image.
        // Progress is independent of the accessibility intensity setting.
        float gain = 0.207 * strength; // Four-layer strength increased by another 15%.
        mapped = stretchBand(mapped, 0.56, 1.00, gain * smoothstep(0.00, 0.65, progress));
        mapped = stretchBand(mapped, 0.38, 0.72, gain * smoothstep(0.10, 0.80, progress));
        mapped = stretchBand(mapped, 0.20, 0.52, gain * smoothstep(0.22, 0.92, progress));
        mapped = stretchBand(mapped, 0.00, 0.36, gain * smoothstep(0.34, 1.00, progress));
        // Give even the innermost scene a gentle pull instead of leaving a still center region.
        float remaining = 1.0 - mapped;
        mapped += 0.138 * strength * mapped * remaining * remaining;
    }
    vec2 warped = vec2(0.5) + delta * (radius > 0.0 ? mapped / radius : 1.0);
    // Dispersion follows the actual layered displacement and vanishes at center and border.
    vec2 fringe = (warped - texCoord) * 0.012;

    // Move the entire scene gently after radial contraction, with no local wave centers.
    // Inset every channel by 0.5% per edge at full charge, covering the <=0.3% sway.
    float inset = 1.0 - 0.010 * strength;
    warped = vec2(0.5) + (warped - vec2(0.5)) * inset + vec2(SwayX, SwayY);
    fringe *= inset;

    vec4 center = texture(DiffuseSampler, warped);
    float red = texture(DiffuseSampler, warped + fringe).r;
    float blue = texture(DiffuseSampler, warped - fringe).b;
    fragColor = vec4(red, center.g, blue, 1.0);
}
