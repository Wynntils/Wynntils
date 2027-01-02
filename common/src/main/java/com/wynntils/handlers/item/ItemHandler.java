/*
 * Copyright © Wynntils 2022-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.item;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handler;
import com.wynntils.core.mod.type.CrashType;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.type.StyleType;
import com.wynntils.mc.event.ContainerClickEvent;
import com.wynntils.mc.event.ContainerClickSentEvent;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.mc.event.ContainerSetSlotEvent;
import com.wynntils.mc.event.ItemStackSplitEvent;
import com.wynntils.mc.event.MenuEvent;
import com.wynntils.mc.event.SetCarriedItemEvent;
import com.wynntils.mc.event.SetEntityDataEvent;
import com.wynntils.mc.event.SetSlotEvent;
import com.wynntils.mc.extension.ItemStackExtension;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.WynnItemData;
import com.wynntils.models.items.annotators.ItemPageAnnotator;
import com.wynntils.models.items.items.game.PowderItem;
import com.wynntils.models.items.properties.PagedItemProperty;
import com.wynntils.models.items.properties.PowderedItemProperty;
import com.wynntils.models.wynnitem.parsing.WynnItemParser;
import com.wynntils.utils.mc.LoreUtils;
import com.wynntils.utils.mc.McUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

public final class ItemHandler extends Handler {
    private static final List<Item> WILDCARD_ITEMS = List.of(Items.DIAMOND_SHOVEL, Items.DIAMOND_PICKAXE);

    // A powder click temporarily swaps the target with the cursor on the client. Keep its
    // parsed pages until the server sends the updated target back to this menu slot.
    private PendingPowderTarget pendingPowderTarget;
    private final PagedItemUpdateTracker pagedUpdates = new PagedItemUpdateTracker();

    private final List<ItemAnnotator> annotators = new ArrayList<>();
    private final Map<Class<?>, Integer> profilingTimes = new HashMap<>();
    private final Map<Class<?>, Integer> profilingCounts = new HashMap<>();
    // Keep this as a field just of performance reasons to skip a new allocation in annotate()
    private final List<ItemAnnotator> crashedAnnotators = new ArrayList<>();
    private final List<Pattern> simplifiablePatterns = new ArrayList<>();

    public void addSimplifiablePatterns(Pattern... patterns) {
        Collections.addAll(simplifiablePatterns, patterns);
    }

    public static Optional<ItemAnnotation> getItemStackAnnotation(ItemStack itemStack) {
        if (itemStack == null) return Optional.empty();

        ItemAnnotation annotation = ((ItemStackExtension) itemStack).wynntils$getAnnotation();
        return Optional.ofNullable(annotation);
    }

    public void registerAnnotator(ItemAnnotator annotator) {
        annotators.add(annotator);
    }

    public void updateItem(ItemStack itemStack, ItemAnnotation annotation, StyledText name) {
        ItemStackExtension itemStackExtension = (ItemStackExtension) itemStack;
        itemStackExtension.wynntils$setAnnotation(annotation);
        itemStackExtension.wynntils$setOriginalName(name);
        annotation.onUpdate(itemStack);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPowderClick(ContainerClickEvent event) {
        if (event.isCanceled()) return;
        pendingPowderTarget = null;
        ItemStack carried = event.getContainerMenu().getCarried();
        if (!(((ItemStackExtension) carried).wynntils$getAnnotation() instanceof PowderItem)) return;

        ItemAnnotation targetAnnotation = ((ItemStackExtension) event.getItemStack()).wynntils$getAnnotation();
        if (event.getMouseButton() == 1
                && event.getContainerInput() == ContainerInput.PICKUP
                && targetAnnotation instanceof PagedItemProperty
                && targetAnnotation instanceof PowderedItemProperty) {
            pendingPowderTarget = new PendingPowderTarget(
                    event.getContainerMenu(),
                    event.getSlotNum(),
                    event.getItemStack(),
                    System.nanoTime() + 5_000_000_000L);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onSetSlot(SetSlotEvent.Pre event) {
        onItemStackUpdate(event.getContainer().getItem(event.getSlot()), event.getItemStack());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onSetCarried(SetCarriedItemEvent event) {
        onCarriedItemUpdate(event.getPrevious(), event.getCarried());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onItemStackSplit(ItemStackSplitEvent event) {
        ItemStack source = event.getSource();
        ItemStack result = event.getResult();
        if (result.isEmpty()) return;

        ItemStackExtension sourceExtension = (ItemStackExtension) source;
        ItemAnnotation annotation = sourceExtension.wynntils$getAnnotation();
        if (annotation == null) return;

        if (source.isEmpty()) {
            updateItem(result, annotation, sourceExtension.wynntils$getOriginalName());
            sourceExtension.wynntils$setAnnotation(null);
        } else {
            sourceExtension.wynntils$setAnnotation(null);
            annotate(source);
            annotate(result);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onContainerSetSlot(ContainerSetSlotEvent.Pre event) {
        AbstractContainerMenu menu;

        if (event.getContainerId() == 0) {
            // Set all for inventory
            menu = McUtils.inventoryMenu();
        } else if (event.getContainerId() == McUtils.containerMenu().containerId) {
            // Set all for the currently open container. Vanilla has copied inventory in the last
            // slots
            menu = McUtils.containerMenu();
        } else {
            // No matching container found. Annotate anyways.
            annotate(event.getItemStack());
            return;
        }

        updateContainerSlot(menu, event.getSlot(), event.getItemStack());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onContainerSetContent(ContainerSetContentEvent.Pre event) {
        AbstractContainerMenu menu;
        if (event.getContainerId() == 0) {
            // Set all for inventory
            menu = McUtils.inventoryMenu();
        } else if (event.getContainerId() == McUtils.containerMenu().containerId) {
            // Set all for the currently open container. Vanilla has copied inventory in the last
            // slots
            menu = McUtils.containerMenu();
        } else {
            // No matching container found. This can be due to a ContainerQuery, so
            // annotate all items
            List<ItemStack> newItems = event.getItems();

            for (ItemStack newItem : newItems) {
                annotate(newItem);
            }

            return;
        }

        updateContainerContents(menu, event.getItems(), event.getCarriedItem());
        pagedUpdates.contentsReceived(menu.containerId, System.nanoTime());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntitySpawn(SetEntityDataEvent event) {
        Entity entity = McUtils.mc().level.getEntity(event.getId());

        int itemId = -1;
        if (entity instanceof ItemEntity) {
            itemId = ItemEntity.DATA_ITEM.id();
        } else if (entity instanceof Display.ItemDisplay) {
            itemId = Display.ItemDisplay.DATA_ITEM_STACK_ID.id();
        }

        // No item on this entity
        if (itemId == -1) return;

        // Item entities can have an item that needs to be annotated
        for (SynchedEntityData.DataValue<?> packedItem : event.getPackedItems()) {
            if (packedItem.id() == itemId) {
                if (!(packedItem.value() instanceof ItemStack itemStack)) return;

                annotate(itemStack);
                return;
            }
        }
    }

    private void updateContainerContents(AbstractContainerMenu menu, List<ItemStack> newItems, ItemStack carried) {
        // initializeContents assigns the cursor directly rather than calling setCarried.
        onCarriedItemUpdate(menu.getCarried(), carried);

        for (int i = 0; i < newItems.size(); i++) {
            updateContainerSlot(menu, i, newItems.get(i));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onContainerClickSent(ContainerClickSentEvent event) {
        if (McUtils.mc().isSameThread()) {
            trackContainerClick(event);
        } else {
            McUtils.mc().execute(() -> trackContainerClick(event));
        }
    }

    private void trackContainerClick(ContainerClickSentEvent event) {
        if (McUtils.player() == null) return;
        AbstractContainerMenu menu = McUtils.containerMenu();
        if (event.getContainerId() != menu.containerId
                || event.getSlotNum() < 0
                || event.getSlotNum() >= menu.slots.size()) {
            return;
        }

        if (event.getContainerInput() == ContainerInput.SWAP && event.getMouseButton() == 40) {
            pagedUpdates.pageChangeRequested(menu.containerId, System.nanoTime());
            return;
        }

        // Any other interaction may navigate an unknown UI. Do not let an older
        // page request authorize annotation reuse for the resulting replacements.
        pagedUpdates.reset(menu.containerId);
    }

    @SubscribeEvent
    public void onMenuOpened(MenuEvent.MenuOpenedEvent.Post event) {
        pagedUpdates.reset(event.getContainerId());
        pendingPowderTarget = null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMenuClosed(MenuEvent.MenuClosedEvent event) {
        if (event.isCanceled()
                || McUtils.player() == null
                || event.getContainerId() != McUtils.containerMenu().containerId) return;
        pagedUpdates.reset(-1);
        pendingPowderTarget = null;
    }

    private void updateContainerSlot(AbstractContainerMenu menu, int slot, ItemStack incoming) {
        PendingPowderTarget powderTarget = pendingPowderTarget;
        ItemStack previous = getPreviousPowderTarget(menu, slot, incoming);
        boolean playerInventory = menu == McUtils.inventoryMenu()
                || menu.slots.get(slot).container == McUtils.player().getInventory();
        boolean paged = ((ItemStackExtension) previous).wynntils$getAnnotation() instanceof PagedItemProperty;
        // Identical lore cannot signal a page change. Paged annotations still need their lore for page parsing.
        boolean sameLoreComponents = !paged && hasSameLoreComponents(previous, incoming);
        List<StyledText> previousLore = sameLoreComponents ? null : LoreUtils.getLore(previous);
        List<StyledText> incomingLore = sameLoreComponents ? null : LoreUtils.getLore(incoming);
        boolean pageChanged = !sameLoreComponents
                && WynnItemParser.parseTooltipPage(previousLore) != WynnItemParser.parseTooltipPage(incomingLore);
        boolean reuse = pagedUpdates.canReuse(
                menu.containerId,
                playerInventory,
                pageChanged,
                sameLoreComponents || Objects.equals(previousLore, incomingLore),
                System.nanoTime());

        // A pending powder target is an explicitly tracked item transfer, even if its
        // temporary client-side replacement no longer has the item's annotation.
        boolean powderUpdate = powderTarget != null && previous == powderTarget.stack();
        if (paged && !reuse && !powderUpdate) {
            previous = ItemStack.EMPTY;
            previousLore = List.of();
        }
        onItemStackUpdate(previous, incoming, previousLore, incomingLore, sameLoreComponents);
    }

    private ItemStack getPreviousPowderTarget(AbstractContainerMenu menu, int slot, ItemStack incoming) {
        PendingPowderTarget pending = pendingPowderTarget;
        if (pending != null && (System.nanoTime() > pending.expiresAt() || pending.menu() != McUtils.containerMenu())) {
            pendingPowderTarget = null;
            pending = null;
        }
        if (pending != null
                && pending.menu() == menu
                && pending.slot() == slot
                && similarStack(pending.stack(), incoming)
                && StyledText.fromComponent(pending.stack().getHoverName())
                        .getNormalized()
                        .equals(StyledText.fromComponent(incoming.getHoverName())
                                .getNormalized())) {
            pendingPowderTarget = null;
            return pending.stack();
        }
        return menu.getItems().get(slot);
    }

    private void onCarriedItemUpdate(ItemStack previous, ItemStack carried) {
        if (carried.isEmpty()) return;
        if (((ItemStackExtension) carried).wynntils$getAnnotation() != null) return;

        ItemStackExtension previousExtension = (ItemStackExtension) previous;
        if (previousExtension.wynntils$getAnnotation() instanceof PagedItemProperty pagedItem
                && similarStack(previous, carried)) {
            StyledText originalName = previousExtension.wynntils$getOriginalName();
            if (isTooltipPlaceholder(carried)) {
                // Wynncraft can send the bare item before sending its name and tooltip.
                // Keep the cached pages, but do not parse the missing tooltip as page zero.
                updateItem(carried, previousExtension.wynntils$getAnnotation(), originalName);
                return;
            }
            if (isTooltipPlaceholder(previous)
                    && StyledText.fromComponent(carried.getHoverName())
                            .getNormalized()
                            .equals(originalName)) {
                ItemPageAnnotator.update(pagedItem, carried);
                updateItem(carried, previousExtension.wynntils$getAnnotation(), originalName);
                return;
            }
        }

        onItemStackUpdate(previous, carried);
    }

    private boolean isTooltipPlaceholder(ItemStack itemStack) {
        return !itemStack.has(DataComponents.CUSTOM_NAME)
                && !itemStack.hasNonDefault(DataComponents.ITEM_NAME)
                && LoreUtils.getLore(itemStack).isEmpty();
    }

    private void onItemStackUpdate(ItemStack existingItem, ItemStack newItem) {
        onItemStackUpdate(existingItem, newItem, null, null, false);
    }

    private void onItemStackUpdate(
            ItemStack existingItem,
            ItemStack newItem,
            List<StyledText> existingLore,
            List<StyledText> newLore,
            boolean sameLoreComponents) {
        // For e.g. FakeItemStacks we will already have an annotation
        if (((ItemStackExtension) newItem).wynntils$getAnnotation() != null) return;

        ItemAnnotation annotation = ((ItemStackExtension) existingItem).wynntils$getAnnotation();
        if (annotation == null) {
            annotate(newItem);
            return;
        }

        // Check if item type, damage and count matches; if not, it's definitely a new item
        // Wildcard items are exempt from this check due to the possibility of gear skins
        if (!similarStack(existingItem, newItem) && !isWildcardItem(existingItem) && !isWildcardItem(newItem)) {
            annotate(newItem);
            return;
        }

        // We need to check if the name has changed, and/or the lore has changed
        StyledText originalName = ((ItemStackExtension) existingItem).wynntils$getOriginalName();
        StyledText existingName =
                StyledText.fromComponent(existingItem.getHoverName()).getNormalized();
        StyledText newName = StyledText.fromComponent(newItem.getHoverName()).getNormalized();

        if (!newName.equals(existingName)) {
            annotate(newItem);
            return;
        }

        if (annotation instanceof PagedItemProperty pagedItem) {
            if (existingLore == null) {
                existingLore = LoreUtils.getLore(existingItem);
                newLore = LoreUtils.getLore(newItem);
            }
            int page = WynnItemParser.parseTooltipPage(newLore);
            if (!Objects.equals(existingLore, newLore) || !pagedItem.hasParsedPage(page)) {
                ItemPageAnnotator.update(pagedItem, newItem);
            } else {
                pagedItem.setCurrentPage(page);
            }
            updateItem(newItem, annotation, originalName);
        } else {
            // The name is identical to the existing stack; now check the lore
            if (isLoreSoftMatching(existingItem, newItem, existingLore, newLore, sameLoreComponents)) {
                // This is exactly the same item, so copy existing annotation
                updateItem(newItem, annotation, originalName);
            } else {
                // This could be essentially the same item, but with slight changes
                // e.g. in shiny stats or durability.
                // We need to reparse the lore since it has changed
                annotate(newItem);
            }
        }
    }

    private boolean similarStack(ItemStack firstItem, ItemStack secondItem) {
        if (!firstItem.getItem().equals(secondItem.getItem())) return false;

        // We have to use the count field here to bypass the getCount method empty flag
        // If the count is not 1, we need to reannotate, since we can't tell the old item count
        // This is because we set the item count locally, then the server sends a packet to confirm,
        // which passes this check, but the annotation is not updated
        if (firstItem.count != secondItem.count || firstItem.count != 1) {
            return false;
        }

        return firstItem.getDamageValue() == secondItem.getDamageValue();
    }

    private boolean isWildcardItem(ItemStack itemStack) {
        // This checks for gear skin items, which are a special exception for item comparisons
        return WILDCARD_ITEMS.contains(itemStack.getItem());
    }

    private static boolean hasSameLoreComponents(ItemStack firstItem, ItemStack secondItem) {
        ItemLore firstLore = firstItem.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        ItemLore secondLore = secondItem.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        return firstLore.lines().equals(secondLore.lines());
    }

    /**
     * This checks if the lore of the second item contains the entirety of the first item's lore, or vice versa.
     * It might have additional lines added, but these are not checked.
     */
    private boolean compareLore(List<StyledText> firstLoreLines, List<StyledText> secondLoreLines) {
        // Tags implement equals, so we can use this to check if the lore is identical
        // This is the most common short-circuit case
        if (Objects.equals(firstLoreLines, secondLoreLines)) return true;

        // Continue, as we allow 3 lines to differ
        int firstLinesLen = firstLoreLines.size();
        int secondLinesLen = secondLoreLines.size();

        // Only allow a maximum number of additional lines in the longer tooltip
        if (Math.abs(firstLinesLen - secondLinesLen) > 3) return false;

        int linesToCheck = Math.min(firstLinesLen, secondLinesLen);
        // Prevent soft matching on tooltips that are very small
        if (linesToCheck < 3 && firstLinesLen != secondLinesLen) return false;

        for (int i = 0; i < linesToCheck; i++) {
            StyledText firstLine = firstLoreLines.get(i);
            StyledText secondLine = secondLoreLines.get(i);

            if (!firstLine.equals(secondLine)) return false;
        }

        // Every lore line matches from the first to the second (or second to the first), so we have a match
        return true;
    }

    private ItemAnnotation calculateAnnotation(ItemStack itemStack, StyledText name) {
        long startTime = System.currentTimeMillis();

        StyledText simplified = simplifyName(name);

        ItemAnnotation annotation = null;

        for (ItemAnnotator annotator : annotators) {
            try {
                annotation = annotator.getAnnotation(itemStack, simplified);
                if (annotation != null) {
                    break;
                }
            } catch (Throwable t) {
                // We can't disable it right away since that will cause ConcurrentModificationException
                crashedAnnotators.add(annotator);

                String annotatorName = annotator.getClass().getSimpleName();
                WynntilsMod.reportCrash(
                        CrashType.ANNOTATOR, annotatorName, annotator.getClass().getName(), "handling", t);

                WynntilsMod.warn("Problematic item:" + itemStack);
                WynntilsMod.warn("Problematic item name:" + StyledText.fromComponent(itemStack.getHoverName()));
                WynntilsMod.warn("Problematic item tags:" + itemStack.tags());

                McUtils.sendErrorToClient("Not all items will be properly parsed.");
            }
        }

        // Hopefully we have none :)
        for (ItemAnnotator annotator : crashedAnnotators) {
            annotators.remove(annotator);
        }
        crashedAnnotators.clear();

        if (annotation == null) return null;

        // Store the itemstack in the data for later use
        if (annotation instanceof WynnItem wynnItem) {
            wynnItem.getData().store(WynnItemData.ITEMSTACK_KEY, itemStack);
        }

        // Measure performance
        logProfilingData(startTime, annotation);

        return annotation;
    }

    private StyledText simplifyName(StyledText name) {
        for (Pattern pattern : simplifiablePatterns) {
            Matcher matcher = name.getMatcher(pattern);

            if (matcher.matches()) {
                int start = matcher.start(1);
                int end = matcher.end(1);

                StyledText[] separate = name.partition(StyleType.DEFAULT, start, end);

                return separate[1];
            }
        }

        return name;
    }

    private void annotate(ItemStack itemStack) {
        StyledText name = StyledText.fromComponent(itemStack.getHoverName()).getNormalized();
        ItemAnnotation annotation = calculateAnnotation(itemStack, name);
        if (annotation == null) return;

        updateItem(itemStack, annotation, name);
    }

    public List<ItemAnnotator> getAnnotators() {
        return Collections.unmodifiableList(annotators);
    }

    // region Profiling

    private boolean isLoreSoftMatching(
            ItemStack firstItem,
            ItemStack secondItem,
            List<StyledText> firstLoreLines,
            List<StyledText> secondLoreLines,
            boolean sameLoreComponents) {
        ProfilerFiller profiler = Profiler.get();
        profiler.push("itemLoreComparison");
        try {
            // Server updates have already compared the raw lore or built the styled lists.
            if (sameLoreComponents || (firstLoreLines == null && hasSameLoreComponents(firstItem, secondItem))) {
                profiler.incrementCounter("fastReturns");
                return true;
            }
            if (firstLoreLines == null) {
                firstLoreLines = LoreUtils.getLore(firstItem);
                secondLoreLines = LoreUtils.getLore(secondItem);
            }
            return compareLore(firstLoreLines, secondLoreLines);
        } finally {
            profiler.pop();
        }
    }

    private void logProfilingData(long startTime, ItemAnnotation annotation) {
        long endTime = System.currentTimeMillis();
        int timeSpent = (int) (endTime - startTime);
        int allTime = profilingTimes.getOrDefault(annotation.getClass(), 0);
        profilingTimes.put(annotation.getClass(), allTime + timeSpent);

        int allCount = profilingCounts.getOrDefault(annotation.getClass(), 0);
        profilingCounts.put(annotation.getClass(), allCount + 1);
    }

    public Map<Class<?>, Integer> getProfilingTimes() {
        return profilingTimes;
    }

    public Map<Class<?>, Integer> getProfilingCounts() {
        return profilingCounts;
    }

    public void resetProfiling() {
        profilingTimes.clear();
        profilingCounts.clear();
    }

    // endregion

    private record PendingPowderTarget(AbstractContainerMenu menu, int slot, ItemStack stack, long expiresAt) {}
}
