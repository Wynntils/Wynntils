/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.text;

import com.wynntils.core.text.type.StyleType;
import com.wynntils.utils.colors.CustomColor;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.ResolvableProfile;

public final class PartStyle {
    private static final String STYLE_PREFIX = "§";
    private static final Int2ObjectMap<ChatFormatting> INTEGER_TO_CHATFORMATTING_MAP = Arrays.stream(
                    ChatFormatting.values())
            .collect(
                    Int2ObjectOpenHashMap::new,
                    (map, fmt) -> {
                        TextColor tc = TextColor.fromLegacyFormat(fmt);
                        if (tc != null) {
                            map.put(tc.getValue() | 0xFF000000, fmt);
                        }
                    },
                    Int2ObjectMap::putAll);

    private final StyledTextPart owner;

    private final CustomColor color;
    private final CustomColor shadowColor;
    private final boolean obfuscated;
    private final boolean bold;
    private final boolean strikethrough;
    private final boolean underlined;
    private final boolean italic;
    private final ClickEvent clickEvent;
    private final HoverEvent hoverEvent;
    private final FontDescription font;

    private PartStyle(
            StyledTextPart owner,
            CustomColor color,
            CustomColor shadowColor,
            boolean obfuscated,
            boolean bold,
            boolean strikethrough,
            boolean underlined,
            boolean italic,
            ClickEvent clickEvent,
            HoverEvent hoverEvent,
            FontDescription font) {
        this.owner = owner;
        this.color = color;
        this.shadowColor = shadowColor;
        this.obfuscated = obfuscated;
        this.bold = bold;
        this.strikethrough = strikethrough;
        this.underlined = underlined;
        this.italic = italic;
        this.clickEvent = clickEvent;
        this.hoverEvent = hoverEvent;
        this.font = font;
    }

    PartStyle(PartStyle partStyle, StyledTextPart owner) {
        this.owner = owner;
        this.color = partStyle.color;
        this.shadowColor = partStyle.shadowColor;
        this.obfuscated = partStyle.obfuscated;
        this.bold = partStyle.bold;
        this.strikethrough = partStyle.strikethrough;
        this.underlined = partStyle.underlined;
        this.italic = partStyle.italic;
        this.clickEvent = partStyle.clickEvent;
        this.hoverEvent = partStyle.hoverEvent;
        this.font = partStyle.font;
    }

    static PartStyle fromStyle(Style style, StyledTextPart owner, Style parentStyle) {
        Style inheritedStyle;

        if (parentStyle == null) {
            inheritedStyle = style;
        } else {
            // This changes properties that are null, as-in, inheriting from the previous style.
            inheritedStyle = style.applyTo(parentStyle);
        }

        return new PartStyle(
                owner,
                inheritedStyle.getColor() == null
                        ? CustomColor.NONE
                        : CustomColor.fromInt(inheritedStyle.getColor().getValue() | 0xFF000000),
                inheritedStyle.getShadowColor() == null
                        ? CustomColor.NONE
                        : CustomColor.fromARGBInt(inheritedStyle.getShadowColor()),
                inheritedStyle.isObfuscated(),
                inheritedStyle.isBold(),
                inheritedStyle.isStrikethrough(),
                inheritedStyle.isUnderlined(),
                inheritedStyle.isItalic(),
                inheritedStyle.getClickEvent(),
                inheritedStyle.getHoverEvent(),
                inheritedStyle.getFont());
    }

    public String asString(PartStyle previousStyle, StyleType type) {
        // Rules of converting a Style to a String:
        // Every style is prefixed with a §.
        // 0. Every style string is fully qualified, meaning that it contains all the formatting, and reset if needed.
        // 1. Style color is converted to a color segment.
        //    A color segment is the prefix and the chatFormatting char.
        //    If this is a custom color, a hex color code is used.
        //    Example: §#FF0000 or §1
        // 2. Formatting is converted the same way as in the Style class.
        // 3. Click events are wrapped in square brackets, and is represented as an id.
        //    The parent of this style's owner is responsible for keeping track of click events.
        //    Example: §[1] -> (1st click event)
        // 4. Hover events are wrapped in angle brackets, and is represented as an id.
        //    The parent of this style's owner is responsible for keeping track of hover events.
        //    Example: §<1> -> (1st hover event)
        // 5. Additional formatting support is expressed with §{...}. The currently only supported such
        //    formattings are for FontDecoration's and shadow color.
        //    FontDecoration's are represented as §{fr:X} for Resource, where X is a
        //    short code given to the font, if such is present, or the full identifier if not.
        //    §{fas:X:Y} for AltasSprite where X is the Atlas identifier and Y is the Sprite Identifier.
        //    §{fps:X:Y} for PlayerSprite where X is the profile UUID and Y is if the hat layer is included or not.
        //    §{sc:X} for shadow color, where X is the hex formatting of the colour used for the text shadow

        if (!type.includeBasicFormatting()) return "";

        StringBuilder styleString = new StringBuilder();

        boolean skipFormatting = false;

        // If the color is the same as the previous style, we can try to construct a difference.
        // If colors don't match, the inserted color will reset the formatting, thus we need to include all formatting.
        // If the current color is NONE, we NEED to try to construct a difference,
        // since there will be no color formatting resetting the formatting afterwards.
        if (previousStyle != null && (color == CustomColor.NONE || previousStyle.color.equals(color))) {
            String differenceString = this.tryConstructDifference(previousStyle, type);

            if (differenceString != null) {
                styleString.append(differenceString);
                skipFormatting = true;
            } else {
                styleString.append(ChatFormatting.RESET);
            }
        }

        if (!skipFormatting) {
            // 1. Color
            if (color != CustomColor.NONE) {
                ChatFormatting chatFormatting = INTEGER_TO_CHATFORMATTING_MAP.get(color.asInt());

                if (chatFormatting != null) {
                    styleString.append(chatFormatting);
                } else {
                    styleString.append(STYLE_PREFIX).append(color.toHexString());
                }
            }
            if (type.includeShadowColors() && shadowColor != CustomColor.NONE) {
                styleString
                        .append(STYLE_PREFIX)
                        .append("{sc:")
                        .append(shadowColor.toHexString())
                        .append("}");
            }

            // 2. Formatting
            if (obfuscated) {
                styleString.append(ChatFormatting.OBFUSCATED);
            }
            if (bold) {
                styleString.append(ChatFormatting.BOLD);
            }
            if (strikethrough) {
                styleString.append(ChatFormatting.STRIKETHROUGH);
            }
            if (underlined) {
                styleString.append(ChatFormatting.UNDERLINE);
            }
            if (italic) {
                styleString.append(ChatFormatting.ITALIC);
            }
            if (type.includeFonts()) {
                if (font != null) {
                    switch (font) {
                        case FontDescription.Resource resource
                        when resource.id() != null && !resource.id().toString().equals("minecraft:default") -> {
                            String fontCode = FontLookup.getFontCodeFromFont(resource);
                            styleString
                                    .append(STYLE_PREFIX)
                                    .append("{fr:")
                                    .append(fontCode)
                                    .append("}");
                        }
                        case FontDescription.AtlasSprite(Identifier atlasId, Identifier spriteId) ->
                            styleString
                                    .append(STYLE_PREFIX)
                                    .append("{fas:")
                                    .append(atlasId)
                                    .append(";")
                                    .append(spriteId)
                                    .append("}");
                        case FontDescription.PlayerSprite(ResolvableProfile profile, boolean hat) ->
                            styleString
                                    .append(STYLE_PREFIX)
                                    .append("{fps:")
                                    .append(profile.partialProfile().id())
                                    .append(";")
                                    .append(hat)
                                    .append("}");
                        default -> {}
                    }
                }
            }

            if (type.includeEvents()) {
                // 3. Click event
                if (clickEvent != null) {
                    styleString
                            .append(STYLE_PREFIX)
                            .append("[")
                            .append(owner.getParent().getClickEventIndex(clickEvent))
                            .append("]");
                }

                // 4. Hover event
                if (hoverEvent != null) {
                    styleString
                            .append(STYLE_PREFIX)
                            .append("<")
                            .append(owner.getParent().getHoverEventIndex(hoverEvent))
                            .append(">");
                }
            }
        }

        return styleString.toString();
    }

    public Style getStyle() {
        // Optimization: Use raw Style constructor, instead of the builder.
        // Mask the color int to be 0xRRGGBB instead of 0xAARRGGBB (as TextColor doesn't expect alpha).
        TextColor textColor = color == CustomColor.NONE ? null : TextColor.fromRgb(color.asInt() & 0x00FFFFFF);
        Integer shadowColorInt = shadowColor == CustomColor.NONE ? null : shadowColor.asInt();
        return new Style(
                textColor,
                shadowColorInt,
                bold,
                italic,
                underlined,
                strikethrough,
                obfuscated,
                clickEvent,
                hoverEvent,
                null,
                font);
    }

    public PartStyle withColor(ChatFormatting color) {
        TextColor textColor = TextColor.fromLegacyFormat(color);
        if (textColor == null) {
            throw new IllegalArgumentException("ChatFormatting " + color + " is not a color!");
        }

        return withColor(textColor);
    }

    public PartStyle withColor(TextColor color) {
        CustomColor newColor = CustomColor.fromInt(color.getValue() | 0xFF000000);

        return new PartStyle(
                owner,
                newColor,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withColor(CustomColor color) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public boolean isBold() {
        return bold;
    }

    public boolean isObfuscated() {
        return obfuscated;
    }

    public boolean isStrikethrough() {
        return strikethrough;
    }

    public boolean isUnderlined() {
        return underlined;
    }

    public boolean isItalic() {
        return italic;
    }

    public ClickEvent getClickEvent() {
        return clickEvent;
    }

    public HoverEvent getHoverEvent() {
        return hoverEvent;
    }

    public CustomColor getColor() {
        return color;
    }

    public CustomColor getShadowColor() {
        return shadowColor;
    }

    public FontDescription getFont() {
        return font;
    }

    public PartStyle withShadowColor(CustomColor shadowColor) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withBold(boolean bold) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withObfuscated(boolean obfuscated) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withStrikethrough(boolean strikethrough) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withUnderlined(boolean underlined) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withItalic(boolean italic) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withClickEvent(ClickEvent clickEvent) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withHoverEvent(HoverEvent hoverEvent) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    public PartStyle withFont(FontDescription font) {
        return new PartStyle(
                owner,
                color,
                shadowColor,
                obfuscated,
                bold,
                strikethrough,
                underlined,
                italic,
                clickEvent,
                hoverEvent,
                font);
    }

    private String tryConstructDifference(PartStyle oldStyle, StyleType type) {
        StringBuilder add = new StringBuilder();

        int oldColorInt = oldStyle.color.asInt();
        int newColorInt = this.color.asInt();

        if (oldColorInt == -1) {
            if (newColorInt != -1) {
                Arrays.stream(ChatFormatting.values())
                        .filter(c -> {
                            TextColor tc = TextColor.fromLegacyFormat(c);
                            return tc != null && newColorInt == (tc.getValue() | 0xFF000000);
                        })
                        .findFirst()
                        .ifPresent(add::append);
            }
        } else if (oldColorInt != newColorInt) {
            return null;
        }

        if (type.includeShadowColors()) {
            int oldShadowColorInt = oldStyle.shadowColor.asInt();
            int newShadowColorInt = this.shadowColor.asInt();

            if (oldShadowColorInt == -1) {
                if (newColorInt != -1) {
                    Arrays.stream(ChatFormatting.values())
                            .filter(c -> {
                                TextColor tc = TextColor.fromLegacyFormat(c);
                                return tc != null && newShadowColorInt == (tc.getValue());
                            })
                            .findFirst()
                            .ifPresent(add::append);
                }
            } else if (oldShadowColorInt != newShadowColorInt) {
                return null;
            }
        }

        if (oldStyle.obfuscated && !this.obfuscated) return null;
        if (!oldStyle.obfuscated && this.obfuscated) add.append(ChatFormatting.OBFUSCATED);

        if (oldStyle.bold && !this.bold) return null;
        if (!oldStyle.bold && this.bold) add.append(ChatFormatting.BOLD);

        if (oldStyle.strikethrough && !this.strikethrough) return null;
        if (!oldStyle.strikethrough && this.strikethrough) add.append(ChatFormatting.STRIKETHROUGH);

        if (oldStyle.underlined && !this.underlined) return null;
        if (!oldStyle.underlined && this.underlined) add.append(ChatFormatting.UNDERLINE);

        if (oldStyle.italic && !this.italic) return null;
        if (!oldStyle.italic && this.italic) add.append(ChatFormatting.ITALIC);

        if (type.includeFonts() && !Objects.equals(oldStyle.font, this.font)) {
            if (oldStyle.font != null && this.font == null) return null;
            if (this.font != null) {
                switch (this.font) {
                    case FontDescription.Resource resource -> {
                        String fontCode = FontLookup.getFontCodeFromFont(resource);
                        add.append(STYLE_PREFIX).append("{fr:").append(fontCode).append("}");
                    }
                    case FontDescription.AtlasSprite(Identifier atlasId, Identifier spriteId) ->
                        add.append(STYLE_PREFIX)
                                .append("{fas:")
                                .append(atlasId)
                                .append(";")
                                .append(spriteId)
                                .append("}");
                    case FontDescription.PlayerSprite(ResolvableProfile profile, boolean hat) ->
                        add.append(STYLE_PREFIX)
                                .append("{fps:")
                                .append(profile.partialProfile().id())
                                .append(";")
                                .append(hat)
                                .append("}");
                    default -> {}
                }
            }
        }

        if (type.includeEvents()) {
            // If there is a click event in the old style, but not in the new one, we can't construct a difference.
            // Otherwise, if the old style and the new style has different events, add the new event.
            // This can happen in two cases:
            // - The old style has an event, but the new one has one as well.
            // - The old style doesn't have an event, but the new does.

            if (oldStyle.clickEvent != null && this.clickEvent == null) return null;
            if (oldStyle.clickEvent != this.clickEvent) {
                add.append(STYLE_PREFIX)
                        .append("[")
                        .append(owner.getParent().getClickEventIndex(clickEvent))
                        .append("]");
            }

            if (oldStyle.hoverEvent != null && this.hoverEvent == null) return null;
            if (oldStyle.hoverEvent != this.hoverEvent) {
                add.append(STYLE_PREFIX)
                        .append("<")
                        .append(owner.getParent().getHoverEventIndex(hoverEvent))
                        .append(">");
            }
        }

        return add.toString();
    }

    @Override
    public String toString() {
        return "PartStyle{" + "color="
                + color + ", obfuscated="
                + obfuscated + ", bold="
                + bold + ", strikethrough="
                + strikethrough + ", underlined="
                + underlined + ", italic="
                + italic + ", clickEvent="
                + clickEvent + ", hoverEvent="
                + hoverEvent + ", font="
                + font + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PartStyle partStyle = (PartStyle) o;
        return obfuscated == partStyle.obfuscated
                && bold == partStyle.bold
                && strikethrough == partStyle.strikethrough
                && underlined == partStyle.underlined
                && italic == partStyle.italic
                && Objects.equals(color, partStyle.color)
                && Objects.equals(clickEvent, partStyle.clickEvent)
                && Objects.equals(hoverEvent, partStyle.hoverEvent)
                && Objects.equals(font, partStyle.font);
    }

    @Override
    public int hashCode() {
        return Objects.hash(color, obfuscated, bold, strikethrough, underlined, italic, clickEvent, hoverEvent, font);
    }
}
