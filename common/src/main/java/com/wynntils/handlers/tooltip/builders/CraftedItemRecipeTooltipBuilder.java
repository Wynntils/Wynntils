/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.tooltip.builders;

import com.wynntils.core.components.Handlers;
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.fonts.CommonFonts;
import com.wynntils.core.text.fonts.wynnfonts.BannerBoxFont;
import com.wynntils.core.text.fonts.wynnfonts.TooltipIdentificationMeterFont;
import com.wynntils.handlers.tooltip.TooltipBuilder;
import com.wynntils.handlers.tooltip.components.DurabilityLineBuilder;
import com.wynntils.handlers.tooltip.components.HeaderStatsLineBuilder;
import com.wynntils.handlers.tooltip.components.IdentificationLineBuilder;
import com.wynntils.handlers.tooltip.components.LoreLineBuilder;
import com.wynntils.handlers.tooltip.components.PaginatorLineBuilder;
import com.wynntils.handlers.tooltip.components.PowderLineBuilder;
import com.wynntils.handlers.tooltip.components.RequirementsLineBuilder;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.handlers.tooltip.type.TooltipElement;
import com.wynntils.handlers.tooltip.type.TooltipLine;
import com.wynntils.models.gear.type.GearTier;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.models.profession.type.CraftedItemType;
import com.wynntils.models.wynnitem.type.ItemEmblem;
import com.wynntils.utils.EnumUtils;
import com.wynntils.utils.StringUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

public class CraftedItemRecipeTooltipBuilder extends TooltipBuilder {
    private final CraftedItemRecipe item;
    private final int page;

    protected CraftedItemRecipeTooltipBuilder(
            CraftedItemRecipe craftedItemRecipe, ItemSourceType sourceType, String source, int page) {
        super(sourceType, source);

        this.item = craftedItemRecipe;
        this.page = page;
    }

    public static CraftedItemRecipeTooltipBuilder buildNewItem(
            CraftedItemRecipe craftedItemRecipe, ItemSourceType sourceType, String source, int page) {
        return new CraftedItemRecipeTooltipBuilder(craftedItemRecipe, sourceType, source, page);
    }

    private List<TooltipElement> buildHeader(String source) {
        List<TooltipElement> lines = new ArrayList<>();

        if (!source.isEmpty()) {
            lines.add(buildSourceLine());
        }

        lines.add(TooltipLine.empty());

        Component name = Component.literal("Crafted " + EnumUtils.toNiceString(item.getCraftedItemType()))
                .withStyle(Style.EMPTY
                        .withFont(CommonFonts.WYNNTILS_LANGUAGE_WYNNCRAFT_FONT)
                        .withColor(GearTier.CRAFTED.getTextColor()));

        lines.addAll(buildHeader(
                ItemEmblem.fromCraftedItemRecipe(item.getCraftedItemType()),
                item.getCraftedItemType().getEmblemSprite(),
                name,
                BannerBoxFont.buildMessage(
                        GearTier.CRAFTED.getApiName(),
                        CustomColor.fromTextColor(GearTier.CRAFTED.getTextColor()),
                        CommonColors.BLACK,
                        ""),
                BannerBoxFont.buildMessage(
                        item.getCraftedItemType().name(),
                        GearTier.CRAFTED.getSecondaryColor(),
                        CommonColors.BLACK,
                        "")));

        lines.add(TooltipLine.empty());

        if (item.getCraftedItemType().isWeapon()) {
            Pair<Double, Double> dps = item.getAverageDps();
            lines.add(HeaderStatsLineBuilder.buildDpsLine(dps.a(), dps.b(), GearTier.CRAFTED));

            lines.add(DurabilityLineBuilder.buildDurabilityLine(GearTier.CRAFTED, item.getDurabilityOrDuration()));
            lines.add(HeaderStatsLineBuilder.buildAttackSpeedLine(item.getAttackSpeed()));
            lines.add(HeaderStatsLineBuilder.buildDamageRangesGrid(item.getDamages()));
        } else if (item.getCraftedItemType().isGear()) {
            RangedValue health = item.getHealth();
            lines.add(
                    health.isFixed()
                            ? HeaderStatsLineBuilder.buildHealthLine(health.low(), GearTier.CRAFTED)
                            : HeaderStatsLineBuilder.buildHealthLine(health, GearTier.CRAFTED));

            lines.add(DurabilityLineBuilder.buildDurabilityLine(GearTier.CRAFTED, item.getDurabilityOrDuration()));

            lines.addAll(HeaderStatsLineBuilder.buildDefenceLines(item.getDefences()));
        } else {
            CappedValue charges = new CappedValue(item.getCharges(), item.getCharges());
            MutableComponent chargesLine = Component.empty()
                    .append(TooltipIdentificationMeterFont.buildCounterSingleLayerMeter(
                            charges,
                            GearTier.CRAFTED.getSecondaryColor(),
                            CustomColor.fromChatFormatting(ChatFormatting.DARK_GRAY),
                            ""))
                    .append(Component.literal(" " + charges).withStyle(CommonStyles.WHITE_LANGUAGE_WYNNCRAFT))
                    .append(Component.literal(" Charges").withStyle(CommonStyles.GRAY_LANGUAGE_WYNNCRAFT));

            lines.add(TooltipLine.left(chargesLine));

            String duration = item.getDurabilityOrDuration().isFixed()
                    ? " "
                            + StringUtils.formatDuration(
                                    item.getDurabilityOrDuration().low(), false)
                    : " "
                            + StringUtils.formatDuration(
                                    item.getDurabilityOrDuration().low(), false) + " to "
                            + StringUtils.formatDuration(
                                    item.getDurabilityOrDuration().high(), false);

            MutableComponent durationLine = Component.empty()
                    .append(Component.literal("\uE00C")
                            .withStyle(Style.EMPTY
                                    .withFont(CommonFonts.TOOLTIP_ATTRIBUTE_SPRITE_FONT)
                                    .withoutShadow()))
                    .append(Component.literal(duration).withStyle(CommonStyles.WHITE_LANGUAGE_WYNNCRAFT))
                    .append(Component.literal(" Duration").withStyle(CommonStyles.GRAY_LANGUAGE_WYNNCRAFT));

            lines.add(TooltipLine.left(durationLine));

            if (item.getCraftedItemType() == CraftedItemType.SCROLL) {
                MutableComponent areaOfEffectLine = Component.empty()
                        .append(Component.literal("\uDAFF\uDFFF\uE00D\uDAFF\uDFFF")
                                .withStyle(Style.EMPTY
                                        .withFont(CommonFonts.TOOLTIP_ATTRIBUTE_SPRITE_FONT)
                                        .withoutShadow()))
                        .append(Component.literal(" 10 Blocks").withStyle(CommonStyles.WHITE_LANGUAGE_WYNNCRAFT))
                        .append(Component.literal(" Area of Effect").withStyle(CommonStyles.GRAY_LANGUAGE_WYNNCRAFT));

                lines.add(TooltipLine.left(areaOfEffectLine));
            }
        }

        return lines;
    }

    private List<TooltipElement> buildRequirements() {
        List<TooltipElement> lines = new ArrayList<>();

        lines.add(TooltipBuilder.divider(GearTier.CRAFTED));

        if (!item.getSkillRequirements().isEmpty()) {
            lines.addAll(
                    RequirementsLineBuilder.buildSkillReqLines(item.getSkillRequirements(), null, GearTier.CRAFTED));
        }

        if (item.getCraftedItemType().isWeapon()) {
            lines.add(RequirementsLineBuilder.buildClassRequirementLine(
                    item.getCraftedItemType().getItemClassType()));
        }

        lines.add(RequirementsLineBuilder.buildLevelRequirementLine(item.getLevel()));

        return lines;
    }

    private List<TooltipElement> buildIdentificationLines() {
        List<TooltipElement> lines = new ArrayList<>();

        boolean healingConsumable =
                !item.getCraftedItemType().isGear() && !item.getHealth().equals(RangedValue.NONE);
        if (!healingConsumable && item.getIdentifications().isEmpty()) return lines;

        lines.add(TooltipBuilder.divider(GearTier.CRAFTED));
        if (healingConsumable) {
            // Consumables that have no ingredients will just become healing items
            lines.add(HeaderStatsLineBuilder.buildHealingLine(
                    item.getHealth(), item.getDurabilityOrDuration().low()));

            // If the item has a healing effect it should not have any identifications but just in case we still
            // add them below
        }
        lines.addAll(IdentificationLineBuilder.buildIdentificationLines(item.getIdentifications(), true));

        return lines;
    }

    private List<TooltipElement> buildPowders() {
        List<TooltipElement> lines = new ArrayList<>();

        lines.add(divider(GearTier.CRAFTED));

        lines.addAll(
                PowderLineBuilder.buildPowders(item.getPowderSlots(), List.of(), GearTier.CRAFTED, Optional.empty()));

        return lines;
    }

    private List<TooltipElement> buildLore() {
        List<TooltipElement> lines = new ArrayList<>();

        lines.add(divider(GearTier.CRAFTED));

        lines.addAll(LoreLineBuilder.buildLore(StyledText.EMPTY, ""));

        return lines;
    }

    private List<TooltipElement> buildStatsPage() {
        List<TooltipElement> header = buildHeader(source);
        List<TooltipElement> requirements = buildRequirements();
        List<TooltipElement> identifications = buildIdentificationLines();
        List<TooltipElement> footer = buildPaginator();

        List<TooltipElement> lines = new ArrayList<>();

        lines.addAll(header);
        lines.addAll(requirements);
        lines.addAll(identifications);
        lines.addAll(footer);

        return lines;
    }

    private List<TooltipElement> buildMiscStatsPage() {
        List<TooltipElement> header = buildHeader(source);
        List<TooltipElement> powders = buildPowders();
        List<TooltipElement> footer = buildPaginator();

        List<TooltipElement> lines = new ArrayList<>();

        lines.addAll(header);
        lines.addAll(powders);
        lines.addAll(footer);

        return lines;
    }

    private List<TooltipElement> buildLorePage() {
        List<TooltipElement> header = buildHeader(source);
        List<TooltipElement> lore = buildLore();
        List<TooltipElement> footer = buildPaginator();

        List<TooltipElement> lines = new ArrayList<>();

        lines.addAll(header);
        lines.addAll(lore);
        lines.addAll(footer);

        return lines;
    }

    private List<TooltipElement> buildPaginator() {
        List<TooltipElement> lines = new ArrayList<>();

        if (item.getCraftedItemType().isGear()) {
            Component pageIcon =
                    Component.literal("\uE001").withStyle(Style.EMPTY.withFont(CommonFonts.WYNNTILS_TOOLTIP_ICONS));
            lines.add(PaginatorLineBuilder.buildPaginator(pageIcon, page, 3));
        }

        lines.add(TooltipLine.empty());

        return lines;
    }

    @Override
    protected TextColor getSourceColor() {
        return GearTier.CRAFTED.getTextColor();
    }

    @Override
    protected void buildTooltip() {
        List<TooltipElement> lines;
        if (item.getCraftedItemType().isGear()) {
            lines = switch (page) {
                case 0 -> buildStatsPage();
                case 1 -> buildMiscStatsPage();
                case 2 -> buildLorePage();
                default -> List.of();
            };
        } else {
            lines = buildStatsPage();
        }

        this.tooltipLines = Handlers.Tooltip.alignTooltip(lines);
    }
}
