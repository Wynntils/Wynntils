/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.tooltip.components;

import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.fonts.CommonFonts;
import com.wynntils.handlers.tooltip.TooltipBuilder;
import com.wynntils.handlers.tooltip.type.TooltipAlignment;
import com.wynntils.handlers.tooltip.type.TooltipElement;
import com.wynntils.handlers.tooltip.type.TooltipGrid;
import com.wynntils.handlers.tooltip.type.TooltipLine;
import com.wynntils.models.elements.type.Element;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.gear.type.GearTier;
import com.wynntils.models.stats.type.DamageType;
import com.wynntils.utils.StringUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class HeaderStatsLineBuilder {
    private static final int DEFENCE_GRID_COLUMNS = 3;
    private static final int DEFENCE_CELL_WIDTH = 40;
    private static final int DAMAGE_GRID_COLUMNS = 3;

    public static TooltipElement buildDpsLine(int dps, GearTier tier) {
        return buildhighlightStatLine(String.format("%,d", dps), "DPS", tier);
    }

    public static TooltipElement buildDpsLine(double lowRollDps, double highRollDps, GearTier tier) {
        Component value = Component.literal(
                String.format("%,d", Math.round(lowRollDps)) + " to " + String.format("%,d", Math.round(highRollDps)));
        return buildhighlightStatLine(value, "DPS", TooltipBuilder.getDividerColor(tier));
    }

    public static TooltipElement buildHealthLine(int health, GearTier tier) {
        return buildhighlightStatLine(StringUtils.toSignedCommaString(health), "Health", tier);
    }

    public static TooltipElement buildHealthLine(RangedValue healthRange, GearTier tier) {
        return buildhighlightStatLine(
                StringUtils.toSignedCommaString(healthRange.low()) + " to "
                        + StringUtils.toSignedCommaString(healthRange.high()),
                "Health",
                tier);
    }

    public static TooltipLine buildHealingLine(RangedValue healing, int durationSeconds) {
        String value = StringUtils.toSignedCommaString((double) healing.low() / durationSeconds, 2);
        if (!healing.isFixed()) {
            value += " to " + StringUtils.toSignedCommaString((double) healing.high() / durationSeconds, 2);
        }

        return TooltipLine.leftRight(
                Component.literal("Health").withStyle(CommonStyles.WHITE_LANGUAGE_WYNNCRAFT),
                Component.literal(value + "/s")
                        .withStyle(Style.EMPTY
                                .withFont(CommonFonts.WYNNTILS_LANGUAGE_WYNNCRAFT_FONT)
                                .withColor(CommonColors.WYNNCRAFT_GREEN.asInt())));
    }

    public static TooltipElement buildhighlightStatLine(String value, String label, GearTier tier) {
        return buildhighlightStatLine(value, label, TooltipBuilder.getDividerColor(tier));
    }

    public static TooltipElement buildhighlightStatLine(String value, String label, CustomColor highlightColor) {
        return buildhighlightStatLine(Component.literal(value), label, highlightColor);
    }

    private static TooltipElement buildhighlightStatLine(Component value, String label, CustomColor highlightColor) {
        return TooltipLine.left(Component.empty()
                .append(Component.empty()
                        .withStyle(
                                Style.EMPTY.withFont(CommonFonts.OFFSET_QUAD_12).withColor(highlightColor.asInt()))
                        .append(value))
                .append(Component.literal(" " + label).withStyle(CommonStyles.WHITE_LANGUAGE_WYNNCRAFT)));
    }

    public static TooltipElement buildAttackSpeedLine(GearAttackSpeed attackSpeed) {
        Component attackSpeedLine = Component.empty()
                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)
                .append(Component.literal("\uE007")
                        .withStyle(Style.EMPTY
                                .withFont(CommonFonts.TOOLTIP_ATTRIBUTE_SPRITE_FONT)
                                .withoutShadow()))
                .append(Component.literal(" " + attackSpeed.getName()).withStyle(ChatFormatting.GRAY))
                .append(Component.literal(" (" + attackSpeed.getHitsPerSecond() + " hits/s)")
                        .withStyle(ChatFormatting.DARK_GRAY));

        return TooltipLine.left(attackSpeedLine);
    }

    public static List<TooltipElement> buildDefenceLines(List<Pair<Element, Integer>> defences) {
        if (defences.isEmpty()) return List.of();

        return List.of(
                TooltipLine.left(
                        Component.literal("Elemental Defences").withStyle(CommonStyles.GRAY_LANGUAGE_WYNNCRAFT)),
                buildDefenceGrid(defences));
    }

    public static TooltipGrid buildDamageGrid(List<Pair<DamageType, RangedValue>> damages) {
        return buildFormattedDamageGrid(damages.stream()
                .map(damage -> Pair.<DamageType, Component>of(
                        damage.a(), Component.literal(damage.b().asString())))
                .toList());
    }

    public static TooltipGrid buildDamageRangesGrid(List<Pair<DamageType, List<RangedValue>>> damages) {
        return buildFormattedDamageGrid(damages.stream()
                .map(damage -> Pair.of(damage.a(), formatDamageRanges(damage.b())))
                .toList());
    }

    private static Component formatDamageRanges(List<RangedValue> ranges) {
        MutableComponent value = Component.empty();
        for (int i = 0; i < ranges.size(); i++) {
            if (i > 0) {
                value.append(Component.literal(" to "));
            }

            value.append(ranges.get(i).asString());
        }
        return value;
    }

    private static TooltipGrid buildFormattedDamageGrid(List<Pair<DamageType, Component>> damages) {
        TooltipGrid.Builder grid = TooltipGrid.builder(DAMAGE_GRID_COLUMNS)
                .spacing(Component.literal(" ").withStyle(CommonStyles.LANGUAGE_WYNNCRAFT));

        for (Pair<DamageType, Component> damage : damages) {
            Component cell = Component.empty()
                    .append(Component.literal(paddedAttributeSprite(damage.a().getTooltipSprite()))
                            .withStyle(Style.EMPTY
                                    .withFont(CommonFonts.TOOLTIP_ATTRIBUTE_SPRITE_FONT)
                                    .withoutShadow()))
                    .append(Component.literal(" ")
                            .withStyle(Style.EMPTY
                                    .withFont(CommonFonts.WYNNTILS_LANGUAGE_WYNNCRAFT_FONT)
                                    .withColor(ChatFormatting.GRAY))
                            .append(damage.b()));

            grid.add(cell, TooltipAlignment.LEFT);
        }

        return grid.build();
    }

    public static TooltipGrid buildDefenceGrid(List<Pair<Element, Integer>> defences) {
        TooltipGrid.Builder grid = TooltipGrid.builder(DEFENCE_GRID_COLUMNS);
        int cellWidth = DEFENCE_CELL_WIDTH;
        int column = 0;

        for (Pair<Element, Integer> defence : defences) {
            Component cell = Component.empty()
                    .append(Component.empty()
                            .withStyle(
                                    Style.EMPTY.withColor(ChatFormatting.WHITE).withoutShadow())
                            .append(Component.literal(
                                            paddedAttributeSprite(defence.a().getTooltipSprite()))
                                    .withStyle(Style.EMPTY.withFont(CommonFonts.TOOLTIP_ATTRIBUTE_SPRITE_FONT)))
                            .append(Component.literal(" ").withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)))
                    .append(Component.literal(StringUtils.toSignedCommaString(defence.b()))
                            .withStyle(Style.EMPTY
                                    .withFont(CommonFonts.WYNNTILS_LANGUAGE_WYNNCRAFT_FONT)
                                    .withColor(ChatFormatting.GRAY)));

            if (column++ % DEFENCE_GRID_COLUMNS != 0) {
                cell = Component.literal(" ")
                        .withStyle(CommonStyles.WHITE_LANGUAGE_WYNNCRAFT)
                        .append(cell);
            }
            cellWidth = Math.max(cellWidth, McUtils.mc().font.width(cell));
            grid.add(cell, TooltipAlignment.LEFT);
        }

        return grid.cellWidth(cellWidth).build();
    }

    private static String paddedAttributeSprite(String sprite) {
        return switch (sprite) {
            case "\uE000" -> "\uDAFF\uDFFF\uE000\uDAFF\uDFFF";
            case "\uE001", "\uE004" -> sprite + "\uDAFF\uDFFF";
            default -> sprite;
        };
    }
}
