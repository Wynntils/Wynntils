/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.profession;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.net.DownloadRegistry;
import com.wynntils.mc.event.ContainerCloseEvent;
import com.wynntils.mc.event.SetSlotEvent;
import com.wynntils.models.containers.containers.CraftingStationContainer;
import com.wynntils.models.elements.ElementModel;
import com.wynntils.models.elements.type.Element;
import com.wynntils.models.elements.type.PowderTierInfo;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.ingredients.type.IngredientInfo;
import com.wynntils.models.ingredients.type.IngredientPosition;
import com.wynntils.models.items.items.game.IngredientItem;
import com.wynntils.models.items.items.game.MaterialItem;
import com.wynntils.models.items.items.game.PowderItem;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.models.profession.type.CraftedItemType;
import com.wynntils.models.profession.type.RecipeInfo;
import com.wynntils.models.stats.type.DamageType;
import com.wynntils.models.stats.type.StatType;
import com.wynntils.utils.StringUtils;
import com.wynntils.utils.mc.LoreUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.type.RangedValue;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;

/**
 * A lot of the logic for determing the stats of items when crafted were done with the assistance of WynnBuilder
 * https://github.com/wynnbuilder/wynnbuilder.github.io
 */
public class CraftingModel extends Model {
    private static final Pattern CRAFTING_LEVEL_PATTERN =
            Pattern.compile("§7 - §f(?<type>.+?) §7\\[Lv\\. (?<minLevel>\\d+)(\\.0)? to (?<maxLevel>\\d+)(\\.0)?\\]");
    private static final String CRAFTING_NAME = "§cCrafting...";

    // Modifier values sourced from
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/39b38ebc6886f64985a67266e6a307ecc9b7dcd3/js/load_ing.js#L112
    private static final List<PowderCraftingModifiers> POWDER_CRAFTING_MODIFIERS = List.of(
            new PowderCraftingModifiers(35, 0),
            new PowderCraftingModifiers(52.5, 0),
            new PowderCraftingModifiers(70, 10),
            new PowderCraftingModifiers(91, 20),
            new PowderCraftingModifiers(112, 28),
            new PowderCraftingModifiers(133, 36),
            new PowderCraftingModifiers(154, 44));

    private final RecipeInfoRegistry recipeInfoRegistry = new RecipeInfoRegistry();

    private CraftedItemType craftedItemType;
    private MaterialItem materialOne;
    private MaterialItem materialTwo;
    private Map<Integer, IngredientItem> ingredientItems = new HashMap<>();
    private Map<Integer, PowderItem> powderItems = new HashMap<>();
    private int minLevel = -1;
    private int maxLevel = -1;

    private CraftedItemRecipe currentCraftedItem;
    private boolean validCraft = false;
    private GearAttackSpeed gearAttackSpeed = GearAttackSpeed.NORMAL;

    public CraftingModel() {
        super(List.of());
    }

    @Override
    public void registerDownloads(DownloadRegistry registry) {
        recipeInfoRegistry.registerDownloads(registry);
    }

    @SubscribeEvent
    public void onSetSlot(SetSlotEvent.Post event) {
        if (Objects.equals(event.getContainer(), McUtils.inventory())) return;
        if (!(Models.Container.getCurrentContainer() instanceof CraftingStationContainer container)) return;

        int slot = event.getSlot();
        ItemStack itemStack = event.getItemStack();
        if (slot == container.MATERIAL_SLOT_ONE) {
            Optional<MaterialItem> materialItemOpt = Models.Item.asWynnItem(itemStack, MaterialItem.class);
            if (materialItemOpt.isPresent()) {
                materialOne = materialItemOpt.get();
            } else {
                materialOne = null;
            }
        } else if (slot == container.MATERIAL_SLOT_TWO) {
            Optional<MaterialItem> materialItemOpt = Models.Item.asWynnItem(itemStack, MaterialItem.class);
            if (materialItemOpt.isPresent()) {
                materialTwo = materialItemOpt.get();
            } else {
                materialTwo = null;
            }
        } else if (container.INGREDIENT_SLOTS.contains(slot)) {
            int ingredientSlot = container.INGREDIENT_SLOTS.indexOf(slot);
            Optional<IngredientItem> ingredientItemOpt = Models.Item.asWynnItem(itemStack, IngredientItem.class);
            Optional<PowderItem> powderItemOpt = Models.Item.asWynnItem(itemStack, PowderItem.class);

            if (ingredientItemOpt.isPresent()) {
                ingredientItems.put(ingredientSlot, ingredientItemOpt.get());
            } else if (powderItemOpt.isPresent()) {
                powderItems.put(ingredientSlot, powderItemOpt.get());
            } else {
                ingredientItems.remove(ingredientSlot);
                powderItems.remove(ingredientSlot);
            }
        } else if (slot == container.CRAFT_SLOT && !itemStack.isEmpty()) {
            Matcher matcher = LoreUtils.matchLoreLine(itemStack, 1, CRAFTING_LEVEL_PATTERN);
            if (matcher.matches()) {
                craftedItemType = CraftedItemType.fromString(matcher.group("type"));
                minLevel = Integer.parseInt(matcher.group("minLevel"));
                maxLevel = Integer.parseInt(matcher.group("maxLevel"));
            } else if (!CRAFTING_NAME.equals(itemStack.getHoverName().getString())) {
                // Only reset these if the item is not currently being crafted
                craftedItemType = null;
                minLevel = -1;
                maxLevel = -1;
            }
        }

        validCraft = craftedItemType != null
                && materialOne != null
                && materialTwo != null
                && minLevel != -1
                && maxLevel != -1;

        if (validCraft) {
            currentCraftedItem = buildCraftedItem(
                    craftedItemType,
                    materialOne,
                    materialTwo,
                    ingredientItems,
                    powderItems,
                    minLevel,
                    maxLevel,
                    gearAttackSpeed);
        }
    }

    @SubscribeEvent
    public void onClose(ContainerCloseEvent.Post event) {
        materialOne = null;
        materialTwo = null;
        ingredientItems.clear();
        powderItems.clear();
        minLevel = -1;
        maxLevel = -1;

        validCraft = false;
    }

    public static int[][] createPositionModifierGrid(Map<IngredientPosition, Integer> modifiers) {
        int left = modifiers.getOrDefault(IngredientPosition.LEFT, 0);
        int right = modifiers.getOrDefault(IngredientPosition.RIGHT, 0);
        int above = modifiers.getOrDefault(IngredientPosition.ABOVE, 0);
        int under = modifiers.getOrDefault(IngredientPosition.UNDER, 0);
        int touching = modifiers.getOrDefault(IngredientPosition.TOUCHING, 0);
        int notTouching = modifiers.getOrDefault(IngredientPosition.NOT_TOUCHING, 0);

        return new int[][] {
            {notTouching, above + notTouching, notTouching},
            {notTouching, above + touching, notTouching},
            {left + touching, 0, right + touching},
            {notTouching, under + touching, notTouching},
            {notTouching, under + notTouching, notTouching}
        };
    }

    public boolean hasValidCraft() {
        return validCraft;
    }

    public CraftedItemRecipe getCurrentCraftedItem() {
        return currentCraftedItem;
    }

    public void setAttackSpeed(GearAttackSpeed attackSpeed) {
        this.gearAttackSpeed = switch (attackSpeed) {
            case SLOW, NORMAL, FAST -> attackSpeed;
            default -> {
                WynntilsMod.warn("Unsupported crafted weapon attack speed: " + attackSpeed + ", using Normal");
                yield GearAttackSpeed.NORMAL;
            }
        };

        if (validCraft) {
            currentCraftedItem = buildCraftedItem(
                    craftedItemType,
                    materialOne,
                    materialTwo,
                    ingredientItems,
                    powderItems,
                    minLevel,
                    maxLevel,
                    gearAttackSpeed);
        }
    }

    public GearAttackSpeed getAttackSpeed() {
        return gearAttackSpeed;
    }

    public Optional<RecipeInfo> getRecipeInfo(CraftedItemType craftedItemType, int minLevel, int maxLevel) {
        String recipeName = StringUtils.capitalizeFirst(craftedItemType.name().toLowerCase(Locale.ROOT)) + minLevel
                + "-" + maxLevel;
        return Optional.ofNullable(recipeInfoRegistry.getFromRecipeName(recipeName));
    }

    public CraftedItemRecipe buildCraftedItem(
            CraftedItemType craftedItemType,
            MaterialItem materialOne,
            MaterialItem materialTwo,
            Map<Integer, IngredientItem> ingredientItems,
            Map<Integer, PowderItem> powderItems,
            int minLevel,
            int maxLevel,
            GearAttackSpeed attackSpeed) {
        Optional<RecipeInfo> recipeInfoOpt = getRecipeInfo(craftedItemType, minLevel, maxLevel);
        if (recipeInfoOpt.isEmpty()) {
            WynntilsMod.warn("Recipe not found: " + craftedItemType + " " + minLevel + "-" + maxLevel);
            return null;
        }
        RecipeInfo recipeInfo = recipeInfoOpt.get();

        double statMultiplier = getStatMultiplier(recipeInfo, materialOne, materialTwo);
        List<PowderTierInfo> powders = craftedItemType.isGear()
                ? powderItems.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .map(entry -> entry.getValue().getPowderProfile())
                        .toList()
                : List.of();
        List<Pair<DamageType, List<RangedValue>>> damages = craftedItemType.isWeapon()
                ? getWeaponDamages(recipeInfo.healthOrDamage(), statMultiplier, attackSpeed, powders)
                : List.of();
        Pair<Double, Double> averageDps =
                craftedItemType.isWeapon() ? calculateAverageDps(damages, attackSpeed) : Pair.of(0d, 0d);

        // If it's a consumable (not gear) and it has no ingredients, it only heals
        boolean onlyHeals = !craftedItemType.isGear() && ingredientItems.isEmpty();
        RangedValue health = craftedItemType.isArmor() || onlyHeals
                ? getMultipliedStat(recipeInfo.healthOrDamage(), statMultiplier)
                : RangedValue.NONE;
        double durabilityModifier = 0;
        int powderHealth = 0;
        Map<Element, Integer> defences = new EnumMap<>(Element.class);
        Map<Skill, Integer> skillRequirements = new EnumMap<>(Skill.class);

        for (PowderTierInfo powder : powders) {
            PowderCraftingModifiers stats = POWDER_CRAFTING_MODIFIERS.get(powder.tier() - 1);
            durabilityModifier -= stats.durabilityCost();
            Element element = powder.element().getElement();

            if (stats.skillRequirement() > 0) {
                skillRequirements.merge(Skill.fromElement(element), stats.skillRequirement(), Integer::sum);
            }

            if (!craftedItemType.isWeapon()) {
                powderHealth += powder.health() / 2;
                defences.merge(element, powder.addedDefence() / 2, Integer::sum);
                defences.merge(ElementModel.getOpposingElement(element), -(powder.removedDefence() / 2), Integer::sum);
            }
        }

        Map<StatType, RangedValue> identifications = new LinkedHashMap<>();
        int[] effectiveness = getIngredientEffectiveness(ingredientItems);
        int durationModifier = 0;
        int chargeModifier = 0;

        for (Map.Entry<Integer, IngredientItem> entry : ingredientItems.entrySet()) {
            IngredientInfo ingredient = entry.getValue().getIngredientInfo();
            int percent = effectiveness[entry.getKey()];

            // Round each ingredient separately, position modifiers never scale durability, duration or charges
            if (craftedItemType.isGear()) {
                durabilityModifier += ingredient.durabilityModifier();

                for (Pair<Skill, Integer> requirement : ingredient.skillRequirements()) {
                    int amount = (int) Math.round(requirement.b() * percent / 100.0);
                    skillRequirements.merge(requirement.a(), amount, Integer::sum);
                }
            } else {
                durationModifier += ingredient.duration();
                chargeModifier += ingredient.charges();
            }

            for (Pair<StatType, RangedValue> stat : ingredient.variableStats()) {
                int low = Math.floorDiv(stat.b().low() * percent, 100);
                int high = Math.floorDiv(stat.b().high() * percent, 100);

                // Negative effectiveness reverses the endpoints
                RangedValue range = RangedValue.of(Math.min(low, high), Math.max(low, high));
                identifications.merge(
                        stat.a(), range, (a, b) -> RangedValue.of(a.low() + b.low(), a.high() + b.high()));
            }
        }

        int charges = 0;
        RangedValue durabilityOrDuration;
        if (craftedItemType.isGear()) {
            health = RangedValue.of(health.low() + powderHealth, health.high() + powderHealth);
            durabilityOrDuration =
                    getAdjustedRange(recipeInfo.durabilityOrDuration(), statMultiplier, durabilityModifier, 0);
        } else {
            RangedValue duration = onlyHeals ? recipeInfo.basicDuration() : recipeInfo.durabilityOrDuration();
            charges = Math.max(1, getBaseCharges(recipeInfo.level().low(), onlyHeals) + chargeModifier);
            durabilityOrDuration = getAdjustedRange(duration, statMultiplier, durationModifier, 1);
        }

        // Powder slot levels sourced from
        // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/dcc5ab34432e56495b6bda45d4b58df4b2f67196/js/craft.js#L249-L257
        int powderSlots = 0;
        if (craftedItemType.isArmor() || craftedItemType.isWeapon()) {
            if (minLevel < 30) {
                powderSlots = 1;
            } else if (minLevel < 70) {
                powderSlots = 2;
            } else {
                powderSlots = 3;
            }
        }

        return new CraftedItemRecipe(
                craftedItemType,
                averageDps,
                attackSpeed,
                damages,
                health,
                recipeInfo.level(),
                durabilityOrDuration,
                charges,
                powderSlots,
                defences.entrySet().stream()
                        .filter(entry -> entry.getValue() != 0)
                        .map(entry -> Pair.of(entry.getKey(), entry.getValue()))
                        .toList(),
                skillRequirements.entrySet().stream()
                        .filter(entry -> entry.getValue() > 0)
                        .map(entry -> Pair.of(entry.getKey(), entry.getValue()))
                        .toList(),
                identifications.entrySet().stream()
                        .filter(entry -> !entry.getValue().equals(RangedValue.NONE))
                        .map(entry -> Pair.of(entry.getKey(), entry.getValue()))
                        .toList());
    }

    private static RangedValue getMultipliedStat(RangedValue stat, double multiplier) {
        return RangedValue.of((int) (stat.low() * multiplier), (int) (stat.high() * multiplier));
    }

    private static int[] getIngredientEffectiveness(Map<Integer, IngredientItem> ingredients) {
        int[] effectiveness = {100, 100, 100, 100, 100, 100};

        for (Map.Entry<Integer, IngredientItem> entry : ingredients.entrySet()) {
            Map<IngredientPosition, Integer> modifiers =
                    entry.getValue().getIngredientInfo().positionModifiers();
            if (modifiers.isEmpty()) continue;

            int[][] grid = createPositionModifierGrid(modifiers);
            int source = entry.getKey();

            for (int target : ingredients.keySet()) {
                int row = 2 + target / 2 - source / 2;
                int column = 1 + target % 2 - source % 2;
                effectiveness[target] += grid[row][column];
            }
        }

        return effectiveness;
    }

    private static int getBaseCharges(int level, boolean basic) {
        if (basic || level >= 70) return 3;

        return level >= 30 ? 2 : 1;
    }

    private static RangedValue getAdjustedRange(RangedValue base, double multiplier, double modifier, int minimum) {
        return RangedValue.of(
                Math.max(minimum, (int) Math.floor(Math.round(base.low() * multiplier) + modifier)),
                Math.max(minimum, (int) Math.floor(Math.round(base.high() * multiplier) + modifier)));
    }

    private Pair<Double, Double> calculateAverageDps(
            List<Pair<DamageType, List<RangedValue>>> damages, GearAttackSpeed attackSpeed) {
        double lowRollDamage = 0;
        double highRollDamage = 0;

        for (Pair<DamageType, List<RangedValue>> damage : damages) {
            RangedValue lowRoll = damage.b().getFirst();
            RangedValue highRoll = damage.b().getLast();

            lowRollDamage += lowRoll.low() + lowRoll.high();
            highRollDamage += highRoll.low() + highRoll.high();
        }

        return Pair.of(
                lowRollDamage * attackSpeed.getHitsPerSecond() / 2,
                highRollDamage * attackSpeed.getHitsPerSecond() / 2);
    }

    private static List<Pair<DamageType, List<RangedValue>>> getWeaponDamages(
            RangedValue baseDamage, double statMultiplier, GearAttackSpeed attackSpeed, List<PowderTierInfo> powders) {
        double speedRatio = GearAttackSpeed.NORMAL.getHitsPerSecond() / attackSpeed.getHitsPerSecond();

        RangedValue lowRoll = getNeutralDamage(baseDamage.low(), statMultiplier, speedRatio);
        RangedValue highRoll = getNeutralDamage(baseDamage.high(), statMultiplier, speedRatio);

        Map<DamageType, PowderDamage> powderDamage = new LinkedHashMap<>();
        for (PowderTierInfo powder : powders) {
            DamageType damageType = DamageType.fromElement(powder.element().getElement());
            PowderDamage bonus =
                    new PowderDamage(powder.convertedFromNeutral() / 200.0, powder.min() / 2, powder.max() / 2);
            powderDamage.merge(damageType, bonus, PowderDamage::add);
        }

        Map<DamageType, RangedValue> lowRollDamages = applyPowderDamage(lowRoll, powderDamage);
        Map<DamageType, RangedValue> highRollDamages = applyPowderDamage(highRoll, powderDamage);
        List<Pair<DamageType, List<RangedValue>>> damages = new ArrayList<>();

        for (Map.Entry<DamageType, RangedValue> entry : lowRollDamages.entrySet()) {
            damages.add(Pair.of(entry.getKey(), List.of(entry.getValue(), highRollDamages.get(entry.getKey()))));
        }

        return damages;
    }

    private static Map<DamageType, RangedValue> applyPowderDamage(
            RangedValue neutral, Map<DamageType, PowderDamage> powderDamage) {
        Map<DamageType, RangedValue> damages = new EnumMap<>(DamageType.class);
        double neutralMin = neutral.low();
        double neutralMax = neutral.high();

        for (Map.Entry<DamageType, PowderDamage> entry : powderDamage.entrySet()) {
            PowderDamage powder = entry.getValue();
            double conversion = Math.min(1, powder.conversion());
            double convertedMin = neutralMin * conversion;
            double convertedMax = neutralMax * conversion;

            neutralMin -= convertedMin;
            neutralMax -= convertedMax;

            damages.put(entry.getKey(), RangedValue.of((int) Math.floor(convertedMin + powder.min()), (int)
                    Math.floor(convertedMax + powder.max())));
        }

        damages.put(DamageType.NEUTRAL, RangedValue.of((int) Math.floor(neutralMin), (int) Math.floor(neutralMax)));

        return damages;
    }

    private static RangedValue getNeutralDamage(int baseDamage, double statMultiplier, double speedRatio) {
        double scaledDamage = Math.floor(baseDamage * statMultiplier);
        int speedAdjustedDamage = (int) Math.floor(scaledDamage * speedRatio);

        return RangedValue.of((int) Math.floor(speedAdjustedDamage * 0.9), (int) Math.floor(speedAdjustedDamage * 1.1));
    }

    private static double getStatMultiplier(RecipeInfo recipeInfo, MaterialItem materialOne, MaterialItem materialTwo) {
        String nameOne = materialOne.getMaterialInfo().apiName();
        String nameTwo = materialTwo.getMaterialInfo().apiName();

        Integer amountOne = recipeInfo.recipe().get(nameOne);
        Integer amountTwo = recipeInfo.recipe().get(nameTwo);

        double multiplierOne = getMaterialTierMultiplier(materialOne.getQualityTier());
        double multiplierTwo = getMaterialTierMultiplier(materialTwo.getQualityTier());

        return (amountOne * multiplierOne + amountTwo * multiplierTwo) / (amountOne + amountTwo);
    }

    private static double getMaterialTierMultiplier(int tier) {
        return switch (tier) {
            case 1 -> 1.0;
            case 2 -> 1.25;
            case 3 -> 1.4;
            default -> {
                WynntilsMod.warn("Invalid material tier: " + tier);
                yield 1.0;
            }
        };
    }

    private record PowderCraftingModifiers(double durabilityCost, int skillRequirement) {}

    private record PowderDamage(double conversion, int min, int max) {
        private PowderDamage add(PowderDamage other) {
            return new PowderDamage(conversion + other.conversion, min + other.min, max + other.max);
        }
    }
}
