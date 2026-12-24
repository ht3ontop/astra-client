#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in float LineWidth;

out vec2 local;
out vec4 tint;
flat out vec2 halfSize;
flat out vec2 shape; // corner radius, edge softness
flat out float mode; // see ui.fsh

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    local = UV0;
    tint = Color;
    halfSize = vec2(UV1) / 8.0;
    shape = vec2(UV2) / 16.0;
    mode = LineWidth;
}
