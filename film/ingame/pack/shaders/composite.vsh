#version 330 compatibility
out vec2 at;
void main(){ gl_Position = ftransform(); at = gl_MultiTexCoord0.xy; }
