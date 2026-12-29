/*
 * Copyright © Wynntils 2025-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.aspects;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Model;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.net.DownloadRegistry;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.storage.Storage;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.item.ItemAnnotation;
import com.wynntils.mc.event.ContainerSetContentEvent;
import com.wynntils.mc.event.ContainerSetSlotEvent;
import com.wynntils.mc.event.KeyMappingEvent;
import com.wynntils.mc.event.MouseScrollEvent;
import com.wynntils.mc.event.ScreenClosedEvent;
import com.wynntils.models.aspects.type.AspectDump;
import com.wynntils.models.aspects.type.AspectInfo;
import com.wynntils.models.aspects.type.SavableAspectSet;
import com.wynntils.models.character.type.ClassType;
import com.wynntils.models.containers.Container;
import com.wynntils.models.containers.containers.AspectsContainer;
import com.wynntils.models.containers.containers.RaidRewardChestContainer;
import com.wynntils.models.containers.containers.RaidRewardPreviewContainer;
import com.wynntils.models.items.items.game.AspectItem;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.wynn.ContainerUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

public final class AspectModel extends Model {
    private static final Pattern NO_ASPECT_PATTERN = Pattern.compile("§8§l(?:Empty|Locked) Aspect Slot");
    private final AspectInfoRegistry aspectInfoRegistry = new AspectInfoRegistry();
    public static final AspectContainerQueries ASPECT_CONTAINER_QUERIES = new AspectContainerQueries();

    private boolean disableKeys = false;
    private boolean cancelScreenClosing = false;
    private boolean rescanInProgress = false;
    private AspectDump pendingScanResult = null;

    @Persisted
    private final Storage<Map<String, List<String>>> equippedAspects = new Storage<>(new TreeMap<>());

    @Persisted
    private final Storage<Map<String, Integer>> ownedAspects = new Storage<>(new TreeMap<>());

    public AspectModel() {
        super(List.of());
    }

    @Override
    public void registerDownloads(DownloadRegistry registry) {
        aspectInfoRegistry.registerDownloads(registry);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onContentSet(ContainerSetContentEvent.Pre event) {
        if (rescanInProgress) return;

        Container currentContainer = Models.Container.getCurrentContainer();

        List<Integer> equippedSlots = new ArrayList<>();
        if (currentContainer instanceof AspectsContainer aspectsContainer) {
            equippedSlots = new ArrayList<>(aspectsContainer.getEquippedSlots());
        }

        List<Integer> ownedSlots = getOwnedSlotsFromContainer(currentContainer);

        if (ownedSlots.isEmpty()) return;

        List<String> characterEquippedAspects = new ArrayList<>();
        Map<String, Integer> newOwnedAspects = ownedAspects.get();

        for (int i = 0; i < event.getItems().size(); i++) {
            boolean owned = ownedSlots.contains(i);
            boolean equipped = equippedSlots.contains(i);

            if (!equipped && !owned) continue;

            ItemStack itemStack = event.getItems().get(i);
            if (itemStack.isEmpty()) continue;

            if (equipped) {
                StyledText itemName = StyledText.fromComponent(itemStack.getHoverName());
                if (itemName.matches(NO_ASPECT_PATTERN)) continue;
            }

            Optional<AspectItem> aspectItemOpt = Models.Item.asWynnItem(itemStack, AspectItem.class);

            if (aspectItemOpt.isEmpty()) continue;

            newOwnedAspects.put(
                    aspectItemOpt.get().getName(), aspectItemOpt.get().getTier());

            if (equipped) {
                characterEquippedAspects.add(aspectItemOpt.get().getName());
            }
        }

        if (!equippedSlots.isEmpty()) {
            Map<String, List<String>> currentEquippedAspects = equippedAspects.get();
            currentEquippedAspects.put(Models.Character.getId(), characterEquippedAspects);
            equippedAspects.store(currentEquippedAspects);
            equippedAspects.touched();
        }

        ownedAspects.store(newOwnedAspects);
        ownedAspects.touched();
    }

    // Handles right clicking adding/removing aspects, and paging through owned aspects
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onContainerSetSlot(ContainerSetSlotEvent.Pre event) {
        if (rescanInProgress) return;

        Container currentContainer = Models.Container.getCurrentContainer();

        List<Integer> equippedSlots = currentContainer instanceof AspectsContainer aspectsContainer
                ? new ArrayList<>(aspectsContainer.getEquippedSlots())
                : new ArrayList<>();

        List<Integer> ownedSlots = getOwnedSlotsFromContainer(currentContainer);

        int changedSlot = event.getSlot();
        boolean changedSlotIsOwned = ownedSlots.contains(changedSlot);
        boolean changedSlotIsEquipped = equippedSlots.contains(changedSlot);

        if (!changedSlotIsOwned && !changedSlotIsEquipped) return;

        ItemStack changedItemStack = event.getItemStack();

        if (changedSlotIsOwned && !changedItemStack.isEmpty()) {
            Optional<AspectItem> aspectItemOpt = Models.Item.asWynnItem(changedItemStack, AspectItem.class);

            if (aspectItemOpt.isPresent()) {
                Map<String, Integer> newOwnedAspects = ownedAspects.get();
                newOwnedAspects.put(
                        aspectItemOpt.get().getName(), aspectItemOpt.get().getTier());
                ownedAspects.store(newOwnedAspects);
                ownedAspects.touched();
            }
        }

        if (changedSlotIsEquipped) {
            List<String> characterAspects = new ArrayList<>();

            McUtils.mc().player.containerMenu.slots.forEach(slot -> {
                if (!equippedSlots.contains(slot.index)) return;

                ItemStack itemStack = slot.index == changedSlot ? changedItemStack : slot.getItem();
                if (itemStack.isEmpty()) return;

                StyledText itemName = StyledText.fromComponent(itemStack.getHoverName());
                if (itemName.matches(NO_ASPECT_PATTERN)) return;

                Optional<AspectItem> aspectItemOpt = Models.Item.asWynnItem(itemStack, AspectItem.class);

                if (aspectItemOpt.isEmpty()) return;

                characterAspects.add(aspectItemOpt.get().getName());
            });

            Map<String, List<String>> currentEquippedAspects = equippedAspects.get();
            currentEquippedAspects.put(Models.Character.getId(), characterAspects);
            equippedAspects.store(currentEquippedAspects);
            equippedAspects.touched();
        }
    }

    private void releaseKeys() {
        Options options = McUtils.options();

        for (KeyMapping keyMapping : options.keyMappings) {
            KeyMapping.set(keyMapping.key, false);
        }
    }

    @SubscribeEvent
    public void onKey(KeyMappingEvent event) {
        if (!disableKeys) return;

        if (event.getKey().getValue() != InputConstants.KEY_ESCAPE) {
            Handlers.ContainerQuery.endAllQueries();

            McUtils.sendWynntilsPrefixMessage(
                    Component.translatable("command.wynntils.rescan.abortText").withColor(CommonColors.RED.asInt()));

            disableKeys = false;
        }
    }

    @SubscribeEvent
    public void onMouseScroll(MouseScrollEvent event) {
        if (!disableKeys) return;

        Handlers.ContainerQuery.endAllQueries();

        McUtils.sendWynntilsPrefixMessage(
                Component.translatable("command.wynntils.rescan.abortText").withColor(CommonColors.RED.asInt()));

        disableKeys = false;
    }

    @SubscribeEvent
    public void onScreenClose(ScreenClosedEvent.Pre e) {
        if (!cancelScreenClosing || !(e.getScreen() instanceof BuildLoadoutsScreen)) return;
        e.setCanceled(true);
    }

    public Stream<AspectInfo> getAllAspectInfos() {
        return aspectInfoRegistry.getAllAspectInfos();
    }

    public AspectInfo getAspectInfo(String aspectName) {
        return aspectInfoRegistry.getFromDisplayName(aspectName);
    }

    public Optional<String> getEquippedAspect(int index) {
        List<String> characterAspects = equippedAspects.get().getOrDefault(Models.Character.getId(), new ArrayList<>());

        if (index < 0 || index >= characterAspects.size()) return Optional.empty();

        return Optional.of(characterAspects.get(index));
    }

    public Optional<String> getEquippedAspectByName(String aspectName) {
        List<String> characterAspects = equippedAspects.get().getOrDefault(Models.Character.getId(), new ArrayList<>());

        return characterAspects.stream()
                .filter(aspect -> aspect.toLowerCase(Locale.ROOT).endsWith(aspectName.toLowerCase(Locale.ROOT)))
                .findFirst();
    }

    public Optional<Integer> getAspectTierByName(String aspectName) {
        return ownedAspects.get().entrySet().stream()
                .filter(entry -> entry.getKey().toLowerCase(Locale.ROOT).endsWith(aspectName.toLowerCase(Locale.ROOT)))
                .map(Map.Entry::getValue)
                .findFirst();
    }

    public ItemAnnotation fromNameAndClass(StyledText name, ClassType classType, int tier) {
        AspectInfo aspectInfo =
                aspectInfoRegistry.getFromClassAndDisplayName(classType, name.getStringWithoutFormatting());

        if (aspectInfo == null) {
            WynntilsMod.warn("Could not find aspect info for " + name.getStringWithoutFormatting());
            return null;
        }

        return new AspectItem(aspectInfo, tier);
    }

    private List<Integer> getOwnedSlotsFromContainer(Container container) {
        if (container instanceof AspectsContainer aspectsContainer) {
            return aspectsContainer.getAspectBounds().getSlots();
        } else if (container instanceof RaidRewardChestContainer rewardChestContainer) {
            return rewardChestContainer.getAspectBounds().getSlots();
        } else if (container instanceof RaidRewardPreviewContainer rewardPreviewContainer) {
            return rewardPreviewContainer.getRewardBounds().getSlots();
        }

        return List.of();
    }

    public void clearEquippedAspectsAndRescan(
            Consumer<String> onStatus, Consumer<String> onError, Consumer<String> onComplete) {
        rescanInProgress = true;
        pendingScanResult = null;

        disableKeys = true;
        releaseKeys();

        Managers.TickScheduler.scheduleNextTick(() -> ASPECT_CONTAINER_QUERIES.scanAspectPages(
                (result) -> {
                    pendingScanResult = result;
                },
                onStatus,
                (error) -> {
                    // This needs to be delayed, because getCurrentContainer() in onContentSet returns the wrong
                    // container after a ServerboundContainerClosePacket
                    Managers.TickScheduler.scheduleLater(
                            () -> {
                                rescanInProgress = false;
                                pendingScanResult = null;
                            },
                            5);
                    onError.accept(error);
                    disableKeys = false;
                },
                (complete) -> {
                    if (pendingScanResult == null) {
                        rescanInProgress = false;
                        disableKeys = false;
                        onComplete.accept(complete);
                        return;
                    }

                    Map<String, List<String>> updatedEquipped = new TreeMap<>(equippedAspects.get());
                    updatedEquipped.put(Models.Character.getId(), new ArrayList<>(pendingScanResult.equippedAspects()));
                    equippedAspects.store(updatedEquipped);
                    equippedAspects.touched();

                    ownedAspects.store(new TreeMap<>(pendingScanResult.ownedAspects()));
                    ownedAspects.touched();

                    // This needs to be delayed, because getCurrentContainer() in onContentSet returns the wrong
                    // container after a ServerboundContainerClosePacket
                    Managers.TickScheduler.scheduleLater(
                            () -> {
                                rescanInProgress = false;
                                pendingScanResult = null;
                            },
                            5);
                    disableKeys = false;
                    onComplete.accept(complete);
                }));
    }

    public void saveCurrentAspectLoadout(
            String name, Consumer<String> onStatus, Consumer<String> onError, Consumer<String> onComplete) {
        readCurrentAspects(onStatus, onError, aspects -> {
            if (aspects.isEmpty()) {
                onError.accept(I18n.get("model.wynntils.aspect.notUnlocked"));
                return;
            }

            Services.loadout.saveAspectLoadout(name, aspects.get());
            WynntilsMod.info("Saved aspect loadout: " + name);
            onComplete.accept(I18n.get("model.wynntils.aspect.finishedDumping"));
        });
    }

    public void readCurrentAspects(
            Consumer<String> onStatus, Consumer<String> onError, Consumer<Optional<SavableAspectSet>> onComplete) {
        cancelScreenClosing = true;

        ASPECT_CONTAINER_QUERIES.dumpAspectContainer(
                onStatus,
                (error) -> {
                    onError.accept(error);
                    cancelScreenClosing = false;
                },
                (aspects) -> {
                    onComplete.accept(aspects);
                    cancelScreenClosing = false;
                });
    }

    public void loadAspectLoadout(
            String name, Consumer<String> onStatus, Consumer<String> onError, Consumer<String> onComplete) {
        SavableAspectSet loadout = Services.loadout.getAspectLoadout(name);
        if (loadout == null) {
            onError.accept(I18n.get("model.wynntils.aspect.noSavedLoadout", name));
            return;
        }

        ClassType currentClass = Models.Character.getClassType();
        if (loadout.classType() != null && loadout.classType() != currentClass && currentClass != ClassType.NONE) {
            onError.accept(I18n.get(
                    "model.wynntils.aspect.wrongClass",
                    name,
                    loadout.classType().getName(),
                    currentClass.getName()));
            return;
        }

        if (loadout.aspectNames().isEmpty()) {
            onComplete.accept(I18n.get("model.wynntils.aspect.emptyLoadout", name));
            return;
        }

        // Close any open background container before starting the query
        ContainerUtils.closeBackgroundContainer();

        cancelScreenClosing = true;

        ASPECT_CONTAINER_QUERIES.applyAspectLoadout(
                loadout.aspectNames(),
                onStatus,
                (error) -> {
                    onError.accept(error);
                    cancelScreenClosing = false;
                },
                (complete) -> {
                    onComplete.accept(complete);
                    cancelScreenClosing = false;
                });
    }
}
