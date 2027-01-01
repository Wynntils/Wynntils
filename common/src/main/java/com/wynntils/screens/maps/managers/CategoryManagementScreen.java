/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.maps.managers;

import com.google.common.collect.Lists;
import com.wynntils.core.components.Models;
import com.wynntils.core.components.Services;
import com.wynntils.core.consumers.screens.BoundedWynntilsScreen;
import com.wynntils.screens.base.TooltipProvider;
import com.wynntils.screens.base.widgets.TextInputBoxWidget;
import com.wynntils.screens.maps.managers.type.OptionCategory;
import com.wynntils.screens.maps.managers.type.OverrideType;
import com.wynntils.screens.maps.managers.widgets.ManagerSearchWidget;
import com.wynntils.screens.maps.managers.widgets.StyledInfoButton;
import com.wynntils.screens.maps.managers.widgets.categorymanager.CategoryTreeWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.DeleteButtonWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.OptionsScrollBarWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.OverrideSelectionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.ResetButtonWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.SaveButtonWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.AbstractOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.ColorOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.EnumOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.FloatSliderOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.IconOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.IntSliderOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.TextOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.TextShadowOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.ToggleOptionWidget;
import com.wynntils.screens.maps.managers.widgets.categorymanager.options.VisiblityOptionWidget;
import com.wynntils.screens.maps.paths.widgets.PathTextureOptionWidget;
import com.wynntils.services.mapdata.attributes.DefaultMapAttributes;
import com.wynntils.services.mapdata.attributes.type.MapAttributes;
import com.wynntils.services.mapdata.attributes.type.MapMarkerOptions;
import com.wynntils.services.mapdata.type.MapAreaBorderStyle;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class CategoryManagementScreen extends BoundedWynntilsScreen {
    private static final int WIDTH_OFFSET = 15;
    private static final int HEIGHT_OFFSET = 18;

    private final Screen previousScreen;
    private int offsetX;
    private int offsetY;

    public ManagerSearchWidget categorySearchWidget;
    public CategoryTreeWidget categoryTreeWidget;

    public OverrideSelectionWidget overrideSelectionWidget;
    private StyledInfoButton infoWidget;
    public SaveButtonWidget saveButtonWidget;
    public ResetButtonWidget resetButtonWidget;
    public DeleteButtonWidget deleteButtonWidget;
    public OptionsScrollBarWidget optionsScrollBar;

    public IntSliderOptionWidget priorityOptionWidget;
    public IntSliderOptionWidget levelOptionWidget;

    public TextOptionWidget labelOptionWidget;
    public TextOptionWidget descriptionOptionWidget;
    public ColorOptionWidget labelColorOptionWidget;
    public TextShadowOptionWidget labelShadowOptionWidget;
    public VisiblityOptionWidget labelVisibilityOptionWidget;

    public IconOptionWidget iconOptionWidget;
    public ColorOptionWidget iconColorOptionWidget;
    public VisiblityOptionWidget iconVisibilityOptionWidget;

    public ToggleOptionWidget hasMarkerOptionWidget;

    public FloatSliderOptionWidget markerMinDistanceOptionWidget;
    public FloatSliderOptionWidget markerMaxDistanceOptionWidget;
    public FloatSliderOptionWidget markerFadeOptionWidget;

    public ColorOptionWidget markerBeaconColorOptionWidget;
    public ToggleOptionWidget markerHasLabelOptionWidget;
    public ToggleOptionWidget markerHasDistanceLabelOptionWidget;
    public ToggleOptionWidget markerHasIconOptionWidget;
    public EnumOptionWidget<MapAreaBorderStyle> markerBorderStyleOptionWidget;
    public FloatSliderOptionWidget markerLineWidthOptionWidget;

    // endregion

    // region Area & Border Attributes

    public ColorOptionWidget fillColorOptionWidget;
    public ColorOptionWidget borderColorOptionWidget;
    public FloatSliderOptionWidget borderWidthOptionWidget;
    // endregion

    // region Path Attributes

    public FloatSliderOptionWidget pathWidthOptionWidget;
    public IconOptionWidget pathIconOptionWidget;
    public ColorOptionWidget pathFillColorOptionWidget;
    public ColorOptionWidget pathBorderColorOptionWidget;
    public FloatSliderOptionWidget pathBorderWidthOptionWidget;
    public ToggleOptionWidget hasPathOptionWidget;
    public ColorOptionWidget pathColorOptionWidget;

    // endregion

    private String selectedCategory;
    private OverrideType selectedOverrideType;

    private CategoryManagementScreen(Screen previousScreen, String initialCategory, OverrideType initialOverrideType) {
        super(Component.literal("Category Management Screen"));
        this.previousScreen = previousScreen;
        this.selectedCategory = initialCategory;
        this.selectedOverrideType = initialOverrideType;
    }

    public static Screen create(Screen previousScreen) {
        return create(previousScreen, null, OverrideType.MAP_LOCATION_OVERRIDE);
    }

    /**
     * Opens the screen with the given category already selected (null for none).
     */
    public static Screen create(Screen previousScreen, String categoryId, OverrideType overrideType) {
        return new CategoryManagementScreen(previousScreen, categoryId, overrideType);
    }

    // This makes it so when we open a color picker screen or an icon selection screen that the widgets do not get
    // cleared.
    @Override
    protected void rebuildWidgets() {}

    @Override
    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        super.rebuildWidgets();
    }

    @Override
    protected int getDesignWidth() {
        return Texture.MANAGER_BACKGROUND.width();
    }

    @Override
    protected int getDesignHeight() {
        return Texture.MANAGER_BACKGROUND.height();
    }

    @Override
    protected void doInit() {
        super.doInit();
        offsetX = (int) ((this.width - Texture.MANAGER_BACKGROUND.width()) / 2f);
        offsetY = (int) ((this.height - Texture.MANAGER_BACKGROUND.height()) / 2f);

        infoWidget = new StyledInfoButton(
                offsetX + WIDTH_OFFSET + 546 - 20,
                offsetY + HEIGHT_OFFSET,
                Component.translatable("screens.wynntils.map.managers.categoryManager.infoWidget.inheritance.title"),
                buildInfoTooltip());
        this.addRenderableWidget(infoWidget);

        categorySearchWidget = new ManagerSearchWidget(
                offsetX + WIDTH_OFFSET,
                offsetY + HEIGHT_OFFSET,
                200 - 5 - Texture.BUILD_LOADOUTS_SEARCH_ICON.width(),
                20,
                (text) -> categoryTreeWidget.filter(text),
                this);
        this.addRenderableWidget(categorySearchWidget);

        categoryTreeWidget = new CategoryTreeWidget(
                offsetX + WIDTH_OFFSET,
                offsetY + HEIGHT_OFFSET + 25,
                200,
                284 - 25,
                this::setSelectedCategory,
                this::hasOverride);

        categoryTreeWidget.setCategories(
                Services.MapData.allPossibleCategories().toList());
        this.addRenderableWidget(categoryTreeWidget);

        // region Feature (common) Attributes

        priorityOptionWidget = new IntSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.priority"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.priority.description"),
                OptionCategory.GENERAL,
                1,
                1000,
                MapAttributes::getPriority,
                this);

        levelOptionWidget = new IntSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.level"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.level.description1")
                        .append("\n\n")
                        .append(Component.translatable(
                                "screens.wynntils.map.managers.categoryManager.level.description2"))
                        .append("\n\n")
                        .append(Component.translatable(
                                "screens.wynntils.map.managers.categoryManager.level.description3")),
                OptionCategory.GENERAL,
                0,
                Models.CombatXp.MAX_LEVEL,
                MapAttributes::getLevel,
                this);

        // endregion

        // region Label Attributes

        labelOptionWidget = new TextOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.label"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.label.description"),
                OptionCategory.LABEL,
                MapAttributes::getLabel,
                this);

        descriptionOptionWidget = new TextOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.description"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.description.description"),
                OptionCategory.LABEL,
                MapAttributes::getDescription,
                this);

        labelColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelColor"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelColor.description"),
                OptionCategory.LABEL,
                MapAttributes::getLabelColor,
                this,
                true);

        labelShadowOptionWidget = new TextShadowOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelShadow"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelShadow.description"),
                OptionCategory.LABEL,
                MapAttributes::getLabelShadow);

        labelVisibilityOptionWidget = new VisiblityOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibility"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibility.description"),
                OptionCategory.LABEL,
                DefaultMapAttributes.LABEL_NEVER,
                DefaultMapAttributes.LABEL_ALWAYS,
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibilityMin"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibilityMin.description"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibilityMax"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibilityMax.description"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibilityFade"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.labelVisibilityFade.description"),
                MapAttributes::getLabelVisibility,
                this,
                () -> {
                    if (optionsScrollBar != null) {
                        optionsScrollBar.updateWidgetPositions();
                    }
                });

        // endregion

        // region Icon Attributes

        iconOptionWidget = new IconOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.icon"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.icon.description"),
                OptionCategory.ICON,
                MapAttributes::getIconId);

        iconColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconColor"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconColor.description"),
                OptionCategory.ICON,
                MapAttributes::getIconColor,
                this,
                false);

        iconVisibilityOptionWidget = new VisiblityOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibility"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibility.description"),
                OptionCategory.ICON,
                DefaultMapAttributes.ICON_NEVER,
                DefaultMapAttributes.ICON_ALWAYS,
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibilityMin"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibilityMin.description"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibilityMax"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibilityMax.description"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibilityFade"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.iconVisibilityFade.description"),
                MapAttributes::getIconVisibility,
                this,
                () -> {
                    if (optionsScrollBar != null) {
                        optionsScrollBar.updateWidgetPositions();
                    }
                });

        // endregion

        // region Marker Attributes

        hasMarkerOptionWidget = new ToggleOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.hasMarker"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.hasMarker.description1")
                        .append("\n\n")
                        .append(Component.translatable(
                                "screens.wynntils.map.managers.categoryManager.hasMarker.description2")),
                OptionCategory.MARKER,
                MapAttributes::getHasMarker);

        markerMinDistanceOptionWidget = new FloatSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerMinDistance"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerMinDistance.description"),
                OptionCategory.MARKER,
                0f,
                15000f,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getMinDistance),
                this);

        markerMaxDistanceOptionWidget = new FloatSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerMaxDistance"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerMaxDistance.description"),
                OptionCategory.MARKER,
                0f,
                15000f,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getMaxDistance),
                this);

        markerFadeOptionWidget = new FloatSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerFade"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerFade.description"),
                OptionCategory.MARKER,
                0f,
                100f,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getFade),
                this);

        markerBeaconColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerBeaconColor"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerBeaconColor.description"),
                OptionCategory.MARKER,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getBeaconColor),
                this,
                true);

        markerHasLabelOptionWidget = new ToggleOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerHasLabel"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerHasLabel.description"),
                OptionCategory.MARKER,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getHasLabel));

        markerHasDistanceLabelOptionWidget = new ToggleOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerHasDistanceLabel"),
                Component.translatable(
                        "screens.wynntils.map.managers.categoryManager.markerHasDistanceLabel.description"),
                OptionCategory.MARKER,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getHasDistanceLabel));

        markerHasIconOptionWidget = new ToggleOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerHasIcon"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerHasIcon.description"),
                OptionCategory.MARKER,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getHasIcon));

        markerBorderStyleOptionWidget = new EnumOptionWidget<>(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerBorderStyle"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerBorderStyle.description"),
                OptionCategory.MARKER,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getBorderStyle));

        markerLineWidthOptionWidget = new FloatSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerLineWidth"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.markerLineWidth.description"),
                OptionCategory.MARKER,
                1f,
                10f,
                attrs -> attrs.getMarkerOptions().flatMap(MapMarkerOptions::getLineWidth),
                this);

        // endregion

        // region Area & Border Attributes

        fillColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.fillColor"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.fillColor.description"),
                OptionCategory.AREA_BORDER,
                attrs -> MapAttributes.firstColor(attrs.getFillColors()),
                this,
                false);

        hasPathOptionWidget = new ToggleOptionWidget(
                Component.translatable("screens.wynntils.map.paths.hasPath"),
                Component.translatable("screens.wynntils.map.paths.hasPath.description"),
                OptionCategory.PATH,
                MapAttributes::getHasPath);
        pathColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.paths.pathColor"),
                Component.translatable("screens.wynntils.map.paths.pathColor.description"),
                OptionCategory.PATH,
                MapAttributes::getPathColor,
                this,
                true);

        pathIconOptionWidget = new PathTextureOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathIcon"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathIcon.description"));
        pathFillColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathFillColor"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathFillColor.description"),
                OptionCategory.MAP_PATH,
                MapAttributes::getPathFillColor,
                this,
                false);
        pathBorderColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathBorderColor"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathBorderColor.description"),
                OptionCategory.MAP_PATH,
                MapAttributes::getPathBorderColor,
                this,
                false);
        pathBorderWidthOptionWidget = new FloatSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathBorderWidth"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathBorderWidth.description"),
                OptionCategory.MAP_PATH,
                0f,
                10f,
                MapAttributes::getPathBorderWidth,
                this);

        pathWidthOptionWidget = new FloatSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathWidth"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.pathWidth.description"),
                OptionCategory.MAP_PATH,
                0f,
                20f,
                MapAttributes::getPathWidth,
                this);

        borderColorOptionWidget = new ColorOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.borderColor"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.borderColor.description"),
                OptionCategory.AREA_BORDER,
                attrs -> MapAttributes.firstColor(attrs.getBorderColors()),
                this,
                false);

        borderWidthOptionWidget = new FloatSliderOptionWidget(
                Component.translatable("screens.wynntils.map.managers.categoryManager.borderWidth"),
                Component.translatable("screens.wynntils.map.managers.categoryManager.borderWidth.description"),
                OptionCategory.AREA_BORDER,
                0f,
                10f,
                MapAttributes::getBorderWidth,
                this);

        // endregion

        optionsScrollBar = new OptionsScrollBarWidget(
                offsetX + WIDTH_OFFSET + 200 + 5, offsetY + HEIGHT_OFFSET + 25, 341, 284 - 50);

        optionsScrollBar.addWidget(priorityOptionWidget);
        optionsScrollBar.addWidget(levelOptionWidget);

        optionsScrollBar.addWidget(labelOptionWidget);
        optionsScrollBar.addWidget(descriptionOptionWidget);
        optionsScrollBar.addWidget(labelColorOptionWidget);
        optionsScrollBar.addWidget(labelShadowOptionWidget);
        optionsScrollBar.addWidget(labelVisibilityOptionWidget);

        optionsScrollBar.addWidget(iconOptionWidget);
        optionsScrollBar.addWidget(iconColorOptionWidget);
        optionsScrollBar.addWidget(iconVisibilityOptionWidget);

        optionsScrollBar.addWidget(hasMarkerOptionWidget);
        optionsScrollBar.addWidget(markerMinDistanceOptionWidget);
        optionsScrollBar.addWidget(markerMaxDistanceOptionWidget);
        optionsScrollBar.addWidget(markerFadeOptionWidget);
        optionsScrollBar.addWidget(markerBeaconColorOptionWidget);
        optionsScrollBar.addWidget(markerHasLabelOptionWidget);
        optionsScrollBar.addWidget(markerHasDistanceLabelOptionWidget);
        optionsScrollBar.addWidget(markerHasIconOptionWidget);
        optionsScrollBar.addWidget(markerBorderStyleOptionWidget);
        optionsScrollBar.addWidget(markerLineWidthOptionWidget);

        optionsScrollBar.addWidget(fillColorOptionWidget);
        optionsScrollBar.addWidget(pathIconOptionWidget);
        optionsScrollBar.addWidget(hasPathOptionWidget);
        optionsScrollBar.addWidget(pathColorOptionWidget);

        optionsScrollBar.addWidget(pathFillColorOptionWidget);
        optionsScrollBar.addWidget(pathBorderColorOptionWidget);
        optionsScrollBar.addWidget(pathWidthOptionWidget);
        optionsScrollBar.addWidget(pathBorderWidthOptionWidget);
        optionsScrollBar.addWidget(borderColorOptionWidget);
        optionsScrollBar.addWidget(borderWidthOptionWidget);

        this.addRenderableWidget(optionsScrollBar);

        overrideSelectionWidget =
                new OverrideSelectionWidget(offsetX + WIDTH_OFFSET + 200 + 5, offsetY + HEIGHT_OFFSET, 150, 20, this);
        this.addRenderableWidget(overrideSelectionWidget);

        saveButtonWidget = new SaveButtonWidget(
                offsetX + WIDTH_OFFSET + 200 + 5, offsetY + HEIGHT_OFFSET + 284 - 20, 103, 20, this);
        this.addRenderableWidget(saveButtonWidget);

        resetButtonWidget = new ResetButtonWidget(
                offsetX + WIDTH_OFFSET + 200 + 5 + (103 + 16) * 1, offsetY + HEIGHT_OFFSET + 284 - 20, 103, 20, this);
        this.addRenderableWidget(resetButtonWidget);

        deleteButtonWidget = new DeleteButtonWidget(
                offsetX + WIDTH_OFFSET + 200 + 5 + (103 + 16) * 2, offsetY + HEIGHT_OFFSET + 284 - 20, 103, 20, this);
        this.addRenderableWidget(deleteButtonWidget);

        updateMenu();
        updateOptionWidgetsVisibility();

        // Restore the selection, for when we are opened on a specific category or get resized
        if (selectedCategory != null) {
            categoryTreeWidget.selectCategory(selectedCategory);
            setSelectedCategory(selectedCategory);
        }
    }

    @Override
    public void doBoundedExtractRenderState(GuiGraphicsExtractor guiGraphics) {
        extractBackgroundTexture(guiGraphics);

        renderables.forEach(renderable -> renderable.extractRenderState(guiGraphics));
        extractTooltips(guiGraphics, guiGraphics.mouseX(), guiGraphics.mouseY());
    }

    private void extractBackgroundTexture(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.blit(guiGraphics, Texture.MANAGER_BACKGROUND, offsetX, offsetY);
    }

    @Override
    public boolean doBoundedMouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        // Handle overrideSelectionWidget first to prevent overlap issues with optionsScrollBar
        if (overrideSelectionWidget.mouseClicked(event, isDoubleClick)) {
            return true;
        }

        for (AbstractOptionWidget<?> widget : optionsScrollBar.getRegisteredWidgets()) {
            if (!widget.isMouseOverTextBox(event.x(), event.y())) continue;

            TextInputBoxWidget textBox = widget.getTextInputBoxWidget(event.x(), event.y());
            if (widget.display && widget.isVisible() && optionsScrollBar.isInsideViewport(event.x(), event.y())) {
                wynntils$setFocusedTextInput(textBox);
            } else if (wynntils$getFocusedTextInput() == textBox) {
                wynntils$setFocusedTextInput(null);
            }
        }

        TextInputBoxWidget focused = wynntils$getFocusedTextInput();
        boolean handled = super.doBoundedMouseClicked(event, isDoubleClick);

        if (focused != null && !focused.isMouseOver(event.x(), event.y())) {
            wynntils$setFocusedTextInput(null);
        }

        return handled;
    }

    private List<Component> buildInfoTooltip() {
        List<Component> lines = new ArrayList<>();

        lines.add(Component.translatable("screens.wynntils.map.managers.categoryManager.infoWidget.inheritance.title")
                .withStyle(ChatFormatting.GOLD));

        Component description = Component.translatable(
                "screens.wynntils.map.managers.categoryManager.infoWidget.inheritance.description");

        lines.add(description.copy().withStyle(ChatFormatting.GRAY));

        lines.add(Component.empty());

        lines.add(Component.literal("- ")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.translatable(
                                "screens.wynntils.map.managers.categoryManager.infoWidget.inheritance.inherited.title")
                        .withStyle(ChatFormatting.WHITE)));

        Component inheritedDescription = Component.translatable(
                "screens.wynntils.map.managers.categoryManager.infoWidget.inheritance.inherited.description");

        lines.add(inheritedDescription.copy().withStyle(ChatFormatting.GRAY));

        lines.add(Component.empty());

        lines.add(Component.literal("- ")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.translatable(
                                "screens.wynntils.map.managers.categoryManager.infoWidget.inheritance.notInherited.title")
                        .withStyle(ChatFormatting.WHITE)));

        Component notInheritedDescription = Component.translatable(
                "screens.wynntils.map.managers.categoryManager.infoWidget.inheritance.notInherited.description");

        lines.add(notInheritedDescription.copy().withStyle(ChatFormatting.GRAY));

        lines.add(Component.empty());

        lines.add(Component.translatable("screens.wynntils.map.managers.categoryManager.infoWidget.override.title")
                .withStyle(ChatFormatting.GOLD));

        Component overrideTypeIntro =
                Component.translatable("screens.wynntils.map.managers.categoryManager.infoWidget.override.description");

        lines.add(overrideTypeIntro.copy().withStyle(ChatFormatting.GRAY));

        OverrideType currentType = selectedOverrideType;

        OverrideType[] overrideTypes = OverrideType.values();

        for (OverrideType type : overrideTypes) {
            lines.add(Component.empty());

            boolean isCurrent = type == currentType;
            ChatFormatting labelColor = isCurrent ? ChatFormatting.RED : ChatFormatting.WHITE;

            Component typeLabel = Component.literal(type.getDisplayName()).withStyle(labelColor);

            if (isCurrent) {
                typeLabel = typeLabel
                        .copy()
                        .append(" ")
                        .append(Component.translatable(
                                        "screens.wynntils.map.managers.categoryManager.infoWidget.override.current")
                                .withStyle(labelColor));
            }

            lines.add(Component.literal("- ").withStyle(ChatFormatting.GOLD).append(typeLabel));

            Component typeDescription = switch (type) {
                case MAP_LOCATION_OVERRIDE ->
                    Component.translatable(
                            "screens.wynntils.map.managers.categoryManager.infoWidget.override.mapLocationOverride.description");
                case MAP_PATH_OVERRIDE ->
                    Component.translatable(
                            "screens.wynntils.map.managers.categoryManager.infoWidget.override.mapPathOverride.description");
                case MAP_AREA_OVERRIDE ->
                    Component.translatable(
                            "screens.wynntils.map.managers.categoryManager.infoWidget.override.mapAreaOverride.description");
            };

            lines.add(typeDescription.copy().withStyle(ChatFormatting.GRAY));
        }

        return lines;
    }

    private void extractTooltips(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        for (GuiEventListener child : children()) {
            if (child instanceof TooltipProvider tooltipProvider && child.isMouseOver(mouseX, mouseY)) {
                guiGraphics.setTooltipForNextFrame(
                        Lists.transform(tooltipProvider.getTooltipLines(), Component::getVisualOrderText),
                        mouseX,
                        mouseY);
                break;
            }
        }

        for (AbstractOptionWidget<?> widget : optionsScrollBar.getWidgets()) {
            if (!overrideSelectionWidget.isMouseOver(mouseX, mouseY)
                    && widget.isMouseOver(mouseX, mouseY)
                    && optionsScrollBar.isVisible()
                    && optionsScrollBar.isInsideViewport(mouseX, mouseY)) {
                guiGraphics.setTooltipForNextFrame(
                        Lists.transform(widget.getTooltipLines(mouseX, mouseY), Component::getVisualOrderText),
                        mouseX,
                        mouseY);
            }
        }
    }

    @Override
    public void onClose() {
        McUtils.setScreen(previousScreen);
    }

    private void updateMenu() {
        overrideSelectionWidget.setVisible(false);
        infoWidget.setVisible(false);
        saveButtonWidget.setVisible(false);
        resetButtonWidget.setVisible(false);
        deleteButtonWidget.setVisible(false);
        optionsScrollBar.setVisible(false);

        if (this.selectedCategory != null) {
            overrideSelectionWidget.setVisible(true);
            infoWidget.setVisible(true);
            saveButtonWidget.setVisible(true);
            resetButtonWidget.setVisible(true);
            deleteButtonWidget.setVisible(true);
            optionsScrollBar.setVisible(true);
        }
    }

    private void updateOptionWidgets() {
        Optional<MapAttributes> ownAttributes = Services.MapData.getOwnAttributesForCategory(
                this.selectedCategory, selectedOverrideType.getFeatureType());
        Optional<MapAttributes> resolvedAttributes = Services.MapData.getInheritedAttributesForCategory(
                this.selectedCategory, selectedOverrideType.getFeatureType());
        MapAttributes defaultAttributes = selectedOverrideType == OverrideType.MAP_AREA_OVERRIDE
                ? DefaultMapAttributes.AREA_INSTANCE
                : DefaultMapAttributes.INSTANCE;

        for (AbstractOptionWidget<?> widget : optionsScrollBar.getRegisteredWidgets()) {
            widget.setDefaultAttributes(defaultAttributes);
            widget.updateFromAttributes(ownAttributes, resolvedAttributes);
        }

        optionsScrollBar.updateWidgetPositions();
    }

    private void updateOptionWidgetsVisibility() {
        optionsScrollBar.scrollOffsetY = 0;

        boolean isLocation = selectedOverrideType == OverrideType.MAP_LOCATION_OVERRIDE;
        boolean isArea = selectedOverrideType == OverrideType.MAP_AREA_OVERRIDE;
        boolean isPath = selectedOverrideType == OverrideType.MAP_PATH_OVERRIDE;

        // Feature (common) Attributes - always visible
        priorityOptionWidget.display = true;
        levelOptionWidget.display = true;

        // Label Attributes - always visible
        labelOptionWidget.display = true;
        descriptionOptionWidget.display = true;
        labelColorOptionWidget.display = true;
        labelShadowOptionWidget.display = true;
        labelVisibilityOptionWidget.display = true;

        // Icon Attributes - MapLocation only
        iconOptionWidget.display = isLocation;
        iconVisibilityOptionWidget.display = isLocation;
        iconColorOptionWidget.display = isLocation;

        // Marker Attributes - MapLocation and MapArea
        hasMarkerOptionWidget.display = isLocation || isArea;
        markerMinDistanceOptionWidget.display = isLocation || isArea;
        markerMaxDistanceOptionWidget.display = isLocation || isArea;
        markerFadeOptionWidget.display = isLocation || isArea;
        markerBeaconColorOptionWidget.display = isLocation || isArea;
        markerHasLabelOptionWidget.display = isLocation;
        markerHasDistanceLabelOptionWidget.display = isLocation;
        markerHasIconOptionWidget.display = isLocation;
        markerBorderStyleOptionWidget.display = isArea;
        markerLineWidthOptionWidget.display = isArea;

        // Paths have a colored interior and an independently sized border.
        fillColorOptionWidget.display = isArea;
        pathWidthOptionWidget.display = isPath;
        pathIconOptionWidget.display = isPath;
        pathFillColorOptionWidget.display = isPath;
        pathBorderColorOptionWidget.display = isPath;
        pathBorderWidthOptionWidget.display = isPath;
        hasPathOptionWidget.display = isPath;
        pathColorOptionWidget.display = isPath;
        borderColorOptionWidget.display = isArea;
        borderWidthOptionWidget.display = isArea;

        optionsScrollBar.updateWidgetPositions();
    }

    public void setSelectedCategory(String category) {
        this.selectedCategory = category;
        updateMenu();
        updateOptionWidgets();
        saveButtonWidget.generateTooltip();
        deleteButtonWidget.generateTooltip();
    }

    public String getSelectedCategory() {
        return selectedCategory;
    }

    public void setSelectedOverrideType(OverrideType newOverrideType) {
        selectedOverrideType = newOverrideType;
        updateOptionWidgetsVisibility();
        updateOptionWidgets();
        infoWidget.setTooltipLines(buildInfoTooltip());
        saveButtonWidget.generateTooltip();
        deleteButtonWidget.generateTooltip();
    }

    public OverrideType getSelectedOverrideType() {
        return selectedOverrideType;
    }

    private boolean hasOverride(String categoryId) {
        for (OverrideType overrideType : OverrideType.values()) {
            String overrideName = getOverrideName(overrideType, categoryId, true);
            if (Services.MapData.getOverrideProvider(overrideName) != null) {
                return true;
            }
        }

        return false;
    }

    public String getOverrideName(boolean includeJsonOverridePrefix) {
        return getOverrideName(getSelectedOverrideType(), getSelectedCategory(), includeJsonOverridePrefix);
    }

    public String getOverrideName(OverrideType overrideType, String categoryId, boolean includeJsonOverridePrefix) {
        String overrideName = "";

        if (includeJsonOverridePrefix) {
            overrideName += "json-override:";
        }
        overrideName += overrideType.name().toLowerCase(Locale.ROOT) + ":" + categoryId;

        return overrideName;
    }
}
