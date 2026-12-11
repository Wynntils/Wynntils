/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.ui;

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
import com.wynntils.core.persisted.config.ConfigProfile;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.wrappedscreen.event.WrappedScreenOpenEvent;
import com.wynntils.mc.event.ArmSwingEvent;
import com.wynntils.mc.event.ContainerClickEvent;
import com.wynntils.mc.event.PlayerInteractEvent;
import com.wynntils.mc.event.UseItemEvent;
import com.wynntils.screens.activities.WynntilsContentBookScreen;
import com.wynntils.screens.base.WynntilsMenuScreenBase;
import com.wynntils.screens.guides.WynntilsGuideScreen;
import com.wynntils.screens.overlays.placement.OverlayManagementScreen;
import com.wynntils.screens.overlays.selection.OverlaySettingsScreen;
import com.wynntils.screens.wynntilsmenu.WynntilsMenuScreen;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.type.ShiftBehavior;
import com.wynntils.utils.wynn.ContainerUtils;
import com.wynntils.utils.wynn.InventoryUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.UI)
public class WynntilsContentBookFeature extends Feature {
    private static final StyledText CONTENT_BOOK_NAME = StyledText.fromString("§dContent Book");

    @RegisterKeyBind
    private final KeyBind openContentBook = KeyBindDefinition.OPEN_CONTENT_BOOK.create(
            () -> ContainerUtils.openInventory(InventoryUtils.CONTENT_BOOK_SLOT_NUM));

    @RegisterKeyBind
    private final KeyBind openWynntilsMenu = KeyBindDefinition.OPEN_WYNNTILS_MENU.create(
            () -> WynntilsMenuScreenBase.openBook(WynntilsMenuScreen.create()));

    @RegisterKeyBind
    private final KeyBind openOverlayMenu =
            KeyBindDefinition.OPEN_OVERLAY_MENU.create(() -> McUtils.setScreen(OverlaySettingsScreen.create()));

    @RegisterKeyBind
    private final KeyBind openOverlayFreeMove = KeyBindDefinition.OPEN_OVERLAY_FREE_MOVE.create(
            () -> McUtils.setScreen(OverlayManagementScreen.create(null)));

    @RegisterKeyBind
    private final KeyBind openGuidesList = KeyBindDefinition.OPEN_GUIDES_LIST.create(
            () -> WynntilsMenuScreenBase.openBook(WynntilsGuideScreen.create(null)));

    @Persisted
    private final Config<ShiftBehavior> shiftBehaviorConfig = new Config<>(ShiftBehavior.DISABLED_IF_SHIFT_HELD);

    @Persisted
    private final Config<Boolean> openWynntilsMenuInstead = new Config<>(false);

    @Persisted
    public final Config<Boolean> displayOverallProgress = new Config<>(true);

    private boolean shiftClickedBookItem = false;

    public WynntilsContentBookFeature() {
        super(new ProfileDefault.Builder()
                .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.NEW_PLAYER, ConfigProfile.LITE)
                .build());
    }

    @SubscribeEvent
    public void onSwing(ArmSwingEvent event) {
        handleClick(event);
    }

    @SubscribeEvent
    public void onUseItem(UseItemEvent event) {
        handleClick(event);
    }

    @SubscribeEvent
    public void onUseItemOn(PlayerInteractEvent.RightClickBlock event) {
        handleClick(event);
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent.Interact event) {
        handleClick(event);
    }

    @SubscribeEvent
    public void onContainerClick(ContainerClickEvent event) {
        if (Models.WorldState.inCharacterWardrobe()) return;

        ItemStack clicked = event.getItemStack();
        if (clicked.isEmpty()) return;
        if (StyledText.fromComponent(clicked.getHoverName()).equals(CONTENT_BOOK_NAME)) {
            shiftClickedBookItem = McUtils.player().isShiftKeyDown();
        }
    }

    @SubscribeEvent
    public void onWrappedScreenOpen(WrappedScreenOpenEvent event) {
        if (event.getWrappedScreenClass() != WynntilsContentBookScreen.class) return;
        if (Models.WorldState.inCharacterWardrobe()) return;

        boolean shouldOpen = false;

        switch (shiftBehaviorConfig.get()) {
            case NONE -> {
                shouldOpen = true;
            }
            case ENABLED_IF_SHIFT_HELD -> {
                if (shiftClickedBookItem) {
                    shouldOpen = true;
                }
            }
            case DISABLED_IF_SHIFT_HELD -> {
                if (!shiftClickedBookItem) {
                    shouldOpen = true;
                }
            }
        }

        if (shouldOpen) {
            event.setOpenScreen(true);
            shiftClickedBookItem = false;
        }
    }

    private void handleClick(ICancellableEvent cancellableEvent) {
        if (Models.WorldState.inCharacterWardrobe()) return;

        shiftClickedBookItem = McUtils.player().isShiftKeyDown();

        ItemStack itemInHand = McUtils.player().getItemInHand(InteractionHand.MAIN_HAND);
        if (openWynntilsMenuInstead.get()
                && StyledText.fromComponent(itemInHand.getHoverName()).equals(CONTENT_BOOK_NAME)) {
            cancellableEvent.setCanceled(true);
            WynntilsMenuScreenBase.openBook(WynntilsMenuScreen.create());
        }
    }
}
