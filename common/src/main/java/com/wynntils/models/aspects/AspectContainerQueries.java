/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.aspects;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Models;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.container.ContainerQueryException;
import com.wynntils.handlers.container.scriptedquery.QueryBuilder;
import com.wynntils.handlers.container.scriptedquery.QueryStep;
import com.wynntils.handlers.container.scriptedquery.ScriptedContainerQuery;
import com.wynntils.handlers.container.type.ContainerContent;
import com.wynntils.models.aspects.type.AspectDump;
import com.wynntils.models.aspects.type.AspectInfo;
import com.wynntils.models.aspects.type.SavableAspectSet;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.containers.containers.AbilityTreeContainer;
import com.wynntils.models.containers.containers.AspectsContainer;
import com.wynntils.models.containers.containers.CharacterInfoContainer;
import com.wynntils.models.items.items.game.AspectItem;
import com.wynntils.utils.type.Pair;
import com.wynntils.utils.wynn.InventoryUtils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AspectContainerQueries {
    private static final int ABILITY_TREE_SLOT = 9;
    private static final int ASPECTS_BUTTON_SLOT = 86;
    private static final int PREVIOUS_PAGE_SLOT = 57;
    private static final int NEXT_PAGE_SLOT = 59;
    private static final Pattern NO_ASPECT_PATTERN = Pattern.compile("§8§l(?:Empty|Locked) Aspect Slot");
    private static final StyledText NEXT_PAGE_ITEM_NAME = StyledText.fromString("§7Next Page");
    private static final StyledText PREVIOUS_PAGE_ITEM_NAME = StyledText.fromString("§7Previous Page");
    private int currentPage;
    private int checkAspectSlotIdx;
    private boolean hasAlreadyEquippedAspects;

    private boolean reachedLastPage;
    private boolean currentPageWasFull;
    private List<String> currentPageSignature = List.of();

    // Ordered from first equippable to last equippable slot
    private static final List<Integer> EQUIPPED_SLOTS = List.of(18, 11, 4, 15, 26);
    private static final List<Integer> ASPECT_INVENTORY_SLOTS =
            IntStream.rangeClosed(36, 53).boxed().toList();

    private static final int LAST_POSSIBLE_ASPECT_SLOT = 53;

    public void dumpAspectContainer(
            Consumer<SavableAspectSet> supplier,
            Consumer<String> onStatus,
            Consumer<String> onError,
            Consumer<String> onComplete) {
        queryAspectContainer(new AspectContainerQueries.AspectContainerDumper(supplier), onStatus, onError, onComplete);
    }

    private void queryAspectContainer(
            AspectContainerProcessor processor,
            Consumer<String> onStatus,
            Consumer<String> onError,
            Consumer<String> onComplete) {
        QueryBuilder builder = ScriptedContainerQuery.builder("Aspect Container Dumper")
                .onError(msg -> {
                    onError.accept(msg);
                    WynntilsMod.error(msg);
                })
                // Open character/compass menu
                .then(QueryStep.useItemInHotbar(InventoryUtils.COMPASS_SLOT_NUM)
                        .expectContainer(CharacterInfoContainer.class))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.compassMenu")))

                // Open ability menu
                .then(QueryStep.clickOnSlot(ABILITY_TREE_SLOT).expectContainer(AbilityTreeContainer.class))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.abilityTreeMenu")))
                .reprocess(container -> {
                    ItemStack aspectItem = container.items().get(ASPECTS_BUTTON_SLOT);
                    if (aspectItem.equals(ItemStack.EMPTY)) {
                        throw new ContainerQueryException(I18n.get("model.wynntils.aspect.notUnlocked"));
                    }
                })

                // Open aspects menu
                .then(QueryStep.clickOnSlot(ASPECTS_BUTTON_SLOT)
                        .expectContainer(AbilityTreeContainer.class, AspectsContainer.class)
                        .verifyContentChange((container, changes, changeType) ->
                                Models.Container.getCurrentContainer() instanceof AspectsContainer)
                        .processIncomingContainer(processor::processContainer))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.aspectsMenu")));

        builder.execute(() -> onComplete.accept(I18n.get("model.wynntils.aspect.finishedDumping")));
        builder.build().executeQuery();
    }

    public void scanAspectPages(
            Consumer<AspectDump> supplier,
            Consumer<String> onStatus,
            Consumer<String> onError,
            Consumer<String> onComplete) {
        AspectPageScanner scanner = new AspectPageScanner();

        QueryBuilder builder = ScriptedContainerQuery.builder("Aspect Page Scanner")
                .onError(msg -> {
                    onError.accept(msg);
                    WynntilsMod.error(msg);
                })

                // Open compass menu
                .then(QueryStep.useItemInHotbar(InventoryUtils.COMPASS_SLOT_NUM)
                        .expectContainer(CharacterInfoContainer.class))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.compassMenu")))

                // Open ability menu
                .then(QueryStep.clickOnSlot(ABILITY_TREE_SLOT).expectContainer(AbilityTreeContainer.class))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.abilityTreeMenu")))
                .reprocess(container -> {
                    ItemStack aspectItem = container.items().get(ASPECTS_BUTTON_SLOT);
                    if (aspectItem.equals(ItemStack.EMPTY)) {
                        onComplete.accept(I18n.get("model.wynntils.aspect.notUnlockedContinuing"));
                        throw new ContainerQueryException(I18n.get("model.wynntils.aspect.notUnlockedContinuing"));
                    }
                })

                // Open aspects menu
                .then(QueryStep.clickOnSlot(ASPECTS_BUTTON_SLOT)
                        .expectContainer(AbilityTreeContainer.class, AspectsContainer.class)
                        .verifyContentChange((container, changes, changeType) ->
                                Models.Container.getCurrentContainer() instanceof AspectsContainer))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.aspectsMenu")))

                // Rewind to the first page
                .repeat(
                        c -> ScriptedContainerQuery.containerHasSlot(
                                c, PREVIOUS_PAGE_SLOT, Items.POTION, PREVIOUS_PAGE_ITEM_NAME),
                        QueryStep.clickOnSlot(PREVIOUS_PAGE_SLOT)
                                .expectContainer(AspectsContainer.class)
                                .accumulateSetSlotChanges(2)
                                .processIncomingContainer(
                                        c -> onStatus.accept(I18n.get("model.wynntils.aspect.movingToFirstPage"))))

                // Process page 1
                .reprocess(scanner::processPage)
                .repeat(
                        c -> !scanner.hasReachedLastPage() && scanner.isCurrentPageFull(),
                        QueryStep.clickOnSlot(NEXT_PAGE_SLOT)
                                .expectContainer(AspectsContainer.class)
                                .accumulateSetSlotChanges(2)
                                .processIncomingContainer(c -> {
                                    onStatus.accept(I18n.get("model.wynntils.aspect.scanningNextPage"));
                                    scanner.processPage(c);
                                }));

        builder.execute(() -> {
            supplier.accept(scanner.getResult());
            onComplete.accept(I18n.get("model.wynntils.aspect.finishedScanning"));
        });
        builder.build().executeQuery();
    }

    public void applyAspectLoadout(
            List<String> aspectsToEquip,
            Consumer<String> onStatus,
            Consumer<String> onError,
            Consumer<String> onComplete) {
        Map<Integer, Deque<Pair<String, Integer>>> aspectLocations = new HashMap<>();
        Deque<Integer> slotsToUnequip = new ArrayDeque<>();

        hasAlreadyEquippedAspects = false;
        checkAspectSlotIdx = 0;
        reachedLastPage = false;
        currentPageWasFull = false;
        currentPageSignature = List.of();

        QueryBuilder builder = ScriptedContainerQuery.builder("Aspect Unlock")
                .onError(msg -> {
                    onError.accept(msg);
                    WynntilsMod.error(msg);
                })

                // Open compass menu
                .then(QueryStep.useItemInHotbar(InventoryUtils.COMPASS_SLOT_NUM)
                        .expectContainer(CharacterInfoContainer.class))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.compassMenu")))

                // Open ability menu
                .then(QueryStep.clickOnSlot(ABILITY_TREE_SLOT).expectContainer(AbilityTreeContainer.class))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.abilityTreeMenu")))
                .reprocess(container -> {
                    ItemStack aspectItem = container.items().get(ASPECTS_BUTTON_SLOT);
                    if (aspectItem.equals(ItemStack.EMPTY)) {
                        throw new ContainerQueryException(I18n.get("model.wynntils.aspect.notUnlocked"));
                    }
                })

                // Open aspects menu
                .then(QueryStep.clickOnSlot(ASPECTS_BUTTON_SLOT)
                        .expectContainer(AbilityTreeContainer.class, AspectsContainer.class)
                        .verifyContentChange((container, changes, changeType) ->
                                Models.Container.getCurrentContainer() instanceof AspectsContainer))
                .execute(() -> onStatus.accept(I18n.get("model.wynntils.aspect.aspectsMenu")))

                // skip everything if the desired aspects are already equipped
                .reprocess(container -> {
                    List<String> equipped = getEquippedAspectNames(container);
                    if (areAspectsMatching(equipped, aspectsToEquip)) {
                        hasAlreadyEquippedAspects = true;
                        onStatus.accept(I18n.get("model.wynntils.aspect.alreadyEquipped"));
                    }
                })

                // Unequip all currently equipped aspects
                .repeat(
                        c -> {
                            if (hasAlreadyEquippedAspects) return false;
                            slotsToUnequip.clear();
                            for (int slot : EQUIPPED_SLOTS) {
                                ItemStack itemStack = c.items().get(slot);
                                Optional<AspectItem> item = Models.Item.asWynnItem(itemStack, AspectItem.class);
                                if (item.isPresent()) slotsToUnequip.addFirst(slot);
                            }
                            return !slotsToUnequip.isEmpty();
                        },
                        QueryStep.clickOnSlot(() -> slotsToUnequip.peekFirst())
                                .expectContainer(AspectsContainer.class)
                                .accumulateSetSlotChanges(2)
                                .processIncomingContainer(container -> {
                                    onStatus.accept(
                                            I18n.get("model.wynntils.aspect.unequipped", slotsToUnequip.peekFirst()));
                                    slotsToUnequip.removeFirst();
                                }))

                // Rewind to page 1
                .repeat(
                        c -> {
                            if (hasAlreadyEquippedAspects) return false;
                            return ScriptedContainerQuery.containerHasSlot(
                                    c, PREVIOUS_PAGE_SLOT, Items.POTION, PREVIOUS_PAGE_ITEM_NAME);
                        },
                        QueryStep.clickOnSlot(PREVIOUS_PAGE_SLOT)
                                .expectContainer(AspectsContainer.class)
                                .accumulateSetSlotChanges(2)
                                .processIncomingContainer(
                                        c -> onStatus.accept(I18n.get("model.wynntils.aspect.movingToFirstPage"))))
                .execute(() -> {
                    if (!hasAlreadyEquippedAspects) currentPage = 1;
                })

                // Scan page 1 for desired aspects
                .reprocess(container -> {
                    if (hasAlreadyEquippedAspects) return;
                    currentPageSignature = getPageSignature(container);
                    currentPageWasFull = isPageFull(container);
                    scanPageForAspects(container, aspectsToEquip, aspectLocations, currentPage);
                })

                // Equip aspects across all pages
                .repeat(
                        c -> {
                            if (hasAlreadyEquippedAspects) return false;
                            if (checkAspectSlotIdx >= Math.min(EQUIPPED_SLOTS.size(), aspectsToEquip.size())) {
                                return false;
                            }

                            // Continue if there are still aspects to equip on this page
                            Deque<Pair<String, Integer>> pageAspects = aspectLocations.get(currentPage);
                            if (pageAspects != null && !pageAspects.isEmpty()) return true;

                            return currentPageWasFull && !reachedLastPage;
                        },
                        QueryStep.clickOnSlot(() -> {
                                    Deque<Pair<String, Integer>> pageAspects = aspectLocations.get(currentPage);
                                    if (pageAspects != null && !pageAspects.isEmpty()) {
                                        // Equip the next aspect on this page
                                        return pageAspects.peekFirst().value();
                                    } else {
                                        // Turn to the next page
                                        return NEXT_PAGE_SLOT;
                                    }
                                })
                                .expectContainer(AspectsContainer.class)
                                .accumulateSetSlotChanges(2)
                                .processIncomingContainer(container -> {
                                    Deque<Pair<String, Integer>> pageAspects = aspectLocations.get(currentPage);

                                    if (pageAspects != null && !pageAspects.isEmpty()) {
                                        // We just clicked an aspect slot
                                        String aspectName =
                                                pageAspects.peekFirst().key();

                                        // Remove it before re-scanning
                                        pageAspects.removeFirst();

                                        // Verify it actually landed in the next free equipped slot
                                        int checkSlot = EQUIPPED_SLOTS.get(checkAspectSlotIdx);
                                        ItemStack stack = container.items().get(checkSlot);

                                        if (stack.isEmpty()) {
                                            throw new ContainerQueryException(
                                                    I18n.get("model.wynntils.aspect.placeFailed"));
                                        }

                                        AspectItem aspect = Models.Item.asWynnItem(stack, AspectItem.class)
                                                .orElseThrow(() -> new ContainerQueryException(
                                                        I18n.get("model.wynntils.aspect.placeFailed")));

                                        if (!aspect.getName().equals(aspectName)) {
                                            throw new ContainerQueryException(
                                                    I18n.get("model.wynntils.aspect.placeFailed"));
                                        }

                                        checkAspectSlotIdx = checkAspectSlotIdx + 1;
                                        onStatus.accept(I18n.get("model.wynntils.aspect.placed", aspect.getName()));

                                        // Clear and re-scan the current page for any remaining desired aspects
                                        if (pageAspects != null) {
                                            pageAspects.clear();
                                        }
                                        scanPageForAspects(container, aspectsToEquip, aspectLocations, currentPage);

                                        currentPageSignature = getPageSignature(container);
                                    } else {
                                        // We just clicked "Next Page". If the page is unchanged, we were already on
                                        // the last page
                                        List<String> newSignature = getPageSignature(container);
                                        if (newSignature.equals(currentPageSignature)) {
                                            reachedLastPage = true;
                                            onStatus.accept(I18n.get("model.wynntils.aspect.reachedLastPage"));
                                            return;
                                        }

                                        currentPage++;
                                        currentPageSignature = newSignature;
                                        currentPageWasFull = isPageFull(container);
                                        onStatus.accept(I18n.get("model.wynntils.aspect.scanningPage", currentPage));

                                        // Scan the new page for desired aspects
                                        scanPageForAspects(container, aspectsToEquip, aspectLocations, currentPage);
                                    }
                                }))

                // verify every aspect is actually equipped
                .reprocess(container -> {
                    if (hasAlreadyEquippedAspects) return;
                    List<String> equipped = getEquippedAspectNames(container);
                    if (!areAspectsMatching(equipped, aspectsToEquip)) {
                        throw new ContainerQueryException(I18n.get("model.wynntils.aspect.equipFailed"));
                    }
                });

        builder.execute(() -> onComplete.accept(I18n.get("model.wynntils.aspect.finishedLoading")));
        builder.build().executeQuery();
    }

    private static void scanPageForAspects(
            ContainerContent container,
            List<String> aspectsToEquip,
            Map<Integer, Deque<Pair<String, Integer>>> aspectLocations,
            int currentPage) {
        for (int slot : ASPECT_INVENTORY_SLOTS) {
            if (slot >= container.items().size()) continue;

            ItemStack stack = container.items().get(slot);
            if (stack.isEmpty()) continue;

            Optional<AspectItem> aspectOpt = Models.Item.asWynnItem(stack, AspectItem.class);
            if (aspectOpt.isEmpty()) continue;

            String name = aspectOpt.get().getName();
            if (aspectsToEquip.contains(name)) {
                aspectLocations
                        .computeIfAbsent(currentPage, p -> new ArrayDeque<>())
                        .addLast(Pair.of(name, slot));
            }
        }
    }

    private static boolean isPageFull(ContainerContent container) {
        List<ItemStack> items = container.items();
        return LAST_POSSIBLE_ASPECT_SLOT < items.size()
                && !items.get(LAST_POSSIBLE_ASPECT_SLOT).isEmpty();
    }

    private static List<String> getPageSignature(ContainerContent container) {
        List<ItemStack> items = container.items();
        List<String> signature = new ArrayList<>();

        for (int slot : ASPECT_INVENTORY_SLOTS) {
            if (slot >= items.size()) continue;

            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) {
                signature.add("");
                continue;
            }

            Optional<AspectItem> aspectOpt = Models.Item.asWynnItem(stack, AspectItem.class);
            if (aspectOpt.isPresent()) {
                signature.add(aspectOpt.get().getName() + ":" + aspectOpt.get().getTier());
            } else {
                signature.add(stack.getHoverName().getString());
            }
        }

        return signature;
    }

    private static List<String> getEquippedAspectNames(ContainerContent container) {
        List<String> names = new ArrayList<>();
        for (int slot : EQUIPPED_SLOTS) {
            if (slot >= container.items().size()) continue;
            ItemStack stack = container.items().get(slot);
            if (stack.isEmpty()) continue;
            Models.Item.asWynnItem(stack, AspectItem.class).ifPresent(aspect -> names.add(aspect.getName()));
        }
        return names;
    }

    private static boolean areAspectsMatching(List<String> equipped, List<String> target) {
        if (equipped.size() != target.size()) return false;
        return new java.util.HashSet<>(equipped).equals(new java.util.HashSet<>(target));
    }

    private abstract static class AspectContainerProcessor {
        protected abstract void processContainer(ContainerContent content);
    }

    /**
     * Reads the equipped aspect slots from the container and emits a SavableAspectLoadout.
     */
    private static class AspectContainerDumper extends AspectContainerProcessor {
        private final Consumer<SavableAspectSet> supplier;

        protected AspectContainerDumper(Consumer<SavableAspectSet> supplier) {
            this.supplier = supplier;
        }

        @Override
        protected void processContainer(ContainerContent content) {
            List<String> currentAspects = new ArrayList<>();
            ClassType classType = ClassType.NONE;

            if (Models.Container.getCurrentContainer() instanceof AspectsContainer aspectsContainer) {
                for (int slot : aspectsContainer.getEquippedSlots()) {
                    if (slot >= content.items().size()) continue;

                    ItemStack stack = content.items().get(slot);
                    if (stack.isEmpty()) continue;

                    Optional<AspectItem> aspectOpt = Models.Item.asWynnItem(stack, AspectItem.class);
                    if (aspectOpt.isEmpty()) continue;

                    currentAspects.add(aspectOpt.get().getName());

                    // Derive class type from the first valid aspect if not yet known
                    if (classType == ClassType.NONE) {
                        AspectInfo info = aspectOpt.get().getAspectInfo();
                        if (info != null && info.classType() != null) {
                            classType = info.classType();
                        }
                    }
                }
            }

            // Fallback to the active character class if we couldn't determine it from aspects
            if (classType == ClassType.NONE) {
                classType = Models.Character.getClassType();
            }

            supplier.accept(new SavableAspectSet(currentAspects, classType));
        }
    }

    private static class AspectPageScanner {
        private final Map<String, Integer> ownedAspects = new TreeMap<>();
        private List<String> equippedAspects = null;
        private List<String> lastPageSignature = null;
        private boolean reachedLastPage = false;
        private boolean currentPageFull = false;

        public boolean hasReachedLastPage() {
            return reachedLastPage;
        }

        public boolean isCurrentPageFull() {
            return currentPageFull;
        }

        public void processPage(ContainerContent content) {
            List<ItemStack> items = content.items();

            // If the page is identical to the previous one, "Next Page" did nothing, so we were on the last page
            List<String> signature = getPageSignature(content);
            if (signature.equals(lastPageSignature)) {
                reachedLastPage = true;
                return;
            }

            lastPageSignature = signature;
            currentPageFull = isPageFull(content);

            if (equippedAspects == null) {
                List<String> equipped = new ArrayList<>();

                for (int slot : EQUIPPED_SLOTS) {
                    if (slot >= items.size()) continue;
                    ItemStack stack = items.get(slot);
                    if (stack.isEmpty()) continue;

                    StyledText itemName = StyledText.fromComponent(stack.getHoverName());
                    if (itemName.matches(NO_ASPECT_PATTERN)) continue;

                    Optional<AspectItem> aspectOpt = Models.Item.asWynnItem(stack, AspectItem.class);
                    if (aspectOpt.isEmpty()) continue;

                    AspectItem aspect = aspectOpt.get();

                    equipped.add(aspect.getName());
                    ownedAspects.put(aspect.getName(), aspect.getTier());
                }

                if (!equipped.isEmpty()) {
                    this.equippedAspects = equipped;
                }
            }

            for (int slot : ASPECT_INVENTORY_SLOTS) {
                if (slot >= items.size()) continue;
                ItemStack stack = items.get(slot);
                if (stack.isEmpty()) continue;

                Models.Item.asWynnItem(stack, AspectItem.class)
                        .ifPresent(aspect -> ownedAspects.put(aspect.getName(), aspect.getTier()));
            }
        }

        public AspectDump getResult() {
            return new AspectDump(ownedAspects, equippedAspects != null ? equippedAspects : List.of());
        }
    }
}
