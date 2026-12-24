#version 330 compatibility
#include "/lib/stage.glsl"
const bool colortex0MipmapEnabled = true;
in vec2 at; uniform sampler2D colortex0; uniform float viewWidth, viewHeight;
layout(location = 0) out vec4 o0;
// a film's curve (the fit of ACES by Narkowicz), gentler in the darks
vec3 curve(vec3 x){ return clamp(x*(2.51*x + .03)/(x*(2.43*x + .59) + .14), 0.0, 1.0); }
void main(){ vec3 c = texture(colortex0, at).rgb, b = vec3(0); vec2 px = 1.0/vec2(viewWidth, viewHeight);
  for (int l = 2; l < 7; l++){ vec2 s = px*exp2(float(l))*.5; int i = (int(TAKE) + l) & 3; vec3 q = textureLod(colortex0, at + s*vec2(i & 1, i >> 1)*2.0 - s, float(l)).rgb; b += max(q - .55, 0.0)*.25; }
  c = (c + b*BLOOM)*EXPOSURE;
  // the curve on each colour alone turns skin orange in warm light: part of it goes by brightness
  float y = max(dot(c, vec3(.25, .65, .1)), 1e-4); c = mix(curve(c), clamp(c*curve(vec3(y)).r/y, 0.0, 1.0), .45); c = pow(c, vec3(1.0/2.2)); float g = dot(c, vec3(.3, .59, .11)); c = mix(vec3(g), c, SATURATION); c = mix(c, c*c*(3.0 - 2.0*c), CONTRAST);
  o0 = vec4(c + (fract(sin(dot(gl_FragCoord.xy + TAKE, vec2(12.9898, 78.233)))*43758.5) - .5)/255.0, 1); }
