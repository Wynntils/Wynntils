/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.utils.render;

import com.wynntils.core.text.StyledText;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.ComponentUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import com.wynntils.utils.type.IterationDecision;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

public final class TextRenderer {
    private static final CustomColor SHADOW_COLOR = CommonColors.BLACK;
    private static final double HALF_PI = 1.5707963267948966;
    private static final double TWO_PI = 6.283185307179586;
    private static final int NEWLINE_OFFSET = 10;

    public static void text(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x,
            float y,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow shadow,
            float textScale) {
        float renderX;
        float renderY;

        if (text == null) return;

        renderX = switch (horizontalAlignment) {
            case LEFT -> x;
            case CENTER -> x - (McUtils.mc().font.width(text.getComponent()) / 2f * textScale);
            case RIGHT -> x - McUtils.mc().font.width(text.getComponent()) * textScale;
        };

        renderY = switch (verticalAlignment) {
            case TOP -> y;
            case MIDDLE -> y - (McUtils.mc().font.lineHeight / 2f * textScale);
            case BOTTOM -> y - McUtils.mc().font.lineHeight * textScale;
        };

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(renderX, renderY);
        guiGraphics.pose().scale(textScale, textScale);

        switch (shadow) {
            case NONE -> guiGraphics.text(McUtils.mc().font, text.getComponent(), 0, 0, customColor.asInt(), false);
            case NORMAL -> guiGraphics.text(McUtils.mc().font, text.getComponent(), 0, 0, customColor.asInt(), true);
            case OUTLINE -> {
                int shadowColor = SHADOW_COLOR.withAlpha(customColor.a()).asInt();
                Component strippedComponent = text.iterate((part, changes) -> {
                            changes.remove(part);
                            changes.add(part.withStyle(partStyle -> partStyle.withColor(ChatFormatting.BLACK)));
                            return IterationDecision.CONTINUE;
                        })
                        .getComponent();

                guiGraphics.text(McUtils.mc().font, strippedComponent, -1, 0, shadowColor, false);
                guiGraphics.text(McUtils.mc().font, strippedComponent, 1, 0, shadowColor, false);
                guiGraphics.text(McUtils.mc().font, strippedComponent, 0, -1, shadowColor, false);
                guiGraphics.text(McUtils.mc().font, strippedComponent, 0, 1, shadowColor, false);
                guiGraphics.text(McUtils.mc().font, text.getComponent(), 0, 0, customColor.asInt(), false);
            }
        }

        guiGraphics.pose().popMatrix();
    }

    public static void text(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x,
            float y,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow shadow) {
        text(guiGraphics, text, x, y, customColor, horizontalAlignment, verticalAlignment, shadow, 1f);
    }

    public static void alignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            List<StyledText> adjustedLines,
            float x1,
            float x2,
            float y1,
            float y2,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow,
            float textScale) {
        int lineHeight = McUtils.mc().font.lineHeight;
        float calculatedTextHeight = (adjustedLines.size() - 1) * lineHeight * textScale;
        float renderX = switch (horizontalAlignment) {
            case LEFT -> x1;
            case CENTER -> (x1 + x2) / 2f;
            case RIGHT -> x2;
        };

        float renderY = switch (verticalAlignment) {
            case TOP -> y1;
            case MIDDLE -> (y1 + y2) / 2f - calculatedTextHeight / 2f;
            case BOTTOM -> y2 - calculatedTextHeight;
        };

        float lineOffset = 0;
        for (StyledText text : adjustedLines) {
            text(
                    guiGraphics,
                    text,
                    renderX,
                    renderY + lineOffset,
                    customColor,
                    horizontalAlignment,
                    verticalAlignment,
                    textShadow,
                    textScale);
            lineOffset += lineHeight * textScale;
        }
    }

    public static void alignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText[] lines,
            float x1,
            float x2,
            float y1,
            float y2,
            float maxWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow,
            float textScale) {
        List<StyledText> adjustedLines = new ArrayList<>();
        for (StyledText line : lines) {
            if (maxWidth == 0 || McUtils.mc().font.width(line.getComponent()) < maxWidth / textScale) {
                adjustedLines.add(line);
            } else {
                List<FormattedText> parts = McUtils.mc()
                        .font
                        .getSplitter()
                        .splitLines(line.getComponent(), (int) (maxWidth / textScale), Style.EMPTY);
                StyledText lastPart = StyledText.EMPTY;
                for (FormattedText part : parts) {
                    Style lastStyle = ComponentUtils.getLastPartCodes(lastPart);
                    StyledText text = StyledText.fromComponent(
                                    Component.literal("").withStyle(lastStyle))
                            .append(StyledText.fromComponent(ComponentUtils.formattedTextToComponent(part)));
                    lastPart = text;
                    adjustedLines.add(text);
                }
            }
        }

        alignedTextInBox(
                guiGraphics,
                adjustedLines,
                x1,
                x2,
                y1,
                y2,
                customColor,
                horizontalAlignment,
                verticalAlignment,
                textShadow,
                textScale);
    }

    public static void alignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x1,
            float x2,
            float y1,
            float y2,
            float maxWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow,
            float textScale) {
        alignedTextInBox(
                guiGraphics,
                new StyledText[] {text},
                x1,
                x2,
                y1,
                y2,
                maxWidth,
                customColor,
                horizontalAlignment,
                verticalAlignment,
                textShadow,
                textScale);
    }

    public static void alignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x1,
            float x2,
            float y1,
            float y2,
            float maxWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow) {
        alignedTextInBox(
                guiGraphics,
                new StyledText[] {text},
                x1,
                x2,
                y1,
                y2,
                maxWidth,
                customColor,
                horizontalAlignment,
                verticalAlignment,
                textShadow,
                1f);
    }

    public static void alignedHighlightedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x1,
            float x2,
            float y1,
            float y2,
            float maxWidth,
            CustomColor textColor,
            CustomColor backgroundColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment) {
        float renderX = switch (horizontalAlignment) {
            case LEFT -> x1;
            case CENTER -> (x1 + x2) / 2f;
            case RIGHT -> x2;
        };

        float renderY = switch (verticalAlignment) {
            case TOP -> y1;
            case MIDDLE -> (y1 + y2) / 2f;
            case BOTTOM -> y2;
        };

        float cursorRenderY = switch (verticalAlignment) {
            case TOP -> renderY - 2;
            case MIDDLE -> renderY - (McUtils.mc().font.lineHeight / 2f) - 2;
            case BOTTOM -> renderY - McUtils.mc().font.lineHeight + 2;
        };

        RenderUtils.rect(
                guiGraphics,
                backgroundColor,
                renderX,
                cursorRenderY,
                McUtils.mc().font.width(text.getComponent()),
                McUtils.mc().font.lineHeight + 2);

        alignedTextInBox(
                guiGraphics,
                new StyledText[] {text},
                x1,
                x2,
                y1,
                y2,
                maxWidth,
                textColor,
                horizontalAlignment,
                verticalAlignment,
                TextShadow.NONE,
                1f);
    }

    public static void alignedHighlightedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText[] lines,
            float x1,
            float x2,
            float y1,
            float y2,
            float maxWidth,
            float borderWidth,
            CustomColor textColor,
            CustomColor backgroundColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow,
            float textScale) {
        List<StyledText> adjustedLines = new ArrayList<>();
        for (StyledText line : lines) {
            if (maxWidth == 0 || McUtils.mc().font.width(line.getComponent()) < maxWidth / textScale) {
                adjustedLines.add(line);
            } else {
                List<FormattedText> parts = McUtils.mc()
                        .font
                        .getSplitter()
                        .splitLines(line.getComponent(), (int) (maxWidth / textScale), Style.EMPTY);
                StyledText lastPart = StyledText.EMPTY;
                for (FormattedText part : parts) {
                    Style lastStyle = ComponentUtils.getLastPartCodes(lastPart);
                    StyledText text = StyledText.fromComponent(
                                    Component.literal("").withStyle(lastStyle))
                            .append(StyledText.fromComponent(ComponentUtils.formattedTextToComponent(part)));
                    lastPart = text;
                    adjustedLines.add(text);
                }
            }
        }

        if (backgroundColor.a() != 0) {
            int lineHeight = McUtils.mc().font.lineHeight;
            float calculatedTextHeight = (adjustedLines.size()) * lineHeight * textScale;
            float calculatedTextWidth = adjustedLines.stream()
                            .filter(line -> !line.getComponent().getString().isBlank())
                            .map(line -> (float) McUtils.mc().font.width(line.getComponent()))
                            .reduce(0f, Math::max)
                    * textScale;

            if (calculatedTextWidth != 0) {
                float renderX = switch (horizontalAlignment) {
                    case LEFT -> x1;
                    case CENTER -> ((x1 + x2) / 2f) - (calculatedTextWidth / 2F);
                    case RIGHT -> x2 - calculatedTextWidth;
                };

                float renderY = switch (verticalAlignment) {
                    case TOP -> y1;
                    case MIDDLE -> (y1 + y2) / 2f - calculatedTextHeight / 2f;
                    case BOTTOM -> y2 - calculatedTextHeight;
                };

                float totalBorderWidth = (borderWidth * 2);

                RenderUtils.rect(
                        guiGraphics,
                        backgroundColor,
                        renderX - (borderWidth),
                        renderY - (borderWidth),
                        calculatedTextWidth - (1 * textScale) + totalBorderWidth,
                        calculatedTextHeight - (2 * textScale) + totalBorderWidth);
            }
        }

        alignedTextInBox(
                guiGraphics,
                adjustedLines,
                x1,
                x2,
                y1,
                y2,
                textColor,
                horizontalAlignment,
                verticalAlignment,
                textShadow,
                textScale);
    }

    public static void alignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x1,
            float x2,
            float y,
            float maxWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            TextShadow textShadow) {
        alignedTextInBox(
                guiGraphics,
                new StyledText[] {text},
                x1,
                x2,
                y,
                y,
                maxWidth,
                customColor,
                horizontalAlignment,
                VerticalAlignment.TOP,
                textShadow,
                1f);
    }

    public static void alignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x,
            float y1,
            float y2,
            float maxWidth,
            CustomColor customColor,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow) {
        alignedTextInBox(
                guiGraphics,
                new StyledText[] {text},
                x,
                x,
                y1,
                y2,
                maxWidth,
                customColor,
                HorizontalAlignment.LEFT,
                verticalAlignment,
                textShadow,
                1f);
    }

    public static void alignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x,
            float y1,
            float y2,
            float maxWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow) {
        alignedTextInBox(
                guiGraphics,
                new StyledText[] {text},
                x,
                x,
                y1,
                y2,
                maxWidth,
                customColor,
                horizontalAlignment,
                verticalAlignment,
                textShadow,
                1f);
    }

    public static void text(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x,
            float y,
            float maxWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow shadow,
            float textScale) {
        if (text == null) return;

        if (maxWidth == 0 || McUtils.mc().font.width(text.getComponent()) * textScale < maxWidth) {
            text(guiGraphics, text, x, y, customColor, horizontalAlignment, verticalAlignment, shadow, textScale);
            return;
        }

        List<FormattedText> parts = McUtils.mc()
                .font
                .getSplitter()
                .splitLines(text.getComponent(), (int) (maxWidth / textScale), Style.EMPTY);

        StyledText lastPart = StyledText.EMPTY;
        for (int i = 0; i < parts.size(); i++) {
            // copy the format codes to this part as well
            Style lastStyle = ComponentUtils.getLastPartCodes(lastPart);

            StyledText part = StyledText.fromComponent(Component.literal("").withStyle(lastStyle))
                    .append(StyledText.fromComponent(ComponentUtils.formattedTextToComponent(parts.get(i))));
            lastPart = part;

            text(
                    guiGraphics,
                    part,
                    x,
                    y + (i * McUtils.mc().font.lineHeight * textScale),
                    customColor,
                    horizontalAlignment,
                    verticalAlignment,
                    shadow,
                    textScale);
        }
    }

    public static void text(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x,
            float y,
            float maxWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow shadow) {
        text(guiGraphics, text, x, y, maxWidth, customColor, horizontalAlignment, verticalAlignment, shadow, 1f);
    }

    public static void scrollingText(
            GuiGraphicsExtractor guiGraphics,
            StyledText styledText,
            float x,
            float y,
            float renderWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow shadow,
            float textScale) {
        int textLength = (int) ((McUtils.mc().font.width(styledText.getComponent()) + 1) * textScale);

        if (textLength > renderWidth) {
            float maxScrollOffset = switch (horizontalAlignment) {
                case CENTER -> -(textLength / 2f) + (renderWidth / 2);
                case RIGHT -> 0.0f;
                default -> textLength - renderWidth;
            };

            double currentTimeInSeconds = (double) Util.getMillis() / 1000.0;
            double scrollFactor = Math.max((double) maxScrollOffset * 0.5, 3.0);
            double scrollPosition =
                    Math.sin(HALF_PI * Math.cos(TWO_PI * currentTimeInSeconds / scrollFactor)) / 2.0 + 0.5;

            float startOffset = switch (horizontalAlignment) {
                case CENTER -> (textLength / 2f) - (renderWidth / 2);
                case RIGHT -> renderWidth - textLength;
                default -> 0.0f;
            };

            double scrollOffset = Mth.lerp(scrollPosition, startOffset, maxScrollOffset);

            float scissorX = switch (horizontalAlignment) {
                case LEFT -> x;
                case CENTER -> x - (renderWidth / 2);
                case RIGHT -> x - renderWidth;
            };

            float scissorY = switch (verticalAlignment) {
                case TOP -> y;
                case MIDDLE -> y - (McUtils.mc().font.lineHeight / 2f) - 1;
                case BOTTOM -> y - McUtils.mc().font.lineHeight - 1;
            };

            RenderUtils.enableScissor(guiGraphics, (int) scissorX, (int) scissorY, (int) renderWidth, (int)
                    ((McUtils.mc().font.lineHeight + 1)
                            * textScale)); // + 1 to account for letters that sit lower, eg y
            text(
                    guiGraphics,
                    styledText,
                    x - (int) scrollOffset,
                    y,
                    customColor,
                    horizontalAlignment,
                    verticalAlignment,
                    shadow,
                    textScale);
            RenderUtils.disableScissor(guiGraphics);
        } else {
            text(guiGraphics, styledText, x, y, customColor, horizontalAlignment, verticalAlignment, shadow, textScale);
        }
    }

    public static void scrollingText(
            GuiGraphicsExtractor guiGraphics,
            StyledText styledText,
            float x,
            float y,
            float renderWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow shadow) {
        scrollingText(
                guiGraphics,
                styledText,
                x,
                y,
                renderWidth,
                customColor,
                horizontalAlignment,
                verticalAlignment,
                shadow,
                1);
    }

    public static void scrollingAlignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x1,
            float x2,
            float y1,
            float y2,
            float renderWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow,
            float textScale) {
        float renderX = switch (horizontalAlignment) {
            case LEFT -> x1;
            case CENTER -> (x1 + x2) / 2f;
            case RIGHT -> x2;
        };

        float renderY = switch (verticalAlignment) {
            case TOP -> y1;
            case MIDDLE -> (y1 + y2) / 2f;
            case BOTTOM -> y2;
        };

        scrollingText(
                guiGraphics,
                text,
                renderX,
                renderY,
                renderWidth,
                customColor,
                horizontalAlignment,
                verticalAlignment,
                textShadow,
                textScale);
    }

    public static void scrollingAlignedTextInBox(
            GuiGraphicsExtractor guiGraphics,
            StyledText text,
            float x1,
            float x2,
            float y1,
            float y2,
            float renderWidth,
            CustomColor customColor,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            TextShadow textShadow) {
        scrollingAlignedTextInBox(
                guiGraphics,
                text,
                x1,
                x2,
                y1,
                y2,
                renderWidth,
                customColor,
                horizontalAlignment,
                verticalAlignment,
                textShadow,
                1f);
    }

    public static void text(GuiGraphicsExtractor guiGraphics, float x, float y, TextRenderTask line) {
        text(
                guiGraphics,
                line.getText(),
                x,
                y,
                line.getSetting().maxWidth(),
                line.getSetting().customColor(),
                line.getSetting().horizontalAlignment(),
                line.getSetting().verticalAlignment(),
                line.getSetting().shadow());
    }

    private static void textLines(
            GuiGraphicsExtractor guiGraphics, float x, float y, List<TextRenderTask> lines, float textScale) {
        float currentY = y;
        for (TextRenderTask line : lines) {
            text(guiGraphics, x, currentY, line, textScale);
            currentY += calculateTextHeight(line, textScale);
        }
    }

    private static void text(GuiGraphicsExtractor guiGraphics, float x, float y, TextRenderTask line, float textScale) {
        text(
                guiGraphics,
                line.getText(),
                x,
                y,
                line.getSetting().maxWidth(),
                line.getSetting().customColor(),
                line.getSetting().horizontalAlignment(),
                line.getSetting().verticalAlignment(),
                line.getSetting().shadow(),
                textScale);
    }

    public static void textLines(GuiGraphicsExtractor guiGraphics, float x, float y, List<TextRenderTask> lines) {
        textLines(guiGraphics, x, y, lines, 1f);
    }

    public static void alignedTextLines(
            GuiGraphicsExtractor guiGraphics,
            float x,
            float y,
            List<TextRenderTask> toRender,
            float width,
            float height,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment) {
        float renderX = switch (horizontalAlignment) {
            case LEFT -> x;
            case CENTER -> x + width / 2;
            case RIGHT -> x + width;
        };

        float renderY = switch (verticalAlignment) {
            case TOP -> y;
            case MIDDLE -> y + (height - calculateTextHeight(toRender)) / 2;
            case BOTTOM -> y + (height - calculateTextHeight(toRender));
        };

        textLines(guiGraphics, renderX, renderY, toRender);
    }

    public static void alignedTextLines(
            GuiGraphicsExtractor guiGraphics,
            float x,
            float y,
            List<TextRenderTask> toRender,
            float width,
            float height,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment,
            float textScale) {
        float renderX = switch (horizontalAlignment) {
            case LEFT -> x;
            case CENTER -> x + width / 2;
            case RIGHT -> x + width;
        };

        float renderY = switch (verticalAlignment) {
            case TOP -> y;
            case MIDDLE -> y + (height - calculateTextTasksHeight(toRender, textScale)) / 2;
            case BOTTOM -> y + (height - calculateTextTasksHeight(toRender, textScale));
        };

        textLines(guiGraphics, renderX, renderY, toRender, textScale);
    }

    public static void alignedText(
            GuiGraphicsExtractor guiGraphics,
            float renderX,
            float renderY,
            TextRenderTask toRender,
            float width,
            float height,
            HorizontalAlignment horizontalAlignment,
            VerticalAlignment verticalAlignment) {
        alignedTextLines(
                guiGraphics,
                renderX,
                renderY,
                List.of(toRender),
                width,
                height,
                horizontalAlignment,
                verticalAlignment);
    }

    public static float calculateTextHeight(List<TextRenderTask> toRender) {
        if (toRender.isEmpty()) return 0f;

        float height = 0;
        int totalLineCount = 0;

        for (TextRenderTask textRenderTask : toRender) {
            if (textRenderTask.getSetting().maxWidth() == 0) {
                height += McUtils.mc().font.lineHeight;
            } else {
                height += calculateTextHeight(
                        textRenderTask.getText(), textRenderTask.getSetting().maxWidth());
            }
            totalLineCount++;
        }

        // Add additional height for different render tasks, but not for same render task split into multiple lines
        height += (totalLineCount - 1) * (NEWLINE_OFFSET - McUtils.mc().font.lineHeight);

        return height;
    }

    private static float calculateTextTasksHeight(List<TextRenderTask> toRender, float textScale) {
        if (toRender.isEmpty()) return 0f;

        float height = 0;

        for (TextRenderTask textRenderTask : toRender) {
            height += calculateTextHeight(textRenderTask, textScale);
        }

        height += (toRender.size() - 1) * (NEWLINE_OFFSET - McUtils.mc().font.lineHeight) * textScale;

        return height;
    }

    private static float calculateTextHeight(TextRenderTask textRenderTask, float textScale) {
        if (textRenderTask.getSetting().maxWidth() == 0) {
            return McUtils.mc().font.lineHeight * textScale;
        }

        return calculateTextHeight(
                        textRenderTask.getText(), textRenderTask.getSetting().maxWidth() / textScale)
                * textScale;
    }

    public static float calculateTextHeight(List<StyledText> lines, float maxWidth) {
        return (float) lines.stream()
                .mapToDouble(line -> calculateTextHeight(line, maxWidth))
                .sum();
    }

    public static float calculateTextHeight(String line, float maxWidth) {
        return calculateTextHeight(StyledText.fromString(line), maxWidth);
    }

    public static float calculateTextHeight(StyledText line, float maxWidth) {
        // If we ask Mojang code the line height of an empty line we get 0 back so replace with space
        return McUtils.mc()
                .font
                .wordWrapHeight(
                        line.isEmpty() ? Component.literal(" ") : line.getComponent(),
                        maxWidth == 0 ? Integer.MAX_VALUE : (int) maxWidth);
    }
}
