/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.buildloadouts.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.models.character.type.SavableItem;
import com.wynntils.models.character.type.SavableSkillPointSet;
import com.wynntils.models.character.type.SavableTome;
import com.wynntils.models.elements.type.Powder;
import com.wynntils.models.elements.type.PowderSpecialTierInfo;
import com.wynntils.models.gear.type.GearType;
import com.wynntils.models.items.FakeItemStack;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.encoding.type.ItemType;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.items.items.game.GearItem;
import com.wynntils.models.items.items.game.TomeItem;
import com.wynntils.models.rewards.type.TomeType;
import com.wynntils.models.stats.type.StatActualValue;
import com.wynntils.models.stats.type.StatPossibleValues;
import com.wynntils.models.stats.type.StatType;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.utils.EncodedByteBuffer;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import com.wynntils.utils.type.ErrorOr;
import com.wynntils.utils.type.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

public class LoadoutMenuItemWidget extends AbstractWidget implements ItemTooltipProvider {
    private static final CustomColor BOX_BORDER_COLOR = CustomColor.fromInt(0x654f3c);
    private static final int BOX_SIZE = 16;
    private static final int BOXES_PER_ROW = 5;

    private final int x;
    private final int y;
    private final BuildLoadoutsScreen parent;
    private Loadout cachedLoadout;
    private List<ItemStack> cachedItemStacks = List.of();

    public LoadoutMenuItemWidget(int x, int y, BuildLoadoutsScreen parent) {
        super(x, y, 98, 68, Component.literal("Loadout Menu Item Widget"));
        this.x = x;
        this.y = y;
        this.parent = parent;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND_LIGHT, x, y, this.width, this.height);

        List<ItemStack> boxItemStacks = getBoxItemStacks();

        // Bottom row: 5 boxes (tome + armour, indices 5-9)
        for (int i = 0; i < BOXES_PER_ROW; i++) {
            int[] pos = getBoxPosition(1, i);
            int bx = pos[0];
            int by = pos[1];

            RenderUtils.drawRectBorders(guiGraphics, BOX_BORDER_COLOR, bx, by, bx + BOX_SIZE, by + BOX_SIZE, 1);

            extractBoxItem(guiGraphics, boxItemStacks, BOXES_PER_ROW + i, bx, by);
        }

        // Top row: 5 boxes (weapon + accessories, indices 0-4)
        for (int i = 0; i < BOXES_PER_ROW; i++) {
            int[] pos = getBoxPosition(0, i);
            int bx = pos[0];
            int by = pos[1];

            RenderUtils.drawRectBorders(guiGraphics, BOX_BORDER_COLOR, bx, by, bx + BOX_SIZE, by + BOX_SIZE, 1);

            extractBoxItem(guiGraphics, boxItemStacks, i, bx, by);
        }

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.BUILD_LOADOUTS_MENU_RIBBON, x + 6, y + 2, this.width - 12, 17);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(
                                Component.translatable("screens.wynntils.buildLoadouts.loadoutMenu.itemWidget.text")),
                        this.x + 5 + (this.width - 10) / 2f,
                        this.y + 11,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || !visible || !active) return false;

        List<ItemStack> stacks = getBoxItemStacks();
        int index = getHoveredBoxIndex((int) event.x(), (int) event.y());
        if (index >= 0 && index < stacks.size() && stacks.get(index) instanceof FakeItemStack fakeItemStack) {
            return fakeItemStack.cyclePage();
        }

        return false;
    }

    private int[] getBoxPosition(int row, int column) {
        int bx = x + 3 + 19 * column;
        int by = row == 0 ? y + this.height - BOX_SIZE * 2 - 10 : y + this.height - BOX_SIZE - 7;
        return new int[] {bx, by};
    }

    private void extractBoxItem(
            GuiGraphicsExtractor guiGraphics, List<ItemStack> boxItemStacks, int index, int bx, int by) {
        ItemStack itemStack = index < boxItemStacks.size() ? boxItemStacks.get(index) : ItemStack.EMPTY;

        if (itemStack.isEmpty()) {
            RenderUtils.drawLine(guiGraphics, BOX_BORDER_COLOR, bx, by, bx + BOX_SIZE, by + BOX_SIZE, 1);
            RenderUtils.drawLine(guiGraphics, BOX_BORDER_COLOR, bx + BOX_SIZE, by, bx, by + BOX_SIZE, 1);
            return;
        }

        RenderUtils.renderItem(guiGraphics, itemStack, bx, by);
    }

    @Override
    public void extractHoveredItemTooltip(GuiGraphicsExtractor guiGraphics) {
        List<ItemStack> boxItemStacks = getBoxItemStacks();

        int hoveredIndex = getHoveredBoxIndex(guiGraphics.mouseX(), guiGraphics.mouseY());
        if (hoveredIndex == -1 || hoveredIndex >= boxItemStacks.size()) return;

        ItemStack hoveredStack = boxItemStacks.get(hoveredIndex);
        if (hoveredStack.isEmpty()) return;

        handleCursor(guiGraphics);

        parent.extractInRealSpace(
                guiGraphics,
                () -> RenderUtils.extractTooltip(
                        guiGraphics, hoveredStack, guiGraphics.mouseX(), guiGraphics.mouseY()));
    }

    private int getHoveredBoxIndex(int mouseX, int mouseY) {
        for (int i = 0; i < BOXES_PER_ROW; i++) {
            int[] pos = getBoxPosition(0, i);
            if (isInsideBox(mouseX, mouseY, pos[0], pos[1])) return i;
        }

        for (int i = 0; i < BOXES_PER_ROW; i++) {
            int[] pos = getBoxPosition(1, i);
            if (isInsideBox(mouseX, mouseY, pos[0], pos[1])) return BOXES_PER_ROW + i;
        }

        return -1;
    }

    private boolean isInsideBox(int mouseX, int mouseY, int boxX, int boxY) {
        return mouseX >= boxX && mouseX < boxX + BOX_SIZE && mouseY >= boxY && mouseY < boxY + BOX_SIZE;
    }

    private static boolean isMissingRolls(
            List<StatPossibleValues> possibleValues, List<StatActualValue> identifications) {
        // Pre-identified stats are always present, even without any rolls
        Set<StatType> rollableStats = possibleValues.stream()
                .filter(stat -> !stat.isPreIdentified())
                .map(StatPossibleValues::statType)
                .collect(Collectors.toSet());
        return !rollableStats.isEmpty()
                && identifications.stream().map(StatActualValue::statType).noneMatch(rollableStats::contains);
    }

    public static Optional<ItemStack> decodeItemStack(SavableItem stored) {
        if (stored == null || stored.encoded() == null || stored.encoded().isEmpty()) return Optional.empty();

        EncodedByteBuffer encodedByteBuffer = EncodedByteBuffer.fromBase64String(stored.encoded());

        String itemName = null;
        if (stored.itemType() == ItemType.CRAFTED_GEAR) {
            itemName = stored.itemName();
        }

        ErrorOr<WynnItem> errorOrItem = Models.ItemEncoding.decodeItem(encodedByteBuffer, itemName);
        if (errorOrItem.hasError()) return Optional.empty();

        WynnItem item = errorOrItem.getValue();
        if (item instanceof GearItem gearItem) {
            // Imported builds don't contain any rolls, so show the possible values instead
            if (isMissingRolls(gearItem.getPossibleValues(), gearItem.getIdentifications())) {
                gearItem = new UnrolledGearItem(gearItem);
            }
            return Optional.of(new FakeItemStack(gearItem, ItemSourceType.ENCODED, "From loadout"));
        }
        // todo: fix this once crafted item encoding works.
        if (item instanceof CraftedGearItem craftedGearItem) {
            GearType gearType = craftedGearItem.getGearType();
            ItemStack itemStack = new ItemStack(gearType.getDefaultItem());

            float customModelData = gearType.getDefaultModel();
            if (gearType == GearType.RING) {
                customModelData =
                        Services.CustomModel.getFloat("ring.basicPearl").orElse(gearType.getDefaultModel());
            } else if (gearType == GearType.BRACELET) {
                customModelData =
                        Services.CustomModel.getFloat("bracelet.multi2").orElse(gearType.getDefaultModel());
            } else if (gearType == GearType.NECKLACE) {
                customModelData =
                        Services.CustomModel.getFloat("necklace.basicCross").orElse(gearType.getDefaultModel());
            } else if (gearType == GearType.HELMET) {
                customModelData =
                        Services.CustomModel.getFloat("helmet.diamond").orElse(gearType.getDefaultModel());
            } else if (gearType == GearType.CHESTPLATE) {
                customModelData =
                        Services.CustomModel.getFloat("chestplate.diamond").orElse(gearType.getDefaultModel());
            } else if (gearType == GearType.LEGGINGS) {
                customModelData =
                        Services.CustomModel.getFloat("leggings.diamond").orElse(gearType.getDefaultModel());
            } else if (gearType == GearType.BOOTS) {
                customModelData = Services.CustomModel.getFloat("boots.diamond").orElse(gearType.getDefaultModel());
            }

            itemStack.set(
                    DataComponents.CUSTOM_MODEL_DATA,
                    new CustomModelData(List.of(customModelData), List.of(), List.of(), List.of()));

            return Optional.of(new FakeItemStack(craftedGearItem, itemStack, ItemSourceType.ENCODED, "From loadout"));
        }
        if (item instanceof TomeItem tomeItem) {
            if (isMissingRolls(tomeItem.getPossibleValues(), tomeItem.getIdentifications())) {
                tomeItem = new TomeItem(tomeItem.getItemInfo(), null);
            }
            return Optional.of(new FakeItemStack(tomeItem, ItemSourceType.ENCODED, "From loadout"));
        }

        return Optional.empty();
    }

    private List<ItemStack> computeBoxItemStacks(Loadout selectedLoadout) {
        if (selectedLoadout == null || !selectedLoadout.hasSkillPoints()) return List.of();

        SavableSkillPointSet skillPoints = selectedLoadout.skillPoints();

        List<SavableItem> orderedSlots = new ArrayList<>();
        orderedSlots.add(skillPoints.weapon());
        orderedSlots.addAll(skillPoints.armourNames());
        orderedSlots.add(getSkillPointTomeEncoded(selectedLoadout));
        orderedSlots.addAll(skillPoints.accessoryNames());

        return orderedSlots.stream()
                .map(LoadoutMenuItemWidget::decodeItemStack)
                .map(opt -> opt.orElse(ItemStack.EMPTY))
                .toList();
    }

    private SavableTome getSkillPointTomeEncoded(Loadout selectedLoadout) {
        if (selectedLoadout.tomes() == null) return null;

        return selectedLoadout.tomes().getTomes(TomeType.GUILD_TOME).stream()
                .findFirst()
                .orElse(null);
    }

    private List<ItemStack> getBoxItemStacks() {
        Loadout selectedLoadout = parent.getSelectedLoadout();
        if (selectedLoadout != cachedLoadout) {
            cachedLoadout = selectedLoadout;
            cachedItemStacks = computeBoxItemStacks(selectedLoadout);
        }
        return cachedItemStacks;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}

    // Unidentified items show the possible values, but normally don't have any powders
    private static final class UnrolledGearItem extends GearItem {
        private final List<Pair<Powder, Integer>> powders;
        private final Optional<PowderSpecialTierInfo> powderSpecial;

        private UnrolledGearItem(GearItem gearItem) {
            super(gearItem.getItemInfo(), true);
            this.powders = gearItem.getPowders();
            this.powderSpecial = gearItem.getPowderSpecial();
        }

        @Override
        public List<Pair<Powder, Integer>> getPowders() {
            return powders;
        }

        @Override
        public Optional<PowderSpecialTierInfo> getPowderSpecial() {
            return powderSpecial;
        }
    }
}
