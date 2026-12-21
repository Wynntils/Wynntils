/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Models;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.gear.type.GearRequirements;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.profession.type.CraftedItemType;
import com.wynntils.models.stats.type.DamageType;
import com.wynntils.models.stats.type.StatActualValue;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAbility;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderEquipment;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class TestWynnBuilder {
    @BeforeAll
    public static void setup() {
        WynntilsMod.setupTestEnv();
    }

    @Test
    public void olderVersions_applyChanges() {
        // The numbers used as keys are ids, and null is used for ids that didn't exist yet
        JsonArray versions = JsonParser.parseString("""
                [
                    {"constants": {"maxLevel": 106}, "recipes": {"1": null}, "abilities": {"mage": {"2": null}}},
                    {"ingredients": {"5": "Old Name"}, "recipes": {"2": "Wand-1-3"}},
                    {
                        "constants": {"maxLevel": 121, "itemIdBits": 13},
                        "ingredients": {"5": "New Name"},
                        "recipes": {"1": "Ring-113-115"},
                        "aspects": {"mage": {"3": "Aspect"}},
                        "abilities": {"mage": {
                            "1": {"name": "Root", "parents": []},
                            "2": {"name": "Child", "parents": [1]}
                        }}
                    }
                ]
                """).getAsJsonArray();

        WynnBuilderData latest = WynnBuilderData.fromJson(versions, 2);
        WynnBuilderData oldest = WynnBuilderData.fromJson(versions, 0);

        Assertions.assertTrue(latest.isLatest());
        Assertions.assertEquals(121, latest.getConstants().maxLevel());
        Assertions.assertEquals(Optional.of("New Name"), latest.getIngredientName(5));
        Assertions.assertEquals(
                Optional.of(new WynnBuilderData.Recipe(CraftedItemType.RING, 113, 115)), latest.getRecipe(1));
        Assertions.assertEquals(Optional.of(3), latest.getAspectId(ClassType.MAGE, "Aspect"));
        Assertions.assertEquals(
                2, latest.getAbilityTree(ClassType.MAGE).getAbilities().size());

        WynnBuilderCustomItem wand = new WynnBuilderCustomItem(customWand("Wand"), false);
        Assertions.assertEquals(ClassType.MAGE, latest.getClassType(WynnBuilderEquipment.custom(Optional.of(wand))));
        Assertions.assertEquals(ClassType.NONE, latest.getClassType(WynnBuilderEquipment.custom(Optional.empty())));

        Assertions.assertFalse(oldest.isLatest());
        Assertions.assertEquals(106, oldest.getConstants().maxLevel());
        Assertions.assertEquals(13, oldest.getConstants().itemIdBits());
        Assertions.assertEquals(Optional.of("Old Name"), oldest.getIngredientName(5));
        Assertions.assertEquals(Optional.empty(), oldest.getRecipe(1));
        Assertions.assertEquals(
                Optional.of(new WynnBuilderData.Recipe(CraftedItemType.WAND, 1, 3)), oldest.getRecipe(2));
        Assertions.assertEquals(
                1, oldest.getAbilityTree(ClassType.MAGE).getAbilities().size());
    }

    @Test
    public void abilityTree_roundTrips() {
        // Ability 4 can be reached from both 2 and 3, but is only stored once
        WynnBuilderAbilityTree tree = new WynnBuilderAbilityTree(List.of(
                new WynnBuilderAbility(1, "Root", List.of()),
                new WynnBuilderAbility(2, "Left", List.of(1)),
                new WynnBuilderAbility(3, "Right", List.of(1)),
                new WynnBuilderAbility(4, "Shared", List.of(2, 3)),
                new WynnBuilderAbility(5, "End", List.of(4))));

        List<Boolean> bits = tree.encode(Set.of(1, 3, 4));

        Assertions.assertEquals(
                List.of(
                        false, // Left
                        true, // Right
                        true, // Shared
                        false), // End
                bits);
        Assertions.assertEquals(
                List.of("Root", "Right", "Shared"),
                tree.decode(bits).stream().map(WynnBuilderAbility::name).toList());
        Assertions.assertEquals(List.of(), tree.decode(List.of()));
        Assertions.assertThrows(IllegalArgumentException.class, () -> tree.decode(List.of(true)));
    }

    // Crafted with a Sliver of Sunrise
    private static CraftedGearItem customWand(String name) {
        return new CraftedGearItem(
                name,
                GearType.WAND,
                0, // Dps
                0, // Health
                new CappedValue(610, 610), // Durability
                GearAttackSpeed.FAST,
                List.of(
                        Pair.of(DamageType.NEUTRAL, RangedValue.of(73, 90)),
                        Pair.of(DamageType.EARTH, RangedValue.of(74, 90))),
                List.of(),
                new GearRequirements(
                        105, // Level
                        Optional.of(ClassType.MAGE),
                        List.of(
                                Pair.of(Skill.STRENGTH, 5),
                                Pair.of(Skill.DEXTERITY, 14),
                                Pair.of(Skill.INTELLIGENCE, 5),
                                Pair.of(Skill.DEFENCE, 14),
                                Pair.of(Skill.AGILITY, 5)),
                        Optional.empty()),
                null,
                List.of(stat("fireDamage", 12), stat("thunderDamage", 13), stat("elementalDefence", 7)),
                3, // Powder slots
                List.of(Pair.of(Powder.EARTH, 6)),
                0); // Current page
    }

    private static StatActualValue stat(String apiName, int value) {
        return new StatActualValue(Models.Stat.fromApiName(apiName), value, RangedValue.NONE, false);
    }
}
