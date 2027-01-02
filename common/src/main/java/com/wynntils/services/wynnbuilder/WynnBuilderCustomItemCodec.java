/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.google.common.collect.ImmutableMap;
import com.wynntils.core.components.Models;
import com.wynntils.models.elements.type.Element;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.gear.type.GearRequirements;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.stats.type.DamageType;
import com.wynntils.models.stats.type.StatActualValue;
import com.wynntils.models.stats.type.StatType;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItemField;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItemFieldType;
import com.wynntils.utils.EnumUtils;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;

// Custom items are a list of fields, each starting with its index in ci_save_order from
// https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/custom.js#L2-L32
public final class WynnBuilderCustomItemCodec {
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/custom.js#L50-L65
    private static final int VERSION = 2;
    private static final int VERSION_BITS = 7;
    private static final int FIELD_BITS = 10;
    private static final int NUMBER_LENGTH_BITS = 5;
    private static final int TEXT_LENGTH_BITS = 16;
    private static final int ENUM_BITS = 4;

    private static final String NAME = "name";
    private static final String TIER = "tier";
    private static final String POWDER_SLOTS = "slots";
    private static final String TYPE = "type";
    private static final String ATTACK_SPEED = "atkSpd";
    private static final String HEALTH = "hp";
    private static final String LEVEL = "lvl";
    private static final String DURABILITY = "durability";

    private static final String NORMAL_TIER = "Normal";
    private static final String CRAFTED_TIER = "Crafted";

    private static final Map<DamageType, String> DAMAGES = ImmutableMap.of(
            DamageType.NEUTRAL, "nDam",
            DamageType.FIRE, "fDam",
            DamageType.WATER, "wDam",
            DamageType.AIR, "aDam",
            DamageType.THUNDER, "tDam",
            DamageType.EARTH, "eDam");

    private static final Map<Element, String> DEFENCES = ImmutableMap.of(
            Element.FIRE, "fDef",
            Element.WATER, "wDef",
            Element.AIR, "aDef",
            Element.THUNDER, "tDef",
            Element.EARTH, "eDef");

    private static final Map<Skill, String> REQUIREMENTS = ImmutableMap.of(
            Skill.STRENGTH, "strReq",
            Skill.DEXTERITY, "dexReq",
            Skill.INTELLIGENCE, "intReq",
            Skill.DEFENCE, "defReq",
            Skill.AGILITY, "agiReq");

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d{1,9}");

    public static boolean isSupported(GearType gearType) {
        return gearType.isArmor() || gearType.isAccessory() || gearType.getClassReq() != null;
    }

    public static List<Boolean> encode(WynnBuilderCustomItem customItem, List<WynnBuilderCustomItemField> fields) {
        CraftedGearItem item = customItem.item();
        WynnBuilderBitWriter writer = new WynnBuilderBitWriter();
        // Set for the older, text based format
        writer.writeFlag(false);
        writer.write(VERSION, VERSION_BITS);
        // Set if the stats have a minimum and maximum value
        writer.writeFlag(false);

        writeText(writer, fields, NAME, item.getName());
        writeEnum(writer, fields, TIER, customItem.craftedTier() ? CRAFTED_TIER : NORMAL_TIER);
        // The stats already include the powders, so only the slots that are still empty can be used
        int emptyPowderSlots = item.getPowderSlots() - item.getPowders().size();
        writeNumber(writer, fields, POWDER_SLOTS, Math.max(0, emptyPowderSlots));
        writeEnum(writer, fields, TYPE, item.getGearType().name());

        if (item.getGearType().isWeapon()) {
            for (Pair<DamageType, RangedValue> damage : item.getDamages()) {
                String range = damage.b().low() + "-" + damage.b().high();
                writeText(writer, fields, DAMAGES.get(damage.a()), range);
            }
            GearAttackSpeed attackSpeed = item.getAttackSpeed().orElse(GearAttackSpeed.NORMAL);
            writeEnum(writer, fields, ATTACK_SPEED, attackSpeed.name());
        }

        writeNumber(writer, fields, HEALTH, item.getHealth());
        for (Pair<Element, Integer> defence : item.getDefences()) {
            writeNumber(writer, fields, DEFENCES.get(defence.a()), defence.b());
        }

        writeNumber(writer, fields, LEVEL, item.getLevel());
        for (Pair<Skill, Integer> requirement : item.getRequirements().skills()) {
            writeNumber(writer, fields, REQUIREMENTS.get(requirement.a()), requirement.b());
        }

        for (StatActualValue stat : item.getIdentifications()) {
            String apiName = stat.statType().getApiName();
            if (fields.stream().noneMatch(field -> field.name().equals(apiName))) continue;

            writeNumber(writer, fields, apiName, convertValue(stat.statType(), stat.value()));
        }

        writeText(
                writer, fields, DURABILITY, String.valueOf(item.getDurability().max()));

        writer.write(0, Math.floorMod(-writer.getPosition(), WynnBuilderBitReader.BITS_PER_CHARACTER));
        return writer.getBits();
    }

    public static Optional<WynnBuilderCustomItem> decode(
            WynnBuilderBitReader reader, int length, List<WynnBuilderCustomItemField> fields) {
        int end = reader.getPosition() + length;
        Map<String, Integer> numbers = new HashMap<>();
        Map<String, String> texts = new HashMap<>();

        if (length > 0) {
            boolean isLegacy = reader.readFlag();
            int version = reader.read(VERSION_BITS);
            if (isLegacy || version != VERSION) {
                reader.skip(end - reader.getPosition());
                return Optional.empty();
            }

            boolean hasRanges = reader.readFlag();
            readFields(reader, end, hasRanges, fields, numbers, texts);
        }

        if (reader.getPosition() > end) throw new IllegalArgumentException("Malformed custom item");
        reader.skip(end - reader.getPosition());

        // The type can also be a consumable or tome
        String type = texts.getOrDefault(TYPE, "");
        Optional<GearType> gearType = Arrays.stream(GearType.values())
                .filter(WynnBuilderCustomItemCodec::isSupported)
                .filter(value -> value.name().equalsIgnoreCase(type))
                .findFirst();
        if (gearType.isEmpty()) return Optional.empty();

        boolean craftedTier = texts.getOrDefault(TIER, NORMAL_TIER).equals(CRAFTED_TIER);
        return Optional.of(new WynnBuilderCustomItem(createItem(gearType.get(), fields, numbers, texts), craftedTier));
    }

    private static void readFields(
            WynnBuilderBitReader reader,
            int end,
            boolean hasRanges,
            List<WynnBuilderCustomItemField> fields,
            Map<String, Integer> numbers,
            Map<String, String> texts) {
        while (reader.getPosition() + FIELD_BITS <= end) {
            int index = reader.read(FIELD_BITS);

            // The length of unknown fields can't be determined, so everything after them has to be skipped
            if (index >= fields.size()) return;

            WynnBuilderCustomItemField field = fields.get(index);
            switch (field.type()) {
                case TEXT -> texts.put(field.name(), readText(reader));
                case ENUM -> {
                    int value = reader.read(ENUM_BITS);
                    if (value < field.values().size()) {
                        texts.put(field.name(), field.values().get(value));
                    }
                }
                case NUMBER, RANGE -> {
                    int bitCount = reader.read(NUMBER_LENGTH_BITS) + 1;
                    int value = reader.readSigned(bitCount);
                    if (hasRanges && field.type() == WynnBuilderCustomItemFieldType.RANGE) {
                        // WynnBuilder uses the maximum values for builds
                        value = reader.readSigned(bitCount);
                    }
                    numbers.put(field.name(), value);
                }
            }
        }
    }

    private static CraftedGearItem createItem(
            GearType gearType,
            List<WynnBuilderCustomItemField> fields,
            Map<String, Integer> numbers,
            Map<String, String> texts) {
        String name = ChatFormatting.stripFormatting(texts.getOrDefault(NAME, ""));
        int durability = getLastNumber(texts.getOrDefault(DURABILITY, ""));
        GearAttackSpeed attackSpeed = null;
        List<Pair<DamageType, RangedValue>> damages = List.of();
        int dps = 0;

        if (gearType.isWeapon()) {
            String speedName = texts.getOrDefault(ATTACK_SPEED, "");
            attackSpeed = Arrays.stream(GearAttackSpeed.values())
                    .filter(value -> value.name().equals(speedName))
                    .findFirst()
                    .orElse(GearAttackSpeed.NORMAL);
            damages = getDamages(texts);
            dps = getDps(damages, attackSpeed);
        }

        return new CraftedGearItem(
                name.isBlank() ? "Custom " + EnumUtils.toNiceString(gearType) : name,
                gearType,
                dps,
                numbers.getOrDefault(HEALTH, 0),
                new CappedValue(durability, durability),
                attackSpeed,
                damages,
                getValues(numbers, DEFENCES),
                new GearRequirements(
                        numbers.getOrDefault(LEVEL, 0),
                        Optional.ofNullable(gearType.getClassReq()),
                        getValues(numbers, REQUIREMENTS),
                        Optional.empty()),
                null,
                getIdentifications(numbers, fields),
                numbers.getOrDefault(POWDER_SLOTS, 0),
                List.of(),
                0);
    }

    private static List<Pair<DamageType, RangedValue>> getDamages(Map<String, String> texts) {
        List<Pair<DamageType, RangedValue>> damages = new ArrayList<>();

        for (Map.Entry<DamageType, String> entry : DAMAGES.entrySet()) {
            String range = texts.getOrDefault(entry.getValue(), "");
            int high = getLastNumber(range);
            if (high == 0) continue;

            int separator = range.indexOf('-');
            int low = separator == -1 ? high : getLastNumber(range.substring(0, separator));
            damages.add(Pair.of(entry.getKey(), RangedValue.of(low, high)));
        }

        return damages;
    }

    private static int getDps(List<Pair<DamageType, RangedValue>> damages, GearAttackSpeed attackSpeed) {
        double averageDamage = damages.stream()
                .mapToDouble(damage -> (damage.b().low() + damage.b().high()) / 2.0)
                .sum();
        return (int) Math.round(averageDamage * attackSpeed.getHitsPerSecond());
    }

    private static <T> List<Pair<T, Integer>> getValues(Map<String, Integer> numbers, Map<T, String> fields) {
        List<Pair<T, Integer>> values = new ArrayList<>();

        fields.forEach((key, field) -> {
            int value = numbers.getOrDefault(field, 0);
            if (value != 0) {
                values.add(Pair.of(key, value));
            }
        });

        return values;
    }

    private static List<StatActualValue> getIdentifications(
            Map<String, Integer> numbers, List<WynnBuilderCustomItemField> fields) {
        List<StatActualValue> identifications = new ArrayList<>();

        for (WynnBuilderCustomItemField field : fields) {
            int value = numbers.getOrDefault(field.name(), 0);
            if (value == 0) continue;

            StatType statType = Models.Stat.fromApiName(field.name());
            if (statType == null) continue;

            identifications.add(new StatActualValue(statType, convertValue(statType, value), RangedValue.NONE, false));
        }

        return identifications;
    }

    private static int convertValue(StatType statType, int value) {
        // Spell costs have the opposite sign in Wynntils
        return statType.calculateAsInverted() ? -value : value;
    }

    private static int getLastNumber(String text) {
        int number = 0;
        Matcher matcher = NUMBER_PATTERN.matcher(text);

        while (matcher.find()) {
            number = Integer.parseInt(matcher.group());
        }

        return number;
    }

    private static WynnBuilderCustomItemField writeField(
            WynnBuilderBitWriter writer, List<WynnBuilderCustomItemField> fields, String name) {
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).name().equals(name)) {
                writer.write(i, FIELD_BITS);
                return fields.get(i);
            }
        }

        throw new IllegalArgumentException("Unknown custom item field: " + name);
    }

    private static void writeEnum(
            WynnBuilderBitWriter writer, List<WynnBuilderCustomItemField> fields, String name, String value) {
        List<String> values = writeField(writer, fields, name).values();
        for (int i = 0; i < values.size(); i++) {
            if (values.get(i).equalsIgnoreCase(value)) {
                writer.write(i, ENUM_BITS);
                return;
            }
        }

        throw new IllegalArgumentException("Unknown value for " + name + ": " + value);
    }

    private static void writeNumber(
            WynnBuilderBitWriter writer, List<WynnBuilderCustomItemField> fields, String name, int value) {
        if (value == 0) return;

        // One more bit is needed for the sign
        int bitCount = Integer.SIZE - Integer.numberOfLeadingZeros(Math.abs(value)) + 1;
        writeField(writer, fields, name);
        writer.write(bitCount - 1, NUMBER_LENGTH_BITS);
        writer.writeSigned(value, bitCount);
    }

    private static void writeText(
            WynnBuilderBitWriter writer, List<WynnBuilderCustomItemField> fields, String name, String text) {
        String encoded = WynnBuilderBootstring.encode(text);
        writeField(writer, fields, name);
        writer.write(encoded.length(), TEXT_LENGTH_BITS);

        for (char character : encoded.toCharArray()) {
            writer.write(WynnBuilderBitReader.DIGITS.indexOf(character), WynnBuilderBitReader.BITS_PER_CHARACTER);
        }
    }

    private static String readText(WynnBuilderBitReader reader) {
        int length = reader.read(TEXT_LENGTH_BITS);
        StringBuilder encoded = new StringBuilder();

        for (int i = 0; i < length; i++) {
            int digit = reader.read(WynnBuilderBitReader.BITS_PER_CHARACTER);
            encoded.append(WynnBuilderBitReader.DIGITS.charAt(digit));
        }

        return WynnBuilderBootstring.decode(encoded.toString());
    }
}
