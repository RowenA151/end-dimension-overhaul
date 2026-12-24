// see-through things, lit as they are drawn (over what deferred has lit already)
#include "/lib/stage.glsl"
#include "/lib/light.glsl"
in vec2 uv, lm; in vec4 tint; in vec3 nrm, feet;
uniform sampler2D gtexture; uniform vec4 entityColor; uniform float alphaTestRef;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 o0;
void main(){
  vec4 c = texture(gtexture, uv)*tint; if (c.a < max(alphaTestRef, .004)) discard;
  c.rgb = pow(mix(c.rgb, entityColor.rgb, entityColor.a), vec3(2.2));
#ifdef PARTICLES
  vec3 l = airFill(vec3(0, .4, 0))*1.4 + KEY*.35 + lampLight(lm.x)*1.5 + smoothstep(.85, 1.0, lm.x)*GLOW*.8;
#else
  vec3 n = normalize(nrm); if (!gl_FrontFacing) n = -n; vec3 L = keyDir();
  vec3 l = airFill(n) + KEY*max(dot(n, L), 0.0)*lit1(inShadow(feet + n*.1)) + lampLight(lm.x);
#ifdef WATER
  vec3 v = normalize(feet - gbufferModelViewInverse[3].xyz); float f = pow(1.0 - abs(dot(n, v)), 4.0); l *= 1.0 - f*.6; c.rgb = c.rgb*l + skyAt(reflect(v, n))*f + KEY*pow(max(dot(reflect(v, n), L), 0.0), 120.0)*2.0; l = vec3(1); c.a = mix(c.a, 1.0, f*.6);
#endif
#endif
  c.rgb *= l; float d = max(0.0, length(feet) - HAZE_FROM); c.rgb = mix(c.rgb, HORIZON, 1.0 - exp(-d*HAZE));
  o0 = c; }
