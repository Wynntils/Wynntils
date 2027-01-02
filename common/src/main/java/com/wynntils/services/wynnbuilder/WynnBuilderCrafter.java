/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder;

import com.wynntils.core.components.Models;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.gear.type.GearRequirements;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.ingredients.type.IngredientInfo;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.items.items.game.IngredientItem;
import com.wynntils.models.items.items.game.MaterialItem;
import com.wynntils.models.items.items.game.PowderItem;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.models.profession.type.CraftedItemType;
import com.wynntils.models.profession.type.MaterialInfo;
import com.wynntils.models.profession.type.RecipeInfo;
import com.wynntils.models.stats.type.StatActualValue;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCraft;
import com.wynntils.utils.EnumUtils;
import com.wynntils.utils.type.CappedValue;
import com.wynntils.utils.type.ErrorOr;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.resources.language.I18n;

// Links don't contain any rolls, so the highest possible values are used, just like in WynnBuilder
public final class WynnBuilderCrafter {
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/load_ing.js#L103
    private static final int NO_INGREDIENT = 4000;
    // Powders are ordered by element first, then by tier, see
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/load_ing.js#L114-L129
    private static final int FIRST_POWDER = NO_INGREDIENT + 1;
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/powders.js#L4
    private static final int POWDER_TIERS = 7;
    // The elements are in the same order as in
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/build_utils.js#L57
    // without neutral
    private static final Powder[] POWDERS = Powder.values();

    public static ErrorOr<CraftedItemRecipe> craft(WynnBuilderCraft craft, WynnBuilderData data) {
        Optional<WynnBuilderData.Recipe> recipe =
                data.getRecipe(craft.recipeId()).filter(value -> value.type().isGear());
        if (recipe.isEmpty()) {
            return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.unknownRecipe", "#" + craft.recipeId()));
        }

        CraftedItemType type = recipe.get().type();
        int minLevel = recipe.get().minLevel();
        int maxLevel = recipe.get().maxLevel();
        Optional<RecipeInfo> recipeInfo = Models.Crafting.getRecipeInfo(type, minLevel, maxLevel);
        if (recipeInfo.isEmpty()) {
            return ErrorOr.error(I18n.get(
                    "service.wynntils.wynnBuilder.unknownRecipe",
                    EnumUtils.toNiceString(type) + " " + minLevel + "-" + maxLevel));
        }

        List<MaterialItem> materials = new ArrayList<>();
        for (String materialName : recipeInfo.get().recipe().keySet()) {
            Optional<MaterialInfo> materialInfo = Models.Profession.getMaterialInfoFromApiName(materialName);
            if (materialInfo.isEmpty()) {
                return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.unknownMaterial", materialName));
            }

            materials.add(
                    new MaterialItem(materialInfo.get(), craft.materialTiers().get(materials.size())));
        }

        Map<Integer, IngredientItem> ingredients = new HashMap<>();
        Map<Integer, PowderItem> powders = new HashMap<>();
        for (int slot = 0; slot < craft.ingredientIds().size(); slot++) {
            int id = craft.ingredientIds().get(slot);
            if (id == NO_INGREDIENT) continue;

            int powder = id - FIRST_POWDER;
            if (powder >= 0 && powder < POWDERS.length * POWDER_TIERS) {
                powders.put(
                        slot,
                        new PowderItem(Models.Element.getPowderTierInfo(
                                POWDERS[powder / POWDER_TIERS], powder % POWDER_TIERS + 1)));
                continue;
            }

            Optional<String> name = data.getIngredientName(id);
            Optional<IngredientInfo> ingredientInfo = name.flatMap(WynnBuilderCrafter::findIngredient);
            if (ingredientInfo.isEmpty()) {
                return ErrorOr.error(I18n.get("service.wynntils.wynnBuilder.unknownIngredient", name.orElse("#" + id)));
            }

            ingredients.put(slot, new IngredientItem(ingredientInfo.get()));
        }

        return ErrorOr.of(Models.Crafting.buildCraftedItem(
                type,
                materials.getFirst(),
                materials.getLast(),
                ingredients,
                powders,
                minLevel,
                maxLevel,
                craft.attackSpeed()));
    }

    public static CraftedGearItem toItem(CraftedItemRecipe recipe, List<Pair<Powder, Integer>> powders) {
        CraftedItemType type = recipe.getCraftedItemType();
        ClassType classType = type.getItemClassType();
        int durability = recipe.getDurabilityOrDuration().high();

        return new CraftedGearItem(
                "Crafted " + EnumUtils.toNiceString(type),
                GearType.valueOf(type.name()),
                (int) Math.round(recipe.getAverageDps().b()),
                recipe.getHealth().high(),
                new CappedValue(durability, durability),
                type.isWeapon() ? recipe.getAttackSpeed() : null,
                recipe.getDamages().stream()
                        .map(damage -> Pair.of(damage.a(), damage.b().getLast()))
                        .toList(),
                recipe.getDefences(),
                new GearRequirements(
                        recipe.getLevel().high(),
                        classType == ClassType.NONE ? Optional.empty() : Optional.of(classType),
                        recipe.getSkillRequirements(),
                        Optional.empty()),
                null,
                recipe.getIdentifications().stream()
                        .filter(stat -> stat.b().high() != 0)
                        // Spell costs have the opposite sign in items
                        .map(stat -> new StatActualValue(
                                stat.a(),
                                stat.a().calculateAsInverted()
                                        ? -stat.b().high()
                                        : stat.b().high(),
                                RangedValue.NONE,
                                false))
                        .toList(),
                // Accessories can't have powders
                type.isAccessory() ? 0 : recipe.getPowderSlots(),
                powders,
                0);
    }

    private static Optional<IngredientInfo> findIngredient(String name) {
        // The internal name is only known for some ingredients
        return Optional.ofNullable(Models.Ingredient.getIngredientInfoFromApiName(name))
                .or(() -> Optional.ofNullable(Models.Ingredient.getIngredientInfoFromName(name)));
    }
}
