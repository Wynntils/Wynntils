/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.character;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.handlers.container.type.ContainerContent;
import com.wynntils.mc.event.ScreenClosedEvent;
import com.wynntils.models.character.type.MenuSkillPoints;
import com.wynntils.models.character.type.SavableGear;
import com.wynntils.models.character.type.SavableSkillPointSet;
import com.wynntils.models.character.type.SkillPointGear;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.encoding.type.EncodingSettings;
import com.wynntils.models.items.encoding.type.ItemType;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.items.items.game.GearItem;
import com.wynntils.models.items.items.game.TomeItem;
import com.wynntils.models.stats.type.SkillStatType;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemSkillPoints;
import com.wynntils.utils.EncodedByteBuffer;
import com.wynntils.utils.mc.LoreUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.ErrorOr;
import com.wynntils.utils.wynn.ContainerUtils;
import com.wynntils.utils.wynn.InventoryUtils;
import com.wynntils.utils.wynn.ItemUtils;
import com.wynntils.utils.wynn.WynnUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;

public final class SkillPointModel extends Model {
    private static final int SKILL_POINT_TOME_SLOT = 4;
    private static final Pattern SANITIZE_PATTERN = Pattern.compile("[^a-zA-Z0-9'\\-.,!?\\s]");
    public static final SkillPointContainerQueries SKILL_POINT_CONTAINER_QUERIES = new SkillPointContainerQueries();

    private boolean cancelScreenClosing = false;
    private boolean applyingToOpenMenu = false;

    private Map<Skill, Integer> totalSkillPoints = new EnumMap<>(Skill.class);
    private Map<Skill, Integer> gearSkillPoints = new EnumMap<>(Skill.class);
    private Map<Skill, Integer> craftedSkillPoints = new EnumMap<>(Skill.class);
    private Map<Skill, Integer> tomeSkillPoints = new EnumMap<>(Skill.class);
    private Map<Skill, Integer> statusEffectSkillPoints = new EnumMap<>(Skill.class);
    private Map<Skill, Integer> setBonusSkillPoints = new EnumMap<>(Skill.class);
    private Map<Skill, Integer> assignedSkillPoints = new EnumMap<>(Skill.class);

    public SkillPointModel() {
        super(List.of());
    }

    @SubscribeEvent
    public void onScreenClose(ScreenClosedEvent.Pre e) {
        if (!cancelScreenClosing || !(e.getScreen() instanceof BuildLoadoutsScreen)) return;
        e.setCanceled(true);
    }

    public void saveCurrentSkillPointsAndItems(String name) {
        SavableSkillPointSet skillPointSet = getCurrentSkillPointsAndItems();
        Services.loadout.saveSkillPointLoadoutAndTomes(name, skillPointSet, Models.Character.getCurrentTomeSet());
        WynntilsMod.info("Saved skill point build: " + name + " " + skillPointSet);
    }

    public SavableSkillPointSet getCurrentSkillPointsAndItems() {
        int[] skillPoints = Arrays.stream(Skill.values())
                .mapToInt(this::getAssignedSkillPoints)
                .toArray();
        // Empty slots have to be saved too, as the position of an item determines its slot
        List<SavableGear> armourSavableGears = InventoryUtils.getArmor(McUtils.player()).stream()
                .map(itemStack -> toSavableGear(itemStack).orElseGet(SavableGear::new))
                .toList();
        List<SavableGear> accessorySavableGears = InventoryUtils.getAccessories(McUtils.player()).stream()
                .map(itemStack -> toSavableGear(itemStack).orElseGet(SavableGear::new))
                .toList();
        SavableGear weaponSavableGear = Models.Inventory.getHeldOrHotbarWeapon()
                .flatMap(this::toSavableGear)
                .orElse(null);

        return new SavableSkillPointSet(skillPoints, weaponSavableGear, armourSavableGears, accessorySavableGears);
    }

    public void loadLoadout(String name, Consumer<String> onError, Runnable onComplete) {
        ContainerUtils.closeBackgroundContainer();

        SavableSkillPointSet target = Services.loadout.getSkillPointLoadout(name);
        if (target == null) {
            if (onError != null) {
                onError.accept(I18n.get("model.wynntils.skillPoint.loadoutNotFound", name));
            }
            return;
        }

        int[] assigned = Arrays.stream(Skill.values())
                .mapToInt(this::getAssignedSkillPoints)
                .toArray();

        cancelScreenClosing = true;

        SKILL_POINT_CONTAINER_QUERIES.loadSkillPoints(
                assigned,
                target.getSkillPointsAsArray(),
                msg -> {
                    if (onError != null) {
                        onError.accept(msg);
                    }
                    cancelScreenClosing = false;
                },
                () -> {
                    // Update local cache directly instead of running a conflicting container query
                    for (int i = 0; i < Skill.values().length; i++) {
                        assignedSkillPoints.put(Skill.values()[i], target.getSkillPointsAsArray()[i]);
                    }

                    calculateTotalSkillPoints();

                    if (onComplete != null) {
                        onComplete.run();
                    }

                    cancelScreenClosing = false;
                });
    }

    public void applyForEquipment(Consumer<String> onError, Consumer<String> onComplete) {
        if (applyingToOpenMenu) return;

        AbstractContainerMenu menu = McUtils.containerMenu();
        Optional<MenuSkillPoints> menuPoints = SkillPointContainerQueries.getMenuSkillPoints(menu.getItems());
        if (menuPoints.isEmpty()) {
            onError.accept(I18n.get("model.wynntils.skillPoint.unreadableMenu"));
            return;
        }

        ErrorOr<List<SkillPointGear>> wornGear = getWornSkillPointGear();
        if (wornGear.hasError()) {
            onError.accept(wornGear.getError());
            return;
        }

        Optional<SkillPointGear> weapon = getSkillPointWeapon();

        ErrorOr<int[]> target = SkillPointCalculator.calculateTarget(
                menuPoints.get(),
                wornGear.getValue().stream().map(SkillPointGear::skillPoints).toList(),
                weapon.map(SkillPointGear::skillPoints).orElse(WynnBuilderItemSkillPoints.EMPTY));
        if (target.hasError()) {
            WynntilsMod.warn("Failed to calculate skill points for "
                    + wornGear.getValue().stream().map(SkillPointGear::name).toList() + " and weapon "
                    + weapon.map(SkillPointGear::name).orElse("none") + " with "
                    + Arrays.toString(menuPoints.get().gear()) + " from gear: " + target.getError());
            onError.accept(target.getError());
            return;
        }

        if (Arrays.equals(menuPoints.get().assigned(), target.getValue())) {
            onComplete.accept(I18n.get("model.wynntils.skillPoint.alreadyEnough"));
            return;
        }

        // Without any assigned points there is nothing to reset
        boolean needsReset = Arrays.stream(menuPoints.get().assigned()).anyMatch(points -> points != 0);
        if (needsReset && !menuPoints.get().canReset()) {
            onError.accept(I18n.get("model.wynntils.skillPoint.notInTown"));
            return;
        }

        String result = weapon.map(gear -> I18n.get("model.wynntils.skillPoint.appliedWithWeapon", gear.name()))
                .orElseGet(() -> I18n.get("model.wynntils.skillPoint.applied"));

        applyingToOpenMenu = true;
        Consumer<String> finishWithError = error -> {
            applyingToOpenMenu = false;
            onError.accept(error);
        };
        SKILL_POINT_CONTAINER_QUERIES.resetOpenMenu(
                menu,
                finishWithError,
                () -> SKILL_POINT_CONTAINER_QUERIES.applyToOpenMenu(menu, target.getValue(), finishWithError, () -> {
                    applyingToOpenMenu = false;
                    onComplete.accept(result);
                }));
    }

    // Only contains gear that can be used with enough skill points
    private static ErrorOr<List<SkillPointGear>> getWornSkillPointGear() {
        List<ItemStack> wornItems = Stream.concat(
                        InventoryUtils.getArmor(McUtils.player()).stream(),
                        InventoryUtils.getAccessories(McUtils.player()).stream())
                .filter(itemStack -> !itemStack.isEmpty() && !ItemUtils.isEmptyAccessorySlot(itemStack))
                .toList();

        List<SkillPointGear> gear = new ArrayList<>();
        for (ItemStack itemStack : wornItems) {
            Optional<SkillPointGear> item = SkillPointGear.fromItemStack(itemStack);
            if (item.isEmpty()) {
                return ErrorOr.error(I18n.get(
                        "model.wynntils.skillPoint.unreadableItem",
                        WynnUtils.stripItemNameMarkers(itemStack.getHoverName().getString(), false)));
            }
            if (item.get().requirements().meetsNonSkillRequirements()) {
                gear.add(item.get());
            }
        }

        return ErrorOr.of(gear);
    }

    private static Optional<SkillPointGear> getSkillPointWeapon() {
        return Models.Inventory.getHeldAndHotbarItems()
                .filter(ItemUtils::isWeapon)
                .map(SkillPointGear::fromItemStack)
                .flatMap(Optional::stream)
                .filter(weapon -> weapon.requirements().meetsNonSkillRequirements())
                .findFirst();
    }

    /**
     * Closes any open containers (but not the screen shown) then queries compass (and tome menus) depending on if
     * tomes have been unlocked.
     */
    public void populateSkillPoints(Consumer<String> onError, Runnable onComplete) {
        ContainerUtils.closeBackgroundContainer();

        Managers.TickScheduler.scheduleNextTick(() -> {
            assignedSkillPoints = new EnumMap<>(Skill.class);
            calculateGearSkillPoints();
            calculateStatusEffectSkillPoints();
            Models.Character.queryAssignedAndTomeSkillPoints(onError, onComplete);
        });
    }

    public int getTotalSkillPoints(Skill skill) {
        return totalSkillPoints.getOrDefault(skill, 0);
    }

    public int getTotalSum() {
        return totalSkillPoints.values().stream().reduce(0, Integer::sum);
    }

    public int getGearSkillPoints(Skill skill) {
        return gearSkillPoints.getOrDefault(skill, 0);
    }

    public int getGearSum() {
        return gearSkillPoints.values().stream().reduce(0, Integer::sum);
    }

    public int getCraftedSkillPoints(Skill skill) {
        return craftedSkillPoints.getOrDefault(skill, 0);
    }

    public int getCraftedSum() {
        return craftedSkillPoints.values().stream().reduce(0, Integer::sum);
    }

    public int getTomeSkillPoints(Skill skill) {
        return tomeSkillPoints.getOrDefault(skill, 0);
    }

    public int getTomeSum() {
        return tomeSkillPoints.values().stream().reduce(0, Integer::sum);
    }

    public int getStatusEffectSkillPoints(Skill skill) {
        return statusEffectSkillPoints.getOrDefault(skill, 0);
    }

    public int getStatusEffectsSum() {
        return statusEffectSkillPoints.values().stream().reduce(0, Integer::sum);
    }

    public int getSetBonusSkillPoints(Skill skill) {
        return setBonusSkillPoints.getOrDefault(skill, 0);
    }

    public int getSetBonusSum() {
        return setBonusSkillPoints.values().stream().reduce(0, Integer::sum);
    }

    public int getAssignedSkillPoints(Skill skill) {
        return assignedSkillPoints.getOrDefault(skill, 0);
    }

    public int getAssignedSum() {
        return assignedSkillPoints.values().stream().reduce(0, Integer::sum);
    }

    /**
     * @return true if any skills are assigned outside of the 0-100 range.
     */
    public boolean hasIllegalAssigned() {
        for (Skill skill : Skill.values()) {
            if (getAssignedSkillPoints(skill) < 0 || getAssignedSkillPoints(skill) > 100) {
                return true;
            }
        }
        return false;
    }

    private Optional<SavableGear> toSavableGear(ItemStack itemStack) {
        Optional<WynnItem> wynnItemOptional = Models.Item.getWynnItem(itemStack);
        if (wynnItemOptional.isEmpty()) return Optional.empty();

        WynnItem wynnItem = wynnItemOptional.get();
        ErrorOr<EncodedByteBuffer> errorOrEncoded =
                Models.ItemEncoding.encodeItem(wynnItem, new EncodingSettings(true, true));
        if (errorOrEncoded.hasError()) {
            WynntilsMod.warn(
                    "Failed to encode " + itemStack.getHoverName().getString() + ": " + errorOrEncoded.getError());
            return Optional.empty();
        }

        ItemType itemType = wynnItem instanceof CraftedGearItem ? ItemType.CRAFTED_GEAR : ItemType.GEAR;
        String itemName =
                SANITIZE_PATTERN.matcher(itemStack.getHoverName().getString()).replaceAll("");
        return Optional.of(new SavableGear(errorOrEncoded.getValue().toBase64String(), itemName, itemType));
    }

    private void calculateGearSkillPoints() {
        gearSkillPoints = new EnumMap<>(Skill.class);
        craftedSkillPoints = new EnumMap<>(Skill.class);
        setBonusSkillPoints = new EnumMap<>(Skill.class);

        for (ItemStack itemStack : Models.Inventory.getEquippedItems()) {
            calculateSingleGearSkillPoints(itemStack);
        }

        Models.Set.getUniqueSetNames().forEach(name -> {
            int trueCount = Models.Set.getTrueCount(name);
            Models.Set.getSetInfo(name).getBonusForItems(trueCount).minor().forEach((bonus, value) -> {
                if (bonus instanceof SkillStatType skillStat) {
                    setBonusSkillPoints.merge(skillStat.getSkill(), value, Integer::sum);
                }
            });
        });
    }

    private void calculateSingleGearSkillPoints(ItemStack itemStack) {
        Optional<WynnItem> wynnItemOptional = Models.Item.getWynnItem(itemStack);
        if (wynnItemOptional.isEmpty()) return; // Empty slot

        if (wynnItemOptional.get() instanceof GearItem gear) {
            gear.getIdentifications().forEach(x -> {
                if (x.statType() instanceof SkillStatType skillStat) {
                    gearSkillPoints.merge(skillStat.getSkill(), x.value(), Integer::sum);
                }
            });

        } else if (wynnItemOptional.get() instanceof CraftedGearItem craftedGear) {
            craftedGear.getIdentifications().forEach(x -> {
                if (x.statType() instanceof SkillStatType skillStat) {
                    craftedSkillPoints.merge(skillStat.getSkill(), x.value(), Integer::sum);
                }
            });
        } else {
            WynntilsMod.warn("Skill Point Model failed to parse gear: " + LoreUtils.getStringLore(itemStack));
        }
    }

    public void processAssignedSkillPoints(ContainerContent content) {
        SkillPointContainerQueries.getSkillPointItems(content.items())
                .forEach(item -> assignedSkillPoints.merge(item.getSkill(), item.getAssignedAmount(), Integer::sum));
    }

    public void processTomeSkillPoints(ContainerContent content) {
        ItemStack itemStack = content.items().get(SKILL_POINT_TOME_SLOT);
        Optional<WynnItem> wynnItemOptional = Models.Item.getWynnItem(itemStack);
        if (wynnItemOptional.isPresent() && wynnItemOptional.get() instanceof TomeItem tome) {
            tome.getIdentifications().forEach(x -> {
                if (x.statType() instanceof SkillStatType skillStat) {
                    tomeSkillPoints.merge(skillStat.getSkill(), x.value(), Integer::sum);
                }
            });
        } else if (LoreUtils.getStringLore(itemStack).contains("§6Requirements:")) {
            // no-op, this is a tome that has not been unlocked or is not used by the player
        } else {
            WynntilsMod.warn("Skill Point Model failed to parse tome: "
                    + LoreUtils.getStringLore(content.items().get(SKILL_POINT_TOME_SLOT)));
        }
    }

    private void calculateStatusEffectSkillPoints() {
        statusEffectSkillPoints = new EnumMap<>(Skill.class);
        Models.StatusEffect.getStatusEffects().forEach(statusEffect -> {
            for (Skill skill : Skill.values()) {
                if (statusEffect.getName().contains(skill.getDisplayName())) {
                    statusEffectSkillPoints.merge(
                            skill,
                            Integer.parseInt(statusEffect.getModifier().getStringWithoutFormatting()),
                            Integer::sum);
                }
            }
        });
    }

    public void calculateTotalSkillPoints() {
        for (Skill skill : Skill.values()) {
            totalSkillPoints.put(
                    skill,
                    getAssignedSkillPoints(skill)
                            + getGearSkillPoints(skill)
                            + getSetBonusSkillPoints(skill)
                            + getTomeSkillPoints(skill)
                            + getCraftedSkillPoints(skill)
                            + getStatusEffectSkillPoints(skill));
        }
    }

    public void resetAssignedAndTomeSkillPoints() {
        assignedSkillPoints = new EnumMap<>(Skill.class);
        tomeSkillPoints = new EnumMap<>(Skill.class);
    }
}
