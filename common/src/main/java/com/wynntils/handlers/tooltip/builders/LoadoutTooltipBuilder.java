/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.tooltip.builders;

import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Models;
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.fonts.CommonFonts;
import com.wynntils.core.text.fonts.wynnfonts.BannerBoxFont;
import com.wynntils.handlers.tooltip.TooltipBuilder;
import com.wynntils.handlers.tooltip.components.RequirementsLineBuilder;
import com.wynntils.handlers.tooltip.type.ItemEmblemSprite;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.handlers.tooltip.type.TooltipElement;
import com.wynntils.handlers.tooltip.type.TooltipLine;
import com.wynntils.models.character.type.SavableGear;
import com.wynntils.models.character.type.SavableSkillPointSet;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.gear.type.GearTier;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.items.items.game.GearItem;
import com.wynntils.models.wynnitem.type.ItemEmblem;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.utils.EncodedByteBuffer;
import com.wynntils.utils.EnumUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.type.ErrorOr;
import com.wynntils.utils.type.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class LoadoutTooltipBuilder extends TooltipBuilder {
    private final Loadout loadout;
    private final int warningCount;
    private final List<LoadoutGear> gear;
    private final Optional<LoadoutGear> weapon;

    private LoadoutTooltipBuilder(Loadout loadout, int warningCount, ItemSourceType sourceType, String source) {
        super(sourceType, source);

        this.loadout = loadout;
        this.warningCount = warningCount;

        SavableSkillPointSet skillPoints = loadout.skillPoints();
        this.gear = Stream.of(
                        skillPoints.armourNames().stream(),
                        skillPoints.accessoryNames().stream(),
                        Stream.ofNullable(skillPoints.weapon()))
                .flatMap(savableGear -> savableGear)
                .map(LoadoutGear::fromSavableGear)
                .flatMap(Optional::stream)
                .toList();
        this.weapon =
                gear.stream().filter(item -> item.type().getClassReq() != null).findFirst();
    }

    public static LoadoutTooltipBuilder buildNewLoadout(
            Loadout loadout, int warningCount, ItemSourceType sourceType, String source) {
        return new LoadoutTooltipBuilder(loadout, warningCount, sourceType, source);
    }

    public GearTier getTier() {
        return weapon.map(LoadoutGear::tier).orElse(GearTier.NORMAL);
    }

    @Override
    protected void buildTooltip() {
        List<TooltipElement> lines = new ArrayList<>();

        lines.add(TooltipLine.empty());
        lines.addAll(buildHeader());
        lines.add(divider(getTier()));
        lines.addAll(RequirementsLineBuilder.buildSkillPointLines(
                loadout.skillPoints().getSkillPointsAsArray(), getTier()));
        lines.add(RequirementsLineBuilder.buildLevelRequirementLine(getLevel()));
        lines.add(divider(getTier()));
        if (!gear.isEmpty()) {
            gear.forEach(item -> lines.add(buildGearLine(item)));
            lines.add(divider(getTier()));
        }
        lines.add(buildInfoLine("Ability Tree", loadout.getNodeCount() + " Nodes"));
        lines.add(buildInfoLine(
                "Tomes", String.valueOf(loadout.tomes().getAllTomes().size())));
        lines.add(buildInfoLine("Aspects", String.valueOf(loadout.getAspectCount())));
        if (warningCount > 0) {
            lines.add(TooltipLine.leftRight(
                    Component.literal("Warnings")
                            .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)
                            .withStyle(ChatFormatting.YELLOW),
                    Component.literal(String.valueOf(warningCount))
                            .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)
                            .withStyle(ChatFormatting.YELLOW)));
        }
        lines.add(TooltipLine.empty());

        this.tooltipLines = Handlers.Tooltip.alignTooltip(lines);
    }

    private List<TooltipElement> buildHeader() {
        Component name = Component.literal(source + " Build")
                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)
                .withColor(getTier().getTextColor());

        Component classTag = weapon.<Component>map(item -> BannerBoxFont.buildMessage(
                        item.type().getClassReq().getName(),
                        CustomColor.fromTextColor(getTier().getTextColor()),
                        CommonColors.BLACK,
                        ""))
                .orElse(Component.empty());

        String archetype = loadout.getMainArchetype();
        Component archetypeTag = archetype == null
                ? Component.empty()
                : BannerBoxFont.buildMessage(
                        archetype, CustomColor.fromHexString(loadout.getMainArchetypeColor()), CommonColors.BLACK, "");

        return buildHeader(
                weapon.map(LoadoutGear::emblem).orElse(new ItemEmblem(ItemEmblem.ItemEmblemShape.DIAMOND, 1)),
                weapon.map(item -> getWeaponSprite(item.type())).orElse(ItemEmblemSprite.CHESTPLATE),
                name,
                classTag,
                archetypeTag);
    }

    private int getLevel() {
        int gearLevel = gear.stream().mapToInt(LoadoutGear::level).max().orElse(0);
        return Math.max(gearLevel, loadout.getMaxLevel());
    }

    private static TooltipElement buildGearLine(LoadoutGear item) {
        MutableComponent name = Component.empty()
                .append(Component.literal(item.name())
                        .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT)
                        .withColor(item.tier().getTextColor()));

        if (!item.powders().isEmpty()) {
            name.append(" ");
            item.powders()
                    .forEach(powder -> name.append(
                            Component.literal(String.valueOf(powder.a().getSymbol()))
                                    .withStyle(Style.EMPTY.withFont(CommonFonts.COMMON_FONT))
                                    .withColor(powder.a().getLightColor())));
        }

        return buildInfoLine(name, EnumUtils.toNiceString(item.type()));
    }

    private static TooltipElement buildInfoLine(String label, String value) {
        return buildInfoLine(Component.literal(label).withStyle(CommonStyles.WHITE_LANGUAGE_WYNNCRAFT), value);
    }

    private static TooltipElement buildInfoLine(Component label, String value) {
        return TooltipLine.leftRight(label, Component.literal(value).withStyle(CommonStyles.GRAY_LANGUAGE_WYNNCRAFT));
    }

    private static ItemEmblemSprite getWeaponSprite(GearType weaponType) {
        return switch (weaponType) {
            case BOW -> ItemEmblemSprite.BOW;
            case DAGGER -> ItemEmblemSprite.DAGGER;
            case WAND -> ItemEmblemSprite.WAND;
            case RELIK -> ItemEmblemSprite.RELIK;
            default -> ItemEmblemSprite.SPEAR;
        };
    }

    private record LoadoutGear(
            String name,
            GearType type,
            GearTier tier,
            int level,
            List<Pair<Powder, Integer>> powders,
            ItemEmblem emblem) {
        private static Optional<LoadoutGear> fromSavableGear(SavableGear savableGear) {
            // Empty slots are saved without an item
            if (savableGear.encoded().isEmpty()) return Optional.empty();

            ErrorOr<WynnItem> errorOrItem = Models.ItemEncoding.decodeItem(
                    EncodedByteBuffer.fromBase64String(savableGear.encoded()), savableGear.itemName());
            if (errorOrItem.hasError()) return Optional.empty();

            return switch (errorOrItem.getValue()) {
                case GearItem item ->
                    Optional.of(new LoadoutGear(
                            item.getName(),
                            item.getGearType(),
                            item.getGearTier(),
                            item.getLevel(),
                            item.getPowders(),
                            item.getItemInfo().emblem()));
                case CraftedGearItem item ->
                    Optional.of(new LoadoutGear(
                            item.getName(),
                            item.getGearType(),
                            item.getGearTier(),
                            item.getLevel(),
                            item.getPowders(),
                            ItemEmblem.fromCraftedItem(item.getGearType())));
                default -> Optional.empty();
            };
        }
    }
}
