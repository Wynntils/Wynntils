/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.character;

import com.google.common.collect.Sets;
import com.wynntils.core.components.Models;
import com.wynntils.models.character.type.MenuSkillPoints;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.services.wynnbuilder.WynnBuilderSkillPoints;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemSkillPoints;
import com.wynntils.utils.type.ErrorOr;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.resources.language.I18n;

public final class SkillPointCalculator {
    private static final int SKILL_COUNT = Skill.values().length;
    private static final int MAX_ASSIGNED_POINTS = 100;

    // Only contains the points needed for the equipment, so the player can spend the rest
    public static ErrorOr<int[]> calculateTarget(
            MenuSkillPoints menu, List<WynnBuilderItemSkillPoints> wornGear, WynnBuilderItemSkillPoints weapon) {
        List<WynnBuilderItemSkillPoints> possibleTomes = findPossibleTomes(menu.gear(), wornGear);
        if (possibleTomes.isEmpty()) {
            return ErrorOr.error(I18n.get("model.wynntils.skillPoint.unknownBonuses"));
        }

        // More points never make an item unusable, so the highest amount per skill is enough with any possible tome
        int[] needed = new int[SKILL_COUNT];
        for (WynnBuilderItemSkillPoints tome : possibleTomes) {
            List<WynnBuilderItemSkillPoints> equipment =
                    Stream.concat(wornGear.stream(), Stream.of(tome)).toList();
            int[] neededWithTome =
                    WynnBuilderSkillPoints.calculate(equipment, weapon).assigned();
            Arrays.setAll(needed, skill -> Math.max(needed[skill], neededWithTome[skill]));
        }

        if (Arrays.stream(needed).anyMatch(points -> points > MAX_ASSIGNED_POINTS)) {
            return ErrorOr.error(I18n.get("model.wynntils.skillPoint.impossibleEquipment", MAX_ASSIGNED_POINTS));
        }

        int available = Arrays.stream(menu.assigned()).sum() + menu.free();
        int neededSum = Arrays.stream(needed).sum();
        if (neededSum > available) {
            return ErrorOr.error(I18n.get("model.wynntils.skillPoint.notEnoughPoints", neededSum, available));
        }

        return ErrorOr.of(needed);
    }

    // The menu only shows the bonuses of the guild tome and all gear that was active when it was opened together, so
    // this looks for tomes that explain them with any combination of the worn gear. Crafted gear is never included.
    private static List<WynnBuilderItemSkillPoints> findPossibleTomes(
            int[] shownBonuses, List<WynnBuilderItemSkillPoints> wornGear) {
        List<WynnBuilderItemSkillPoints> normalGear =
                wornGear.stream().filter(item -> !item.crafted()).toList();

        List<int[]> possibleBonuses =
                Sets.powerSet(IntStream.range(0, normalGear.size()).boxed().collect(Collectors.toSet())).stream()
                        .map(active -> active.stream().map(normalGear::get).toList())
                        .map(WynnBuilderSkillPoints::getTotalBonuses)
                        .toList();

        Stream<WynnBuilderItemSkillPoints> allTomes = Models.Rewards.getAllTomeInfos()
                .map(WynnBuilderItemSkillPoints::fromTomeInfo)
                .filter(WynnBuilderItemSkillPoints::hasBonuses);

        return Stream.concat(Stream.of(WynnBuilderItemSkillPoints.EMPTY), allTomes)
                .filter(tome -> possibleBonuses.stream()
                        .anyMatch(bonuses -> Arrays.equals(add(bonuses, tome.bonuses()), shownBonuses)))
                .toList();
    }

    private static int[] add(int[] points, List<Integer> bonuses) {
        return IntStream.range(0, SKILL_COUNT)
                .map(skill -> points[skill] + bonuses.get(skill))
                .toArray();
    }
}
