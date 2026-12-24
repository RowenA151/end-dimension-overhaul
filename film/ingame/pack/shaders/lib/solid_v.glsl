attribute vec4 at_midBlock;
out vec2 uv, lm; out vec4 tint; out vec3 nrm; out float glow;
uniform mat4 gbufferModelViewInverse;
void main(){ gl_Position = ftransform(); uv = (gl_TextureMatrix[0]*gl_MultiTexCoord0).xy; lm = clamp((gl_TextureMatrix[1]*gl_MultiTexCoord1).xy*1.0667 - .0333, 0.0, 1.0); tint = gl_Color; nrm = mat3(gbufferModelViewInverse)*(gl_NormalMatrix*gl_Normal);
#ifdef BLOCKS
  glow = clamp(at_midBlock.w/15.0, 0.0, 1.0);
#else
  glow = 0.0;
#endif
}
