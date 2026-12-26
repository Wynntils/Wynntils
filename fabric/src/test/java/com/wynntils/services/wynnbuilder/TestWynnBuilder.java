/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Models;
import com.wynntils.core.json.JsonManager;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.character.type.SavableGear;
import com.wynntils.models.character.type.SavableSkillPointSet;
import com.wynntils.models.elements.type.Element;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.gear.type.GearRequirements;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.gear.type.SetBonus;
import com.wynntils.models.gear.type.SetInfo;
import com.wynntils.models.items.encoding.type.EncodingSettings;
import com.wynntils.models.items.encoding.type.ItemType;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.profession.type.CraftedItemType;
import com.wynntils.models.stats.type.DamageType;
import com.wynntils.models.stats.type.SkillStatType;
import com.wynntils.models.stats.type.StatActualValue;
import com.wynntils.models.stats.type.StatUnit;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.services.loadout.type.LoadoutType;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAbility;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAspect;
import com.wynntils.services.wynnbuilder.type.WynnBuilderBuild;
import com.wynntils.services.wynnbuilder.type.WynnBuilderConstants;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCraft;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItemField;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItemFieldType;
import com.wynntils.services.wynnbuilder.type.WynnBuilderEquipment;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemKind;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemSkillPoints;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

// Skill points are always in the order strength, dexterity, intelligence, defence, agility
public class TestWynnBuilder {
    // The constants of WynnBuilder version 2.2.7.0
    private static final WynnBuilderConstants CONSTANTS =
            new WynnBuilderConstants(13, 14, 8, 12, 7, 121, 5, 5, 2, 7, 6, 2);
    private static final List<WynnBuilderCustomItemField> CUSTOM_ITEM_FIELDS = Stream.of(
                    customItemFields(
                            WynnBuilderCustomItemFieldType.TEXT, List.of("name", "nDam", "eDam", "durability")),
                    customItemFields(
                            WynnBuilderCustomItemFieldType.NUMBER,
                            List.of(
                                    "slots",
                                    "hp",
                                    "aDef",
                                    "eDef",
                                    "lvl",
                                    "strReq",
                                    "dexReq",
                                    "intReq",
                                    "defReq",
                                    "agiReq",
                                    "rawDefence")),
                    customItemFields(
                            WynnBuilderCustomItemFieldType.RANGE,
                            List.of("rawHealth", "fireDamage", "thunderDamage", "2ndSpellCost", "elementalDefence")),
                    List.of(
                            new WynnBuilderCustomItemField(
                                    "tier", WynnBuilderCustomItemFieldType.ENUM, List.of("Normal", "Crafted")),
                            new WynnBuilderCustomItemField(
                                    "type", WynnBuilderCustomItemFieldType.ENUM, List.of("Helmet", "Wand", "Potion")),
                            new WynnBuilderCustomItemField(
                                    "atkSpd",
                                    WynnBuilderCustomItemFieldType.ENUM,
                                    Arrays.stream(GearAttackSpeed.values())
                                            .map(Enum::name)
                                            .toList())))
            .flatMap(List::stream)
            .toList();

    private static final WynnBuilderCraft CRAFTED_WAND = new WynnBuilderCraft(
            713, // Wand-117-119
            List.of(
                    4000, // No ingredient
                    5, // Arcane Anomaly
                    6, // Bamboo
                    35, // Crawler Sludge
                    4001, // Earth Powder I, the first powder
                    4035), // Air Powder VII, the last powder
            List.of(1, 3), // Material tiers
            GearAttackSpeed.FAST);

    @BeforeAll
    public static void setup() {
        WynntilsMod.setupTestEnv();
    }

    @Test
    public void realLink_roundTrips() {
        String hash = "Cb000000000000006e00000WS1m010";

        WynnBuilderBuild build = WynnBuilderCodec.decode(hash, CONSTANTS, CUSTOM_ITEM_FIELDS);

        Assertions.assertEquals(37, WynnBuilderCodec.decodeVersion(hash)); // 2.2.7.0
        // The second ring
        Assertions.assertEquals(
                WynnBuilderItemKind.NORMAL, build.equipment().get(5).kind());
        Assertions.assertEquals(WynnBuilderItemKind.NORMAL, build.weapon().kind());
        Assertions.assertEquals(
                7, // All slots except the second ring and the weapon
                build.equipment().stream()
                        .filter(WynnBuilderEquipment.EMPTY::equals)
                        .count());
        Assertions.assertEquals(121, build.level()); // The max level
        Assertions.assertEquals(hash, WynnBuilderCodec.encode(build, CONSTANTS, CUSTOM_ITEM_FIELDS));
    }

    @Test
    public void fullBuild_roundTrips() {
        List<Pair<Powder, Integer>> powders = List.of(
                Pair.of(Powder.AIR, 6),
                Pair.of(Powder.AIR, 6),
                Pair.of(Powder.EARTH, 6),
                Pair.of(Powder.EARTH, 7),
                Pair.of(Powder.FIRE, 1));
        WynnBuilderBuild build = new WynnBuilderBuild(
                37, // Version 2.2.7.0
                List.of(
                        WynnBuilderEquipment.normal(8190), // Helmet, not a real item, but the highest possible id
                        WynnBuilderEquipment.normal(0), // Chestplate, Dondasch, which has the lowest id
                        WynnBuilderEquipment.EMPTY, // Leggings
                        WynnBuilderEquipment.normal(1709), // Boots, Moontower
                        WynnBuilderEquipment.normal(1282), // First ring, Moon Pool Circlet
                        WynnBuilderEquipment.EMPTY, // Second ring
                        WynnBuilderEquipment.normal(1284), // Bracelet, Prowess
                        WynnBuilderEquipment.normal(3709), // Necklace, Xebec
                        WynnBuilderEquipment.normal(5134)), // Weapon, Abyssopelagic
                // Helmet, chestplate, leggings, boots, weapon
                List.of(List.of(), List.of(), List.of(), List.of(Pair.of(Powder.WATER, 4)), powders),
                List.of(
                        Optional.of(255), // First weapon tome, not a real tome, but the highest possible id
                        Optional.empty(),
                        Optional.of(0), // First armour tome, with the lowest id
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(40), // Guild tome, Sadist's Tome of Allegiance
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(102)), // Second mob xp tome, Tome of Remedial Expertise III
                List.of(
                        Optional.empty(), // Strength
                        Optional.of(-12), // Dexterity, not possible in game, but links can contain it
                        Optional.of(100), // Intelligence
                        Optional.of(0), // Defence
                        Optional.empty()), // Agility
                110, // Level
                List.of(
                        Optional.of(new WynnBuilderAspect(31, 4)), // Not a real aspect, but the highest id and tier
                        Optional.empty(),
                        Optional.of(new WynnBuilderAspect(0, 1)), // Lowest id and tier
                        Optional.empty(),
                        Optional.empty()),
                List.of());

        WynnBuilderBuild decoded = WynnBuilderCodec.decode(
                WynnBuilderCodec.encode(build, CONSTANTS, CUSTOM_ITEM_FIELDS), CONSTANTS, CUSTOM_ITEM_FIELDS);

        Assertions.assertEquals(build.equipment(), decoded.equipment());
        Assertions.assertEquals(build.powders(), decoded.powders());
        Assertions.assertEquals(build.tomes(), decoded.tomes());
        Assertions.assertEquals(build.skillPoints(), decoded.skillPoints());
        Assertions.assertEquals(build.level(), decoded.level());
        Assertions.assertEquals(build.aspects(), decoded.aspects());
    }

    @Test
    public void craftedItems_areDecoded() {
        // Created by WynnBuilder, with a crafted helmet, chestplate, both rings, and necklace
        String hash =
                "CUG4OaSOWnGpuR8Qid81Y0Za33C6Q6V3HZ0590S2mQ5H0+2+YWYWYWYWoaY441uBuB2A2A2A2AJAI0OOY0y5y51515151bF59WDDRu1Y20X10lTwNpkm-vEJPynNQYY0";

        WynnBuilderBuild build = WynnBuilderCodec.decode(hash, CONSTANTS, CUSTOM_ITEM_FIELDS);

        Assertions.assertEquals(
                List.of(
                        WynnBuilderItemKind.CRAFTED, // Helmet
                        WynnBuilderItemKind.CRAFTED, // Chestplate
                        WynnBuilderItemKind.NORMAL, // Leggings
                        WynnBuilderItemKind.NORMAL, // Boots
                        WynnBuilderItemKind.CRAFTED, // First ring
                        WynnBuilderItemKind.CRAFTED, // Second ring
                        WynnBuilderItemKind.NORMAL, // Bracelet
                        WynnBuilderItemKind.CRAFTED, // Necklace
                        WynnBuilderItemKind.NORMAL), // Weapon
                build.equipment().stream().map(WynnBuilderEquipment::kind).toList());
        Assertions.assertEquals(
                new WynnBuilderCraft(
                        635, // Helmet-117-119
                        List.of(
                                582, // Decaying Heart
                                391, // Bob's Tear
                                792, // Negative Rafflesia
                                820, // Antler Fragment
                                446, // Hellish Cinders
                                418), // Enhanced Behaviour Microchip
                        List.of(3, 3), // Material tiers
                        GearAttackSpeed.NORMAL),
                build.equipment().getFirst().craft());
        Assertions.assertEquals(hash, WynnBuilderCodec.encode(build, CONSTANTS, CUSTOM_ITEM_FIELDS));

        // The same link, but with crafted item version 3 instead of 2 for the helmet
        String newerHash = hash.replaceFirst("CUG4", "CUG6");
        Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> WynnBuilderCodec.decode(newerHash, CONSTANTS, CUSTOM_ITEM_FIELDS));
    }

    @Test
    public void craftedWeapon_roundTrips() {
        WynnBuilderEquipment weapon = WynnBuilderEquipment.crafted(CRAFTED_WAND);
        List<WynnBuilderEquipment> equipment =
                new ArrayList<>(Collections.nCopies(WynnBuilderBuild.EQUIPMENT_SLOTS, WynnBuilderEquipment.EMPTY));
        equipment.set(WynnBuilderBuild.WEAPON_SLOT, weapon);
        // Helmet, chestplate, leggings, boots, weapon
        List<List<Pair<Powder, Integer>>> powders =
                List.of(List.of(), List.of(), List.of(), List.of(), List.of(Pair.of(Powder.AIR, 7)));
        WynnBuilderBuild build = new WynnBuilderBuild(
                37, // Version 2.2.7.0
                equipment,
                powders,
                Collections.nCopies(14, Optional.empty()), // Tomes
                Collections.nCopies(5, Optional.empty()), // Skill points
                121, // Level
                Collections.nCopies(5, Optional.empty()), // Aspects
                List.of());

        WynnBuilderBuild decoded = WynnBuilderCodec.decode(
                WynnBuilderCodec.encode(build, CONSTANTS, CUSTOM_ITEM_FIELDS), CONSTANTS, CUSTOM_ITEM_FIELDS);

        Assertions.assertEquals(equipment, decoded.equipment());
        Assertions.assertEquals(powders, decoded.powders());
    }

    @Test
    public void savedGear_keepsRecipe() {
        SavableGear gear = new SavableGear("encoded", "Crafted Wand", ItemType.CRAFTED_GEAR, CRAFTED_WAND);

        Assertions.assertEquals(gear, JsonManager.GSON.fromJson(JsonManager.GSON.toJson(gear), SavableGear.class));
        // Saved before recipes were stored
        Assertions.assertEquals(
                new SavableGear("encoded", "Warp"),
                JsonManager.GSON.fromJson(
                        "{\"encoded\": \"encoded\", \"itemName\": \"Warp\", \"itemType\": \"GEAR\"}",
                        SavableGear.class));
    }

    @Test
    public void malformedLinks_areRejected() {
        // The older, text based format
        Assertions.assertFalse(WynnBuilderCodec.isBinaryFormat("10_0P-0000"));
        // Ends before the version
        Assertions.assertThrows(IllegalArgumentException.class, () -> WynnBuilderCodec.decodeVersion("C"));
        // Ends in the middle of the leggings
        Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> WynnBuilderCodec.decode("Cb0000000", CONSTANTS, CUSTOM_ITEM_FIELDS));
        // Contains a character that isn't used by the format
        Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> WynnBuilderCodec.decode("Cb00000_0000", CONSTANTS, CUSTOM_ITEM_FIELDS));
    }

    @Test
    public void links_areRecognized() {
        for (String link : List.of(
                "https://wynnbuilder.github.io/builder/#Cb00+-",
                " wynnbuilder.github.io/builder/#Cb00+-\n",
                "http://wynnbuilder.github.io/#Cb00+-",
                "https://wynnbuilder.github.io/builder/index.html?v=18#Cb00+-",
                "https://wynnbuilder-beta.github.io/builder/#Cb00+-",
                "https://hppeng-wynn.github.io/builder?v=13#Cb00+-",
                "https://wynnbuilder.github.io/builder/#Cb00+-\n> Wynnbuilder build:\n> Warp []\n> (Has Tomes)")) {
            Assertions.assertEquals(Optional.of("Cb00+-"), WynnBuilderService.getHash(link), link);
        }

        for (String link : List.of(
                "",
                "Cb00+-",
                "https://wynnbuilder.github.io/builder/",
                "https://wynnbuilder.github.io/crafter/#1",
                "https://wynnbuilder.github.io/builder/#Cb00$",
                "https://example.com/?https://wynnbuilder.github.io/builder/#Cb00+-")) {
            Assertions.assertEquals(Optional.empty(), WynnBuilderService.getHash(link), link);
        }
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
    public void loadoutWithoutWeaponOrClass_isNotExported() {
        JsonArray versions = JsonParser.parseString("[{}]").getAsJsonArray();
        SavableSkillPointSet skillPoints = new SavableSkillPointSet(new int[] {1, 2, 3, 4, 5});
        Loadout loadout = new Loadout("Loadout", LoadoutType.SKILL_POINT, skillPoints, null, null, null, false);

        Assertions.assertTrue(WynnBuilderConverter.toWynnBuilderBuild(loadout, WynnBuilderData.fromJson(versions, 0))
                .hasError());
    }

    @Test
    public void itemInWrongSlot_isExportedInCorrectSlot() {
        JsonArray versions = JsonParser.parseString("""
                [{
                    "constants": {"maxLevel": 121, "aspectSlots": 5},
                    "aspects": {},
                    "abilities": {"mage": {"1": {"name": "Root", "parents": []}}}
                }]
                """).getAsJsonArray();
        String encodedWand = Models.ItemEncoding.encodeItem(
                        customWand("Wand", List.of()), new EncodingSettings(true, true))
                .getValue()
                .toBase64String();
        SavableSkillPointSet skillPoints = new SavableSkillPointSet(
                new int[] {0, 0, 0, 0, 0},
                null,
                List.of(),
                List.of(new SavableGear(encodedWand, "Wand", ItemType.CRAFTED_GEAR)));
        Loadout loadout = new Loadout("Loadout", LoadoutType.SKILL_POINT, skillPoints, null, null, null, false);

        WynnBuilderBuild build = WynnBuilderConverter.toWynnBuilderBuild(loadout, WynnBuilderData.fromJson(versions, 0))
                .getValue()
                .value();

        // The first ring, which is where the wand was saved
        Assertions.assertEquals(WynnBuilderEquipment.EMPTY, build.equipment().get(4));
        Assertions.assertEquals(WynnBuilderItemKind.CUSTOM, build.weapon().kind());
        Assertions.assertEquals(105, build.level()); // The level of the wand
    }

    @Test
    public void customItem_roundTrips() {
        for (CraftedGearItem item : List.of(customWand("Mage's Wänd \u2764"), customHelmet())) {
            List<Boolean> bits =
                    WynnBuilderCustomItemCodec.encode(new WynnBuilderCustomItem(item, false), CUSTOM_ITEM_FIELDS);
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
        WynnBuilderBitWriter writer = new WynnBuilderBitWriter();
        writer.writeFlag(false);
        writer.write(2, 7); // Version
        writer.write(0, 4); // Fills the second character, which isn't enough for any field

        Assertions.assertEquals(Optional.empty(), decodeCustomItem(writer.getBits()));
    }

    @Test
    public void customItem_withUnknownVersion_isSkipped() {
        List<Boolean> bits = new ArrayList<>(WynnBuilderCustomItemCodec.encode(
                new WynnBuilderCustomItem(customHelmet(), false), CUSTOM_ITEM_FIELDS));
        bits.set(1, true); // Version 3 instead of 2
        WynnBuilderBitWriter writer = new WynnBuilderBitWriter();
        writer.writeAll(bits);
        writer.write(42, 6);
        WynnBuilderBitReader reader = new WynnBuilderBitReader(writer.toHash());

        Assertions.assertEquals(
                Optional.empty(), WynnBuilderCustomItemCodec.decode(reader, bits.size(), CUSTOM_ITEM_FIELDS));
        // Everything after the item can still be read
        Assertions.assertEquals(42, reader.read(6));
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
        // The root is always unlocked in WynnBuilder, which needs the bits of its children even if there is no tree
        Assertions.assertEquals(List.of(false, false), tree.encode(Set.of()));
        Assertions.assertEquals(List.of(), tree.decode(List.of()));
        Assertions.assertThrows(IllegalArgumentException.class, () -> tree.decode(List.of(true)));
    }

    @Test
    public void abilityNames_matchDespiteDifferentSpelling() {
        List<String> names = List.of("Cheaper Bash", "Cheaper Bash II", "Spear Proficiency I");

        Assertions.assertEquals(
                Optional.of("Cheaper Bash"), WynnBuilderConverter.findAbilityName("Cheaper Bash I", names));
        Assertions.assertEquals(
                Optional.of("Cheaper Bash II"), WynnBuilderConverter.findAbilityName("Cheaper Bash II", names));
        Assertions.assertEquals(
                Optional.of("Spear Proficiency I"), WynnBuilderConverter.findAbilityName("Spear Proficiency 1", names));
        Assertions.assertEquals(Optional.empty(), WynnBuilderConverter.findAbilityName("Bash", names));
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
        return customWand(
                name, List.of(stat("fireDamage", 12), stat("thunderDamage", 13), stat("elementalDefence", 7)));
    }

    private static CraftedGearItem customWand(String name, List<StatActualValue> identifications) {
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
                identifications,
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

    private static List<WynnBuilderCustomItemField> customItemFields(
            WynnBuilderCustomItemFieldType type, List<String> names) {
        return names.stream()
                .map(name -> new WynnBuilderCustomItemField(name, type, List.of()))
                .toList();
    }

    private static Optional<WynnBuilderCustomItem> decodeCustomItem(List<Boolean> bits) {
        WynnBuilderBitWriter writer = new WynnBuilderBitWriter();
        writer.writeAll(bits);
        return WynnBuilderCustomItemCodec.decode(
                new WynnBuilderBitReader(writer.toHash()), bits.size(), CUSTOM_ITEM_FIELDS);
    }

    private static WynnBuilderItemSkillPoints item(List<Integer> requirements, List<Integer> bonuses, SetInfo setInfo) {
        return new WynnBuilderItemSkillPoints(requirements, bonuses, Optional.ofNullable(setInfo), false);
    }
}
