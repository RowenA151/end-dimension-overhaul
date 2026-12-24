#version 330 compatibility
#include "/lib/stage.glsl"
in vec2 uv, lm; in vec4 tint; in vec3 nrm, feet; uniform sampler2D gtexture;
/* RENDERTARGETS: 0,2 */
layout(location = 0) out vec4 o0; layout(location = 1) out vec4 o2;
void main(){ vec4 c = texture(gtexture, uv)*tint; o0 = vec4(pow(c.rgb, vec3(2.2))*GLOW, c.a); o2 = vec4(1, 1, 1, .2); }
