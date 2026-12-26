#version 330
#extension GL_ARB_separate_shader_objects : require

// Paired with vanilla's core/position_tex_color vertex shader (see
// CustomGuiPipelines.FOG_MASK_PIPELINE). Sampler0 is a per-map-tile fog mask with one texel per
// chunk (red = 1.0 where the chunk is discovered), sampled with LINEAR filtering so the boundary
// between discovered and undiscovered chunks fades over one chunk instead of stepping. The quad is
// drawn over the map tile in the fog colour, with its alpha scaled by how undiscovered the pixel is.
#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

void main() {
    float discovered = smoothstep(0.0, 1.0, texture(Sampler0, texCoord0).r);

    vec4 color = vertexColor;
    color.a *= 1.0 - discovered;

    if (color.a == 0.0) {
        discard;
    }

    fragColor = color * ColorModulator;
}
