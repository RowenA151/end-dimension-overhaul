#version 330 compatibility
// the shimmer of enchanted things: a little is added to the thing's own colour, and lit with it
in vec2 uv; in vec4 tint; uniform sampler2D gtexture;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 o0;
void main(){ vec4 c = texture(gtexture, uv)*tint; if (c.a < .1) discard; o0 = vec4(pow(c.rgb, vec3(2.2))*.3, 0); }
