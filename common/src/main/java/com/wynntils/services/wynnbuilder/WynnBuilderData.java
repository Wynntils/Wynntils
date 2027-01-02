/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.gear.type.GearInfo;
import com.wynntils.models.profession.type.CraftedItemType;
import com.wynntils.models.rewards.type.TomeInfo;
import com.wynntils.models.rewards.type.TomeType;
import com.wynntils.services.wynnbuilder.type.WynnBuilderAbility;
import com.wynntils.services.wynnbuilder.type.WynnBuilderConstants;
import com.wynntils.services.wynnbuilder.type.WynnBuilderEquipment;
import com.wynntils.utils.wynn.WynnUtils;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class WynnBuilderData {
    private final int version;
    private final VersionData data;
    private final VersionData latestData;

    private WynnBuilderData(int version, VersionData data, VersionData latestData) {
        this.version = version;
        this.data = data;
        this.latestData = latestData;
    }

    // Only the last version is complete, all others just contain the changes to the version after them
    public static WynnBuilderData fromJson(JsonArray versions, int version) {
        int latestVersion = versions.size() - 1;
        JsonObject json = new JsonObject();
        applyChanges(json, versions.get(latestVersion).getAsJsonObject());
        VersionData latestData = parse(json);
        if (version == latestVersion) return new WynnBuilderData(version, latestData, latestData);

        for (int i = latestVersion - 1; i >= version; i--) {
            applyChanges(json, versions.get(i).getAsJsonObject());
        }
        return new WynnBuilderData(version, parse(json), latestData);
    }

    public int getVersion() {
        return version;
    }

    public boolean isLatest() {
        return data == latestData;
    }

    public WynnBuilderConstants getConstants() {
        return data.constants();
    }

    public Optional<String> getItemName(int id) {
        return data.getItemName(id);
    }

    public Optional<Integer> getItemId(String name) {
        return findId(data.items(), name);
    }

    public Optional<GearInfo> getGearInfo(int id) {
        // Items keep their id when they are renamed, so the latest name is used if the old one does not exist anymore
        return Stream.of(data, latestData)
                .flatMap(versionData -> versionData.getItemName(id).stream())
                .map(Models.Gear::getGearInfoFromDisplayName)
                .filter(Objects::nonNull)
                .findFirst();
    }

    public Optional<String> getTomeName(int id) {
        return data.getTomeName(id);
    }

    public Optional<Integer> getTomeId(String name) {
        return findId(data.tomes(), name);
    }

    public Optional<TomeInfo> getTomeInfo(int id, TomeType type) {
        // Tomes also keep their id when they are renamed, but a few ids are now used for a tome of a different type
        return Stream.of(data, latestData)
                .flatMap(versionData -> versionData.getTomeName(id).stream())
                .map(Models.Rewards::getTomeInfoFromDisplayName)
                .filter(Objects::nonNull)
                .filter(tomeInfo -> tomeInfo.type() == type)
                .findFirst();
    }

    public Optional<Recipe> getRecipe(int id) {
        return Optional.ofNullable(data.recipes().get(id)).map(Recipe::fromName);
    }

    public Optional<String> getIngredientName(int id) {
        return Optional.ofNullable(data.ingredients().get(id));
    }

    public Optional<String> getAspectName(ClassType classType, int id) {
        return Optional.ofNullable(getAspects(classType).get(id));
    }

    public Optional<Integer> getAspectId(ClassType classType, String name) {
        return findId(getAspects(classType), name);
    }

    public WynnBuilderAbilityTree getAbilityTree(ClassType classType) {
        // The order of the abilities in links depends on their ids
        return new WynnBuilderAbilityTree(data.abilities().get(classType).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new WynnBuilderAbility(
                        entry.getKey(),
                        entry.getValue().name(),
                        entry.getValue().parents()))
                .toList());
    }

    public ClassType getClassType(WynnBuilderEquipment weapon) {
        Optional<ClassType> classType = switch (weapon.kind()) {
            case EMPTY -> Optional.empty();
            case NORMAL ->
                getGearInfo(weapon.id()).map(gearInfo -> gearInfo.type().getClassReq());
            case CRAFTED -> getRecipe(weapon.id()).map(recipe -> recipe.type().getItemClassType());
            case CUSTOM ->
                weapon.customItem()
                        .map(customItem -> customItem.item().getGearType().getClassReq());
        };
        return classType.orElse(ClassType.NONE);
    }

    private Map<Integer, String> getAspects(ClassType classType) {
        return data.aspects().getOrDefault(classType, Map.of());
    }

    private static Optional<Integer> findId(Map<Integer, String> names, String name) {
        return names.entrySet().stream()
                .filter(entry -> WynnUtils.normalizeBadString(entry.getValue()).equals(name))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private static VersionData parse(JsonObject json) {
        return Managers.Json.GSON.fromJson(json, VersionData.class);
    }

    private static void applyChanges(JsonObject target, JsonObject changes) {
        for (Map.Entry<String, JsonElement> entry : changes.entrySet()) {
            String key = entry.getKey();
            JsonElement change = entry.getValue();
            if (change.isJsonNull()) {
                target.remove(key);
            } else if (change.isJsonObject()) {
                if (!target.has(key)) {
                    target.add(key, new JsonObject());
                }
                applyChanges(target.getAsJsonObject(key), change.getAsJsonObject());
            } else {
                target.add(key, change);
            }
        }
    }

    public record Recipe(CraftedItemType type, int minLevel, int maxLevel) {
        // Recipes are named like "Ring-113-115"
        private static Recipe fromName(String name) {
            String[] parts = name.split("-");
            return new Recipe(
                    CraftedItemType.fromString(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        }
    }

    private record VersionData(
            WynnBuilderConstants constants,
            Map<Integer, String> items,
            Map<Integer, Integer> replacedItems,
            Map<Integer, String> tomes,
            Map<Integer, Integer> replacedTomes,
            Map<Integer, String> ingredients,
            Map<Integer, String> recipes,
            Map<ClassType, Map<Integer, String>> aspects,
            Map<ClassType, Map<Integer, Ability>> abilities) {
        private Optional<String> getItemName(int id) {
            return Optional.ofNullable(items.get(replacedItems.getOrDefault(id, id)))
                    .map(WynnUtils::normalizeBadString);
        }

        private Optional<String> getTomeName(int id) {
            return Optional.ofNullable(tomes.get(replacedTomes.getOrDefault(id, id)))
                    .map(WynnUtils::normalizeBadString);
        }
    }

    private record Ability(String name, List<Integer> parents) {}
}
