#version 120
// A test pack for the End Overhaul: everything else is Iris's fallback; the final pass adds a dark vignette and a
// faint warm tint so a screenshot shows the pack is drawing the frame.
uniform sampler2D colortex0;
varying vec2 texcoord;
void main() {
    vec3 c = texture2D(colortex0, texcoord).rgb;
    float v = 1.0 - 0.55 * smoothstep(0.35, 0.85, length(texcoord - 0.5));
    gl_FragColor = vec4(c * vec3(1.08, 1.0, 0.9) * v, 1.0);
}
