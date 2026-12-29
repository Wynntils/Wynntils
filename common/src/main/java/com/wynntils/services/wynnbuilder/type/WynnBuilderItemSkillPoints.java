/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.gear.type.GearInfo;
import com.wynntils.models.gear.type.SetBonus;
import com.wynntils.models.gear.type.SetInfo;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.models.rewards.type.TomeInfo;
import com.wynntils.models.stats.type.SkillStatType;
import com.wynntils.models.stats.type.StatPossibleValues;
import com.wynntils.models.stats.type.StatType;
import com.wynntils.utils.type.Pair;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

// The requirements and bonuses contain one value for each skill
public record WynnBuilderItemSkillPoints(
        List<Integer> requirements, List<Integer> bonuses, Optional<SetInfo> setInfo, boolean crafted) {
    public static final WynnBuilderItemSkillPoints EMPTY =
            new WynnBuilderItemSkillPoints(List.of(0, 0, 0, 0, 0), List.of(0, 0, 0, 0, 0), Optional.empty(), false);

    public static WynnBuilderItemSkillPoints fromGearInfo(GearInfo gearInfo) {
        return new WynnBuilderItemSkillPoints(
                getRequirements(gearInfo.requirements().skills()),
                getBaseBonuses(gearInfo.variableStats()),
                gearInfo.setInfo(),
                false);
    }

    public static WynnBuilderItemSkillPoints fromTomeInfo(TomeInfo tomeInfo) {
        return new WynnBuilderItemSkillPoints(
                getRequirements(tomeInfo.requirements().skills()),
                getBaseBonuses(tomeInfo.variableStats()),
                Optional.empty(),
                false);
    }

    public static WynnBuilderItemSkillPoints fromRecipe(CraftedItemRecipe recipe) {
        return new WynnBuilderItemSkillPoints(
                getRequirements(recipe.getSkillRequirements()),
                getBonuses(recipe.getIdentifications().stream()
                        .map(stat -> Pair.of(stat.a(), stat.b().high()))
                        .toList()),
                Optional.empty(),
                true);
    }

    public static WynnBuilderItemSkillPoints fromCustomItem(WynnBuilderCustomItem customItem) {
        return new WynnBuilderItemSkillPoints(
                getRequirements(customItem.item().getRequirements().skills()),
                getBonuses(customItem.item().getIdentifications().stream()
                        .map(stat -> Pair.of(stat.statType(), stat.value()))
                        .toList()),
                Optional.empty(),
                customItem.craftedTier());
    }

    public static List<Integer> getSetBonuses(SetBonus setBonus) {
        return getBonuses(setBonus.minor().entrySet().stream()
                .map(entry -> Pair.of(entry.getKey(), entry.getValue()))
                .toList());
    }

    public boolean hasRequirements() {
        return requirements.stream().anyMatch(requirement -> requirement != 0);
    }

    public boolean hasBonuses() {
        return bonuses.stream().anyMatch(bonus -> bonus != 0);
    }

    public boolean hasPositiveBonus() {
        return bonuses.stream().anyMatch(bonus -> bonus > 0);
    }

    private static List<Integer> getRequirements(List<Pair<Skill, Integer>> requirements) {
        return Arrays.stream(Skill.values())
                .map(skill -> requirements.stream()
                        .filter(requirement -> requirement.a() == skill)
                        .mapToInt(Pair::b)
                        .sum())
                .toList();
    }

    private static List<Integer> getBaseBonuses(List<Pair<StatType, StatPossibleValues>> stats) {
        return getBonuses(stats.stream()
                .map(stat -> Pair.of(stat.a(), stat.b().baseValue()))
                .toList());
    }

    private static List<Integer> getBonuses(List<Pair<StatType, Integer>> stats) {
        return Arrays.stream(Skill.values())
                .map(skill -> stats.stream()
                        .filter(stat -> stat.a() instanceof SkillStatType skillStat && skillStat.getSkill() == skill)
                        .mapToInt(Pair::b)
                        .sum())
                .toList();
    }
}
