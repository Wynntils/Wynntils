/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.tooltip.builders;

import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Models;
import com.wynntils.core.text.fonts.CommonFonts;
import com.wynntils.handlers.tooltip.TooltipBuilder;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.handlers.tooltip.type.TooltipElement;
import com.wynntils.handlers.tooltip.type.TooltipLine;
import com.wynntils.handlers.tooltip.type.TooltipWrappedText;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.elements.type.PowderTierInfo;
import com.wynntils.utils.MathUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

public final class PowderTooltipBuilder extends TooltipBuilder {
    private final PowderTierInfo powderTierInfo;
    private final Powder element;
    private final int tier;

    private PowderTooltipBuilder(PowderTierInfo powderTierInfo, ItemSourceType sourceType, String source) {
        super(sourceType, source);

        this.powderTierInfo = powderTierInfo;
        this.element = powderTierInfo.element();
        this.tier = powderTierInfo.tier();
    }

    public static PowderTooltipBuilder buildNewItem(
            PowderTierInfo powderTierInfo, ItemSourceType sourceType, String source) {
        return new PowderTooltipBuilder(powderTierInfo, sourceType, source);
    }

    @Override
    protected void buildTooltip() {
        List<TooltipElement> lines = new ArrayList<>();

        Component name = Component.empty()
                .withColor(element.getLightColor())
                .append(Component.literal(String.valueOf(element.getSymbol()))
                        .withStyle(Style.EMPTY.withFont(CommonFonts.COMMON_FONT)))
                .append(Component.literal(" " + element.getName() + " Powder " + MathUtils.toRoman(tier)));
        lines.add(TooltipWrappedText.left(name, 200));

        Component activeTier = Component.literal("■".repeat(Math.max(0, tier))).withColor(element.getDarkColor());
        Component inactiveTier =
                Component.literal("■".repeat(Math.max(0, 7 - tier))).withColor(TextColor.DARK_GRAY);

        Powder opposingElement = Models.Element.getOpposingElement(element);

        lines.add(TooltipLine.left(Component.literal("Tier " + tier + " [")
                .withColor(TextColor.GRAY)
                .append(activeTier)
                .append(inactiveTier)
                .append(Component.literal("]").withColor(TextColor.GRAY))));

        lines.add(TooltipLine.empty());

        lines.add(TooltipLine.left(Component.literal("Effect on Weapons:").withColor(element.getDarkColor())));
        lines.add(TooltipLine.left(Component.literal("- ")
                .withColor(element.getDarkColor())
                .append(Component.literal("+" + powderTierInfo.min() + "-" + powderTierInfo.max() + " ")
                        .withColor(TextColor.GRAY))
                .append(Component.literal(String.valueOf(element.getSymbol()))
                        .withStyle(Style.EMPTY.withFont(CommonFonts.COMMON_FONT))
                        .withColor(element.getLightColor()))
                .append(Component.literal(" " + element.getName()).withColor(element.getLightColor()))
                .append(Component.literal(" Damage").withColor(TextColor.GRAY))));
        lines.add(TooltipLine.left(Component.literal("- ")
                .withColor(element.getDarkColor())
                .append(Component.literal("+" + powderTierInfo.convertedFromNeutral() + "% ")
                        .withColor(TextColor.GRAY))
                .append(Component.literal("✣ Neutral").withColor(TextColor.GOLD))
                .append(Component.literal(" to ").withColor(TextColor.GRAY))
                .append(Component.literal(String.valueOf(element.getSymbol()))
                        .withStyle(Style.EMPTY.withFont(CommonFonts.COMMON_FONT))
                        .withColor(element.getLightColor()))
                .append(Component.literal(" " + element.getName()).withColor(element.getLightColor()))));

        lines.add(TooltipLine.empty());

        lines.add(TooltipLine.left(Component.literal("Effect on Armour:").withColor(element.getDarkColor())));
        lines.add(TooltipLine.left(Component.literal("- ")
                .withColor(element.getDarkColor())
                .append(Component.literal("+" + powderTierInfo.health() + " Health")
                        .withColor(TextColor.GRAY))));
        lines.add(TooltipLine.left(Component.literal("- ")
                .withColor(element.getDarkColor())
                .append(Component.literal("+" + powderTierInfo.addedDefence() + " ")
                        .withColor(TextColor.GRAY))
                .append(Component.literal(String.valueOf(element.getSymbol()))
                        .withStyle(Style.EMPTY.withFont(CommonFonts.COMMON_FONT))
                        .withColor(element.getLightColor()))
                .append(Component.literal(" " + element.getName()).withColor(element.getLightColor()))
                .append(Component.literal(" Defence").withColor(TextColor.GRAY))));
        lines.add(TooltipLine.left(Component.literal("- ")
                .withColor(element.getDarkColor())
                .append(Component.literal("-" + powderTierInfo.removedDefence() + " ")
                        .withColor(TextColor.GRAY))
                .append(Component.literal(String.valueOf(opposingElement.getSymbol()))
                        .withStyle(Style.EMPTY.withFont(CommonFonts.COMMON_FONT))
                        .withColor(opposingElement.getLightColor()))
                .append(Component.literal(" " + opposingElement.getName()).withColor(opposingElement.getLightColor()))
                .append(Component.literal(" Defence").withColor(TextColor.GRAY))));
        lines.add(TooltipLine.left(Component.literal("Ingredient Effectiveness: ")
                .withColor(element.getDarkColor())
                .append(Component.literal("50%").withColor(TextColor.GRAY))));

        lines.add(TooltipLine.empty());

        lines.add(TooltipWrappedText.left(
                Component.literal(
                                "Hold this and right-click on a "
                                        + (tier > 1 ? "Lv. " + powderTierInfo.levelRequirement() + "+" : "piece of")
                                        + " equipment to socket it or use it as an ingredient when crafting. Powders are refunded when removed.")
                        .withColor(TextColor.DARK_GRAY),
                164));

        if (sourceType == ItemSourceType.GUIDE && tier > 3) {
            lines.add(TooltipLine.empty());
            lines.add(TooltipWrappedText.left(
                    Component.literal("Adding 2 powders of Tier 4 or higher will unlock a special attack/effect")
                            .withColor(TextColor.DARK_GRAY),
                    164));
        }

        this.tooltipLines = Handlers.Tooltip.alignTooltip(lines);
    }
}
