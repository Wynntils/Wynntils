/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.wynntils.core.components.Models;
import com.wynntils.models.abilitytree.type.AbilityTreeSkillNode;
import com.wynntils.models.abilitytree.type.SavableAbilityTree;
import com.wynntils.models.aspects.type.AspectInfo;
import com.wynntils.models.aspects.type.SavableAspectSet;
import com.wynntils.models.character.EquipmentSkillPoints;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.character.type.ItemSkillPoints;
import com.wynntils.models.character.type.SavableGear;
import com.wynntils.models.character.type.SavableSkillPointSet;
import com.wynntils.models.character.type.SavableTome;
import com.wynntils.models.character.type.SavableTomeSet;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.gear.type.GearInfo;
import com.wynntils.models.gear.type.GearInstance;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.encoding.type.EncodingSettings;
import com.wynntils.models.items.encoding.type.ItemType;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.items.items.game.GearItem;
import com.wynntils.models.items.items.game.TomeItem;
import com.wynntils.models.items.properties.GearTypeItemProperty;
import com.wynntils.models.items.properties.PowderedItemProperty;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.models.rewards.type.TomeInfo;
import com.wynntils.models.rewards.type.TomeInstance;
import com.wynntils.models.rewards.type.TomeType;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.services.loadout.type.LoadoutType;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAbility;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAspect;
import com.wynntils.services.wynnbuilder.type.WynnBuilderBuild;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCraft;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderEquipment;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemKind;
import com.wynntils.services.wynnbuilder.type.WynnBuilderResult;
import com.wynntils.utils.EncodedByteBuffer;
import com.wynntils.utils.type.ErrorOr;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.wynn.WynnUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.resources.language.I18n;

public final class WynnBuilderConverter {
    private static final EncodingSettings ENCODING_SETTINGS = new EncodingSettings(true, true);

    private static final int ARMOR_SLOTS = 4;
    private static final int ACCESSORY_SLOTS = 4;
    // The types of all slots before the weapon
    private static final List<GearType> GEAR_SLOTS = List.of(
            GearType.HELMET,
            GearType.CHESTPLATE,
            GearType.LEGGINGS,
            GearType.BOOTS,
            GearType.RING,
            GearType.RING,
            GearType.BRACELET,
            GearType.NECKLACE);
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/builder/builder_constants.js#L44-L59
    // WynnBuilder calls marathon tomes gatherXpTome, mysticism tomes dungeonXpTome, and expertise tomes mobXpTome
    private static final List<TomeType> TOME_SLOTS = List.of(
            TomeType.WEAPON_TOME,
            TomeType.WEAPON_TOME,
            TomeType.ARMOUR_TOME,
            TomeType.ARMOUR_TOME,
            TomeType.ARMOUR_TOME,
            TomeType.ARMOUR_TOME,
            TomeType.GUILD_TOME,
            TomeType.LOOTRUN_TOME,
            TomeType.MARATHON_TOME,
            TomeType.MARATHON_TOME,
            TomeType.MYSTICISM_TOME,
            TomeType.MYSTICISM_TOME,
            TomeType.EXPERTISE_TOME,
            TomeType.EXPERTISE_TOME);
    private static final int GUILD_TOME_SLOT = TOME_SLOTS.indexOf(TomeType.GUILD_TOME);

    public static WynnBuilderResult<Loadout> toLoadout(String name, WynnBuilderBuild build, WynnBuilderData data) {
        List<String> warnings = new ArrayList<>();

        List<SavableGear> gear = IntStream.range(0, WynnBuilderBuild.EQUIPMENT_SLOTS)
                .mapToObj(slot -> toSavableGear(build, slot, data, warnings))
                .toList();
        SavableGear weapon = gear.get(WynnBuilderBuild.WEAPON_SLOT);

        SavableSkillPointSet skillPoints = new SavableSkillPointSet(
                getAssignedSkillPoints(build, data, warnings),
                weapon.encoded().isEmpty() ? null : weapon,
                new ArrayList<>(gear.subList(0, ARMOR_SLOTS)),
                new ArrayList<>(gear.subList(ARMOR_SLOTS, ARMOR_SLOTS + ACCESSORY_SLOTS)));

        List<SavableTome> tomes = IntStream.range(0, TOME_SLOTS.size())
                .mapToObj(slot ->
                        build.tomes().get(slot).flatMap(id -> toSavableTome(id, TOME_SLOTS.get(slot), data, warnings)))
                .flatMap(Optional::stream)
                .toList();

        // Without a known class, the ids of abilities and aspects have no meaning
        ClassType classType = data.getClassType(build.weapon());
        SavableAbilityTree abilityTree = null;
        SavableAspectSet aspects = null;
        if (classType != ClassType.NONE) {
            List<String> abilityNames = getAbilityNames(build, classType, data, warnings);
            // The first ability is always unlocked in WynnBuilder, even if no ability tree has been made
            if (abilityNames.size() > 1) {
                abilityTree = new SavableAbilityTree(abilityNames, classType);
                if (!Models.AbilityTree.isPossibleTree(abilityTree)) {
                    warnings.add(I18n.get("service.wynntils.wynnBuilder.impossibleAbilityTree"));
                }
            }

            List<String> aspectNames = getAspectNames(build, classType, data, warnings);
            if (!aspectNames.isEmpty()) {
                aspects = new SavableAspectSet(aspectNames, classType);
            }
        } else if (build.abilityTreeBits().contains(true)
                || build.aspects().stream().anyMatch(Optional::isPresent)) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.unknownClass"));
        }

        if (!data.isLatest() && build.skillPoints().stream().anyMatch(Optional::isPresent)) {
            // Links contain the total skill points, but only the current bonuses of items are known
            warnings.add(I18n.get("service.wynntils.wynnBuilder.olderVersionSkillPoints"));
        }

        Loadout loadout = new Loadout(
                name, LoadoutType.BUILD, skillPoints, new SavableTomeSet(tomes), abilityTree, aspects, false);
        return new WynnBuilderResult<>(loadout, warnings.stream().distinct().toList());
    }

    public static ErrorOr<WynnBuilderResult<WynnBuilderBuild>> toWynnBuilderBuild(
            Loadout loadout, WynnBuilderData data) {
        List<String> warnings = new ArrayList<>();
        SavableSkillPointSet skillPoints = loadout.skillPoints();

        // WynnBuilder doesn't know about loaned ability points, so the tree needs a higher level there
        int level = Math.max(
                loadout.getMaxLevel(false), Models.CombatXp.getCombatLevel().current());

        List<WynnBuilderEquipment> equipment =
                new ArrayList<>(Collections.nCopies(WynnBuilderBuild.EQUIPMENT_SLOTS, WynnBuilderEquipment.EMPTY));

        List<List<Pair<Powder, Integer>>> powders =
                new ArrayList<>(Collections.nCopies(WynnBuilderBuild.POWDERABLE_SLOTS.size(), List.of()));

        List<SavableGear> gear = loadout.hasSkillPoints() ? skillPoints.getGear() : List.of();
        for (SavableGear savedGear : gear) {
            WynnItem item = decodeGear(savedGear, warnings).orElse(null);
            WynnBuilderEquipment itemEquipment = toEquipment(item, savedGear.craft(), data, warnings);
            if (itemEquipment.kind() == WynnBuilderItemKind.EMPTY) continue;

            // Loadouts can contain items in the wrong slot, but WynnBuilder can't load them
            Optional<Integer> slot = getFreeSlot(item, equipment);
            if (slot.isEmpty()) {
                warnings.add(I18n.get("service.wynntils.wynnBuilder.noFreeSlot", savedGear.itemName()));
                continue;
            }

            equipment.set(slot.get(), itemEquipment);
            // The stats of custom items already include the powders
            int powderIndex = WynnBuilderBuild.POWDERABLE_SLOTS.indexOf(slot.get());
            if (powderIndex != -1
                    && item instanceof PowderedItemProperty powderedItem
                    && itemEquipment.kind() != WynnBuilderItemKind.CUSTOM) {
                powders.set(powderIndex, powderedItem.getPowders());
            }
        }

        ClassType classType = data.getClassType(equipment.get(WynnBuilderBuild.WEAPON_SLOT));
        if (classType == ClassType.NONE) {
            // WynnBuilder gets the class from the weapon, and can't load links without one, see
            // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/builder/build_encode_decode.js#L649-L657
            classType = loadout.hasClassType() ? loadout.getClassType() : Models.Character.getClassType();
            Optional<String> placeholder = getPlaceholderWeapon(classType, data);
            if (placeholder.isEmpty()) {
                return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.noWeapon"));
            }

            int id = data.getItemId(placeholder.get()).orElseThrow();
            equipment.set(WynnBuilderBuild.WEAPON_SLOT, WynnBuilderEquipment.normal(id));
            warnings.add(I18n.get("service.wynntils.wynnBuilder.weaponAdded", placeholder.get()));
        }

        boolean treeMatches = loadout.hasAbilityTree() && loadout.abilityTree().classType() == classType;
        boolean aspectsMatch = loadout.hasAspects() && loadout.aspects().classType() == classType;
        if (treeMatches != loadout.hasAbilityTree() || aspectsMatch != loadout.hasAspects()) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.differentClass"));
        }

        List<Optional<Integer>> tomes = getTomeIds(loadout, data, warnings);
        WynnBuilderBuild build = new WynnBuilderBuild(
                data.getVersion(),
                equipment,
                powders,
                tomes,
                getTotalSkillPoints(skillPoints, equipment, tomes, data),
                Math.min(level, data.getConstants().maxLevel()),
                getAspects(aspectsMatch ? loadout.aspects().aspectNames() : List.of(), classType, data, warnings),
                getAbilityTreeBits(
                        treeMatches ? loadout.abilityTree().abilities() : List.of(), classType, data, warnings));
        return ErrorOr.of(
                new WynnBuilderResult<>(build, warnings.stream().distinct().toList()));
    }

    // The first level of an ability is named inconsistently, like "Cheaper Bash" and "Cheaper Bash I", or
    // "Spear Proficiency 1" and "Spear Proficiency I"
    static Optional<String> findAbilityName(String name, Collection<String> candidates) {
        if (candidates.contains(name)) return Optional.of(name);

        String normalizedName = normalizeAbilityName(name);
        return candidates.stream()
                .filter(candidate -> normalizeAbilityName(candidate).equals(normalizedName))
                .findFirst();
    }

    private static String normalizeAbilityName(String name) {
        return name.replaceFirst(" [I1]$", "");
    }

    private static SavableGear toSavableGear(
            WynnBuilderBuild build, int slot, WynnBuilderData data, List<String> warnings) {
        WynnBuilderEquipment equipment = build.equipment().get(slot);
        int powderIndex = WynnBuilderBuild.POWDERABLE_SLOTS.indexOf(slot);
        List<Pair<Powder, Integer>> powders =
                powderIndex == -1 ? List.of() : build.powders().get(powderIndex);

        return switch (equipment.kind()) {
            case EMPTY -> new SavableGear();
            case NORMAL -> toNormalGear(equipment.id(), powders, data, warnings);
            case CRAFTED -> toCraftedGear(equipment.craft(), powders, data, warnings);
            case CUSTOM -> toCustomGear(equipment.customItem(), powders, warnings);
        };
    }

    private static SavableGear toCustomGear(
            Optional<WynnBuilderCustomItem> customItem, List<Pair<Powder, Integer>> powders, List<String> warnings) {
        if (customItem.isEmpty()) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.importUnknownType"));
            return new SavableGear();
        }

        CraftedGearItem item = customItem.get().item();
        if (!powders.isEmpty()) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.powdersSkipped", item.getName()));
        }
        return encodeItem(item, item.getName(), warnings)
                .map(encoded -> new SavableGear(encoded, item.getName(), ItemType.CRAFTED_GEAR))
                .orElseGet(SavableGear::new);
    }

    private static SavableGear toCraftedGear(
            WynnBuilderCraft craft, List<Pair<Powder, Integer>> powders, WynnBuilderData data, List<String> warnings) {
        ErrorOr<CraftedItemRecipe> errorOrRecipe = WynnBuilderCrafter.craft(craft, data);
        if (errorOrRecipe.hasError()) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.craftFailed", errorOrRecipe.getError()));
            return new SavableGear();
        }

        if (!data.isLatest()) {
            // Only the current stats of ingredients are known
            warnings.add(I18n.get("service.wynntils.wynnBuilder.olderVersionCraftedItems"));
        }

        CraftedGearItem craftedItem = WynnBuilderCrafter.toItem(errorOrRecipe.getValue(), powders);
        return encodeItem(craftedItem, craftedItem.getName(), warnings)
                .map(encoded -> new SavableGear(encoded, craftedItem.getName(), ItemType.CRAFTED_GEAR, craft))
                .orElseGet(SavableGear::new);
    }

    private static SavableGear toNormalGear(
            int id, List<Pair<Powder, Integer>> powders, WynnBuilderData data, List<String> warnings) {
        String linkName = data.getItemName(id).orElse("#" + id);
        GearInfo gearInfo = data.getGearInfo(id).orElse(null);
        if (gearInfo == null) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.unknownItem", linkName));
            return new SavableGear();
        }
        if (!gearInfo.name().equals(linkName)) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.itemReplaced", linkName, gearInfo.name()));
        }

        // WynnBuilder links don't contain any rolls
        GearItem gearItem = new GearItem(gearInfo, new GearInstance(List.of(), powders, 0, Optional.empty()));
        return encodeItem(gearItem, gearInfo.name(), warnings)
                .map(encoded -> new SavableGear(encoded, gearInfo.name()))
                .orElseGet(SavableGear::new);
    }

    private static Optional<SavableTome> toSavableTome(
            int id, TomeType type, WynnBuilderData data, List<String> warnings) {
        String linkName = data.getTomeName(id).orElse("#" + id);
        TomeInfo tomeInfo = data.getTomeInfo(id, type).orElse(null);
        if (tomeInfo == null) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.unknownTome", linkName));
            return Optional.empty();
        }
        if (!tomeInfo.name().equals(linkName)) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.itemReplaced", linkName, tomeInfo.name()));
        }

        TomeItem tomeItem = new TomeItem(tomeInfo, TomeInstance.create(0, tomeInfo, List.of()));
        return encodeItem(tomeItem, tomeInfo.name(), warnings)
                .map(encoded -> new SavableTome(tomeInfo.type(), tomeInfo.name(), encoded));
    }

    private static Optional<String> encodeItem(WynnItem item, String name, List<String> warnings) {
        ErrorOr<EncodedByteBuffer> errorOrEncoded = Models.ItemEncoding.encodeItem(item, ENCODING_SETTINGS);
        if (errorOrEncoded.hasError()) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.saveFailed", name, errorOrEncoded.getError()));
            return Optional.empty();
        }
        return Optional.of(errorOrEncoded.getValue().toBase64String());
    }

    private static WynnBuilderEquipment toEquipment(
            WynnItem item, WynnBuilderCraft craft, WynnBuilderData data, List<String> warnings) {
        if (item == null) return WynnBuilderEquipment.EMPTY;

        if (item instanceof GearItem gearItem) {
            Optional<Integer> id = data.getItemId(gearItem.getName());
            if (id.isPresent()) return WynnBuilderEquipment.normal(id.get());

            warnings.add(I18n.get("service.wynntils.wynnBuilder.doesNotExist", gearItem.getName()));
            return WynnBuilderEquipment.EMPTY;
        }

        if (craft != null && !WynnBuilderCrafter.craft(craft, data).hasError()) {
            return WynnBuilderEquipment.crafted(craft);
        }

        return item instanceof CraftedGearItem craftedItem
                ? toCustomEquipment(craftedItem, warnings)
                : WynnBuilderEquipment.EMPTY;
    }

    private static WynnBuilderEquipment toCustomEquipment(CraftedGearItem item, List<String> warnings) {
        if (!WynnBuilderCustomItemCodec.isSupported(item.getGearType())) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.exportUnknownType", item.getName()));
            return WynnBuilderEquipment.EMPTY;
        }
        // Only the shown page of the tooltip is parsed, and just the first one contains the level and all stats
        if (item.getLevel() == 0 && item.getIdentifications().isEmpty()) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.exportUnknownStats", item.getName()));
            return WynnBuilderEquipment.EMPTY;
        }

        warnings.add(I18n.get("service.wynntils.wynnBuilder.exportedAsCustom", item.getName()));
        // WynnBuilder calculates the wrong damage for custom weapons with the crafted tier
        boolean craftedTier = !item.getGearType().isWeapon();
        return WynnBuilderEquipment.custom(Optional.of(new WynnBuilderCustomItem(item, craftedTier)));
    }

    private static Optional<String> getPlaceholderWeapon(ClassType classType, WynnBuilderData data) {
        return Models.Gear.getAllGearInfos()
                .filter(gearInfo -> gearInfo.type().getClassReq() == classType)
                .filter(gearInfo -> gearInfo.setInfo().isEmpty())
                .filter(gearInfo -> {
                    ItemSkillPoints skillPoints = ItemSkillPoints.fromGearInfo(gearInfo);
                    return !skillPoints.hasRequirements() && !skillPoints.hasBonuses();
                })
                .sorted(Comparator.comparingInt(
                        gearInfo -> gearInfo.requirements().level()))
                .map(GearInfo::name)
                .filter(name -> data.getItemId(name).isPresent())
                .findFirst();
    }

    private static Optional<WynnItem> decodeGear(SavableGear gear, List<String> warnings) {
        if (gear.encoded() == null || gear.encoded().isEmpty()) return Optional.empty();

        ErrorOr<WynnItem> errorOrItem =
                Models.ItemEncoding.decodeItem(EncodedByteBuffer.fromBase64String(gear.encoded()), gear.itemName());
        if (!errorOrItem.hasError()
                && (errorOrItem.getValue() instanceof GearItem || errorOrItem.getValue() instanceof CraftedGearItem)) {
            return Optional.of(errorOrItem.getValue());
        }

        warnings.add(I18n.get("service.wynntils.wynnBuilder.exportItemFailed", gear.itemName()));
        return Optional.empty();
    }

    private static Optional<Integer> getFreeSlot(WynnItem item, List<WynnBuilderEquipment> equipment) {
        if (!(item instanceof GearTypeItemProperty gearItem)) return Optional.empty();

        GearType type = gearItem.getGearType();
        return IntStream.range(0, WynnBuilderBuild.EQUIPMENT_SLOTS)
                .filter(slot -> slot == WynnBuilderBuild.WEAPON_SLOT ? type.isWeapon() : GEAR_SLOTS.get(slot) == type)
                .filter(slot -> equipment.get(slot).kind() == WynnBuilderItemKind.EMPTY)
                .boxed()
                .findFirst();
    }

    private static int[] getAssignedSkillPoints(WynnBuilderBuild build, WynnBuilderData data, List<String> warnings) {
        EquipmentSkillPoints calculated = calculateSkillPoints(build.equipment(), build.tomes(), data);

        int[] assigned = IntStream.range(0, EquipmentSkillPoints.SKILL_COUNT)
                .map(skill -> {
                    int total = calculated.total()[skill];
                    int manuallyAdded = build.skillPoints().get(skill).orElse(total) - total;
                    return calculated.assigned()[skill] + manuallyAdded;
                })
                .toArray();

        // WynnBuilder allows any value, but it is not possible to assign less than zero points
        if (Arrays.stream(assigned).anyMatch(points -> points < 0)) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.negativeSkillPoints"));
        }
        return Arrays.stream(assigned).map(points -> Math.max(0, points)).toArray();
    }

    private static List<Optional<Integer>> getTotalSkillPoints(
            SavableSkillPointSet skillPoints,
            List<WynnBuilderEquipment> equipment,
            List<Optional<Integer>> tomes,
            WynnBuilderData data) {
        if (skillPoints == null) return Collections.nCopies(EquipmentSkillPoints.SKILL_COUNT, Optional.empty());

        EquipmentSkillPoints calculated = calculateSkillPoints(equipment, tomes, data);
        int[] assigned = skillPoints.getSkillPointsAsArray();

        List<Optional<Integer>> totals = new ArrayList<>();
        for (int skill = 0; skill < EquipmentSkillPoints.SKILL_COUNT; skill++) {
            int manuallyAdded = assigned[skill] - calculated.assigned()[skill];
            totals.add(
                    manuallyAdded == 0
                            ? Optional.empty()
                            : Optional.of(calculated.total()[skill] + manuallyAdded));
        }
        return totals;
    }

    // Links contain the total skill points, including the bonuses from items, so the points assigned by the player have
    // to be calculated
    private static EquipmentSkillPoints calculateSkillPoints(
            List<WynnBuilderEquipment> equipment, List<Optional<Integer>> tomes, WynnBuilderData data) {
        IntFunction<ItemSkillPoints> getSkillPoints = slot -> {
            WynnBuilderEquipment item = equipment.get(slot);
            return switch (item.kind()) {
                case EMPTY -> ItemSkillPoints.EMPTY;
                case NORMAL ->
                    data.getGearInfo(item.id())
                            .map(ItemSkillPoints::fromGearInfo)
                            .orElse(ItemSkillPoints.EMPTY);
                case CRAFTED -> {
                    ErrorOr<CraftedItemRecipe> errorOrRecipe = WynnBuilderCrafter.craft(item.craft(), data);
                    yield errorOrRecipe.hasError()
                            ? ItemSkillPoints.EMPTY
                            : ItemSkillPoints.fromRecipe(errorOrRecipe.getValue());
                }
                case CUSTOM ->
                    item.customItem()
                            .map(custom -> ItemSkillPoints.fromCraftedGear(custom.item(), custom.craftedTier()))
                            .orElse(ItemSkillPoints.EMPTY);
            };
        };

        // WynnBuilder equips armor from boots to helmet, then accessories, and finally the guild tome, see
        // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/builder/builder_graph.js#L552-L562
        List<ItemSkillPoints> equipOrder = Stream.concat(
                        IntStream.of(3, 2, 1, 0, 4, 5, 6, 7).mapToObj(getSkillPoints),
                        tomes
                                .get(GUILD_TOME_SLOT)
                                .flatMap(id -> data.getTomeInfo(id, TomeType.GUILD_TOME))
                                .map(ItemSkillPoints::fromTomeInfo)
                                .stream())
                .toList();
        return EquipmentSkillPoints.calculate(equipOrder, getSkillPoints.apply(WynnBuilderBuild.WEAPON_SLOT));
    }

    private static List<Optional<Integer>> getTomeIds(Loadout loadout, WynnBuilderData data, List<String> warnings) {
        List<Optional<Integer>> tomes = new ArrayList<>(Collections.nCopies(TOME_SLOTS.size(), Optional.empty()));
        if (!loadout.hasTomes()) return tomes;

        for (SavableTome savableTome : loadout.tomes().getAllTomes()) {
            String name = WynnUtils.normalizeBadString(savableTome.itemName());
            Optional<Integer> id = data.getTomeId(name);
            if (id.isEmpty()) {
                warnings.add(I18n.get("service.wynntils.wynnBuilder.doesNotExist", name));
                continue;
            }

            IntStream.range(0, TOME_SLOTS.size())
                    .filter(slot -> TOME_SLOTS.get(slot) == savableTome.type()
                            && tomes.get(slot).isEmpty())
                    .findFirst()
                    .ifPresent(slot -> tomes.set(slot, id));
        }
        return tomes;
    }

    private static List<String> getAbilityNames(
            WynnBuilderBuild build, ClassType classType, WynnBuilderData data, List<String> warnings) {
        List<String> knownNames = Models.AbilityTree.getAbilityTree(classType).nodes().stream()
                .map(AbilityTreeSkillNode::name)
                .toList();

        List<String> names = new ArrayList<>();
        for (WynnBuilderAbility ability : data.getAbilityTree(classType).decode(build.abilityTreeBits())) {
            findAbilityName(ability.name(), knownNames)
                    .ifPresentOrElse(
                            names::add,
                            () -> warnings.add(
                                    I18n.get("service.wynntils.wynnBuilder.unknownAbility", ability.name())));
        }
        return names;
    }

    private static List<Boolean> getAbilityTreeBits(
            List<String> names, ClassType classType, WynnBuilderData data, List<String> warnings) {
        WynnBuilderAbilityTree tree = data.getAbilityTree(classType);
        Map<String, Integer> idsByName = tree.getAbilities().stream()
                .collect(Collectors.toMap(WynnBuilderAbility::name, WynnBuilderAbility::id));

        Set<Integer> unlockedIds = names.stream()
                .map(name -> {
                    Optional<String> knownName = findAbilityName(name, idsByName.keySet());
                    if (knownName.isEmpty()) {
                        warnings.add(I18n.get("service.wynntils.wynnBuilder.doesNotExist", name));
                    }
                    return knownName;
                })
                .flatMap(Optional::stream)
                .map(idsByName::get)
                .collect(Collectors.toSet());
        List<Boolean> bits = tree.encode(unlockedIds);

        // Only abilities that are connected to the first one can be stored
        if (tree.decode(bits).size() < unlockedIds.size()) {
            warnings.add(I18n.get("service.wynntils.wynnBuilder.disconnectedAbilities"));
        }
        return bits;
    }

    private static List<String> getAspectNames(
            WynnBuilderBuild build, ClassType classType, WynnBuilderData data, List<String> warnings) {
        List<String> names = new ArrayList<>();
        for (WynnBuilderAspect buildAspect :
                build.aspects().stream().flatMap(Optional::stream).toList()) {
            Optional<String> name = data.getAspectName(classType, buildAspect.id());
            if (name.isPresent() && Models.Aspect.getAspectInfo(name.get()) != null) {
                names.add(name.get());
            } else {
                warnings.add(
                        I18n.get("service.wynntils.wynnBuilder.unknownAspect", name.orElse("#" + buildAspect.id())));
            }
        }
        return names;
    }

    private static List<Optional<WynnBuilderAspect>> getAspects(
            List<String> names, ClassType classType, WynnBuilderData data, List<String> warnings) {
        int slots = data.getConstants().aspectSlots();
        List<Optional<WynnBuilderAspect>> aspects = new ArrayList<>();
        for (String name : names) {
            if (aspects.size() == slots) break;

            String aspectName = WynnUtils.stripItemNameMarkers(name);
            Optional<Integer> id = data.getAspectId(classType, aspectName);
            AspectInfo aspectInfo = Models.Aspect.getAspectInfo(aspectName);
            if (id.isEmpty() || aspectInfo == null) {
                warnings.add(I18n.get("service.wynntils.wynnBuilder.doesNotExist", name));
                continue;
            }

            // Loadouts don't contain the tier, so use the one the player owns
            int maxTier = aspectInfo.effects().size();
            int tier = Models.Aspect.getAspectTierByName(aspectName).orElse(maxTier);
            aspects.add(Optional.of(new WynnBuilderAspect(id.get(), Math.clamp(tier, 1, maxTier))));
        }

        while (aspects.size() < slots) {
            aspects.add(Optional.empty());
        }
        return aspects;
    }
}
