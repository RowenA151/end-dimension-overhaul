#version 330 compatibility
in vec2 uv; in float a; uniform sampler2D gtexture;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 o0;
void main(){ if (texture(gtexture, uv).a < .3) discard; o0 = vec4(1); }
