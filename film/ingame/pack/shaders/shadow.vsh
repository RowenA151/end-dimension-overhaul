#version 330 compatibility
out vec2 uv; out float a;
void main(){ gl_Position = ftransform(); uv = (gl_TextureMatrix[0]*gl_MultiTexCoord0).xy; a = 1.0; }
