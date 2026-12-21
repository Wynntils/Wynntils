/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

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
import com.wynntils.utils.EnumUtils;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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

    private static final int NAME = 0;
    private static final int TIER = 2;
    private static final int POWDER_SLOTS = 4;
    private static final int TYPE = 5;
    private static final int FIRST_DAMAGE = 9;
    private static final int ATTACK_SPEED = 15;
    private static final int HEALTH = 16;
    private static final int FIRST_DEFENCE = 17;
    private static final int LEVEL = 22;
    private static final int CLASS = 23;
    private static final int FIRST_REQUIREMENT = 24;
    private static final int FIRST_SKILL_BONUS = 29;
    private static final int FIRST_STAT = 44;
    private static final int DURABILITY = 89;
    private static final int CHARGES = 91;

    private static final Set<Integer> ENUM_FIELDS = Set.of(TIER, TYPE, ATTACK_SPEED, CLASS);
    // These are the fields that aren't enums from
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/custom.js#L34
    // The numbers are lore, set, material, drop, quest, all damages, and major ids. The last one is the duration.
    private static final Set<Integer> TEXT_FIELDS =
            Set.of(NAME, 1, 3, 6, 7, 8, 9, 10, 11, 12, 13, 14, 37, 38, 39, 40, 41, 42, 43, DURABILITY, 90);

    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/build_utils.js#L78
    private static final int NORMAL_TIER = 0;
    private static final int CRAFTED_TIER = 7;

    // The first types of
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/build_utils.js#L79
    // which come from
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/build_utils.js#L59-L61
    private static final List<GearType> TYPES = List.of(
            GearType.HELMET,
            GearType.CHESTPLATE,
            GearType.LEGGINGS,
            GearType.BOOTS,
            GearType.RING,
            GearType.BRACELET,
            GearType.NECKLACE,
            GearType.WAND,
            GearType.SPEAR,
            GearType.BOW,
            GearType.DAGGER,
            GearType.RELIK);
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/build_utils.js#L72
    private static final List<GearAttackSpeed> ATTACK_SPEEDS = List.of(
            GearAttackSpeed.SUPER_SLOW,
            GearAttackSpeed.VERY_SLOW,
            GearAttackSpeed.SLOW,
            GearAttackSpeed.NORMAL,
            GearAttackSpeed.FAST,
            GearAttackSpeed.VERY_FAST,
            GearAttackSpeed.SUPER_FAST);
    private static final List<DamageType> DAMAGES = List.of(
            DamageType.NEUTRAL,
            DamageType.FIRE,
            DamageType.WATER,
            DamageType.AIR,
            DamageType.THUNDER,
            DamageType.EARTH);
    private static final List<Element> DEFENCES =
            List.of(Element.FIRE, Element.WATER, Element.AIR, Element.THUNDER, Element.EARTH);
    private static final List<Skill> REQUIREMENTS =
            List.of(Skill.STRENGTH, Skill.DEXTERITY, Skill.INTELLIGENCE, Skill.DEFENCE, Skill.AGILITY);
    private static final List<String> SKILL_BONUSES =
            List.of("rawStrength", "rawDexterity", "rawIntelligence", "rawAgility", "rawDefence");

    // The api names of the stats. Fields that aren't a stat, or don't exist in the game anymore, are empty.
    private static final List<String> STATS = List.of(
            "healthRegen",
            "manaRegen",
            "spellDamage",
            "mainAttackDamage",
            "lifeSteal",
            "manaSteal",
            "combatExperience",
            "lootBonus",
            "reflection",
            "thorns",
            "exploding",
            "walkSpeed",
            "rawAttackSpeed",
            "poison",
            "rawHealth",
            "",
            "stealing",
            "healthRegenRaw",
            "rawSpellDamage",
            "rawMainAttackDamage",
            "fireDamage",
            "waterDamage",
            "airDamage",
            "thunderDamage",
            "earthDamage",
            "fireDefence",
            "waterDefence",
            "airDefence",
            "thunderDefence",
            "earthDefence",
            "1stSpellCost",
            "raw1stSpellCost",
            "2ndSpellCost",
            "raw2ndSpellCost",
            "3rdSpellCost",
            "raw3rdSpellCost",
            "4thSpellCost",
            "raw4thSpellCost",
            "rawElementalSpellDamage",
            "sprint",
            "sprintRegen",
            "jumpHeight",
            "lootQuality",
            "gatherXpBonus",
            "gatherSpeed",
            "",
            "",
            "",
            "rawMaxMana",
            "criticalDamageBonus",
            "rawNeutralSpellDamage",
            "rawEarthSpellDamage",
            "rawThunderSpellDamage",
            "rawWaterSpellDamage",
            "rawFireSpellDamage",
            "rawAirSpellDamage",
            "elementalSpellDamage",
            "neutralSpellDamage",
            "earthSpellDamage",
            "thunderSpellDamage",
            "waterSpellDamage",
            "fireSpellDamage",
            "airSpellDamage",
            "rawElementalMainAttackDamage",
            "rawNeutralMainAttackDamage",
            "rawEarthMainAttackDamage",
            "rawThunderMainAttackDamage",
            "rawWaterMainAttackDamage",
            "rawFireMainAttackDamage",
            "rawAirMainAttackDamage",
            "elementalMainAttackDamage",
            "neutralMainAttackDamage",
            "earthMainAttackDamage",
            "thunderMainAttackDamage",
            "waterMainAttackDamage",
            "fireMainAttackDamage",
            "airMainAttackDamage",
            "rawDamage",
            "rawElementalDamage",
            "rawNeutralDamage",
            "rawEarthDamage",
            "rawThunderDamage",
            "rawWaterDamage",
            "rawFireDamage",
            "rawAirDamage",
            "damage",
            "elementalDamage",
            "neutralDamage",
            "healingEfficiency",
            "mainAttackRange",
            "knockback",
            "weakenEnemy",
            "slowEnemy",
            "elementalDefence");

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d{1,9}");

    private WynnBuilderCustomItemCodec() {}

    public static boolean isSupported(GearType gearType) {
        return TYPES.contains(gearType);
    }

    public static List<Boolean> encode(WynnBuilderCustomItem customItem) {
        CraftedGearItem item = customItem.item();
        WynnBuilderBitWriter writer = new WynnBuilderBitWriter();
        // Set for the older, text based format
        writer.writeFlag(false);
        writer.write(VERSION, VERSION_BITS);
        // Set if the stats have a minimum and maximum value
        writer.writeFlag(false);

        writeText(writer, NAME, item.getName());
        writeEnum(writer, TIER, customItem.craftedTier() ? CRAFTED_TIER : NORMAL_TIER);
        // The stats already include the powders, so only the slots that are still empty can be used
        int emptyPowderSlots = item.getPowderSlots() - item.getPowders().size();
        writeNumber(writer, POWDER_SLOTS, Math.max(0, emptyPowderSlots));
        writeEnum(writer, TYPE, TYPES.indexOf(item.getGearType()));

        if (item.getGearType().isWeapon()) {
            for (Pair<DamageType, RangedValue> damage : item.getDamages()) {
                String range = damage.b().low() + "-" + damage.b().high();
                writeText(writer, FIRST_DAMAGE + DAMAGES.indexOf(damage.a()), range);
            }
            GearAttackSpeed attackSpeed = item.getAttackSpeed().orElse(GearAttackSpeed.NORMAL);
            writeEnum(writer, ATTACK_SPEED, ATTACK_SPEEDS.indexOf(attackSpeed));
        }

        writeNumber(writer, HEALTH, item.getHealth());
        for (Pair<Element, Integer> defence : item.getDefences()) {
            writeNumber(writer, FIRST_DEFENCE + DEFENCES.indexOf(defence.a()), defence.b());
        }

        writeNumber(writer, LEVEL, item.getLevel());
        for (Pair<Skill, Integer> requirement : item.getRequirements().skills()) {
            writeNumber(writer, FIRST_REQUIREMENT + REQUIREMENTS.indexOf(requirement.a()), requirement.b());
        }

        for (StatActualValue stat : item.getIdentifications()) {
            getStatField(stat.statType())
                    .ifPresent(field -> writeNumber(writer, field, convertValue(stat.statType(), stat.value())));
        }
        writeText(writer, DURABILITY, String.valueOf(item.getDurability().max()));

        writer.write(0, Math.floorMod(-writer.getPosition(), WynnBuilderBitReader.BITS_PER_CHARACTER));
        return writer.getBits();
    }

    public static Optional<WynnBuilderCustomItem> decode(WynnBuilderBitReader reader, int length) {
        int end = reader.getPosition() + length;
        Map<Integer, Integer> numbers = new HashMap<>();
        Map<Integer, String> texts = new HashMap<>();

        if (length > 0) {
            reader.skip(1 + VERSION_BITS);
            boolean hasRanges = reader.readFlag();
            readFields(reader, end, hasRanges, numbers, texts);
        }
        if (reader.getPosition() > end) throw new IllegalArgumentException("Malformed custom item");
        reader.skip(end - reader.getPosition());

        int type = numbers.getOrDefault(TYPE, -1);
        // The types after these are consumables and tomes
        if (type < 0 || type >= TYPES.size()) return Optional.empty();

        boolean craftedTier = numbers.getOrDefault(TIER, NORMAL_TIER) == CRAFTED_TIER;
        return Optional.of(new WynnBuilderCustomItem(createItem(TYPES.get(type), numbers, texts), craftedTier));
    }

    private static void readFields(
            WynnBuilderBitReader reader,
            int end,
            boolean hasRanges,
            Map<Integer, Integer> numbers,
            Map<Integer, String> texts) {
        while (reader.getPosition() + FIELD_BITS <= end) {
            int field = reader.read(FIELD_BITS);
            // The length of unknown fields can't be determined, so everything after them has to be skipped
            if (field >= FIRST_STAT + STATS.size()) return;

            if (TEXT_FIELDS.contains(field)) {
                texts.put(field, readText(reader));
            } else if (ENUM_FIELDS.contains(field)) {
                numbers.put(field, reader.read(ENUM_BITS));
            } else {
                int bitCount = reader.read(NUMBER_LENGTH_BITS) + 1;
                int value = reader.readSigned(bitCount);
                if (hasRanges && field >= FIRST_STAT && field != CHARGES) {
                    // WynnBuilder uses the maximum values for builds
                    value = reader.readSigned(bitCount);
                }
                numbers.put(field, value);
            }
        }
    }

    private static CraftedGearItem createItem(
            GearType gearType, Map<Integer, Integer> numbers, Map<Integer, String> texts) {
        String name = ChatFormatting.stripFormatting(texts.getOrDefault(NAME, ""));
        int durability = getLastNumber(texts.getOrDefault(DURABILITY, ""));

        GearAttackSpeed attackSpeed = null;
        List<Pair<DamageType, RangedValue>> damages = List.of();
        int dps = 0;
        if (gearType.isWeapon()) {
            int speedIndex = numbers.getOrDefault(ATTACK_SPEED, ATTACK_SPEEDS.size());
            attackSpeed = speedIndex < ATTACK_SPEEDS.size() ? ATTACK_SPEEDS.get(speedIndex) : GearAttackSpeed.NORMAL;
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
                getValues(numbers, FIRST_DEFENCE, DEFENCES),
                new GearRequirements(
                        numbers.getOrDefault(LEVEL, 0),
                        Optional.ofNullable(gearType.getClassReq()),
                        getValues(numbers, FIRST_REQUIREMENT, REQUIREMENTS),
                        Optional.empty()),
                null,
                getIdentifications(numbers),
                numbers.getOrDefault(POWDER_SLOTS, 0),
                List.of(),
                0);
    }

    private static List<Pair<DamageType, RangedValue>> getDamages(Map<Integer, String> texts) {
        List<Pair<DamageType, RangedValue>> damages = new ArrayList<>();
        for (int i = 0; i < DAMAGES.size(); i++) {
            String range = texts.getOrDefault(FIRST_DAMAGE + i, "");
            int high = getLastNumber(range);
            if (high == 0) continue;

            int separator = range.indexOf('-');
            int low = separator == -1 ? high : getLastNumber(range.substring(0, separator));
            damages.add(Pair.of(DAMAGES.get(i), RangedValue.of(low, high)));
        }
        return damages;
    }

    private static int getDps(List<Pair<DamageType, RangedValue>> damages, GearAttackSpeed attackSpeed) {
        double averageDamage = damages.stream()
                .mapToDouble(damage -> (damage.b().low() + damage.b().high()) / 2.0)
                .sum();
        return (int) Math.round(averageDamage * attackSpeed.getHitsPerSecond());
    }

    private static <T> List<Pair<T, Integer>> getValues(Map<Integer, Integer> numbers, int firstField, List<T> keys) {
        List<Pair<T, Integer>> values = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            int value = numbers.getOrDefault(firstField + i, 0);
            if (value != 0) {
                values.add(Pair.of(keys.get(i), value));
            }
        }
        return values;
    }

    private static List<StatActualValue> getIdentifications(Map<Integer, Integer> numbers) {
        List<Pair<String, Integer>> values = new ArrayList<>(getValues(numbers, FIRST_SKILL_BONUS, SKILL_BONUSES));
        values.addAll(getValues(numbers, FIRST_STAT, STATS));

        List<StatActualValue> identifications = new ArrayList<>();
        for (Pair<String, Integer> value : values) {
            StatType statType = Models.Stat.fromApiName(value.a());
            if (statType == null) continue;

            identifications.add(
                    new StatActualValue(statType, convertValue(statType, value.b()), RangedValue.NONE, false));
        }
        return identifications;
    }

    private static Optional<Integer> getStatField(StatType statType) {
        int skillIndex = SKILL_BONUSES.indexOf(statType.getApiName());
        if (skillIndex != -1) return Optional.of(FIRST_SKILL_BONUS + skillIndex);

        int statIndex = STATS.indexOf(statType.getApiName());
        return statIndex == -1 ? Optional.empty() : Optional.of(FIRST_STAT + statIndex);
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

    private static void writeEnum(WynnBuilderBitWriter writer, int field, int value) {
        writer.write(field, FIELD_BITS);
        writer.write(value, ENUM_BITS);
    }

    private static void writeNumber(WynnBuilderBitWriter writer, int field, int value) {
        if (value == 0) return;

        // One more bit is needed for the sign
        int bitCount = Integer.SIZE - Integer.numberOfLeadingZeros(Math.abs(value)) + 1;
        writer.write(field, FIELD_BITS);
        writer.write(bitCount - 1, NUMBER_LENGTH_BITS);
        writer.writeSigned(value, bitCount);
    }

    private static void writeText(WynnBuilderBitWriter writer, int field, String text) {
        String encoded = WynnBuilderBootstring.encode(text);
        writer.write(field, FIELD_BITS);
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
