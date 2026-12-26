/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.consumers.features.properties.RegisterKeyBind;
import com.wynntils.core.keybinds.KeyBind;
import com.wynntils.core.keybinds.KeyBindDefinition;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.persisted.config.HiddenConfig;
import com.wynntils.mc.event.ContainerClickEvent;
import com.wynntils.mc.event.ContainerContentsExtractEvent;
import com.wynntils.mc.event.DropHeldItemEvent;
import com.wynntils.models.containers.containers.InventoryContainer;
import com.wynntils.models.containers.containers.MountFeederContainer;
import com.wynntils.models.containers.type.FullscreenContainerProperty;
import com.wynntils.models.items.items.game.MultiHealthPotionItem;
import com.wynntils.models.items.properties.GearTypeItemProperty;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.wynn.ContainerUtils;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.INVENTORY)
public class ItemLockFeature extends Feature {
    private static final String INTERACT_MODEL_DATA_KEY = "interact";

    @RegisterKeyBind
    private final KeyBind lockSlotKeyBind = KeyBindDefinition.LOCK_SLOT.create(this::tryChangeLockStateOnHoveredSlot);

    @Persisted
    private final HiddenConfig<Map<String, Set<Integer>>> classSlotLockMap = new HiddenConfig<>(new TreeMap<>());

    @Persisted
    private final Config<Boolean> blockAllActionsOnLockedItems = new Config<>(false);

    @Persisted
    private final Config<Boolean> allowClickOnEmeraldPouchInBlockingMode = new Config<>(true);

    @Persisted
    private final Config<Boolean> allowClickOnMultiHealthPotionsInBlockingMode = new Config<>(true);

    @Persisted
    private final Config<Boolean> preventClicksInCutscene = new Config<>(true);

    @Persisted
    private final Config<Boolean> preventOffhandSlotClicks = new Config<>(true);

    public ItemLockFeature() {
        super(ProfileDefault.ENABLED);
    }

    @SubscribeEvent
    public void onContainerContentsExtract(ContainerContentsExtractEvent event) {
        AbstractContainerScreen<?> abstractContainerScreen = event.getScreen();

        // Don't render lock on full screen containers
        if (Models.Container.getCurrentContainer() instanceof FullscreenContainerProperty) return;
        if (Models.Housing.isInEditMode()) return;

        for (Integer slotId : classSlotLockMap.get().getOrDefault(Models.Character.getId(), new TreeSet<>())) {
            Optional<Slot> lockedSlot = abstractContainerScreen.getMenu().slots.stream()
                    .filter(slot -> slot.container instanceof Inventory && slot.getContainerSlot() == slotId)
                    .findFirst();

            if (lockedSlot.isEmpty()) {
                continue;
            }

            extractLockedSlot(event.getGuiGraphics(), abstractContainerScreen, lockedSlot.get());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onInventoryClickEvent(ContainerClickEvent event) {
        // Don't lock fullscreen container slots
        if (!(McUtils.screen() instanceof AbstractContainerScreen<?> abstractContainerScreen)
                || Models.Container.getCurrentContainer() instanceof FullscreenContainerProperty) return;
        if (Models.Container.getCurrentContainer() instanceof MountFeederContainer) return;
        if (Models.Container.getCurrentContainer() instanceof InventoryContainer) {
            if (preventClicksInCutscene.get() && Models.Cutscene.isCutsceneActive()) {
                event.setCanceled(true);
                return;
            }
            if (preventOffhandSlotClicks.get() && event.getSlotNum() == InventoryMenu.SHIELD_SLOT) {
                event.setCanceled(true);
                return;
            }
        }
        if (!blockAllActionsOnLockedItems.get() && event.getContainerInput() != ContainerInput.THROW) return;
        if (Models.Housing.isInEditMode()) return;

        if (event.getContainerInput() == ContainerInput.SWAP
                && Models.Item.asWynnItemProperty(event.getItemStack(), GearTypeItemProperty.class)
                        .isPresent()) {
            return;
        } else if (event.getContainerInput() == ContainerInput.PICKUP) {
            CustomModelData modelData = event.getItemStack().get(DataComponents.CUSTOM_MODEL_DATA);

            if (modelData != null && modelData.strings().contains(INTERACT_MODEL_DATA_KEY)) return;
        }

        // We have to match slot.index here, because the event slot number is an index as well
        Optional<Slot> slotOptional = abstractContainerScreen.getMenu().slots.stream()
                .filter(slot -> slot.container instanceof Inventory && slot.index == event.getSlotNum())
                .findFirst();

        if (slotOptional.isEmpty()) {
            return;
        }

        // We want to allow opening emerald pouches and deleting potions even if locked
        // Right click is used to perform these actions, left click picks them up
        // So only allow right click actions
        if (event.getMouseButton() == ContainerUtils.getContainerClickButton(InputConstants.MOUSE_BUTTON_RIGHT)) {
            if (allowClickOnEmeraldPouchInBlockingMode.get()
                    && Models.Emerald.isEmeraldPouch(slotOptional.get().getItem())) {
                return;
            }

            if (allowClickOnMultiHealthPotionsInBlockingMode.get()
                    && Models.Item.asWynnItem(slotOptional.get().getItem(), MultiHealthPotionItem.class)
                            .isPresent()) {
                return;
            }
        }

        if (classSlotLockMap
                .get()
                .getOrDefault(Models.Character.getId(), new TreeSet<>())
                .contains(slotOptional.get().getContainerSlot())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDrop(DropHeldItemEvent event) {
        ItemStack selected = McUtils.inventory().getSelectedItem();
        Optional<Slot> heldItemSlot = McUtils.inventoryMenu().slots.stream()
                .filter(slot -> slot.getItem() == selected)
                .findFirst();
        if (heldItemSlot.isEmpty()) return;
        if (Models.Housing.isInEditMode()) return;

        if (classSlotLockMap
                .get()
                .getOrDefault(Models.Character.getId(), new TreeSet<>())
                .contains(heldItemSlot.get().getContainerSlot())) {
            event.setCanceled(true);
        }
    }

    private void extractLockedSlot(
            GuiGraphicsExtractor guiGraphics, AbstractContainerScreen<?> containerScreen, Slot lockedSlot) {
        RenderUtils.drawScalingTexturedRect(
                guiGraphics,
                Texture.ITEM_LOCK.identifier(),
                ((containerScreen.leftPos + lockedSlot.x)) + 12,
                ((containerScreen.topPos + lockedSlot.y)) - 4,
                8,
                8,
                8,
                8);
    }

    private void tryChangeLockStateOnHoveredSlot(SlotWidget hoveredSlot) {
        if (hoveredSlot == null || !(hoveredSlot.slot().container instanceof Inventory)) return;

        Slot slot = hoveredSlot.slot();

        classSlotLockMap.get().putIfAbsent(Models.Character.getId(), new TreeSet<>());

        Set<Integer> classSet = classSlotLockMap.get().get(Models.Character.getId());

        if (classSet.contains(slot.getContainerSlot())) {
            classSet.remove(slot.getContainerSlot());
        } else {
            classSet.add(slot.getContainerSlot());
        }

        classSlotLockMap.touched();
    }
}
