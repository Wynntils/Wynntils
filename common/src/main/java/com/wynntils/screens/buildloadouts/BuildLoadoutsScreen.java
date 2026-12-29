/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.buildloadouts;

import com.google.common.collect.Lists;
import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.screens.BoundedWynntilsScreen;
import com.wynntils.core.text.StyledText;
import com.wynntils.screens.base.TooltipProvider;
import com.wynntils.screens.base.widgets.TextInputBoxWidget;
import com.wynntils.screens.buildloadouts.type.MenuCategory;
import com.wynntils.screens.buildloadouts.widgets.BuildLoadoutScrollListWidget;
import com.wynntils.screens.buildloadouts.widgets.ImportLoadoutButton;
import com.wynntils.screens.buildloadouts.widgets.ItemTooltipProvider;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuDeleteButton;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuFavoriteButton;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuItemWidget;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuLoadButton;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuNameWidget;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuOverviewWidget;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuScrollListWidget;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuSkillPointWidget;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuUpdateButton;
import com.wynntils.screens.buildloadouts.widgets.LoadoutMenuWynnBuilderButton;
import com.wynntils.screens.buildloadouts.widgets.LoadoutScrollListWidget;
import com.wynntils.screens.buildloadouts.widgets.LoadoutSearchWidget;
import com.wynntils.screens.buildloadouts.widgets.LoadoutSelectionButton;
import com.wynntils.screens.buildloadouts.widgets.MakeNewLoadoutButton;
import com.wynntils.screens.buildloadouts.widgets.NewLoadoutButton;
import com.wynntils.screens.buildloadouts.widgets.NewLoadoutInfoWidget;
import com.wynntils.screens.buildloadouts.widgets.NewLoadoutInputWidget;
import com.wynntils.screens.buildloadouts.widgets.NewLoadoutSelectionButton;
import com.wynntils.screens.buildloadouts.widgets.StatusWidget;
import com.wynntils.screens.buildloadouts.widgets.TitleWidget;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.services.loadout.type.LoadoutType;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class BuildLoadoutsScreen extends BoundedWynntilsScreen {
    public static final CustomColor COMPLETED_COLOR = CustomColor.fromInt(0x4e9850);
    public static final CustomColor BUSY_COLOR = CustomColor.fromInt(0xffdf00);
    public static final CustomColor ERROR_COLOR = CustomColor.fromInt(0xbf3b46);

    private static final int WIDTH_OFFSET = 17;
    private static final int HEIGHT_OFFSET = 18;
    private static final int WIDGET_HOLDER_TWO_WIDTH_OFFSET = WIDTH_OFFSET + 133 + 3;
    private static final int WIDGET_HOLDER_THREE_WIDTH_OFFSET = WIDGET_HOLDER_TWO_WIDTH_OFFSET + 133 + 4;
    private static final int RIGHT_PAGE_WIDTH = 271;
    private static final int RIGHT_PAGE_HEIGHT = 279;

    private int offsetX;
    private int offsetY;

    public List<AbstractWidget> loadoutWidgets = new ArrayList<>();
    private boolean firstInit = true;

    public StatusWidget statusWidget;
    public LoadoutSearchWidget searchWidget;
    public LoadoutScrollListWidget loadoutScrollListWidget;
    public NewLoadoutInputWidget newLoadoutInputWidget;
    public NewLoadoutSelectionButton newBuildLoadoutButton;
    public NewLoadoutSelectionButton newAbilityTreeLoadoutButton;
    public NewLoadoutSelectionButton newSkillPointLoadoutButton;
    public NewLoadoutSelectionButton newAspectLoadoutButton;
    public NewLoadoutInfoWidget newLoadoutInfoWidget;
    public MakeNewLoadoutButton makeNewLoadoutButton;
    public ImportLoadoutButton importLoadoutButton;
    public LoadoutMenuNameWidget loadoutMenuNameWidget;
    public LoadoutMenuLoadButton loadoutMenuLoadButton;
    public LoadoutMenuUpdateButton loadoutMenuUpdateButton;
    public LoadoutMenuDeleteButton loadoutMenuDeleteButton;
    public LoadoutMenuSkillPointWidget loadoutMenuSkillPointWidget;
    public LoadoutMenuOverviewWidget loadoutMenuOverviewWidget;
    public LoadoutMenuItemWidget loadoutMenuItemWidget;
    public BuildLoadoutScrollListWidget buildLoadoutScrollListWidget;
    public LoadoutMenuFavoriteButton loadoutMenuFavoriteButton;
    public LoadoutMenuWynnBuilderButton loadoutMenuWynnBuilderButton;
    public LoadoutMenuScrollListWidget loadoutMenuScrollListWidget;

    private MenuCategory currentCategory = MenuCategory.BUILD_LOADOUT;
    private LoadoutType newLoadoutType;
    private Loadout selectedLoadout;

    private BuildLoadoutsScreen() {
        super(Component.literal("Build Loadouts Screen"));
    }

    public static Screen create() {
        return new BuildLoadoutsScreen();
    }

    @Override
    protected int getDesignWidth() {
        return Texture.BUILD_LOADOUTS_BACKGROUND.width();
    }

    @Override
    protected int getDesignHeight() {
        return Texture.BUILD_LOADOUTS_BACKGROUND.height();
    }

    @Override
    protected void doInit() {
        super.doInit();
        if (firstInit) {
            firstInit = false;
            // closes the background container and gets skillpoints.
            Models.SkillPoint.populateSkillPoints(error -> {}, () -> {});
        }

        offsetX = (int) ((this.width - Texture.BUILD_LOADOUTS_BACKGROUND.width()) / 2f);
        offsetY = (int) ((this.height - Texture.BUILD_LOADOUTS_BACKGROUND.height()) / 2f);

        // region Widget Holder 1
        int selectionY = 0;
        this.addRenderableWidget(new TitleWidget(
                StyledText.fromComponent(Component.translatable("screens.wynntils.buildLoadouts.title")),
                offsetX + WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + selectionY));
        selectionY += 20 + 10;

        this.addRenderableWidget(new LoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.build")),
                MenuCategory.BUILD_LOADOUT,
                offsetX + WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + selectionY,
                this));
        selectionY += 31 + 3;

        this.addRenderableWidget(new LoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.abilityTree")),
                MenuCategory.ABILITY_TREE_LOADOUT,
                offsetX + WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + selectionY,
                this));
        selectionY += 31 + 3;

        this.addRenderableWidget(new LoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.skillPoint")),
                MenuCategory.SKILL_POINT_LOADOUT,
                offsetX + WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + selectionY,
                this));
        selectionY += 31 + 3;

        this.addRenderableWidget(new LoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.aspect")),
                MenuCategory.ASPECT_LOADOUT,
                offsetX + WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + selectionY,
                this));
        selectionY += 31 + 3;

        this.addRenderableWidget(
                new NewLoadoutButton(offsetX + WIDTH_OFFSET + 5, offsetY + HEIGHT_OFFSET + selectionY, this));
        selectionY += 20 + 3;

        StatusWidget previousStatusWidget = statusWidget;
        statusWidget = new StatusWidget(offsetX + WIDTH_OFFSET + 5, offsetY + HEIGHT_OFFSET + selectionY);
        if (previousStatusWidget != null) {
            // Keep the status when the window is resized
            statusWidget.copyStatus(previousStatusWidget);
        }
        this.addRenderableWidget(statusWidget);
        // end region

        // region Widget Holder 2
        selectionY = 5;
        searchWidget = new LoadoutSearchWidget(
                offsetX + WIDGET_HOLDER_TWO_WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + selectionY,
                (s) -> {
                    loadoutScrollListWidget.scrollOffset = 0;
                    loadoutScrollListWidget.populateLoadouts();
                },
                this);
        this.addRenderableWidget(searchWidget);
        selectionY += 20 + 3;

        loadoutScrollListWidget = new LoadoutScrollListWidget(
                offsetX + WIDGET_HOLDER_TWO_WIDTH_OFFSET + 5, offsetY + HEIGHT_OFFSET + selectionY, this);
        this.addRenderableWidget(loadoutScrollListWidget);
        // end region

        // region New Loadout Menu
        newLoadoutInputWidget = new NewLoadoutInputWidget(
                (int) (offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + (RIGHT_PAGE_WIDTH / 2f) - (180 / 2f)),
                offsetY + HEIGHT_OFFSET + 50,
                180,
                (s) -> makeNewLoadoutButton.setButtonConfirm(false),
                this);
        this.addRenderableWidget(newLoadoutInputWidget);

        newBuildLoadoutButton = new NewLoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.build")),
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.newLoadoutMenu.buildInfo")),
                LoadoutType.BUILD,
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + 102,
                this);
        this.addRenderableWidget(newBuildLoadoutButton);

        newAbilityTreeLoadoutButton = new NewLoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.abilityTree")),
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.newLoadoutMenu.abilityTreeInfo")),
                LoadoutType.ABILITY_TREE,
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5 + 128 + 5,
                offsetY + HEIGHT_OFFSET + 102,
                this);
        this.addRenderableWidget(newAbilityTreeLoadoutButton);

        newSkillPointLoadoutButton = new NewLoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.skillPoint")),
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.newLoadoutMenu.skillPointInfo")),
                LoadoutType.SKILL_POINT,
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + 102 + 40 + 5,
                this);
        this.addRenderableWidget(newSkillPointLoadoutButton);

        newAspectLoadoutButton = new NewLoadoutSelectionButton(
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.loadoutSelectionWidget.aspect")),
                StyledText.fromComponent(
                        Component.translatable("screens.wynntils.buildLoadouts.newLoadoutMenu.aspectInfo")),
                LoadoutType.ASPECT,
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5 + 128 + 5,
                offsetY + HEIGHT_OFFSET + 102 + 40 + 5,
                this);
        this.addRenderableWidget(newAspectLoadoutButton);

        newLoadoutInfoWidget = new NewLoadoutInfoWidget(
                (int) (offsetX
                        + WIDGET_HOLDER_THREE_WIDTH_OFFSET
                        + (RIGHT_PAGE_WIDTH / 2f)
                        - (RIGHT_PAGE_WIDTH - 10) / 2f),
                offsetY + HEIGHT_OFFSET + 192 + 8,
                RIGHT_PAGE_WIDTH - 10,
                34,
                this);
        this.addRenderableWidget(newLoadoutInfoWidget);

        makeNewLoadoutButton = new MakeNewLoadoutButton(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 7, offsetY + RIGHT_PAGE_HEIGHT - 15, this);
        this.addRenderableWidget(makeNewLoadoutButton);

        importLoadoutButton = new ImportLoadoutButton(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 140, offsetY + RIGHT_PAGE_HEIGHT - 15, this);
        this.addRenderableWidget(importLoadoutButton);
        // end region

        // region Loadout Menu
        loadoutMenuNameWidget = new LoadoutMenuNameWidget(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + 5,
                180,
                (s) -> {},
                this,
                this);
        this.addRenderableWidget(loadoutMenuNameWidget);

        loadoutMenuFavoriteButton = new LoadoutMenuFavoriteButton(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + RIGHT_PAGE_WIDTH - 25, offsetY + HEIGHT_OFFSET + 5, this);
        this.addRenderableWidget(loadoutMenuFavoriteButton);

        loadoutMenuWynnBuilderButton = new LoadoutMenuWynnBuilderButton(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + RIGHT_PAGE_WIDTH - 66, offsetY + HEIGHT_OFFSET + 5, this);
        this.addRenderableWidget(loadoutMenuWynnBuilderButton);

        loadoutMenuLoadButton = new LoadoutMenuLoadButton(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET, offsetY + HEIGHT_OFFSET + RIGHT_PAGE_HEIGHT - 20, this);
        this.addRenderableWidget(loadoutMenuLoadButton);

        loadoutMenuUpdateButton = new LoadoutMenuUpdateButton(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 79 + 17,
                offsetY + HEIGHT_OFFSET + RIGHT_PAGE_HEIGHT - 20,
                this);
        this.addRenderableWidget(loadoutMenuUpdateButton);

        loadoutMenuDeleteButton = new LoadoutMenuDeleteButton(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 79 * 2 + 17 * 2,
                offsetY + HEIGHT_OFFSET + RIGHT_PAGE_HEIGHT - 20,
                this);
        this.addRenderableWidget(loadoutMenuDeleteButton);

        loadoutMenuSkillPointWidget = new LoadoutMenuSkillPointWidget(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5,
                offsetY + HEIGHT_OFFSET + RIGHT_PAGE_HEIGHT - 20 - 66 - 6 - 5,
                this);
        this.addRenderableWidget(loadoutMenuSkillPointWidget);

        loadoutMenuOverviewWidget = new LoadoutMenuOverviewWidget(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 68,
                offsetY + HEIGHT_OFFSET + RIGHT_PAGE_HEIGHT - 20 - 66 - 6 - 5,
                this);
        this.addRenderableWidget(loadoutMenuOverviewWidget);

        loadoutMenuItemWidget = new LoadoutMenuItemWidget(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + RIGHT_PAGE_WIDTH - 98 - 5,
                offsetY + HEIGHT_OFFSET + RIGHT_PAGE_HEIGHT - 20 - 66 - 6 - 5,
                this);
        this.addRenderableWidget(loadoutMenuItemWidget);

        loadoutMenuScrollListWidget = new LoadoutMenuScrollListWidget(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5, offsetY + HEIGHT_OFFSET + 38, this);
        this.addRenderableWidget(loadoutMenuScrollListWidget);
        // end region

        // region Build Loadout Menu
        buildLoadoutScrollListWidget = new BuildLoadoutScrollListWidget(
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + 5, offsetY + HEIGHT_OFFSET + 38 + 15, this);
        this.addRenderableWidget(buildLoadoutScrollListWidget);
        // end region

        loadoutScrollListWidget.populateLoadouts();
        updateMenu();
    }

    @Override
    public void doBoundedExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        extractBackgroundTexture(guiGraphics);
        // region Backgrounds
        // background for widgets 1
        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics,
                Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND,
                offsetX + WIDTH_OFFSET,
                offsetY + HEIGHT_OFFSET + 24,
                133,
                279 - 24);

        // background for widgets 2
        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics,
                Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND,
                offsetX + WIDTH_OFFSET + 133 + 3,
                offsetY + HEIGHT_OFFSET,
                133,
                279);
        // end region

        if (getCurrentCategory() == MenuCategory.NEW_LOADOUT) {
            extractNewLoadoutMenu(guiGraphics);
        } else if (getCurrentCategory() != MenuCategory.NEW_LOADOUT && getSelectedLoadout() != null) {
            extractLoadoutMenu(guiGraphics);
        }

        renderables.forEach(renderable -> renderable.extractRenderState(guiGraphics));
        extractTooltips(guiGraphics);
    }

    private void extractBackgroundTexture(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawTexturedRect(guiGraphics, Texture.BUILD_LOADOUTS_BACKGROUND, offsetX, offsetY);
    }

    private void extractNewLoadoutMenu(GuiGraphicsExtractor guiGraphics) {
        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(
                                Component.translatable("screens.wynntils.buildLoadouts.newLoadoutMenu.newLoadoutText")
                                        .withColor(0x1b3f94)), // "§#1b3f94ffNew Loadout"),
                        offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + (RIGHT_PAGE_WIDTH / 2f),
                        offsetY + HEIGHT_OFFSET + 15,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NONE,
                        1.5f);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(
                                Component.translatable("screens.wynntils.buildLoadouts.newLoadoutMenu.enterNameText")
                                        .withColor(0x9e7f47)),
                        offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + (RIGHT_PAGE_WIDTH / 2f),
                        offsetY + HEIGHT_OFFSET + 40,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NONE);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable(
                                        "screens.wynntils.buildLoadouts.newLoadoutMenu.selectLoadoutText")
                                .withColor(0x9e7f47)),
                        offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET + (RIGHT_PAGE_WIDTH / 2f),
                        offsetY + HEIGHT_OFFSET + 95,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NONE);
    }

    private void extractLoadoutMenu(GuiGraphicsExtractor guiGraphics) {
        // background for skillpoint, overview, and item widgets
        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics,
                Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND,
                offsetX + WIDGET_HOLDER_THREE_WIDTH_OFFSET,
                offsetY + HEIGHT_OFFSET + RIGHT_PAGE_HEIGHT - 20 - 66 - 6 - 10,
                RIGHT_PAGE_WIDTH,
                78);
    }

    private void extractTooltips(GuiGraphicsExtractor guiGraphics) {
        for (GuiEventListener child : children()) {
            if (child instanceof TooltipProvider tooltipProvider
                    && child.isMouseOver(guiGraphics.mouseX(), guiGraphics.mouseY())) {
                guiGraphics.setTooltipForNextFrame(
                        Lists.transform(tooltipProvider.getTooltipLines(), Component::getVisualOrderText),
                        guiGraphics.mouseX(),
                        guiGraphics.mouseY());
                break;
            }
            if (child instanceof ItemTooltipProvider itemTooltipProvider
                    && child.isMouseOver(guiGraphics.mouseX(), guiGraphics.mouseY())) {
                itemTooltipProvider.extractHoveredItemTooltip(guiGraphics);
                break;
            }
        }
    }

    @Override
    public boolean doBoundedMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        TextInputBoxWidget focused = wynntils$getFocusedTextInput();
        boolean handled = super.doBoundedMouseClicked(event, isDoubleClick);

        if (focused != null && !focused.isMouseOver(event.x(), event.y())) {
            wynntils$setFocusedTextInput(null);
        }

        return handled;
    }

    private void updateMenu() {
        // new loadout
        newLoadoutInputWidget.setVisible(false);
        newBuildLoadoutButton.setVisible(false);
        newAbilityTreeLoadoutButton.setVisible(false);
        newSkillPointLoadoutButton.setVisible(false);
        newAspectLoadoutButton.setVisible(false);
        newLoadoutInfoWidget.setVisible(false);
        makeNewLoadoutButton.setVisible(false);
        importLoadoutButton.setVisible(false);

        // loadouts
        loadoutMenuNameWidget.setVisible(false);
        loadoutMenuFavoriteButton.setVisible(false);
        loadoutMenuWynnBuilderButton.setVisible(false);
        loadoutMenuLoadButton.setVisible(false);
        loadoutMenuUpdateButton.setVisible(false);
        loadoutMenuDeleteButton.setVisible(false);
        loadoutMenuSkillPointWidget.setVisible(false);
        loadoutMenuOverviewWidget.setVisible(false);
        loadoutMenuItemWidget.setVisible(false);
        loadoutMenuScrollListWidget.setVisible(false);

        // build loadouts
        buildLoadoutScrollListWidget.setVisible(false);

        if (getCurrentCategory() == MenuCategory.NEW_LOADOUT) {
            newLoadoutInputWidget.setVisible(true);
            newBuildLoadoutButton.setVisible(true);
            newAbilityTreeLoadoutButton.setVisible(true);
            newSkillPointLoadoutButton.setVisible(true);
            newAspectLoadoutButton.setVisible(true);
            newLoadoutInfoWidget.setVisible(true);
            makeNewLoadoutButton.setVisible(true);
            importLoadoutButton.setVisible(true);
        }

        if (getCurrentCategory() != MenuCategory.NEW_LOADOUT && getSelectedLoadout() != null) {
            loadoutMenuNameWidget.setVisible(true);
            loadoutMenuFavoriteButton.setVisible(true);
            loadoutMenuWynnBuilderButton.setVisible(true);
            loadoutMenuLoadButton.setVisible(true);
            loadoutMenuUpdateButton.setVisible(true);
            loadoutMenuDeleteButton.setVisible(true);
            loadoutMenuSkillPointWidget.setVisible(true);
            loadoutMenuOverviewWidget.setVisible(true);
            loadoutMenuItemWidget.setVisible(true);
        }

        if (getCurrentCategory() != MenuCategory.BUILD_LOADOUT
                && getCurrentCategory() != MenuCategory.NEW_LOADOUT
                && getSelectedLoadout() != null) {
            loadoutMenuScrollListWidget.setVisible(true);
            loadoutMenuScrollListWidget.populateWidgets();
        }

        if (getCurrentCategory() == MenuCategory.BUILD_LOADOUT && getSelectedLoadout() != null) {
            buildLoadoutScrollListWidget.setVisible(true);
            buildLoadoutScrollListWidget.populateWidgets();
        }
    }

    public void setCurrentCategory(MenuCategory category) {
        this.currentCategory = category;
        setSelectedLoadout(null);
        searchWidget.setTextBoxInput("");
        loadoutScrollListWidget.populateLoadouts();
        loadoutScrollListWidget.scrollOffset = 0;
        loadoutMenuLoadButton.syncLoadType();
        loadoutMenuUpdateButton.syncUpdateType();
        updateMenu();
    }

    public MenuCategory getCurrentCategory() {
        return this.currentCategory;
    }

    public void setNewLoadoutType(LoadoutType newLoadoutType) {
        this.newLoadoutType = newLoadoutType;
    }

    public LoadoutType getNewLoadoutType() {
        return this.newLoadoutType;
    }

    public void setSelectedLoadout(Loadout loadout) {
        if (loadoutMenuNameWidget.isEditing()) {
            loadoutMenuNameWidget.cancelEditing();
        }
        this.selectedLoadout = loadout;
        loadoutMenuFavoriteButton.buildTooltip();
        loadoutMenuNameWidget.buildTooltip();
        updateMenu();
    }

    public Loadout getSelectedLoadout() {
        return this.selectedLoadout;
    }
}
