#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fullscreen_triangle.glsl>

layout(location = 0) out vec2 texCoord;

// Mirrors the whole frame vertically by flipping the sampled coordinate rather
// than the geometry, so every layer of the main target (sky included) is flipped.
void main() {
    vec2 position = fullscreen_triangle_position();
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    float z = 0.0;
    #else
    float z = -1.0;
    #endif
    gl_Position = vec4(position, z, 1.0);
    vec2 uv = position * 0.5 + 0.5;
    texCoord = vec2(uv.x, 1.0 - uv.y);
}
