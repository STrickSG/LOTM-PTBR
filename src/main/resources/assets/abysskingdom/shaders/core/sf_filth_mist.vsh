#version 330 core
#moj_import <photon:particle.glsl>
// THE FILTH'S MIST (mesh abyss_mist): passes the sheet's own coordinates and the camera-relative position to sf_filth_mist.fsh.
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out vec3 mLocal;
out vec3 mCam;
out vec2 mUV;
out vec4 vertexColor;
void main() {
    ParticleData data = getParticleData();
    gl_Position = ProjMat * ModelViewMat * vec4(data.Position, 1.0);
    mLocal = data.ObjectPosition;
    mCam = data.Position;
    mUV = data.UV;
    vertexColor = data.Color;
}