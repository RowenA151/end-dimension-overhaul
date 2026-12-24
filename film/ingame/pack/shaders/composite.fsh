#version 330 compatibility
#include "/lib/stage.glsl"
#include "/lib/light.glsl"
in vec2 at; uniform sampler2D colortex0, depthtex0; uniform mat4 gbufferProjectionInverse;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 o0;
// light in the air: how much of the way to a point lies in the key light
void main(){ vec3 c = texture(colortex0, at).rgb;
  if (SHAFTS > .001){ float z = texture(depthtex0, at).r; vec4 v = gbufferProjectionInverse*vec4(vec3(at, z)*2.0 - 1.0, 1); vec3 feet = (gbufferModelViewInverse*vec4(v.xyz/v.w, 1)).xyz, cam = gbufferModelViewInverse[3].xyz, w = feet - cam; float far = length(w), go = min(far, 56.0); w /= far;
    float sum = 0.0, j = grain(gl_FragCoord.xy, TAKE + 11.0); for (int i = 0; i < 4; i++) sum += lit1(inShadow(cam + w*go*(float(i) + j)/4.0));
    float g = dot(w, keyDir()), ph = .35 + 1.4*pow(max(g, 0.0), 6.0); c += mix(KEY, HORIZON*8.0, .5)*SHAFTS*sum/4.0*go/56.0*ph; }
  o0 = vec4(max(c, 0.0), 1); }
