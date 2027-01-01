/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.character;

import com.wynntils.models.character.type.ItemSkillPoints;
import com.wynntils.models.gear.type.SetBonus;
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

// Finds the order of equipping the items that needs the fewest points assigned by the player.
//
// This is based on WynnBuilder, see
// https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/skillpoints.js#L54
public record EquipmentSkillPoints(int[] assigned, int[] total) {
    public static final int SKILL_COUNT = 5;
    private static final int MAX_ASSIGNED_POINTS = 100;

    public static EquipmentSkillPoints calculate(List<ItemSkillPoints> equipment, ItemSkillPoints weapon) {
        return new SkillPointSolver(equipment, weapon).solve();
    }

    public static int[] getTotalBonuses(List<ItemSkillPoints> items) {
        int[] bonuses = new int[SKILL_COUNT];

        items.forEach(item -> addTo(bonuses, item.bonuses()));
        items.stream()
                .map(ItemSkillPoints::setInfo)
                .flatMap(Optional::stream)
                .collect(Collectors.groupingBy(setInfo -> setInfo, Collectors.counting()))
                .forEach((setInfo, count) -> {
                    SetBonus setBonus = setInfo.bonuses().getOrDefault(count.intValue(), SetBonus.EMPTY);
                    addTo(bonuses, ItemSkillPoints.getSetBonuses(setBonus));
                });

        return bonuses;
    }

    private static void addTo(int[] points, Collection<Integer> bonuses) {
        int skill = 0;

        for (int bonus : bonuses) {
            points[skill] += bonus;
            skill++;
        }
    }

    private static final class SkillPointSolver {
        private final List<ItemSkillPoints> equipment;
        private final ItemSkillPoints weapon;

        private final List<ItemSkillPoints> withoutRequirements;
        private final List<ItemSkillPoints> negativeBonus;
        // These don't help with equipping any other item, so they can be equipped after everything else
        private final List<ItemSkillPoints> lastItems;
        // All orders in which each group can be equipped
        private final List<List<List<ItemSkillPoints>>> groupOrders;

        private SkillPointState best = null;

        private SkillPointSolver(List<ItemSkillPoints> equipment, ItemSkillPoints weapon) {
            this.equipment = equipment;
            this.weapon = weapon;

            List<ItemSkillPoints> withRequirements = equipment.stream()
                    .filter(item -> !item.crafted() && item.hasRequirements())
                    .toList();
            this.withoutRequirements = equipment.stream()
                    .filter(item -> !item.crafted() && !item.hasRequirements())
                    .toList();
            this.negativeBonus = withRequirements.stream()
                    .filter(item -> item.hasBonuses() && !item.hasPositiveBonus())
                    .toList();
            this.lastItems = Stream.of(
                            equipment.stream().filter(ItemSkillPoints::crafted),
                            withRequirements.stream().filter(item -> !item.hasBonuses()),
                            Stream.of(weapon))
                    .flatMap(items -> items)
                    .toList();
            List<ItemSkillPoints> positiveBonus = withRequirements.stream()
                    .filter(ItemSkillPoints::hasPositiveBonus)
                    .toList();
            this.groupOrders = groupByDependency(positiveBonus).stream()
                    .map(SkillPointSolver::getPermutations)
                    .toList();
        }

        private EquipmentSkillPoints solve() {
            SkillPointState start = new SkillPointState();
            withoutRequirements.forEach(item -> addTo(start.total, item.bonuses()));
            searchGroup(0, start);

            int[] total = getTotalBonuses(
                    Stream.concat(equipment.stream(), Stream.of(weapon)).toList());
            for (int skill = 0; skill < SKILL_COUNT; skill++) {
                total[skill] += best.assigned[skill];
            }

            return new EquipmentSkillPoints(best.assigned, total);
        }

        private void searchGroup(int groupIndex, SkillPointState state) {
            if (groupIndex == groupOrders.size()) {
                SkillPointState finished = new SkillPointState(state);
                negativeBonus.forEach(item -> finished.equip(item, true));
                for (ItemSkillPoints item : lastItems) {
                    // These are not affected by each other
                    Arrays.fill(finished.required, 0);
                    finished.equip(item, false);
                }

                if (finished.isBetterThan(best)) {
                    best = finished;
                }
                return;
            }

            for (List<ItemSkillPoints> order : groupOrders.get(groupIndex)) {
                SkillPointState next = new SkillPointState(state);
                if (equipIfBetter(next, order)) {
                    searchGroup(groupIndex + 1, next);
                }
            }
        }

        private boolean equipIfBetter(SkillPointState state, List<ItemSkillPoints> order) {
            for (ItemSkillPoints item : order) {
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
        private static List<List<ItemSkillPoints>> groupByDependency(List<ItemSkillPoints> items) {
            Set<Integer> visited = new HashSet<>();
            List<Integer> finished = new ArrayList<>();
            for (int i = 0; i < items.size(); i++) {
                visitHelped(i, items, visited, finished);
            }

            Set<Integer> assigned = new HashSet<>();
            List<List<ItemSkillPoints>> groups = new ArrayList<>();
            for (int item : finished.reversed()) {
                List<ItemSkillPoints> group = new ArrayList<>();
                addHelpers(item, items, assigned, group);
                if (!group.isEmpty()) {
                    groups.add(group);
                }
            }
            return groups;
        }

        private static void visitHelped(
                int item, List<ItemSkillPoints> items, Set<Integer> visited, List<Integer> finished) {
            if (!visited.add(item)) return;

            for (int other = 0; other < items.size(); other++) {
                if (canHelp(items.get(item), items.get(other))) {
                    visitHelped(other, items, visited, finished);
                }
            }
            finished.add(item);
        }

        private static void addHelpers(
                int item, List<ItemSkillPoints> items, Set<Integer> assigned, List<ItemSkillPoints> group) {
            if (!assigned.add(item)) return;

            group.add(items.get(item));
            for (int other = 0; other < items.size(); other++) {
                if (canHelp(items.get(other), items.get(item))) {
                    addHelpers(other, items, assigned, group);
                }
            }
        }

        private static boolean canHelp(ItemSkillPoints from, ItemSkillPoints to) {
            return IntStream.range(0, SKILL_COUNT)
                    .filter(skill ->
                            from.requirements().get(skill) < to.requirements().get(skill)
                                    || to.bonuses().get(skill) < 0)
                    .anyMatch(skill -> from.bonuses().get(skill) > 0
                            || from.setInfo().stream()
                                    .flatMap(setInfo -> setInfo.bonuses().values().stream())
                                    .map(ItemSkillPoints::getSetBonuses)
                                    .anyMatch(bonuses -> bonuses.get(skill) > 0));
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

        private void equip(ItemSkillPoints item, boolean addBonuses) {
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
