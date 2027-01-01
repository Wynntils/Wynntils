/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.character;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.handlers.container.scriptedquery.QueryBuilder;
import com.wynntils.handlers.container.scriptedquery.QueryStep;
import com.wynntils.handlers.container.scriptedquery.ScriptedContainerQuery;
import com.wynntils.handlers.container.type.ContainerContent;
import com.wynntils.handlers.container.type.ContainerContentChangeType;
import com.wynntils.models.character.type.ClickAction;
import com.wynntils.models.character.type.MenuSkillPoints;
import com.wynntils.models.containers.containers.CharacterInfoContainer;
import com.wynntils.models.elements.type.Skill;
import com.wynntils.models.items.items.gui.SkillCrystalItem;
import com.wynntils.models.items.items.gui.SkillPointItem;
import com.wynntils.utils.mc.LoreUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.wynn.ContainerUtils;
import com.wynntils.utils.wynn.InventoryUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectFunction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SkillPointContainerQueries {
    // In the same order as the skills
    private static final List<Integer> SKILL_POINT_SLOTS = List.of(11, 12, 13, 14, 15);
    private static final int SKILL_CRYSTAL_SLOT = 4;
    private static final int CONTENT_BOOK_SLOT = 62;
    private static final int CLICKS_PER_BATCH = 5; // tune this if needed (5 clicks = 1 packet burst)

    public static List<SkillPointItem> getSkillPointItems(List<ItemStack> items) {
        List<SkillPointItem> skillPointItems = new ArrayList<>();

        for (int slot : SKILL_POINT_SLOTS) {
            Optional<SkillPointItem> item = Models.Item.asWynnItem(items.get(slot), SkillPointItem.class);
            if (item.isPresent()) {
                skillPointItems.add(item.get());
            } else {
                WynntilsMod.warn("Failed to parse skill point item: " + LoreUtils.getStringLore(items.get(slot)));
            }
        }

        return skillPointItems;
    }

    public static Optional<MenuSkillPoints> getMenuSkillPoints(List<ItemStack> items) {
        List<SkillPointItem> skillPointItems = getSkillPointItems(items);
        Optional<SkillCrystalItem> crystal =
                Models.Item.asWynnItem(items.get(SKILL_CRYSTAL_SLOT), SkillCrystalItem.class);
        if (skillPointItems.size() != SKILL_POINT_SLOTS.size() || crystal.isEmpty()) return Optional.empty();

        return Optional.of(new MenuSkillPoints(
                skillPointItems.stream()
                        .mapToInt(SkillPointItem::getAssignedAmount)
                        .toArray(),
                skillPointItems.stream()
                        .mapToInt(SkillPointItem::getGearSkillPoints)
                        .toArray(),
                crystal.get().getCount(),
                crystal.get().canReset()));
    }

    public void loadSkillPoints(int[] assigned, int[] target, Consumer<String> onError, Runnable onComplete) {
        QueryBuilder builder = ScriptedContainerQuery.builder("Loading Skill Point Loadout Query")
                .onError(msg -> {
                    WynntilsMod.warn("Failed to load skill point loadout: " + msg);
                    onError.accept(msg);
                })
                .then(QueryStep.useItemInHotbar(InventoryUtils.COMPASS_SLOT_NUM)
                        .expectContainer(CharacterInfoContainer.class)
                        .verifyContentChange(this::verifyChange)
                        .processIncomingContainer(c -> {}));

        for (List<ClickAction> batch : calculateClickBatches(assigned, target)) {
            builder.then(QueryStep.runInSameContainer(container -> {
                        sendClicks(batch, container.containerId(), container.items());
                        return false;
                    })
                    .withNextOperationDelay(1));
        }

        builder.execute(onComplete);
        builder.build().executeQuery();
    }

    public void applyToOpenMenu(
            AbstractContainerMenu menu, int[] target, Consumer<String> onError, Runnable onComplete) {
        new OpenMenuUpdate(menu, target, assigned -> calculateClickBatches(assigned, target), onError, onComplete)
                .start();
    }

    public void resetOpenMenu(AbstractContainerMenu menu, Consumer<String> onError, Runnable onComplete) {
        // The second click confirms the reset
        List<List<ClickAction>> resetClicks = List.of(
                List.of(new ClickAction(SKILL_CRYSTAL_SLOT, InputConstants.MOUSE_BUTTON_LEFT, true)),
                List.of(new ClickAction(SKILL_CRYSTAL_SLOT, InputConstants.MOUSE_BUTTON_LEFT, false)));
        int[] target = new int[SKILL_POINT_SLOTS.size()];
        new OpenMenuUpdate(
                        menu,
                        target,
                        assigned -> Arrays.equals(assigned, target) ? List.of() : resetClicks,
                        onError,
                        onComplete)
                .start();
    }

    private boolean verifyChange(
            ContainerContent content, Int2ObjectFunction<ItemStack> changes, ContainerContentChangeType changeType) {
        return changeType == ContainerContentChangeType.SET_CONTENT
                && changes.containsKey(CONTENT_BOOK_SLOT)
                && (content.items().get(CONTENT_BOOK_SLOT).getItem() == Items.POTION);
    }

    private static void sendClicks(List<ClickAction> clicks, int containerId, List<ItemStack> items) {
        for (ClickAction click : clicks) {
            if (click.shift()) {
                ContainerUtils.shiftClickOnSlot(click.slot(), containerId, click.button(), items);
            } else {
                ContainerUtils.clickOnSlot(click.slot(), containerId, click.button(), items);
            }
        }
    }

    private static List<List<ClickAction>> calculateClickBatches(int[] assigned, int[] target) {
        return Lists.partition(calculateClickActions(assigned, target), CLICKS_PER_BATCH);
    }

    private static List<ClickAction> calculateClickActions(int[] assignedSkillPoints, int[] targetSkillPoints) {
        List<ClickAction> actions = new ArrayList<>();
        Map<Skill, Integer> negatives = new EnumMap<>(Skill.class);
        Map<Skill, Integer> positives = new EnumMap<>(Skill.class);

        for (int i = 0; i < Skill.values().length; i++) {
            int difference = targetSkillPoints[i] - assignedSkillPoints[i];
            if (difference > 0) {
                positives.put(Skill.values()[i], difference);
            } else if (difference < 0) {
                negatives.put(Skill.values()[i], difference);
            }
        }

        boolean confirmationCompleted = false;
        for (Map.Entry<Skill, Integer> entry : negatives.entrySet()) {
            int slot = SKILL_POINT_SLOTS.get(entry.getKey().ordinal());
            int diff = Math.abs(entry.getValue());
            int fives = diff / 5;
            int ones = diff % 5;

            for (int i = 0; i < fives; i++) {
                actions.add(new ClickAction(slot, InputConstants.MOUSE_BUTTON_RIGHT, true));
                if (!confirmationCompleted) {
                    actions.add(new ClickAction(slot, InputConstants.MOUSE_BUTTON_RIGHT, true));
                    confirmationCompleted = true;
                }
            }
            for (int i = 0; i < ones; i++) {
                actions.add(new ClickAction(slot, InputConstants.MOUSE_BUTTON_RIGHT, false));
                if (!confirmationCompleted) {
                    actions.add(new ClickAction(slot, InputConstants.MOUSE_BUTTON_RIGHT, false));
                    confirmationCompleted = true;
                }
            }
        }

        for (Map.Entry<Skill, Integer> entry : positives.entrySet()) {
            int slot = SKILL_POINT_SLOTS.get(entry.getKey().ordinal());
            int diff = Math.abs(entry.getValue());
            int fives = diff / 5;
            int ones = diff % 5;

            for (int i = 0; i < fives; i++) {
                actions.add(new ClickAction(slot, InputConstants.MOUSE_BUTTON_LEFT, true));
            }
            for (int i = 0; i < ones; i++) {
                actions.add(new ClickAction(slot, InputConstants.MOUSE_BUTTON_LEFT, false));
            }
        }

        return actions;
    }

    private static final class OpenMenuUpdate {
        private static final int MAX_ATTEMPTS = 3;
        // The menu is checked every other tick
        private static final int SUCCESS_CHECKS = 4;
        private static final int RETRY_CHECKS = 20;

        private final AbstractContainerMenu menu;
        private final int[] target;
        private final Function<int[], List<List<ClickAction>>> clicksForAssigned;
        private final Consumer<String> onError;
        private final Runnable onComplete;

        private int attempt = 0;
        private int[] lastAssigned;
        private int unchangedChecks;

        private OpenMenuUpdate(
                AbstractContainerMenu menu,
                int[] target,
                Function<int[], List<List<ClickAction>>> clicksForAssigned,
                Consumer<String> onError,
                Runnable onComplete) {
            this.menu = menu;
            this.target = target;
            this.clicksForAssigned = clicksForAssigned;
            this.onError = onError;
            this.onComplete = onComplete;
        }

        private void start() {
            Optional<MenuSkillPoints> current = getMenuSkillPoints(menu.getItems());
            if (current.isEmpty()) {
                onError.accept(I18n.get("model.wynntils.skillPoint.unreadableMenu"));
                return;
            }

            attempt++;
            lastAssigned = null;
            unchangedChecks = 0;
            clickNextBatch(clicksForAssigned.apply(current.get().assigned()).iterator());
        }

        private void clickNextBatch(Iterator<List<ClickAction>> batches) {
            if (!checkMenuOpen()) return;
            if (!batches.hasNext()) {
                checkResult();
                return;
            }

            sendClicks(batches.next(), menu.containerId, menu.getItems());
            Managers.TickScheduler.scheduleLater(() -> clickNextBatch(batches), 1);
        }

        private void checkResult() {
            if (!checkMenuOpen()) return;

            int[] assigned = getMenuSkillPoints(menu.getItems())
                    .map(MenuSkillPoints::assigned)
                    .orElse(null);
            unchangedChecks = Arrays.equals(assigned, lastAssigned) ? unchangedChecks + 1 : 0;
            lastAssigned = assigned;

            if (Arrays.equals(assigned, target) && unchangedChecks >= SUCCESS_CHECKS) {
                onComplete.run();
                return;
            }

            // Clicking again before the server has responded would apply everything twice
            if (unchangedChecks < RETRY_CHECKS) {
                Managers.TickScheduler.scheduleLater(this::checkResult, 1);
                return;
            }

            if (attempt < MAX_ATTEMPTS) {
                start();
            } else {
                onError.accept(I18n.get("model.wynntils.skillPoint.applyFailed"));
            }
        }

        private boolean checkMenuOpen() {
            if (McUtils.player() != null && McUtils.containerMenu() == menu) return true;

            onError.accept(I18n.get("model.wynntils.skillPoint.menuClosed"));
            return false;
        }
    }
}
