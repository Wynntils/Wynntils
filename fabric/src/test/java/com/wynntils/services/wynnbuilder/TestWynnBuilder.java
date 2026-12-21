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
import com.wynntils.models.elements.type.Element;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.gear.type.GearRequirements;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.gear.type.SetBonus;
import com.wynntils.models.gear.type.SetInfo;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.profession.type.CraftedItemType;
import com.wynntils.models.stats.type.DamageType;
import com.wynntils.models.stats.type.SkillStatType;
import com.wynntils.models.stats.type.StatActualValue;
import com.wynntils.models.stats.type.StatUnit;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAbility;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderEquipment;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemSkillPoints;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

// Skill points are always in the order strength, dexterity, intelligence, defence, agility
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
    public void customItem_roundTrips() {
        for (CraftedGearItem item : List.of(customWand("Mage's Wänd \u2764"), customHelmet())) {
            List<Boolean> bits = WynnBuilderCustomItemCodec.encode(new WynnBuilderCustomItem(item, false));
            WynnBuilderCustomItem decoded = decodeCustomItem(bits).orElseThrow();

            Assertions.assertFalse(decoded.craftedTier());
            Assertions.assertEquals(item.getName(), decoded.item().getName());
            Assertions.assertEquals(item.getGearType(), decoded.item().getGearType());
            Assertions.assertEquals(item.getAttackSpeed(), decoded.item().getAttackSpeed());
            Assertions.assertEquals(item.getDamages(), decoded.item().getDamages());
            Assertions.assertEquals(item.getHealth(), decoded.item().getHealth());
            Assertions.assertEquals(item.getDefences(), decoded.item().getDefences());
            Assertions.assertEquals(item.getRequirements(), decoded.item().getRequirements());
            Assertions.assertEquals(item.getIdentifications(), decoded.item().getIdentifications());
            Assertions.assertEquals(item.getDurability(), decoded.item().getDurability());
            // One of the three slots is already used by a powder, which is included in the damage or defences
            Assertions.assertEquals(2, decoded.item().getPowderSlots());
            Assertions.assertEquals(List.of(), decoded.item().getPowders());
        }
    }

    @Test
    public void customItem_withoutType_isNotDecoded() {
        // Two characters, which is enough for the 9 bits before the first field, but not for any field
        Assertions.assertEquals(Optional.empty(), decodeCustomItem(Collections.nCopies(12, false)));
    }

    @Test
    public void bootstring_matchesWynnBuilder() {
        // Created by WynnBuilder
        Map<String, String> encodedTexts = Map.of(
                "Crafted Wand", "CraftedWand-P6",
                "100-150", "100-150-",
                "❤ Ünï", "n-31spX1pyzc",
                "Mage's Wand", "MagesWand-K5t2");

        encodedTexts.forEach((text, encoded) -> {
            Assertions.assertEquals(encoded, WynnBuilderBootstring.encode(text));
            Assertions.assertEquals(text, WynnBuilderBootstring.decode(encoded));
        });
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

    @Test
    public void skillPoints_useBestEquipOrder() {
        SkillStatType agility = new SkillStatType("", "", "", "", StatUnit.RAW, Skill.AGILITY);
        SetInfo set = new SetInfo("Set", "Set", Map.of(2, new SetBonus(List.of(), Map.of(agility, 7))), List.of());
        // The helmet has to be equipped first, since its dexterity is worth more than the strength from the ring
        WynnBuilderItemSkillPoints helmet = item(List.of(50, 0, 0, 0, 0), List.of(0, 10, 0, 0, 0), null);
        WynnBuilderItemSkillPoints ring = item(List.of(0, 10, 0, 0, 0), List.of(8, 0, 0, 0, 0), set);
        WynnBuilderItemSkillPoints bracelet = item(List.of(0, 0, 0, 0, 0), List.of(0, 0, -5, 0, 0), set);
        WynnBuilderItemSkillPoints weapon = item(List.of(0, 0, 20, 0, 0), List.of(0, 0, 3, 0, 0), null);

        WynnBuilderSkillPoints skillPoints = WynnBuilderSkillPoints.calculate(List.of(helmet, ring, bracelet), weapon);

        Assertions.assertArrayEquals(
                new int[] {
                    50, // Strength, required by the helmet
                    0, // Dexterity, the ring gets it from the helmet
                    25, // Intelligence, 20 required by the weapon and 5 lost to the bracelet
                    0, // Defence
                    0 // Agility
                },
                skillPoints.assigned());
        Assertions.assertArrayEquals(
                new int[] {
                    58, // Strength, 50 assigned and 8 from the ring
                    10, // Dexterity, from the helmet
                    23, // Intelligence, 25 assigned, -5 from the bracelet, and 3 from the weapon
                    0, // Defence
                    7 // Agility, from the set bonus
                },
                skillPoints.total());
    }

    @Test
    public void skillPoints_useSameOrderAsWynnBuilderForTies() {
        // Equipping the first item or the last item first both needs 15 points, and WynnBuilder picks the latter
        WynnBuilderItemSkillPoints helmet = item(List.of(10, 0, 0, 0, 0), List.of(0, 5, 5, 0, 0), null);
        WynnBuilderItemSkillPoints ring = item(List.of(0, 10, 0, 0, 0), List.of(4, 0, 4, 0, 0), null);
        WynnBuilderItemSkillPoints bracelet = item(List.of(0, 0, 10, 0, 0), List.of(5, 5, 0, 0, 0), null);

        WynnBuilderSkillPoints skillPoints =
                WynnBuilderSkillPoints.calculate(List.of(helmet, ring, bracelet), WynnBuilderItemSkillPoints.EMPTY);

        Assertions.assertArrayEquals(
                new int[] {
                    5, // Strength, the helmet needs 10 and gets 5 from the bracelet
                    0, // Dexterity, the ring needs 10 and gets 5 each from the bracelet and helmet
                    10, // Intelligence, required by the bracelet
                    0, // Defence
                    0 // Agility
                },
                skillPoints.assigned());
    }

    @Test
    public void skillPoints_ignoreCraftedBonusesForRequirements() {
        // The ring gives enough dexterity for the helmet, but can't be used for it since it is crafted
        WynnBuilderItemSkillPoints helmet = item(List.of(0, 10, 0, 0, 0), List.of(5, 0, 0, 0, 0), null);
        WynnBuilderItemSkillPoints ring = new WynnBuilderItemSkillPoints(
                List.of(8, 0, 0, 0, 0), List.of(0, 12, -3, 0, 0), Optional.empty(), true);

        WynnBuilderSkillPoints skillPoints =
                WynnBuilderSkillPoints.calculate(List.of(ring, helmet), WynnBuilderItemSkillPoints.EMPTY);

        Assertions.assertArrayEquals(
                new int[] {
                    3, // Strength, the ring needs 8 and gets 5 from the helmet
                    10, // Dexterity, required by the helmet
                    0, // Intelligence
                    0, // Defence
                    0 // Agility
                },
                skillPoints.assigned());
        Assertions.assertArrayEquals(
                new int[] {
                    8, // Strength, 3 assigned and 5 from the helmet
                    22, // Dexterity, 10 assigned and 12 from the ring
                    -3, // Intelligence, from the ring
                    0, // Defence
                    0 // Agility
                },
                skillPoints.total());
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

    // Crafted with a Rayscorched Plating
    private static CraftedGearItem customHelmet() {
        return new CraftedGearItem(
                "Helmet",
                GearType.HELMET,
                0, // Dps
                4265, // Health
                new CappedValue(620, 620), // Durability
                null,
                List.of(),
                List.of(Pair.of(Element.AIR, -7), Pair.of(Element.EARTH, 29)),
                new GearRequirements(
                        119, // Level
                        Optional.empty(),
                        List.of(Pair.of(Skill.DEFENCE, 35)),
                        Optional.empty()),
                null,
                // The spell costs 10% more, which is negative in Wynntils
                List.of(stat("rawDefence", 7), stat("rawHealth", 1275), stat("2ndSpellCost", -10)),
                3, // Powder slots
                List.of(Pair.of(Powder.EARTH, 6)),
                0); // Current page
    }

    private static StatActualValue stat(String apiName, int value) {
        return new StatActualValue(Models.Stat.fromApiName(apiName), value, RangedValue.NONE, false);
    }

    private static Optional<WynnBuilderCustomItem> decodeCustomItem(List<Boolean> bits) {
        WynnBuilderBitWriter writer = new WynnBuilderBitWriter();
        writer.writeAll(bits);
        return WynnBuilderCustomItemCodec.decode(new WynnBuilderBitReader(writer.toHash()), bits.size());
    }

    private static WynnBuilderItemSkillPoints item(List<Integer> requirements, List<Integer> bonuses, SetInfo setInfo) {
        return new WynnBuilderItemSkillPoints(requirements, bonuses, Optional.ofNullable(setInfo), false);
    }
}
