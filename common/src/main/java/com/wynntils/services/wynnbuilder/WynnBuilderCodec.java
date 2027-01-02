/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.wynntils.models.character.EquipmentSkillPoints;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAspect;
import com.wynntils.services.wynnbuilder.type.WynnBuilderBuild;
import com.wynntils.services.wynnbuilder.type.WynnBuilderConstants;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCraft;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItemField;
import com.wynntils.services.wynnbuilder.type.WynnBuilderEquipment;
import com.wynntils.utils.type.Pair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// The format is described in
// https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/ENCODING.md
public final class WynnBuilderCodec {
    // Links where the first character is lower than this use an older, text based format, see
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/ENCODING.md?plain=1#L36-L44
    private static final int BINARY_FORMAT = 12;
    private static final int FORMAT_BITS = 6;
    private static final int VERSION_BITS = 10;

    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/ENCODING.md?plain=1#L54
    // The values are their index in
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/py_script/encoding_gen_const.py#L55
    private static final int KIND_BITS = 2;
    private static final int KIND_NORMAL = 0;
    private static final int KIND_CRAFTED = 1;
    private static final int KIND_CUSTOM = 2;

    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/craft.js#L10-L25
    private static final int CRAFTED_VERSION = 2;
    private static final int CRAFTED_VERSION_BITS = 7;
    private static final int CRAFTED_INGREDIENTS = 6;
    private static final int CRAFTED_INGREDIENT_BITS = 12;
    private static final int CRAFTED_RECIPE_BITS = 12;
    private static final int CRAFTED_MATERIALS = 2;
    private static final int CRAFTED_MATERIAL_TIER_BITS = 3;
    private static final int CRAFTED_ATTACK_SPEED_BITS = 4;

    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/builder/build_encode_decode.js#L191
    private static final int CUSTOM_LENGTH_BITS = 12;

    private static final Powder[] POWDERS = Powder.values();

    public static boolean isBinaryFormat(String hash) {
        return !hash.isEmpty() && WynnBuilderBitReader.DIGITS.indexOf(hash.charAt(0)) == BINARY_FORMAT;
    }

    public static int decodeVersion(String hash) {
        return readVersion(new WynnBuilderBitReader(hash));
    }

    public static WynnBuilderBuild decode(
            String hash, WynnBuilderConstants constants, List<WynnBuilderCustomItemField> customItemFields) {
        WynnBuilderBitReader reader = new WynnBuilderBitReader(hash);
        int version = readVersion(reader);

        List<WynnBuilderEquipment> equipment = new ArrayList<>();
        List<List<Pair<Powder, Integer>>> powders = new ArrayList<>();
        for (int slot = 0; slot < WynnBuilderBuild.EQUIPMENT_SLOTS; slot++) {
            equipment.add(decodeEquipment(reader, constants, customItemFields, slot == WynnBuilderBuild.WEAPON_SLOT));
            if (WynnBuilderBuild.POWDERABLE_SLOTS.contains(slot)) {
                powders.add(reader.readFlag() ? decodePowders(reader, constants) : List.of());
            }
        }

        boolean hasTomes = reader.readFlag();
        List<Optional<Integer>> tomes = new ArrayList<>();
        for (int i = 0; i < constants.tomeSlots(); i++) {
            tomes.add(
                    hasTomes && reader.readFlag()
                            ? Optional.of(reader.read(constants.tomeIdBits()))
                            : Optional.empty());
        }

        boolean automaticSkillPoints = reader.readFlag();
        List<Optional<Integer>> skillPoints = new ArrayList<>();
        for (int i = 0; i < EquipmentSkillPoints.SKILL_COUNT; i++) {
            skillPoints.add(
                    !automaticSkillPoints && reader.readFlag()
                            ? Optional.of(reader.readSigned(constants.skillPointBits()))
                            : Optional.empty());
        }

        int level = reader.readFlag() ? reader.read(constants.levelBits()) : constants.maxLevel();

        boolean hasAspects = reader.readFlag();
        List<Optional<WynnBuilderAspect>> aspects = new ArrayList<>();
        for (int i = 0; i < constants.aspectSlots(); i++) {
            aspects.add(
                    hasAspects && reader.readFlag()
                            ? Optional.of(new WynnBuilderAspect(
                                    reader.read(constants.aspectIdBits()), reader.read(constants.aspectTierBits()) + 1))
                            : Optional.empty());
        }

        return new WynnBuilderBuild(
                version, equipment, powders, tomes, skillPoints, level, aspects, reader.readRemaining());
    }

    public static String encode(
            WynnBuilderBuild build, WynnBuilderConstants constants, List<WynnBuilderCustomItemField> customItemFields) {
        WynnBuilderBitWriter writer = new WynnBuilderBitWriter();
        writer.write(BINARY_FORMAT, FORMAT_BITS);
        writer.write(build.version(), VERSION_BITS);

        for (int slot = 0; slot < WynnBuilderBuild.EQUIPMENT_SLOTS; slot++) {
            WynnBuilderEquipment equipment = build.equipment().get(slot);
            switch (equipment.kind()) {
                // Ids are shifted by one, since 0 is used for empty slots, see
                // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/ENCODING.md?plain=1#L66
                case EMPTY -> encodeNormal(writer, 0, constants);
                case NORMAL -> encodeNormal(writer, equipment.id() + 1, constants);
                case CRAFTED -> encodeCrafted(writer, equipment.craft(), slot == WynnBuilderBuild.WEAPON_SLOT);
                case CUSTOM -> encodeCustom(writer, equipment.customItem().orElseThrow(), customItemFields);
            }

            int powderIndex = WynnBuilderBuild.POWDERABLE_SLOTS.indexOf(slot);
            if (powderIndex != -1) {
                encodePowders(writer, build.powders().get(powderIndex), constants);
            }
        }

        boolean hasTomes = build.tomes().stream().anyMatch(Optional::isPresent);
        writer.writeFlag(hasTomes);
        if (hasTomes) {
            for (Optional<Integer> tome : build.tomes()) {
                writer.writeFlag(tome.isPresent());
                tome.ifPresent(id -> writer.write(id, constants.tomeIdBits()));
            }
        }

        boolean automaticSkillPoints = build.skillPoints().stream().allMatch(Optional::isEmpty);
        writer.writeFlag(automaticSkillPoints);
        if (!automaticSkillPoints) {
            for (Optional<Integer> skillPoint : build.skillPoints()) {
                writer.writeFlag(skillPoint.isPresent());
                skillPoint.ifPresent(points -> writer.writeSigned(points, constants.skillPointBits()));
            }
        }

        boolean customLevel = build.level() != constants.maxLevel();
        writer.writeFlag(customLevel);
        if (customLevel) {
            writer.write(build.level(), constants.levelBits());
        }

        boolean hasAspects = build.aspects().stream().anyMatch(Optional::isPresent);
        writer.writeFlag(hasAspects);
        if (hasAspects) {
            for (Optional<WynnBuilderAspect> aspect : build.aspects()) {
                writer.writeFlag(aspect.isPresent());
                aspect.ifPresent(value -> {
                    writer.write(value.id(), constants.aspectIdBits());
                    writer.write(value.tier() - 1, constants.aspectTierBits());
                });
            }
        }

        writer.writeAll(build.abilityTreeBits());
        return writer.toHash();
    }

    private static int readVersion(WynnBuilderBitReader reader) {
        if (reader.read(FORMAT_BITS) != BINARY_FORMAT) {
            throw new IllegalArgumentException("Unsupported link format");
        }
        return reader.read(VERSION_BITS);
    }

    private static WynnBuilderEquipment decodeEquipment(
            WynnBuilderBitReader reader,
            WynnBuilderConstants constants,
            List<WynnBuilderCustomItemField> customItemFields,
            boolean isWeapon) {
        int kind = reader.read(KIND_BITS);
        return switch (kind) {
            case KIND_NORMAL -> {
                int id = reader.read(constants.itemIdBits());
                yield id == 0 ? WynnBuilderEquipment.EMPTY : WynnBuilderEquipment.normal(id - 1);
            }
            case KIND_CRAFTED -> decodeCrafted(reader, isWeapon);
            case KIND_CUSTOM -> decodeCustom(reader, customItemFields);
            default -> throw new IllegalArgumentException("Unknown equipment kind: " + kind);
        };
    }

    private static void encodeNormal(WynnBuilderBitWriter writer, int id, WynnBuilderConstants constants) {
        writer.write(KIND_NORMAL, KIND_BITS);
        writer.write(id, constants.itemIdBits());
    }

    private static void encodeCrafted(WynnBuilderBitWriter writer, WynnBuilderCraft craft, boolean isWeapon) {
        writer.write(KIND_CRAFTED, KIND_BITS);

        int start = writer.getPosition();
        // Set for the older, text based format
        writer.writeFlag(false);
        writer.write(CRAFTED_VERSION, CRAFTED_VERSION_BITS);
        craft.ingredientIds().forEach(id -> writer.write(id, CRAFTED_INGREDIENT_BITS));
        writer.write(craft.recipeId(), CRAFTED_RECIPE_BITS);
        craft.materialTiers().forEach(tier -> writer.write(tier - 1, CRAFTED_MATERIAL_TIER_BITS));
        if (isWeapon) {
            int attackSpeed = List.of(craft.attackSpeed().craftingSpeeds()).indexOf(craft.attackSpeed());
            writer.write(attackSpeed, CRAFTED_ATTACK_SPEED_BITS);
        }
        writer.write(0, getCraftedPadding(writer.getPosition() - start));
    }

    private static int getCraftedPadding(int length) {
        // A full character is added if the length already is a whole number of characters
        return WynnBuilderBitReader.BITS_PER_CHARACTER - length % WynnBuilderBitReader.BITS_PER_CHARACTER;
    }

    private static WynnBuilderEquipment decodeCrafted(WynnBuilderBitReader reader, boolean isWeapon) {
        int start = reader.getPosition();

        if (reader.readFlag()) throw new IllegalArgumentException("Unsupported crafted item format");
        int version = reader.read(CRAFTED_VERSION_BITS);
        if (version != CRAFTED_VERSION) throw new IllegalArgumentException("Unknown crafted item version: " + version);

        List<Integer> ingredientIds = new ArrayList<>();
        for (int i = 0; i < CRAFTED_INGREDIENTS; i++) {
            ingredientIds.add(reader.read(CRAFTED_INGREDIENT_BITS));
        }

        int recipeId = reader.read(CRAFTED_RECIPE_BITS);

        List<Integer> materialTiers = new ArrayList<>();
        for (int i = 0; i < CRAFTED_MATERIALS; i++) {
            materialTiers.add(reader.read(CRAFTED_MATERIAL_TIER_BITS) + 1);
        }

        GearAttackSpeed attackSpeed = GearAttackSpeed.NORMAL;
        if (isWeapon) {
            GearAttackSpeed[] attackSpeeds = attackSpeed.craftingSpeeds();
            int index = reader.read(CRAFTED_ATTACK_SPEED_BITS);
            if (index >= attackSpeeds.length) throw new IllegalArgumentException("Unknown crafted attack speed");
            attackSpeed = attackSpeeds[index];
        }

        reader.skip(getCraftedPadding(reader.getPosition() - start));

        return WynnBuilderEquipment.crafted(new WynnBuilderCraft(recipeId, ingredientIds, materialTiers, attackSpeed));
    }

    private static void encodeCustom(
            WynnBuilderBitWriter writer,
            WynnBuilderCustomItem customItem,
            List<WynnBuilderCustomItemField> customItemFields) {
        List<Boolean> bits = WynnBuilderCustomItemCodec.encode(customItem, customItemFields);
        writer.write(KIND_CUSTOM, KIND_BITS);
        writer.write(bits.size() / WynnBuilderBitReader.BITS_PER_CHARACTER, CUSTOM_LENGTH_BITS);
        writer.writeAll(bits);
    }

    private static WynnBuilderEquipment decodeCustom(
            WynnBuilderBitReader reader, List<WynnBuilderCustomItemField> customItemFields) {
        int length = reader.read(CUSTOM_LENGTH_BITS) * WynnBuilderBitReader.BITS_PER_CHARACTER;
        return WynnBuilderEquipment.custom(WynnBuilderCustomItemCodec.decode(reader, length, customItemFields));
    }

    private static List<Pair<Powder, Integer>> decodePowders(
            WynnBuilderBitReader reader, WynnBuilderConstants constants) {
        List<Pair<Powder, Integer>> powders = new ArrayList<>();
        Pair<Powder, Integer> powder = decodePowder(reader, constants);

        while (true) {
            powders.add(powder);

            boolean repeatPowder = !reader.readFlag();
            if (repeatPowder) continue;

            boolean repeatTier = !reader.readFlag();
            if (repeatTier) {
                int offset = reader.read(constants.powderWrapBits()) + 1;
                powder = Pair.of(POWDERS[(powder.a().ordinal() + offset) % POWDERS.length], powder.b());
                continue;
            }

            boolean lastPowder = reader.readFlag();
            if (lastPowder) return powders;

            powder = decodePowder(reader, constants);
        }
    }

    private static Pair<Powder, Integer> decodePowder(WynnBuilderBitReader reader, WynnBuilderConstants constants) {
        int id = reader.read(constants.powderIdBits());
        int element = id / constants.powderTiers();
        if (element >= POWDERS.length) {
            throw new IllegalArgumentException("Unknown powder: " + id);
        }

        return Pair.of(POWDERS[element], id % constants.powderTiers() + 1);
    }

    private static void encodePowders(
            WynnBuilderBitWriter writer, List<Pair<Powder, Integer>> powders, WynnBuilderConstants constants) {
        writer.writeFlag(!powders.isEmpty());
        if (powders.isEmpty()) return;

        // Powders are grouped by element, in the order the elements first show up
        List<Powder> elements = powders.stream().map(Pair::a).distinct().toList();
        List<Pair<Powder, Integer>> sortedPowders = powders.stream()
                .sorted(Comparator.comparingInt(powder -> elements.indexOf(powder.a())))
                .toList();

        Pair<Powder, Integer> previous = null;
        for (Pair<Powder, Integer> powder : sortedPowders) {
            if (powder.equals(previous)) {
                writer.writeFlag(false);
                continue;
            }

            if (previous != null) {
                writer.writeFlag(true);
                boolean sameTier = powder.b().equals(previous.b());
                writer.writeFlag(!sameTier);
                if (sameTier) {
                    int offset =
                            Math.floorMod(powder.a().ordinal() - previous.a().ordinal(), POWDERS.length);
                    writer.write(offset - 1, constants.powderWrapBits());
                    previous = powder;
                    continue;
                }
                writer.writeFlag(false);
            }

            writer.write(powder.a().ordinal() * constants.powderTiers() + powder.b() - 1, constants.powderIdBits());
            previous = powder;
        }

        writer.writeFlag(true);
        writer.writeFlag(true);
        writer.writeFlag(true);
    }
}
