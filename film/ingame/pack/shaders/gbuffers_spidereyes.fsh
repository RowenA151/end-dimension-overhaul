#version 330 compatibility
#include "/lib/stage.glsl"
in vec2 uv; in vec4 tint; uniform sampler2D gtexture;
/* RENDERTARGETS: 0,2 */
layout(location = 0) out vec4 o0; layout(location = 1) out vec4 o2;
void main(){ vec4 c = texture(gtexture, uv)*tint; float v = max(max(c.r, c.g), c.b)*c.a; if (v < .03) discard; o0 = vec4(pow(c.rgb, vec3(2.2))*c.a, 1); o2 = vec4(1, min(v*1.6, 1.0), 1, 1); }
