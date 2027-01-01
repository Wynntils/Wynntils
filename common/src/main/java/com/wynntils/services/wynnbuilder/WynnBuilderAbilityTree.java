/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.wynntils.services.wynnbuilder.type.WynnBuilderAbility;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Trees are stored by walking them depth first from the root, with one bit for each ability that is reached for the
// first time. Only unlocked abilities are walked further, see
// https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/ENCODING.md#7---ability-tree
public final class WynnBuilderAbilityTree {
    private final Map<Integer, WynnBuilderAbility> abilities = new HashMap<>();
    private final Map<Integer, List<WynnBuilderAbility>> children = new HashMap<>();
    private final WynnBuilderAbility root;

    public WynnBuilderAbilityTree(List<WynnBuilderAbility> abilities) {
        WynnBuilderAbility foundRoot = null;
        for (WynnBuilderAbility ability : abilities) {
            this.abilities.put(ability.id(), ability);
            if (ability.parents().isEmpty()) {
                foundRoot = ability;
            }
            for (int parent : ability.parents()) {
                children.computeIfAbsent(parent, key -> new ArrayList<>()).add(ability);
            }
        }

        if (foundRoot == null) {
            throw new IllegalArgumentException("Ability tree has no root");
        }
        this.root = foundRoot;
    }

    public List<WynnBuilderAbility> getAbilities() {
        return List.copyOf(abilities.values());
    }

    public List<WynnBuilderAbility> decode(List<Boolean> bits) {
        List<WynnBuilderAbility> unlocked = new ArrayList<>();
        // Builds without any ability tree have no bits at all
        if (bits.isEmpty()) return unlocked;

        unlocked.add(root);
        decode(root, bits, 0, new HashSet<>(), unlocked);
        return unlocked;
    }

    public List<Boolean> encode(Set<Integer> unlockedIds) {
        List<Boolean> bits = new ArrayList<>();
        encode(root, unlockedIds, new HashSet<>(), bits);
        return bits;
    }

    private int decode(
            WynnBuilderAbility ability,
            List<Boolean> bits,
            int startPosition,
            Set<Integer> seen,
            List<WynnBuilderAbility> unlocked) {
        int position = startPosition;
        for (WynnBuilderAbility child : children.getOrDefault(ability.id(), List.of())) {
            if (!seen.add(child.id())) continue;
            if (position >= bits.size()) throw new IllegalArgumentException("Ability tree is incomplete");

            if (bits.get(position++)) {
                unlocked.add(child);
                position = decode(child, bits, position, seen, unlocked);
            }
        }
        return position;
    }

    private void encode(WynnBuilderAbility ability, Set<Integer> unlockedIds, Set<Integer> seen, List<Boolean> bits) {
        for (WynnBuilderAbility child : children.getOrDefault(ability.id(), List.of())) {
            if (!seen.add(child.id())) continue;

            boolean unlocked = unlockedIds.contains(child.id());
            bits.add(unlocked);
            if (unlocked) {
                encode(child, unlockedIds, seen, bits);
            }
        }
    }
}
