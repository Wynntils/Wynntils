/*
 * Copyright © Wynntils 2024-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.trademarket;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.WynntilsMod;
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
import com.wynntils.mc.event.ContainerContentsExtractEvent;
import com.wynntils.mc.event.InventoryMouseClickedEvent;
import com.wynntils.mc.event.ItemTooltipExtractEvent;
import com.wynntils.mc.event.MenuEvent.MenuClosedEvent;
import com.wynntils.mc.event.ScreenClosedEvent;
import com.wynntils.models.gear.type.GearInfo;
import com.wynntils.models.items.items.game.GearBoxItem;
import com.wynntils.models.trademarket.event.TradeMarketChatInputEvent;
import com.wynntils.models.trademarket.type.TradeMarketState;
import com.wynntils.screens.base.widgets.InfoButton;
import com.wynntils.utils.mc.KeyboardUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.wynn.ContainerUtils;
import com.wynntils.utils.wynn.WynnUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.TRADEMARKET)
public class TradeMarketQuickSearchFeature extends Feature {
    @Persisted
    private final Config<Boolean> instantSearch = new Config<>(true);

    @Persisted
    private final Config<Boolean> autoCancel = new Config<>(true);

    @Persisted
    private final Config<Boolean> hidePrompt = new Config<>(false);

    @RegisterKeyBind
    private final KeyBind quickSearchKeyBind = KeyBindDefinition.QUICK_SEARCH_TRADE_MARKET.create(this::tryQuickSearch);

    // The TM is very peculiar...
    // 'Emerald Pouch' results in all Tiers of Pouches, to find a specific tier one needs to search only the tier.
    // e.g. "Emerald Pouch [Tier V]" results in nothing, while "[Tier V]" results in the desired Pouches.
    // (This is also the reason replaceFirst is used,
    // as "Emerald Pouch" would be the first match, and "[Tier V]" would not get removed.)

    // '\\[.*?\\]' Many items have square brackets at the end displaying some kind of information.
    // e.g. durability on crafted items [50%], uses on consumables [3/3], stars on materials and ingredients [✫✫✫]

    // '\\[\\uE000-\\uF8FF\\]' This range contains special chars used by Wynncraft.
    // e.g. The prof icon at the beginning of Gathering tools

    // '\\u2B21' Just the hexagon char "⬡" used for Shinies.
    // 'Unidentified \\u2B21' As of now there is no known way of matching unided shinies, shiny is the next best thing.
    private static final Pattern CUT_PATTERN =
            Pattern.compile("(Emerald Pouch|\\[.*?\\]|[\\uE000-\\uF8FF]+|Unidentified \\u2B21|\\u2B21)\\s*");

    // Similarly to the Pouches, the elemental/skill potions cannot be found by their full name (Other potions can).
    // If we are searching such a potion, we simply search the second part. '.' matches the icon and '\w+' the skill.
    // e.g. "Potion of ✤ Strength [2/2]" -> "Potion of ✤ Strength" -> "✤ Strength"
    private static final Pattern POTION_PATTERN = Pattern.compile("^Potion of (. \\w+)");

    // Dungeon keys need to preserve internal ÀÀÀ separators for TM matching
    private static final Pattern DUNGEON_KEY_PATTERN = Pattern.compile(".* KeyÀ*$");
    private static final Pattern TRAILING_KEY_PADDING_PATTERN = Pattern.compile("À+$");

    private static final int BUTTON_SIZE = 20;

    private static final int SEARCH_SLOT = 47;
    private String searchQuery;
    private boolean openChatWhenContainerClosed = false;
    private boolean quickSearching = false;
    private boolean instantSearchingSendChat = false;
    private boolean instantSearchingCloseMenu = false;
    private final List<AbstractButton> guessedGearList = new ArrayList<>();

    public TradeMarketQuickSearchFeature() {
        super(new ProfileDefault.Builder()
                .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.LITE, ConfigProfile.MINIMAL)
                .build());
    }

    @SubscribeEvent
    public void onScreenClosed(ScreenClosedEvent.Post event) {
        if (!guessedGearList.isEmpty()) {
            guessedGearList.clear();
        }

        if (Models.TradeMarket.inChatInput() && event.getScreen() instanceof ChatScreen) {
            if (autoCancel.get() && KeyboardUtils.isKeyDown(InputConstants.KEY_ESCAPE)) {
                McUtils.sendChat("cancel");
            }
            return;
        }

        if (openChatWhenContainerClosed) {
            openChat();
            openChatWhenContainerClosed = false;
        }
    }

    // EventPriority.HIGH so that InventoryEmeraldCountFeature does not render.
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onMenuClosed(MenuClosedEvent event) {
        if (!Models.TradeMarket.inTradeMarket()) return;

        if (instantSearchingCloseMenu) {
            event.setCanceled(true);
            instantSearchingCloseMenu = false;
        }
    }

    @SubscribeEvent
    public void onTradeMarketChatInput(TradeMarketChatInputEvent event) {
        if (event.getState() == TradeMarketState.SEARCH_CHAT_INPUT && instantSearchingSendChat) {
            event.setResponse(searchQuery);
            event.cancelChat();
            instantSearchingSendChat = false;
            return;
        }

        // If the GUI closed first, we can open the chat immediately, otherwise
        // tell the MenuClosedEvent listener to open it when the container closes.
        if (McUtils.screen() == null) {
            openChat();
        } else {
            openChatWhenContainerClosed = true;
        }

        if (hidePrompt.get()) {
            event.cancelChat();
        }
    }

    @SubscribeEvent
    public void onContainerContentsExtract(ContainerContentsExtractEvent event) {
        if (!Models.TradeMarket.getTradeMarketState().isResults()) return;

        if (guessedGearList.isEmpty()) return;

        for (AbstractButton button : guessedGearList) {
            button.extractRenderState(event.getGuiGraphics());
        }
    }

    @SubscribeEvent
    public void onInventoryMouseClicked(InventoryMouseClickedEvent event) {
        if (!Models.TradeMarket.getTradeMarketState().isResults()) return;

        if (guessedGearList.isEmpty()) return;

        // Only allow LMB and RMB because default keybind is MMB which is clicked outside the list and therefore will
        // immediately close it
        // Also dissallow any modifiers because someone might want to bind quick search to LMB/RMB + modifier which
        // would result in the same thing
        MouseButtonEvent mouseEvent = event.getMouseButtonEvent();
        int keycode = mouseEvent.buttonInfo().button();
        if (keycode != InputConstants.MOUSE_BUTTON_LEFT && keycode != InputConstants.MOUSE_BUTTON_RIGHT) return;
        if (mouseEvent.hasControlDown()
                || mouseEvent.hasControlDownWithQuirk()
                || mouseEvent.hasShiftDown()
                || mouseEvent.hasAltDown()) return;

        for (AbstractButton button : guessedGearList) {
            if (button.isMouseOver(event.getMouseX(), event.getMouseY())) {
                button.playDownSound(Minecraft.getInstance().getSoundManager());
                button.onClick(mouseEvent, event.isDoubleClick());
                event.setCanceled(true);
                return;
            }
        }

        guessedGearList.clear();
    }

    @SubscribeEvent
    public void onItemTooltipExtract(ItemTooltipExtractEvent event) {
        if (!Models.TradeMarket.getTradeMarketState().isResults()) return;

        if (guessedGearList.isEmpty()) return;

        // Don't render item tooltips if mouse is hovering a button.
        // Otherwise tooltip will be rendered over it and block the view.
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        for (AbstractButton button : guessedGearList) {
            if (button.isMouseOver(graphics.mouseX(), graphics.mouseY())) {
                event.setCanceled(true);
                return;
            }
        }
    }

    private void openChat() {
        if (quickSearching) {
            McUtils.openChatScreen(searchQuery);
            quickSearching = false;
        } else {
            McUtils.openChatScreen("");
        }
    }

    private void tryQuickSearch(SlotWidget hoveredSlot) {
        if (!Models.TradeMarket.getTradeMarketState().isResults()
                || hoveredSlot == null
                || !hoveredSlot.slot().hasItem()) return;

        boolean shouldInstantSearch = instantSearch.get() != KeyboardUtils.isKeyDown(InputConstants.KEY_LSHIFT);

        ItemStack itemStack = hoveredSlot.slot().getItem();
        Optional<GearBoxItem> gearBoxItemOpt = Models.Item.asWynnItem(itemStack, GearBoxItem.class);
        if (gearBoxItemOpt.isPresent()) {
            guessedGearList.clear();
            GearBoxItem gearBoxItem = gearBoxItemOpt.get();
            List<GearInfo> possibleGear = Models.Gear.getPossibleGears(gearBoxItem);
            if (possibleGear.isEmpty()) {
                WynntilsMod.warn(
                        "Tried Quick Searching gear box item " + gearBoxItem + ", but found no possible gear.");
                return;
            }

            Screen screen = McUtils.screen();
            Font font = McUtils.mc().font;
            final float scale = 1.25f;

            int buttonWidth = Integer.MIN_VALUE;
            for (GearInfo gearInfo : possibleGear) {
                buttonWidth = Math.max(buttonWidth, Math.round(font.width(gearInfo.name()) * scale));
            }
            final int buttonHeight = Math.round(font.lineHeight * scale);

            int listHeight = buttonHeight * possibleGear.size();
            int colCount = 1;
            while (listHeight > screen.height) {
                listHeight /= 2;
                colCount += 1;
            }

            final int rowCount = listHeight / buttonHeight;
            final int listWidth = colCount * buttonWidth;
            final int xStart = (screen.width - listWidth) / 2;
            final int yStart = (screen.height - listHeight) / 2;
            for (int col = 0; col < colCount; col++) {
                for (int row = 0; row < rowCount; row++) {
                    guessedGearList.add(Button.builder(
                                    Component.literal(possibleGear
                                            .get(col * rowCount + row)
                                            .name()),
                                    button -> onGuessGearPress(button, shouldInstantSearch))
                            .pos(xStart + col * buttonWidth, yStart + buttonHeight * row)
                            .size(buttonWidth, buttonHeight)
                            .build());
                }
            }

            guessedGearList.add(new InfoButton(
                    xStart,
                    yStart - BUTTON_SIZE,
                    Component.empty()
                            .append(Component.translatable("feature.wynntils.tradeMarketQuickSearch.guessGearList.help")
                                    .withStyle(ChatFormatting.UNDERLINE))
                            .append(Component.literal("\n"))
                            .append(Component.translatable(
                                            "feature.wynntils.tradeMarketQuickSearch.guessGearList.help1")
                                    .withStyle(ChatFormatting.GRAY))
                            .append(Component.literal("\n"))
                            .append(Component.translatable(
                                            "feature.wynntils.tradeMarketQuickSearch.guessGearList.help2")
                                    .withStyle(ChatFormatting.GRAY))));

            guessedGearList.add(Button.builder(
                            Component.literal("X").withStyle(ChatFormatting.RED), button -> guessedGearList.clear())
                    .pos(xStart + listWidth - BUTTON_SIZE, yStart - BUTTON_SIZE)
                    .size(BUTTON_SIZE, BUTTON_SIZE)
                    .build());

            return;
        }

        searchQuery = StyledText.fromComponent(itemStack.getHoverName()).getStringWithoutFormatting();
        searchQuery = getSearchQuery(searchQuery);

        startQuickSearch(shouldInstantSearch);
    }

    private String getSearchQuery(String rawName) {
        String searchTerm = CUT_PATTERN.matcher(rawName).replaceFirst("");
        Matcher potionMatcher = POTION_PATTERN.matcher(searchTerm);
        if (potionMatcher.matches()) {
            searchTerm = potionMatcher.group(1);
        } else if (DUNGEON_KEY_PATTERN.matcher(searchTerm).matches()) {
            searchTerm = TRAILING_KEY_PADDING_PATTERN.matcher(searchTerm).replaceAll("");
        } else {
            searchTerm = WynnUtils.stripItemNameMarkers(searchTerm);
        }

        searchTerm = searchTerm.trim();

        WynntilsMod.info("Quick Searching: " + rawName + " -> " + searchTerm);
        return searchTerm;
    }

    private void onGuessGearPress(Button button, boolean shouldInstantSearch) {
        guessedGearList.clear();
        searchQuery = button.getMessage().getString();
        startQuickSearch(shouldInstantSearch);
    }

    private void startQuickSearch(boolean shouldInstantSearch) {
        if (searchQuery == null || searchQuery.isBlank()) return;

        // Only arm the pending search after a concrete query is ready; the gear box chooser can be dismissed
        if (shouldInstantSearch) {
            instantSearchingSendChat = true;
            instantSearchingCloseMenu = true;
        } else {
            quickSearching = true;
        }

        ContainerUtils.clickOnSlot(
                SEARCH_SLOT,
                McUtils.containerMenu().containerId,
                InputConstants.MOUSE_BUTTON_LEFT,
                McUtils.containerMenu().getItems());
    }
}
