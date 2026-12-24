uniform mat4 gbufferModelView, gbufferModelViewInverse, shadowModelView, shadowProjection, shadowModelViewInverse;
uniform sampler2D shadowtex0;
const int shadowMapResolution = 2048;
const float shadowDistance = 64.0;
const float shadowDistanceRenderMul = 1.0;
const float shadowIntervalSize = 2.0;
const float entityShadowDistanceMul = 1.0;
const float ambientOcclusionLevel = 1.0;

float grain(vec2 p, float k){ return fract(52.9829189*fract(dot(p + 5.588238*k, vec2(.06711056, .00583715)))); }
vec3 keyDir(){ return normalize(mat3(shadowModelViewInverse)*vec3(0, 0, 1)); }
// a place in the shadow map; z is depth there
vec3 inShadow(vec3 feet){ vec4 s = shadowProjection*(shadowModelView*vec4(feet, 1)); return s.xyz*.5 + .5; }
float lit1(vec3 s){ if (abs(s.x - .5) > .495 || abs(s.y - .5) > .495 || s.z > 1.0) return 1.0; return step(s.z, texture(shadowtex0, s.xy).r); }
// soft shadow: the few taps differ in every sample the director averages
float shadowAt(vec3 feet, vec3 n, vec2 px, float k){
  vec3 L = keyDir(); float nl = dot(n, L); if (nl <= 0.0) return 0.0;
  vec3 s = inShadow(feet + n*(.05 + .05*(1.0 - nl)) + L*.02); float a = grain(px, k)*6.2832, sum = 0.0;
  for (int i = 0; i < 2; i++){ float r = sqrt((float(i) + grain(px.yx, k + 1.0))/2.0)*SOFT/128.0; sum += lit1(vec3(s.xy + r*vec2(cos(a), sin(a)), s.z)); a += 3.6; }
  return sum/2.0; }
vec3 lampLight(float v){ return LAMP*(pow(v, 2.6)*1.6 + v*.12); }
vec3 airFill(vec3 n){ return mix(GROUNDFILL, SKYFILL, n.y*.5 + .5)*(1.0 + .18*abs(n.x) - .1*abs(n.z)); }
vec3 skyAt(vec3 d){ float up = clamp(d.y, -1.0, 1.0); vec3 c = mix(HORIZON, ZENITH, pow(smoothstep(-.05, .85, up), .7)); return mix(c, HORIZON*.55, smoothstep(0.0, -.6, up)); }
