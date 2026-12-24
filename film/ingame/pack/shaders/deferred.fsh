#version 330 compatibility
#include "/lib/stage.glsl"
#include "/lib/light.glsl"
/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA8;
const int colortex2Format = RGBA8;
*/
in vec2 at;
uniform sampler2D colortex0, colortex1, colortex2, depthtex0;
uniform mat4 gbufferProjection, gbufferProjectionInverse; uniform float viewWidth, viewHeight;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 o0;
vec3 eyeAt(vec2 p, float z){ vec4 v = gbufferProjectionInverse*vec4(vec3(p, z)*2.0 - 1.0, 1); return v.xyz/v.w; }
float hash(vec3 p){ p = fract(p*.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y)*p.z); }
void main(){
  float z = texture(depthtex0, at).r; vec3 e = eyeAt(at, z), feet = (gbufferModelViewInverse*vec4(e, 1)).xyz, cam = gbufferModelViewInverse[3].xyz, d = normalize(feet - cam); float far = length(feet - cam); vec2 px = gl_FragCoord.xy;
  if (z >= 1.0){ vec3 c = skyAt(d), q = floor(d*230.0); float h = hash(q); c += STARS*smoothstep(.9975, 1.0, h)*smoothstep(.0, .35, d.y)*mix(vec3(.7, .8, 1), vec3(1, .8, .95), fract(h*917.0)); o0 = vec4(c, 1); return; }
  vec4 m = texture(colortex2, at); vec3 c = texture(colortex0, at).rgb, n = normalize(texture(colortex1, at).xyz*2.0 - 1.0), L = keyDir(); float who = step(.6, m.a);
  // corners: how much of the near half-sphere is filled
  float shut = 0.0, a = grain(px, TAKE + 3.0)*6.2832, r0 = grain(px.yx, TAKE + 7.0); vec3 ne = mat3(gbufferModelView)*n;
  for (int i = 0; i < 3; i++){ float u = (float(i) + r0)/3.0, h = 1.0 - 2.0*fract(u*1.7 + r0), s = sqrt(1.0 - h*h); vec3 v = vec3(s*cos(a), s*sin(a), h); a += 2.39996; v = normalize(v + ne*1.05); vec3 p = e + ne*.03 + v*(.12 + 1.0*u*u);
    vec4 q = gbufferProjection*vec4(p, 1); q.xy = q.xy/q.w*.5 + .5; if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) continue; float w = eyeAt(q.xy, texture(depthtex0, q.xy).r).z; shut += step(p.z + .03, w)*smoothstep(1.6, .4, w - p.z); }
  float open = clamp(1.0 - shut/3.0*CORNERS, 0.0, 1.0)*mix(1.0, m.z, .6);
  vec3 l = airFill(n)*open;
  float lit = 0.0; if (abs(feet.y) + abs(feet.x) < 400.0) lit = shadowAt(feet, n, px, TAKE);
  l += KEY*max(dot(n, L), 0.0)*lit;
  // the light behind, on bodies, and a soft one from beside the camera so that a face is never black
  vec3 ahead = -vec3(gbufferModelView[0][2], gbufferModelView[1][2], gbufferModelView[2][2]), back = normalize(vec3(ahead.x, .55, ahead.z));
  l += who*(RIM*pow(max(dot(n, back), 0.0), 1.5) + vec3(FILL)*max(dot(n, normalize(-ahead + vec3(0, .35, 0))), 0.0)*open);
  l += lampLight(m.x)*mix(open, 1.0, .5) + stageLamps(feet, n)*mix(open, 1.0, .5);
  // what the surface throws back whatever its own colour is, so that dark armor keeps its shape
  vec3 sheen = who*(KEY*lit*.06*pow(max(dot(reflect(d, n), L), 0.0), 6.0) + RIM*.12*pow(1.0 - abs(dot(d, n)), 2.0)*open + airFill(n)*.05*open);
  c = c*l + sheen + c*m.y*GLOW;
  float hz = 1.0 - exp(-max(0.0, far - HAZE_FROM)*HAZE); c = mix(c, skyAt(normalize(vec3(d.x, d.y*.35, d.z))), hz);
  o0 = vec4(c, 1); }
