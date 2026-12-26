#version 330
#extension GL_ARB_separate_shader_objects : require

// Paired with vanilla's core/position_tex_color vertex shader (see
// CustomGuiPipelines.FOG_PARCHMENT_PIPELINE). Like fog_mask.fsh, Sampler0 is the per-chunk
// discovery mask (padded by one texel per side) and texCoord0 is in mask space. Sampler1 is the map
// tile itself: undiscovered terrain is redrawn as a monotone ink-on-parchment ramp of the tile's
// luminance, lightly blurred and posterised into a few flat tones so that only the broad geography
// (coast, forest, mountain masses) stays legible while fine detail, colour, names and icons are
// withheld. Water keeps a distinct pale, cool tone so coastlines and rivers read. The vertex colour
// is the paper colour, and its alpha is not opacity but how strongly the terrain shows through: 0 is
// blank paper, 1 is the full ramp. The fog itself is always opaque.
#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

// Ink and water tones relative to the paper colour
const vec3 INK = vec3(0.468, 0.409, 0.365);
const float MIN_LUMINANCE = 0.35;
const float TONE_BANDS = 4.0;
const float BLUR_TEXELS = 1.0;
// Water on the map is a deeply saturated blue; ice and snow are only faintly blue-tinted
const vec3 WATER = vec3(0.894, 0.966, 1.081);
const float WATER_BLUE_DOMINANCE = 0.30;

void main() {
    float discovered = smoothstep(0.0, 1.0, texture(Sampler0, texCoord0).r);

    // Strip the one-texel padding ring to get back to tile space
    vec2 maskTexels = vec2(textureSize(Sampler0, 0));
    vec2 tileCoord = (texCoord0 * maskTexels - 1.0) / (maskTexels - 2.0);
    vec2 blur = BLUR_TEXELS / vec2(textureSize(Sampler1, 0));
    vec4 tile = (texture(Sampler1, tileCoord)
                    + texture(Sampler1, tileCoord + vec2(blur.x, 0.0))
                    + texture(Sampler1, tileCoord - vec2(blur.x, 0.0))
                    + texture(Sampler1, tileCoord + vec2(0.0, blur.y))
                    + texture(Sampler1, tileCoord - vec2(0.0, blur.y)))
            / 5.0;

    bool isWater = tile.b - max(tile.r, tile.g) > WATER_BLUE_DOMINANCE;
    float luminance = dot(tile.rgb, vec3(0.299, 0.587, 0.114));
    luminance = floor(luminance * TONE_BANDS + 0.5) / TONE_BANDS;
    vec3 paper = vertexColor.rgb;
    vec3 terrain = paper * (isWater ? WATER : mix(INK, vec3(1.0), mix(MIN_LUMINANCE, 1.0, luminance)));
    vec4 color = vec4(mix(paper, terrain, vertexColor.a), tile.a * (1.0 - discovered));

    if (color.a == 0.0) {
        discard;
    }

    fragColor = color * ColorModulator;
}
