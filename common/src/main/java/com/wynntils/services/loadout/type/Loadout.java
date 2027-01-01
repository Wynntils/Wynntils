/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.loadout.type;

import com.wynntils.core.components.Models;
import com.wynntils.models.abilitytree.type.ArchetypeType;
import com.wynntils.models.abilitytree.type.SavableAbilityTree;
import com.wynntils.models.aspects.type.SavableAspectSet;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.character.type.SavableItem;
import com.wynntils.models.character.type.SavableSkillPointSet;
import com.wynntils.models.character.type.SavableTomeSet;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.properties.LeveledItemProperty;
import com.wynntils.screens.buildloadouts.type.MenuCategory;
import com.wynntils.utils.EncodedByteBuffer;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.type.ErrorOr;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public record Loadout(
        String name,
        LoadoutType type,
        SavableSkillPointSet skillPoints,
        SavableTomeSet tomes,
        SavableAbilityTree abilityTree,
        SavableAspectSet aspects,
        boolean favorited) {
    public boolean hasSkillPoints() {
        return skillPoints != null;
    }

    public boolean hasAbilityTree() {
        return abilityTree != null;
    }

    public boolean hasAspects() {
        return aspects != null;
    }

    public boolean hasTomes() {
        return tomes != null;
    }

    public ClassType getClassType() {
        if (hasAbilityTree()) {
            ClassType atClass = abilityTree.classType();
            if (atClass != null && atClass != ClassType.NONE) {
                return atClass;
            }
        }
        if (hasAspects()) {
            ClassType aspectClass = aspects.classType();
            if (aspectClass != null && aspectClass != ClassType.NONE) {
                return aspectClass;
            }
        }
        return ClassType.NONE;
    }

    public boolean hasClassType() {
        return getClassType() != ClassType.NONE;
    }

    public String getMainArchetype() {
        return hasAbilityTree() ? abilityTree.getMainArchetype() : null;
    }

    public String getMainArchetypeColor() {
        return hasAbilityTree() ? abilityTree.getMainArchetypeColor() : null;
    }

    public int getNodeCount() {
        return hasAbilityTree() ? abilityTree.getNodeCount() : 0;
    }

    public int getAspectCount() {
        return hasAspects() ? aspects.getAspectCount() : 0;
    }

    public int getMaxLevel() {
        return getMaxLevel(true);
    }

    public int getMaxLevel(boolean includeLoanedPoints) {
        int spLevel = hasSkillPoints() ? skillPoints.getMinimumCombatLevel() : 0;
        int atLevel = hasAbilityTree() ? abilityTree.getLevel(includeLoanedPoints) : 0;
        int asLevel = hasAspects() ? aspects.getLevel() : 0;

        return IntStream.of(1, spLevel, atLevel, asLevel, getItemLevel()).max().orElseThrow();
    }

    private int getItemLevel() {
        List<SavableItem> items = new ArrayList<>();
        if (hasSkillPoints()) {
            items.addAll(skillPoints.getGear());
        }
        if (hasTomes()) {
            items.addAll(tomes.getAllTomes());
        }

        return items.stream().mapToInt(Loadout::getItemLevel).max().orElse(0);
    }

    private static int getItemLevel(SavableItem savableItem) {
        // Empty slots are saved without an item
        if (savableItem.encoded() == null || savableItem.encoded().isEmpty()) return 0;

        ErrorOr<WynnItem> errorOrItem = Models.ItemEncoding.decodeItem(
                EncodedByteBuffer.fromBase64String(savableItem.encoded()), savableItem.itemName());
        return !errorOrItem.hasError() && errorOrItem.getValue() instanceof LeveledItemProperty leveledItem
                ? leveledItem.getLevel()
                : 0;
    }

    public int getSkillPointsSum() {
        return hasSkillPoints() ? skillPoints.getSkillPointsSum() : 0;
    }

    public MenuCategory getMenuCategory() {
        return switch (type) {
            case LoadoutType.BUILD -> MenuCategory.BUILD_LOADOUT;
            case LoadoutType.ABILITY_TREE -> MenuCategory.ABILITY_TREE_LOADOUT;
            case LoadoutType.SKILL_POINT -> MenuCategory.SKILL_POINT_LOADOUT;
            case LoadoutType.ASPECT -> MenuCategory.ASPECT_LOADOUT;
        };
    }

    public ArchetypeType getArchetypeType() {
        String archetype = getMainArchetype();
        if (archetype == null || archetype.isEmpty()) return null;

        return ArchetypeType.fromName(archetype);
    }

    public Texture getAspectTexture() {
        return switch (getClassType()) {
            case ClassType.ARCHER -> Texture.ASPECT_ARCHER;
            case ClassType.ASSASSIN -> Texture.ASPECT_ASSASSIN;
            case ClassType.MAGE -> Texture.ASPECT_MAGE;
            case ClassType.SHAMAN -> Texture.ASPECT_SHAMAN;
            case ClassType.WARRIOR -> Texture.ASPECT_WARRIOR;
            default -> null;
        };
    }

    public Texture getFlameTexture() {
        return switch (getClassType()) {
            case ClassType.ARCHER -> Texture.ASPECT_ARCHER_FLAME;
            case ClassType.ASSASSIN -> Texture.ASPECT_ASSASSIN_FLAME;
            case ClassType.MAGE -> Texture.ASPECT_MAGE_FLAME;
            case ClassType.SHAMAN -> Texture.ASPECT_SHAMAN_FLAME;
            case ClassType.WARRIOR -> Texture.ASPECT_WARRIOR_FLAME;
            default -> null;
        };
    }
}
