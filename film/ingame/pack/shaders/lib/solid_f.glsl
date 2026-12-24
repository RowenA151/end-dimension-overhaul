in vec2 uv, lm; in vec4 tint; in vec3 nrm; in float glow;
uniform sampler2D gtexture; uniform vec4 entityColor; uniform float alphaTestRef;
/* RENDERTARGETS: 0,1,2 */
layout(location = 0) out vec4 o0; layout(location = 1) out vec4 o1; layout(location = 2) out vec4 o2;
void main(){
  vec4 c = texture(gtexture, uv);
#ifdef BLOCKS
  c.rgb *= tint.rgb; float ao = tint.a; if (c.a < max(alphaTestRef, .1)) discard;
#else
  c *= tint; float ao = 1.0; if (c.a < max(alphaTestRef, .1)) discard;
#endif
#ifdef BODIES
  c.rgb = mix(c.rgb, entityColor.rgb, entityColor.a); float who = 1.0;
#else
  float who = 0.0;
#endif
  vec3 n = normalize(nrm); if (!gl_FrontFacing) n = -n;
  o0 = vec4(pow(c.rgb, vec3(2.2)), 1.0); o1 = vec4(n*.5 + .5, 1.0); o2 = vec4(lm.x, glow, ao, .2 + .8*who); }
