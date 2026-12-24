#version 330 compatibility
in vec4 tint;
/* RENDERTARGETS: 0,2 */
layout(location = 0) out vec4 o0; layout(location = 1) out vec4 o2;
void main(){ o0 = vec4(pow(tint.rgb, vec3(2.2)), tint.a); o2 = vec4(1, 0, 1, .2); }
