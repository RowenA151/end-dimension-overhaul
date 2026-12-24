// What the director sets, one number a texel (three bytes, -1024 to 1024)
uniform sampler2D stagelight;
float dial(int i){ vec4 c = texelFetch(stagelight, ivec2(i, 0), 0); return dot(floor(c.rgb*255.0 + .5), vec3(65536.0, 256.0, 1.0))/16777215.0*2048.0 - 1024.0; }
vec3 dial3(int i){ return vec3(dial(i), dial(i + 1), dial(i + 2)); }
#define KEY dial3(0)
#define SKYFILL dial3(3)
#define GROUNDFILL dial3(6)
#define LAMP dial3(9)
#define ZENITH dial3(12)
#define HORIZON dial3(15)
#define HAZE dial(18)
#define HAZE_FROM dial(19)
#define SHAFTS dial(20)
#define EXPOSURE dial(21)
#define RIM dial3(22)
#define FILL dial(25)
#define GLOW dial(26)
#define BLOOM dial(27)
#define CONTRAST dial(28)
#define SATURATION dial(29)
#define TAKE dial(30)
#define CORNERS dial(31)
#define SOFT dial(32)
#define STARS dial(33)
// two lamps that the director places in the picture (feet: a place counted from the camera)
vec3 stageLamps(vec3 feet, vec3 n){ vec3 l = vec3(0); for (int i = 34; i < 48; i += 7){ float far = dial(i + 6); if (far <= 0.0) continue; vec3 d = dial3(i) - feet; float q = length(d), k = max(1.0 - q/far, 0.0);
  l += dial3(i + 3)*k*k/(1.0 + .35*q*q)*max(dot(n, d/max(q, .001))*.85 + .15, 0.0); } return l; }
