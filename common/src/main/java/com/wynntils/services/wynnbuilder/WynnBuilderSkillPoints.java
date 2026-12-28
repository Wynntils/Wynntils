/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.wynntils.models.gear.type.SetBonus;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemSkillPoints;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

// Links contain the total skill points, including the bonuses from items. To get the points assigned by the player,
// the items have to be equipped in the same order as in WynnBuilder, which is the one that needs the fewest points.
// This could also be used in the future for a equip skillpoints for current build feature in character info.
//
// This is based on
// https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/skillpoints.js#L54
public record WynnBuilderSkillPoints(int[] assigned, int[] total) {
    public static final int SKILL_COUNT = 5;
    private static final int MAX_ASSIGNED_POINTS = 100;

    public static WynnBuilderSkillPoints calculate(
            List<WynnBuilderItemSkillPoints> equipment, WynnBuilderItemSkillPoints weapon) {
        return new SkillPointSolver(equipment, weapon).solve();
    }

    private static final class SkillPointSolver {
        private final List<WynnBuilderItemSkillPoints> equipment;
        private final WynnBuilderItemSkillPoints weapon;

        private final List<WynnBuilderItemSkillPoints> withoutRequirements;
        private final List<WynnBuilderItemSkillPoints> negativeBonus;
        // These don't help with equipping any other item, so they can be equipped after everything else
        private final List<WynnBuilderItemSkillPoints> lastItems;
        // All orders in which each group can be equipped
        private final List<List<List<WynnBuilderItemSkillPoints>>> groupOrders;

        private SkillPointState best = null;

        private SkillPointSolver(List<WynnBuilderItemSkillPoints> equipment, WynnBuilderItemSkillPoints weapon) {
            this.equipment = equipment;
            this.weapon = weapon;

            List<WynnBuilderItemSkillPoints> withRequirements = equipment.stream()
                    .filter(item -> !item.crafted() && item.hasRequirements())
                    .toList();
            this.withoutRequirements = equipment.stream()
                    .filter(item -> !item.crafted() && !item.hasRequirements())
                    .toList();
            this.negativeBonus = withRequirements.stream()
                    .filter(item -> item.hasBonuses() && !item.hasPositiveBonus())
                    .toList();
            this.lastItems = Stream.of(
                            equipment.stream().filter(WynnBuilderItemSkillPoints::crafted),
                            withRequirements.stream().filter(item -> !item.hasBonuses()),
                            Stream.of(weapon))
                    .flatMap(items -> items)
                    .toList();
            List<WynnBuilderItemSkillPoints> positiveBonus = withRequirements.stream()
                    .filter(WynnBuilderItemSkillPoints::hasPositiveBonus)
                    .toList();
            this.groupOrders = groupByDependency(positiveBonus).stream()
                    .map(SkillPointSolver::getPermutations)
                    .toList();
        }

        private WynnBuilderSkillPoints solve() {
            SkillPointState start = new SkillPointState();
            withoutRequirements.forEach(item -> addTo(start.total, item.bonuses()));
            searchGroup(0, start);

            int[] total = best.total.clone();
            // Crafted items only give their bonuses after everything is equipped
            equipment.stream()
                    .filter(WynnBuilderItemSkillPoints::crafted)
                    .forEach(item -> addTo(total, item.bonuses()));
            addTo(total, weapon.bonuses());

            Stream.concat(equipment.stream(), Stream.of(weapon))
                    .map(WynnBuilderItemSkillPoints::setInfo)
                    .flatMap(Optional::stream)
                    .collect(Collectors.groupingBy(setInfo -> setInfo, Collectors.counting()))
                    .forEach((setInfo, count) -> {
                        SetBonus setBonus = setInfo.bonuses().getOrDefault(count.intValue(), SetBonus.EMPTY);
                        addTo(total, WynnBuilderItemSkillPoints.getSetBonuses(setBonus));
                    });

            return new WynnBuilderSkillPoints(best.assigned, total);
        }

        private void searchGroup(int groupIndex, SkillPointState state) {
            if (groupIndex == groupOrders.size()) {
                SkillPointState finished = new SkillPointState(state);
                negativeBonus.forEach(item -> finished.equip(item, true));
                for (WynnBuilderItemSkillPoints item : lastItems) {
                    // These are not affected by each other
                    Arrays.fill(finished.required, 0);
                    finished.equip(item, false);
                }

                if (finished.isBetterThan(best)) {
                    best = finished;
                }
                return;
            }

            for (List<WynnBuilderItemSkillPoints> order : groupOrders.get(groupIndex)) {
                SkillPointState next = new SkillPointState(state);
                if (equipIfBetter(next, order)) {
                    searchGroup(groupIndex + 1, next);
                }
            }
        }

        private boolean equipIfBetter(SkillPointState state, List<WynnBuilderItemSkillPoints> order) {
            for (WynnBuilderItemSkillPoints item : order) {
                state.equip(item, true);
                // Equipping more items never reduces the assigned points
                if (!state.isBetterThan(best)) return false;
            }
            return true;
        }

        // The first of multiple equally good orders is used, so everything has to be in the same order as in
        // WynnBuilder
        private static <T> List<List<T>> getPermutations(List<T> items) {
            List<List<T>> permutations = List.of(List.of());
            for (T item : items) {
                List<List<T>> longerPermutations = new ArrayList<>();
                for (List<T> permutation : permutations) {
                    List<T> rotated = new ArrayList<>(permutation);
                    rotated.add(item);
                    for (int i = 0; i < rotated.size(); i++) {
                        longerPermutations.add(List.copyOf(rotated));
                        Collections.rotate(rotated, -1);
                    }
                }
                permutations = longerPermutations;
            }
            return permutations;
        }

        // Items only need bonuses from the same or earlier groups, so just the order inside of each group is searched.
        // See https://en.wikipedia.org/wiki/Kosaraju%27s_algorithm
        private static List<List<WynnBuilderItemSkillPoints>> groupByDependency(
                List<WynnBuilderItemSkillPoints> items) {
            Set<Integer> visited = new HashSet<>();
            List<Integer> finished = new ArrayList<>();
            for (int i = 0; i < items.size(); i++) {
                visitHelped(i, items, visited, finished);
            }

            Set<Integer> assigned = new HashSet<>();
            List<List<WynnBuilderItemSkillPoints>> groups = new ArrayList<>();
            for (int item : finished.reversed()) {
                List<WynnBuilderItemSkillPoints> group = new ArrayList<>();
                addHelpers(item, items, assigned, group);
                if (!group.isEmpty()) {
                    groups.add(group);
                }
            }
            return groups;
        }

        private static void visitHelped(
                int item, List<WynnBuilderItemSkillPoints> items, Set<Integer> visited, List<Integer> finished) {
            if (!visited.add(item)) return;

            for (int other = 0; other < items.size(); other++) {
                if (canHelp(items.get(item), items.get(other))) {
                    visitHelped(other, items, visited, finished);
                }
            }
            finished.add(item);
        }

        private static void addHelpers(
                int item,
                List<WynnBuilderItemSkillPoints> items,
                Set<Integer> assigned,
                List<WynnBuilderItemSkillPoints> group) {
            if (!assigned.add(item)) return;

            group.add(items.get(item));
            for (int other = 0; other < items.size(); other++) {
                if (canHelp(items.get(other), items.get(item))) {
                    addHelpers(other, items, assigned, group);
                }
            }
        }

        private static boolean canHelp(WynnBuilderItemSkillPoints from, WynnBuilderItemSkillPoints to) {
            return IntStream.range(0, SKILL_COUNT)
                    .filter(skill ->
                            from.requirements().get(skill) < to.requirements().get(skill)
                                    || to.bonuses().get(skill) < 0)
                    .anyMatch(skill -> from.bonuses().get(skill) > 0
                            || from.setInfo().stream()
                                    .flatMap(setInfo -> setInfo.bonuses().values().stream())
                                    .map(WynnBuilderItemSkillPoints::getSetBonuses)
                                    .anyMatch(bonuses -> bonuses.get(skill) > 0));
        }

        private static void addTo(int[] points, Collection<Integer> bonuses) {
            int skill = 0;
            for (int bonus : bonuses) {
                points[skill++] += bonus;
            }
        }
    }

    private static final class SkillPointState {
        private final int[] assigned;
        private final int[] total;
        // The points that the already equipped items need to stay equipped
        private final int[] required;

        private SkillPointState() {
            assigned = new int[SKILL_COUNT];
            total = new int[SKILL_COUNT];
            required = new int[SKILL_COUNT];
        }

        private SkillPointState(SkillPointState other) {
            assigned = other.assigned.clone();
            total = other.total.clone();
            required = other.required.clone();
        }

        private void equip(WynnBuilderItemSkillPoints item, boolean addBonuses) {
            for (int skill = 0; skill < SKILL_COUNT; skill++) {
                int requirement = item.requirements().get(skill);
                int bonus = item.bonuses().get(skill);

                int missing = 0;
                if (bonus < 0 && required[skill] != 0) {
                    missing += Math.max(0, required[skill] - total[skill] - bonus);
                }
                if (requirement > 0) {
                    missing += Math.max(0, requirement - total[skill]);
                    required[skill] = Math.max(required[skill], requirement + bonus);
                }

                assigned[skill] += missing;
                total[skill] += missing + (addBonuses ? bonus : 0);
            }
        }

        private boolean isBetterThan(SkillPointState other) {
            if (other == null) return true;
            if (isPossible() != other.isPossible()) return isPossible();

            return Arrays.stream(assigned).sum() < Arrays.stream(other.assigned).sum();
        }

        private boolean isPossible() {
            return Arrays.stream(assigned).allMatch(points -> points <= MAX_ASSIGNED_POINTS);
        }
    }
}
