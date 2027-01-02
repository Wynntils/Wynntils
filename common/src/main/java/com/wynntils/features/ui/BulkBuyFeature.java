/*
 * Copyright © Wynntils 2023-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.StyledTextPart;
import com.wynntils.core.text.fonts.WynnFont;
import com.wynntils.core.text.fonts.wynnfonts.WynncraftKeybindsFont;
import com.wynntils.core.text.type.StyleType;
import com.wynntils.mc.event.ContainerClickEvent;
import com.wynntils.mc.event.ContainerCloseEvent;
import com.wynntils.mc.event.ItemTooltipExtractEvent;
import com.wynntils.mc.event.ScreenInitEvent;
import com.wynntils.mc.event.SetSlotEvent;
import com.wynntils.mc.event.TickEvent;
import com.wynntils.screens.bulkbuy.widgets.BulkBuyWidget;
import com.wynntils.utils.mc.KeyboardUtils;
import com.wynntils.utils.mc.LoreUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.type.ActionSpeed;
import com.wynntils.utils.type.IterationDecision;
import com.wynntils.utils.wynn.ContainerUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.UI)
public class BulkBuyFeature extends Feature {
    @Persisted
    private final Config<Integer> bulkBuyAmount = new Config<>(4);

    @Persisted
    private final Config<ActionSpeed> bulkBuySpeed = new Config<>(ActionSpeed.BALANCED);

    private static final String MERCHANT_TITLE_SUFFIX = " Merchant";
    // Test in BulkBuyFeature_PRICE_PATTERN
    private static final Pattern PRICE_PATTERN = Pattern.compile(
            "(?:§f\uDB00\uDC05)?§6\uDAFF\uDFFC\uF001\uDB00\uDC06 (?:§f\uDB00\uDC00)?§(?:a✔|c✖)§. (?:§f)?(\\d{1,3}(?:,\\d{3})*)² §8\\((.+)\\)");

    private static final StyledText TREASURE_MERCHANT_TITLE =
            StyledText.fromString(ChatFormatting.GREEN + "Treasure Merchant");
    // Test in BulkBuyFeature_TREASURE_MERCHANT_PRICE_PATTERN
    private static final Pattern TREASURE_MERCHANT_PRICE_PATTERN =
            Pattern.compile("§6\uDAFF\uDFFC\uF001\uDB00\uDC06 §(?:a✔|c✖)§6 §f(\\d+)x §6([\\w ]+)");

    private static final ChatFormatting BULK_BUY_ACTIVE_COLOR = ChatFormatting.GREEN;

    private BulkBuyWidget bulkBuyWidget;
    private int bulkBoughtSlotNumber = -1; // Slot number of the thing we're buying
    private AbstractContainerMenu bulkBoughtContainer = null; // Shop container we're buying from
    private ItemStack bulkBoughtItemStack = null; // Item we're buying
    private int bulkBoughtAmount = 0; // Amount remaining that we need to buy
    private ItemPrice bulkBoughtPrice = null; // Price of a single item

    public BulkBuyFeature() {
        super(
                ProfileDefault.onlyDefault(),
                List.of(
                        ConfigDependency.functionality(Models.Emerald.countEmeralds),
                        ConfigDependency.customization(Models.Emerald.recountInterval)));
    }

    @SubscribeEvent
    public void onShopOpened(SetSlotEvent.Post e) {
        // This event handles the first init of the shop, we cannot use ScreenInitEvent for this as
        // it will be fired before the shop contents are sent by the server

        // Shop titles are in slot 4, eg. §aScroll Merchant
        // Shops are all size 54 for double chest, sometimes size 41 is sent (no idea what it's for)
        if (e.getSlot() != 4 || e.getContainer().getContainerSize() != 54) return;

        initBulkBuyWidget(McUtils.screen());
    }

    @SubscribeEvent
    public void onContainerOpened(ScreenInitEvent.Post e) {
        // This event handles any reinit required, eg window resize
        // It will not make a widget on first init
        initBulkBuyWidget(e.getScreen());
    }

    private void initBulkBuyWidget(Screen screen) {
        if (!(screen instanceof ContainerScreen containerScreen)) return;
        if (!(containerScreen.getMenu() instanceof AbstractContainerMenu acm)) return;
        if (acm.getItems().size() != 90) return;

        // resizing clears the widget, even while buying
        if (containerScreen.renderables.contains(bulkBuyWidget)) return;

        StyledText title = StyledText.fromComponent(acm.getSlot(4).getItem().getHoverName());
        if (!title.startsWith(ChatFormatting.GREEN.toString()) || !title.endsWith(MERCHANT_TITLE_SUFFIX)) return;

        bulkBuyWidget = new BulkBuyWidget(
                containerScreen.leftPos,
                containerScreen.topPos - 5,
                Texture.BULK_BUY_PANEL.width(),
                Texture.BULK_BUY_PANEL.height(),
                250);
        if (bulkBoughtSlotNumber != -1) {
            updateBulkBuyWidget();
        }

        // Using addRenderableWidget causes the widget's click box to cover the item slots
        // And we cannot change the Z level for widgets added like this
        // And since we don't need to handle clicks on the widget ever, this is fine
        containerScreen.renderables.add(bulkBuyWidget);
    }

    @SubscribeEvent
    public void onSlotClicked(ContainerClickEvent e) {
        if (!KeyboardUtils.isShiftDown() || e.getContainerInput() != ContainerInput.QUICK_MOVE) return;

        AbstractContainerMenu container = e.getContainerMenu();
        ItemStack itemStack = e.getItemStack();
        if (!isBulkBuyable(container, itemStack)) return;

        ItemPrice itemPrice = findItemPrice(container, LoreUtils.getLore(itemStack));
        if (itemPrice == null) return;

        if (!itemPrice.canAfford(bulkBoughtAmount + bulkBuyAmount.get())) {
            McUtils.sendErrorToClient(I18n.get("feature.wynntils.bulkBuy.bulkBuyCannotAfford"));
            return;
        }

        if (bulkBoughtSlotNumber == -1) {
            // we're starting a new bulk buy
            bulkBoughtSlotNumber = e.getSlotNum();
            bulkBoughtContainer = container;
            bulkBoughtItemStack = itemStack;
            bulkBoughtAmount = bulkBuyAmount.get();
            bulkBoughtPrice = itemPrice;
        } else if (bulkBoughtSlotNumber != e.getSlotNum()) {
            // we're trying to buy a different item
            McUtils.sendErrorToClient(I18n.get("feature.wynntils.bulkBuy.bulkBuyDifferentItem"));
            return;
        } else {
            // we're buying more of the same item
            bulkBoughtAmount += bulkBuyAmount.get();
        }
        updateBulkBuyWidget();

        e.setCanceled(true);
    }

    @SubscribeEvent
    public void onShopClosed(ContainerCloseEvent.Pre e) {
        resetBulkBuy(false);
        bulkBuyWidget = null;
    }

    @SubscribeEvent
    public void onTickPurchase(TickEvent e) {
        if (bulkBoughtSlotNumber == -1) return;
        if (McUtils.mc().level.getGameTime() % bulkBuySpeed.get().getTicksDelay() != 0) return;

        ContainerUtils.clickOnSlot(
                bulkBoughtSlotNumber,
                bulkBoughtContainer.containerId,
                InputConstants.MOUSE_BUTTON_RIGHT,
                bulkBoughtContainer.getItems());
        --bulkBoughtAmount;

        if (bulkBoughtAmount <= 0) {
            resetBulkBuy(true);
        } else {
            updateBulkBuyWidget();
        }
    }

    private void updateBulkBuyWidget() {
        bulkBuyWidget.setBulkBoughtItem(new BulkBoughtItem(
                bulkBoughtItemStack, bulkBoughtAmount, bulkBoughtPrice.formatTotal(bulkBoughtAmount)));
    }

    private void resetBulkBuy(boolean resetWidget) {
        bulkBoughtSlotNumber = -1;
        bulkBoughtContainer = null;
        bulkBoughtAmount = 0;
        bulkBoughtPrice = null;

        if (!resetWidget) return;
        bulkBuyWidget.setBulkBoughtItem(null);
    }

    // This needs to be low so it runs after weapon tooltips are generated (for weapon merchants)
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onItemTooltipExtract(ItemTooltipExtractEvent event) {
        if (!isBulkBuyable(McUtils.containerMenu(), event.getItemStack())) return;

        MutableComponent component = Component.empty()
                .append(WynnFont.asFont("key_shift", WynncraftKeybindsFont.class))
                .append(" ")
                .append(WynnFont.asFont("key_plus", WynncraftKeybindsFont.class))
                .append(" ")
                .append(WynnFont.asFont("left_click", WynncraftKeybindsFont.class))
                .append(Component.literal(" ")
                        .append(Component.translatable("feature.wynntils.bulkBuy.bulkBuyActive", bulkBuyAmount.get()))
                        .withStyle(BULK_BUY_ACTIVE_COLOR));

        List<Component> tooltips = List.of(component);

        event.setTooltips(LoreUtils.appendTooltip(
                event.getItemStack(),
                replacePrices(McUtils.containerMenu(), event.getItemStack(), event.getTooltips()),
                tooltips));
    }

    private ItemPrice findItemPrice(AbstractContainerMenu menu, List<StyledText> lore) {
        MerchantPriceType priceType = getPriceType(menu);

        for (StyledText styledTextParts : lore) {
            Matcher priceMatcher = styledTextParts.getMatcher(priceType.pattern());
            if (priceMatcher.find()) {
                return priceType.createPrice(priceMatcher);
            }
        }

        WynntilsMod.warn("Bulk Buy could not find price for " + lore.getFirst().getString());
        return null;
    }

    /**
     * When shift is pressed:
     * Adds the amount to buy to the item name.
     * Replaces the price in the lore with the bulk buy price.
     * Also replaces the "✔" with a "✖" with a if the user can't afford the bulk buy.
     * @param oldLore Lore of the item that user wants to bulk buy
     * @return New lore with the above replacements
     */
    private List<Component> replacePrices(AbstractContainerMenu menu, ItemStack itemStack, List<Component> oldLore) {
        if (!KeyboardUtils.isShiftDown()) return oldLore;

        List<Component> returnable = new ArrayList<>(oldLore);
        MerchantPriceType priceType = getPriceType(menu);
        boolean replacedPrice = false;

        // Add the amount to buy to the item name
        returnable.set(0, Component.literal(bulkBuyAmount.get() + "x ").append(itemStack.getHoverName()));

        // iterate through lore to find the price, then replace it with the bulk buy price
        // there is no better way to do this since we cannot tell which line is the price (user may or may not have nbt
        // lines enabled/disabled)
        for (Component line : oldLore) {
            StyledText oldLine = StyledText.fromComponent(line);
            Matcher priceMatcher = oldLine.getMatcher(priceType.pattern());
            if (!priceMatcher.find()) continue;

            ItemPrice itemPrice = priceType.createPrice(priceMatcher);
            int newPrice = Integer.parseInt(priceMatcher.group(1).replaceAll(",", "")) * bulkBuyAmount.get();
            StyledText newLine = oldLine.iterateBackwards((part, changes) -> {
                if (!itemPrice.canAfford(bulkBuyAmount.get())
                        && part.getString(null, StyleType.NONE).equals("✔")) {
                    changes.remove(part);
                    StyledTextPart newPart = new StyledTextPart(
                            "✖", part.getPartStyle().getStyle().withColor(ChatFormatting.RED), null, Style.EMPTY);
                    changes.add(newPart);
                }
                if (part.getString(null, StyleType.NONE).startsWith(priceMatcher.group(1))) {
                    changes.remove(part);
                    StyledTextPart newPart = new StyledTextPart(
                            priceType.formatLineAmount(part.getString(null, StyleType.NONE), priceMatcher, newPrice),
                            part.getPartStyle().getStyle(),
                            null,
                            Style.EMPTY);
                    changes.add(newPart);
                    return IterationDecision.CONTINUE;
                }
                if (priceType == MerchantPriceType.EMERALD
                        && part.getString(null, StyleType.NONE).equals(priceMatcher.group(2))) {
                    changes.remove(part);
                    StyledTextPart newPart = new StyledTextPart(
                            "(" + Models.Emerald.getFormattedString(newPrice, false) + ")",
                            part.getPartStyle().getStyle(),
                            null,
                            Style.EMPTY);
                    changes.add(newPart);
                    return IterationDecision.CONTINUE;
                }

                return IterationDecision.CONTINUE;
            });

            returnable.set(returnable.indexOf(line), newLine.getComponent());
            replacedPrice = true;
            break;
        }
        if (!replacedPrice) {
            WynntilsMod.warn("Could not find price for " + oldLore.getFirst().getString());
        }
        return returnable;
    }

    private boolean isBulkBuyable(AbstractContainerMenu menu, ItemStack toBuy) {
        StyledText title = StyledText.fromComponent(menu.getSlot(4).getItem().getHoverName());

        return title.startsWith(ChatFormatting.GREEN.toString())
                && title.endsWith(MERCHANT_TITLE_SUFFIX)
                && LoreUtils.getLore(toBuy).stream()
                        .anyMatch(loreLine -> loreLine.getMatcher(
                                        getPriceType(menu).pattern(), StyleType.DEFAULT)
                                .find());
    }

    private MerchantPriceType getPriceType(AbstractContainerMenu menu) {
        StyledText title = StyledText.fromComponent(menu.getSlot(4).getItem().getHoverName());

        // most non-treasure merchants use emerald prices
        return title.getString().equals(TREASURE_MERCHANT_TITLE.getString())
                ? MerchantPriceType.TREASURE
                : MerchantPriceType.EMERALD;
    }

    private enum MerchantPriceType {
        EMERALD(PRICE_PATTERN) {
            @Override
            ItemPrice createPrice(Matcher matcher) {
                return new ItemPrice(Integer.parseInt(matcher.group(1).replaceAll(",", "")), null, true);
            }

            @Override
            String formatLineAmount(String originalPart, Matcher matcher, int amount) {
                return Models.Emerald.getEmeraldCountString(amount, true) + " ";
            }
        },
        TREASURE(TREASURE_MERCHANT_PRICE_PATTERN) {
            @Override
            ItemPrice createPrice(Matcher matcher) {
                return new ItemPrice(Integer.parseInt(matcher.group(1)), matcher.group(2), false);
            }

            @Override
            String formatLineAmount(String originalPart, Matcher matcher, int amount) {
                // Keep the currency name exactly as it appears in the lore
                return amount + originalPart.substring(matcher.group(1).length());
            }
        };

        private final Pattern pattern;

        MerchantPriceType(Pattern pattern) {
            this.pattern = pattern;
        }

        Pattern pattern() {
            return pattern;
        }

        abstract ItemPrice createPrice(Matcher matcher);

        abstract String formatLineAmount(String originalPart, Matcher matcher, int amount);
    }

    private record ItemPrice(int amount, String currencyName, boolean emerald) {
        boolean canAfford(int buyAmount) {
            int totalPrice = amount * buyAmount;

            if (emerald) return totalPrice <= Models.Emerald.getAmountInInventory();

            return Models.Inventory.getAmountInInventory(currencyName) >= totalPrice;
        }

        String formatTotal(int buyAmount) {
            int totalPrice = amount * buyAmount;

            return emerald ? Models.Emerald.getFormattedString(totalPrice, false) : totalPrice + "x " + currencyName;
        }
    }

    public record BulkBoughtItem(ItemStack itemStack, int amount, String totalPrice) {}
}
